# 测试方案与验证记录

## 2026-12-23 · 静态接口文档检查

对照 8 个 Controller 展开资源路径，核对 [OpenAPI 文件](openapi.json) 中 49 条路径、68 个操作，检查内部引用及 operationId 唯一性。使用本机 Swagger UI 5.34.0 和 Playwright Chrome 离线加载，已展开 68 个操作及 68 个响应区，无解析错误。未调用业务接口、未实测 Apifox 导入，本轮不涉及服务端或前端构建。

更新：2026-12-16。**计划、历史记录、当次实际执行分开维护。** “有实现”“有截图”“Mock 成功”都不等于真实系统验收。

## 执行约定

- 先明确代码版本、环境/工具版本、数据来源（Mock/真实后端）、前置条件、步骤、预期、实际结果及证据。
- 状态使用：未执行、通过、失败、受阻；风险仅静态发现时标为“待验证”，不冒充复现结论。
- UI 按 AGENTS 指定视口和 Figma 节点验证；同时核对语义组件、绑定、键盘操作、加载/禁用/焦点/错误状态及桌面适配。
- 仅运行与改动有关的检查；历史结果不得自动继承到后续版本。
- 正式验收需用户确认，并回填 TASKS；自动检查通过不是“已验收”。

## 前端可用命令

在 web/ 使用项目选定的 pnpm 版本，版本/安装步骤见 [README](../README.md)。

```bash
pnpm typecheck
pnpm build
# 以下示例只检查目标文件，不批量改写源码
pnpm exec eslint src/views/login/index.vue src/views/login/utils/rule.ts
pnpm exec stylelint src/style/login.scss
pnpm exec prettier --check src/views/login/index.vue src/style/login.scss
```

若使用 README 的 npx 固定版本方式，将 pnpm 替换为 npx --yes pnpm@10.11.0。现有 lint 脚本含 --fix/--write，不要为文档任务运行全量自动改写。package.json 尚无 test 脚本；本轮增加可复跑的 [一级导航 Playwright 脚本](ui/navigation/verify.cjs)，依赖安装于临时目录，运行方式见对应 README。历史登录验证仍没有完整入库套件。

## 核心测试矩阵（计划，均未执行真实后端测试）

| 用例组      | 需求           | 必须覆盖                                                                             | 当前状态                             |
| ----------- | -------------- | ------------------------------------------------------------------------------------ | ------------------------------------ |
| TC-AUTH     | F-01/N-01      | 正确/错误凭据、空值、未登录、过期、刷新并发/失败、退出及禁用会话、注册规则（确认后） | 真实认证未执行；部分前端历史记录见下 |
| TC-TASK     | F-02/F-06      | 新建编辑读取、非法字段、筛选组合/空结果/排序分页（契约确认后）、他人任务查询与修改   | 未执行                               |
| TC-PROGRESS | F-03/F-04/N-02 | 子项完成/取消、3/5=60%、手动进度边界 0/100/越界、子项增删/清空、历史、重复与并发更新 | 未执行；状态与精度规则待确认         |
| TC-CLASSIFY | F-05/F-13      | 标签关联、系统类别维护、清单区别、同名/引用中删除、归属隔离                          | 未执行                               |
| TC-GROUP    | F-07/F-08      | 小组成员、加入/退出/移除、任务分配及反馈、只读、跨组操作、权限撤销后请求             | 未执行；细则待确认                   |
| TC-COMMENT  | F-09           | 授权任务评论/查看、空或非法内容、他人任务访问、编辑删除边界                          | 未执行                               |
| TC-STATS    | F-10/F-15      | 任务数/完成率/状态/小组完成情况可复算、零分母、时间边界、重复归属、无越权泄露        | 未执行；口径待确认                   |
| TC-ADMIN    | F-11/F-12      | 管理员用户/小组维护、普通用户与组长拒绝、禁用/删除的关联影响                         | 未执行                               |
| TC-NOTICE   | F-14           | 公告维护/发布/撤回、按受众阅读、非管理员写入拒绝                                     | 未执行；生命周期待确认               |
| TC-DATA     | N-02           | SQL 空库重建、约束、事务回滚、进度一致性、重复请求与并发                             | 未执行                               |
| TC-SYSTEM   | N-03/D-03      | 核心链路回归、可理解的错误反馈、易用性试用、稳定性与部署恢复                         | 未执行；负载和性能目标不得编造       |

性能和并发指标需先确认预期规模再设阈值；不擅自写“支持千人并发”或虚构响应时间。角色/数据范围用例以 PERMISSIONS 为准。

## 已有历史证据（本轮未重跑）

| 记录                   | 来源与范围                                     | 能证明 / 不能证明                                                                             |
| ---------------------- | ---------------------------------------------- | --------------------------------------------------------------------------------------------- |
| HIST-INIT，2026-12-15  | [initialization.md](initialization.md)         | 当时依赖安装、typecheck/build、开发 HTTP 检查记录；不能证明当前依赖或生产部署通过             |
| HIST-LOGIN，2026-12-15 | [登录验收](ui/login/README.md)及其中三张图片   | 记载 Playwright 视觉/校验/重复提交/失败反馈、Mock 跳转及多窗口检查；无真实服务端认证/授权结论 |
| HIST-BRAND，2026-12-15 | 同一登录记录的品牌更新小节；对应代码与历史提交 | 品牌文字/图标改造及当时检查记录；不是整个 StudyFlow Layout 验收                               |

现有记录没有完整持久化的测试日志或自动化脚本，复验时应补充可重跑的命令/环境及证据。曾有 390px 额外截图检查，不表示移动端成为当前正式开发范围。

## 本轮文档整理记录

DOC-01，源码核对 2026-12-15，文档最终校核 2026-12-16；代码基线 3cb6cba；类型：静态源码/文档核对。

- 已完整阅读 AGENTS、README、PROJECT_CONTEXT，以及初始化/登录历史记录。
- 已核对 views/api/router/store/http/auth、Mock、构建配置、依赖声明及 server/sql 实际目录。
- 已确认只有登录、品牌和模板演示页面；server/sql 为空壳。已将配置和安全适配缺口记入 TASKS。
- 已执行临时 Python 文档校核脚本：17 份 Markdown、85 个本地链接及锚点通过；F-01–F-15、N-01–N-03、D-01–D-03 共 21 项来源需求无遗漏、无重复；46 个历史画板节点与来源一致。
- 已检查任务/决策 ID 引用和代码围栏；PROJECT_CONTEXT 除新增导航提示外正文保持原样，两份历史记录仅增加说明。
- 已执行现有 Prettier 对本轮 14 份新建或实质修改文档的格式检查，以及 git diff --check；均通过。三份仅增加提示的历史/来源文档不做批量重排。
- Git 范围检查：5 份既有 Markdown 修改、12 份 Markdown 新增，没有代码、依赖、SQL、资源图片或 Figma 变更；HEAD 仍为 3cb6cba。
- 本轮未执行应用启动、类型检查、构建、浏览器交互、数据库测试或全量 Figma 抓取。未安装依赖、修改业务代码/设计稿、提交或推送。

## 后续结果记录模板

记录 ID / 日期 / 任务和需求 ID / 提交或工作区版本 / 环境 / 数据来源 / 前置条件 / 步骤与命令 / 预期 / 实际 / 通过、失败或受阻 / 截图日志位置（脱敏） / 缺陷与回归 / 用户验收依据。

## 一级导航验证记录

NAV-01，2026-12-16；T-03a / F-01 前端部分、N-03；基线 98ea482 的未提交工作区。设计为 Figma 1:61 的左侧一级导航，Mock 数据通过原登录 Store 进入。

- 前端服务与构建 Node 22.20.0、pnpm 10.11.0；临时浏览器脚本宿主 Node 24.19.0、Playwright 1.66.0 + 本机 Chrome 159.0.8154.59；1440×784 CSS px、deviceScaleFactor=1。
- 已运行本地 Vite 服务与验收脚本，17 组检查通过，无浏览器 pageerror 或请求 4xx/5xx；详情、截图和机器结果在 [导航验收](ui/navigation/README.md)。
- 覆盖三种演示身份、全部入口点击及路由高亮、Tooltip/Hover、Enter/Space、浏览器历史、刷新、头像菜单、原 Store 登出、学习者/组长直达管理路由拒绝、管理员直达及刷新、未登录访问拦截。
- 1024×768、1280×720、1920×1080 下导航宽度、底部位置、无横向溢出通过。未扩展移动端或深色模式。
- 修复 Element Plus 默认缩进、菜单 Enter 事件；角色拒绝分支 return 后使用现有静态 403。头像菜单 5px 间隔和自适应高度按用户明确回复保留。
- 最终执行 `npx --yes pnpm@10.11.0 typecheck` 与 `build`，均通过；变更文件 ESLint / Stylelint / Prettier 及 `git diff --check` 通过。9 份受影响 Markdown 的 79 个本地链接通过，14 个 SVG 均为非空 21×21 原始资源。构建已有 Browserslist / baseline 数据过期提示，未升级依赖；生产 Mock 仍是 TASKS I-02 已知事项。
- 未测试真实服务端身份、资源权限、数据隔离或业务数据持久化；登录页源码未改动，本轮登录只验证 Mock 接入和登出回归，不重做登录视觉验收。
- 验证完成时没有提交或推送代码；后续用户已授权提交和推送。浏览器检查或代码提交不表示用户已验收。

TASK-NAV-02：二级菜单类型检查、构建与目标文件 ESLint/Stylelint 通过；Playwright 验证菜单选择、路由刷新、清单折叠、占位动作、236px宽度与无页面错误。截图及范围见 [二级菜单记录](ui/task-menu/README.md)。数量和颜色为集中 Mock，不能证明真实业务统计。

### 分组箭头 Lucide 替换（2026-12-16）

Node 22.20.0 下执行 tsc --noEmit、vue-tsc --noEmit --skipLibCheck、vite build，均通过；TaskMenu/index.vue 的 ESLint 与 Stylelint 检查通过。Playwright/Chrome 在 1440 × 784 下验证标签箭头实际宽度 16px、路径描边 1.75px、点击折叠与 Enter 展开，以及菜单选择、路由刷新、清单折叠和管理占位提示，未出现页面异常。本次按用户新图标规范调整共享箭头，未重新进行 Figma 像素对比。[运行截图](ui/task-menu/task-menu-lucide-1440x784.png) 保留键盘操作后的焦点状态。

### 管理后台图标状态修复（2026-12-16）

原代码默认态使用有色 span 与 mask-image，激活态使用 img；用户截图显示默认态为实心色块。本轮改为同一个 Lucide SVG，消除遮罩依赖。Node 22.20.0 下 TypeScript 两项检查及 Vite 构建通过，修改组件的 Prettier、ESLint、Stylelint 检查通过。Playwright/Chrome 以管理员 Mock 登录，在 1440 × 784 下验证图标宽 18px、路径描边 1.75px、默认色 rgb(175, 193, 255)、激活色 rgb(35, 114, 247)，以及切回学习任务恢复默认色，无页面异常。截图：[默认态](ui/task-menu/admin-icon-default-1440x784.png)、[激活态](ui/task-menu/admin-icon-active-1440x784.png)。未改变其他图标、权限或路由逻辑；未重新进行 Figma 像素对比。

### 二级菜单折叠动画（2026-12-16）

Node 22.20.0 下 tsc --noEmit、vue-tsc --noEmit --skipLibCheck、vite build 通过，修改组件 ESLint、Stylelint 检查通过。Playwright/Chrome 以 1440 × 784 验证折叠过程中内容高度介于完整高度与零之间、收起后隐藏且带 inert、Enter 展开恢复，并回归菜单选中、刷新恢复和操作占位提示，无页面异常。[展开状态截图](ui/task-menu/task-menu-collapse-1440x784.png)。减少动态效果分支已实现，未单独进行浏览器验证；本轮未重新进行 Figma 像素对比。

### 全局浅灰滚动条（2026-12-16）

Node 22.20.0 下修改 SCSS 的 Prettier、Stylelint 与 Vite 构建通过。Playwright/Chrome 在 1440 × 784 视口验证二级菜单原生滚动条宽 6px、滑块 rgb(221, 223, 227) 与实际 scrollTop 变化；通过临时 DOM 样式探针验证 Element Plus 滑块同色、opacity 为 1，内部原生滚动条仍为 none。无页面异常。[侧栏滚动截图](ui/task-menu/scrollbar-sidebar.png)。本轮仅样式改动，未重跑类型检查；Firefox、Safari 未实机验证，保留原有暗色 pure-scrollbar 专用覆盖。

### 移除任务摘要入口

2026-12-17，Node 22.20.0 下运行 `pnpm typecheck`、`pnpm build`、`pnpm exec eslint src/mocks/taskMenu.ts` 均通过。Playwright / Chrome 在 1440 × 784 下核对画板 1:61 的六项快捷菜单顺序。收集箱下方分割线上下各 7px，未留空行。旧链接 `/welcome?task=summary` 刷新后选中「所有」。收集箱、清单项、标签项、已完成和垃圾桶切换正常，可进入独立的 `/statistics` 路由并返回任务菜单。保留已有 Mock 数量及分组内容，未验收统计业务功能。[运行截图](ui/task-menu/task-menu-six-shortcuts.png)

### 第三阶段任务列表

2026-12-17，Node 22.20.0、pnpm 10.33.0。web 下执行 `pnpm typecheck`、`pnpm build`，以及变更 Vue/TS 的 ESLint、Prettier 和列表组件 Stylelint，均通过。Playwright 使用本地 Chrome 与 Mock 登录，基准视口 1440 × 784。

- common 初始 3 条进行中、1 条已完成。检查选中 ID、悬停、复选框与菜单不误选、未完成子项确认与取消、完成后恢复 60% 和 25%、计数变化。四条移入垃圾桶后显示空态，确认图片为 SVG、宽 168px，并以两倍尺寸查看。空白输入不创建，Enter 新增切回列表。
- 检查垃圾桶恢复已完成任务、永久删除取消和确认、日期与清单及标签视图新增、侧栏折叠和统计路由往返。1440 × 784 与 1024 × 650 长标题无页面横向溢出。
- leader 账号额外展示本人获分配和他人公开两条示例。检查菜单项、Esc 和外侧点击关闭、只读禁用、分配给我筛选及勾选计数。以上浏览器用例通过，不覆盖服务端权限、正式存储或未开发详情。
- 实测白色勾 12 × 12px，操作菜单位于 (720,185)，190 × 217px。删除弹窗居中，480 × 190px。与画板对比仅覆盖本阶段中栏和弹层，保留已有二级菜单、Lucide 业务图标和右侧占位，字体依赖系统回退。

[空状态](ui/task-list/empty.png) · [普通列表](ui/task-list/normal.png) · [选中](ui/task-list/selected.png) · [操作菜单](ui/task-list/menu.png) · [删除确认](ui/task-list/delete.png)

### 第四阶段任务详情

2026-12-17，Node 22.20.0、pnpm 10.33.0、Playwright / Chrome。1440 × 784，浏览器时钟固定为演示日 16:00，便于核对画板中的 14:32 和 15:20。手工对比 02、03、45 的右栏，业务图标按项目规范用 Lucide，字体依赖系统回退。14 与 41 仅作参考。

- [未选中](ui/task-detail/empty.png)、[进度记录](ui/task-detail/detail.png)、[任务评论](ui/task-detail/comments.png)。实测复选框 18px、白色勾 12px，Tabs 高 28px，切换前后两个标签边界相同，指示线 56 × 2px，评论输入框宽 363px、按钮宽 80px。
- common 账号验证 60% → 80% → 100% → 80%，核对主任务勾选、列表百分比、详情、清单与归档数量。验证主任务完成及恢复、自动模式禁止手动改写。另一任务手动记录 75% 及备注，增删改子项后覆盖 0%、33%、67%、50%、100%，最后删除已完成子项保留 100%。改名与进度未变的操作不新增历史。
- 验证空白评论被拦截，正常评论可发布，切换任务后评论与草稿隔离。长评论仅详情滚动，页面高度保持 784px。切换任务滚动位置重置，筛选和删除清除无效选中。leader 验证其他组内公开任务不可改进度、可评论，本人分配任务可打开行内记录。
- 上述浏览器用例通过。web 下执行 pnpm typecheck、pnpm build 及本阶段 Vue/TS 文件的 ESLint、Prettier 和 Vue 文件的 Stylelint。未验证后端、持久化和完整协作流程。

## 第五阶段任务弹窗

2026-12-17 在本地 Vite 服务使用 Playwright、Chrome 和 common Mock 用户，视口 1440 × 784，页面时钟固定为北京时间 16:00。对照 12、13、14，默认新建、编辑实测左上角 (460, 103.5)，尺寸 520 × 577。进度弹窗左上角 (460, 190.5)，尺寸 520 × 403。与原稿的交互差异见[设计说明](DESIGN.md#任务弹窗)。

- [新建](ui/task-dialog/create.png)、[校验](ui/task-dialog/validation.png)、[子项](ui/task-dialog/steps.png)。纯空格标题、空子项被拦截，取消再开没有残留。两项勾选一项显示 50%，连续两次触发提交仅创建一条，归入收集箱。Enter 快捷新增通过。
- [编辑](ui/task-dialog/edit.png)。回显类别、说明、日期、时间和子项。取消后标题、子项及勾选不变。保存后清单、标签筛选和数量同步，子项从 50% 变为 0% 生成一条记录。修改说明保留评论与历史。新建标签可筛选，清除日期后移出明天并清除无效选中。
- [自动进度](ui/task-dialog/automatic.png)、[手动进度](ui/task-dialog/manual.png)。自动百分比禁用，清空全部子项保留 60%。手动输入空值、空格、负数、小数、101、科学计数法均被拦截。25% 更新至 100% 后复选框、已完成计数与历史同步。两种模式只改备注均未增加记录。
- 在 web 目录执行 pnpm typecheck、pnpm build 和改动文件的 ESLint、Stylelint、Prettier 检查通过。未验证后端持久化和跨端并发。

## 第六阶段任务页面

2026-12-17，Node.js 22.20.0、pnpm 10.33.0、本地 Vite、Playwright 与 Chrome，common 和 leader Mock 账号。截图 1440 × 784，浏览器日期模拟 2026-12-29。视觉依据见[任务表格和分类管理](DESIGN.md#任务表格和分类管理)。

- [今天](ui/task-pages/today.png)、[明天](ui/task-pages/tomorrow.png)、[最近七天](ui/task-pages/week.png)、[操作菜单](ui/task-pages/menu.png)。核对表头起点 (308, 134)、首列宽 330px。新增继承日期并联动所有、今天和七天计数。修改截止日期后从今天转至明天，修改标签可从对应菜单找到任务，七天详情改进度后明天同步到 65%。另测 1120 × 700，表格内容与可视宽度均为 788px。
- 跨年边界。12 月 29 日至 1 月 4 日含第六天，排除 1 月 5 日。模拟 1 月 1 日窗口重新聚焦后纳入 1 月 5 日。独立测试中 Playwright 时钟从 12 月 31 日 23:59 前进 62 秒，无刷新换日，leader 今日角标从 4 变为 1。
- [分配给我](ui/task-pages/assigned.png)、[本人分配菜单](ui/task-pages/assigned-menu.png)、[收集箱](ui/task-pages/inbox.png)。本人可查看和更新至 75%，没有编辑和删除。组长在搜索打开他人公开任务仅能查看，无完成勾选和记录入口。收集箱 Enter 新增后移动至学位论文，核对双方数量和目标列表。
- [已完成](ui/task-pages/completed.png)、[垃圾桶](ui/task-pages/trash.png)、[恢复菜单](ui/task-pages/trash-menu.png)、[永久删除](ui/task-pages/purge.png)。确认完成子项后撤销恢复至 60%，普通删除后从今天移除，复原可见原历史和评论。永久删除先取消再确认，角标分别保持和清零。
- [搜索](ui/task-pages/search.png)、[六项组合](ui/task-pages/filtered.png)、[空结果](ui/task-pages/empty.png)。同时筛选关键词、类别、清单、状态、日期和标签，仅匹配 Lesson 35 个人任务。重置恢复 7 条未删除结果。搜索中小组权限一致。
- [标签与学习清单](ui/task-pages/collections.png)。验证清单空白和重复名称拦截、清单和标签增改删、菜单同步。删除清单后普通任务进入收集箱，原垃圾桶任务恢复后进入收集箱。删除标签仍可查看原任务，详情已解除关联。
- web 目录 pnpm typecheck、pnpm build、修改文件的 ESLint、Stylelint 和 Prettier 检查通过。数据直接从内存读取，未模拟网络延迟、后端异常、真实授权或统计模块。

## 第七阶段学习日历

以下为已废弃旧版的历史证据，当前版本见本节末尾。

2026-12-17，Chrome、Playwright、common Mock，1440 × 784。模拟 2026 年 12 月 10 日，验证[月历](ui/calendar/month.png)前后切月、返回今天、选中日期、[闰年空月](ui/calendar/leap.png)和六周月份内部滚动，页面高度保持 784px。日期区域从 (308, 178) 开始，五周高度 574px。

指定日期预填、[同日第三项](ui/calendar/overflow.png)、[详情](ui/calendar/detail.png)、改名改期、勾选完成、删除、[从垃圾桶恢复](ui/calendar/restored.png)和所有任务回显通过。web 下 pnpm typecheck、pnpm build、相关 ESLint、Stylelint 通过。未测试真实服务端时区转换。

### 新版日历与通用详情

2026-12-17，Playwright Chrome，1440 × 784，模拟 12 月 17 日。验证[新版月历](ui/calendar/new-month.png)切月、今天、日期选择、预填新建、底部完成不打开详情及[同日三项](ui/calendar/new-overflow.png)。验证[通用详情](ui/calendar/dialog.png)子项勾选、[评论](ui/calendar/comments.png)、手动进度 25% 到 45%、改名改期及所有任务回显。

今天、明天、最近七天、分配给我、收集箱、已完成、搜索均实测行点击与菜单查看。搜索条件保留，关闭前后表格滚动位置均为 232px。leader 查看[他人公开任务](ui/calendar/readonly.png)不能写进度或评论，本人分配任务可评论且菜单只有查看和更新进度。pnpm typecheck、pnpm build 和相关 ESLint、Stylelint 通过。

## 第八阶段个人学习统计

2026-12-18 在 Vite、Playwright Chrome、1440 × 784 验证，模拟本地 2027-01-02。leader 含小组数据，[七天](ui/statistics/overview.png)仅计 6 个个人任务，已完成 1、进行中 3、未开始 2，完成率 17%。[30 天](ui/statistics/month.png)可切换。七天覆盖 12 月 27 日至 1 月 2 日。日历完成、撤销再完成后[完成率 33%](ui/statistics/completed.png)，当天仅计一次。1120px 窗口下画布与容器等宽。

另通过浏览器调用现有 Mock Store 验证逻辑删除和恢复、清单增改删、移动任务、手动完成和子项全部完成。空清单显示 0%，移除全部个人任务后[空统计](ui/statistics/empty.png)为零。离开页面后趋势容器实例标识已清除。pnpm typecheck、pnpm build 及相关 ESLint、Stylelint 通过。未验证真实后端跨用户隔离。

## 第九阶段 · 2026-12-18

本地 Vite、Chrome 与 Playwright，1440 × 784，固定浏览器时间为 2027-01-02 用于跨年回归。使用现有 Mock 登录 leader。[首页](ui/groups/home.png)和[空状态](ui/groups/empty.png)、[创建](ui/groups/create.png)、[加入](ui/groups/join.png)、[组长](ui/groups/leader.png)、[成员](ui/groups/member.png)、[成员管理](ui/groups/members.png)、[添加](ui/groups/add.png)、[分配](ui/groups/assign.png)、[反馈](ui/groups/feedback.png)、[只读](ui/groups/readonly.png)、[日历](ui/groups/calendar.png)、[分配给我](ui/groups/assigned.png)为本次实测截图。

- 页面操作通过。验证空名称、无效邀请码、使用 BY9K7M 加入、添加成员、分配给演示学习者、切换英语组与 Java 组、只读入口、三点菜单提交进度及评论，日历和分配给我显示完成状态。无权限的成员管理 URL 返回小组首页。
- 浏览器直接调用 Store 通过。验证重复加入和添加、越权管理、非成员分配、禁止代改进度或评论、未完成阻止移除、移除后保留已完成任务、本人自动进度与手动恢复、生成六位邀请码。模拟切换 common 验证收到任务，切换 zhao02 验证空组与数据隔离。账号切换为内存模拟，未测试跨浏览器同步。
- 第八阶段回归脚本通过。验证个人任务日历完成与恢复、统计七天和三十天切换、跨年趋势、清单移动、子项、删除恢复、空数据和图表缩放。单独断言小组任务变化不改变个人统计。没有逐页重测所有历史功能。
- web 下 pnpm typecheck、pnpm build 通过，变更范围 ESLint 与 Stylelint 已执行。对照画板 18–23、38–41，动态数据、头像、只读评论限制及自动进度提示存在设计差异，未进行像素差值测量。未验证服务端授权、持久化、并发及剪贴板权限。

## 第十阶段 · 2026-12-18

Chrome、Playwright，1440 × 784。对照 Figma 25、42、59、60 检查[个人设置](ui/settings/settings.png)、[头像菜单](ui/settings/menu.png)、[选择图片](ui/settings/choose.png)、[新头像预览](ui/settings/preview.png)。修正只读提示对齐及密码可见性图标。实际账号、文件名与底层任务状态随 Mock 变化，未逐像素测量。

- 实测通过用户名和角色禁用、空白昵称与非法邮箱拦截、资料保存、损坏文件拒绝、PNG 预览、重选 JPG、取消与保存、导航及头像菜单、组员与新评论昵称、密码显示隐藏与必填及不一致校验、模拟提交清空、退出后切换 common 的昵称和头像隔离。测试图片使用默认头像内容的 PNG 与 JPEG 格式，按图片来源变化验证保存。
- 重跑第九阶段小组及权限与第八阶段日历和个人统计脚本通过，覆盖任务分配、评论、进度、清单、删除恢复及跨年统计。未穷举历史功能，未测试真实上传与密码认证。
- web 下 pnpm typecheck、pnpm build 通过，相关 ESLint 和设置页 Stylelint 无报错。

## 第十一阶段 · 2026-12-19

Chrome 与 Playwright，1440 × 784。对照画板 24 检查[默认预览](ui/announcements/overview.png)、[切换详情](ui/announcements/detail.png)及[无公告](ui/announcements/empty.png)。共用折叠图标与示意略有差异，未逐像素测量。

- 双级导航激活、倒序、默认预览未读、重复查看去重、详情切换和换行通过。浏览器内切换 Store 账号验证阅读隔离。修改内存样本验证草稿隐藏、受众变更失效提示、撤回后空状态、无效 ID 拒绝、HTML 字符串不生成元素及长文本不溢出。
- 重跑个人设置与退出登录、小组协作和访问控制、个人任务进度与恢复、日历及个人统计回归脚本通过。未逐页穷举历史功能。web 下 ESLint、Stylelint、pnpm typecheck 和 pnpm build 通过。未验证管理端、服务端及跨设备持久化。

## 第十二阶段 · 2026-12-19

本机 Chrome、Playwright，1440 × 784。对照 01、37、43、46 检查[注册](ui/auth/register.png)、[错误提示](ui/auth/validation.png)和[无权限](ui/auth/denied.png)。使用原始 Logo 和 17:253 插画。密码输入后使用 Element Plus 内置显隐按钮，未做像素差值测量。

- 注册和登录互跳、四项必填、重复用户名、无效邮箱、短密码、不一致、Enter 提交、错误密码拒绝及正确登录通过。检查普通身份、空任务清单标签、小组和公告未读状态，创建小组后未获得管理员角色。
- 游客访问后台、登录后访问注册页、无权访问后台及私人任务、普通成员或跨组管理、组长合法管理、管理员入口、返回首页、未知组与未知路径、Cookie 清除和登录时间过期通过。拦截 HTTP 401 和 403 验证跳转；模拟刷新返回 401，两个等待请求均拒绝并返回登录页。
- 回归公告、设置、组内权限、分配、评论、任务进度、日历与个人统计脚本通过。web 下 pnpm typecheck、pnpm build、相关 ESLint 和页面 Stylelint 通过。未覆盖全部历史用例或真实服务端鉴权。

## 第十三阶段 · 2026-12-19

Chrome、Playwright，1440 × 784，测试时钟固定 2027-01-02。对照画板 26–28 的[概览](ui/admin/overview.png)、[用户表](ui/admin/users.png)、[编辑](ui/admin/edit.png)、[新增](ui/admin/create.png)，并记录[停用](ui/admin/disabled.png)、[空搜索](ui/admin/empty.png)、[分页](ui/admin/pagination.png)、[注册联动](ui/admin/registered.png)。实际账号与公告数量取自 Mock，新增比画板多两项，编辑角色显示平台角色，折叠按钮沿用公共组件。未逐像素测量。

- 初始三个演示账号各 6 个未删除个人任务，加 6 个组任务共 24，4 个完成，显示 17%。新增并完成个人任务后 5/25 显示 20%。零分母通过 rate(0,0) 测试，未清空全部任务。公告查看不新增阅读，空公告通过。
- 实测公开注册入表、后台新增、重复用户名、取消编辑、昵称变更、搜索及角色组合、分页、停用确认与取消、登录拒绝和启用恢复。管理员授权和撤销后分别重新登录验证入口，拒绝自身停用与降级，普通用户操作和直接访问转 403。首次直接导入 Mock 模拟停用未触发退出，改用当前 Pinia 账号注入停用后下次导航返回登录，未测试跨浏览器会话。
- 重跑注册与异常路由、公告、个人设置、小组协作及权限、任务与日历、个人统计核心回归脚本通过。web 下相关 ESLint、Stylelint、pnpm typecheck、pnpm build 通过。未逐页穷举历史功能，未验证服务端鉴权。

## 第十四阶段 · 2026-12-19

macOS，Node 22.20.0，web 下 pnpm typecheck、pnpm exec eslint（11 个改动源码文件）、pnpm build 均通过。开发服务使用 CHOKIDAR_USEPOLLING=true pnpm dev，规避默认监听器 EMFILE。临时 Playwright Core 驱动本机 Chrome，1440 × 784，缩放 100%。

- [小组列表](ui/maintenance/groups.png)、[编辑小组](ui/maintenance/edit.png)、[类别列表](ui/maintenance/categories.png)、[新增类别](ui/maintenance/add.png)。对照 29–32，导航激活、搜索栏、表头列位、状态标签与居中弹窗整体一致。保留现有框架图标、真实 Mock 文案及数量，非逐像素差分。
- 浏览器通过登录、两表查询空结果与恢复、小组编辑取消、只读查看、新建小组、组长变更与停用、类别重复拦截、新增、改名、启停确认、分页。普通账号和组长分别直达两页均转 403。
- 浏览器内切换 Pinia 模拟身份检查共享数据。原组 6 人保留，非成员转让失败，另一组权限不变，新组可见。新增一组再停用一组后有效组数为 3。停用阻止分配、进度与评论，恢复后可管理。非管理员写入两类数据均失败。语言类别改名不改 ID，停用阻止新关联。启用、新增个人任务、移入回收站计数依次为 9、10、9。
- 回归抽查首页、我的小组、日历、个人统计、设置、公告、概览和用户管理入口。未全量重跑前十三阶段用例，未测试真实后端或持久化。
- 日历新建任务弹窗可选新增的三个类别，已停用的语言学习不在选项中。选择联动2并创建任务，返回后台按名称查询显示关联数 1。

## 第十五阶段 · 2026-12-19

macOS、Node 22.20.0，CHOKIDAR_USEPOLLING=true pnpm dev --host 127.0.0.1，临时 Playwright Core 驱动 Chrome，1440 × 784，默认缩放。

- [公告列表](ui/platform/list.png)、[发布弹窗](ui/platform/publish.png)、[全站统计](ui/platform/stats.png)。对照 33–35 修正面板样式误作用于外层容器的问题。保留框架图标、明确字段名、历史下线行和动态数值，未做逐像素差分。
- 标题搜索、空结果、分页、空白校验、取消、发布、正文去空白与换行、概览与学习者同步、下线取消与确认通过。浏览器内切换 Pinia 身份核对阅读隔离。未验证编辑保存、重发、多次快速提交及详情打开时的下线。
- 概览与统计同为 3 账号、24 任务、3 有效组、17%。已完成 4、进行中 12、未开始 8。小组分别为 1/3、0/2、0/1。Store 新增、完成、移除、恢复任务和停用全部小组通过。浏览器临时替换 Mock 为空任务后六项均显示 0%。
- 替换 Pinia 身份的写权限测试跳到登录页，改为实际登录 common 和 leader，两个后台路由均转 403，发布及下线均返回 false 并转 403。回归抽查任务、日历、小组、个人统计、搜索、设置、公告、概览、用户、小组管理及类别入口。未全量重跑历史用例或验证真实服务端。
- web 下 pnpm exec eslint（8 个源码文件）、pnpm exec stylelint（3 个新增组件）、pnpm typecheck、pnpm build 通过。

## 第十六阶段 · 2026-12-20

详见[前端验收报告](FRONTEND_ACCEPTANCE.md)，包含 F-01 至 F-15 的实际检查、历史脚本差异、19 张截图及未覆盖项。此前各阶段的未测项以新证据逐项补充，未重跑的历史结论仍限于原版本。

复测公告时，用同一账号主动查看后进入后台修改标题与正文，核对原 ID、发布时间及该账号已读状态不变、更新时间有值。修改已下线记录后，确认仍下线。保持登录身份不变撤销其管理角色，调用编辑应失败并转 403。切换测试账号应先退出再登录，避免账号与本地会话不一致。

## 第十七阶段 · 设计检查（2026-12-20）

本地 java -version 为 Microsoft OpenJDK 21.0.13.1，mysql --version 显示客户端 8.4.13，PATH 未发现 mvn。临时 Python 脚本静态核对 [数据字典](DATABASE.md) 14 表、116 字段、21 条外键与 Mermaid 关系的名称、方向、可空性及索引字段，检查文档本地文件链接、围栏与 JSON 示例。未运行 Mermaid 渲染器。未连接 MySQL、执行 DDL、构建 Java 或调用真实接口。仅改文档，未重跑前端回归。

后续工程验证用例（均未执行）：

| 场景 | 预期 |
| --- | --- |
| 两客户端提交同一任务版本，或历史插入失败 | 只有一个成功版本，冲突 409。插入失败时子项、进度、时间及历史全部回滚 |
| 一键完成再恢复，删除末项，部分完成率近 0 或 100 | 恢复原勾选集合，末项保留进度，部分完成限制在 1–99 |
| A 组组长在 B 组为普通成员，传入其他任务的子项 ID | 拒绝越权，历史无变化。管理员同样不能读取私人内容 |
| 两名管理员并发停用对方，刷新与停用并发 | 至少一名有效管理员，停用账号不能继续访问 |
| 清单删除与任务保存并发，组员移除与分配并发 | 无失效引用，无被移除成员的新分配 |
| 并发重复阅读，编辑已读公告后下线 | 一条首次阅读，原发布时间不变，学习者无法再读取 |
| 跨年完成后撤销、再次完成，单任务关联多标签 | 只计最后完成，查询与统计均不重复计数 |

## 第十八阶段 · 2026-12-20

- macOS arm64，JDK 21.0.13.1。server 下 ./mvnw -v 返回 Maven 3.9.16。./mvnw clean verify 构建可执行 JAR 成功。./mvnw dependency:tree 成功，未包含 Spring Security、JWT 或 Swagger。
- HealthTest 实际运行 4 项，失败、错误、跳过均为 0。MockMvc 验证 UP、连接异常脱敏、空白字段、错误 JSON。测试配置不读取本地口令，Mapper 使用替身。
- 获用户授权后，以本机私有配置查询 MySQL 8.4.13，确认 studyflow_test 不存在。批处理执行 sql/01-init.sql 成功，随后执行 sql/02-verify.sql。information_schema 返回 14 表、116 列、14 主键、8 唯一约束、21 外键、30 CHECK。临时脚本比对名称、类型、空值、默认、自增和自动更新时间、外键及含主键的 42 个索引列顺序与唯一性，均匹配。无种子数据，未写其他库。未执行破坏性重建或逐项反例插入。
- 使用 java -jar 在回环动态端口启动实际应用。GET /api/v1/health 对本机测试库返回 200 UP。临时进程覆盖 JDBC URL 指向不可用回环端口，返回 503 DATABASE_UNAVAILABLE。两个进程的未知路径均返回 404 NOT_FOUND，并已停止。未停止 MySQL 服务。
- Git 忽略 server/.env.local 和 target，私有配置权限 600。web 下 pnpm typecheck、pnpm build 通过，无前端文件改动。没有重跑浏览器全流程或接入后端业务。

## 第十九阶段 · 2026-12-20

本机 JDK 21.0.13.1、Wrapper Maven 3.9.16、Spring Boot 4.2.0、MySQL 8.4.13。所有命令在 server 目录运行。默认构建不自动写入本机数据库，独立集成测试需明确授权和本机私有配置。

| 命令 | 结果 |
| --- | --- |
| ./mvnw clean verify | 5 项通过，失败、错误、跳过均 0。HealthTest 4 项、LoginLimiterTest 1 项，完成打包 |
| ./mvnw -Dtest=AuthenticationIT test | 6 项通过，失败、错误、跳过均 0。真实 HTTP、过滤器、Mapper 与 MySQL |
| git diff --check | 通过 |

### 实库验证范围

- AuthenticationIT 在本地启动随机端口，校验连接目标为 127.0.0.1:3306/studyflow_test。每项使用随机账号和随机口令，清理只匹配自己的用户名和邮箱。开始和结束时 app_user、auth_session 均为 0 行。
- validatesInputAndRejectsPrivilegeFields 验证空白用户名、错误邮箱、短密码、确认不一致、非法指定 ADMIN 或 LEADER 返回 400，缺少 CSRF 返回 403。
- concurrentRegistrationAndPasswordStorage 验证同名并发注册分别返回 201、409，核对 LEARNER、Argon2id 前缀和 PasswordEncoder.matches。
- rejectsInvalidCredentialsAndRevokesDisabledAccounts 验证未知账号、错密、停用登录统一 401。停用后访问触发全部会话撤销，重新启用后原访问和刷新凭据仍无效。
- verifiesIdentityAndRealTimeRole 验证健康接口、无令牌、格式错误、篡改及已签名过期令牌、RS256 与 900 秒期限、查询参数无法替换本人身份。测试临时修改真实平台角色并重新登录，管理员探测资源依次拒绝、允许、撤权后拒绝。探测路由只存在于测试中。
- rotatesOnceAndRevokesOnlyCurrentSession 验证 HttpOnly、SameSite=Strict 和 Secure 属性，刷新轮换、旧凭据失效、退出撤销当前会话的所有访问凭据，另一设备不受影响。
- concurrentRefreshKeepsAbsoluteDeadline 验证同一 Cookie 并发刷新分别返回 200 和 401，七天绝对截止时间不变。
- Java HTTP 客户端在本机回环显式携带 Cookie。此组 Java 测试未覆盖浏览器交互，见下方补充。长期管理员引导、生产部署和负载未测试。Mockito 动态代理产生 JDK 提示，未关闭任何安全校验。

### 第十九阶段认证联调补充 · 2026-12-20

- 在 server/ 重跑 ./mvnw clean verify（5 项）和 ./mvnw -Dtest=AuthenticationIT test（6 项）。两次 BUILD SUCCESS，失败、错误与跳过均为 0。独立集成测试使用本机 studyflow_test。
- 在 web/ 执行 pnpm typecheck 和 pnpm build，最终均通过。变更的前端源码及新增 WorkspaceTaskMenu.vue 通过 pnpm exec eslint，git diff --check 通过。首次检查发现类型问题和生产包包含示例成员，修正后再次构建。检索 dist 的 JS 未检出“演示组长”“演示学习者”、旧演示密码字面量或 /get-async-routes。此抽查不等于完整生产验收。
- 使用临时 Playwright 脚本驱动 Chrome，1440 × 784，Vite 本机 HTTPS 8859 代理到 Spring Boot 18080。测试上下文信任本次临时自签证书，未修改系统信任或关闭服务端 CSRF。匿名访问后台转登录、注册 201、错误密码 401、登录 200、/me 200、刷新网页后 HttpOnly Secure 刷新 Cookie 轮换、退出 200 且 Cookie 清除均通过。
- 普通用户不显示管理菜单，直访 /admin 转 403 页面。第一个用户快捷创建模拟任务后退出，第二个新用户任务为空。仅将本轮临时用户改为 ADMIN，重登后菜单可见并进入后台。停用该账号后 /me、刷新和再次登录均返回 401，回到登录页。本轮只清理匹配随机用户名及邮箱的测试会话和账号，复查账号为 0。管理页面内容仍为开发 Mock。
- 浏览器故障注入仅拦截首个或两个并发 /me 请求返回 401，真实刷新和重放均成功，两条并发请求只触发一次刷新。另一次主动中断登录请求，页面提示失败并停留于登录页。未在浏览器自然等待 15 分钟或 7 天，过期 JWT 由 Java 集成测试覆盖。未执行多标签页竞态和其他业务全量回归。
- 截图包括 [登录](ui/auth-integration/login.png)、[注册](ui/auth-integration/register.png)、[学习者](ui/auth-integration/learner.png)、[越权](ui/auth-integration/denied.png)、[管理入口](ui/auth-integration/admin.png)。本轮未修改视觉设计。
- 后续模块先验证接口与 MySQL 数据、权限及异常路径，再切换对应 Vue 数据源。回归需检查断网无 Mock 回退、跨账号隔离和前序模块联动，按模块保留证据与学习文档。

## 第二十阶段 · 2026-12-21

本机 JDK 21、Maven Wrapper 3.9.16、Spring Boot 4.2.0、MyBatis-Plus 3.5.19、MySQL 8.4 专用 studyflow_test。运行前须核对本地私有配置及基础类别。集成测试仅清理本轮随机账号、关联数据及本轮临时类别。

- server/ 下 ./mvnw clean verify 通过 7 项。TaskProgressTest 核验 1/300、299/300、删除末项保留进度、跨年和闰日，另含健康及登录限频测试。
- ./mvnw -Dtest=TaskIT,AuthenticationIT test 通过 11 项，其中 6 项认证回归、5 项任务集成，失败、错误、跳过均为 0。参见 [TaskIT](../server/src/test/java/cn/studyflow/TaskIT.java)。覆盖清单及标签增删改、重复名称、历史和备注、自动进度、完成与恢复、永久删除及级联、日期、分页、搜索、停用类别保留与禁止新关联、跨账号拒绝、管理员资源拒绝。无效子项导致同事务标签写入回滚，同版本并发写入仅一个成功。
- web/ 下 pnpm typecheck、pnpm build 和对本次变更源码执行 pnpm exec eslint 通过。构建提示浏览器兼容性数据较旧，本轮未升级依赖。
- 临时 Playwright 脚本驱动 Chrome，1440 × 784，HTTPS 8859 代理到 18020。实际注册、登录、建立清单及标签、快捷新增、手动 35%、新增两个子项、勾选一项、刷新后读取 50% 和子项、编辑名称及分类、日历创建、完成、已完成页恢复、今日视图、搜索、删除、恢复、永久删除和刷新检查。真实接口返回成功。临时账号及关联数据按随机用户名和邮箱定向清理。
- 截图见 [清单和标签](ui/task-integration/collections.png)、[子项及历史](ui/task-integration/steps.png)、[学习日历](ui/task-integration/calendar.png)、[已完成](ui/task-integration/completed.png)、[搜索](ui/task-integration/search.png)、[垃圾桶](ui/task-integration/trash.png)。未执行 Figma 像素差分、生产部署或大数据量压测。
- 双标签页补测通过。首次脚本使用 browser.newPage 无法共享上下文，改用 browser.newContext 创建两个同源页面。第二页先保存，第一页旧草稿连续两次提交均返回 409，刷新后仍显示第二页保存的名称。

## 第二十一阶段 · 2026-12-21

- 本机 JDK 21、MySQL 8.4 回环专用库 studyflow_test。server 下 `./mvnw clean verify` 基础测试 7 项通过。另行执行 `./mvnw -Dtest=TaskIT,AuthenticationIT test`，真实 HTTP 集成测试 12 项通过，均无失败或跳过。后者包含认证和个人任务回归。
- TaskIT.collaboration 使用两名随机学习者和两个组，验证创建、角色互换、无效码、并发加入仅一次成功、候选人、批量失败回滚、跨组隔离、普通成员管理被拒、禁止向非成员分配、未完成禁止移除、成员版本缺失及过期、移除和重新加入。验证单人分配、手动进度、切换子项、完成恢复、历史、个人与组评论隔离、只读及停用组限制。仅清理本轮创建的测试数据。
- web 下 pnpm typecheck、改动文件 pnpm exec eslint、pnpm build 通过。Playwright Chrome 1440 × 784，两个独立上下文注册登录，组长建组、成员凭码加入、分配当天带子项任务、成员从分配给我完成子项并留言、刷新后查看任务和日历，组长刷新后验证 100% 和只读评论，移除后通过搜索添加原成员，个人任务评论刷新后仍存在。首轮发现已分配任务误显示未分类，修正并复测组名。
- 截图：[分配给我](ui/group-integration/assigned.png)、[成员反馈](ui/group-integration/feedback.png)、[日历](ui/group-integration/calendar.png)、[组长只读](ui/group-integration/readonly.png)、[重新添加成员](ui/group-integration/members.png)。测试未覆盖所有并发排列、生产环境或像素级设计比对。

## 2026-12-21 · 第 22 阶段

使用 JDK 21、本机 studyflow_test、临时头像目录、随机临时账号及定向清理。服务使用 18022，Vue 经 HTTPS 8859 代理访问。未使用生产数据。

- server 执行 ./mvnw clean verify 通过 7 项。另执行 ./mvnw -Dtest=TaskIT,AuthenticationIT test 通过 17 项，无跳过。最初连续创建测试账号触发 429，改为每个 TaskIT 用例独立应用上下文，保留实际限频和断言。
- TaskIT.settings、avatarUpload 覆盖本人资料、改密、伪图片、超过 4096 像素及 5 MiB、缩放、替换和鉴权。management 覆盖分页、组合查询、自停用及自降级拦截、登录资格、组长转让、成员保留、组长访问后台被拒及类别维护。
- notices 核对重复阅读、不同身份、编辑保留记录及下线不可读。statistics 核对空数据、清单、近 7/30 日、重做、删除恢复、用户隔离及平台汇总。另回归认证、个人任务、并发写入与协作。
- web 执行 pnpm typecheck、pnpm build 和变更源码 pnpm exec eslint，通过。Browserslist 数据过期警告保留，未升级依赖。
- Chrome / Playwright，1440 × 784。临时脚本实际操作资料、头像刷新与改密重登，管理端账号状态、小组与类别，发布编辑、学习者阅读刷新及下线，个人空统计与完成任务、组长访问后台跳转 403、概览与全站四项数值对照。刷新中断图片响应曾引发二次 JSON 转换，已单独处理响应流不可用异常，复测设置流程通过。
- [个人设置](ui/integration22/settings.png) · [用户](ui/integration22/users.png) · [小组](ui/integration22/groups.png) · [类别](ui/integration22/categories.png) · [公告](ui/integration22/announcement.png) · [个人统计](ui/integration22/statistics.png) · [概览](ui/integration22/overview.png) · [全站统计](ui/integration22/platform.png)
- 截图用于真实接口回读检查，未重新完成 Figma 逐像素对比。未做生产部署、全站压测或文件系统断电恢复测试。
- 最终构建另跑双账号协作浏览器回归，创建与加入、分配、进度、评论、日历、移除与重新加入、个人任务评论通过。

## 第 23 阶段 · 系统联调

2026-12-22 的命令、环境、测试方式、异常、范围和截图见[系统验收报告](SYSTEM_ACCEPTANCE.md)。新增 TaskIT.categoryAndAccountContinuity，重跑时仅可连接授权的本机 studyflow_test。

登录提示回归（2026-12-22）：./mvnw verify 7 项、AuthenticationIT 与 TaskIT 19 项通过。独立 studyflow_test 临时账号经 Chrome 验证，停用后错误密码仍提示检查凭据，正确密码提示联系管理员。前端 ESLint（登录页）、typecheck、build 通过。

<a id="focus24"></a>
## 2026-12-23 · 专注计时与学士帽

- 本机 MySQL 8.4.13 两个授权库执行 04-focus.sql 前均为 14 表。新增三表后核对主键、外键、检查约束与唯一约束。仅在 studyflow_test 使用随机账号，结束后确认临时浏览器账号及测试专注记录为零。
- server 中首次沙箱内 Mockito 无法附加 JVM，允许本机执行后重跑 `./mvnw clean verify` 7 项通过，`./mvnw -Dtest=TaskIT,AuthenticationIT test` 21 项通过，无跳过。TaskIT 的 focus 和 competingFocusStarts 使用 TestClock 验证跨年、授权、版本冲突、并发开始及结算、余时、暂停和历史尺寸。单独执行 `./mvnw '-Dtest=TaskIT#focus+competingFocusStarts' test` 需要先迁移专用测试库。
- web 中 pnpm typecheck、pnpm build、变更文件 ESLint 和专注页面 Stylelint 通过。Swagger UI 离线展开 75 项响应。对 64 个种子在 300、760、1304、1920px 下重复计算，落点一致且最新奖励保留。
- Chrome / Playwright，1440 × 784，HTTPS 8854 代理到 18024。真实注册登录、三种时长、短时倒计时、切换日历、刷新、双标签页暂停与继续、确认结束、到时自动完成、动画运行、12 顶刷新位置一致、独立浏览器上下文重新登录均已验证。仅测试脚本对本轮专用账号的新运行段回拨起点以覆盖长时场景，奖励仍由后端结算。没有实等 90 分钟或长时间休眠，也没有逐页重跑历史视觉验收。
- [待开始](ui/focus/sf24-61.png) · [运行](ui/focus/sf24-62.png) · [暂停](ui/focus/sf24-63.png) · [完成](ui/focus/sf24-64.png) · [累计](ui/focus/sf24-65.png)。实测容器高 360px。头像、时长、数量、姿态基于实际用户与测试轨迹，和画板示例不同。
- 最后一轮在独立浏览器上下文拦截一次状态请求，验证“重新加载”可恢复真实接口，再延迟一次状态查询 550ms，验证校准中的开始点击能在响应后执行。回归后测试账号和专注会话计数均为 0，代理健康检查返回 UP。

<a id="focus-island"></a>

## 2026-12-23 · 全局专注浮岛

- 本地 Chrome + Playwright，真实 API 和 studyflow_test 临时账号。1440 × 784 截图对照 67–70 画板，[运行](ui/focus/sf24-67.png)、[暂停](ui/focus/sf24-68.png)、[展开](ui/focus/sf24-69.png)。任务为空，倒计时为实际动态值。首轮状态点未显示，改用 SVG URL 后复查通过。
- 实测收起 x=635、展开 x=598，宽高分别为 170 × 34、244 × 104，顶部均为 24px。跨日历、今天、专注页，暂停刷新保持余时，继续、外部点击、Esc、间隔 35ms 连点 9 次、返回专注、提前结束、退出重登均通过。1024 × 690 下验证减少动态效果及居中。新建任务弹窗打开时顶部命中遮罩。
- 仅对临时账号在专用库回拨运行会话时间。50 分钟会话超过 25 分钟后提前结束，第二次 25 分钟会话到时浮岛消失，返回专注页及刷新后累计均为 2 顶。测试结束定向清理。未实际等待完整时长，未用管理员账号复测后台隐藏。
- web 下 pnpm typecheck、pnpm build 及变更源码的 Prettier、ESLint、Vue 样式 Stylelint 检查通过。未更改后端，未重跑 Maven。

<a id="hat-drag"></a>

## 2026-12-23 · 学士帽拖动回归

Chrome + Playwright 使用 studyflow_test 临时账号，回拨该用户测试会话时间获取两顶帽子，最后定向清理。1440 × 784 下[抓取](ui/focus/hat-drag.png)后停住松手，帽子中心从 (811, 540) 回落至 (811, 691)。向左甩出后[撞开第二顶](ui/focus/hat-hit.png)，第二顶横坐标约从 258 变为 152。触发 pageshow 重新同步，落点保持不变。1024 × 690 下测试减少动态效果和向右上越界拖动，释放后回落在边界内。离开并返回专注页后仍显示两顶。未做大量帽子密集堆叠的实机压力测试。

web 下 pnpm typecheck、pnpm build、三个改动源文件 ESLint 及 FocusCollection.vue 的 Stylelint 通过。

2026-12-23 自适应布局复测。Playwright 连续改变同一页面的视口高度，690、784、[800](ui/focus/focus-height.png)、1080px 下，收集区实测分别为 270、364、380、660px，底部均留 24px。640、540px 下保留 160px 的内部拖动空间，页面可滚动至底部。

<a id="hat-motion"></a>

## 2026-12-27 · 学士帽互动与庆祝

Playwright 在本机 Chrome 的 1440 × 784 视口中隔离挂载 FocusCollection.vue，使用测试夹具从 5 顶切换至 6 顶。[预览动图](ui/focus/hat-motion.gif)截取组件区域。实测鼠标歪头、轻点弹跳、Enter 触发、7 颗星星生成与移除、按位置错峰起跳、重复同步不再生成星星、减少动态效果下点击不弹跳。首次斜拖穿过帽堆，碰撞后偏离原定落点；改为先向上提起再移到空处，松手时中心 (510, 135)，落地后 (510, 299)。本轮未连接数据库或重新验证奖励结算。

web 下改动范围 ESLint、Stylelint、pnpm typecheck 与 pnpm build 均通过。

<a id="workspace-switch"></a>

## 2026-12-27 · 管理员双端切换

Playwright、Chrome 1440 × 784、Spring Boot 与 studyflow_test 临时账号。管理员登录进入 /admin，打开后台个人设置并刷新、进入用户管理、切到所有任务并刷新、打开学习者个人设置、切回后台、从学习者端访问根路径均通过。普通学习者登录进入 /welcome，无切换入口。直接访问 /admin、/admin/users 和 /admin/settings 均进入 403，返回首页回到 /welcome。两名测试账号及其会话已定向清理。

[后台头像菜单](ui/workspace/admin.png) · [学习者端头像菜单](ui/workspace/learner.png)。web 变更源文件 ESLint、pnpm typecheck 和 pnpm build 通过。未修改服务端代码。

<a id="scrollbar-auto-hide"></a>

## 2026-12-28 · 全局滚动条自动隐藏

Chrome + Playwright 在 1440 × 784 隔离页面加载项目滚动条样式和监听器。验证普通容器滚轮、键盘方向键滚动、嵌套 el-scrollbar 及 el-table。静止悬停隐藏，滚动时使用浅灰或悬停灰，最后一次滚动后 800ms 清除显示状态，容器宽度不变。内层滚动未点亮外层，表格滑块拖动停留 950ms 仍可见，释放后恢复隐藏。未实测 Safari、Firefox 与实体触控板。

web 下变更文件 ESLint、Stylelint、pnpm typecheck 和 pnpm build 通过。

<a id="task-menu-slide"></a>

## 2026-12-28 · 二级任务菜单整栏过渡

Chrome + Playwright 在 1440 × 784 使用 studyflow_test 临时学习者实测“所有”标题左侧按钮。240ms 宽度过渡中外框实测 201px，菜单保持 236px，内容宽度由 1156px 经 1191px 扩至 1392px。重新展开、连续切换六次、减少动态效果时立即切换通过。临时账号已定向清理。web 的 pnpm typecheck、pnpm build 通过，组件 ESLint 和 Stylelint 复查通过。

同日扩展至共用 SecondaryMenuFrame 后，Chrome 1440 × 784 使用 studyflow_test 临时学习者及管理员回归所有任务、今天、搜索、日历、个人统计、小组、个人设置、公告及后台全部七个入口。15 个路由场景均捕获中间宽度，收起后外框宽度为 0 且不可聚焦，菜单内部保持 236px，展开恢复。两端均检查减少动态效果模式。临时账号已清理。变更组件 ESLint、Stylelint、pnpm typecheck、pnpm build 通过。

<a id="member-checkbox"></a>

### 2026-12-29 添加小组成员复选框

本地 Chrome 1440 × 784，Playwright 连选三人并取消勾选一人，选中数由 3 变为 2。截图确认 20 × 20 px 方框内白勾居中且完整。取消关闭，未提交成员变更。截图仅存本地 `server/.env.demo/member-checkbox.png`。在 web 下对 GroupDialog.vue 执行 pnpm exec stylelint 和 pnpm exec eslint，另执行 pnpm typecheck、pnpm build，均通过。
