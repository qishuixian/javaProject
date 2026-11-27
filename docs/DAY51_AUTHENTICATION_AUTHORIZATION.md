# Day51：身份认证与授权

今天区分两个问题：**认证是“你是谁”，授权是“你能看什么”。登录成功，不代表能查询所有人的数据。**

回到 spring-boot-lab，使用本地测试身份，不连接数据库。本课不实现注册、密码登录、JWT、过期刷新或生产认证系统。

## 1. 启动与测试身份

IDEA 同步 spring-boot-lab/pom.xml，选择模块 **spring-boot-lab**、**JDK 8**，运行 Day33Application.main。程序实参：

```text
--spring.profiles.active=local --server.port=8081
```

本课 Controller、身份映射和处理器仅在 local profile 下启用；test 或未启用 local 时接口不存在。local 必须只用于本地教学，不应作为生产部署配置。

| Authorization 请求头 | 服务端映射身份 |
| --- | --- |
| Bearer day51-alice | teacherId=10001，张老师 |
| Bearer day51-bob | teacherId=10002，李老师 |

这些公开字符串是实验凭据，不是安全的生产密钥。知道 bob 凭据的人就能使用 bob 身份，因此本课证明的是“经过凭据映射后身份不能被普通请求字段改写”，不是证明凭据本身具有生产安全性。

## 2. 先看自己是谁

```powershell
$headers = @{ Authorization = 'Bearer day51-alice' }
Invoke-RestMethod -Uri 'http://127.0.0.1:8081/api/day51/me' -Headers $headers
```

得到 teacherId=10001。再试：

```powershell
Invoke-RestMethod -Uri 'http://127.0.0.1:8081/api/day51/me?teacherId=10002&role=admin' -Headers $headers
```

仍然是 10001。teacherId、role 查询参数没有参与身份赋值；即使添加 X-Teacher-Id 请求头也不会改变身份。

## 3. 认证之后还要授权

```powershell
Invoke-RestMethod -Uri 'http://127.0.0.1:8081/api/day51/teachers/10001' -Headers $headers
Invoke-RestMethod -Uri 'http://127.0.0.1:8081/api/day51/teachers/10002' -Headers $headers
```

第一条返回张老师，第二条返回 **403 Forbidden**。PowerShell 遇到非 2xx 会报错，这是预期的拒绝响应。

| 请求 | 状态 | 意义 |
| --- | --- | --- |
| 无凭据或未知凭据 | 401，UNAUTHENTICATED | 尚未确认身份 |
| alice 查询自己的 10001 | 200 | 身份和权限均满足 |
| alice 查询别人的 10002 | 403，FORBIDDEN | 已知是谁，但不允许访问 |
| bob 查询自己的 10002 | 200 | 换身份后访问对应数据 |

本课先检查授权，不向无权用户透露编号是否实际存在。下一课再扩展老师和管理员的数据范围，今天没有管理员入口。

## 4. 调用链

```text
请求头 Authorization
 → LocalIdentityConfig 中的拦截器
 → 服务端固定映射确认身份
 → 写入本次 request 的 LessonIdentity 属性
 → Controller 读取身份
 → OwnedTeacherService 比较身份编号与目标编号
 → 返回数据或拒绝访问
```

文件入口：

- [LocalIdentityConfig.java](../spring-boot-lab/src/main/java/learning/boot/day51/LocalIdentityConfig.java)：认证入口与路径范围。
- [LessonIdentity.java](../spring-boot-lab/src/main/java/learning/boot/day51/LessonIdentity.java)：不可变的本次身份。
- [Day51IdentityController.java](../spring-boot-lab/src/main/java/learning/boot/day51/Day51IdentityController.java)：接收查询。
- [OwnedTeacherService.java](../spring-boot-lab/src/main/java/learning/boot/day51/OwnedTeacherService.java)：对象级授权检查。
- [Day51IdentityAdvice.java](../spring-boot-lab/src/main/java/learning/boot/day51/Day51IdentityAdvice.java)：转换 Service 拒绝异常。

拦截器只注册 `/api/day51/**`，旧课程接口仍保持原来的行为。它是局部教学入口，不是全应用安全防护体系；生产 Web 安全通常应使用成熟的 Spring Security 等框架并覆盖所有入口。

## 5. RequestAttribute 与 RequestParam 不同

```java
@RequestAttribute(LessonIdentity.ATTRIBUTE) LessonIdentity actor
```

读取的是服务端通过 request.setAttribute 写入的对象，不是 URL 问号后的参数。客户端不能通过发一个同名查询参数直接变成这个属性。

actor 表示当前访问者，路径中的 id 表示想查看的资源。二者不能混用：如果直接拿路径 id 当当前用户，就等于允许客户端选择自己是谁。

LessonIdentity 的字段为 final，只有 getter，没有 setter；这里不把它作为 RequestBody 反序列化。请求头本身仍不可信，只有匹配到服务端已知凭据后，才构造此实验的身份对象。

## 6. 身份上下文为什么放在 request 中

每个 HTTP 请求有自己的属性容器，不使用静态“当前用户”变量，也不手写 ThreadLocal。因此没有手动清理线程身份的负担，后续无凭据请求不能沿用上次用户。

测试依次发送 alice、有空凭据、bob 请求，检查身份隔离。若以后使用 ThreadLocal，必须考虑线程池复用和 finally 清理；异步任务也不能假定自动继承请求身份。

## 7. Service 中的授权判断

```java
if (actor.getTeacherId() != requestedId) {
    throw new ResponseStatusException(HttpStatus.FORBIDDEN);
}
```

不是只判断“有 actor 就允许”。必须确认 actor 是否可访问 requestedId。拒绝发生在教师数据返回前，403 响应不包含教师姓名。

本课数据为固定两位教师，尚未加入仓库或权限 SQL；后续列表、分页、详情等都需要一致的数据范围规则，不能只保护这个详情接口。

## 8. 自动化验收

运行 [Day51IdentityTest.java](../spring-boot-lab/src/test/java/learning/boot/day51/Day51IdentityTest.java)，5 个测试覆盖缺失/伪造凭据、参数冒充、自身/他人访问、连续请求身份隔离、历史接口回归。

[Day51DisabledTest.java](../spring-boot-lab/src/test/java/learning/boot/day51/Day51DisabledTest.java) 再验证未启用 local 时教学接口为 404。

这两类测试通过 MockMvc 运行真实拦截器和 Service，没有 MockBean 身份绕过。并未验证真实登录系统、令牌签名或外部认证服务器。

## 9. 今日验收

- [ ] 能说清认证与授权的区别。
- [ ] 能区分 401 和 403。
- [ ] 能解释为什么请求里的 role=admin 不能赋予管理员权限。
- [ ] 能指出可信身份产生在哪一步。
- [ ] 能解释 RequestAttribute 与 RequestParam 的不同。
- [ ] 知道公开测试凭据不能用于生产认证。

## 10. 对照目标项目与本次验证

查看 `E:\code\java\aic-teaching-service\aic-teaching-service-service\src\main\java\cn\vipthink\aic\teaching\security\TeacherAccessService.java`：它先通过 HttpUtils 获取当前用户编号，再向 DataScopeProvider 获取可访问的教师范围；提供者缺失时返回业务异常，不直接放开访问。这是身份与数据范围分离的实例。本次只阅读该文件，不据此断言上游认证实现或运行环境安全性，也未请求真实业务数据。

2026-11-27：JDK 8 与临时 Maven 3.9.9 执行 spring-boot-lab package，新增 6 个测试加原有 8 个，共 14 个全部通过，失败/错误/跳过均为 0，BUILD SUCCESS。随后启动 JAR，在随机端口完成 7 次真实 HTTP 请求，验证 401、本人 200、他人 403、参数无法改身份以及后续无凭据仍为 401；进程已停止。未操作 IDEA，未验证生产登录、密码、JWT 或公司身份服务。

下一课 Day52：老师与管理员的数据范围，统一列表和详情的授权口径。
