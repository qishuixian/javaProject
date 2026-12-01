# Day72：超时与重试

学习有限次数重试、退避等待，以及为什么只有幂等或可安全重试的操作才适合重试。

## 对应代码
[Day72 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day72Retry.java)

## 运行
运行 `learning.concurrency.Day72Retry`，观察前两次失败、第三次成功。

## 验收
- [ ] 能说出最大重试次数。
- [ ] 能解释退避的作用。
- [ ] 能判断新增订单是否可直接重试。
