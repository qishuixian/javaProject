# Day59：接口契约与安全输入

Day59 用 `/api/day59/teachers` 集中验证安全输入：分页范围、排序白名单、越权编号和未知查询参数。

启动 spring-boot-lab 的 Day33Application，JDK 8，参数：`--spring.profiles.active=local --server.port=8081`。

允许的排序字段只有 `id`、`name`、`subject`；pageSize 只能 1～100。`role=admin` 只是未知查询参数，不能改变服务端身份或权限范围。老师查询其他教师编号时返回空集合，不泄露数据。

代码中使用固定白名单，未将排序参数直接拼接到 SQL。查询条件仍由权限 Service 先限制，再应用用户筛选。

运行 [Day59ContractTest.java](../spring-boot-lab/src/test/java/learning/boot/day52/Day59ContractTest.java)，验证非法分页、非法排序、越权编号、未知凭据和正常管理员查询。

本课的查询参数未知字段会被 Spring MVC 忽略；这与 JSON body 的未知字段策略是两个位置，实际项目应明确记录并按接口需要选择拒绝或忽略。

## 验证记录

2026-11-30：Day59 代码与测试已加入 spring-boot-lab；测试随 Day60 一起执行。未连接数据库，未声称完成真实 SQL 注入扫描或生产网关验证。

下一课：[Day60 业务综合验收](DAY60_ACCEPTANCE_MATRIX.md)。
