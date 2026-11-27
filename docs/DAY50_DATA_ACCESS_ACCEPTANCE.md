# Day50：数据访问阶段验收

今天不引入新框架，而是把 Day41～49 的能力串起来：**数据提交后能查到、分页总数正确、失败回滚后没有残留。**

完成测试不是“所有数据库问题都解决了”，而是为当前行为留下可重复执行的证据。本阶段默认 H2，未连接 MySQL 或公司数据库。

## 1. 先运行今天的验收

IDEA 选择 **mybatis-lab** 模块、**JDK 8**，打开 [Day50DataAccessAcceptanceTest.java](../mybatis-lab/src/test/java/learning/persistence/Day50DataAccessAcceptanceTest.java)，运行整个类。

预期新增 **3 个测试通过**。不需要先运行 main，不需要浏览器或数据库服务。

安装 Maven 后：

```powershell
Set-Location E:\my\javaProjects\mybatis-lab
mvn -Dtest=Day50DataAccessAcceptanceTest test
```

如果找不到 mvn，可直接使用 IDEA Maven 工具执行 test；系统 PATH 与 IDEA 的 Maven 配置是两回事。

## 2. 三个测试分别证明什么

### 提交 → 组合筛选 → 分页可见

1. 记录“事务实验”科目原有总数。
2. 调用 Day45 的事务方法插入一个具有独特姓名的教师，正常返回并提交。
3. 用姓名、科目、最小编号三个条件查询，得到恰好一条。
4. 用该科目分页，验证 total 增加 1，并且返回记录包含新教师。
5. 换成不匹配的科目，验证结果为空。
6. finally 清理本测试的教师，再确认总数恢复。

这里同时调用 Day43、Day44、Day45 的真实 Service 与 Mapper，不是给它们设置假返回值。

### 回滚 → 查询无残留 → 总数不膨胀

```java
assertThrows(IllegalStateException.class,
    () -> transactions.runtimeFailure(name));
assertTrue(search.search(name, "事务实验", null, null, null).isEmpty());
```

第一句只说明抛了异常，第二句才开始检查数据结果。测试还比较回滚前后分页 total 和记录编号，避免“报错了但是数据已经写入”的误判。

### 逐页读取 → 与完整筛选结果一致

先查询全部 Java 教师，按 id 排序；再按每页 1 条读取各页，收集所有编号。断言：

- 每一页 total 都等于完整筛选数量。
- 汇总顺序与完整查询一致。
- 编号不重复，也没有遗漏。
- 超出末页为空，但 total 不会变成 0。

这里固定同一科目，分页的 subject、id 排序与完整查询的 id 排序一致。不能拿不同排序规则的两个结果直接断言顺序相同。

## 3. 为什么测试没有外层 Transactional

今天要观察 Service 返回后真实提交的状态。如果测试本身也开启事务，业务事务可能加入测试事务，自动回滚又可能掩盖真实提交/回滚边界。

因此沿用 Day45 的方式：不加测试级事务，使用唯一姓名，在 finally 只删除本测试创建的数据，不清空整张表。断言在清理前执行，不能把测试清理当成业务回滚。

测试默认串行执行，在受控数据上验证静态分页结果，没有验证并发插入/删除下的快照一致性。Day44 的 count 与列表查询仍是两次 SQL。

## 4. 阶段能力检查表

| 课程 | 要能解释的事情 | 对应证据 |
| --- | --- | --- |
| Day41 | Mapper、XML、参数、结果映射如何对应 | MapperIntegrationTest |
| Day42 | BaseMapper 与自定义 SQL 的职责 | CRUD 与聚合断言 |
| Day43 | 可选条件、值绑定与排序白名单 | Day43DynamicSqlTest |
| Day44 | 当前页、筛选总数、表内总数 | Day44PaginationTest |
| Day45 | 回滚规则、同类调用、异常捕获 | Day45TransactionTest |
| Day46 | RC/RR、普通读与锁定读 | Day46IsolationTest |
| Day47 | 索引计划、扫描量与结果不变 | Day47IndexTest |
| Day48 | N+1、批量补充、空集合 | Day48BatchTest |
| Day49 | 切库、事务连接与连接池 | datasource-lab 的 Day49DatasourceTest |
| Day50 | 提交、筛选、分页、回滚跨功能验收 | 今天新增的 3 个测试 |

不用背完所有注解。能沿调用链解释行为，并能通过实验确认，就达到了本阶段的学习目标。

## 5. 如何执行本阶段回归

三个模块是独立工程，仓库根目录不是聚合 Maven 父工程。在仓库根目录使用 -f 指定：

```powershell
Set-Location E:\my\javaProjects
mvn -f mybatis-lab/pom.xml package
mvn -f datasource-lab/pom.xml package
mvn -f spring-boot-lab/pom.xml package
```

package 默认包含测试与打包，不要加 skipTests。每条命令分别检查 BUILD SUCCESS 和 Tests run 汇总，不能只看最后一个命令退出码就认定前三个都成功。

测试日志里可能有故意制造的异常、SQL 警告或锁等待超时。先看用例是否预期该异常，再看 Failures、Errors、Skipped，不要只凭出现 ERROR 字样认定测试失败。

## 6. 证据边界

- Web 切片测试使用模拟 Service，不验证真实 SQL。
- Spring Boot 完整上下文测试可能使用内存 Map，并非数据库持久化。
- mybatis-lab 使用真实 H2 SQL、事务和 JDBC 连接，不代表 MySQL 的方言、锁或执行计划相同。
- datasource-lab 使用两个真实 H2 数据源与 Hikari 池，但不证明跨库写入原子性。
- 本次 Maven 测试不会自动验证 IDEA 点击路径、真实 HTTP 端口、浏览器跨域或公司系统部署。

下一步若切换到真实 MySQL，应单独准备隔离测试库、驱动与初始化迁移方案，重新验证 SQL、事务与数据库特有行为。不能直接把实验的自动建表配置指向业务库。

本次执行记录见 [Day50 验收报告](DAY50_ACCEPTANCE_REPORT.md)。

## 7. 自测问题

- [ ] 为什么查询结果正确还要检查 SQL 次数和执行计划？
- [ ] 为什么 count 和列表必须使用相同权限与筛选条件？
- [ ] 为什么抛异常不代表数据一定回滚？
- [ ] 为什么已经开启事务后，DS 注解不一定切换连接？
- [ ] 为什么所有 H2 测试通过仍不能宣称 MySQL 验证完成？
- [ ] 能否独立复现一个失败场景，再解释它对应哪个断言？

下一课 Day51：身份认证与授权，区分“你是谁”和“你能看哪些数据”。
