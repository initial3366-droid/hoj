#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
container=$(docker run -d --network none -e MYSQL_ALLOW_EMPTY_PASSWORD=yes \
  -e MYSQL_ROOT_HOST=localhost mysql:8.0)
trap 'docker rm -f "$container" >/dev/null' EXIT

mysql() {
  docker exec -i "$container" mysql -uroot -NB "$@"
}

for attempt in {1..60}; do
  if docker exec "$container" mysqladmin -uroot -h 127.0.0.1 ping --silent >/dev/null 2>&1; then
    break
  fi
  sleep 1
done

mysql < sqlAndsetting/hoj.sql
expected=$'-1,0,1'
initial=$(mysql hoj <<'SQL'
SET GLOBAL event_scheduler = OFF;
SET foreign_key_checks = 0;
INSERT INTO contest (id,uid,auth,start_time,end_time) VALUES
  (900001,'audit',0,NOW()+INTERVAL 1 DAY,NOW()+INTERVAL 2 DAY),
  (900002,'audit',0,NOW()-INTERVAL 1 DAY,NOW()+INTERVAL 1 DAY),
  (900003,'audit',0,NOW()-INTERVAL 2 DAY,NOW()-INTERVAL 1 DAY);
SELECT GROUP_CONCAT(status ORDER BY id) FROM contest WHERE uid='audit';
SQL
)
[[ "$initial" == "$expected" ]]
mysql hoj -e "UPDATE contest SET status=99 WHERE uid='audit'; CALL contest_status()"
query="SELECT GROUP_CONCAT(status ORDER BY id) FROM contest WHERE uid='audit'"
recomputed=$(mysql hoj -e "$query")
[[ "$recomputed" == "$expected" ]]
mysql hoj -e "UPDATE contest SET status=99 WHERE uid='audit'; SET GLOBAL event_scheduler=ON"
for attempt in {1..15}; do
  scheduled=$(mysql hoj -e "$query")
  [[ "$scheduled" == "$expected" ]] && break
  sleep 1
done
[[ "$scheduled" == "$expected" ]]
printf '{"bootstrap":"pass","insert_trigger":"%s","procedure":"%s","scheduled_update":"%s"}\n' \
  "$initial" "$recomputed" "$scheduled"
