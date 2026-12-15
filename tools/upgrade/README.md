# 升级验证计划

要覆盖的故障和约束

- 数据库提交回滚、重复入队、Redis 不可用、节点无容量、重启后租约过期、同时认领、续约中断、超时、响应丢失、异常重试耗尽。
- 重判和晚到结果竞争、人工改判、取消、重复关联记录、更新用例失败、ACM 罚时与 OI 分值、榜单缓存及封榜规则。
- JDK 与 Jakarta 迁移后编译、配置加载、登录鉴权、分页、数据库驱动、沙盒请求与静态资源路径。
- 新旧路由切换、权限不足、缺少用例、状态轮询、移动端与桌面显示、API 错误时退出加载状态。

双实例故障清单

- 无空闲槽位时任务被丢弃、提前增加尝试次数或越过并发上限。
- 两个业务进程同时认领，重复执行或重复计分，节点计数未归零。
- 已提交任务因 Redis 暂停无法执行，或恢复后旧队列再次处理。
- 判题节点停机时无限重试、错记通过、遗留用例或占用槽位，节点恢复后不能重判。

## 如何复验

从仓库根目录执行。需要 JAVA_HOME 指向 JDK 21，Maven 3.9、Node 22、npm、Python 3.10 以上、OpenSSL、shasum、MySQL 8.4 客户端和服务端命令、Docker 及 Compose。使用非 root 本地账号。准备好 Python 依赖和浏览器，本轮使用 requests 2.34.2、Playwright 1.62.0。已有 Chromium 时可设置 CHROMIUM_PATH。

```bash
python3 -m pip install requests playwright pymysql
python3 -m playwright install chromium
FRESH_WEB=1 bash tools/upgrade/run.sh
bash tools/judge-trace/run.sh
```

- 运行器占用回环端口 29306、29379、29505、29088、29688、29689。每次在 /tmp 下新建独立目录，MySQL 使用新数据目录和独有套接字，Redis 使用 redis:7-alpine，沙盒运行现有 linux/amd64 判题镜像并需要 Docker 特权。请在可运行受信任测试代码的隔离环境执行。运行器不连接原有数据库、Nacos 或第三方 OJ。
- 执行迁移两次，创建一次性用户、比赛和 C 语言题目。通过真实 HTTP 登录、提交并检查结果，用数据库核对并注入故障。主动终止临时业务进程是恢复演练的一部分，日志中的 Killed 字样本身不代表失败。浏览器通过原站访问同源 API。运行完成会停止临时进程和容器，保留工作目录供复查。仅归档 evidence，勿分发数据库和原始服务日志。
- 使用 FRESH_WEB=1 时，在临时目录复制现有 hoj-vue 源码，直接按仓库锁文件执行 npm ci --legacy-peer-deps，使用 Node 22 和 Webpack 5。已装依赖时可省略。旧工程默认跳过需要真实数据库、外部 OJ 的历史 Surefire 套件。
- 末行 Verified 指向 evidence 目录。verification.json 和 rollback.json 保存提交、榜单、重试、双进程、回退断言。browser.json、desktop.png 和 mobile.png 保存页面证据。events.log 和 stages.json 为判题时间线。sha256.txt、site.sha256、runtime.txt 用于核验构建和运行版本。revision.txt 仅记录 HEAD 和已跟踪差异摘要，不包含所有未跟踪源码。
- 回环协议脚本使用模拟响应验证拒绝、响应丢失等路径，其耗时不能代表真实判题。GitHub Actions 的 modern 任务仅验证打包、协议与原站前端构建，完整沙盒演练需独立执行。

## 同构建对照

用首轮输出目录的 site 重用同一套构建。两条命令顺序执行，分别记录开头打印的 evidence 路径。每次都会新建临时数据库和服务。compare.py 只对比前段单业务进程的 3 轮固定并发，之后的故障演练不计入性能样本。

```bash
export HOJ_BUILT_SITE=/tmp/hoj-upgrade.XXXXXX/site
HOJ_DURABLE_SIGNAL=false SKIP_BUILD=1 bash tools/upgrade/run.sh
HOJ_DURABLE_SIGNAL=true SKIP_BUILD=1 bash tools/upgrade/run.sh
python3 tools/upgrade/compare.py /path/to/poll/evidence /path/to/signal/evidence
bash tools/upgrade/package.sh /path/to/signal/site /path/to/new-release
```

package.sh 只拷贝部署所需文件，核对验收时的 JAR 和站点摘要，并生成 SHA256SUMS。部署目录必须是尚不存在的新路径。

## 原界面复用验收

- 防止独立的评测站点、入口或样式被重新打包，保留现有首页、后台、评测组件和滚榜。
- 防止旧预览链接变成空白或丢失提交号、题号、状态、页码和“我的”筛选。
- 核对未登录和登录后的原有评测表格、详情、用例、私有代码及桌面和手机布局。
- 可用 UI_BASELINE 指向升级前的 hoj-vue 源码目录，对比所有 Vue 组件、样式、语言包和公共资源，并保留逐文件摘要。UI_BASELINE_SITE 可指向该基线用同一构建参数生成的静态目录，额外核对 CSS、图片、字体内容，并用同一提交对比桌面和手机详情页截图。使用 UI_LOGO_FILE 指向原站 SITE_LOGO_URL 对应的本地缓存文件时，浏览器可在禁止外部请求的环境下展示相同站标。结果见 ui.json、ui-files.sha256 和 browser.json。

## 精简与性能升级前的故障清单

- 改动服务层后成功消息被覆盖、权限注解丢失、异常变成 HTTP 500、登录和分页响应不兼容、事务提交顺序变化。
- 新旧账号登录、错误密码、角色拒绝、并发修改、后台导入、密码修改、令牌过期与重登失败，或哈希出现在响应与日志。
- 周统计漏零值或跨日期，榜单漏掉零分用户，提交列表排序或条数变化。索引迁移重跑覆盖旧索引或写入退化。
- 编译复用跨用户、语言、源码、编译参数或题目串用。缓存过期、节点重启、文件丢失、额外文件、时间宏、编译失败、并发竞争导致错误结果或资源泄漏。
- 多测试点顺序、计分以及失败退出方式改变。无容量、租约恢复和掉线重判出现重复写回。原 UI 发生变化。
- 性能验收分别记录相同源码、不同源码、评测列表、周榜和管理员刷新周统计。固定 4 客户端和 2 判题槽位，保留分轮样本和正确性检查。不能将单个接口或缓存命中收益当成全站收益。
- 队列无容量或计数偏差却无告警，过期租约、最终失败未留记录，事务回滚时误报、普通 v1 任务被误判为槽位泄漏。版本号与打包产物不一致。
- ARM64 运行时可能缺少编译器，Python 字节码路径、Java 内存参数或沙盒响应可能不兼容。标明镜像和指令集变化，分别对比相同架构的旧版与本版，并校验相同判题结果。

## 本轮性能复验

准备 JDK 21，MySQL 8.4 的 mysqld 和 mysql，Docker，Python 的 requests、PyMySQL。完整浏览器演练还需要 Playwright 和 Chromium。将升级前的源码、对应两份可执行 JAR 及原始建库脚本放在同一个基线目录。JAR 应分别位于 hoj-springboot/DataBackup/target 和 hoj-springboot/JudgeServer/target。两次构建应使用同一个 JDK。先在两个源码目录各执行一次 Maven 打包。基线目录不要指向已更新的工作区。

在新源码根目录依次执行下列命令，每次记录首行打印的 evidence 路径。每次运行均创建全新数据库，勿并行执行。CLI 不触碰正在使用的业务库。默认使用原 amd64 判题镜像。启用 ARM64 需要事先准备本机受信任镜像，参考[部署说明](../../deploy/modern/README.md)。

```bash
python3 tools/upgrade/size.py "$BASELINE"
python3 tools/upgrade/size.py
BENCH_ROOT="$BASELINE" HOJ_COMPILE_REUSE=false bash tools/upgrade/benchmark.sh
HOJ_COMPILE_REUSE=false bash tools/upgrade/benchmark.sh
HOJ_COMPILE_REUSE=true bash tools/upgrade/benchmark.sh
export HOJ_NATIVE_ARM64=true HOJ_ARM64_IMAGE=qoj-go-judge:1.12.1
BENCH_ROOT="$BASELINE" HOJ_COMPILE_REUSE=false bash tools/upgrade/benchmark.sh
HOJ_COMPILE_REUSE=false bash tools/upgrade/benchmark.sh
HOJ_COMPILE_REUSE=true bash tools/upgrade/benchmark.sh
python3 tools/upgrade/compare-benchmarks.py /path/to/before/evidence /path/to/after/evidence
HOJ_COMPILE_REUSE=true bash tools/upgrade/run.sh
```

运行器使用 512 MiB Java 堆、2 个判题槽位、4 个客户端。预热 4 次后，分三轮执行 48 份互不相同的 C 源码、48 次同一份 C 源码。每份都经过 HTTP 提交并等到数据库落下 2 个正确用例和一次有效成绩。完成时间包含每 5 毫秒轮询一次的开销。随后填入 10 万条普通评测记录和 2,000 个合成账号，分别测量 36 次评测列表、36 次周榜和 12 次单客户端管理员强制刷新统计。对比脚本核对负载脚本摘要、并发数、样本数、返回结果与分轮计时，再按总操作数除以各阶段耗时之和计算这组操作的吞吐量。更换镜像的对比包含运行环境差异。每次运行请保留 evidence 下的原始 JSON、镜像标识、构建指纹和事件日志。

run.sh 将临时服务的密码迁移开关置为 true，回退时关闭并用已迁移账号登录。演练时告警间隔和超时阈值均缩短为 1 秒，双进程竞争阶段两边的兜底轮询均设为 100 毫秒，独立压测仍使用默认轮询设置。验证码仅写入临时 Redis，未发送邮件。

## 全栈复验前风险清单

- 新构建引擎对旧 Vue 单文件、异步路由、CommonJS、动态导入、模板、字体、国际化与 CSS 顺序不兼容，首屏变慢、首访或缓存后白屏、构建失败。
- 提取公共逻辑造成 API 名称、位置参数、请求方法、路径、序列化、空值、消息提示、角色权限、页面跳转失配。
- SQL 优化改变总数、空数据、并列、跨日、排序和权限筛选，缓存引入陈旧计分。数据库或 Redis 阻塞、消费者失去唤醒、事务回滚、重判或租约恢复失效。
- 并发判题吞吐上升但尾延迟、内存、连接、编译失败率恶化。检查运行时版本、构建、真实浏览器及相同数据的各分项耗时，单项未测不得按通过计算。


## 全栈升级复验

基线需保存升级前的实际源码和已编译的 JAR。先用基线对应的构建工具打出本地依赖版静态站点。以下命令在当前项目根目录顺序运行。UI_REBUNDLE=1 允许新版构建器按路由拆分 CSS，需要原界面源码完全匹配，并检查字体、图片、压缩副本和三个原页面截图。默认严格比较构建后的 CSS。两种方式都保留截图比较。

```bash
UI_BASELINE="$BASELINE/hoj-vue" UI_BASELINE_SITE="$BASELINE_SITE" UI_REBUNDLE=1 \
  FRESH_WEB=1 HOJ_COMPILE_REUSE=true bash tools/upgrade/run.sh
BENCH_EXTRA_BATCH=400 BENCH_ROOT="$BASELINE" HOJ_COMPILE_REUSE=false bash tools/upgrade/benchmark.sh
BENCH_EXTRA_BATCH=400 HOJ_COMPILE_REUSE=false bash tools/upgrade/benchmark.sh
```

设置 UI_LOGO_FILE 为同一站标图片。frontend-performance.json 记录每版 6 次交替冷页面访问，从导航到首条评测可见的耗时以及网络空闲时资源请求量。additional.json 记录账号、缓存统计和站点配置，默认每项每轮 12 次，BENCH_EXTRA_BATCH=400 时每项三轮合计 1,200 次。compare-benchmarks.py 的混合吞吐量保持原有 180 次口径。结果和两种架构的限制见[报告](../../docs/stack-upgrade.md)。

## 有限资源判题的失败清单

- 并发首交同时初始化同一题的数据，出现文件缺失、部分写入、版本失效后复用旧数据、同题互相删除输入。
- 大题一次排入全部用例导致小题饥饿，池内线程等待同池子任务造成死锁，拒绝策略丢任务，异常或中断后未完成任务仍使用已删除的文件。总并发超过沙盒额度，节点计数无法归零。
- 分组执行破坏顺序、跨组跳过、部分分丢失、短路模式执行多余用例、文件 I/O、特判或交互题改变语义。
- 并发相同源码重复编译，失败堵住后续提交，跨用户或跨比赛复用，时间宏、重判、恢复、额外文件和用例修订误用旧编译产物。缓存过期、淘汰或沙盒重启令活跃任务丢失可执行文件。不能缓存判题结果。
- 并发抢单绕过旧协议容量，租约过期、回滚、崩溃或重试导致重复判题、重复计分或丢失唤醒。统计平均速度掩盖慢请求、错判、漏判和排队。
- 比较时固定 2 个槽位和沙盒并行度、两进程各 512 MiB 堆、客户端、镜像、用例和源码。分别记录单客户端和并发、冷编译和复用、分组与普通负载，核对每份提交的用例和最终成绩。
- 可选预编译头与编译器版本、优化标记、标准和自定义宏不一致导致编译失败或误判。检查独立的 C++17 源码、带宏和 O2 的回退、编译错误恢复、同名头文件干扰。旧镜像仍应按原命令工作。

## 判题专项复验

使用当前测试工具，分别指定旧版和本版的运行目录。目录中需要 sqlAndsetting，以及两个已构建的 JAR。测试会启动临时 MySQL、Redis、两个服务和特权沙盒，请按上文要求使用隔离主机。旧版和新版先使用同一沙盒，同组保持开关一致。每次等待运行结束后再启动下一次。

```bash
export BENCH_JUDGE_ONLY=true HOJ_NATIVE_ARM64=true HOJ_ARM64_IMAGE=qoj-go-judge:1.12.1
export HOJ_CPP17_PCH=false HOJ_COMPILE_REUSE=false
BENCH_ROOT="$BASELINE" bash tools/upgrade/benchmark.sh
bash tools/upgrade/benchmark.sh
export HOJ_COMPILE_REUSE=true
BENCH_ROOT="$BASELINE" bash tools/upgrade/benchmark.sh
bash tools/upgrade/benchmark.sh
export HOJ_ARM64_IMAGE=hoj-local-pch:judge-e0ftze HOJ_CPP17_PCH=true
HOJ_COMPILE_REUSE=false bash tools/upgrade/benchmark.sh
bash tools/upgrade/benchmark.sh
python3 tools/upgrade/compare-judge.py --before /path/to/old/evidence --after /path/to/new/evidence
```

预编译头镜像的构建见[部署说明](../../deploy/modern/README.md)。每组可按顺序复跑，在 --before 和 --after 后分别放入同组所有 evidence 路径。脚本核验负载摘要、配置、编译事件、执行轮数和断言结果，并在每组内检查镜像及 JAR 摘要。跨组可以切换镜像或复用策略，解释结果时必须区分配置差异。

每次总计 210 份提交，198 份计时。包含单客户端 C、并发不同和重复 C/C++17、普通 40 用例、10 组交错排列的 OI 40 用例。计时从 HTTP 发起至查到落库状态并检查用例，包含 5 毫秒轮询。另有预热、宏前缀、O2、编译失败及恢复、重载用例、部分分和短路验证。结果见 benchmark.json、submissions.json、results.json、events.log 和 stages.json。复用开关开启时完整 run.sh 还会验证并发编译失败后的恢复和单次成功编译。

独立站点迁移需验证配置缺失、解析失败、错误覆盖默认值、文件写入中断、旧站与新站的公开配置不一致、容器重建后设置丢失。只在独立模式显式指定 HOJ_SITE_CONFIG_DIR 时加载受保护的站点配置副本。

### 多语言并发复验

使用上文的隔离环境和 JDK 21。先按部署文档构建带配套编译器的沙盒，核对实际镜像支持的语言。下例使用 amd64，ARM64 使用上文的 HOJ_NATIVE_ARM64、HOJ_ARM64_IMAGE 并设置 BENCH_PYTHON 对应实际版本。各轮使用全新数据库，串行运行。

```bash
export BENCH_IMAGE=hoj-judge-pch:local BENCH_SLOTS=4
BENCH_ROOT="$BASELINE" HOJ_CPP_PCH=false HOJ_COMPILE_REUSE=false BENCH_LANGUAGES=core bash tools/upgrade/benchmark.sh
export HOJ_CPP_PCH=true HOJ_COMPILE_REUSE=true
BENCH_LANGUAGES=core bash tools/upgrade/benchmark.sh
BENCH_LANGUAGES=all bash tools/upgrade/benchmark.sh
BENCH_LANGUAGES=profiles bash tools/upgrade/benchmark.sh
```

- core 包含 C/C++ 各档及 Python3，混合负载用 24 个客户端提交 720 份，约八成为同一用户重复源码。包含宏前缀、编译错误和恢复检查。
- all 需要 22 个语言档位全部可用。预热 22 份后按固定种子混排 660 份，再提交 240 份不同 C++ 源码。旧版若不支持全部语言，用 distinct 单独运行后半组。
- profiles 逐档复验，同源码用 8 客户端，C/C++ 不同源码用 4 客户端。不同源码以追加不同注释构造，均为 A+B 两测试点，不能代表复杂算法的运行耗时。
- 每轮保留 benchmark.json、ids.json、events.log。每个 workload 的 clients 为实际并发数。提交到状态落库的延迟含 5 毫秒轮询。脚本核对一次执行、两个测试点通过及槽位归还。全语言负载不使用仅适配原 210 份提交的 compare-judge.py。
