# Day53：列表、详情、候选、导出的权限一致性

今天解决：**列表有权限限制，但导出或下拉候选忘了限制怎么办？**

一处入口受保护，不代表整条业务安全。本课用四个入口验证同一范围，沿用 Day52 的 local 配置与 day52-alice/day52-bob/day52-admin 实验凭据。

## 1. 四个接口

| 用途 | GET 路径 | 结果 |
| --- | --- | --- |
| 列表 | `/api/day53/teachers` | total 与 records |
| 详情 | `/api/day53/teachers/{id}` | 单个教师或 403/404 |
| 候选 | `/api/day53/teachers/candidates` | id、name 数组 |
| 导出 | `/api/day53/teachers/export` | UTF-8 CSV 附件 |

列表、候选、导出均支持可选 teacherId 筛选。固定路径 candidates/export 比路径变量匹配更具体，不会被当成数字 id。

启动方式仍为 Day33Application.main、spring-boot-lab 模块、JDK 8，程序实参 `--spring.profiles.active=local --server.port=8081`。没有数据库依赖。

## 2. 共用规则，不是复制四遍判断

[ScopedTeacherController.java](../spring-boot-lab/src/main/java/learning/boot/day52/ScopedTeacherController.java) 同时映射 day52 和 day53 路径，两天使用相同实现，避免两个版本规则漂移。

列表、候选、导出都调用 `TeacherScopeService.visible(actor, filter)`；详情使用相同 allowedIds 规则判断后，再取可见记录。

```text
可信测试身份 → 同一个范围计算
             ├ 列表及总数
             ├ 详情
             ├ 候选项
             └ 导出行
```

候选只返回 id/name，仍然可能泄露姓名，因此也必须授权。导出不能因为用于下载文件就绕过权限或使用“全量查询”。

## 3. 手工复现

```powershell
$base = 'http://127.0.0.1:8081/api/day53/teachers'
$headers = @{ Authorization = 'Bearer day52-alice' }
Invoke-RestMethod -Uri $base -Headers $headers | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "$base/candidates" -Headers $headers
Invoke-RestMethod -Uri "$base/10001" -Headers $headers
Invoke-WebRequest -UseBasicParsing -Uri "$base/export" -Headers $headers -OutFile "$env:TEMP/day53-teachers.csv"
Get-Content -Encoding UTF8 "$env:TEMP/day53-teachers.csv"
```

列表、候选、详情和 CSV 都只能得到 10001。CSV 为：

```csv
id,name,subject
10001,张老师,Java
```

换成 day52-admin，列表、候选和导出均有三位教师，并能访问三条详情。

本课 CSV 只写固定教学数据，没有接收用户单元格内容；它不是通用 CSV 导出器。后续若支持任意文本，应处理逗号、换行、引号转义及表格公式等问题。

## 4. 必须尝试的越权请求

使用 alice 凭据：

- `/teachers/10002?role=admin`：403，不返回李老师。
- `/teachers?teacherId=10002&role=admin`：空列表，total=0。
- `/teachers/candidates?teacherId=10002&role=admin`：空数组。
- `/teachers/export?teacherId=10002&role=admin`：只有 CSV 表头，没有教师数据行。

最后三项返回 200，不代表授权放开，而是筛选后的可见集合为空。total 必须反映同一个集合，不能仍返回全库数量。

四种入口在缺失或未知凭据时都返回 401。仅在 Controller 中授权不够，如果以后新增其他调用入口，还应确保复用 Service 的范围规则。

## 5. 测试矩阵

[Day53ConsistencyTest.java](../spring-boot-lab/src/test/java/learning/boot/day52/Day53ConsistencyTest.java) 包含 4 个测试方法，多次请求验证：

| 身份/输入 | 列表 | 详情 | 候选 | 导出 |
| --- | --- | --- | --- | --- |
| 无凭据/未知凭据 | 401 | 401 | 401 | 401 |
| alice/bob | 仅自己 | 自己200、他人403 | 仅自己 | 仅自己 |
| admin | 3人 | 三人均200 | 3人 | 3人 |
| 老师伪造目标及角色 | 空集 | 403 | 空集 | 仅表头 |

管理员请求后再发无凭据和老师请求，仍各自执行原规则，防止身份残留。Day51DisabledTest 同时验证 test profile 下两天的所有入口都不存在。

在 IDEA 直接运行测试类，无需先启动 main。也可以在 spring-boot-lab 中执行 `mvn test`，包含旧课程回归。

## 6. 边界与验收

本课范围只覆盖固定内存的三位教师，没有实现多业务线、真实账号管理、SQL 行级过滤或生产认证。公开凭据只允许本地实验，不能作为生产权限系统。

本例在同一次调用中计算列表和 total，内存数据不可变；迁移到数据库后，应让列表、计数、详情、候选、导出共享相同权限条件，并单独验证各 SQL，不能只复用一个方法名就认为已经正确。

- [ ] 能指出四个接口最终从哪里取得允许范围。
- [ ] 能解释为什么候选和导出也会造成越权。
- [ ] 能验证老师不能通过筛选参数扩大范围。
- [ ] 能验证管理员能看更多数据但不会污染下次身份。
- [ ] 能说明 CSV 空文件表头和 403 分别代表什么。

## 7. 本次验证记录

2026-11-27：spring-boot-lab 的 21 个自动化测试全部通过，Maven package 成功。随后实际启动打包 JAR，完成 7 次 HTTP 检查：老师列表、管理员列表、越权详情、越权候选、老师 CSV、管理员 CSV、无凭据导出，均符合预期。核对老师 CSV 仅有本人行，管理员 CSV 包含三人。验证进程已停止。未操作 IDEA，未验证 MySQL、生产登录或外部权限提供方；其他学习模块没有在本次重复构建。

下一课 Day54：权限失败处理，提供方异常、空范围与禁用账号不能导致放开数据。
