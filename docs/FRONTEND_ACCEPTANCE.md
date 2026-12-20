# 学序前端验收报告

2026-12-20，基线 0216a25 加本轮工作区修复。阶段状态见 [TASKS](../TASKS.md)。本轮证据来自前端 Mock，不代表学校整体验收或真实服务端权限已通过。

## 16.1 范围与学校要求

按[任务书和开题报告](PROJECT_CONTEXT.md)及[需求追踪表](REQUIREMENTS.md)核对。15 项均有前端实现。下表列出本轮实际抽测，不能由此推定每种交互均通过。

| 需求 | 实现及本轮验证 |
| --- | --- |
| F-01 | 登录、注册、退出、停用、角色变更、未知路由、越权与刷新失败处理。注册、权限和刷新脚本通过。 |
| F-02 | 快捷创建、日历表单创建、详情打开、Store 编辑、删除、恢复和永久删除通过。 |
| F-03 | 子项新增、改名、切换及删除通过。 |
| F-04 | 手动进度、同值去重、自动计算、完成时间、恢复和移除末项保留进度通过。 |
| F-05 | 清单与标签建立关联、删除后解除关联及回收至收集箱通过。 |
| F-06 | 今日、明日、未来七日、收集箱、已完成、垃圾桶路由巡检。六条件组合、单条件不匹配与重置通过函数断言。 |
| F-07 | 创建、加入、成员管理、跨组身份与无权路由检查通过。 |
| F-08 | 分配、本人反馈、恢复、组内其他成员直接写入拒绝通过。 |
| F-09 | 同一任务分别以 leader、common 登录。前者为组长且非负责人，无输入框，写入无效。后者负责该任务，可评论。 |
| F-10 | 日历完成任务后个人统计从 1/6 更新为 2/6，趋势跨年、七日及三十日切换通过。 |
| F-11 | 新增、编辑、停用、停用登录拒绝、管理员授予撤销及自身保护通过。 |
| F-12 | 后台小组维护、状态及 Store 联动、普通账号路由限制通过。 |
| F-13 | 类别维护、启停、历史关联和关联校验见维护脚本，已通过。 |
| F-14 | 发布、下线、编辑、权限撤销、空态、失效、阅读去重及隔离通过。 |
| F-15 | 概览与全站统计、状态合计、任务增删、无有效小组及非管理员拒绝通过。零任务注入检查执行后，脚本末尾的模拟身份跳转未通过。 |

另测日历跨年翻月、返回今天、指定日期创建后进入所有任务、闰日计算，以及个人设置的校验、头像预览、取消和跨页昵称同步。前端范围外的可行性分析、详细设计、E-R 图、持久化、真实联调、部署测试和论文答辩材料不能用本报告替代。

## 16.2 缺陷与处置

| 级别 | 问题及处理 | 复测 |
| --- | --- | --- |
| P0 | 停用后部分 Store 操作仍可调用。收紧任务集合、任务与清单写入、组内可见关系、成员候选与分配、个人资料和公告读取。 | 停用后创建、编辑、清单、子项、评论与完成操作无效，恢复账号后原任务不变。未逐个注入所有服务方法。 |
| P1 | 失效清单 ID 可写入任务。保存前校验当前账号的清单。 | 删除清单后旧草稿被拒绝，原任务回收至收集箱。 |
| P1 | 公告编辑只能回显。按用户确认的 DEC-P08 补齐保存。 | UI 编辑后原 ID、发布时间和已读状态不变，另记更新时间。已下线编辑不重发，空白和撤权写入拒绝。 |
| P2 | 两条旧回归脚本与现行权限前提不符。 | 保留原失败及独立复测结果，见下节。 |
| P3 | 未检索到 navigation-placeholder 的静态业务引用。 | 暂保留，未删除历史组件。 |

## 16.3 执行证据与限制

macOS，Node 22.20.0，pnpm 10.33.0，Vite 开发服务，Playwright 驱动本地 Chrome。脚本来自本机历史验收和临时复测，未加入依赖或项目测试命令。部分场景固定浏览器日期以覆盖跨年。刷新重置内存数据。

- 在 web 执行 pnpm typecheck、pnpm build 均通过。执行 pnpm exec eslint --max-warnings 0 "{src,mock,build}/**/*.{vue,js,ts,tsx}" 和 pnpm exec stylelint "**/*.{html,vue,css,scss}" 均通过，改动源码的 Prettier --check 通过。使用非写入检查，未执行带 --fix 的全量改写。package.json 无 test 脚本。开发服务提示浏览器兼容数据较旧，未升级依赖。
- 1440 × 784、默认缩放截图。主要路由巡检时监听控制台警告、错误和页面异常，未记录异常。切至 1024、1280、1920 宽度未检测到文档级横向溢出。未排除内部滚动区截断。代码检查确认统计图卸载释放实例和观察器、日期定时器随作用域清理、头像使用 FileReader。未做长期内存剖析。
- reg12 与公告失效单测在旧开发服务超时，独立新启 Vite 后仅改端口重跑均通过。未确认旧服务超时根因。
- s7 等待组长评论框超时。当前 Lesson 35 课后练习指派给 common，按 F-09 只允许负责人写入。用两个真实 Mock 登录流程独立断言 UI 和 Store，结果见截图。旧脚本后续步骤未据此计为通过。
- reg15 两次在最后一步期望 403，却回到登录页。脚本只改 Pinia 用户名，仍持有 admin 登录资料，触发路由一致性检查。正常登录 common、leader 后直接访问后台均到 403。保留同一账号撤销其角色再调用编辑也到 403。未放宽守卫或修改旧断言。
- 仍需人工复核未逐帧比对的页面、所有菜单定位、全部输入错误态、快速连点及长文本组合。未做正式压力测试或全面秘密扫描。检查注册验证材料和日志调用，未发现直接输出明文密码或 Token 的匹配项。业务数据、角色及阅读记录在浏览器中可被改变。构建仍启用生产 Mock，禁止直接作为真实服务部署。
- 待确认正式认证与会话策略、用户和资源唯一标识、公告受众及阅读持久化、删除保留期限、并发一致性和统计时区。详见 [DECISIONS](DECISIONS.md)。服务端应重新鉴权、按归属限制查询并原子更新进度和历史。Mock 类型不充当数据库及 API 契约。

## 设计与截图索引

通过 Figma MCP 读取顶层目录和 46、58 规则。对照 16、17、24、34、35 原图抽查网格、卡片、图表、表格和弹窗。日历与统计使用动态值，公告截图使用编辑后内容。34 原稿为发布态，本轮编辑态两行正文使弹窗略高。其余链接仅标识对应页面或交互，未做全量像素差分。历史截图见 [TESTING](TESTING.md)。

| Figma 画板 | 本轮证据 |
| --- | --- |
| [01 / 登录](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4801) | 目录核对，未单独截图比对 |
| [02 / 所有任务 · 空状态](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-61) | [未选详情，有任务](ui/acceptance/welcome.png) |
| [03 / 所有任务 · 任务详情](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-164) | 目录核对，未单独截图比对 |
| [04 / 今日学习](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-335) | [实际页面](ui/acceptance/welcome-task-today.png) |
| [05 / 明日计划](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-479) | 目录核对，未单独截图比对 |
| [06 / 最近七天](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-608) | 目录核对，未单独截图比对 |
| [07 / 分配给我](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-767) | 目录核对，未单独截图比对 |
| [08 / 收集箱](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-896) | 目录核对，未单独截图比对 |
| [09 / 已完成](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1025) | 目录核对，未单独截图比对 |
| [10 / 垃圾桶](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1154) | 目录核对，未单独截图比对 |
| [11 / 搜索与筛选](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1283) | [实际页面](ui/acceptance/search.png) |
| [12 / 新建学习任务 · 弹窗](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1448) | [实际页面](ui/acceptance/create.png) |
| [13 / 编辑学习任务 · 弹窗](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1637) | 目录核对，未单独截图比对 |
| [14 / 更新学习进度 · 弹窗](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1826) | 目录核对，未单独截图比对 |
| [15 / 标签与学习清单](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2011) | 目录核对，未单独截图比对 |
| [16 / 学习日历](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2172) | [实际页面](ui/acceptance/calendar.png) |
| [17 / 个人学习统计](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2339) | [实际页面](ui/acceptance/statistics.png) |
| [18 / 我的小组](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2473) | [实际页面](ui/acceptance/groups.png) |
| [19 / 小组详情 · 组长](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2564) | 目录核对，未单独截图比对 |
| [20 / 小组详情 · 普通成员](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2708) | 目录核对，未单独截图比对 |
| [21 / 小组成员管理](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2852) | 目录核对，未单独截图比对 |
| [22 / 小组任务分配 · 弹窗](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2993) | 目录核对，未单独截图比对 |
| [23 / 小组任务 · 进度反馈与评论](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3153) | [负责人评论](ui/acceptance/common.png) |
| [24 / 系统公告 · 学习者](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3313) | [实际页面](ui/acceptance/announcements.png) |
| [25 / 个人设置](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3411) | [实际页面](ui/acceptance/settings.png) |
| [26 / 管理后台 · 系统概览](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3488) | [实际页面](ui/acceptance/admin.png) |
| [27 / 管理后台 · 用户管理](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3608) | [实际页面](ui/acceptance/admin-users.png) |
| [28 / 管理后台 · 新增编辑用户](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3758) | 目录核对，未单独截图比对 |
| [29 / 管理后台 · 小组管理](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3924) | [实际页面](ui/acceptance/admin-groups.png) |
| [30 / 管理后台 · 编辑小组](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4042) | 目录核对，未单独截图比对 |
| [31 / 管理后台 · 任务类别](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4176) | [实际页面](ui/acceptance/admin-categories.png) |
| [32 / 管理后台 · 新增编辑类别](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4300) | 目录核对，未单独截图比对 |
| [33 / 管理后台 · 公告管理](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4438) | [实际页面](ui/acceptance/admin-announcements.png) |
| [34 / 管理后台 · 发布公告](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4550) | [共用编辑态](ui/acceptance/edit.png) |
| [35 / 管理后台 · 数据统计](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4676) | [实际页面](ui/acceptance/admin-statistics.png) |
| [36 / Element Plus 本地组件 · 开发映射](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2) | 组件规范参考 |
| [37 / 用户注册](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-200) | 目录核对，未单独截图比对 |
| [38 / 创建小组 · 弹窗](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-230) | 目录核对，未单独截图比对 |
| [39 / 加入小组 · 弹窗](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-343) | 目录核对，未单独截图比对 |
| [40 / 添加小组成员 · 弹窗](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-452) | 目录核对，未单独截图比对 |
| [41 / 小组任务 · 只读详情](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-623) | [组长查看他人任务](ui/acceptance/leader.png) |
| [42 / 头像下拉菜单](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-793) | 目录核对，未单独截图比对 |
| [43 / 403 · 无权限](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-986) | 目录核对，未单独截图比对 |
| [44 / 删除任务 · 确认弹窗](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-1005) | 目录核对，未单独截图比对 |
| [45 / 任务详情 · 评论状态](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=24-273) | [日历详情容器](ui/acceptance/detail.png) |
| [46 / Codex 开发交接 · V1.1](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=24-472) | 读取交接与规则 |
| [47 / 所有任务 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-371) | 目录核对，未单独截图比对 |
| [48 / 今日学习 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-593) | 目录核对，未单独截图比对 |
| [49 / 明日计划 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-768) | 目录核对，未单独截图比对 |
| [50 / 最近七天 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-928) | 目录核对，未单独截图比对 |
| [51 / 分配给我 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1118) | 目录核对，未单独截图比对 |
| [52 / 收集箱 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1259) | 目录核对，未单独截图比对 |
| [53 / 已完成 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1419) | 目录核对，未单独截图比对 |
| [54 / 垃圾桶 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1565) | 目录核对，未单独截图比对 |
| [55 / 搜索与筛选 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1707) | 目录核对，未单独截图比对 |
| [56 / 小组详情 · 组长 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1911) | 目录核对，未单独截图比对 |
| [57 / 小组详情 · 普通成员 · 操作菜单 · 展开](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-2070) | 目录核对，未单独截图比对 |
| [58 / 任务操作菜单 · 组件与开发规则](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-291) | 读取交接与规则 |
| [59 / 更换头像 · 选择图片](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=81-720) | 目录核对，未单独截图比对 |
| [60 / 更换头像 · 图片预览](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=81-898) | 目录核对，未单独截图比对 |
