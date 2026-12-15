# 系统设计

![系统架构图](/sys_architecture.png)

浏览器加载前端页面后，通过反向代理访问业务服务。业务服务管理提交、题目、比赛和用户数据，并将评测交给单独运行的判题服务。判题服务执行用户程序，将结果写回共享数据库。可按评测负载增设判题服务实例。

服务依赖和入口见 [前端包配置](https://gitee.com/himitzh0730/hoj/blob/master/hoj-vue/package.json)、[后端 Maven 模块](https://gitee.com/himitzh0730/hoj/blob/master/hoj-springboot/pom.xml) 和 [调度与评测](/develop/judge_dispatcher.html)。部署拓扑见 [多台判题机](/deploy/multi-judgeserver.html)。
