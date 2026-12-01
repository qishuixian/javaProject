# Java 入门第七阶段：线程、并发、缓存与幂等（Day61～Day70）

前六个阶段，我们逐步完成了 Java 基础、数据库访问、HTTP 接口、权限和导入导出。现在要面对一个新的问题：当多个请求同时执行时，单线程下正确的代码，还能保持正确吗？

阶段七从一个计数器开始，学习线程共享状态、Java 内存模型、锁、线程池、异步结果、ThreadLocal、缓存和幂等。

**源码地址：[https://github.com/qishuixian/javaProject](https://github.com/qishuixian/javaProject)**

本文依据本地 Day61～Day70 文档及 `concurrency-lab` 源码整理，使用 Java 8。代码块中的讲解示例会注明用途；完整课程入口以仓库为准。本阶段现有代码主要是概念演示，没有接入 Redis、Redisson 或数据库幂等表。

## 一、阶段路线与运行方式

| 天数 | 主题 | 核心问题 |
|---|---|---|
| Day61 | 线程与共享状态 | 为什么同时递增会丢失更新？ |
| Day62 | JMM 与 volatile | 一个线程的修改怎样被另一个线程看见？ |
| Day63 | synchronized、Lock、CAS | 如何保护共享状态？ |
| Day64 | 线程池与拒绝策略 | 任务太多时怎么办？ |
| Day65 | Future 与 CompletableFuture | 怎样等待、组合和处理异步结果？ |
| Day66 | ThreadLocal | 线程复用后如何避免身份残留？ |
| Day67 | 本地缓存与 Redis | 数据放在哪里，更新后怎样保持一致？ |
| Day68 | 缓存故障 | 穿透、热点失效和集中失效如何区分？ |
| Day69 | 锁与幂等 | 互斥执行是否等于不重复处理？ |
| Day70 | 综合验收 | 怎样验证并发结果和资源释放？ |

在 IDEA 中将 `concurrency-lab/pom.xml` 添加为 Maven 项目，选择该模块及 JDK 8，然后运行对应类的 main。

命令行示例，从仓库根目录执行：

```powershell
Set-Location .\concurrency-lab
mvn compile
java -cp target/classes learning.concurrency.Day61SharedState
java -cp target/classes learning.concurrency.Day70ConcurrentAcceptance
```

各天都有独立入口。`Day61To70Labs` 目前只打印各天提示，并执行非原子计数与一次原子递增，**没有依次运行十个实验**。

## 二、Day61：为什么 count++ 不安全？

仓库示例创建四个工作线程，每个线程递增一万次：

```java
int[] n = {0};
ExecutorService executor = Executors.newFixedThreadPool(4);
for (int i = 0; i < 4; i++) {
    executor.submit(() -> {
        for (int j = 0; j < 10000; j++) {
            n[0]++;
        }
    });
}
```

理论上期待 40000，但 `n[0]++` 包含读取、加一、写回三个动作。两个线程可能同时读取 10，各自加一并写回 11，两次操作只留下了一次增量。

```text
线程 A：读取 10 → 计算 11 → 写入 11
线程 B：读取 10 → 计算 11 → 写入 11
```

数组只是让 Lambda 可以共享同一个可变对象，并没有提供同步保护。

结果不一定每次都小于 40000。某次恰好正确，不能证明没有竞争；重复运行没有失败，也不能替代对同步关系的分析。

课程代码调用 `awaitTermination` 后直接打印，没有检查其返回值。严谨验收还要先确认任务确实全部结束，否则较小的计数也可能来自任务尚未完成。

## 三、Day62：volatile 解决什么？

Day62 使用停止标记：

```java
private static volatile boolean stopped;

// 工作线程
while (!stopped) {
    // 等待停止标记
}
```

主线程将 stopped 改为 true，工作线程通过 volatile 读取观察到更新。

Java 内存模型（JMM）规定线程间的可见性和顺序关系。volatile 不只是“刷新变量”的口号，它提供相关读写的可见性与有序性保证，但不把多个操作合并为一个原子操作。

```java
volatile int count;
// count++ 仍然不是原子的
```

三种概念要分清：

| 概念 | 问题 |
|---|---|
| 原子性 | 一个操作能否被其他线程交错干扰？ |
| 可见性 | 一个线程能否观察到另一个线程的修改？ |
| 有序性 | 哪些执行顺序和观察顺序受到保证？ |

源码中的空循环用于演示，会持续消耗 CPU。真实业务通常选择阻塞队列、锁或同步工具等待条件。`Thread.sleep` 不是线程间可见性保证。

## 四、Day63：锁与 CAS 如何选择？

### 1. synchronized：保护同一临界区

以下是教学补充写法：

```java
public class Counter {
    private int count;

    public synchronized void increment() {
        count++;
    }

    public synchronized int get() {
        return count;
    }
}
```

调用同一个 Counter 对象的方法时，使用同一把对象锁。保护共享数据的各条路径都要遵守相同的同步规则；不同实例上的锁不会彼此互斥。

### 2. Lock：显式获取和释放

```java
lock.lock();
try {
    // 读取并修改共享状态
} finally {
    lock.unlock();
}
```

Lock 适合需要尝试加锁、可中断等待等控制的场景。使用 `tryLock` 时，只有成功拿到锁才能解锁。

### 3. CAS：比较并交换

```java
AtomicInteger count = new AtomicInteger();
count.incrementAndGet();
```

CAS 的核心是：当前值仍等于预期值时，才替换为新值。

```java
boolean changed = state.compareAndSet(0, 1);
```

单个原子变量操作不会自动保护多个字段组成的业务规则。例如“库存减一，同时写一条订单”，不能只给库存换成 AtomicInteger 就认为完整操作具有事务性。

Day63 源码目前在单线程中执行 1000 次原子递增，展示 API 的使用；并没有实现 synchronized、Lock 与 CAS 的并发对照测试。

## 五、Day64：线程池满了怎么办？

课程创建一个有界线程池：

```java
ThreadPoolExecutor executor = new ThreadPoolExecutor(
        1, 1, 1, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(1),
        new ThreadPoolExecutor.AbortPolicy());
```

它最多有一个工作线程，队列最多等待一个任务。工作线程忙、队列又满时，AbortPolicy 抛出 `RejectedExecutionException`。

| 策略 | 行为 |
|---|---|
| AbortPolicy | 抛出拒绝异常 |
| CallerRunsPolicy | 未关闭时由提交线程执行，可能阻塞请求线程 |
| DiscardPolicy | 丢弃当前任务 |
| DiscardOldestPolicy | 通常移除队头任务，再尝试提交 |

拒绝是容量边界的一部分，需要明确告知失败、重试或降级，不能把任务悄悄丢掉后仍返回成功。

现有示例连续提交三个空任务，任务可能很快执行结束，因此拒绝数量不固定。要稳定演示拒绝，可以让第一个任务等待 CountDownLatch，待它开始运行后填满队列，再提交第三个任务；实验完成后务必释放 latch。

`shutdown()` 停止接受新任务，但不等待所有旧任务结束。`awaitTermination` 有超时返回值；`shutdownNow()` 尝试中断，也不能保证任务立刻停止。

## 六、Day65：组合异步结果与处理超时

Day65 使用独立线程池启动两个异步任务：

```java
CompletableFuture<String> user =
        CompletableFuture.supplyAsync(() -> "用户服务", executor);
CompletableFuture<String> scope =
        CompletableFuture.supplyAsync(() -> "权限服务", executor);

String result = user.thenCombine(scope,
        (u, s) -> u + " + " + s).get(1, TimeUnit.SECONDS);
```

这里两个任务只返回字符串，不是实际的用户服务和权限服务请求。`thenCombine` 在两个结果都成功可用后组合结果。

常见问题包括：

- `get()` 会阻塞当前线程等待结果。
- `get(timeout, unit)` 超时只意味着调用方不再继续等待，不自动终止后台任务。
- `ExecutionException` 的 cause 中保存异步失败原因。
- 中断是协作机制；不能假定取消操作能够强行停止代码。

普通线程池 Future 的 `cancel(true)` 可以请求中断正在执行的任务；CompletableFuture 的取消不保证中断其计算。这两种行为不能混为一谈。

课程示例只在正常结束后调用 shutdown。实际代码应在 finally 中管理线程池生命周期，避免超时或异常跳过关闭。共享线程池则由其拥有者统一关闭，不能由每个业务方法关闭。

Java 8 中没有较新版本的 `orTimeout`、`completeOnTimeout`，复制现代 Java 示例前要核对版本。

## 七、Day66：ThreadLocal 为什么要 remove？

ThreadLocal 为每个线程保存独立的值，但线程池中的线程会复用。

```java
context.set("alice");
try {
    // 当前任务使用身份上下文
} finally {
    context.remove();
}
```

如果不清理，下一个复用此线程的任务可能读到上一个任务的身份。这会把阶段六的数据权限问题带到线程上下文中。

`remove()` 应在持有该值的工作线程中执行。在主线程调用 remove，无法替另一个工作线程清理它自己的 ThreadLocal 值。

异步任务也不会自动继承普通 ThreadLocal。需要传递身份时，应从可信上下文取得必要信息，显式传入任务，并管理安装与清理。

当前示例展示单个任务的 set/get/remove。要验证无残留，可以在同一个单线程池中再提交第二个任务，断言 get 返回 null。

## 八、Day67：本地缓存与 Redis 的边界

课程使用 ConcurrentHashMap：

```java
cache.put("teacher:10001", "张老师");
String name = cache.get("teacher:10001");
cache.remove("teacher:10001");
```

这是单进程本地缓存，不是 Redis。

| 维度 | 本地缓存 | Redis |
|---|---|---|
| 存放位置 | 当前 JVM | 外部服务 |
| 多实例共享 | 默认不共享 | 可共享相同服务中的键 |
| 调用成本 | 内存访问 | 网络与序列化 |
| 主要边界 | 内存容量、进程重启、多实例不一致 | 网络、超时、容量及服务可用性 |

常见 Cache Aside 流程是：先读缓存，未命中再读数据库并回填；更新时先更新数据库，再使相关缓存失效。

但“删除缓存”不是自动一致性保证。删除失败、旧读取延迟回填、多实例缓存等情况仍要单独设计。也可以采用更新缓存、版本化等其他策略，选择取决于业务允许的陈旧程度。

源码中的 Map 没有 TTL、容量淘汰和回源逻辑，也没有连接 Redis。线程安全容器只能保证它支持的操作语义，不能自动解决缓存与数据库的一致性。

## 九、Day68：区分三类缓存问题

| 问题 | 典型场景 | 常见措施 |
|---|---|---|
| 缓存穿透 | 反复查询不存在的数据，持续回源 | 输入校验、短期负缓存、布隆过滤器 |
| 热点失效或击穿 | 热门键过期，大量请求同时回源 | 合并同键加载、受控互斥、后台刷新 |
| 批量过期或雪崩 | 大量键集中失效，或缓存服务故障 | TTL 抖动、限流、分批刷新、容量保护 |

Day68 放入 `#NULL` 占位值，展示“缓存不存在结果”的想法。它没有实现过期，不能把这个演示当成完整负缓存系统。

实际负缓存要区分“明确不存在”和“数据库查询失败”。把故障缓存成不存在，会让故障恢复后仍持续返回错误结果。占位值也应有明确类型，避免与合法业务字符串冲突。

缓存的 key 还要考虑阶段六的权限维度。不能把 alice 的授权结果放到所有用户共享的 key 下，让 bob 读取到不属于自己的数据。

## 十、Day69：互斥和幂等不是同一个问题

仓库使用 AtomicBoolean 演示本实例占用标记：

```java
if (lock.compareAndSet(false, true)) {
    try {
        // 临界区
    } finally {
        lock.set(false);
    }
}
```

这里使用 finally 是教学补充，保证异常时也尝试释放。它只在同一 JVM、共享同一个对象时有效，不是分布式锁。

互斥解决“不要同时执行”，幂等解决“同一个业务请求重复到来，不重复产生效果”。锁释放后，重复请求仍然可以重新获取锁并再次执行，因此锁本身不能保证幂等。

真实重复审核或重复导入可考虑：

1. 定义业务幂等键及其作用范围。
2. 用数据库唯一约束保证竞争时最多登记一次。
3. 在事务中协调业务状态和幂等记录。
4. 明确处理中、成功、失败和重试的返回规则。
5. 对外部调用设计幂等协议或可靠补偿。

分布式锁还需考虑持有者标识、租约、续期及过期后旧持有者继续执行的问题。释放时不能直接删除可能已属于别人的锁；某些业务还需要由下游校验递增 fencing token，拒绝过期持有者的写入。

现有课程没有 Redis/Redisson 实现，也没有验证多进程竞争、故障恢复和数据库唯一约束。

## 十一、Day70：怎样做有证据的并发验收？

Day70 提交 20 个任务，竞争同一个 AtomicInteger：

```java
if (accepted.compareAndSet(0, 1)) {
    // 当前实现为空
}
```

它能展示同一个原子变量从 0 到 1 的竞争，但成功分支为空，没有实际审核、数据库写入或外部副作用。最终值是 1，不等于真实审核业务已经验证了“只执行一次”。

更完整的验收应至少检查：

| 场景 | 需要的证据 |
|---|---|
| 原子计数 | 所有任务完成后结果等于预期 |
| 同一请求竞争 | 成功分支执行次数为 1 |
| 多个不同请求 | 每个请求分别被正常处理 |
| 线程池饱和 | 拒绝行为稳定可复现且被调用方感知 |
| 超时与取消 | 后台任务状态和资源释放符合约定 |
| ThreadLocal 清理 | 后续复用线程的任务不读到旧身份 |
| 缓存失效 | 回源次数、返回内容和故障行为正确 |
| 异常退出 | 锁、连接和线程池有明确清理路径 |

使用 CountDownLatch 等工具协调启动和结束，比依赖固定 sleep 更可控；等待也应有超时，避免测试永久挂起。通过 submit 提交任务时，还要读取 Future 或采用其他可靠方式收集任务异常，不能只看主线程打印结果。

**本文整理时，当前 concurrency-lab 没有 src/test/java 测试目录，POM 也未配置测试依赖；没有运行新的构建或并发实验。** 日志中的“期望值”“入口已就绪”属于说明，不是自动化断言。后续增加测试后，要检查实际测试数量、失败、错误与跳过统计。

## 十二、阶段自测与综合练习

- [ ] 能解释 count++ 为什么不是原子操作。
- [ ] 能区分可见性、有序性和原子性。
- [ ] 能为共享状态选择锁或原子变量，并说明保护范围。
- [ ] 能解释有界队列、拒绝策略和线程池关闭。
- [ ] 能区分等待超时、任务取消和任务真正停止。
- [ ] 能在工作线程 finally 中清理 ThreadLocal。
- [ ] 能区分本地缓存与 Redis，解释缓存失效的边界。
- [ ] 能区分缓存穿透、热点失效和集中失效。
- [ ] 能解释互斥为什么不等于幂等。
- [ ] 能区分单进程实验与多实例业务验证。

综合练习可以围绕“教师审核任务”展开：使用有界线程池处理任务，显式传递可信身份，以业务请求编号设计幂等规则，为同一请求竞争增加断言，模拟处理失败与超时，并检查所有任务和资源是否真正结束。先完成本地可重复实验，再引入数据库和 Redis，逐步验证多实例下的行为。

下一阶段将进入外部 HTTP 调用、重试、状态机、回调和任务发布。线程池容量、上下文、超时以及幂等边界，会继续影响这些业务的正确性。

**完整源码与每日文档：[https://github.com/qishuixian/javaProject](https://github.com/qishuixian/javaProject)**
