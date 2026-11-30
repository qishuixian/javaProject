# Day57：分批导出、权限与资源关闭

今天解决：**导出数据多时，怎样避免先把全部记录和全部 Excel 行放在内存里？**

沿用 excel-import-lab、Java 8 和 Apache POI。本课是控制台导出实验，没有上传/下载 HTTP 服务，不连接数据库。12,000 条合成记录中，每位教师拥有6,000条，实际只导出授权教师10001的记录。

## 1. 怎么运行

IDEA 同步 excel-import-lab/pom.xml，选择 **excel-import-lab**、**JDK 8**，运行 [Day57BatchExport.main()](../excel-import-lab/src/main/java/learning/excel/Day57BatchExport.java)。

程序创建独立临时目录，写入中文文件名“教师导出.xlsx”，打印完整路径，预期：

```text
Day57 授权数据行=6000，查询次数=13
```

13次分别是12个非空批次和最后一次空批次。main 里的“查询”是合成 Source 调用，不是SQL次数。

默认可执行 JAR 入口仍保留 Day56，避免破坏昨日运行方式。安装 Maven 后运行 Day57 可以使用：

```powershell
Set-Location E:\my\javaProjects\excel-import-lab
mvn package
java -Dfile.encoding=UTF-8 -Dloader.main=learning.excel.Day57BatchExport -cp target/excel-import-lab-1.0-SNAPSHOT.jar org.springframework.boot.loader.PropertiesLauncher
```

## 2. 分批读取与流式写行是两件事

```text
数据源按权限取最多500条
 → 写入SXSSF
 → 记住最后id
 → 查询id更大的下一批
 → 空批次结束
 → 将工作簿打包到输出流
```

数据源批次上限是500，SXSSFWorkbook 行窗口是100。前者限制一次拿到的数据量，后者限制内存保留的工作表行数。

SXSSF 会把较早行刷到磁盘临时文件，并非完全不占磁盘或内存；最终 write 才将 xlsx 内容写到目标流。本课验证机制与结果，没有进行百万行性能或堆内存基准测试。

## 3. 为什么用最后id翻页

Source.next(afterId, limit, allowedTeacherId) 要求：返回id大于游标、按唯一id升序、符合授权范围的数据。

如果换成数据库，可参考结构：

```sql
SELECT id, teacher_id, name FROM records
WHERE teacher_id = ? AND id > ?
ORDER BY id ASC LIMIT ?;
```

这是结构示意，本课没有这张真实数据库表，也没有执行这条SQL。合成数据源按相同规则生成数据，不提前分配完整12,000条列表。

游标减少深OFFSET的问题，但不自动提供并发快照。真实导出期间有新增/删除时，还需规定截止编号、批次版本或事务策略。

## 4. 每一批都必须带权限

allowedTeacherId 在本课 main 中固定为可信实验身份10001，不由URL参数或Excel列决定。生产环境必须从认证和授权上下文取得范围。

Source先过滤，导出器又检查返回记录是否属于该范围。发现越权、重复/倒序id、null记录或批次超限会抛异常，不能默默导出错误记录。

同一id不能跨批次重复。代码更新cursor后，后续记录必须严格大于它。如果数据源返回空批次，结束导出；没有授权记录时只生成表头。

这里没有接入Day51的真实HTTP身份链，只验证传入授权范围后的数据筛选与拒绝行为，不能称为完整下载鉴权系统。

## 5. 输出流由谁关闭

`write(source, scope, output)`：调用方创建的流由调用方关闭；方法自己关闭Workbook并dispose其SXSSF临时文件，即使失败也执行清理。

`export(source, scope, path)`：文件路径版由自己创建文件流，所以使用try-with-resources关闭。导出先写同目录临时文件，成功关闭流后才move成正式文件；失败删除临时输出，不留下半成品正式文件，不覆盖已有目标。

文件发布不等于跨进程事务或所有文件系统上的原子保证。HTTP响应流一旦开始输出，失败后也无法像文件一样撤回已发送内容，所以不能直接把文件发布策略理解为网络下载保证。

## 6. 中文文件名与HTTP头

本课实际写入中文本地文件名，并提供下载头生成方法：

```text
attachment; filename=teachers.xlsx; filename*=UTF-8''...
```

filename 提供ASCII备用名，filename* 使用UTF-8百分号编码。空格编码为%20，文件名不允许回车、换行或路径分隔符。

测试验证编码可还原为“教师 导出.xlsx”。这只是响应头生成与编码验证，没有启动浏览器验证不同客户端的下载兼容性。

编号以文本单元格写入，避免大整数被Excel精度截断；名称也用字符串单元格，不调用setCellFormula。固定列宽避免对已刷出的海量行重新做自动列宽计算。

## 7. 测试证明什么

运行 [Day57ExportTest.java](../excel-import-lab/src/test/java/learning/excel/Day57ExportTest.java)，新增6个测试：

- 导出后重新读取xlsx，逐行核对6,000条编号、归属与中文表头。
- 空范围只写表头。
- 越权/非递增来源被拒绝，不发布文件。
- 数据源异常清理待发布文件。
- 输出流失败继续抛出，调用方流不被擅自关闭。
- 中文下载头可解码，非法文件名拒绝，已有文件不覆盖。

测试重新读文件使用XSSFWorkbook全量加载，仅限这个6,000行验收文件；不能照搬为生产大文件读法。测试读取关闭后删除文件，在Windows上也验证文件句柄已释放。SXSSF临时文件清理通过finally调用close/dispose实现，本次没有对全部系统临时目录做清理审计。

## 8. 验收

- [ ] 能区分数据批次与SXSSF行窗口。
- [ ] 能解释12批数据为何查询13次。
- [ ] 每批都包含权限约束，不是只检查第一批。
- [ ] 能说明谁创建流、谁负责关闭。
- [ ] 能区分临时写文件、正式发布与HTTP流式响应。
- [ ] 不把6,000行实验当作百万行性能验证。

## 9. 本次验证记录

2026-11-27：JDK 8、临时Maven 3.9.9执行excel-import-lab package，新增6个测试与Day56的7个测试合计13个全部通过，无失败/错误/跳过，BUILD SUCCESS。随后实际从打包JAR运行Day57入口，生成中文文件名xlsx，导出6,000条授权数据，Source调用13次。未操作IDEA/Excel UI，未验证HTTP下载或大规模并发性能。启动仍有Day56已说明的Log4j2回退SimpleLogger提示，不影响本次成功执行。

下一课Day58：审核状态与历史，定义合法状态迁移和重复提交规则。
