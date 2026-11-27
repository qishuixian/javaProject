# Day52：老师与管理员的数据范围

Day51 区分认证和授权；今天进一步明确：**不同身份能访问哪些记录？**

使用 spring-boot-lab 的固定内存数据，不连接数据库。Day52 和 Day53 共用一套实现，Day52 理解范围计算，Day53 验证所有查询入口一致。

## 1. 启动

IDEA 选择 spring-boot-lab、JDK 8，运行 Day33Application.main，程序实参：

```text
--spring.profiles.active=local --server.port=8081
```

本课接口仅在 local 下存在。以下公开凭据仅用于本地教学，不能部署成生产登录方案：

| Authorization | 服务端身份 | 允许范围 |
| --- | --- | --- |
| Bearer day52-alice | 老师，10001 | 张老师自己 |
| Bearer day52-bob | 老师，10002 | 李老师自己 |
| Bearer day52-admin | 管理员 | 三位测试教师 |

第三位教师为 10003 王老师。管理员是服务端映射的角色，不是“teacherId=0 就自动成为管理员”。Day51 的凭据保持原样，不用于本课接口。

## 2. 先看两个列表

```powershell
$base = 'http://127.0.0.1:8081/api/day52/teachers'
$teacher = @{ Authorization = 'Bearer day52-alice' }
$admin = @{ Authorization = 'Bearer day52-admin' }
Invoke-RestMethod -Uri $base -Headers $teacher | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri $base -Headers $admin | ConvertTo-Json -Depth 5
```

老师响应 total=1，records 只有 10001；管理员 total=3。本课没有分页，total 是经过权限和筛选后实际返回的条数，不是整个系统无权限限制的总数。

## 3. 请求筛选只能收窄

```powershell
Invoke-RestMethod -Uri "${base}?teacherId=10002&role=admin" -Headers $teacher
```

结果 total=0、records=[]。原因：

```text
老师允许范围 {10001}
请求筛选     {10002}
两者交集     {}
```

不能写成“传了 teacherId 就只按这个编号查，否则才应用权限”。权限必须始终存在。

管理员请求同样筛选则得到 10002。`role=admin` 和 `X-Role: admin` 都不会改变身份；只有本地凭据映射决定 administrator 字段。

## 4. 看源码调用链

```text
ScopeIdentityConfig 验证实验凭据
 → request 属性中的 ScopeIdentity
 → ScopedTeacherController
 → TeacherScopeService.allowedIds()
 → 权限范围与请求条件求交集
 → 返回 TeacherResponse
```

- [身份配置](../spring-boot-lab/src/main/java/learning/boot/day52/ScopeIdentityConfig.java)
- [范围计算](../spring-boot-lab/src/main/java/learning/boot/day52/TeacherScopeService.java)
- [查询入口](../spring-boot-lab/src/main/java/learning/boot/day52/ScopedTeacherController.java)

核心逻辑：

```java
teachers.stream()
    .filter(t -> allowed.contains(t.getId()))
    .filter(t -> requestedId == null || requestedId.equals(t.getId()))
```

第一个 filter 保留有权访问的教师；第二个 filter 应用可选编号筛选。`requestedId == null` 表示“不额外筛选”，不是“不检查权限”。两个 filter 连用，相当于 AND。

本课列表很小，所以在内存计算。真实数据库应把业务线、身份范围和请求条件落实到 SQL，避免先查全库再过滤造成额外暴露或性能问题。

## 5. 列表空结果与详情 403

alice 查询 `/api/day52/teachers/10002` 返回 403。她的列表按 10002 筛选则返回 200 空列表。两者都没有返回越权数据，只是接口语义不同。

管理员查询不存在的 `/api/day52/teachers/99999` 返回 404。老师查询不属于自己范围的编号，先按权限返回 403，不提供该编号是否存在的判断。

业务必须明确这种协议，而不是让各接口随机决定。Day54 会继续学习权限提供方异常、空范围等失败处理。

## 6. 自动化验证

[Day52ScopeTest.java](../spring-boot-lab/src/test/java/learning/boot/day52/Day52ScopeTest.java) 包含 3 个测试，验证老师/管理员范围差异、请求字段无法提权、管理员筛选以及不存在的详情。

测试使用真实拦截器、Service 和固定数据，通过 MockMvc 请求，没有模拟身份提供方跳过认证。角色对象不可变，保存在当前 request，不使用静态当前用户。

## 7. 对照目标项目与验收

目标 `E:\code\java\aic-teaching-service\aic-teaching-service-service\src\main\java\cn\vipthink\aic\teaching\security\TeacherAccessService.java` 提供 getAllowedTeacherIds 和 hasUnrestrictedTeacherAccess 等方法。范围由 DataScopeProvider 提供，而不是由请求 role 字段决定。本课只比较这一职责，未验证目标的完整认证链或生产权限。

- [ ] 老师列表只有自己，管理员能看全部测试教师。
- [ ] teacherId 筛选与权限取交集。
- [ ] role 或 X-Role 不能授予管理员权限。
- [ ] 能解释列表空结果、详情 403 与管理员 404 的区别。

## 8. 本次验证

2026-11-27：JDK 8、临时 Maven 3.9.9 执行 spring-boot-lab package，新增 Day52 的 3 个与 Day53 的 4 个测试，连同已有测试共 21 个全部通过，无失败/错误/跳过，BUILD SUCCESS。详细网络验证见 Day53 记录。未实际操作 IDEA，未验证真实数据库或生产身份服务。

继续：[Day53 查询权限一致性](DAY53_SCOPE_CONSISTENCY.md)。
