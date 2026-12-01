# Day79：消息队列基础

通过本地集合模拟重复消费，理解至少一次投递、确认、失败重试和业务幂等。

## 对应代码
[Day79 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day79MessageRetry.java)

## 运行
运行 `learning.concurrency.Day79MessageRetry`，重复消息会按幂等规则跳过。

## 验收
- [ ] 能解释至少一次投递。
- [ ] 能说明消费成功后何时确认消息。
