#!/usr/bin/env bash
set -euo pipefail
export ROOT=$(cd "$(dirname "$0")/../.." && pwd)
cd "$ROOT"
: "${JAVA_HOME:?Use JDK 21}"
export PATH="$JAVA_HOME/bin:$PATH" HOJ_HEURISTIC_E2E=1
command -v redis-server >/dev/null || command -v docker >/dev/null
export WORK=$(mktemp -d /tmp/hoj-heuristic-e2e.XXXXXX)
echo "Artifacts in $WORK/evidence"
mkdir "$WORK/evidence"
cleanup() {
  if [[ -s "$WORK/redis.pid" ]]; then kill "$(cat "$WORK/redis.pid")" || true; fi
  bash tools/upgrade/cleanup.sh
}
trap cleanup EXIT
python3 - <<'PY'
import socket
import os
ports = [29306, 29379, 29688]
if os.getenv('HEURISTIC_SANDBOX') == '1':
    ports.extend([29505, 29088])
for port in ports:
    with socket.socket() as sock:
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        sock.bind(('127.0.0.1', port))
PY
bash tools/upgrade/build-web.sh "$WORK/site" > "$WORK/evidence/build.log"
if [[ "${HEURISTIC_SANDBOX:-0}" == 1 ]]; then
  # The judge writes locally and the sandbox reads the same files via its read-only bind mount.
  export HOJ_HEURISTIC_E2E=0 HOJ_JUDGE_WORK_DIR="$WORK/cases/.judge"
fi
source tools/upgrade/infra.sh
db hoj -e 'ALTER TABLE problem DROP COLUMN is_heuristic, DROP COLUMN heuristic_intro, DROP COLUMN heuristic_start_time, DROP COLUMN heuristic_end_time'
db hoj -e 'ALTER TABLE judge DROP COLUMN heuristic_score; ALTER TABLE judge_case DROP COLUMN heuristic_score'
for pass in 1 2; do
  db hoj < sqlAndsetting/migrations/V5_0_3__heuristic.sql
  db hoj < sqlAndsetting/migrations/V5_0_4__heuristic_schedule.sql
  db hoj < sqlAndsetting/migrations/V5_0_5__heuristic_precision.sql
done
db hoj < tools/upgrade/seed.sql
bash tools/upgrade/start.sh DataBackup &
for i in {1..90}; do
  if curl -fsS http://127.0.0.1:29688/api/get-website-config >/dev/null 2>&1; then break; fi
  sleep 1
done
python3 tools/heuristic/verify.py | tee "$WORK/evidence/verification.log"
