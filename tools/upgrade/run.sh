#!/usr/bin/env bash
set -euo pipefail
export ROOT=$(cd "$(dirname "$0")/../.." && pwd)
cd "$ROOT"
: "${JAVA_HOME:?Use JDK 21}"
export PATH="$JAVA_HOME/bin:$PATH"
export WORK=$(mktemp -d /tmp/hoj-upgrade.XXXXXX)
echo "Artifacts in $WORK/evidence"
mkdir "$WORK/evidence"
trap 'bash tools/upgrade/cleanup.sh' EXIT
python3 - <<'CHECK'
import socket
import sys
if not __debug__:
    sys.exit('Run Python without optimization so E2E assertions are active')
for port in (29306,29379,29505,29088,29688,29689):
    with socket.socket() as s:
        s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        s.bind(('127.0.0.1',port))
CHECK
if [[ "${SKIP_BUILD:-0}" != 1 ]]; then
  mvn -B -ntp -f hoj-springboot/pom.xml clean package > "$WORK/evidence/build.log"
  bash tools/upgrade/build-web.sh "$WORK/site" > "$WORK/evidence/web.log"
else
  cp -R "${HOJ_BUILT_SITE:?Provide the verified hoj-vue site directory}" "$WORK/site"
fi
shasum -a 256 hoj-springboot/{DataBackup,JudgeServer}/target/*.jar "$WORK/site/index.html" > "$WORK/evidence/sha256.txt"
(cd "$WORK/site"; find . -type f ! -name .DS_Store -exec shasum -a 256 {} + | LC_ALL=C sort) > "$WORK/evidence/site.sha256"
python3 tools/upgrade/check-ui.py
git rev-parse HEAD > "$WORK/evidence/revision.txt"
git diff --stat >> "$WORK/evidence/revision.txt"
export HOJ_DURABLE_HEALTH_MS=1000 HOJ_DURABLE_WARN_SECONDS=1
source tools/upgrade/infra.sh
db hoj < tools/upgrade/seed.sql
{
  java -version 2>&1
  mysql --version
  node --version
  docker inspect -f '{{.Config.Image}} {{.Image}}' "$(cat "$WORK/redis.id")" "$(cat "$WORK/sandbox.id")"
} > "$WORK/evidence/runtime.txt"
bash tools/upgrade/start.sh &
for i in {1..90}; do
  if curl -fsS http://127.0.0.1:29088/version >/dev/null 2>&1 &&
     curl -fsS http://127.0.0.1:29688/api/get-website-config >/dev/null 2>&1; then break; fi
  sleep 1
done
curl -fsS http://127.0.0.1:29088/version >/dev/null
curl -fsS http://127.0.0.1:29688/api/get-website-config >/dev/null
python3 tools/upgrade/verify.py
if grep -Eq 'Deadlock found|BadSqlGrammarException|Unexpected error occurred in scheduled task' "$WORK"/logs/DataBackup*/error.log; then
  echo "Unexpected database or scheduler failure" >&2
  exit 1
fi
grep -h 'judge_health ' "$WORK"/logs/DataBackup*/application.log > "$WORK/evidence/health.log"
grep -q 'reason=LeaseExpired' "$WORK/evidence/health.log"
grep -q 'exhausted=true' "$WORK/evidence/health.log"
grep -Eq 'delayed=[1-9]' "$WORK/evidence/health.log"
grep -Eq 'inconsistent_nodes=[1-9]' "$WORK/evidence/health.log"
python3 tools/upgrade/browser.py
python3 tools/upgrade/rollback.py
python3 tools/context-audit/check_contracts.py > "$WORK/evidence/contracts.json"
grep -h 'judge_trace id=' "$WORK"/logs/*/application.log > "$WORK/evidence/events.log"
python3 tools/judge-trace/report.py "$WORK/evidence/events.log" > "$WORK/evidence/stages.json"
echo "Verified. See $WORK/evidence"
