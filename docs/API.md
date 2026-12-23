# API 现状与接口设计

## 本地 Swagger / Apifox 文档

[下载或打开 OpenAPI 3.0.3 文件](openapi.json)。在 Apifox 中选择导入 OpenAPI 文件，或让本地 Swagger UI 通过同源 HTTP 地址加载此 JSON。文档覆盖 14 个分组、56 条路径、75 个操作。无需修改 Spring Boot 依赖，后端未开启 Swagger 页面。

1. 启动项目后，按实际环境选择 HTTPS 代理。演示环境使用 `https://127.0.0.1:8855/api/v1`，开发环境默认使用 `https://127.0.0.1:8848/api/v1`。请求会操作真实数据库。
2. 先请求 `GET /health`。写请求前使用同一客户端请求 `GET /csrf`，保留 Cookie，把 `data.token` 放在 `data.headerName` 指定的请求头。不要直接复制 Cookie 值充当请求头。
3. 调用 `POST /login`，将 `data.accessToken` 填入 Bearer 认证，再请求 `GET /me`。刷新令牌由 Cookie 管理。不要把凭据保存到共享文档。跨源 Swagger UI 仅建议浏览，调试建议使用支持 Cookie 的本地客户端。
4. 修改已有资源时，按接口要求填写 `If-Match`。例如任务的 `version` 为 3 时，传入 `"3"`，包括双引号。发生版本冲突应重新读取数据。

此文件是静态快照。修改控制器映射、请求字段、响应 VO 或授权规则时同步维护。动态路径按清单、标签、管理资源分别列出，文档中的示例值不代表实际数据库记录。

认证以文末第十九阶段实测契约为准。任务、小组和管理等业务按第 20 至 22 阶段契约联调。开发和生产均使用本地路由，无模拟路由请求。[页面与控制器映射](SYSTEM_ACCEPTANCE.md)按实际注解列出。

## 第 22 阶段联调补充

下文管理、公告、统计及资料路径已接入 /api/v1。资料、密码、头像和管理对象更新传 If-Match。头像字段 file 用 FormData 提交。公告仅在发布状态可编辑，保留阅读记录及原发布时间，概览取近期五条。

## 设计阶段核对清单（历史，以各模块落地记录为准）

| 领域          | 必须确认的内容                                                                                     | 关联需求       |
| ------------- | -------------------------------------------------------------------------------------------------- | -------------- |
| 通用规范      | 路径及版本策略、方法、字段命名/类型、必填/空值、分页/排序/筛选、响应结构、HTTP 与业务码、时间/时区 | F-01–F-15      |
| 认证扩展 | 邮箱登录未启用，资料和密码见第 22 阶段 | F-01/N-01 |
| 个人任务扩展 | 已实现部分见第二十阶段，跨组授权及评论留待后续                                     | F-02–F-06/N-02 |
| 小组/评论     | 小组成员、加入退出、分配/反馈、评论读写、只读范围、数据归属                                        | F-07–F-09/N-01 |
| 管理          | 用户/小组/系统类别/公告的维护边界、发布可见范围、受引用数据的删除行为                              | F-11–F-14      |
| 统计          | 数据范围、指标口径、时间窗口、空值和去重，与任务查询一致                                           | F-10/F-15      |

审批后每个接口需记录：需求 ID、方法/路径、认证与数据权限、请求/响应 schema、脱敏样例、校验与错误、分页/时间规则、幂等和事务影响、实现文件、测试用例、确认依据。未经确认不创建占位业务 URL 或伪造成功码。

## 联调与契约变更

按模块确认契约 → 实现服务端接口、持久化及授权 → 通过接口测试 → 在现有 Axios、类型与 Store 上接入并替换本模块 Mock → 联调回归 → 维护学习文档 → 等待验收。

关联文档：[DATABASE](DATABASE.md)、[PERMISSIONS](PERMISSIONS.md)、[DECISIONS](DECISIONS.md)。API 变更只在本文维护，其他文档链接到接口条目；不修改后端前先处理 DEC-P01/P02 等阻塞。

第十二阶段的前端演示注册和模拟登录已由第十九阶段真实接口替换。

## 第十七阶段 · HTTP 接口评审稿

以下路径相对 /api/v1，属于原始评审稿。认证已落地，字段及错误处理以第十九阶段为准。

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
| GET /avatars/{key} | 登录后按 Profile 中的头像路径请求 | PNG 二进制，不能直接以匿名 img 请求 |
| PUT /me/avatar | multipart 的 file，JPG/PNG | Profile，返回新头像地址 |
| PUT /me/password | currentPassword, newPassword, confirmPassword | 撤销全部会话，重新登录 |

Profile 为 id、username、nickname、email、avatar、role、version。Session 包含 Profile、roles、permissions、accessToken、expires，资料字段平铺。适配层将 ADMIN 映射到 admin，LEARNER 到 common。组长按组查询。权限字符串沿用现有前端配置，不能作为服务端授权凭据。刷新凭据由 HttpOnly Cookie 承载。登录只接受用户名，邮箱允许重复。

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

## 第十九阶段 · 已实现的认证接口

以下路径相对 /api/v1。请求和响应使用 JSON，Cookie 只经同源 HTTPS 传输。成功响应沿用 ApiResponse，失败时 data=null。所有写请求建议带 CSRF 请求头。

| 方法与路径 | 入参及凭据 | 成功结果 |
| --- | --- | --- |
| GET /csrf | 无 | 200，data.headerName、data.token，保存响应 Cookie |
| POST /register | username、email、password，可选 confirmPassword | 201，data.id 为字符串，data.username。额外字段拒绝 |
| POST /login | username、password | 200，Session 和 sf_refresh Cookie |
| POST /refresh-token | 空正文，提交旧 sf_refresh 和 CSRF，不带过期 Bearer | 200，新的 Session 和轮换后的 Cookie |
| GET /me | Authorization: Bearer 加访问 JWT | 200，Profile，不使用客户端指定的用户 ID |
| POST /logout | 有效 Bearer、CSRF | 200，data=null，清 Cookie 并撤销当前会话 |

示意注册请求，密码占位符不代表真实凭据。

```json
{"username":"example-user","email":"example@example.invalid","password":"<用户输入>","confirmPassword":"<用户输入>"}
```

登录请求只传 username、password。以下为 Session 响应格式示意。Profile 使用相同资料字段，去掉 roles、permissions、accessToken、expires。

```json
{
  "success":true,
  "data":{
    "id":"42","username":"example-user","nickname":"example-user",
    "email":"example@example.invalid","avatar":null,"role":"LEARNER",
    "enabled":true,"status":"ENABLED","version":0,"roles":["common"],
    "permissions":["permission:btn:add","permission:btn:edit"],
    "accessToken":"<已省略>","expires":"2026-12-20T06:15:00Z"
  },
  "message":"成功","requestId":"example-19","code":null,"fieldErrors":{}
}
```

错误包括 400 INVALID_INPUT、401 ACCOUNT_DISABLED（仅登录密码正确且账号已停用）、401 SESSION_INVALID、403 FORBIDDEN（含 CSRF 失败）、409 DUPLICATE、429 RATE_LIMITED。管理员 role=ADMIN、roles=["admin"]、permissions=["*:*:*"]。这些界面标志不能替代后台角色检查。没有上线任何管理员探测路由。

### Vue 接入与模块边界

1. 登录和注册复用 [现有 Axios](../web/src/utils/http/index.ts) 与 [用户 Store](../web/src/store/modules/user.ts)。注册发送 confirmPassword，成功回登录。登录按用户名查询，邮箱不唯一，原有“用户名 / 邮箱”提示暂保留，不支持按邮箱查找。
2. 浏览器同源访问 /api/v1。每次认证 POST 前 GET /csrf，携带返回的请求头。登录、注册和刷新不带 Bearer。JWT 只存运行期内存，expires 用 Date.parse 解析。localStorage 只为认证保存随机会话标记，不能凭此登录。刷新依赖 HttpOnly Cookie。
3. 重载有标记时先轮换，再通过 GET /me 复核本人及平台角色。路由守卫按 ADMIN、LEARNER 映射 admin、common。并发刷新共用 Promise，支持 Web Locks 的浏览器还会串行执行跨标签页的登录、刷新与退出。其他标签页收到标记变化后重载。
4. 受保护请求过期先刷新，401 最多重放一次，刷新被拒绝回登录。无权访问管理页面转 /access-denied。认证表单错误在原页反馈，退出需调用服务端，网络异常提示重试。后端不可用时禁止模拟认证成功。
5. 第 22 阶段后个人设置、公告、统计、后台管理使用真实接口。开发路由与历史样例不提供账号和业务数据。

## 第二十阶段 · 已联调的个人任务接口

沿用上文任务域表中 /tasks、/lists、/tags 和 /categories 的路径与方法，排除 comments 和 statistics。统一前缀 /api/v1。写请求带 CSRF 和 Bearer，修改已有对象需 If-Match，例如 "2"。版本来自响应 version，子项共用主任务版本。缺失返回 428，冲突返回 409。无权读取的个人资源按 404 处理。

- GET /tasks 接受 view=all、today、tomorrow、week、inbox、completed、trash、search。组合 keyword、categoryId、listId、tagId、status、from、to。默认 page=1、size=20，最大 100。按创建时间及 ID 倒序，week 优先按日期、时间升序，无时间排当日最后。上海自然日，周范围为今天至第六天。
- 列表与日历行包含详情字段及 steps，tags 为十进制标签 ID 字符串数组。GET /tasks/calendar 按 YYYY-MM-DD 返回日期到任务数组的映射，省略无日期、已删除和无任务的日期。GET /tasks/counts 使用视图名、list-ID 和 tag-ID 作为键，普通角标只计未完成，清单和标签管理的 total 计全部未删除项。
- POST /tasks 最小正文为 `{"title":"复习事务"}`。PATCH /tasks/{id} 示例为 `{"listId":null,"tagNames":["复习"],"dueDate":"2028-02-29","dueTime":"18:30"}`。设置标签按本人名称解析，禁止提交所有者和 tagIds。steps 整组提交时新项省略 ID。POST 新建任务、子项和分类资源返回 201。
- PUT completion 代勾剩余项需要 confirmRemaining=true。PUT progress 接受整数 progress 和可选 note。同值可补备注，不增加历史。软删除返回 id、deletedAt、version。永久删除只针对本人垃圾桶，二次确认由界面执行。

## 第二十一阶段 · 小组及任务评论

以上 /groups 路径及任务评论路径已接入 /api/v1。沿用 Bearer、写请求 CSRF 和字符串主键。小组创建、任务分配、评论发布成功返回 201，加入及成员变更返回 200。下面给出请求体示例，编号仅示意。

| 操作 | 请求与返回要点 |
| --- | --- |
| GET、POST /groups | 本人有效成员关系对应的组数组，含停用组。创建传 `{"name":"研习组"}`，返回单组 |
| POST /groups/join | `{"inviteCode":"ABC123"}`，无效或停用返回 400，重复 409 |
| GET /groups/{id}、GET /groups/{id}/members | 详情含 myRole、version、total、done、members。成员含 role、total、done、rate。普通成员的 inviteCode 为 null |
| GET /groups/{id}/candidates | keyword 查询用户名或昵称，排除停用账号及在组成员 |
| POST /groups/{id}/members、DELETE /groups/{id}/members/{userId} | 添加传 `{"userIds":["3","5"]}`，移除无请求体。均传组版本 If-Match，例如 `"1"`。缺失 428，过期 409。加入、批量添加、移除各递增一次 |
| GET、POST /groups/{id}/tasks | 分页查询。分配示例 `{"assigneeId":"3","title":"练习","steps":[{"title":"阅读","done":false}]}`。不接受私人标签或清单 |
| GET /tasks?view=assigned、GET /tasks/calendar | 仅返回本人负责且仍在组内的组任务，日历另含个人任务。groupName、assigneeName 供展示。assigned 角标只计未完成 |
| GET、POST /tasks/{id}/comments | 分页查询，追加传 `{"body":"已完成阅读"}`，返回含作者公开信息的评论。无须任务版本，不改变进度 |

分页请求使用 page、size，默认 1、20，上限 100，按创建时间和 ID 倒序。成员数组按加入时间和成员行 ID 倒序。任务详情、子项勾选、进度、完成恢复及历史继续走第二十阶段接口，写入使用任务版本。其他组员的 allowedActions 仅含 view。

## 第 24 阶段 · 个人专注

以下路径相对 `/api/v1/focus`。只接受已认证账号，POST 按上文传 CSRF。除历史外均返回完整快照。资源 ID 为字符串，时间点是 Unix 毫秒数，时长也是毫秒。

| 方法及路径 | 参数 | 行为 |
|---|---|---|
| GET 根路径 | 无 | 按服务器时间结算并返回本人快照 |
| POST /start | `{"minutes":25,"requestId":"c036024d-eba9-4858-bb41-111088e99d46"}` | 25、50、90 三选一。新点击用新小写 UUID，重试复用 |
| POST /{id}/pause | If-Match | 运行转暂停 |
| POST /{id}/resume | If-Match | 暂停转运行 |
| POST /{id}/end | If-Match | 提前结束，保留已满区间 |
| POST /{id}/complete | If-Match | 到时结算，提前调用不能获奖 |
| GET /history | 可选 before | 本人会话含活动项，按 ID 降序，使用上页末条 ID 查询下一页，最多 20 行 |

快照含 nowMs、todayMs、session、total 和 rewards（最新 64 顶，包含 id、seed、size、earnedMs）。session 首次为空，其余字段见 [OpenAPI](openapi.json)。409 FOCUS_ACTIVE 或 FOCUS_STATE 表示已有活动会话或操作不符合状态，重新取快照。缺少版本返回 428，过期版本返回 409，重复结算已完成会话返回当前快照。非本人或非最近会话操作返回 404。
