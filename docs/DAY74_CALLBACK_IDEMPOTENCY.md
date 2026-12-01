# Day74：回调与幂等

学习校验回调任务编号、去重和乱序回调处理，防止同一结果重复保存。

## 对应代码
[Day74 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day74CallbackIdempotency.java)

## 运行
运行 `learning.concurrency.Day74CallbackIdempotency`，重复 job-1 会被忽略。

## 验收
- [ ] 能说出幂等键。
- [ ] 能说明重复回调为什么不能重复扣费或发布。
