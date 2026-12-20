# JDK 21 隔离部署与回退

这是单判题节点、外部 MySQL、独立 Redis 的预发布模板。适合先在隔离副本演练。业务服务和判题服务使用 JDK 21，只有沙盒容器需要特权。示例仅将前端绑定到本机 18066。默认沙盒使用 Linux amd64。ARM64 主机可使用下述覆盖文件。请放在受控的隔离宿主机上，勿暴露 5050。当前模板关闭远程评测和 Nacos，依赖 Nacos 的后台动态配置持久化和启动升级逻辑没有覆盖。老的 1Panel 镜像不能直接套用。

## 文件与配置

预发布包已包含以下文件。由源码生成时，先在项目根目录执行构建和验收，使用 `bash tools/upgrade/package.sh <验证目录>/site <新的输出目录>` 组装。

- `artifacts/backend.jar` 和 `artifacts/judge.jar` 来自同一轮 Maven 构建。文件版本仍沿用 4.6，请按 SHA-256 区分版本。
- `artifacts/frontend` 由原有 `hoj-vue` 单独构建，前台与管理后台共用此站点。滚榜沿用 `artifacts/scrollBoard`。使用全新的静态目录进行切换，避免遗留的 `submissions/index.html` 抢先响应预览链接。
- `sql/V5_0_1__durable_judge.sql` 仅增加任务与榜单版本表，重跑时保留已有行。
- `sql/V5_0_2__query_indexes.sql` 为评测列表、日期统计、近期通过榜增加三个索引。MySQL 8 使用在线 DDL，仍需预留磁盘和元数据锁等待时间。脚本按索引名跳过已有项，执行前用 SHOW INDEX 核对同名索引定义。
- `sql/V5_0_3__heuristic.sql` 为题目增加启发式评测标记。已有题目默认归入普通题库。升级后端和判题服务前执行，重复执行会保留已标记的题目。
- `sql/V5_0_4__heuristic_schedule.sql` 增加独立介绍和起止时间。升级后端和判题服务前执行，旧题未设时间时保持开放。
- `sql/V5_0_5__heuristic_precision.sql` 为提交和测试点增加四位小数成绩。先升级数据库，再同步升级后端和判题服务。历史成绩未重判时仍读取原整数。
- `compose.yaml`、`.env.example` 和现有的沙盒构建文件供隔离环境使用。默认使用本机构建的 hoj-judge-pch:local。先构建支持 C++23 的基础镜像，再构建预编译头。

```bash
docker build --platform linux/amd64 -f sandbox/Dockerfile.cpp23 -t hoj-judge-cpp23:local sandbox
docker build --platform linux/amd64 --network=none --build-arg JUDGE_IMAGE=hoj-judge-cpp23:local -f sandbox/Dockerfile.pch -t hoj-judge-pch:local sandbox
```

在解包目录核对文件并准备独立配置。

```bash
shasum -a 256 -c SHA256SUMS
cp -n .env.example .env
chmod 600 .env
```

设置容器可达的 MYSQL_HOST、端口、库名、最小权限的业务账号及 HOJ_DB_PASSWORD。镜像变量 MYSQL_ROOT_PASSWORD 只沿用配置名，映射的是业务账号的口令。REDIS_PASSWORD、JUDGE_TOKEN 和 JWT_TOKEN_SECRET 分别使用独立随机值，例如各运行一次 `openssl rand -hex 48`。HOJ_DATA_DIRECTORY 填绝对路径，准备独立的 testcase、file、log/backend、judge/run、judge/spj、judge/interactive 子目录。从原系统复制测试数据及附件到副本，确保目录权限正确。镜像标签可变，正式发布前固定实际验证过的镜像摘要。

## 可选 ARM64 原生沙盒

Apple Silicon 等 ARM64 主机使用 amd64 镜像会引入跨架构执行开销。确认 Docker 宿主架构为 ARM64 后，可在预发布环境改用同架构的判题工具链。覆盖文件仅替换沙盒镜像、执行命令及判题端的 Python 版本和语言描述。不修改判题槽位、时限和测试数据。

本机测试使用已存在的私有镜像 `qoj-go-judge:1.12.1`，镜像 ID 为 `sha256:5d73b416e40357fda4ee52f8fac104bfd2a444abd604e79da23e9abb8855a1f9`。它不随 ZIP 分发，名称也不代表可从公共仓库下载。只使用经过验证的本机受信任镜像。覆盖文件不会拉取陌生同名镜像。需要 /usr/local/bin/go-judge、curl、GCC/G++ 12.2、OpenJDK 17 和 CPython 3.11。仅验证 C、C++17、Python3、Java。此镜像与原版语言集合和版本不完全相同，不能直接用于仍依赖其他语言的比赛。跨架构还可能改变浮点数、汇编、耗时及内存表现。先回放原题，校验题目允许语言、标准答案和时空限制，整场比赛使用一致的工具链。

在 .env 指定 HOJ_ARM64_IMAGE 后，后续所有 compose 命令使用相同的一对 -f 参数。下面示例的镜像名仅限已有该镜像的本机。

```bash
docker image inspect qoj-go-judge:1.12.1 --format '{{.Architecture}} {{.Id}}'
docker compose -f compose.yaml -f compose.arm64.yaml config -q
docker compose -f compose.yaml -f compose.arm64.yaml up -d
```

切回原镜像前先停止新提交、排空在途任务，再只使用 compose.yaml 重新创建沙盒和判题端。切换架构无需数据迁移。

## 升级开关和兼容性

- JWT 使用 HS512，JWT_TOKEN_SECRET 必须是 Base64 可解码的随机密钥，解码后至少 64 字节。`openssl rand -hex 48` 的输出满足长度要求。全部 API 节点必须使用同一值。新版会话采用新的 Redis 键和会话标识，切换时需要重新登录。避免新旧认证节点混用，共用 Redis 的旧节点无法互相撤销会话。轮换密钥时一并切换所有节点。
- HOJ_PASSWORD_UPGRADE 默认 false，旧格式账号和新账号仍按原方式写入，已迁移密码仍然可读且不会降级。确认每个 API 节点与备用回退包都可读取新哈希、user_info.password 至少为 VARCHAR(82) 后，统一设为 true。新注册、导入、改密和成功登录的旧账号将使用 PBKDF2-HMAC-SHA256、16 字节随机盐、60 万次迭代。预留批量开户的 CPU 时间。首次启用前在副本验证登录、找回密码和会话撤销。关闭开关不会还原旧哈希，已迁移的用户无法登录仅支持 MD5 的旧程序。
- HOJ_COMPILE_REUSE 在本模板默认启用。本地 v2 普通判题模式中，有编译步骤的语言首次尝试可在同用户、同比赛、同题和用例版本、同编译配置、同源码内复用编译文件。并发相同请求共用一次成功编译，各用例独立执行。缓存上限为 16 项，每项不超过 8 MiB，有效期 30 秒。正在使用的文件在最后一次使用结束后释放。每次继续运行测试点。重判、重试、额外文件、文件 IO 和特殊模式不复用。时间相关宏只做保守筛查，无法穷举所有受编译环境影响的代码。严格要求逐次重新编译或切换编译环境时设为 false。开关作用于判题节点，包括已启用 v2 的比赛。
- HOJ_CPP_PCH 默认启用。C++14、17、20、23 的普通版与 O2 使用独立目录。只处理开头直接包含 bits/stdc++.h 且没有额外源文件的程序。宏前缀或缺少适配的预编译头时由 GCC 正常编译。旧变量 HOJ_CPP17_PCH 仍可单独开启普通 C++17。禁用全部加速需关闭两个 PCH 变量和编译复用。没有编译步骤的 PHP、Ruby、Node 和 V8 只复用解析后的固定运行命令，仍逐点执行。
- 镜像若包含 Go，构建时预热常用标准库。判题时每次编译独立复制到临时工作区，不会写回公共缓存。没有缓存时使用本次提交的临时目录。Rust 链接时去掉调试段，Java 只调整编译器的 JVM 参数。
- 上述开关相互独立。按需修改 .env 并重新创建对应服务。生产发布前应另行验证多机和真实比赛负载。

### 可选的 ARM64 编译加速

保留 2 个槽位和各 512 MiB JVM 堆。以下命令以已验证的本机基础镜像为例。在解包目录或源码根目录执行，构建上下文使用 sandbox 目录。构建会验证 GCC 确实加载了预编译头。基础镜像、架构或工具链变化后重新构建，禁止跨版本拷贝头文件。

```bash
docker image inspect qoj-go-judge:1.12.1 --format '{{.Architecture}} {{.Id}}'
docker build --pull=false --network=none --build-arg JUDGE_IMAGE=qoj-go-judge:1.12.1 -t hoj-local-pch:judge-e0ftze -f sandbox/Dockerfile.pch sandbox
```

在隔离副本的 .env 中设 HOJ_ARM64_IMAGE=hoj-local-pch:judge-e0ftze、HOJ_CPP_PCH=true，继续使用上文 ARM64 覆盖文件。比赛使用该复用功能需要启用 v2 比赛派单。不要在比赛期间修改编译策略。恢复原策略时排空队列，关闭这两个编译开关并恢复之前的镜像，重建沙盒与判题服务。JAR、测试数据与前端无需为开关单独替换。

## 迁移与启用

1. 备份并实际验证恢复。先在脱敏的同版本旧库副本检查历史变更、重复题号、缺失或重复的比赛关联记录。不要向已有数据库导入源码中的 `hoj.sql`，其中含删表操作。空库初始化需单独使用源码脚本并更换初始管理员密码。
2. 仅在目标副本执行增量脚本，使用具有建表和索引变更权限的迁移账号。下面的命令通过交互输入密码，数据库地址和库名需与配置一致。
3. 核对两张表的结构和索引。本模板默认启用普通提交和比赛持久化。已有环境需确认 HOJ_DURABLE_CONTESTS=true。比赛开关作用于整个实例，所有副本须一致，只在无进行中比赛、无在途任务时切换。应用本身默认关闭持久化，外部环境需显式配置 HOJ_DURABLE_ENABLED。
4. 起服务后用真实题目验证登录、提交、用例、计分、附件和滚榜。确认健康检查、错误日志、队列与权限均正常后，才考虑接入反向代理。不要把演练实例接入正在使用的判题节点注册表。

```bash
mysql -h DB_HOST -P 3306 -u MIGRATION_USER -p DB_NAME < sql/V5_0_1__durable_judge.sql
mysql -h DB_HOST -P 3306 -u MIGRATION_USER -p DB_NAME < sql/V5_0_2__query_indexes.sql
mysql -h DB_HOST -P 3306 -u MIGRATION_USER -p DB_NAME < sql/V5_0_3__heuristic.sql
mysql -h DB_HOST -P 3306 -u MIGRATION_USER -p DB_NAME < sql/V5_0_4__heuristic_schedule.sql
mysql -h DB_HOST -P 3306 -u MIGRATION_USER -p DB_NAME < sql/V5_0_5__heuristic_precision.sql
docker compose config -q
docker compose up -d
docker compose ps
curl -fsS http://127.0.0.1:18066/api/get-website-config
curl -fsS http://127.0.0.1:18066/status
```

## 监控与回退

业务日志中的 `judge_health` 记录超时积压数、槽位异常节点数、租约回收和重试耗尽。默认每 30 秒检查一次，统计到期后等待至少 60 秒的 READY。可通过业务进程环境变量 HOJ_DURABLE_HEALTH_MS 和 HOJ_DURABLE_WARN_SECONDS 调整。槽位不足以覆盖运行中的 v2 任务、超出节点上限会告警。v1 也可合法占用槽位，多出的占用需要与旧队列核对。日志未接入任何外部通知渠道。重试耗尽后先排查节点，再走原管理后台重判，不直接修改任务状态。

```sql
SELECT state, COUNT(*), MIN(next_run_at), MIN(lease_until) FROM judge_task GROUP BY state;
SELECT submit_id,generation,attempt,error_type FROM judge_task WHERE state='FAILED';
SELECT id,task_number,max_task_number FROM judge_server;
```

- 如出现持续积压、计分不一致、封榜异常，暂停新提交和重判。保存日志与数据库快照。先确认没有正在进行的比赛。
- 设 `HOJ_DURABLE_ACCEPT=false`，保留 `HOJ_DURABLE_ENABLED=true`，再执行 `docker compose up -d --no-deps backend`。新提交走 Redis/v1，原调度器继续收尾。已中断的请求需等租约到期。禁止把在途任务批量复制到旧队列。
- 检查 READY 和 RUNNING 均为零，FAILED 逐单核对，核对用例、榜单及槽位。若需回退旧二进制，先确认账号格式兼容并排空两条队列，配套还原原有镜像、配置和前端，保留增量表及新产生的业务数据。不要用旧快照直接覆盖新提交。新版内切回 Redis/v1 和回退整套旧镜像是两种不同演练，后者仍待验证。
- 前端如需回退，将静态目录切换到上一份已验证的原站产物。预览链接 `/submissions/` 和 `/submissions/?id=123` 由原站路由分别转至 `/status` 和 `/submission-detail/123`。反向代理需为页面深链接保留 SPA 回退。
