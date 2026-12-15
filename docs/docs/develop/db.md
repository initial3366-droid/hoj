# 数据库说明

新建库的表结构、列注释、比赛触发器和调度事件在 [hoj.sql](https://gitee.com/himitzh0730/hoj/blob/master/sqlAndsetting/hoj.sql)。已有数据库的增量变更见 [hoj-update.sql](https://gitee.com/himitzh0730/hoj/blob/master/sqlAndsetting/hoj-update.sql)。

提交状态由 [业务服务](https://gitee.com/himitzh0730/hoj/blob/master/hoj-springboot/DataBackup/src/main/java/top/hcode/hoj/utils/Constants.java) 和 [判题服务](https://gitee.com/himitzh0730/hoj/blob/master/hoj-springboot/JudgeServer/src/main/java/top/hcode/hoj/util/Constants.java) 的 `Constants.Judge` 定义。存储定义见 [实体类](https://gitee.com/himitzh0730/hoj/tree/master/hoj-springboot/api/src/main/java/top/hcode/hoj/pojo/entity)，查询语义见 [Mapper XML](https://gitee.com/himitzh0730/hoj/tree/master/hoj-springboot/DataBackup/src/main/java/top/hcode/hoj/mapper/xml)。
