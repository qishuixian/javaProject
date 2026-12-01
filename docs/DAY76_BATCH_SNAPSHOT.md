# Day76：批次与快照

学习写入批次和已发布指针。新批次未完成时，查询仍读取旧快照。

## 对应代码
[Day76 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day76BatchSnapshot.java)

## 运行
运行 `learning.concurrency.Day76BatchSnapshot`，观察提交前后可见版本变化。

## 验收
- [ ] 能区分写入批次和可见版本。
- [ ] 能解释为什么不能读取半成品。
