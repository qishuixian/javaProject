# Day93：集合内部原理

理解 HashMap 的哈希桶、冲突和扩容，并明确普通集合与 ConcurrentHashMap 的线程安全边界。

## 对应代码
[Day93 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day93Collections.java)

运行 `learning.concurrency.Day93Collections`。

## 验收
- [ ] 能解释 key 如何定位桶。
- [ ] 能说明扩容为什么有成本。
