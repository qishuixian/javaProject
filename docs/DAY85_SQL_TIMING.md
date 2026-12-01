# Day85：SQL 性能排查

把 COUNT、分页和明细查询分别计时，理解接口总耗时包含多个阶段。

## 对应代码
[Day85 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day85SqlTiming.java)

运行 `learning.concurrency.Day85SqlTiming`。

## 验收
- [ ] 能拆分 SQL 阶段耗时。
- [ ] 能说明单条 SQL 耗时不等于接口总耗时。
