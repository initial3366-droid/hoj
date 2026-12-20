#!/usr/bin/env bash
# Source this from run.sh in a fresh temporary workspace.
set -euo pipefail
: "${WORK:?}" "${ROOT:?}"
export MYSQL_DATABASE_NAME=hoj HOJ_DURABLE_ACCEPT=true INSTANCE_SUFFIX= JUDGE_SERVER_IP=127.0.0.1
export DB_PORT=29306 REDIS_PORT=29379 JUDGE_SERVER_PORT=29088 BACKEND_SERVER_PORT=29688
export REDIS_HOST=127.0.0.1 MYSQL_HOST=127.0.0.1 MYSQL_PORT=$DB_PORT MYSQL_USERNAME=root
export MYSQL_ROOT_PASSWORD="$(openssl rand -hex 18)" REDIS_PASSWORD="$(openssl rand -hex 18)"
export HOJ_JUDGE_TOKEN="$(openssl rand -hex 24)" HOJ_JWT_SECRET="$(openssl rand -hex 48)"
export HOJ_SANDBOX_URL=http://127.0.0.1:29505 HOJ_TEST_CASE_DIR="$WORK/cases"
export HOJ_PASSWORD_UPGRADE=true
export HOJ_DURABLE_ENABLED=true HOJ_DURABLE_CONTESTS=true HOJ_STATIC_NODE=127.0.0.1:$JUDGE_SERVER_PORT
export REMOTE_JUDGE_OPEN=false MAX_TASK_NUM=${BENCH_SLOTS:-2}
[[ "$MAX_TASK_NUM" =~ ^[1-9][0-9]*$ && "$MAX_TASK_NUM" -le 256 ]] || exit 1
mkdir "$WORK/db" "$WORK/cases"
mysqld --no-defaults --initialize-insecure --datadir="$WORK/db" > "$WORK/init.log" 2>&1
mysqld --no-defaults --datadir="$WORK/db" --socket="$WORK/mysql.sock" --bind-address=127.0.0.1 \
  --port="$DB_PORT" --mysqlx=OFF --innodb-buffer-pool-size=64M --pid-file="$WORK/mysql.pid" > "$WORK/mysql.log" 2>&1 &
echo $! > "$WORK/db.pid"
for i in {1..60}; do [[ -S "$WORK/mysql.sock" ]] && break; sleep .5; done
mysql --no-defaults --host=localhost --protocol=socket --socket="$WORK/mysql.sock" -uroot -e "ALTER USER 'root'@'localhost' IDENTIFIED BY '$MYSQL_ROOT_PASSWORD'"
db() { MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --no-defaults --host=localhost --protocol=socket --socket="$WORK/mysql.sock" -uroot -BN "$@"; }
[[ "$(db -e 'SELECT @@port')" == "$DB_PORT" ]]
db < "$ROOT/sqlAndsetting/hoj.sql"
# Exercise the additive migration on an existing schema, then verify repeatability.
db hoj -e "DROP TABLE judge_task, contest_rank_revision"
db hoj < "$ROOT/sqlAndsetting/migrations/V5_0_1__durable_judge.sql"
db hoj < "$ROOT/sqlAndsetting/migrations/V5_0_1__durable_judge.sql"
if [[ -f "$ROOT/sqlAndsetting/migrations/V5_0_2__query_indexes.sql" ]]; then
  db hoj -e 'ALTER TABLE judge DROP INDEX idx_judge_feed, DROP INDEX idx_judge_daily; ALTER TABLE user_acproblem DROP INDEX idx_ac_recent'
  db hoj < "$ROOT/sqlAndsetting/migrations/V5_0_2__query_indexes.sql" >/dev/null
  db hoj < "$ROOT/sqlAndsetting/migrations/V5_0_2__query_indexes.sql" >/dev/null
elif [[ -z "${BENCH_ROOT:-}" ]]; then
  echo "Missing V5_0_2 migration" >&2
  exit 1
fi
# The leaderboard E2E uses the real API and queue, without starting judge workers.
if [[ "${HOJ_HEURISTIC_E2E:-0}" == 1 ]] && command -v redis-server >/dev/null; then
  redis-server --bind 127.0.0.1 --port "$REDIS_PORT" --requirepass "$REDIS_PASSWORD" \
    --dir "$WORK" > "$WORK/redis.log" 2>&1 &
  echo $! > "$WORK/redis.pid"
  return
fi
docker run --rm -d -p 127.0.0.1:$REDIS_PORT:6379 redis:7-alpine redis-server --requirepass "$REDIS_PASSWORD" > "$WORK/redis.id"
if [[ "${HOJ_HEURISTIC_E2E:-0}" == 1 ]]; then return; fi
if [[ "${HOJ_NATIVE_ARM64:-false}" == true ]]; then
  export HOJ_SANDBOX_PYTHON=${BENCH_PYTHON:-3.11} HOJ_SANDBOX_LANGUAGES="GCC 12.2,G++ 12.2,Python 3.11,OpenJDK 17"
  image=${HOJ_ARM64_IMAGE:?Set the local trusted ARM64 go-judge image}
  [[ "$(docker image inspect "$image" --format '{{.Architecture}}')" == arm64 ]]
  docker run --rm -d --pull never --platform linux/arm64 --privileged -p 127.0.0.1:29505:5050 \
    -v "$WORK/cases:$WORK/cases:ro" --entrypoint /usr/local/bin/go-judge "$image" \
    --http-addr=:5050 --silent=true --parallelism="$MAX_TASK_NUM" --file-timeout=5m > "$WORK/sandbox.id"
else
  docker run --rm -d --platform linux/amd64 --privileged -p 127.0.0.1:29505:5050 \
    -v "$WORK/cases:$WORK/cases:ro" --entrypoint /bin/sh \
    "${BENCH_IMAGE:-registry.cn-shenzhen.aliyuncs.com/hcode/hoj_judgeserver:latest}" -c 'chmod u+x /judge/server/Sandbox-amd64 && exec /judge/server/Sandbox-amd64 --silent=true --parallelism="$1"' sh "$MAX_TASK_NUM" > "$WORK/sandbox.id"
fi
docker inspect -f '{{.Config.Image}} {{.Image}}' "$(cat "$WORK/sandbox.id")" > "$WORK/evidence/sandbox.txt"
