#!/usr/bin/env bash
set -eu
export SPRING_PROFILES_ACTIVE=prod,standalone
export HOJ_CONFIG_IMPORT=optional:classpath:standalone.properties
export SPRING_CLOUD_NACOS_CONFIG_ENABLED=false SPRING_CLOUD_NACOS_DISCOVERY_ENABLED=false
export SPRING_CLOUD_NACOS_CONFIG_IMPORTCHECK_ENABLED=false
export SERVER_ADDRESS=127.0.0.1
cd "$WORK"
if [[ $# == 0 ]]; then set -- DataBackup JudgeServer; fi
for module in "$@"; do
  label="$module${INSTANCE_SUFFIX:-}"
  LOGGING_FILE_PATH="$WORK/logs/$label" "$JAVA_HOME/bin/java" -Xmx512m -jar "$ROOT/hoj-springboot/$module/target/"*.jar > "$label.log" 2>&1 &
  echo $! > "$label.pid"
done
wait
