# Day73：分析任务状态机

用有限状态控制任务从待处理到执行中、成功或失败，拒绝非法状态跳转。

## 对应代码
[Day73 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day73StateMachine.java)

## 运行
运行 `learning.concurrency.Day73StateMachine`，应看到非法跳转被拒绝。

## 验收
- [ ] 能画出任务状态流转图。
- [ ] 能说明为什么不能直接从成功回到执行中。
