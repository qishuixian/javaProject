# Day83：线程诊断

复现两个线程互相等待的死锁，再使用 `jstack` 查看线程和锁关系。

## 对应代码
[Day83 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day83ThreadDiagnosis.java)

运行 `learning.concurrency.Day83ThreadDiagnosis`，再用 `jstack <进程号>` 观察。

## 验收
- [ ] 能读懂 BLOCKED 和 WAITING。
- [ ] 能说明统一加锁顺序如何避免死锁。
