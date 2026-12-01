# Day84：链路与阶段耗时

为请求生成 requestId，记录阶段耗时，并在线程结束时清理 ThreadLocal 上下文。

## 对应代码
[Day84 Java 实验](../concurrency-lab/src/main/java/learning/concurrency/Day84TraceTiming.java)

运行 `learning.concurrency.Day84TraceTiming`。

## 验收
- [ ] 能说明 requestId 的用途。
- [ ] 能解释异步线程为什么需要显式传递上下文。
