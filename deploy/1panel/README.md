# 在 1Panel 上用 Docker 部署 HOJ，MySQL 装在容器外

> 本文只适用于旧版源码与镜像。这里的 JDK 8 和 Nacos 1.4.2 部署不能直接替换为新版 JAR。当前源码请看 [JDK 21 隔离部署和回退](../modern/README.md)。

适用于旧版 HOJ 源码、Linux x86_64 和 1Panel v2。示例把部署文件放到 `/opt/hoj`。MySQL 8.0 由宿主机系统服务或云数据库提供。Docker 运行前端、后端、判题、Nacos 和 Redis 缓存。

## 1. 准备部署文件

在有项目源码的机器上，用 JDK 8 和 Maven 3.9 构建两份 JAR，用 Node.js 22 构建前端。构建时使用当前工作区源码才能包含团队获奖、报名名单和个人中心等定制。以下命令在仓库根目录运行。

```bash
mvn -f hoj-springboot/pom.xml -pl DataBackup,JudgeServer -am -DskipTests package
frontend_build="$(mktemp -d)"
cp hoj-vue/{package.json,package-lock.json,babel.config.js,vue.config.js} "$frontend_build/"
cp -R hoj-vue/{public,src} "$frontend_build/"
# 旧锁文件引用多个旧镜像。只在临时构建目录替换域名，保留依赖版本和校验值。
node - "$frontend_build/package-lock.json" <<'JS'
const fs = require('node:fs');
const file = process.argv[2];
const mirrors = new Set(['registry.npm.taobao.org', 'registry.npmmirror.com', 'registry.nlark.com']);
const lock = JSON.parse(fs.readFileSync(file, 'utf8'), (key, value) => {
  if (key !== 'resolved' || typeof value !== 'string' || !value.startsWith('https://')) return value;
  const url = new URL(value);
  if (!mirrors.has(url.hostname)) return value;
  const name = url.pathname.split(/\/(?:download|-)\//)[0];
  const archive = url.pathname.split('/').pop();
  return 'https://registry.npmjs.org' + name + '/-/' + archive;
});
fs.writeFileSync(file, JSON.stringify(lock));
JS
(
  cd "$frontend_build"
  npm ci --legacy-peer-deps
  VUE_APP_LOCAL_ASSETS=true NODE_OPTIONS=--openssl-legacy-provider npm run build
)
```

在构建机暂存部署文件，再用 1Panel 的文件管理或 SCP 上传整个暂存目录的内容到服务器 `/opt/hoj`。

```bash
stage="$(mktemp -d)"
mkdir -p "$stage/artifacts/frontend" "$stage/artifacts/scrollBoard" "$stage/sql" "$stage/sandbox"
cp deploy/1panel/compose.yaml deploy/1panel/.env.example "$stage/"
cp hoj-springboot/DataBackup/target/hoj-backend-4.6.jar "$stage/artifacts/backend.jar"
cp hoj-springboot/JudgeServer/target/hoj-judgeServer-4.6.jar "$stage/artifacts/judge.jar"
cp -R "$frontend_build/dist/." "$stage/artifacts/frontend/"
cp -R hoj-scrollBoard/. "$stage/artifacts/scrollBoard/"
cp sqlAndsetting/{hoj.sql,nacos.sql,cpp23.sql} "$stage/sql/"
cp sandbox/Dockerfile.{cpp23,pch} sandbox/build-pch.sh "$stage/sandbox/"
printf '部署文件目录 %s\n' "$stage"
```

## 2. 准备容器外的 MySQL

- **MySQL 与 1Panel 同机**。原生安装 MySQL 8.0，启动系统的 `mysql` 或 `mysqld` 服务。将 `MYSQL_HOST` 填为服务器实际绑定的私网 IPv4，例如 `192.168.10.20`。MySQL 的 `bind-address` 应包含这个地址。容器里的 `127.0.0.1` 指向容器自身。宿主机防火墙只允许 HOJ 容器子网访问该地址的 3306。模板默认子网为 `172.30.80.0/24`，冲突时同时修改 `HOJ_SUBNET`、`HOJ_JUDGE_IP`、数据库授权和防火墙。 [MySQL 监听配置](https://dev.mysql.com/doc/refman/8.0/en/server-system-variables.html#sysvar_bind_address)
- **MySQL 在另一台服务器或云数据库**。将 `MYSQL_HOST` 填为数据库私网地址或私网域名。安全组只允许 HOJ 服务器的私网出口 IP，下面 SQL 的账号 Host 也应改成数据库实际看到的这个 IP。保留数据库服务端 TLS，并按数据库供应商要求配置 JVM 信任链。
- **全新安装**。用有建表、事件、触发器和存储过程权限的数据库管理员依次导入 `sql/hoj.sql` 和 `sql/nacos.sql`。两份脚本各自创建并选择数据库。先确认目标实例没有同名业务库。HOJ 的初始化 SQL 包含 `DROP TABLE`，也包含 `root@localhost` 的 DEFINER。云数据库若限制 DEFINER，需要在导入副本中换成该实例允许的数据库账号，并让它保留事件和例程的执行权限。
- **迁移当前 HOJ**。用已有 HOJ 数据库的完整备份恢复，保留事件、触发器和存储过程。把原部署的 `file/` 和 `testcase/` 一并复制到新服务器的 `/opt/hoj/data/`。提交记录和题面在数据库里，实际评测数据在 `testcase/`。已有 Nacos 网站配置需要保留时恢复 `nacos` 库；否则用 `nacos.sql` 初始化一个空的新库。保留备份并在测试实例上比对现有库与当前源码的结构差异，再应用增量。 [项目备份说明](../../docs/docs/deploy/how-to-backup.md)

全新实例的导入示例。若 MySQL 是远程实例，为两条命令补上实际的 `-h`、`-P` 和 TLS 参数。

```bash
cd /opt/hoj
mysql -u root -p < sql/hoj.sql
mysql -u root -p < sql/nacos.sql
```

迁移时，在旧服务器用 MySQL 客户端连接原实例导出。下面以原容器将 MySQL 映射到本机 `3308` 为例。在新实例确认目标库为空后，再使用数据库管理员导入 `hoj-migration.sql`，并复制 `file/` 和 `testcase/`。停写后取最终备份，避免切换期间丢失新增提交。

```bash
umask 077
mysqldump -h 127.0.0.1 -P 3308 -u root -p \
  --single-transaction --routines --events --triggers --no-tablespaces \
  --set-gtid-purged=OFF --databases hoj nacos > hoj-migration.sql
```

在数据库管理员会话中配置两个独立的服务账号。换掉示例密码；同机示例使用子网掩码授权，异机填实际来源 IP。确认 `event_scheduler` 在新实例上为 ON。如果是托管服务，从数据库参数面板启用。 [MySQL 账号 Host 写法](https://dev.mysql.com/doc/refman/8.0/en/account-names.html) · [事件调度器](https://dev.mysql.com/doc/refman/8.0/en/events-configuration.html)

```sql
CREATE USER 'hoj_app'@'172.30.80.0/255.255.255.0' IDENTIFIED BY 'REPLACE_HOJ_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE ON hoj.* TO 'hoj_app'@'172.30.80.0/255.255.255.0';

CREATE USER 'hoj_nacos'@'172.30.80.0/255.255.255.0' IDENTIFIED BY 'REPLACE_NACOS_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE ON nacos.* TO 'hoj_nacos'@'172.30.80.0/255.255.255.0';

SHOW VARIABLES LIKE 'event_scheduler';
```

Nacos 服务账号和 MySQL 账号是两组凭证。全新 Nacos 库还需要一个 Nacos 登录账号。用 `htpasswd` 生成 BCrypt 哈希（Debian/Ubuntu 软件包为 `apache2-utils`），输入准备写进 `.env` 的 `NACOS_PASSWORD`。从输出中复制第一个冒号后的完整哈希。

```bash
htpasswd -nBC 10 hoj_config_admin
```

```sql
INSERT INTO nacos.users (username, password, enabled)
VALUES ('hoj_config_admin', 'REPLACE_FULL_BCRYPT_HASH', TRUE);
INSERT INTO nacos.roles (username, role)
VALUES ('hoj_config_admin', 'ROLE_ADMIN');
```

迁移已有 Nacos 库时可直接在 `.env` 中填现有可用管理员账号。当前 HOJ 后端启动时会更新 `DEFAULT_GROUP` 下的 `hoj-prod.yml`，把外置 MySQL 的地址和端口传给判题服务。切换库地址或密码时先更新 `.env`，再重建后端、检查启动完成，最后重启判题。 [当前后端启动逻辑](../../hoj-springboot/DataBackup/src/main/java/top/hcode/hoj/config/StartupRunner.java) · [Nacos 1.4.2 镜像配置](https://raw.githubusercontent.com/nacos-group/nacos-docker/1.4.2/build/conf/application.properties)

## 3. 在服务器启动 Docker Compose

```bash
cd /opt/hoj
umask 077
cp -n .env.example .env
chmod 600 .env
```

编辑 `.env`，填写实际域名、MySQL 地址和步骤 2 的三组密码，并填入 Redis 密码、JWT 密钥、判题令牌、Nacos 认证密钥和内部身份值。可以为每项独立运行一次 `openssl rand -hex 32`。迁移旧实例时，若需保留当前登录状态，沿用原 JWT 密钥。仓库的变量名 `MYSQL_ROOT_PASSWORD` 由 Compose 映射为 `hoj_app` 的密码。

```bash
cd /opt/hoj
docker compose config --quiet
docker build --platform linux/amd64 -f sandbox/Dockerfile.cpp23 -t hoj-judge-cpp23:local sandbox
docker build --platform linux/amd64 --network=none --build-arg JUDGE_IMAGE=hoj-judge-cpp23:local -f sandbox/Dockerfile.pch -t hoj-judge-pch:local sandbox
docker compose up -d --wait --wait-timeout 300
docker compose ps
```

C++14、17、20、23 的普通和 O2 预编译头默认开启。编译产物复用仅适用于已启用 v2 持久化派单的普通模式提交。本配置不会自动迁移旧版队列。

该流程从 SSH 执行，1Panel 的 **容器 → 编排** 可以查看项目和日志。希望由 1Panel 界面管理启停时，在 **容器 → 编排 → 创建编排** 使用同一份配置与相同环境变量；首次启动选择一种入口。绝对挂载路径仍指向 `/opt/hoj`。Compose 配置只有 Redis、Nacos、backend、judge 和 frontend 五个服务。 [1Panel 编排文档](https://1panel-dev.github.io/docs/v2/user_manual/containers/compose/)

判题容器通过健康检查后，在外置 MySQL 的 `hoj` 库启用两种 C++23 语言。将下面命令的连接参数替换为实际数据库管理员参数。

```bash
mysql -u root -p hoj < /opt/hoj/sql/cpp23.sql
```

如果 Redis 也要求使用容器外实例，在启动前删去 Compose 的 `redis` 服务段和 `backend.depends_on.redis`，把 `backend.environment.REDIS_HOST`、`REDIS_PORT` 改为原生 Redis 的私网地址和端口，`REDIS_PASSWORD` 填该实例的密码。若服务器部署时已经运行过 Redis 容器，修改前先确认旧缓存的数据迁移需求。

## 4. 用 1Panel 绑定域名

1. 将域名解析到 1Panel 服务器。在 1Panel 安装 OpenResty，然后打开 **网站 → 创建网站 → 反向代理**。 [1Panel 创建网站](https://1panel-dev.github.io/docs/v2/user_manual/websites/website_create/#3)
2. 主域名填 `oj.example.com`，代理地址填 `http://127.0.0.1:8066`。该地址适用于主机网络模式的 OpenResty。若 OpenResty 使用独立 Docker 网络，把它加入 HOJ 的 `hoj_default` 网络，并把代理地址填成 `http://frontend:80`。配置持久化网络连接，以便 OpenResty 重建后仍能访问。
3. 在网站设置中启用 HTTPS。外层 OpenResty 处理证书，HOJ 内层 Nginx 继续用 HTTP。代理整个站点，`/api` 由 HOJ 内层 Nginx 转发。题目压缩包上传报 413 时，把 1Panel 站点的请求体上限调到实际需要的大小。公网访问只需要 HTTP/HTTPS。MySQL、Redis、Nacos 和判题端口留在私网、回环或 Docker 网络中。

## 5. 验收和排错

```bash
cd /opt/hoj
docker compose ps
curl -fsS http://127.0.0.1:8066/api/get-website-config
docker compose exec judge curl -fsS http://127.0.0.1:8088/version
docker compose exec judge /usr/local/hoj-gcc14/bin/hoj-g++ --version
```

- 从域名打开首页、题目页和后台。全新库使用项目自带的 `root / hoj123456` 登录，随后在「我的设置」改密码。迁移库使用原有管理员账号。 [项目部署文档](../../docs/docs/deploy/docker.md)
- 选一道有评测数据的题，用 C++23 和 C++23 With O2 分别提交，在评测页确认结果。可以各提交一次正确和错误的样例代码验证判题结果。
- 若出现 502，先在服务器本机运行 API 检查，再看 `docker compose logs --tail=150 frontend backend`。若 Nacos 或判题启动失败，查 `docker compose logs --tail=150 nacos backend judge`。遇到 MySQL `Access denied` 先核对数据库实际看到的来源 IP、账号 Host、密码与 TLS 配置；遇到连接超时先核对监听地址、路由和防火墙。
- 备份 `hoj`、`nacos`、`data/file`、`data/testcase`、部署配置和密钥。数据库备份应包含 routines、events 和 triggers。更新前保留前后端产物与数据库备份，更新 JAR 后用 `docker compose up -d --force-recreate backend judge frontend` 重新加载。单独换前端时保留现有后端和数据库配置。
