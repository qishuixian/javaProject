# Day82：GC 与内存诊断

用持续引用模拟对象无法回收，结合 `-Xmx`、GC 日志和堆转储观察内存。

## 对应代码
[Day82 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day82GcDiagnosis.java)

运行 `learning.concurrency.Day82GcDiagnosis`。

## 验收
- [ ] 能解释持续引用为何阻止回收。
- [ ] 能区分 GC 日志和堆转储用途。
