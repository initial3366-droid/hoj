#!/usr/bin/env bash
# Stop only processes created under this fixture workspace.
set +e
for m in DataBackup DataBackup-peer JudgeServer; do
  if [[ -s "$WORK/$m.pid" ]]; then
    pid=$(cat "$WORK/$m.pid")
    if ps -p "$pid" -o args= | grep -Fq "$ROOT/hoj-springboot/${m%-peer}/target/"; then kill "$pid"; fi
  fi
done
for c in sandbox redis; do
  if [[ -s "$WORK/$c.id" ]]; then docker unpause "$(cat "$WORK/$c.id")" >/dev/null 2>&1 || true; docker stop -t 2 "$(cat "$WORK/$c.id")" >/dev/null; fi
done
if [[ -s "$WORK/db.pid" ]]; then
  pid=$(cat "$WORK/db.pid")
  if ps -p "$pid" -o args= | grep -Fq -- "--datadir=$WORK/db"; then kill "$pid"; fi
fi
