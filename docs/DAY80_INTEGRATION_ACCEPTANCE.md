# Day80：集成综合验收

把提交分析、外部回调、结果保存和发布查询串成一条链，并验证超时、重复事件和失败恢复。

## 对应代码
[Day80 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day80IntegrationAcceptance.java)

## 运行
运行 `learning.concurrency.Day80IntegrationAcceptance`，应看到完整链路和验收通过。

## 验收
- [ ] 能画出端到端调用链。
- [ ] 能说明重复回调不会重复保存。
- [ ] 能区分单元实验和真实多服务集成测试。
