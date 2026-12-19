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
| web/mock/、build/plugins.ts                 | 演示认证及路由数据；当前生产 Mock 开关仍启用             |
| server/、sql/                               | 仅 .gitkeep，没有 Java 工程、数据库结构或迁移脚本        |

现有登录链路：

```mermaid
flowchart LR
  Form[登录表单校验] --> Store[Pinia loginByUsername]
  Store --> API[src/api/user.ts]
  API --> HTTP[现有 Axios 封装]
  HTTP --> Mock[演示 Mock]
  Mock --> Token[setToken 与用户信息]
  Token --> Routes[initRouter 获取动态路由]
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

真实后端、数据库、API 契约、服务端授权和生产部署均未落地。当前静态风险（生产 Mock、刷新失败队列、版本配置）见 [TASKS](../TASKS.md)。下一阶段先形成可审查设计，再分模块实现。

二级 TaskMenu 通过 props 接收展示类型，Workspace 从 useTaskStore 取得菜单和计数。选择保存在 /welcome 的 task 查询参数，刷新仍可恢复；非法值回退“所有”。组件发出 select/action 事件，不直接引用 Mock，不定义后端路径。未来通过替换数据提供层接入已确认的接口。

任务列表和二级菜单共用 src/store/modules/tasks.ts 的 Pinia 状态。src/mocks/tasks.ts 组合任务和 taskMenu.ts 的清单、标签与菜单元数据。src/store/taskModel.ts 集中处理筛选、权限与进度。页面通过 Store 读取、修改任务，selectedId 供详情使用，URL 的 task 参数只标识视图。刷新会重置示例，同一次运行内按账号切换独立个人任务快照，未来由数据访问层换接真实接口。

右侧 TaskDetail 从当前筛选集合按 selectedId 获取同一任务引用。切换任务按 ID 重建详情，重置临时编辑、评论草稿与滚动位置。子项使用稳定 ID、标题和完成标记。任务 Store 统一处理写入与历史，主任务完成快照只保留未完成子项 ID 及手动进度，避免恢复时覆盖改名。列表、计数、详情和后续统计共用 taskModel 的 progress 与 taskStatus。评论与进度历史保存在对应任务内，仅内存演示。

TaskDialog 复用弹窗布局和提交锁。TaskFormDialog 通过任务 Store 的 draftFor 复制标签和子项，和快捷新增共用 saveTask。类别选项来自任务 Mock，清单、标签来自原菜单，新增标签仅在保存时写入。TaskProgressDialog 调用 record，进度变动沿用 changeProgress。弹窗只维护临时草稿，不复制任务集合。

第六阶段沿用 /welcome 的 task 查询参数，manage 打开清单和标签管理。/search 使用原一级路由和同一任务页面。TaskBoard 负责表格布局，TaskFilter 维护临时条件，TaskTable 和 TaskCollections 展示派生结果。taskModel 的 matches、passesFilter、byDeadline 处理日期和筛选，Store 在本地午夜和窗口恢复时刷新日期。管理操作按 ID 维护原菜单及任务关联，所有查询共用账号快照。

## 管理后台前端

沿用 Home 路由和 Workspace。router/adminPages.ts 维护菜单元数据，store/admin.ts 组合现有用户、任务与公告数据，提供后台查询与受保护的账号写操作。账号目录复用 mocks/groups.ts 的 people，凭据由 mocks/registration.ts 验证，资料由用户 Store 按用户名覆盖。任务 Store 聚合所有个人快照和唯一一份小组任务，仅向后台提供统计结果。当前仍为内存演示。

## 第十四阶段 · 数据共享

Maintenance.vue 按路由复用列表、草稿与 TaskDialog。groupAccess 共用建组、邀请码和组员数组，停用同步组任务只读标志，taskModel 统一限制操作。任务 Store 从 mocks/tasks.ts 初始化一份系统类别，个人快照保留任务、清单和标签。平台聚合复用未删除任务集合，页面仅接收数量。日历、搜索、任务表单和详情按同一任务与类别 ID 读取。个人统计仍排除小组任务。刷新重置内存数据。
