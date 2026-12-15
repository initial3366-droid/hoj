#!/usr/bin/env bash
set -euo pipefail
suite=$(cd "$(dirname "$0")" && pwd)
export ROOT=$(cd "${BENCH_ROOT:-$suite/../..}" && pwd)
export PATH="${JAVA_HOME:?Set JDK 21}/bin:$PATH"
export WORK=$(mktemp -d /tmp/hoj-bench.XXXXXX)
mkdir "$WORK/evidence"
echo "$WORK/evidence"
trap 'bash "$suite/cleanup.sh"' EXIT
cd "$ROOT"
python3 - <<'CHECK'
import socket
if not __debug__: raise SystemExit("Enable assertions")
for port in (29306,29379,29505,29088,29688):
    with socket.socket() as sock:
        sock.setsockopt(socket.SOL_SOCKET,socket.SO_REUSEADDR,1)
        sock.bind(('127.0.0.1',port))
CHECK
shasum -a 256 hoj-springboot/{DataBackup,JudgeServer}/target/*.jar "$suite/benchmark.py" > "$WORK/evidence/sha256.txt"
if [[ "${BENCH_JUDGE_ONLY:-false}" == true ]]; then
  shasum -a 256 "$suite/judge_benchmark.py" >> "$WORK/evidence/sha256.txt"
fi
if [[ -n "${BENCH_LANGUAGES:-}" ]]; then
  shasum -a 256 "$suite/language_benchmark.py" >> "$WORK/evidence/sha256.txt"
fi
source "$suite/infra.sh"
db hoj < "$suite/seed.sql"
bash "$suite/start.sh" &
for n in {1..90}; do
  if curl -fsS http://127.0.0.1:29088/version >/dev/null 2>&1 &&
     curl -fsS http://127.0.0.1:29688/api/get-website-config >/dev/null 2>&1; then break; fi
  sleep 1
done
python3 -u "$suite/benchmark.py"
grep -h 'judge_trace id=' "$WORK"/logs/*/application.log > "$WORK/evidence/events.log"
python3 "$suite/../judge-trace/report.py" "$WORK/evidence/events.log" > "$WORK/evidence/stages.json"
