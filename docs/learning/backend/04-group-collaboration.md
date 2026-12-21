# 04 · 从组长分配任务到成员提交学习反馈

在两个独立浏览器上下文分别登录甲、乙。甲创建研习组，乙凭邀请码加入。甲分配一项含两个子项的任务给乙。乙勾选一个子项后，甲刷新看到 50%，能阅读乙的反馈，但不能替乙完成。以下用这个例子说明权限为什么要放在服务端。

## 1. 从页面找到 Java 入口

1. [小组页面](../../../web/src/views/groups/index.vue)控制当前组、成员管理和任务弹窗。GroupDialog.vue 收集表单，TaskFormDialog.vue 使用原有任务草稿。Pinia [tasks.ts](../../../web/src/store/modules/tasks.ts) 的 groupWrite 和 commit 调用 [API 封装](../../../web/src/api/tasks.ts)。请求通过已有 Axios 携带 Bearer，写操作先取得 CSRF 请求头。
2. 在 [Java 任务包](../../../server/src/main/java/cn/studyflow/task/) 先读 GroupController.java。@RestController 让方法结果成为 HTTP 响应，@RequestMapping 指定公共路径。@PathVariable 绑定组或任务 ID。@AuthenticationPrincipal 取得 Spring Security 验证的 JWT，uid 取 subject。页面传入的 assigneeId 只代表分配目标。
3. 再读 GroupService.java 的 require、create、join、add、remove。@Service 将业务对象交给 Spring 管理。GroupMapper.java 中的 @Mapper 接口由 MyBatis 生成实现。跟进同名查询即可看到数据库读写。SQL 的参数占位由驱动绑定。
4. 最后读 TaskService.java 的 assign、accessible、change、publish，再看 TaskProgress.java 和 TaskViews.java。Task 是持久化实体，TaskInput 检查字段白名单，Detail 和 CommentView 只返回需要展示的值。Java record 如同具有固定字段和构造器的只读 TypeScript 数据对象，访问字段用 g.id()。record 内的集合不会自动深冻结。

## 2. 为什么需要成员表

app_user 与 study_group 是多对多关系。group_member 的一行表示一个人和一个组的关系。唯一键 (group_id,user_id) 防止重复。removed_at 为空才是当前成员。重新加入清空移除时间，更新加入时间，不复制成员，不删除任务和评论。这一行不能还原全部进出次数。

study_group.leader_id 是组长的唯一来源。甲在 A 组是组长，在 B 组可以只是成员。平台 LEARNER、ADMIN 与组内 LEADER、MEMBER 分开判断。GroupMapper.groups 按登录人过滤有效关系，只有启用组的本组组长取得邀请码。非成员查询返回 404，已有阅读资格但没有管理权返回 403。即使客户端自行显示按钮也无法改变结果。

## 3. 追踪创建、加入和移除

- create 校验名称和说明，用 SecureRandom 从大写字母和数字中逐位选出六个字符。随机性降低可预测性，唯一索引保证不重复。碰撞时最多尝试五次。同一事务内用 LAST_INSERT_ID() 获得新组主键，添加创建者的成员行。邀请码长期有效，停用组不能加入。
- join 按邀请码锁住启用组，再由 enroll 确认账号启用，检查有效成员，尝试恢复旧行或插入新行。重复加入返回 409。加入只获得成员资格。组长批量添加使用 TreeSet 去重检查并按 ID 升序锁账号，降低反向加锁风险。若第二个账号无效，第一个插入也要回滚。
- remove 先锁组，再比较 If-Match 与组版本。前者对应 Vue 打开管理页时看到的版本。过期返回 409，缺失返回 428。确认不是组长且任务总数等于完成数才标记移除。加入、添加和移除都递增组版本。锁让同时执行的事务排队，版本检查让过期表单不能覆盖新名单。两者解决不同时间尺度的问题。

类上的 @Transactional(readOnly=true) 表达默认查询意图。写方法声明自己的 @Transactional。Spring 代理拦截外部调用，在方法正常返回时提交，TaskError 属于运行时异常，抛出时回滚。内部私有方法参与外层事务，不能指望同类自调用启动新的代理事务。Vue 中 Promise.all 只会等待多次请求，无法把已提交的 SQL 撤销。

## 4. 一份任务如何支持多个视图

assign 锁定小组，校验组长、组状态、目标成员关系和账号，再写一条 study_task。creator_id 是甲，assignee_id 是乙，group_id 指向该组。允许分配给本人。复用 fields 校验类别和日期，TaskProgress.replace 校验子项，persist 写入子项。不能把私人清单、标签或预先完成的子项塞入分配请求。

小组页按组读取非删除任务。TaskQuery.criteria 在 assigned 中同时要求本人负责和有效成员关系，日历把这个集合与本人个人任务按日期合并。EXISTS 类似 JavaScript 的 some，判断是否存在匹配行，不需要为每一名成员复制任务。前端刷新时从数据库重新加载，其他浏览器要重新查询才能看到更新。

## 5. 进度与评论的写入边界

1. TaskService.accessible 首次读取定位个人或组任务。写入采用 READ_COMMITTED，在账号或小组锁内通过 FOR UPDATE 重读任务。检查成员关系、组状态和负责人。移除成员与分配、进度操作共用组锁。停用组仅可查历史。
2. change 还检查任务版本。组任务只允许切换已有子项 done、修改进度或完成状态。TaskProgress.recalculate 以已完成数除以总数，部分完成限制在 1–99，全部完成才是 100。无子项可手动更新。有子项时不能手动改百分比。完成和恢复沿用快照，主任务、子项、完成时间与有效进度历史在同一事务内更新。
3. publish 复用相同写权限，只接收非空 body。task_comment.author_id 来自当前登录人。查询连接 app_user 获取昵称和头像，按创建时间和 ID 倒序分页。Vue 文本插值展示正文，不执行 HTML。其他成员含组长只读。私人任务仅本人能查和写。
4. 进度反馈弹窗先存进度，再按需发评论，两次请求是两个事务。第二次失败保留已保存的进度并提示单独重发评论。前端提交锁防止连续点击，换账号时清空快照，旧响应不能覆盖新账号。

## 6. 答辩与调试

- 为什么组长不能代改进度？组长负责分配，学习记录归负责人。服务端按资源和当前成员关系决定写权限，确保进度操作者可追溯。
- 为什么不能只靠唯一键？它能拒绝重复行，但不能表达“有未完成任务不得移除”。这条规则依赖多表查询和共同的锁顺序。
- 成员被移除后，评论为什么仍有作者？移除只改变关系有效性，用户、任务及评论主键仍保留。再次读取须重新通过成员校验。
- 如何证明并发和回滚？打开 [TaskIT.collaboration](../../../server/src/test/java/cn/studyflow/TaskIT.java)，在 enroll 和 remove 设置断点。观察两次并发加入的 200、409，以及批量添加失败后仍只有一名成员。测试命令及截图见[测试记录](../../TESTING.md)。
