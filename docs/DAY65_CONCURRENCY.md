# Day65：Future 与 CompletableFuture

本课使用独立模块 concurrency-lab，JDK 8。运行 learning.concurrency.Day61To70Labs.main()。

## 学习目标

今天重点理解：Future 与 CompletableFuture。记录线程边界、共享状态、失败路径和资源关闭。单次运行不能证明线程安全，应结合重复测试和明确断言。

## 对应代码

[Day65 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day65Future.java)

运行这个类可以看到当天主题的最小示例。

## 运行

1. 将 concurrency-lab/pom.xml 添加为 Maven 项目。
2. 选择模块 concurrency-lab、JDK 8。
3. 运行 Day61To70Labs.main()。

## 验收

- [ ] 能解释今天主题中的核心概念。
- [ ] 能说明异常、超时、拒绝或取消后的清理动作。
- [ ] 能区分本地单进程实验与多实例生产环境。

## 真实项目对照

阅读 E:\code\java\aic-teaching-service 中并发协调、线程池、缓存或 Redisson 配置的实际调用链；不能仅凭依赖名称推断所有业务都使用该机制。

下一课：继续阅读 README 中的下一天主题。

