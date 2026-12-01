# Day75：定时任务与任务入口

先把任务写成可直接调用的入口，再交给定时器或 XXL-JOB 调度；重复触发必须有幂等保护。

## 对应代码
[Day75 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day75ScheduledJob.java)

## 运行
运行 `learning.concurrency.Day75ScheduledJob`，观察任务执行并正常关闭线程池。

## 验收
- [ ] 能区分调度器和业务任务入口。
- [ ] 能解释重复触发的处理方式。
