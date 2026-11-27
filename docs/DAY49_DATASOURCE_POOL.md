# Day49：多数据源、@DS 与连接池

今天解决两个问题：**一次查询到底使用哪个数据库？查询要用的连接从哪里来？**

新建独立 [datasource-lab](../datasource-lab/pom.xml)，使用 Java 8、Boot 2.3.10、dynamic-datasource 4.3.1 和 HikariCP。两个数据库都是本地进程内的 H2，不需要安装 MySQL。模块没有 Web 端口，不改前几课的数据源。

## 1. 怎么运行

1. IDEA 右键 `datasource-lab/pom.xml` → Add as Maven Project，等待同步。
2. 模块选择 **datasource-lab**，JRE 选择 **JDK 8**。
3. 运行 [DatasourceLabApplication.main()](../datasource-lab/src/main/java/learning/datasource/DatasourceLabApplication.java)，程序实参留空。
4. 程序打印五种结果后关闭连接池并退出。

```text
Day49 默认库：master
Day49 跨Bean切库：archive
Day49 同类调用：master
Day49 外层事务已绑定：master
Day49 新事务切库：archive
```

运行 [Day49DatasourceTest.java](../datasource-lab/src/test/java/learning/datasource/Day49DatasourceTest.java) 可验证全部 6 个实验，包含不存在的数据源和连接池耗尽。测试无需先启动 main。

## 2. 两个库为什么放一样的表

两个库都有 marker 表、id=1 的行，但 label 分别为 master 和 archive。SQL 完全相同：

```sql
SELECT label FROM marker WHERE id=1;
```

如果返回不同 label，就能直接判断使用了哪个库。初始化器通过实际数据源分别建表插入；每次独立进程启动重新准备内存数据，不是通过修改查询字符串伪造结果。

master 在这里仅是默认库的名字，archive 仅是另一个独立库；没有配置主从复制、读写分离或数据同步。

## 3. 读配置

[application.yml](../datasource-lab/src/main/resources/application.yml) 的主要部分：

```yaml
spring:
  datasource:
    dynamic:
      primary: master
      strict: true
      hikari:
        max-pool-size: 2
        min-idle: 1
        connection-timeout: 1000
```

- primary：没有指定数据源时选择 master。
- strict=true：指定不存在的名称时报错，避免悄悄回到默认库。
- datasource 下的 master/archive：两个数据源的连接配置。
- max-pool-size=2：每个池最多 2 个连接，是本课实验值，不是生产建议。
- min-idle=1：维护空闲连接的目标下限，仍受池大小与创建时机等影响。
- connection-timeout=1000：借连接最多等待约 1000 毫秒，不是 SQL 执行超时，也不是 Day46 的数据库锁等待超时。

数据源分别指定 HikariDataSource 类型。它们拥有独立连接池；这里不是两个库共享总共两个连接。

## 4. @DS 是什么

[ArchiveService.java](../datasource-lab/src/main/java/learning/datasource/ArchiveService.java)：

```java
@DS("archive")
public String read() {
    return jdbc.queryForObject("SELECT label FROM marker WHERE id=1", String.class);
}
```

DS 注解来自 dynamic-datasource，不是 Java 或 Spring 原生语法。它通过代理拦截，在当前线程调用期间设置数据源选择信息，并在退出时恢复。

JdbcTemplate 不需要每个方法都重新指定 URL；真正获取连接时，由路由数据源根据当前选择决定访问哪个实际数据源。

## 5. 为什么 this 调用返回 master

```java
public String selfCall() { return this.read(); }
```

selfCall 没有 DS 标记，this.read 不经过 DS 代理，所以保持默认 master。这和 Day38 的 AOP、Day45 的事务代理边界一致。

另一种情况：RoutingService 注入 ArchiveService，再调用 archive.read，经过代理，因此得到 archive。测试还检查调用结束后默认查询仍为 master，验证选择信息没有残留。

## 6. 为什么外层事务下仍读 master

[RoutingService.java](../datasource-lab/src/main/java/learning/datasource/RoutingService.java)：

```java
@Transactional
public String alreadyBound() {
    primary();
    return archive.read();
}
```

事务已在默认数据源上取得并绑定连接；之后即使跨 Bean 的 DS 代理设置了 archive，JdbcTemplate 仍会取得本事务绑定的连接，得到 master。

**切换路由标记，不等于切换已经取得的连接。** 不能看到 DS 注解就认定事务里的每条 SQL 都会自动去对应数据库。

本课 newTransaction 同时声明 DS(archive) 和 Transactional(REQUIRES_NEW)，从另一个 Bean 调用时挂起外层事务，开启新的事务、取得 archive 连接，因此读到 archive。当前依赖版本的代理顺序会由测试实际验证。

REQUIRES_NEW 不是分布式事务方案：内层是独立事务，未来如果写入并提交，外层回滚并不会自动撤销内层提交。本课只验证连接选择，没有验证跨库写入的原子提交。

## 7. 名称写错会怎样

missing 方法声明 `@DS("missing")`。因为 strict=true，查询时抛 CannotFindDataSourceException，测试验证该类型，并检查后续默认查询仍正常。

不要为了消除报错随意关闭 strict。误拼库名却落到默认库可能比立即失败更难发现。数据库名、配置中的数据源键名、DS 字符串不是可任意混用的概念。

## 8. 连接池实验

测试从 master 的物理池借出两个连接并暂不归还；第三次借用没有可用连接，在约定等待时间后抛 SQLTransientConnectionException。关闭前两个连接后，再借用成功。

池化连接的 close 通常表示归还池，不代表立刻销毁底层物理连接。try-with-resources 保证调用 close，避免异常路径泄漏连接。

本测试也检查最大池大小和超时配置实际为 2、1000，而不是只相信 YAML 写了这些值。不精确断言墙钟耗时，以免机器调度波动造成误判。

实验中的连接耗尽不等于数据库锁冲突：前者还没借到连接，后者是已经有连接、SQL 在等锁。慢 SQL、事务太长和连接泄漏都可能增加连接占用，需要结合日志和池指标诊断，不能一律增大连接池。

## 9. 六个测试证明什么

| 测试内容 | 预期 |
| --- | --- |
| 默认与跨 Bean 查询 | master / archive，调用后恢复 master |
| 同类内部调用 | master |
| 不存在的数据源 | 明确异常，后续路由正常 |
| 外层事务已绑定连接 | 仍为 master |
| REQUIRES_NEW 新事务 | archive |
| 连接池耗尽与恢复 | 第三次超时，归还后借用成功 |

这些使用两个真实 H2 数据库和真实 Hikari 池，没有 MockBean，不证明 MySQL 网络故障恢复、生产负载容量或分布式事务正确。

安装 Maven 后可执行：

```powershell
Set-Location E:\my\javaProjects\datasource-lab
mvn test
mvn package
```

package 也会运行测试，一般不必重复执行两条。

## 10. 对照目标项目

目标 `E:\code\java\aic-teaching-service` 根 POM 声明 dynamic-datasource-spring-boot-starter 4.3.1。服务模块的 `src/main/java/cn/vipthink/aic/teaching/mapper/online/OlAdminUserMapper.java` 使用 `@DS("online")`。

可以据此认识目标项目的数据源选择入口，但 online 对应的实际连接、池参数和事务调用链还需看配置与运行环境。本课不连接公司数据源，不复制账号密码，也没有执行目标项目查询。

## 11. 验收

- [ ] 能区分路由数据源、实际数据源和连接池。
- [ ] 能解释为什么跨 Bean 与 this 调用结果不同。
- [ ] 能解释已有事务连接为什么影响切库。
- [ ] 能说明 REQUIRES_NEW 不提供跨库原子性。
- [ ] 能区分借连接超时、SQL 超时与锁超时。
- [ ] 能解释 close 对池化连接的含义。

## 12. 本次验证记录

2026-11-27：JDK 8 与临时 Maven 3.9.9 执行 datasource-lab 的 package，6 个测试全部通过，无失败、错误或跳过，BUILD SUCCESS。实际启动打包 JAR，五种输出与本文一致，进程正常退出并关闭两个池。验证了严格名称检查、事务连接边界和池耗尽后的恢复；未实际操作 IDEA，未验证 MySQL、跨库写入原子性或生产连接池容量。此次仅构建新模块，没有重新运行旧模块全部测试。

下一课 Day50：数据访问验收，汇总筛选、分页、事务和集成测试证据。
