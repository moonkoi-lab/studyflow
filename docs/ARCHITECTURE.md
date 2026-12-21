# 系统架构与职责

更新：2026-12-16。区分实际代码与目标架构；不是后端技术版本或接口的最终定稿。

## 当前实现

前端基于 Pure Admin Thin 非国际化版 6.2.0，沿用 Vue3、TypeScript、Element Plus、Pinia、Vue Router、Axios、ECharts、SCSS/Tailwind、Vite。精确依赖由 [package.json](../web/package.json) 与锁文件决定，不在文档复制全部版本。

| 路径                                        | 职责与现状                                               |
| ------------------------------------------- | -------------------------------------------------------- |
| web/src/main.ts、config/                    | 注册插件、加载 platform-config.json、初始化 Store 与路由 |
| web/src/views/login/、style/login.scss      | 学序登录页及局部样式，调用现有 Store                     |
| web/src/views/welcome/、error/、permission/ | 品牌首页与模板错误/权限演示                              |
| web/src/layout/、components/                | 现有布局和组件，后续按画板逐步适配，不另建一套框架       |
| web/src/api/                                | 当前仅用户认证与动态路由请求；正式契约见 API             |
| web/src/utils/http/、utils/auth.ts          | Axios 拦截、Token 读写与刷新；缺口见 TASKS               |
| web/src/store/、router/                     | 用户/权限/布局状态、静态及动态路由、前端守卫             |
| web/mock/、build/plugins.ts                 | 仅开发环境提供模板动态路由，认证走同源代理             |
| server/、sql/                               | 基础工程、测试库初始化及核验脚本        |

现有登录链路：

```mermaid
flowchart LR
  Form[登录表单校验] --> Store[Pinia loginByUsername]
  Store --> API[src/api/user.ts]
  API --> HTTP[现有 Axios 封装]
  HTTP --> Auth[Spring Security 与 MySQL]
  Auth --> Token[内存 JWT 与 HttpOnly 刷新 Cookie]
  Token --> Routes[初始化路由并查询本人身份]
  Routes --> Home[进入首页]
```

这个链路说明代码组织，不证明真实认证安全性。Cookie/本地存储及当前响应字段见 [API](API.md)，角色和数据隔离见 [PERMISSIONS](PERMISSIONS.md)。

## 一级导航接入（2026-12-16）

`layout/components/primary-navigation/index.vue` 为 Element Plus 导航组件，通过 items、user、activePath 接收数据，发出 navigate、refresh、logout 事件。`Workspace.vue` 复用现有用户 Pinia Store 与 Vue Router，将菜单权限、当前路由、头像和登出连接起来；不新建认证 Store 或请求客户端。

`navigation.ts` 是菜单顺序、路由及角色限制的单一配置来源，`router/modules/home.ts` 从它生成静态路由。原 Layout 只为 `meta.primaryNavigation` 路由启用导航外壳，其他模板路由仍保留原布局。`navigation-placeholder/index.vue` 供未开发页面复用，学习任务路由加载 views/welcome/index.vue。

管理员入口与 `/admin` 路由共用 roles 配置。原认证守卫的拒绝分支改为 `return next('/access-denied')` 对应的对象形式，使用现有静态 403 路由并结束当前分支，避免首次导航尚未加载动态 403 或重复 next。后端授权仍未实现。

Mock 身份及权限边界见 [PERMISSIONS](PERMISSIONS.md)，浏览器证据见 [导航验收](ui/navigation/README.md)。

## 目标架构与功能结构

前后端分离：浏览器 Vue3 页面通过现有请求封装调用 Spring Boot，后端负责认证、授权、业务规则及事务，MySQL 持久化。生产环境须使用真实后端，不能靠前端 Mock 或菜单隐藏完成业务验收。

- 学习者业务：个人任务、子项、进度记录、标签分类、筛选查询、小组协作、评论、个人统计。
- 小组管理业务：组内成员关系、任务分配、成员反馈与小组进度；组长是小组范围内的管理身份。
- 系统管理业务：用户、小组、系统任务类别、公告、管理数据统计。
- 公共能力：认证/权限、统一错误反馈、数据校验与事务、审计所需业务记录。

Java、Spring Boot、MySQL 为既定路线。Spring Security、JWT、MyBatis-Plus 仅为候选；版本、构建工具、角色存储与认证协议通过 [DECISIONS](DECISIONS.md) 确认后更新此处。Controller/Service/Mapper/Entity/DTO/VO 是建议分层，不表示目录或依赖已创建。

## 模块边界

- 前端负责交互、展示和必要的输入预校验；用户身份、资源归属、任务状态与进度最终由后端校验。
- 所有 API 复用现有 Axios 封装、Store 和路由机制；不能在页面各建客户端、角色体系或 Token 处理流程。
- 有子项的进度计算、协作更新的一致性、统计汇总均属于后端职责；具体规则待设计确认。
- 系统类别、个人清单、标签保持概念独立；物理实体及关联见 DATABASE 的待确认清单。
- 数据库结构只在 DATABASE 维护，接口只在 API 维护，权限矩阵只在 PERMISSIONS 维护；本文不复制字段清单。
- 不引入微服务、独立实时通信或其他未授权架构；性能、并发和部署规模先确认需求。

## 尚未完成的设计

基础工程、测试库与平台认证已落地。学习业务、资源级授权及生产部署尚未落地。当前静态风险（生产 Mock、刷新失败队列、版本配置）见 [TASKS](../TASKS.md)。第十七阶段评审稿见本文末节，待批准后分模块实现。

二级 TaskMenu 通过 props 接收展示类型，Workspace 从 useTaskStore 取得菜单和计数。选择保存在 /welcome 的 task 查询参数，刷新仍可恢复；非法值回退“所有”。组件发出 select/action 事件，不直接引用 Mock，不定义后端路径。未来通过替换数据提供层接入已确认的接口。

任务列表和二级菜单共用 src/store/modules/tasks.ts 的 Pinia 状态。src/mocks/tasks.ts 组合任务和 taskMenu.ts 的清单、标签与菜单元数据。src/store/taskModel.ts 集中处理筛选、权限与进度。页面通过 Store 读取、修改任务，selectedId 供详情使用，URL 的 task 参数只标识视图。刷新会重置示例，同一次运行内按账号切换独立个人任务快照，未来由数据访问层换接真实接口。

右侧 TaskDetail 从当前筛选集合按 selectedId 获取同一任务引用。切换任务按 ID 重建详情，重置临时编辑、评论草稿与滚动位置。子项使用稳定 ID、标题和完成标记。任务 Store 统一处理写入与历史，主任务完成快照只保留未完成子项 ID 及手动进度，避免恢复时覆盖改名。列表、计数、详情和后续统计共用 taskModel 的 progress 与 taskStatus。评论与进度历史保存在对应任务内，仅内存演示。

TaskDialog 复用弹窗布局和提交锁。TaskFormDialog 通过任务 Store 的 draftFor 复制标签和子项，和快捷新增共用 saveTask。类别选项来自任务 Mock，清单、标签来自原菜单，新增标签仅在保存时写入。TaskProgressDialog 调用 record，进度变动沿用 changeProgress。弹窗只维护临时草稿，不复制任务集合。

第六阶段沿用 /welcome 的 task 查询参数，manage 打开清单和标签管理。/search 使用原一级路由和同一任务页面。TaskBoard 负责表格布局，TaskFilter 维护临时条件，TaskTable 和 TaskCollections 展示派生结果。taskModel 的 matches、passesFilter、byDeadline 处理日期和筛选，Store 在本地午夜和窗口恢复时刷新日期。管理操作按 ID 维护原菜单及任务关联，所有查询共用账号快照。

## 管理后台前端

沿用 Home 路由和 Workspace。router/adminPages.ts 维护菜单元数据，store/admin.ts 组合现有用户、任务与公告数据，提供后台查询与受保护的账号写操作。账号目录复用 mocks/groups.ts 的 people，凭据由 mocks/registration.ts 验证，资料由用户 Store 按用户名覆盖。任务 Store 聚合所有个人快照和唯一一份小组任务，仅向后台提供统计结果。当前仍为内存演示。

## 第十四阶段 · 数据共享

Maintenance.vue 按路由复用列表、草稿与 TaskDialog。groupAccess 共用建组、邀请码和组员数组，停用同步组任务只读标志，taskModel 统一限制操作。任务 Store 从 mocks/tasks.ts 初始化一份系统类别，个人快照保留任务、清单和标签。平台聚合复用未删除任务集合，页面仅接收数量。日历、搜索、任务表单和详情按同一任务与类别 ID 读取。个人统计仍排除小组任务。刷新重置内存数据。

## 第十七阶段 · 后端设计评审稿

2026-12-20。范围依据[任务书与开题报告第 3–4 节](PROJECT_CONTEXT.md)、[F-01 至 F-15](REQUIREMENTS.md)、[已确认规则](DECISIONS.md)和[前端验收记录](FRONTEND_ACCEPTANCE.md)。技术基线已由用户在第十八阶段确认，业务模块仍属设计。实际依赖见末节。

### 版本与选择理由

| 项目 | 建议锁定 | 依据与取舍 |
| --- | --- | --- |
| Java | JDK 21 LTS，编译目标 21 | 本机 Microsoft OpenJDK 21.0.13.1。复用现有环境，统一编译与运行主版本。 |
| Spring Boot | 4.2.0，Spring MVC | [官方环境要求](https://docs.spring.io/spring-boot/system-requirements.html)最低 Java 17、Maven 3.6.3。阻塞式 MVC 与 JDBC 调用链便于逐层调试。 |
| Maven | 3.9.16，后续由 Wrapper 固定 | 本机 PATH 未找到 mvn。[官方维护版本](https://maven.apache.org/download.cgi)满足 Boot 基线，避免开发机和答辩机各用一套构建工具。 |
| MyBatis-Plus | 3.5.19，mybatis-plus-spring-boot4-starter | [官方安装说明](https://baomidou.com/en/getting-started/install/)。单表复用 Mapper，多表权限和统计写显式参数化 SQL。避免重复引入 MyBatis Starter。 |
| MySQL | 8.4 LTS，建议 8.4.13 作为复现基线 | 本机 mysql 客户端 8.4.13，服务端未验证。[LTS 系列](https://dev.mysql.com/doc/refman/8.4/en/mysql-releases.html)配合 InnoDB 事务和外键，适合关系及历史数据。部署前复核补丁。 |
| 安全、校验、驱动与测试 | 由 Boot 4.2.0 BOM 管理 Spring Security、OAuth2 Resource Server、Validation、Connector/J、JUnit | [JWT 验证](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html)与[口令编码](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)交给成熟组件。初始化时留存依赖树和测试结果，不手工拼接框架版本。 |

以上是文档级兼容性检查。首个工程阶段须在空项目验证 BOM、Boot 4 Starter、JSON 序列化、Mapper 扫描、实际 MySQL 事务回滚和测试启动。组合失败需回报原因再调整，不能将单个组件支持范围当作联调结果。

### 部署与调用方向

```mermaid
flowchart LR
  V[Vue 组件] --> P[Pinia 与现有 Axios]
  P -->|同源 HTTPS /api/v1| S[Spring Security]
  S --> C[Controller 与请求校验]
  C --> B[Service 授权与事务]
  B --> M[Mapper 参数化查询]
  M --> D[(MySQL InnoDB)]
  B --> F[头像文件存储适配器]
  C --> R[响应 VO 与统一异常处理]
  R --> P
```

建议一个 Maven 工程、一个 Spring Boot 进程、一个业务库。按业务拆包，包内按需设 controller、service、mapper、entity、dto、vo。毕业设计中进度、历史与子项需要同一事务，单体实现可避免跨服务一致性成本。保留 Vue 前后端分离，开发期代理与部署期反向代理统一路径。演示 Mock 与真实接口通过环境互斥，正式构建必须关闭生产 Mock，联调失败不得退回模拟成功。

| 建议业务包 | 职责与边界 | 前端核对入口（web/src 下） |
| --- | --- | --- |
| identity | F-01、F-11，账号、会话、本人资料与管理员账号维护 | api/user.ts、store/modules/user.ts |
| catalog | F-05、F-13，个人清单、标签及系统类别 | store/modules/tasks.ts、components/TaskMenu |
| task | F-02–06、F-09，任务、子项、进度、评论、检索与日历 | store/taskModel.ts、store/modules/tasks.ts、views/welcome |
| group | F-07、F-08、F-12，组员、组长、分配与冻结 | store/modules/tasks.ts、api/tasks.ts |
| notice | F-14，公告生命周期与阅读 | store/modules/announcements.ts、store/admin.ts |
| statistics | F-10、F-15，授权范围内的只读聚合，供概览复用 | views/statistics、store/modules/tasks.ts、views/admin |
| shared | 认证上下文、时钟、错误码、分页、异常转换 | utils/http、router |

管理员入口调用对应领域服务，禁止另建用户或任务副本。组内分配先由组模块核对成员关系，再调用任务创建服务。任务模块通过只读成员查询判断权限，避免两个 Service 互相调用。统计使用投影，只读取聚合所需字段。日历和搜索都是任务查询方式。

### 从 Vue 操作追到数据库

以勾选子项为例，现有 TaskStore.changeStep → changeProgress → progress 的计算将由后端负责。Controller 用 @RestController 输出 JSON，@Valid 检查请求形状。Security 提供当前用户，Service 在外部调用的 @Transactional 方法内按[数据库事务规则](DATABASE.md)复核归属、锁定任务、更新子项并重算进度，Mapper 负责持久化。异常向外抛出触发回滚，统一异常处理器映射为 HTTP 错误。成功响应带回新版本，Pinia 刷新当前任务及受影响的菜单、日历和统计查询。网络超时先查最新状态，避免重复创建。

设计复习与答辩见[学习导读](learning/backend/README.md)。评审时依次阅读[数据字典](DATABASE.md)、[权限](PERMISSIONS.md)、[接口](API.md)与[实施计划](../PLANS.md)。

## 第十八阶段 · 实际工程

server 使用 cn.studyflow 根包，启动类扫描 common、exception 和 health。请求由 HealthController 调用 HealthMapper，MyBatis 代理经 HikariCP 和 Connector/J 访问本机测试库。当前常量查询无需额外业务层。响应使用 ApiResponse，错误由 ApiExceptionHandler 处理。仅监听 127.0.0.1，未引入认证模块或业务端点。

实际解析版本为 Java 21.0.13.1、Maven 3.9.16、Spring Boot 4.2.0、Spring MVC 7.1.0、MyBatis-Plus 3.5.19、HikariCP 7.1.0、Connector/J 26.10.0、Hibernate Validator 9.1.6.Final、Logback 1.6.6、JUnit Jupiter 6.1.3。MySQL 服务端 8.4.13。依赖树可在 server 运行 ./mvnw dependency:tree 查看。

## 第十九阶段 · 实际认证组件

Boot 4.2.0 的 spring-boot-starter-security-oauth2-resource-server 引入 Spring Security 7.2.0 与 Nimbus JOSE JWT 10.9.1。未单独覆盖 BOM，Argon2id 另配 bcprov-jdk18on 1.87。核对[官方依赖表](https://docs.spring.io/spring-boot/appendix/dependency-versions/coordinates.html)、[资源服务器](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html)、[口令编码](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)及 [CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)。

security 负责密钥加载、签发、解码和过滤器链。identity 负责用户、会话、认证输入输出与本地引导。数据库表仍是 app_user 和 auth_session，真实 JWT 请求通过过滤器后进入 Controller。前端未切换。

## 第二十阶段 · 个人任务真实调用链

本节替代此前个人任务 Mock 快照说明。web/src/api/tasks.ts 复用 Axios、JWT 与 csrfHeaders。Pinia 的 modules/tasks.ts 只维护当前查询的响应快照，按页读取并回读分类和角标，账号切换清空快照，过期响应丢弃。静态菜单在 store/taskMenu.ts。日历按可见日期范围查询。个人任务使用后端整数进度。第 22 阶段起统计页由 StatisticsMapper 执行 MySQL 聚合，StatisticsService 补零并计算完成率。

后端 cn.studyflow.task 按 TaskController、TaskService、TaskMapper 分层，TaskInput 校验写字段，TaskQuery 构建参数化查询，TaskProgress 负责计算和恢复快照，TaskViews 隔离实体和响应。异常统一由 ApiExceptionHandler 转换。代码走读见 [第三章](learning/backend/03-task-management.md)。

## 第二十一阶段 · 协作与评论

cn.studyflow.task 包内的 GroupController 分发到 GroupService（成员与身份）和 TaskService（统一任务与评论）。GroupMapper 负责关系查询、组行锁和评论读写，TaskMapper、TaskProgress 复用已有持久化与进度规则。小组页按当前路由读取任务，分配给我和日历按负责人及有效成员过滤，详情独立拉取历史及评论。Pinia 切换账号清空快照，写入后重新查询。跨账号通过再次查询或刷新同步，无实时推送。第 22 阶段删除旧 groupAccess 模拟层，后台复用真实组关系。web/src/api/modules.ts 共用认证客户端，设置、管理、公告和统计分别由 SettingsService、AdminService、NoticeService 和 StatisticsService 处理。

## 第 23 阶段 · 系统联调

历史 Mock 章节仅供追溯。开发与生产使用 router/modules/home.ts 和 adminPages.ts，initRouter 只初始化本地菜单和兜底路由。接口入口为 web/src/api 下的 user、tasks、modules，统一经 utils/http 请求同源服务。开发代理只负责转发。权限以服务端为准。
