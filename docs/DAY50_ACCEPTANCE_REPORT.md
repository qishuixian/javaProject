# Day50 数据访问验收记录

执行日期：2026-11-27（Asia/Shanghai）。此文件保存本次结果摘要，不代表以后改动后仍自动有效。

## 环境与命令

Windows、JDK 8，使用临时目录中的 Apache Maven 3.9.9。未修改系统 Maven PATH。运行位置为 `E:\my\javaProjects`。

三次实际调用均使用 `$env:TEMP/day33-maven/apache-maven-3.9.9/bin/mvn.cmd`，参数分别为：

```text
-B -f mybatis-lab/pom.xml package
-B -f datasource-lab/pom.xml package
-B -f spring-boot-lab/pom.xml package
```

未跳过测试。独立模块构建并行执行，各自等待结束并检查退出码，均为 0。

## 本次结果

| 模块 | Tests run | Failures | Errors | Skipped | 构建 |
| --- | ---: | ---: | ---: | ---: | --- |
| mybatis-lab | 38 | 0 | 0 | 0 | BUILD SUCCESS |
| datasource-lab | 6 | 0 | 0 | 0 | BUILD SUCCESS |
| spring-boot-lab | 8 | 0 | 0 | 0 | BUILD SUCCESS |
| 合计 | 52 | 0 | 0 | 0 | 全部成功 |

mybatis-lab 中 Day50 新增 3 个测试全部通过：

- committedRecordIsVisibleToFiltersAndPages：提交可见，组合筛选及分页总数正确，清理后总数恢复。
- rollbackLeavesNeitherRecordNorInflatedTotal：抛异常后无残留，总数及列表不变。
- allPagesMatchFilteredResultWithoutDuplicates：各页汇总与完整结果相同，无重复，空页仍保留正确 total。

新增测试没有测试级 Transactional，没有 MockBean；事务结论来自 Service 返回后的数据库查询。原有映射、参数绑定、分页边界、回滚、隔离、索引、批量与路由实验也在对应模块中执行。

## 可追溯输出

每个模块 `target/surefire-reports/` 保存本次 XML/TXT 测试报告，target 被 Git 忽略，后续构建会覆盖它。Day50 的详细报告：

- [Day50 测试报告](../mybatis-lab/target/surefire-reports/learning.persistence.Day50DataAccessAcceptanceTest.txt)

完整构建日志保存在本机临时目录，可能被系统清理：

```text
%TEMP%/day50-mybatis-lab.log
%TEMP%/day50-datasource-lab.log
%TEMP%/day50-spring-boot-lab.log
```

本 Markdown 是纳入源码的持久摘要；如需审计新的代码状态，请重新执行命令，不引用旧数字作为新验证结果。

## 验证范围

确认：当前 Java 代码编译、三个模块打包、上述测试断言在本机通过。数据库实验使用 H2，多数据源使用 Hikari 池，Web 测试使用 MockMvc。

未确认：真实 MySQL SQL/事务/索引行为、公司项目构建与数据库、浏览器/IDEA 操作、HTTP 网络部署、生产并发性能或跨库原子提交。本次没有重新启动三个 JAR 做额外网络验证，没有运行 java-basics 等更早模块。

后续验收应保留同样的命令、退出码、测试数量和验证边界；不要将“构建成功”扩大成“生产可用”。
