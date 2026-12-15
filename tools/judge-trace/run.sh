#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
src="$root/tools/judge-trace"
out=$(mktemp -d "${TMPDIR:-/tmp}/hoj-trace.XXXXXX")
echo "Artifacts: $out"
cd "$out"
for module in DataBackup JudgeServer; do
  mkdir "$module"
  jarfiles=("$root/hoj-springboot/$module/target/"*.jar)
  shasum -a 256 "${jarfiles[0]}" >> sha256.txt
  (cd "$module" && "$JAVA_HOME/bin/jar" xf "${jarfiles[0]}" BOOT-INF)
done
cp="DataBackup/BOOT-INF/classes:JudgeServer/BOOT-INF/classes:DataBackup/BOOT-INF/lib/*:JudgeServer/BOOT-INF/lib/*"
"$JAVA_HOME/bin/javac" -proc:none -cp "$cp" -d . "$src/JudgeFlow.java"
echo '<configuration><appender name="C" class="ch.qos.logback.core.ConsoleAppender"><encoder><pattern>%msg%n</pattern></encoder></appender><root level="WARN"><appender-ref ref="C"/></root><logger name="hoj" level="INFO"/></configuration>' > logback.xml
"$JAVA_HOME/bin/java" -cp ".:$cp" JudgeFlow > flow.log 2>&1 || { tail -40 flow.log; exit 1; }
grep -E '^judge_trace|^PASS ' flow.log
python3 "$src/report.py" --fixture flow.log > report.json
git -C "$root" rev-parse HEAD > revision.txt
git -C "$root" diff --stat -- hoj-springboot >> revision.txt
rm -rf "$out/DataBackup" "$out/JudgeServer"
echo "Verified report: $out/report.json"
