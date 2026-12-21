# 03 · 从 Vue 勾选框追踪到 MySQL 事务

本章对应第二十阶段。建议在 IDE 同时打开 [任务模块](../../../server/src/main/java/cn/studyflow/task/) 和 [Pinia 任务 Store](../../../web/src/store/modules/tasks.ts)。使用本地测试账号创建一项任务，添加“阅读”和“练习”两个子项，再勾选第一个。你应该在列表、详情看到 50%，历史出现 0 → 50。以下按这个例子走读。

## 1. 一次勾选经过哪些文件

1. [TaskSubtasks.vue](../../../web/src/views/welcome/TaskSubtasks.vue) 中 el-checkbox 触发 changeStep。个人任务传入主任务 ID 与子项 ID，Store 根据当前布尔值构造目标 done。发送目标值比“翻转一次”更清楚，旧版本请求仍会被拒绝。
2. [api/tasks.ts](../../../web/src/api/tasks.ts) 的 write 复用 csrfHeaders，发送 PATCH /api/v1/tasks/{id}/steps/{stepId}。请求头 If-Match 形如 "2"。Axios 拦截器带上当前 Bearer。不要在日志中复制凭据。
3. SecurityFilterChain 先验证身份与 CSRF。TaskController 的 @AuthenticationPrincipal 读出已验证的 Jwt，uid 方法把 subject 转为 long。@PathVariable 绑定路径参数，@RequestBody 接收 JSON。调用服务时把资源路径对应到 Operation.CHANGE_STEP，客户端不能任意指定操作。
4. TaskService.change 先锁定用户行，再用 owned 在当前用户的个人任务中定位主键，核对 If-Match 和垃圾桶状态。TaskMapper.steps 只加载该主任务的子项。TaskProgress.step 再从这个集合查找对应 ID，阻止把甲任务的子项挂在乙任务的路径下。
5. TaskProgress.recalculate 重算百分比。persist 用原子项 ID 更新行，新增行让数据库生成 ID，不再出现的旧行被移除。服务在同一事务递增版本、维护完成时间、写入有效历史并更新主任务。
6. 服务返回 TaskViews.Detail。前端 commit 等待请求成功后调用 reload，回读当前查询、角标、清单、标签与类别。TaskDetail 观察任务对象变化，再按 ID 读取详情和分页历史。浏览器刷新后重新查询，真实进度来自服务器。

**调试顺序**建议先在 TaskService.change 查看 before、t.version、steps，再在 TaskProgress.recalculate 观察 done，最后查看 TaskMapper.log 对应的进度记录。避免把 JWT、用户密码或完整 SQL 参数写入报告。

## 2. 分层与 Java 语法

| 文件 | 如何阅读 | 与 TypeScript 的联系 |
| --- | --- | --- |
| TaskController.java | 看 HTTP 方法和参数如何绑定，统一使用 ApiResponse | 类似请求入口，身份由后端认证上下文给出 |
| TaskInput.java | 严格检查字段、整型、字符串 ID、必填和未知键 | Java record 类似带构造器的只读数据对象，内部 Map 仍可变。containsKey 类似 Object.hasOwn |
| TaskQuery.java | 读 scope、validate、criteria 和 inView | 类似把筛选对象转换成参数化 SQL，不能把用户输入直接拼接到 SQL |
| Task.java | 主表 Entity，LocalDate 和 LocalTime 分开存储 | 配合数据库列工作，不能直接当作响应类型 |
| TaskMapper.java | BaseMapper 与注解 SQL，Step 为子项实体，Label、Link、History、Category 为查询映射 | 类似数据访问层。接口实现由框架动态生成 |
| TaskService.java | 创建、归属、变更、事务、分类和读模型 | 类似把多个异步请求组织成一个业务动作，数据库事务还提供统一回滚 |
| TaskProgress.java | 单独观察状态变化，不依赖 HTTP 和数据库 | 静态方法类似独立导出的业务函数 |
| TaskViews.java | 只投影允许公开的字段，组装 Page、Detail、RecordView 和 LabelView | 类似前端数据适配器，ID 用字符串防止 JS 整数精度丢失 |
| TaskError.java | 业务异常交给 ApiExceptionHandler | 类似 throw 后统一处理，不向用户返回数据库异常文本 |

PATCH 有三种情况。未传 listId 保持原值，显式 null 解除关联进入收集箱，数字字符串则查询本人清单。使用字段 Map 封装为 DTO 能保留这种区别。Task 的可清空字段配置 FieldStrategy.ALWAYS，确保 updateById 真正把 null 写回 MySQL。主任务的版本在服务层显式维护。

## 3. MyBatis-Plus 与表关系

- @Mapper 注册数据访问接口。TaskMapper 继承 BaseMapper<Task>，insert 回填自增主键，selectOne 查询单项，selectList 与 selectCount 共用筛选条件，updateById 保存已校验的实体，deleteById 仅用于永久删除。普通删除写 deleted_at。
- owned 中 Wrappers.lambdaQuery 使用 Task::getAssigneeId 方法引用。可以理解为把取属性的方式交给框架，框架解析映射列，生成负责人、group_id IS NULL 和主键三个条件。没有组长、管理员例外。
- 复杂查询使用 QueryWrapper。criteria 使用 LOCATE 做字面关键词查找，标签通过 EXISTS 检查关联。MyBatis 的 #{} 由驱动绑定参数。排序列写在代码中，LIMIT 和 OFFSET 来自范围校验后的整数。任务列表先分页，再用 pageSteps 的 foreach 对本页 ID 一次查询。日历按上海自然日闭区间读取，以日期为键分组。
- app_user 对 study_list、study_tag、个人 study_task 均是一对多。一个任务可以没有清单。task_category 是平台类别。study_task 对 task_step 和 progress_record 是一对多，study_task 与 study_tag 通过 task_tag 多对多，联合键阻止重复关联。数据库外键只能约束引用存在，服务还要检查归属。
- setTags 在本人范围解析规范化名称，草稿中新标签与任务共同提交。删除清单先 detachList，连垃圾桶任务一起解除外键。删除标签时先更新关联任务版本，然后由外键级联移除关联。永久删除前需已在本人垃圾桶，数据库级联子项、进度、关联和评论。没有定时清理。

## 4. 进度、快照与历史

| 操作 | 结果 |
| --- | --- |
| 无子项，手动 35% | 进行中，写入有效变化 |
| 新增第一项且未完成 | 自动模式变为 0%，记录 35 → 0 |
| 三项完成一项 | 100 × 1 / 3 四舍五入为 33% |
| 300 项完成 299 项 | 封顶 99%，只有全部完成才能到 100% |
| 一键完成剩余两项 | 先要求确认，用 reopen_pending 标记代勾项，记录 33 → 100 |
| 恢复未完成 | 只撤销代勾项，清除 completed_at。无快照时撤销最后一项 |
| 删除最后一个子项 | 保留删除前百分比，转回手动模式 |

无子项完成前保存 reopen_progress，恢复时使用快照或 0。完成时刻使用 UTC 写入，重新完成才生成新的完成时间。创建时直接设初值，后续同值提交备注只更新最新匹配记录或 progress_note，不生成假变化。任务版本与进度历史有联合唯一约束。历史倒序读取，同一毫秒再按 ID 降序。

## 5. 为什么需要事务和版本

@Transactional 通过 Spring 代理在服务方法外层建立事务。调用方从 Controller 进入代理，方法正常返回才提交。TaskError 是 RuntimeException，向外抛出时默认回滚。不能在事务中吞掉异常后继续返回成功。Promise.all 即使有一项失败，也不会自动撤销已经完成的其他写入。

本模块用 SELECT ... FOR UPDATE 锁定当前账号行，让同一账号的分类和任务写入串行执行。等待锁的第二个请求取得锁后重新读版本，旧版本返回 409，缺少版本返回 428。代价是一个账号不同任务的写入也需要排队。未来小组多人写入需另行设计锁顺序，不可直接套用个人账号锁。

[TaskIT](../../../server/src/test/java/cn/studyflow/TaskIT.java) 中 lifecycle 先改标签再传不属于任务的子项 ID，验证整个请求失败后关联数量不变。concurrentWrites 发送两个同版本请求，断言一个成功、另一个冲突，历史只有一条。测试还覆盖跨用户访问与停用类别。[TaskProgressTest](../../../server/src/test/java/cn/studyflow/task/TaskProgressTest.java) 覆盖取整和自然日。执行方法见 [测试记录](../../TESTING.md)。

## 6. 答辩练习与阅读顺序

**为什么不让前端自己提交账号和百分比？** 请求参数可以被修改。真实身份来自已验证的主体，有子项时按服务端子项重算。浏览器隐藏菜单只改善交互。

**为什么有行锁还要版本？** 行锁避免两个事务同时修改同一业务范围。版本还能识别用户几分钟前打开、现在才保存的旧表单。

**为什么要保存恢复快照？** 最终所有子项都为真时，无法仅靠总进度知道哪些是用户原先完成的。代勾标记保留了这部分信息。

**删除为什么分两步？** 普通删除保留详情与历史，可恢复。永久删除需要独立确认并由服务端再次校验归属和垃圾桶状态。清单和标签本身独立存在。

建议先读 TaskController → TaskService.change → TaskProgress → TaskMapper → TaskViews，再读 TaskInput、TaskQuery 与 TaskIT。个人统计接口、小组任务和真实评论不属于本章。
