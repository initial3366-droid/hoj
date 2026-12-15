#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
out=${1:-"$root/hoj-vue/dist"}
[[ "$out" = /* ]] || out="$PWD/$out"
app="$root/hoj-vue"
if [[ "${FRESH_WEB:-0}" == 1 || ! -x "$app/node_modules/.bin/vue-cli-service" ]]; then
  tmp=$(mktemp -d "${TMPDIR:-/tmp}/hoj-vue-build.XXXXXX")
  trap 'rm -rf "$tmp"' EXIT
  mkdir "$tmp/app"
  cp -R "$app"/{package.json,package-lock.json,public,src,babel.config.js,vue.config.js} "$tmp/app/"
  app="$tmp/app"
  (cd "$app"; npm ci --legacy-peer-deps --prefer-offline --no-audit --no-fund)
fi
(cd "$app"; VUE_APP_LOCAL_ASSETS=true npm run build -- --dest "$out")
test -f "$out/index.html"
test ! -e "$out/submissions"
