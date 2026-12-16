# 学序 StudyFlow 开发规范

本项目为计算机科学与技术毕业设计：《基于 Spring Boot 与 Vue3 的学习任务进度管理系统设计与实现》。目标是完成可运行、可测试、可维护、可用于论文与答辩的学习任务进度管理系统。

## 1. 项目结构与技术栈

- `web/`：Pure Admin Thin 官方非国际化版、Vue3、TypeScript、Element Plus、Pinia、Vue Router、Axios、ECharts；沿用现有 SCSS / Tailwind CSS 工程配置。
- `server/`：Java、Spring Boot、MySQL 后端工程，按用户安排初始化。Spring Security、JWT、MyBatis-Plus 为拟采用方案，具体版本在后端设计阶段确认。
- `sql/`：数据库初始化与迁移脚本；`docs/`：需求、数据库设计、API、测试与部署文档。
- 全项目统一使用根目录 Git 仓库，禁止引入嵌套 `.git`。
- Node.js 版本同时满足 `web/package.json` 的 engines 与 `web/.nvmrc`；如有冲突先说明。使用 pnpm，保留 `pnpm-lock.yaml`，优先执行 `pnpm install --frozen-lockfile`；不得无故升级依赖、替换包管理器或重新初始化工程。

## 2. 参考资料与需求依据

- 项目仓库：https://github.com/moonkoi-lab/studyflow
- 前端上游：https://github.com/pure-admin/pure-admin-thin
- Pure Admin 官方文档：https://pure-admin.cn/pages/introduction/
- Figma V1.1：https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/
- Figma 开发交接：https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=24-472
- 登录页：https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4801

任务书和开题报告为业务需求依据；Figma 为视觉及交互设计依据；已确认的技术设计文档为数据与接口契约依据。用户最新明确的任务要求优先于过时的阶段说明。发现需求冲突或必要资料不可读取时，说明问题，不得假称已读取或擅自决定重大业务规则。

## 3. 开发范围与工作方式

- 用户已确认前端先行：当前只实现 Vue3 页面、交互和业务流程，业务数据集中 Mock。前端全部验收后，再确认并开发 Spring Boot、MySQL，最后进行真实接口联调。Mock 展示类型不是正式接口或数据库契约。

- 按用户指定的页面或模块逐步开发。先读取相关源码、配置、现有公共组件和指定设计稿，再实施最小必要改动。
- 基础工程已初始化；不重复初始化，不提前开发未授权页面、后端或无关功能，不擅自重构整个框架。
- 保留 Pure Admin Thin 的登录、路由、权限、Token 管理及请求封装能力；允许为实际业务、安全和缺陷修复进行必要适配，并说明影响。
- 优先复用现有代码，不重复创建请求客户端、全局 Store、路由体系或样式系统。重大架构调整、依赖变更、公共接口变更须先说明影响并取得用户确认。
- 不擅自修改 Figma 设计稿，不引入与毕业设计无关的功能。

## 4. UI 组件库使用规范（长期约束）

统一采用 Element Plus。若已有对应组件，必须优先使用其原生组件或基于其封装的现有组件。不得引入其他通用 UI 组件库。

| UI 类型                | 优先使用                                     |
| ---------------------- | -------------------------------------------- |
| 按钮                   | `el-button`                                  |
| 输入框、密码、多行文本 | `el-input`                                   |
| 表单                   | `el-form`、`el-form-item`                    |
| 复选框、单选框         | `el-checkbox`、`el-radio`                    |
| 下拉选择框             | `el-select`、`el-option`                     |
| 弹窗、抽屉             | `el-dialog`、`el-drawer`                     |
| 数据表格、分页         | `el-table`、`el-pagination`                  |
| 日期选择器、日历       | `el-date-picker`、`el-calendar`              |
| 进度条、标签、头像     | `el-progress`、`el-tag`、`el-avatar`         |
| 菜单、选项卡           | `el-menu`、`el-tabs`                         |
| 下拉菜单、提示气泡     | `el-dropdown`、`el-tooltip`、`el-popover`    |
| 消息、确认弹窗         | `ElMessage`、`ElMessageBox`                  |
| 加载、空状态           | `v-loading`、`el-empty`（按 Figma 定制内容） |
| 统计图表               | ECharts                                      |

- 禁止将按钮、输入框、表单、表格、弹窗等交互组件导出或绘制成 SVG、Canvas、图片，或用无语义的 `div` 模拟。禁止把整个页面截图作为背景或主体实现。
- SVG 可用于 Logo、图标、插画及正常组件中的图标；不禁止 Element Plus 或 ECharts 自身的 SVG / Canvas 渲染机制。
- 自定义布局、任务列表、详情面板等业务组件可以使用语义化 HTML、Flex、Grid 与 Element Plus 组合实现。
- 组件必须具有真实事件、数据绑定和必要的键盘交互；表单需支持校验、提交、加载、禁用、错误与焦点等状态。不得仅实现视觉外壳。
- 通过 CSS 变量、组件属性、SCSS 与必要的局部样式覆盖还原 Figma，不修改 `node_modules` 源码。

## 5. Figma UI 还原与设计规范

- 每次先通过已连接的 Figma 插件/MCP 读取用户指定画板的设计数据、原始截图和必要资源。无法获取时说明限制，不得凭空猜测或声称已完成像素级还原。
- 目标为 Pixel Perfect（像素级还原），严格遵循设计稿布局、字体、字号、字重、颜色、边框、圆角、间距与阴影；不以默认后台模板外观代替设计稿。
- 优先获取原始 Logo、图标与插画资源，保证来源合法；将资源放入合适的 `web/src/assets/` 或静态资源目录，避免重复资源及依赖不稳定的外链。
- 页面采用 Flex、Grid 等响应式布局，不照搬 Figma 整页绝对坐标。对覆盖层、弹窗定位、图标等确有必要的情况可使用绝对定位。
- 页面应兼容常见桌面窗口尺寸，避免无意的横向溢出；不在未确认需求时扩展移动端或深色模式。

| 设计属性             | V1.1 基准           |
| -------------------- | ------------------- |
| 主色                 | `#2372F7`           |
| 辅助色               | `#FFB800`           |
| 视觉验收视口         | 1440 × 784 CSS px   |
| 全局导航宽度         | 48px                |
| 导航图标容器         | 34 × 34px，圆角 7px |
| 常规单行输入框、按钮 | 36px 高             |
| 登录注册输入框、按钮 | 40px 高             |
| 弹窗关闭图标         | 16 × 16px           |

以上为基准规范；具体页面以指定 Figma 画板为准。公共主题色、间距等尽量复用项目已有变量或统一维护，不为每个页面重复定义。局部样式不得污染其他页面。

## 6. 前端代码规范

- 使用 Vue3 Composition API、`<script setup lang="ts">` 与 TypeScript；遵守现有项目 ESLint、Prettier 和命名习惯，避免无必要的 `any`、`@ts-ignore` 与关闭类型检查。
- 按现有工程目录职责组织代码：`src/views/` 业务页面、`src/components/` 公共组件、`src/layout/` 布局、`src/router/` 路由、`src/store/` 状态、`src/api/` 接口、`src/utils/` 工具；具体路径以仓库实际结构为准。
- 重复出现且职责明确的 UI/逻辑再提取组件或 composable，不提前进行复杂抽象。保持页面、接口与业务逻辑分离。
- API 统一通过现有 Axios 请求封装调用；不得在页面内直接另建 Axios 实例。接口参数、返回数据及业务状态尽量使用明确类型。
- 不把 Figma 示例任务、用户、进度和统计值写死为正式业务数据；Mock 数据集中管理，明确标识开发用途。
- 未接入真实后端时可沿用现有 Mock，不提前伪造后端已实现的能力。联调时通过环境配置切换真实接口，生产环境不得依赖 Mock。
- 全局错误提示、登录过期与权限异常使用统一处理机制；Token 刷新失败时须结束等待中的请求并合理退出登录，避免请求悬挂或无限重试。
- 优先使用已有代码检查命令，避免未经授权格式化或重写无关文件。

## 7. 后端与业务规则（后端阶段生效）

- 先确认需求、E-R 图、数据库约束、接口契约，再进行 Java 后端实现。技术版本与具体数据库表结构按确认后的 `docs/` 文档为准。
- 建议按 Controller、Service、Mapper、Entity、DTO/VO 等职责组织代码；统一参数校验、异常处理与 API 返回格式，必要业务操作使用事务。
- 三种业务身份为普通学习者、小组组长、系统管理员；组长权限按具体小组成员关系判断，不能因此获得其他小组的管理权限。
- 每个需要认证的接口必须在服务端验证登录身份、角色、资源归属及小组成员关系，前端隐藏菜单不能替代后端权限检查。
- 有子项的任务由后端按已完成子项比例计算进度；无子项任务按已确认规则支持手动记录 0–100%。状态、进度记录、删除恢复、统计口径以开发交接和确认后的业务文档为准。不得仅在前端计算并信任客户端提交结果。
- 数据库保持必要的主键、唯一约束、索引与事务一致性；不得在未获授权时清空数据库、删除真实数据或执行破坏性迁移。
- 密码使用安全单向哈希存储；Token 密钥、数据库凭据等放在服务端环境或安全配置中。不要记录明文密码、完整 Token 或其他敏感信息。
- 具体 API 路径、DTO、成功码等在接口设计阶段统一，按约定适配 Pure Admin Thin，避免前后端各自定义一套规则。

## 8. 验证与交付

- 对修改的前端页面启动本地服务，在具备浏览器工具时用 Playwright 或等效工具截图，与指定 Figma 原稿逐项对比；默认基准为 1440 × 784 CSS px、浏览器缩放 100%。
- 检查实际组件实现而非仅看截图，验证表单输入、校验、提交、键盘操作、加载、错误和禁用状态。根据差异调整并重新验证。
- 在 `web/` 中优先执行现有 `package.json` 定义的 `pnpm typecheck`、`pnpm build` 及与改动相关的 lint/test 命令；若当前环境无法运行，说明原因及未验证项，不声称通过。
- 后端阶段验证正常、异常、越权、数据隔离、进度计算、并发及数据一致性等与当前功能相关的场景。
- 每阶段完成后汇报：修改文件及功能、验证命令与结果、视觉截图（如适用）、已知差异或问题、尚未完成事项。区分实际验证与推断。

## 9. Git、隐私与开源许可

- 开始修改前检查 `git status`，保留用户已有未提交改动；提交前检查 diff，避免夹带无关修改。
- 未经明确授权不得推送远程、强制推送、执行 `git reset --hard`、覆盖用户改动、删除分支或改写历史。Git commit 按用户要求进行，提交信息简洁清晰。
- 不提交 `node_modules`、构建产物、本地 IDE 缓存、运行日志、含真实秘密的环境配置或个人信息。前端环境变量是公开可见的，不可存放秘密。
- 可提供脱敏的配置示例；仓库公开时尤其注意论文原件中的学号、联系方式等个人信息。
- 保留 Pure Admin Thin 的 MIT 许可证及版权声明，并在 README 和论文中如实说明模板来源与自主实现的业务内容。

## 10. 文档索引与按需阅读（长期约束）

每次先读本文件，检查 Git 状态，再读 [TASKS](TASKS.md) 中与本次任务有关的条目和相关源码。首次交接、需求来源不清或学校要求冲突时完整阅读 [PROJECT_CONTEXT](docs/PROJECT_CONTEXT.md)；日常任务只读相关章节，不反复加载全部背景、全部画板或所有技术文档。

| 任务 / 需要了解的内容           | 必读入口                                                           | 仅在涉及该主题时补读                                                   |
| ------------------------------- | ------------------------------------------------------------------ | ---------------------------------------------------------------------- |
| 环境、启动、项目现状            | [README](README.md)、[TASKS](TASKS.md)                             | [DEPLOYMENT](docs/DEPLOYMENT.md)、[初始化历史](docs/initialization.md) |
| 学校必做范围、需求与可行性      | [REQUIREMENTS](docs/REQUIREMENTS.md)                               | PROJECT_CONTEXT 第 3–5 节及学校后续通知                                |
| 阶段安排、范围与依赖            | [PLANS](PLANS.md)、TASKS                                           | [DECISIONS](docs/DECISIONS.md) 中阻塞项                                |
| 指定页面或组件开发              | REQUIREMENTS 对应条目、[DESIGN](docs/DESIGN.md) 对应画板、相关源码 | 当前指定 Figma 数据/截图；登录参考 [既有验收](docs/ui/login/README.md) |
| 公共架构、请求封装、Store、路由 | [ARCHITECTURE](docs/ARCHITECTURE.md)                               | [API](docs/API.md)、[PERMISSIONS](docs/PERMISSIONS.md)                 |
| 后端、数据库、迁移              | ARCHITECTURE、[DATABASE](docs/DATABASE.md)、相关决策               | REQUIREMENTS、API、PERMISSIONS 的对应模块                              |
| API、认证与联调                 | API、PERMISSIONS、相关源码                                         | DATABASE、DECISIONS、TESTING                                           |
| 测试、缺陷、视觉验收            | [TESTING](docs/TESTING.md)、对应需求/契约                          | DESIGN 或 PERMISSIONS 及历史证据                                       |
| 部署、环境与发布                | DEPLOYMENT、TASKS                                                  | [CHANGELOG](CHANGELOG.md)、TESTING、相关决策                           |
| 论文、答辩与溯源                | REQUIREMENTS 的 D-01–D-03、PROJECT_CONTEXT                         | 已确认设计及真实测试/部署证据                                          |

链接是检索入口，不要求每次读完整文件；优先使用标题、需求 ID、任务 ID、决策 ID 定位段落。发生范围扩大、契约变更或上下文不足时再补读，不为了减少 Token 漏读安全、权限或学校硬性约束。

## 11. 文档权威来源与维护（长期约束）

- PROJECT_CONTEXT 保留学校材料与历史讨论的脱敏来源快照，不把后续进度反写成学校原文。动态需求由 REQUIREMENTS 维护，动态设计索引由 DESIGN 维护。
- 状态仅在 TASKS 维护；阶段依赖在 PLANS；架构职责在 ARCHITECTURE；数据契约在 DATABASE；接口契约在 API；权限矩阵在 PERMISSIONS；测试证据在 TESTING；部署说明在 DEPLOYMENT；重要取舍和确认依据在 DECISIONS；正式版本历史在 CHANGELOG。
- README 保留项目入口、真实运行方式和简短现状，不复制整套字段、接口或测试结论。初始化、登录截图等已有证据原位复用，不重复创建同类文档。
- 每次任务结束必须更新 TASKS 和实际受影响的文档；未变化的文档不为刷新日期而重写。需求/字段/API/权限变化先记录来源和确认依据，再同步受影响的测试与实现。
- 所有结论区分“学校要求、既有约定、当前代码事实、待确认方案、实际验证”。无真实 E-R 图/表结构/API 约定时写待确认，不把建议、Mock 或 Figma 示例当定稿。
- 开发状态统一使用待开发、进行中、待验收、已验收、待确认；“已验收”必须附用户确认依据。提交或推送不自动代表业务验收。
- 记录实际检查命令、范围、环境、日期、结果与证据；引用历史结果标明未重跑，不能把未执行测试记为通过。本轮仅文档任务不必重跑业务测试，但应校验本地链接、需求覆盖、交叉引用、Markdown 格式及变更范围。
- 学校必做功能不可因画板缺失、时间安排或模板不支持而静默删除；相关冲突进入 DECISIONS 并交用户确认。书目、实验和性能数据未经核验不得用于论文结论。
- 数据/API/权限重大确认项按模块在实施前询问，不一次索取全部未来决策。保持单一权威来源，通过链接复用，避免复制后长期分叉。
- 文档中的状态、统计和版本应能追溯到代码或证据；模板 6.2.0 不是 StudyFlow 正式发布版本。尚无版本发布时使用“未发布”，不编造版本号。
- 学校原件与个人信息不放入公开文档；如需本地 docs/reference/，先确认忽略规则与已跟踪情况。维护文档不构成提交、推送或修改 Figma 的授权。
