#!/usr/bin/env bash
# Assemble only binaries and deployment files that have passed the E2E runner.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
site=$(cd "${1:?Provide the verified site directory}" && pwd)
evidence="$(dirname "$site")/evidence"
destination=${2:?Provide a new output directory}
[[ "$destination" = /* ]] || destination="$PWD/$destination"
cd "$root"
[[ -f "$evidence/stages.json" && -f "$evidence/verification.json" && -f "$evidence/browser.json" && -f "$evidence/rollback.json" ]]
[[ -f "$evidence/ui.json" && -f "$site/index.html" && ! -e "$site/submissions" ]]
shasum -a 256 -c "$evidence/sha256.txt"
(cd "$site"; shasum -a 256 -c "$evidence/site.sha256" > /dev/null)
mkdir "$destination"
mkdir "$destination"/{artifacts,sql,sandbox}
cp deploy/modern/{.env.example,compose.yaml,compose.arm64.yaml,README.md} "$destination/"
cp sqlAndsetting/migrations/V5_0_*.sql "$destination/sql/"
cp sandbox/Dockerfile.{cpp23,pch} sandbox/build-pch.sh "$destination/sandbox/"
cp hoj-springboot/DataBackup/target/*.jar "$destination/artifacts/backend.jar"
cp hoj-springboot/JudgeServer/target/*.jar "$destination/artifacts/judge.jar"
cp -R "$site" "$destination/artifacts/frontend"
cp -R hoj-scrollBoard "$destination/artifacts/scrollBoard"
cd "$destination"
find artifacts -name .DS_Store -delete
(cd artifacts/frontend; find . -type f -exec shasum -a 256 {} + | LC_ALL=C sort) | diff - "$evidence/site.sha256"
(
  export MYSQL_HOST=db MYSQL_USERNAME=hoj_app HOJ_DB_PASSWORD=placeholder REDIS_PASSWORD=placeholder
  export JUDGE_TOKEN=placeholder JWT_TOKEN_SECRET=placeholder HOJ_DATA_DIRECTORY=/tmp/example
  export HOJ_ARM64_IMAGE=example:arm64
  docker compose -f compose.yaml config -q
  docker compose -f compose.yaml -f compose.arm64.yaml config -q
)
find . -type f ! -name SHA256SUMS -exec shasum -a 256 {} + | LC_ALL=C sort > SHA256SUMS
shasum -a 256 -c SHA256SUMS >/dev/null
echo "Verified package in $destination"
