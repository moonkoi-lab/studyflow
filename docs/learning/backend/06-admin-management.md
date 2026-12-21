# 06 · 管理员如何维护账号、小组和任务类别

## 阅读顺序

在 [任务包](../../../server/src/main/java/cn/studyflow/task/) 依次打开 AdminController、AdminService、AdminMapper 和 GroupService。前端对照 [后台页面](../../../web/src/views/admin/) 和 [saveUser](../../../web/src/store/admin.ts)。后台使用 /api/v1/admin 前缀。SecurityConfig 核对当前数据库角色，AdminService 再检查平台管理员身份，组长没有额外平台权限。

1. list 使用路径白名单和 Java switch 表达式选择查询。Account 投影含 isLeader，SQL EXISTS 判断当前组长关系。组内身份与 role 独立。Vue 表格按关键词、角色和页码请求，usePage 使用序号忽略旧响应。AdminMapper 用 LIMIT、OFFSET 和 COUNT 分别取得本页记录及匹配总数。
2. 通过 POST 新增账号时，复用 Registration 校验与 PasswordEncoder。PATCH 不接受用户名、邮箱、口令。用户弹窗编辑副本，停用及角色变更先弹确认。版本校验类似比较组件初始值的修订号，避免覆盖他人的保存。
3. 写方法声明 @Transactional 和 READ_COMMITTED。管理员变更在 administrators 查询中按主键锁有效管理员，确认操作者仍有效。这样两个管理员同时停用对方时，后一个必须重新判断资格。禁止自身降级或停用，也保护最后一个管理员。停用和 SessionMapper.revokeAll 一起提交，学习历史保持原样。代价是管理写入之间会排队。
4. saveGroup 调用 GroupService.create 保证组长和成员行一起创建。转让先锁组、核对版本、有效成员和启用账号，只更新 study_group.leader_id。成员关系及 study_task.assignee_id 保留。summary 仅投影姓名和计数。停用通过 enabled 实现，历史只读。
5. category 保留类别 ID。LOWER(name) 唯一索引处理并发重复，DuplicateKeyException 转换为 409。LEFT JOIN 将删除过滤放在 ON 中，COUNT(t.id) 才能给空类别返回零。

## 答辩练习

- 为什么不直接从管理员前端传 role 决定权限？请求体代表目标账号的拟变更值，操作者只能从 JWT 和实时数据库记录取得。
- 为什么已停用类别仍可展示？历史外键未变。TaskService.fields 校验新的关联，未改变的原类别可以保留。
- 为什么要锁住管理员集合？只读一次计数再分别更新可能产生并发竞争。锁把校验和更新放在同一事务边界内，失败统一回滚。
