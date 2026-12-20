# API 现状与接口设计

前半部分记录历史 Mock，正式接口建议见本文第十七阶段评审稿。

更新：2026-12-16。**以下接口仅描述现有模板/Mock 适配，不是已确认的 Spring Boot 契约。** 当前只有第十八阶段健康检查已实现；任务、小组和管理接口的路径、DTO、错误码一律待确认。

## 当前调用入口

请求必须复用 [Axios 封装](../web/src/utils/http/index.ts)，登录通过 [用户 Store](../web/src/store/modules/user.ts)。当前 Axios 超时为 10000ms；请求返回 response.data；未配置 baseURL，Vite proxy 为空。相对路径由现有 Mock 支撑，不代表部署已有后端反向代理。

| 方法与路径（现有代码） | 调用位置                            | 请求 / 响应现状                                                                                               | 限制                                              |
| ---------------------- | ----------------------------------- | ------------------------------------------------------------------------------------------------------------- | ------------------------------------------------- |
| POST /login            | src/api/user.ts、登录页             | 演示账号传 username/password，注册账号在本地验证后仅传 username；响应 success、data，含用户资料、roles/permissions、accessToken/refreshToken/expires | Mock 按用户名分支，未验证密码；无真实三类业务身份 |
| POST /refresh-token    | src/api/user.ts、Store、HTTP 拦截器 | 传 refreshToken；响应 success、data 中的 Token/过期时间                                                       | Mock 仅判断字段存在，不能证明有效会话/刷新安全性  |
| GET /get-async-routes  | src/api/routes.ts、router/utils.ts  | 响应 success 和 data 路由数组                                                                                 | Mock 返回模板权限演示路由，不是已实现管理端       |

现有 type 的 expires 标注 Date，而 Mock 返回日期字符串，auth.ts 再转毫秒时间戳。正式接口必须明确传输格式和时区，不能直接把 TypeScript Date 当 JSON 契约。

2026-12-16 一级导航仅扩展现有登录 Mock 的用户资料和组长演示标记，响应结构与请求路径未改变，见 [PERMISSIONS](PERMISSIONS.md)。新增 `/calendar`、`/groups`、`/admin` 等是浏览器页面路由，不是后端 API。

## 当前认证与错误处理行为

- 请求白名单是 /login、/refresh-token；其他请求在存在有效 Token 时附带 Bearer Authorization。
- Token 相关信息写入 authorized-token Cookie，用户/角色等信息写入 user-info 本地存储，并有 multiple-tabs 标识；这是当前实现，不是对最终安全策略的批准。
- Token 过期会通过现有 Store 尝试刷新并重放排队请求。第十二阶段已验证刷新请求返回 401 时两个等待请求均被拒绝并登出。
- 当前 Store 登出清理本地状态并重置路由，没有服务端注销 API。
- 请求异常当前向调用方 reject，登录页显示 ElMessage；全局 401/403、业务错误、刷新失败与会话失效策略尚未统一确认。
- 不在文档、日志或截图中记录真实密码和完整 Token；本文件不复制演示 Token 值。

## 正式契约待确认项

| 领域          | 必须确认的内容                                                                                     | 关联需求       |
| ------------- | -------------------------------------------------------------------------------------------------- | -------------- |
| 通用规范      | 路径及版本策略、方法、字段命名/类型、必填/空值、分页/排序/筛选、响应结构、HTTP 与业务码、时间/时区 | F-01–F-15      |
| 认证          | 注册流程、用户名/邮箱规则、Token/会话策略、刷新并发及轮换、失效/退出、禁用用户、密码规则           | F-01/N-01      |
| 个人任务/进度 | 新建编辑/查询、子项操作、进度记录、状态转换、重复提交/并发冲突                                     | F-02–F-06/N-02 |
| 小组/评论     | 小组成员、加入退出、分配/反馈、评论读写、只读范围、数据归属                                        | F-07–F-09/N-01 |
| 管理          | 用户/小组/系统类别/公告的维护边界、发布可见范围、受引用数据的删除行为                              | F-11–F-14      |
| 统计          | 数据范围、指标口径、时间窗口、空值和去重，与任务查询一致                                           | F-10/F-15      |

审批后每个接口需记录：需求 ID、方法/路径、认证与数据权限、请求/响应 schema、脱敏样例、校验与错误、分页/时间规则、幂等和事务影响、实现文件、测试用例、确认依据。未经确认不创建占位业务 URL 或伪造成功码。

## 联调与契约变更

确认契约 → 在当前 API/类型/Store 上必要适配 → 按 TESTING 覆盖正常/异常/越权/刷新/并发 → 关闭生产 Mock 并验证真实数据 → 记录兼容与回归结果。

关联文档：[DATABASE](DATABASE.md)、[PERMISSIONS](PERMISSIONS.md)、[DECISIONS](DECISIONS.md)。API 变更只在本文维护，其他文档链接到接口条目；不修改后端前先处理 DEC-P01/P02 等阻塞。

第十二阶段未新增注册接口。仅在当前 Mock 流程中使用普通学习者登录响应并关联本次注册身份。普通请求 HTTP 401 退出登录，403 跳转无权限页，登录及刷新请求由各自流程处理。后端契约未定。

## 第十七阶段 · HTTP 接口评审稿

以下路径均相对 /api/v1，未实现。上文保留 Mock 调用事实。现有 Axios 统一配置 baseURL，保留 /login、/refresh-token 相对路径。联调前调整白名单、过期时间解析和凭据处理，移除 Mock 身份兜底。

### 公共协议

- HTTPS、JSON、camelCase，上传除外。ID 用十进制字符串，时间戳用带时区 ISO 8601，截止日期 YYYY-MM-DD、时间 HH:mm。可空字段显式 null 表示清除，PATCH 省略表示保持。未知写入字段拒绝，禁止透传 Entity。
- 成功 200，创建 201，响应统一 success、data、message、requestId。失败 success=false，data=null，另有 code 和可选 fieldErrors。错误响应不含口令、令牌、SQL 或调用栈。列表分页参数 page 从 1 起，size 建议默认 20、上限 100，后台默认 5。Page 包含 items、page、size、total。默认时间倒序，同时间按 id 倒序。
- 写入已有业务对象携带 If-Match（服务端返回的带引号版本号），缺失 428，冲突 409 VERSION_CONFLICT，提示刷新后重试。任务及子项共用任务版本，成员操作共用组版本，加入、移除、转让均递增组版本，公告编辑与下线共用公告版本。登录、刷新、退出、加入、首次阅读及独立追加评论不要求版本。创建不自动重试，前端保持提交锁。
- 400 INVALID_INPUT 字段错误，401 SESSION_INVALID 凭据无效，403 FORBIDDEN 无权操作，404 NOT_FOUND 不存在，409 DUPLICATE、GROUP_FROZEN、AUTO_PROGRESS、LAST_ADMIN 等状态冲突，413 FILE_TOO_LARGE，415 UNSUPPORTED_MEDIA，500 INTERNAL_ERROR。登录失败统一提示，过期最多刷新一次，失败清理等待队列。
- 路径中 {id} 指对应资源。单项查询及更新响应返回 ETag，集合内可编辑项返回 version。写操作默认返回更新后的安全 VO 和新版本，永久删除、退出返回 data=null。下表字段以 ? 表示可选，斜杠并列的动作各有独立路径。权限以[授权规则](PERMISSIONS.md)为准。

### 认证与个人资料 · F-01

| 方法与路径 | 请求 | data |
| --- | --- | --- |
| POST /register | username, email, password | id, username。只能注册 LEARNER，前端负责确认密码一致 |
| POST /login | username, password | Session，设置刷新 Cookie |
| POST /refresh-token | 刷新 Cookie 与防跨站令牌 | 新 Session，轮换 Cookie |
| POST /logout | 当前会话及防跨站令牌 | 撤销会话并清 Cookie |
| GET /me | 无 | Profile |
| PATCH /me | nickname?, email? | Profile |
| PUT /me/avatar | multipart 的 file，JPG/PNG | Profile，返回新头像地址 |
| PUT /me/password | currentPassword, newPassword | 撤销全部会话，重新登录 |

Profile 为 id、username、nickname、email、avatar、role、version。Session 包含 Profile、roles、permissions、accessToken、expires，资料字段平铺。适配层将 ADMIN 映射到 admin，LEARNER 到 common。组长按组查询。权限字符串沿用现有前端配置，不能作为服务端授权凭据。刷新令牌拟移入 HttpOnly Cookie，需调整 web/src/api/user.ts、utils/auth.ts、utils/http 与 Store 的 refreshToken 必填假设。

### 任务域 · F-02 至 F-06、F-08 至 F-10

TaskDraft 包含 title、description?、categoryId?、listId?、dueDate?、dueTime?、tagNames?、steps?。子项为 id?、title、done，数组顺序即显示顺序。新标签仅在个人任务保存成功时创建。快捷添加使用同一入口，传名称及所在视图预填的日期或清单。服务端从当前身份确定个人所有者。

TaskRow 包含 id、version、title、categoryId、listId、groupId、assigneeId、dueDate、dueTime、progress、status、completedAt、deletedAt、tags、allowedActions。状态为 NOT_STARTED、IN_PROGRESS、COMPLETED。TaskDetail 增加 description、steps、progressNote、组名与负责人摘要。评论与历史独立分页。

| 方法与路径 | 请求 | data |
| --- | --- | --- |
| GET /tasks | view、keyword?、categoryId?、listId?、tagId?、status?、from?、to?、分页 | Page<TaskRow>，筛选取交集 |
| GET /tasks/counts | 无 | 各 view、listId、tagId 的角标数 |
| GET /tasks/calendar | from、to，含两端的可见网格日期 | 按日期分组的 TaskRow 数组，不排无日期任务 |
| POST /tasks | TaskDraft | TaskDetail |
| GET /tasks/{id} | 无 | TaskDetail |
| PATCH /tasks/{id} | TaskDraft 的变更字段，传 steps 则完整替换并校验原子项归属 | TaskDetail，含改期、移动清单、设置标签 |
| POST /tasks/{id}/steps | title | TaskDetail |
| PATCH /tasks/{id}/steps/{stepId} | title?、done?，本人组任务只允许 done | TaskDetail |
| DELETE /tasks/{id}/steps/{stepId} | 无 | TaskDetail |
| PUT /tasks/{id}/completion | completed、confirmRemaining? | TaskDetail，未确认剩余子项返回 409 CONFIRM_STEPS |
| PUT /tasks/{id}/progress | progress 整数 0–100、note? | TaskDetail，自动模式仅接受当前值附备注 |
| GET /tasks/{id}/history | 分页 | Page，含 id、createdAt、fromProgress、toProgress、note、actorId |
| GET、POST /tasks/{id}/comments | 查询分页，新增 body | Page 或单条，含 id、authorId、nickname、avatar、createdAt、body |
| DELETE /tasks/{id} | 客户端普通删除确认 | id、deletedAt、version |
| POST /tasks/{id}/restore | 无 | TaskDetail |
| DELETE /tasks/{id}/permanent | 仅本人垃圾桶，客户端独立二次确认 | null |
| GET、POST /lists 与 /tags | 查询无参数，新增 name、清单可传 color | 数组或单项，含 id、name、createdAt、total、version，清单含 color |
| PATCH、DELETE /lists/{id} 与 /tags/{id} | 修改 name 或清单 color，删除无正文 | 单项或 null，移除关联不删任务 |
| GET /categories | 无 | id、name、enabled 数组，历史回显可含停用项 |
| GET /statistics/me | days=7 或 30 | total、done、active、pending、rate、trend[{date,count}]、lists[{id,name,total,done,rate}] |

view 可取 all、today、tomorrow、week、assigned、inbox、completed、trash、search。垃圾桶只提供必要摘要。检索按可见范围过滤后分页，日期及统计口径见[数据字典](DATABASE.md)。

### 小组及学习者公告 · F-07、F-08、F-14

| 方法与路径 | 请求 | data |
| --- | --- | --- |
| GET、POST /groups | 查询无参数，创建 name、description? | 本人组数组或单组，含 id、name、description、myRole、enabled、memberCount、version |
| POST /groups/join | inviteCode | 加入的小组，重复返回 409 |
| GET /groups/{id} | 无 | 组信息、完成数和总数、成员进度，仅有效组长可见邀请码 |
| GET /groups/{id}/members | 无 | 组员摘要、组内身份、任务数和完成率 |
| GET /groups/{id}/candidates | keyword、分页 | 仅有效组长可查启用且未入组的用户摘要 |
| POST /groups/{id}/members | userIds，非空且不重复 | 更新后的组摘要，批量操作全成或全败 |
| DELETE /groups/{id}/members/{userId} | 无 | 组摘要，有未完成任务返回 409 MEMBER_BUSY |
| GET、POST /groups/{id}/tasks | 查询分页，分配使用 assigneeId、title、description?、categoryId?、dueDate?、dueTime?、steps? | Page<TaskRow> 或 TaskDetail，单人负责，初始子项未完成 |
| GET /announcements | 分页 | Page，含 id、title、publishedAt、read |
| GET /announcements/{id} | 无 | 公开详情含 publisher、body，预览不标记 |
| PUT /announcements/{id}/read | 无 | read、readAt，重复调用保留首次时间 |

### 管理后台 · F-11 至 F-15

以下均在 /admin 下，列表接受分页。列表项含 id、version。禁止返回凭据、私人任务正文及评论。

| 方法与路径 | 请求 | data |
| --- | --- | --- |
| GET /admin/overview | 无 | userCount、groupCount、total、done、rate、recentAnnouncements |
| GET /admin/statistics | 无 | 共享概览数字，增加 active、pending、groups[{id,name,total,done,rate}] |
| GET /admin/users | keyword?、role?、isLeader? | Page，含 username、nickname、role、isLeader、enabled、createdAt |
| POST /admin/users | username、nickname、email、password、role、enabled | 账号摘要 |
| PATCH /admin/users/{id} | nickname?、role?、enabled? | 账号摘要，角色变更和停用须前端确认 |
| GET、POST /admin/groups | 查询 keyword?，创建 name、description?、leaderId、enabled | Page 或单项，含组长、人数、任务数、状态 |
| GET /admin/groups/{id} | 无 | 组摘要、成员姓名、完成数 |
| PATCH /admin/groups/{id} | name?、description?、leaderId?、enabled? | 组摘要，转让须为启用的现有成员 |
| GET、POST /admin/categories | 查询 keyword?，新增 name、description?、enabled | Page 或单项，含未删除任务关联数 |
| PATCH /admin/categories/{id} | name?、description?、enabled? | 类别摘要 |
| GET /admin/announcements | keyword? | Page，含 title、publisher、publishedAt、status |
| GET /admin/announcements/{id} | 无 | 详情含 body、updatedAt、withdrawnAt，不写阅读记录 |
| POST /admin/announcements | title、body | 立即发布，服务端填写发布者和时间 |
| PATCH /admin/announcements/{id} | title、body | 编辑后详情，updatedAt 取 edited_at |
| POST /admin/announcements/{id}/withdraw | 无 | 下线详情，禁止重发 |

### 契约例子

以下仅为联调示意。PUT /api/v1/tasks/42/progress 携带 If-Match 值 "7"，请求体为 `{"progress":60,"note":"完成练习"}`。无子项且原进度 40 时，响应 data 中 version 为 8、progress 为 60、status 为 IN_PROGRESS，新增一条 40→60 记录。旧版重复提交返回 HTTP 409。

```json
{"success":false,"code":"VERSION_CONFLICT","message":"任务已更新，请刷新后重试","data":null,"requestId":"example-17"}
```

认证补充：GET /csrf 公开返回 headerName、token，响应禁止缓存。登录、刷新和退出等依赖 Cookie 的请求按[会话流程](PERMISSIONS.md)传对应请求头。正式启用前需验证同源代理、Cookie 路径与多标签刷新。

## 第十八阶段 · 已实现的 GET /api/v1/health

仅限本机开发。无参数，执行 SELECT 1。成功返回 HTTP 200，失败返回 HTTP 503、success=false、code=DATABASE_UNAVAILABLE、data=null。未知路径返回 404 NOT_FOUND。响应不包含数据库连接信息。示例中的 requestId 每次动态生成。

```json
{"success":true,"data":{"status":"UP"},"message":"成功","requestId":"example-18","code":null,"fieldErrors":{}}
```
