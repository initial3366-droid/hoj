# 本地判题追踪与验证

## 故障清单（实施前）

- Redis 写入失败、取出后中断、旧消息无追踪信息、节点时钟偏移、同一提交多次重判导致日志混淆。
- 判题节点暂时不可用、选择节点抛异常、定时任务先执行后注册、异常时未释放槽位或重复派发。
- 旧客户端无追踪标识、新旧响应字段不兼容、凭据被拒、HTTP 超时、空响应、JSON 解析失败、业务错误未带提交 ID。
- 执行中取消、编译错误、运行超时、写回失败、关联统计失败、已完成结果被通信失败覆盖。
- 日志泄露代码或凭据、请求线程复用导致追踪串号、日志缺失或重复导致分位数失真。

本阶段只做链路观测与调度清理，持久化恢复、取消和重判的完整并发控制留在后续阶段。

## 复现

在仓库根目录设置 JAVA_HOME 指向 JDK 21，使用 Maven 和 Python 3。

```sh
mvn -f hoj-springboot/pom.xml package
bash tools/judge-trace/run.sh
```

脚本在独立临时目录解包这次构建的两个 JAR，启动只监听回环地址的 Tomcat，使用 Spring MVC 路由、真实 RestTemplate、JudgeDispatcher、JudgeReceiver、Dispatcher 和 JudgeServiceImpl。队列、节点发现、DAO、JudgeContext（含沙盒与计分）为内存替身，没有运行真实用户程序。101 成功，102 凭据被拒，103 写回后模拟响应丢失，104 已取消。第一次选择节点返回空，验证重试后只执行两次判题、释放三个槽位。断言日志关联且无测试源码和凭据。保留 flow.log、report.json、revision.txt 和 sha256.txt。该合成报告仅验证链路。

## 分析实际日志

```sh
python3 tools/judge-trace/report.py backend.log judge.log > report.json
```

两端开启 hoj 的 INFO 日志，每端取同一时间段的一份日志。每次本地派发分配独立 ID，经 Redis 和可选 HTTP 请求头 X-HOJ-Judge-Trace 传递。旧消息缺少 queuedAt 时记为 -1，旧请求缺少追踪头时服务端生成新 ID。时钟偏移可能影响队列耗时，所有负耗时均不参与分位计算。

按队列、阶段、结果分组。enqueue 是写入耗时，queue 从写入前到出队，capacity 是等待调度及节点选择，http 包含服务端时间，server 包含 compile、cases、write 及 stats。重叠区间不能相加。write 的 outcome 是判题状态码，http 的数字是业务响应码。缺失阶段不计为零，同一派发同一阶段取最后一条并统计重复次数。此工具不能直接测量榜单可见时间或证明没有丢单。
