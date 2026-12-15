# 安全沙盒的调用

判题服务通过 [SandboxRun.java](https://gitee.com/himitzh0730/hoj/blob/master/hoj-springboot/JudgeServer/src/main/java/top/hcode/hoj/judge/SandboxRun.java) 调用 [go-judge](https://github.com/criyle/go-judge)。编译、执行和交互评测使用的请求由客户端构造，协议及独立调用示例见 go-judge 上游文档。

在判题机上确认本地沙盒可用：

```sh
curl --fail http://localhost:5050/version
```

启动方式见 [单独部署判题服务](/monomer/judgeserver.html)。
