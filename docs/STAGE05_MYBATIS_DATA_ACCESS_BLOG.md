# Java 入门第五阶段：MyBatis、分页、事务与数据访问实战（Day41～Day50）

第四阶段完成了 Spring Boot HTTP 接口，但数据仍保存在内存中。阶段五进入持久化层，学习 MyBatis、MyBatis-Plus、动态 SQL、分页、Spring 事务、隔离级别、索引、批量查询、数据源和连接池，最后完成数据访问验收。

**源码地址：[https://github.com/qishuixian/javaProject](https://github.com/qishuixian/javaProject)**

本文依据本地 docs/DAY41～DAY50 文档整理，示例集中在 mybatis-lab 和 datasource-lab。课程测试主要使用 H2 内存数据库；这不等价于真实 MySQL 方言、执行计划和生产性能验证。

## 一、阶段路线

| 天数 | 主题 | 核心问题 |
|---|---|---|
| Day41 | MyBatis Mapper/XML | Java 方法、SQL 和结果对象怎样对应？ |
| Day42 | MyBatis-Plus | 简单 CRUD 能否减少重复 SQL？ |
| Day43 | 动态 SQL | 可选条件和排序怎样安全组合？ |
| Day44 | 分页 | 当前页、筛选总数和表内总数有何区别？ |
| Day45 | Spring 事务 | 什么时候提交、什么时候回滚？ |
| Day46 | 隔离级别与 MVCC | 两个连接为什么看到不同结果？ |
| Day47 | 索引与 EXPLAIN | 查询是否使用索引？ |
| Day48 | 批量与 N+1 | 怎样把逐条查询改成批量查询？ |
| Day49 | 多数据源与连接池 | 数据源和事务连接如何保持一致？ |
| Day50 | 综合验收 | 提交、筛选、分页和回滚能否一起工作？ |

整体调用链：

    Controller → Service → Mapper → SQL → 数据库

## 二、Day41：Mapper 与 XML

Mapper 接口描述 Java 方法，XML 描述 SQL 和结果映射：

    public interface Day41TeacherMapper {
        TeacherRow findById(long id);
        List<TeacherRow> findBySubject(String subject);
    }

XML 通过 namespace 对应接口，使用 #{id} 绑定参数。数据库列名和 Java 属性名不一致时，应使用 resultMap 显式映射，例如 teacher_name → name。

#{value} 是预编译参数，适合数据值；${fragment} 是文本替换，可能改变 SQL 结构。用户输入不能直接通过 ${} 进入 SQL。Day41 测试覆盖列映射、空结果、多结果和特殊文本。

## 三、Day42：MyBatis-Plus

简单单表操作可以继承 BaseMapper：

    mapper.insert(row);
    mapper.selectById(id);
    mapper.updateById(row);
    mapper.deleteById(id);

统计科目数量、复杂关联和特殊筛选仍然需要自定义 Mapper/XML。正确的分工是：通用单表 CRUD 使用 BaseMapper，复杂查询使用自定义 SQL。Day42 会新增、更新、统计和删除临时数据，再用 Day41 的 XML 查询确认两种方式操作的是同一张表。

## 四、Day43：动态 SQL 与排序白名单

MyBatis 的 if、where 可以组合可选条件：

    <where>
        <if test="subject != null and subject != ''">
            AND subject = #{subject}
        </if>
        <if test="minId != null">
            AND id >= #{minId}
        </if>
    </where>

科目是值，使用 #{subject}。排序字段属于 SQL 结构，必须先限制为 id、name、subject 等固定白名单，不能把任意用户输入拼接到 ORDER BY。排序方向也要采用白名单。

空字符串、空白是否视为未传，需要在接口层和 SQL 层统一约定。Day43 使用真实 H2 SQL 测试无条件查询、多条件筛选、特殊文本、空结果和非法排序。

## 五、Day44：分页与三个总数

分页要区分：

    当前页条数：本次 LIMIT 实际返回几行
    筛选总数：符合条件的记录总数
    表内总数：不考虑筛选的全部数据量

例如表中有 3 位教师，Java 科目有 2 位，每页 1 条：当前页条数为 1，筛选总数为 2，表内总数为 3，总页数为 2。

分页通常使用 LIMIT 和 OFFSET，offset = (page - 1) * pageSize。页码、页大小和 offset 都要校验；大数计算要注意 int 溢出。排序可使用 subject ASC、id ASC，让结果更稳定，但不能解决并发插入删除造成的快照变化。

超出最后一页可以返回空 records，同时保留筛选总数。Day44 测试覆盖末页不足、超出末页、无匹配、特殊文本、非法页参数和大 offset。

## 六、Day45：Spring 事务

事务保证一组修改要么全部提交，要么全部撤销：

    @Transactional
    public void createTeacherAndLesson(...) {
        teacherMapper.insert(teacher);
        lessonMapper.insert(lesson);
    }

Spring 默认对未处理的 RuntimeException 和 Error 回滚；受检异常需要按业务配置 rollbackFor。事务通常基于代理，外部调用会经过代理，同类内部的 this.method() 可能绕过代理。

捕获异常后直接吞掉，可能让代理认为方法正常返回并提交已执行 SQL。需要继续抛出，或显式标记回滚。测试级事务也不能掩盖 Service 的真实代理边界。

## 七、Day46：隔离级别与 MVCC

常见隔离级别包括 READ UNCOMMITTED、READ COMMITTED、REPEATABLE READ 和 SERIALIZABLE。两个连接才能观察提交可见性；普通查询通常是快照读，需要保护并发修改时可以使用 SELECT ... FOR UPDATE。

MVCC 能让事务读取一定范围内的可见版本，但不表示没有锁。更新、锁定读和唯一键检查仍可能等待。Day46 用两个连接和受控数据验证现象，不能把一次实验直接推广到所有数据库。

## 八、Day47：索引与 EXPLAIN

通过 EXPLAIN 查看 key、type、rows、possible_keys 和 Extra：

    EXPLAIN SELECT id, teacher_name
    FROM teacher
    WHERE subject = 'Java'
    ORDER BY id;

如果经常按 subject 过滤并按 id 排序，可以评估 subject、id 的组合索引，但是否有效必须结合数据库版本、数据量、选择性和真实 SQL 验证。索引会增加写入成本、空间和维护复杂度。H2 的执行计划不能完全替代 MySQL EXPLAIN。

## 九、Day48：N+1 与批量查询

N+1 表示先查询 N 位教师，再为每位教师查询课节，总计 N+1 次 SQL。批量方案先收集教师 ID，再用 foreach 生成参数化 IN 条件，一次查询所有课节，最后按 teacherId 分组回填。

空 ID 集合要直接返回空结果，不能生成 IN ()。批量优化还要验证结果一致、重复 ID 不重复、缺失教师不被创建和原始顺序正确。课程实验将示例中的 6 次 SQL 降为 2 次，但不能把提升比例当成所有生产场景的固定结论。

## 十、Day49：多数据源与连接池

数据源提供数据库连接，连接池复用连接。maximum-pool-size、minimum-idle 和 connection-timeout 分别控制连接数量、最小空闲数和借连接等待时间。connection-timeout 不是 SQL 执行超时，也不是锁等待超时。

数据源切换通常也依赖代理，同类内部调用和手动 new 可能绕过切换逻辑。事务需要绑定同一连接；看到数据源名称改变，不代表已经建立跨库原子事务。连接池耗尽时请求等待到超时，测试后必须释放连接。

## 十一、Day50：阶段验收

Day50 把前九天串起来：真实 Mapper/XML、BaseMapper、动态筛选、分页总数、事务提交回滚、隔离级别、索引计划、批量查询、数据源和连接池都要有测试证据。

综合流程是：事务方法新增唯一教师 → 动态条件查询 → 分页核对筛选总数 → 故意失败 → rollback → 确认数据没有残留。

测试使用唯一姓名，不清空整张表；finally 只删除本次数据。测试清理不是业务回滚，不能把清理动作当成事务功能证据。

在 mybatis-lab 中执行：

    mvn -Dtest=Day50DataAccessAcceptanceTest test
    mvn test

应检查 Tests run、Failures、Errors 和 Skipped。BUILD SUCCESS 只能说明 Maven 没有报告失败，还要确认目标测试被发现并执行。

## 十二、最容易混淆的概念

1. #{value} 是参数绑定，${fragment} 是文本替换；值参数和 SQL 结构参数不能混用。
2. records.size()、filteredTotal、tableTotal 分别表示当前页、筛选结果和整表数量。
3. 有 @Transactional 不代表事务一定生效，还要检查 Spring 代理、调用路径、异常传播和连接绑定。
4. H2 测试通过不代表 MySQL 方言、生产执行计划、真实数据量性能和网络连接已经验证。

## 十三、阶段验收清单

- [ ] 能从 Mapper 追踪到 XML、SQL 和结果对象。
- [ ] 能区分 BaseMapper 与自定义 SQL。
- [ ] 能使用 if、where、foreach 编写动态 SQL。
- [ ] 能说明排序白名单的必要性。
- [ ] 能正确计算分页 offset 和总页数。
- [ ] 能区分筛选总数与表内总数。
- [ ] 能解释事务代理、自调用和异常回滚边界。
- [ ] 能用两个连接理解提交、快照读和锁定读。
- [ ] 能阅读 EXPLAIN 主要字段并结合真实数据验证索引。
- [ ] 能识别 N+1，并用批量查询处理空集合。
- [ ] 能解释连接池等待超时和 SQL 超时的区别。
- [ ] 能完成 Day50 综合验收并检查真实测试数量。

## 十四、综合练习

尝试完成一个带分页的教师查询接口：Controller 接收筛选和分页参数，Service 校验排序白名单，Mapper 使用动态 SQL 查询当前页与筛选总数，Service 补充表内总数；再增加教师和首节课的事务操作，故意失败验证回滚；使用批量查询加载课节；通过 EXPLAIN 检查索引；最后在目标数据库复核 SQL 方言、事务和执行计划。

完成阶段五后，应用已经具备较完整的数据访问基础：能从 HTTP 请求进入 Service，通过 Mapper 执行安全 SQL，完成分页、事务、批量加载和错误验证。

**完整源码与每日文档：[https://github.com/qishuixian/javaProject](https://github.com/qishuixian/javaProject)**
