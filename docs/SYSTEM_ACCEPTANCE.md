# 学序系统验收报告 · 2026-12-22

状态见 [T-09](../TASKS.md)。本地系统具备部署准备条件，仍需项目负责人验收。以下结果仅针对本机测试库及本地 HTTPS 代理。

## 1. 学校要求和页面对应关系

依据 [任务书与开题报告脱敏摘录](PROJECT_CONTEXT.md) 第 3、4 节和 [需求矩阵](REQUIREMENTS.md)。F-01 至 F-15 均有前端和后端实现。表内列出本轮主要验证方式，不能据此推断所有按钮和边界均已验证。

| 需求 | 页面与操作 | 控制器 | 本轮证据 |
| --- | --- | --- | --- |
| F-01 | /login、/register、/settings、头像菜单、/access-denied、404 | User、Settings | 注册、登录、改昵称头像、改密、退出、角色守卫、接口鉴权 |
| F-02 | /welcome 所有、收集箱、完成、垃圾桶、任务表单、详情 | Task | lifecycle、浏览器快捷新增与回读 |
| F-03 | 任务子项 | Task | stepsAndIsolation、页面勾选 |
| F-04 | 进度表单、历史与完成恢复 | Task | 手动和自动进度、并发写、历史与快照 |
| F-05 | 清单标签管理及筛选 | Task | 跨账号同名标签、关联解除、清单删除 |
| F-06 | /search、今天、明天、近七天、/calendar | Task | 日期、分页、组合条件及跨年接口，日历建任务和完成 |
| F-07 | /groups、小组详情与成员管理 | Group | 两个小组、并发加入、移除再加入、越权 |
| F-08 | 分配弹窗、分配给我、组长进度 | Group、Task | 双账号分配、只读和进度回读 |
| F-09 | 详情评论页签 | Group | 作者绑定、禁止冒名、读写隔离 |
| F-10 | /statistics | Statistics | 空集合、清单、完成时间、趋势、删除恢复、图表 |
| F-11 | /admin/users | Admin | 用户查询、增改、停启用及自保护 |
| F-12 | /admin/groups | Admin | 建组、组长变更与组冻结 |
| F-13 | /admin/categories | Admin、Task | 关联数、停用、保留原类别及重新启用 |
| F-14 | /announcements、/admin/announcements | Notice | 发布、阅读隔离、编辑、下线 |
| F-15 | /admin、/admin/statistics | Statistics | 汇总与小组完成率、普通成员拒绝访问 |

学校的论文、部署、正式测试材料仍需后续交付。组长按组内成员关系授权，平台仅有学习者和管理员。

## 2. 实际接口清单

统一前缀 /api/v1。按 [后端源码](../server/src/main/java/cn/studyflow/) 的映射展开，参数、响应、时间与错误码见 [API](API.md)。前端 [user.ts](../web/src/api/user.ts) 负责认证，[tasks.ts](../web/src/api/tasks.ts) 适配任务和小组，[modules.ts](../web/src/api/modules.ts) 提供其他模块的通用请求。健康检查用于独立探测。

| Controller | 方法 | 相对路径 |
| --- | --- | --- |
| HealthController | GET | `/health` |
| SettingsController | PATCH | `/me` |
| SettingsController | PUT | `/me/avatar` |
| SettingsController | GET | `/avatars/{key}` |
| SettingsController | PUT | `/me/password` |
| UserController | GET | `/csrf` |
| UserController | POST | `/register` |
| UserController | POST | `/login` |
| UserController | POST | `/refresh-token` |
| UserController | GET | `/me` |
| UserController | POST | `/logout` |
| AdminController | GET | `/admin/users` |
| AdminController | GET | `/admin/groups` |
| AdminController | GET | `/admin/categories` |
| AdminController | GET | `/admin/groups/{id}` |
| AdminController | POST | `/admin/users` |
| AdminController | POST | `/admin/groups` |
| AdminController | POST | `/admin/categories` |
| AdminController | PATCH | `/admin/users/{id}` |
| AdminController | PATCH | `/admin/groups/{id}` |
| AdminController | PATCH | `/admin/categories/{id}` |
| GroupController | GET | `/groups` |
| GroupController | POST | `/groups` |
| GroupController | POST | `/groups/join` |
| GroupController | GET | `/groups/{id}` |
| GroupController | GET | `/groups/{id}/members` |
| GroupController | GET | `/groups/{id}/candidates` |
| GroupController | POST | `/groups/{id}/members` |
| GroupController | DELETE | `/groups/{id}/members/{user}` |
| GroupController | GET | `/groups/{id}/tasks` |
| GroupController | POST | `/groups/{id}/tasks` |
| GroupController | GET | `/tasks/{id}/comments` |
| GroupController | POST | `/tasks/{id}/comments` |
| NoticeController | GET | `/announcements` |
| NoticeController | GET | `/announcements/{id}` |
| NoticeController | GET | `/admin/announcements` |
| NoticeController | GET | `/admin/announcements/{id}` |
| NoticeController | PUT | `/announcements/{id}/read` |
| NoticeController | POST | `/admin/announcements` |
| NoticeController | PATCH | `/admin/announcements/{id}` |
| NoticeController | POST | `/admin/announcements/{id}/withdraw` |
| StatisticsController | GET | `/statistics/me` |
| StatisticsController | GET | `/admin/overview` |
| StatisticsController | GET | `/admin/statistics` |
| TaskController | GET | `/tasks` |
| TaskController | GET | `/tasks/counts` |
| TaskController | GET | `/tasks/calendar` |
| TaskController | GET | `/tasks/{id}` |
| TaskController | GET | `/tasks/{id}/history` |
| TaskController | POST | `/tasks` |
| TaskController | GET | `/categories` |
| TaskController | GET | `/lists` |
| TaskController | GET | `/tags` |
| TaskController | POST | `/lists` |
| TaskController | POST | `/tags` |
| TaskController | PATCH | `/lists/{id}` |
| TaskController | PATCH | `/tags/{id}` |
| TaskController | DELETE | `/lists/{id}` |
| TaskController | DELETE | `/tags/{id}` |
| TaskController | PATCH | `/tasks/{id}` |
| TaskController | DELETE | `/tasks/{id}` |
| TaskController | POST | `/tasks/{id}/restore` |
| TaskController | DELETE | `/tasks/{id}/permanent` |
| TaskController | POST | `/tasks/{id}/steps` |
| TaskController | PATCH | `/tasks/{id}/steps/{stepId}` |
| TaskController | DELETE | `/tasks/{id}/steps/{stepId}` |
| TaskController | PUT | `/tasks/{id}/completion` |
| TaskController | PUT | `/tasks/{id}/progress` |

## 3. 环境、数据库及配置

- JDK 21.0.13.1、Maven Wrapper 3.9.16、MySQL 8.4.13、Node 22.20.0、pnpm 10.33.0。沿用 Boot 4.2.0 和 MyBatis-Plus 3.5.19。
- 只读执行 [02-verify.sql](../sql/02-verify.sql)，对照 [01-init.sql](../sql/01-init.sql) 与 [字典](DATABASE.md)。studyflow_test 有 14 表、116 列、14 主键、21 外键、8 唯一约束、30 检查约束。核对列名、外键目标及 42 个索引的名称、唯一性与列序。未逐字段重演默认值、检查表达式或在空库重建。
- 测试按随机账号定向清理。首次浏览器清理受到阅读记录外键保护，事务回滚后先清理本轮发布者的阅读关联，再清理剩余临时账号。最终按本轮用户名前缀、随机格式和测试邮箱查询无残留。未修改数据库结构。
- 服务使用本地私有配置及独立临时头像目录。浏览器通过 HTTPS 同源 /api/v1 代理访问，使用测试证书，未放宽服务端跨域或 CSRF。抽查服务与构建日志中的 JWT、私钥、Argon2id 和密码配置标识未命中，不等同全面安全审计。

## 4. 三个子阶段与缺陷

| 优先级 | 发现 | 处理及验证 |
| --- | --- | --- |
| P2 | 开发环境菜单初始化依赖模拟路由请求，失败路径不结束等待 | 开发及生产共用本地路由，保留角色守卫和 404。两种模式均登录成功 |
| P2 | 登录提示允许邮箱，服务端按唯一用户名查询 | 输入提示、无障碍名称和必填提示统一为用户名，未扩展认证 |
| P3 | 演示头像随生产静态目录分发，JPEG 原件扩展名为 PNG | 移入文档，更正后缀，错误格式被拦截，真实 JPEG 上传并刷新通过 |

23.1 清理四个未引用的业务样例、模拟路由、插件配置和专属依赖，保留测试夹具与框架权限组件。离线重算依赖时镜像元数据不全，按锁文件可达关系删除独占项，通过 pnpm install --offline --frozen-lockfile --ignore-scripts --lockfile-only 检查。未做空缓存安装。dist 检索旧模拟路由、插件、演示头像及示例角色标识未命中。

23.2 未发现尚未处理的 P0 或 P1。直接使用真实 HTTP 验证无凭据、无效、篡改、过期 JWT、刷新轮换、停用、角色注入、跨组读取和管理、私人任务及子项、清单标签、评论作者、超限图片。并发入组仅一条成功，同版本更新与错误输入后的状态由 TaskIT 核对。对照 [权限说明](PERMISSIONS.md)。

## 5. 23.3 端到端回归

浏览器使用临时 Playwright 脚本及 Chrome，1440 × 784，另缩至 1200 × 720 检查图表仍显示。使用独立账号与上下文，部分创建和校验通过同一浏览器会话的真实 HTTP 请求执行。

1. 注册登录后通过接口创建清单、任务及子项，页面勾选后回读 100%。查看趋势后同时停止并重启 Boot 和生产包预览服务，刷新仍能恢复会话、读取进度并在日历找到任务。开发环境另测切换月份、返回今天、日历新增与完成、资料保存、上传后刷新、改密重登、404 和退出。
2. 两名学习者通过接口建组、邀请加入和分配。成员在分配给我打开详情，反馈 60% 并评论，组长通过接口核对评论并从组页面查看进度。另一组及管理边界由 collaboration 覆盖。
3. 管理员经接口发布，成员点击查看，另一账号保持未读。编辑后刷新可见，下线后页面与接口均无该条。初次模糊匹配将副标题和表头拼成公告名，复核 DOM 后改用精确标题及公告 ID 双重断言。
4. categoryAndAccountContinuity 通过管理员与学习者 HTTP 请求创建类别和任务，关联数为 1。停用后原任务保留类别，新建被拒，再启用成功。未逐项点击类别选择器。
5. 同一用例继续停用该学习者，旧令牌和密码登录均失败。重新启用后旧令牌继续失效，新登录可读原任务。管理员直接读取私人任务返回 404。

正常生产包主流程和开发流程均无浏览器错误。另对最终生产包中断一次统计请求，控制台出现对应网络错误，页面显示加载失败，恢复后图表重新加载。连续两次回车只创建一条，退出后同一浏览器注册第二账号，任务数为零。

## 6. 构建与截图

- server 下 ./mvnw clean verify 通过 7 项，另执行 ./mvnw -Dtest=TaskIT,AuthenticationIT test 通过 19 项，均无失败或跳过。新增测试见 [TaskIT](../server/src/test/java/cn/studyflow/TaskIT.java)。
- web 下 pnpm exec eslint --max-warnings 0 "{src,build}/**/*.{vue,js,ts,tsx}"、pnpm typecheck、pnpm build 通过。package.json 无独立 test 脚本。构建有浏览器数据过期提示。git diff --check 通过。
- [任务](ui/integration23/task.png) · [日历](ui/integration23/calendar.png) · [统计](ui/integration23/statistics.png) · [分配给我](ui/integration23/assigned.png) · [组长](ui/integration23/leader.png) · [公告](ui/integration23/notice.png) · [后台统计](ui/integration23/admin.png)

## 7. 启动及未覆盖项

按 [README](../README.md) 准备本地配置、证书及数据库。server 下执行 ./mvnw spring-boot:run，确认健康检查 UP。web 下配置 STUDYFLOW_TLS_DIR、STUDYFLOW_API_TARGET 后运行 pnpm dev --host 127.0.0.1。生产包本地验证使用 pnpm exec vite preview 配合同源代理。

后台六页本轮检查路由和页面可达，增改和状态变更主要通过真实 API 验证。未穷举所有弹窗、长文本、极端并发、跨浏览器和 Figma 像素差异。任务及公告部分视图仍逐页取全匹配集，大数据量需测网络开销。未执行生产压测、真实证书、反向代理、备份恢复及公网部署。上线前需独立确认环境隔离、管理员初始化和存储权限。
