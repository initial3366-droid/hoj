# 调度与评测

![评测调度](/judge_dispatch.png)

业务服务接收提交，通过数据库和等待队列把任务交给判题服务。结果写回数据库，前端随后读取提交状态。用户可选的评测方式见 [判题模式](/use/judge-mode.html)。

业务服务内的调度入口见 [Dispatcher.java](https://gitee.com/himitzh0730/hoj/blob/master/hoj-springboot/DataBackup/src/main/java/top/hcode/hoj/judge/Dispatcher.java)，评测分支见 [JudgeStrategy.java](https://gitee.com/himitzh0730/hoj/blob/master/hoj-springboot/JudgeServer/src/main/java/top/hcode/hoj/judge/JudgeStrategy.java)。本地评测依赖 [沙盒服务](/develop/sandbox.html)，远程评测需关注第三方评测的提交和结果返回。
