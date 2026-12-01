# Day77：发布与失败恢复

模拟写入中途失败，保留旧版本可见；完整成功后再原子切换发布指针。

## 对应代码
[Day77 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day77PublishRecovery.java)

## 运行
运行 `learning.concurrency.Day77PublishRecovery`，观察失败后仍是旧版本，成功后切换到 v2。

## 验收
- [ ] 能说明失败批次如何记录。
- [ ] 能说明原子切换的意义。
