# Day78：策略模式

用策略接口和注册表支持不同数据集同步，新增策略时不把大型 if/else 越写越长。

## 对应代码
[Day78 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day78Strategy.java)

## 运行
运行 `learning.concurrency.Day78Strategy`，观察学生和课程使用不同策略。

## 验收
- [ ] 能说出策略接口的共同方法。
- [ ] 能解释注册表如何减少分支。
