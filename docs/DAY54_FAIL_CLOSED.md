# Day54：权限失败时不能放开数据

今天解决：**权限服务报错、没有权限数据、账号被禁用时，接口应该怎么返回？**

核心原则：无法确认允许范围时，不返回受保护数据。这通常称为 fail closed（失败时保持拒绝）。但“空范围”和“权限服务故障”不是一回事，不能全部混成 200 空列表。

## 1. 运行方式

沿用 spring-boot-lab、JDK 8，运行 Day33Application.main，程序实参：

```text
--spring.profiles.active=local --server.port=8081
```

接口仅在 local 下启用，没有数据库依赖。Day51～53 的历史示例保持原有行为，本课独立路径为 `/api/day54/teachers`。

## 2. 六个本地实验身份

| Authorization | 服务端模拟情况 | 列表结果 |
| --- | --- | --- |
| Bearer day54-normal | 有权访问 10001 | 200，张老师 |
| Bearer day54-empty | 有效空范围 | 200，total=0 |
| Bearer day54-error | 提供方抛异常 | 503 |
| Bearer day54-null | 提供方返回 null | 503 |
| Bearer day54-invalid | 集合含 null 编号 | 503 |
| Bearer day54-disabled | 已禁用账号 | 403 |

缺失或未知凭据返回 401。以上公开凭据只用于本地教学，不是生产认证方案；故障状态由服务端映射决定，客户端传 `state=normal`、`enabled=true`、`role=admin` 都不会改变结果。

## 3. 先观察正常与空范围

```powershell
$base = 'http://127.0.0.1:8081/api/day54/teachers'
$normal = @{ Authorization = 'Bearer day54-normal' }
$empty = @{ Authorization = 'Bearer day54-empty' }
Invoke-RestMethod -Uri $base -Headers $normal | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri $base -Headers $empty | ConvertTo-Json -Depth 5
```

空范围是明确知道“没有可见教师”，所以列表返回成功的空集合。不应把空集合解释成“不限制”。

空范围访问详情 `/10001` 返回 403；访问 `/candidates` 返回 `[]`；访问 `/export` 只返回 CSV 表头。它们都没有泄露数据。

## 4. 看故障响应与状态码

PowerShell 的 Invoke-RestMethod 遇到 503 会抛异常；以下写法能直接显示状态与响应体：

```powershell
Add-Type -AssemblyName System.Net.Http
$client = New-Object System.Net.Http.HttpClient
$client.DefaultRequestHeaders.Add('Authorization', 'Bearer day54-error')
try {
  $response = $client.GetAsync('http://127.0.0.1:8081/api/day54/teachers').GetAwaiter().GetResult()
  try {
    [int]$response.StatusCode
    $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
  } finally { $response.Dispose() }
} finally { $client.Dispose() }
```

预期 503，JSON 包含：

```json
{"code":"SCOPE_UNAVAILABLE","message":"权限暂不可用，请稍后重试","requestId":"本次错误标识"}
```

500/503 不应被吞掉后返回全量列表，也不应假装“权限正常但没有数据”。503 明确告诉调用方本次权限判断不可用。前端应显示错误，不能自行降级为请求无权限接口。

## 5. null 和空集合为什么不同

[DemoScopeProvider.java](../spring-boot-lab/src/main/java/learning/boot/day54/DemoScopeProvider.java) 模拟权限提供方。

- `Collections.emptySet()`：合法结果，允许集合为空。
- `null`：没有提供有效结果，不知道真实范围。
- 集合含 null 或非正编号：违反本课的范围协议，拒绝整个结果。

不能只删掉无效元素继续返回其余记录，否则可能把不完整或损坏的权限响应当成可靠数据。本课遇到无效结果整体返回 503。

## 6. 失败保护在哪一层

```text
FailureIdentityConfig：认证，并拒绝禁用账号
 → Day54Controller
 → FailClosedTeacherService.scope：获取并验证权限
 → 过滤数据或检查详情权限
 → 正常响应

提供方异常/无效结果 → ScopeUnavailableException → Day54Advice → 503
```

[FailClosedTeacherService.java](../spring-boot-lab/src/main/java/learning/boot/day54/FailClosedTeacherService.java) 中最关键的是：

```java
try {
    Set<Long> ids = provider.allowedIds(account);
    // 验证结果，再复制成本次操作的范围
} catch (RuntimeException error) {
    throw new ScopeUnavailableException(error);
}
```

catch 范围只包住提供方与结果验证，没有把整个业务方法所有异常都变成权限故障。没有返回 null、默认全量或者管理员范围。实际远程超时若以异常抛出会走失败分支；本课没有模拟真实网络或配置超时、重试。

每个操作只获取一次权限并复制集合，再据此判断。没有缓存上次正常范围，不会因为前一个请求成功，就在下次权限失败时继续沿用它。

## 7. 禁用账号在哪里拦截

[FailureIdentityConfig.java](../spring-boot-lab/src/main/java/learning/boot/day54/FailureIdentityConfig.java) 根据服务端固定账号状态，在 Controller 执行前返回 ACCOUNT_DISABLED/403。Service 也对禁用状态做拒绝。

生产系统需要从可信账号状态来源判断是否禁用，并考虑状态更新与会话失效。本课只是固定状态实验，不能据此宣称已经实现真实账号生命周期管理。

## 8. 导出不能先输出文件再检查权限

[Day54Controller.java](../spring-boot-lab/src/main/java/learning/boot/day54/Day54Controller.java) 先调用 Service 获取授权后的数据，成功后才构造 CSV 与附件响应头。

权限故障时返回 JSON 503，没有 Content-Disposition 下载头，也没有部分教师数据。本课一次性生成很小的固定数据文件；真正的流式大文件导出还需要设计中途失败、数据一致性和资源释放。

[Day54Advice.java](../spring-boot-lab/src/main/java/learning/boot/day54/Day54Advice.java) 把内部异常和堆栈留在服务端日志，响应只包含通用提示与 requestId。用户可提供该标识用于排错，响应不暴露内部异常文本。

## 9. 自动化矩阵

运行 [Day54FailureTest.java](../spring-boot-lab/src/test/java/learning/boot/day52/Day54FailureTest.java)，无需先运行 main。类放在已有权限测试目录，类名和接口为 Day54。

| 状态 | 列表 | 详情 | 候选 | 导出 |
| --- | --- | --- | --- | --- |
| 正常 | 仅本人 | 本人200、他人403 | 仅本人 | 仅本人 |
| 空范围 | 空列表 | 403 | 空数组 | 仅表头 |
| 异常/null/无效集合 | 503 | 503 | 503 | 503，无附件头 |
| 禁用 | 403 | 403 | 403 | 403 |
| 无凭据/未知凭据 | 401 | 401 | 401 | 401 |

新增 4 个测试方法执行多次请求，另外扩展非 local 环境的接口关闭测试。测试使用真实拦截器和故障提供方，通过 MockMvc 验证，不使用 MockBean 绕过身份。

## 10. 对照目标项目

`E:\code\java\aic-teaching-service\aic-teaching-service-service\src\main\java\cn\vipthink\aic\teaching\security\TeacherAccessService.java` 中，DataScopeProvider 缺失时抛 503 业务异常；validate 对 null 范围及无效教师编号同样拒绝，合法空集合则保留。

本课沿用该思路，但没有执行目标服务，也没有断言所有外部异常在目标系统中的 HTTP 映射和本课完全一样。

## 11. 验收

- [ ] 能解释空范围与 null 结果的区别。
- [ ] 不能用 enabled=true 或 role=admin 绕过禁用状态。
- [ ] 权限故障时四种入口都不返回教师数据。
- [ ] 能区分 401、403、503。
- [ ] 明白上次成功的权限不应在未知故障下自动变成放行依据。

## 12. 本次验证记录

2026-11-27：JDK 8 与临时 Maven 3.9.9 执行 spring-boot-lab package，新增 4 个测试连同旧测试共 25 个全部通过，无失败、错误或跳过，BUILD SUCCESS。通过真实 MVC 拦截器与 Service 验证失败矩阵、响应中无教师数据/内部异常文本、导出失败无附件头，以及故障后正常请求不复用失败状态。非 local 的接口关闭测试也通过。git diff --check 通过。

本次未单独启动 JAR 做真实 HTTP 端口验证，未操作 IDEA，未连接数据库或外部权限服务。测试中 ERROR 堆栈是故意触发提供方故障产生的预期日志。

下一课 Day55：业务计数口径，区分完整授权范围数量与筛选后数量。
