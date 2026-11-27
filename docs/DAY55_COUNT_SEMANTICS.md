# Day55：databaseTotal 与 total 到底数什么

今天解决：**页面上的“全部数量”“筛选后数量”“当前页数量”，分别应该是多少？**

最重要的一点：本课的 databaseTotal 不是物理数据库全表数量，而是**当前身份完整授权范围内、未加用户筛选的数量**。名字不能代替业务定义。

## 1. 三个数量

固定数据为张老师/Java、李老师/数学、王老师/英语，沿用 Day52 的身份范围。

| 字段 | 本课定义 | 是否受用户筛选影响 | 是否受分页影响 |
| --- | --- | --- | --- |
| databaseTotal | 当前用户完整授权范围数量 | 否 | 否 |
| total | 授权范围内，满足筛选的数量 | 是 | 否 |
| currentCount | 当前页实际返回条数 | 是 | 是 |

这三个数量都不能突破权限。老师只能看自己，所以即使系统有三位教师，他的 databaseTotal 也只能是 1。

注意与 Day44 区别：Day44 的“表内总数”只是独立数据库实验；今天的 databaseTotal 是业务字段，有明确授权约束，不能直接套用无权限 COUNT(*)。

## 2. 运行

使用 spring-boot-lab、JDK 8，运行 Day33Application.main，程序实参：

```text
--spring.profiles.active=local --server.port=8081
```

GET 接口：`/api/day55/teachers`。仅 local 启用，不连接数据库。

仍使用本地实验凭据 `Bearer day52-alice`、`Bearer day52-bob`、`Bearer day52-admin`。公开凭据仅供本地学习，不是生产登录方案。

## 3. 先看管理员默认第一页

```powershell
$base = 'http://127.0.0.1:8081/api/day55/teachers'
$headers = @{ Authorization = 'Bearer day52-admin' }
Invoke-RestMethod -Uri $base -Headers $headers | ConvertTo-Json -Depth 5
```

默认 page=1、pageSize=2，响应核心内容：

```json
{
  "databaseTotal": 3,
  "total": 3,
  "page": 1,
  "pageSize": 2,
  "currentCount": 2,
  "records": [
    {"id":10001,"name":"张老师","subject":"Java"},
    {"id":10002,"name":"李老师","subject":"数学"}
  ]
}
```

不要把 records.size() 用作 total，否则前端会以为只有两位教师。

## 4. 加筛选后怎样变化

```powershell
Invoke-RestMethod -Uri "${base}?subject=Java" -Headers $headers | ConvertTo-Json -Depth 5
```

得到 databaseTotal=3、total=1、currentCount=1。筛选不改变允许范围，只从允许范围里选出 Java 教师。

再加 `teacherId=10002`，两个条件是 AND，没有教师同时满足，所以 databaseTotal=3、total=0、records=[]。

subject 是精确匹配，先 trim；空白按不筛选处理。teacherId 也是筛选值，不是当前用户身份。

## 5. 换成老师再尝试“提权”

```powershell
$headers = @{ Authorization = 'Bearer day52-alice' }
Invoke-RestMethod -Uri "${base}?teacherId=10002&role=admin" -Headers $headers | ConvertTo-Json -Depth 5
```

得到 databaseTotal=1、total=0、currentCount=0。role=admin 不会修改服务端身份，也不能让 databaseTotal 变成 3。

即使 records 没泄露姓名，如果 total 或 databaseTotal 使用了无权限全库统计，也可能透露不该知道的数据规模。权限需要同时覆盖记录和计数。

## 6. 分页只改变当前页

管理员不筛选，默认每页 2 条：

| page | databaseTotal | total | currentCount | records |
| --- | ---: | ---: | ---: | --- |
| 1 | 3 | 3 | 2 | 10001、10002 |
| 2 | 3 | 3 | 1 | 10003 |
| 3 | 3 | 3 | 0 | 空 |

超出末页不意味着 total=0。只有筛选后没有匹配数据，total 才为 0。本课允许超出末页返回空结果；page<1 或 pageSize 不在 1～100 返回 400。

## 7. 源码按这个顺序读

- [Day55CountController.java](../spring-boot-lab/src/main/java/learning/boot/day55/Day55CountController.java)：接收身份、筛选、页码。
- [TeacherCountService.java](../spring-boot-lab/src/main/java/learning/boot/day55/TeacherCountService.java)：先授权，再筛选，最后分页。
- [CountedTeacherPage.java](../spring-boot-lab/src/main/java/learning/boot/day55/CountedTeacherPage.java)：明确响应字段。

核心过程：

```text
scopes.visible(actor, null) → authorized → databaseTotal
authorized + teacherId/subject → filtered → total
filtered 按 id 排序后分页 → records → currentCount
```

`visible(actor, null)` 的 null 只是“不额外加 teacherId 筛选”，并不跳过权限。这里复用 Day52 的 Service，只取得一次完整授权快照，不能从请求参数创建管理员身份。

当前数据只有三条且不可变，为了观察集合关系，在内存中筛选、分页。生产数据库不应照搬“先加载所有授权数据再分页”；通常要执行完整授权数量 COUNT、授权加筛选 COUNT、授权加筛选分页查询，并共享业务线、有效状态、权限等必要条件。

如果真实数据会并发变化，多条 SQL 之间的时间一致性还需要事务/快照或其他明确协议。内存演示不能证明这些数据库行为。

## 8. 与 Day54 的关系

Day55 复用 Day52 的固定正常身份提供方式，不提供 Day54 的故障凭据。它没有异常后切换到全表统计的降级路径；依赖调用若失败，也不能拿“无权限条件的总数”补上响应。

真实系统应把 Day54 的失败保护与今天的统计协议一起实现：权限不确定时拒绝返回受保护计数，不能假装所有人都可见，也不应把故障伪装为合法 0。

## 9. 对照目标项目

查看 `E:\code\java\aic-teaching-service\aic-teaching-service-api\src\main\java\cn\vipthink\aic\teaching\api\dto\ConversationDataPage.java`，可以看到 total 与 databaseTotal 两个字段和相应构造参数。

DTO 只能告诉我们“有哪些字段”，不能单凭名字断言具体 SQL 的权限与计数语义。需要继续追 Service 中赋值和对应 Mapper。本次只对照字段结构，没有运行目标服务，也没有证明其实际计数与本课完全一致。

## 10. 自动化验收

直接运行 [Day55CountTest.java](../spring-boot-lab/src/test/java/learning/boot/day52/Day55CountTest.java)，无需启动 main。5 个测试覆盖：

- 管理员第一页 3/3/2。
- 筛选改变 total，完整授权数量不变；组合筛选无结果。
- 老师不能通过 role/header/目标编号获知全量计数。
- 第二页、超出末页与极大页码不改变总数。
- 非法分页及缺失/未知凭据被拒绝。

非 local 环境关闭接口的旧测试也扩展到 Day55。

- [ ] 能解释 databaseTotal 为什么不等于全表行数。
- [ ] 能说明筛选、分页、身份变化各影响哪些数字。
- [ ] 能解释记录未泄露但计数仍可能泄露的原因。
- [ ] 能按“先授权→筛选→分页”追完整调用链。

## 11. 本次验证记录

2026-11-27：JDK 8 与临时 Maven 3.9.9 执行 spring-boot-lab package，新增 5 个测试连同旧测试共 30 个全部通过，失败/错误/跳过均为 0，BUILD SUCCESS。验证使用 MockMvc 经过真实身份拦截器、范围 Service 和计数逻辑；未连接数据库，未单独启动 JAR 验证 HTTP 端口，未操作 IDEA。其他学习模块没有重复构建。

下一课 Day56：Excel 导入，校验重复教师、空列和非法格式，生成逐行错误。
