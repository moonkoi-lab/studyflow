# Figma 设计索引与实现边界

画板索引从 PROJECT_CONTEXT 第 6.4 节迁入，后续以最新画板、已确认需求和下方核对记录为准。

## 阅读与实现方式

1. 先按 [REQUIREMENTS](REQUIREMENTS.md) 找需求，再按下表找指定画板；只读取本次开发所需画板及组件/交接节点，不抓取整个文件。
2. 实现前必须通过 Figma 插件获取当前属性、截图和必要资源；核对节点是否仍有效、隐藏状态及交互。无法读取则明确阻塞，不猜测。
3. 统一遵循 [AGENTS 的 UI 和视觉规则](../AGENTS.md)：Element Plus 真实组件，SCSS 局部覆盖，Flex/Grid；禁止交互组件图片化。基准参数只在 AGENTS 维护。
4. 每次设计变化记录日期、节点、变化内容、相关代码/截图与验收结论。修改 Figma 须用户另行授权。
5. 登录页复用历史实机截图；一级导航有本轮读取与截图记录。节点存在于索引不等于完整页面或业务已实现。

## 画板导航

文件：[学序 V1.1](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/)。编号沿用历史交接；本表是节点检索入口，开发状态见 TASKS。

| 序号 | 页面或状态          | 节点链接                                                                        |
| ---- | ------------------- | ------------------------------------------------------------------------------- |
| 01   | 登录                | [1:4801](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4801)   |
| 02   | 所有任务空状态      | [1:61](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-61)       |
| 03   | 任务详情            | [1:164](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-164)     |
| 04   | 今日                | [1:335](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-335)     |
| 05   | 明日                | [1:479](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-479)     |
| 06   | 未来7天             | [1:608](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-608)     |
| 07   | 分配给我            | [1:767](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-767)     |
| 08   | 收集箱              | [1:896](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-896)     |
| 09   | 已完成              | [1:1025](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1025)   |
| 10   | 垃圾桶              | [1:1154](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1154)   |
| 11   | 搜索                | [1:1283](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1283)   |
| 12   | 新建任务            | [1:1448](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1448)   |
| 13   | 编辑任务            | [1:1637](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1637)   |
| 14   | 进度更新            | [1:1826](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-1826)   |
| 15   | 标签/清单           | [1:2011](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2011)   |
| 16   | 日历                | [1:2172](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2172)   |
| 17   | 个人统计            | [1:2339](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2339)   |
| 18   | 我的小组            | [1:2473](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2473)   |
| 19   | 组长视图            | [1:2564](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2564)   |
| 20   | 普通成员视图        | [1:2708](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2708)   |
| 21   | 成员管理            | [1:2852](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2852)   |
| 22   | 任务分配弹窗        | [1:2993](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2993)   |
| 23   | 反馈                | [1:3153](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3153)   |
| 24   | 公告                | [1:3313](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3313)   |
| 25   | 设置                | [1:3411](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3411)   |
| 26   | 管理端概览          | [1:3488](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3488)   |
| 27   | 用户管理            | [1:3608](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3608)   |
| 28   | 用户编辑            | [1:3758](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3758)   |
| 29   | 小组管理            | [1:3924](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3924)   |
| 30   | 小组编辑            | [1:4042](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4042)   |
| 31   | 类别维护            | [1:4176](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4176)   |
| 32   | 类别编辑            | [1:4300](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4300)   |
| 33   | 公告管理            | [1:4438](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4438)   |
| 34   | 发布公告            | [1:4550](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4550)   |
| 35   | 管理端数据统计      | [1:4676](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-4676)   |
| 36   | 组件规范            | [1:2](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-2)         |
| 37   | 注册                | [13:200](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-200)   |
| 38   | 创建小组            | [13:230](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-230)   |
| 39   | 加入小组            | [13:343](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-343)   |
| 40   | 添加成员            | [13:452](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-452)   |
| 41   | 小组任务只读        | [13:623](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-623)   |
| 42   | 头像下拉菜单        | [13:793](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-793)   |
| 43   | 403 页面            | [13:986](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-986)   |
| 44   | 删除确认            | [13:1005](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=13-1005) |
| 45   | 任务详情评论状态    | [24:273](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=24-273)   |
| 46   | Codex 开发交接 V1.1 | [24:472](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=24-472)   |
| 47   | 任务操作菜单展开    | [51:371](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-371)   |
| 48   | 今天操作菜单        | [51:593](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-593)   |
| 49   | 明天操作菜单        | [51:768](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-768)   |
| 50   | 最近七天操作菜单    | [51:928](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-928)   |
| 51   | 分配给我操作菜单    | [51:1118](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1118) |
| 52   | 收集箱操作菜单      | [51:1259](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1259) |
| 53   | 已完成操作菜单      | [51:1419](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1419) |
| 54   | 垃圾桶操作菜单      | [51:1565](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1565) |
| 55   | 搜索操作菜单        | [51:1707](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-1707) |
| 58   | 任务操作与权限      | [51:291](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=51-291)   |

## 已有实现及证据

| 范围               | 当前代码/证据                                                                                                       | 边界                                                          |
| ------------------ | ------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------- |
| 登录 01            | [页面](../web/src/views/login/index.vue)、[样式](../web/src/style/login.scss)、[历史验收与截图](ui/login/README.md) | 注册入口跳转 /register，真实认证待开发     |
| Logo 与字体        | [资源来源及许可](../web/src/assets/login/studyflow/README.md)                                                       | 原始 Logo SVG；字体为登录静态文字子集，新增文案需复核字形覆盖 |
| 首页/布局/网站标识 | web/src/views/welcome、web/src/layout、web/public                                                                   | 一级导航使用独立外壳，学习任务显示列表与右侧详情              |
| 错误与权限演示     | web/src/views/error、web/src/views/permission                                                                       | 模板功能，不等于 Figma 43 或业务权限验收                      |

登录的最新历史变化是增加“学习进度管理系统”副标题、调整表单间距；使用已有 [原稿](ui/login/figma-reference.png) 与 [实机截图](ui/login/login-1440x784.png)，不再创建同一组截图文档。本轮未重新进行登录页视觉验收。

## 设计与业务待确认

- F-05 标签分类与 F-13 系统类别不同；清单也不自动等于类别，见 DEC-P04。
- 公告、评论及管理端统计属于学校必做，不能因当前未开发或画板不完整而省略。
- 垃圾桶保留期限、反馈与设置的范围，以及正式注册策略，分别见 DEC-P11 / DEC-P02。
- 历史交接中的下拉箭头、密码可见性、管理端分页仍需在对应开发任务中复核。
- 完成率、趋势、状态分组等必须按确认的数据口径展示。图中示例数字、成员和任务不得作为正式业务默认数据。
- 无画板覆盖的必做流程记录为设计缺口，向用户确认，不自行制作新的 Figma 页面或增加业务规则。

## 一级导航设计核对（2026-12-16）

- 主画板 `1:61`，导航 `1:62`：48px 宽、背景 #2372F7，头像在顶部 (7,6)、34×34；主菜单起点 (7,49)、步长 43px，图标 21×21，菜单圆角 7px。默认图标色 #AFC1FF、选中白底蓝图标。
- 底部区域高 106px、距离底部 6px；刷新和公告按钮间距 7px。在 784px 高视口中起点分别为 y=672、713。
- 补读 `13:973`（头像菜单）、`1:3489`（管理员导航）及日历/小组/统计/搜索/公告画板的一级导航，取得选中状态原始图标。未实现这些画板的业务内容。
- 头像按当前画板放顶部；原用户描述提到的底部头像不据此挪动设计。底部 refresh 图层按刷新处理；历史索引“23 / 反馈”实际是“小组任务 · 进度反馈与评论”，不是这个图标对应的独立页面。
- 导航节点没有 Hover 变体或原型动作；Hover 的白色 12% 透明高亮及键盘焦点轮廓为实现补充，待用户验收。管理员图标仅有蓝色原稿，默认状态用原 SVG 遮罩映射 #AFC1FF，不修改矢量路径。
- 交接 `24:472` 将平台身份与组内身份分开；一级导航不额外发明组长专属系统入口。业务权限与最终接口编码仍以确认后的设计为准。
- 资源来源见 [navigation/README](../web/src/assets/navigation/README.md)，实机与比较范围见 [导航验收](ui/navigation/README.md)。没有修改 Figma。

## 二级任务菜单

按最新版画板 1:61 的共用菜单 1:98 和[已确认需求](REQUIREMENTS.md#范围边界及需求变更)，快捷视图依次为所有、今天、明天、最近7天、分配给我、收集箱。收集箱后直接接分割线，再排列清单、过滤器、标签，不保留「摘要」或空行。个人统计仍由一级导航进入画板 17。用户授权补充的数量、彩色清单、折叠和管理入口保持原样，见[二级菜单记录](ui/task-menu/README.md)。

## 任务列表

2026-12-17 重新读取 02、03、47、44、58。1440 × 784 下中栏宽 656px，内边距 20px，行高 50px，行间距 10px。选中色 #EEF2FF，悬停浅灰底为本次补充。复选框 18px，白色勾 12px。列表只显示进度百分比，进度条显示在右侧详情。空状态使用节点 19:253 导出的原始 168 × 168 SVG，标题和提示由 el-empty 渲染。

行末固定 28px 三点按钮，通过 el-dropdown 点击展开，无右键菜单。弹层锚定按钮右下，空间不足时由组件翻转，Esc 和外侧点击关闭。个人任务菜单宽 190px，删除确认框 480 × 190px。图标按 AGENTS 4.1 使用 Lucide，第三阶段截图中的右侧占位已由第四阶段详情替换。

## 任务详情

2026-12-17 重读 03、02、45、14、41。基准视口的右侧内容宽 451px，左侧分割线 1px，上下内边距 24px，主要间距 12px。标题 23px，进度条 396 × 6px，子项行高至少 28px。悬停或键盘焦点显示编辑与删除，保留 18px 复选框和 12px 勾。Tabs 高 28px，文字 14px，分割线 1px #EAECF1，选中线 2px #2372F7，文字位置固定。评论使用 30px 头像、36px 输入框及 80px 宽的发送按钮。14 仅参考进度规则，41 仅参考只读权限。[运行截图](TESTING.md#第四阶段任务详情)

## 任务弹窗

2026-12-17 重新读取 12、13、14、03、47、58。1440 × 784 视口下新建和编辑默认 520 × 577，进度 520 × 403，均居中。白色面板圆角 10px、内边距 24px，遮罩为 #1F2638 的 24% 不透明度。标题 19px，关闭图标 16px。表单控件高 36px，行间距分别为 10px 和 12px。底部取消按钮 84 × 36，主按钮 96 × 36。超高时表单内部滚动。

12、13 的六行依次为任务名称、任务类别、学习清单、截止日期、标签、任务说明。补充交互待验收。快捷输入框加号打开完整表单，选日期后同排显示时间，任务说明旁展开学习子项，复用 18px 复选框和 12px 白色勾。标签用可移除的多选项，实际日期和说明取自任务。14 的自动模式明确提示勾选子项，手动模式使用带百分号的输入框。三点菜单沿用 58 的权限条件。[运行截图](TESTING.md#第五阶段任务弹窗)

## 任务表格和分类管理

2026-12-17 重新读取 04–11、15、48–55、58。主内容内边距 24px，标题栏 40px，字号 21px，模块间距 16px。搜索框 330 × 36，表头 40px，数据行含间距与分割线为 84px。1440 × 784 下任务列宽依次为 330、224、174、215、165px。进度条 105 × 6px，操作按钮 28px。管理表列宽依次为 320、190、160、220、218px。较窄窗口缩减列宽。图标沿用项目 Lucide 规则，二级菜单保留既有数量、折叠及管理入口。

所有、单个清单和标签继续使用列表与右侧详情。表格点击任务打开通用详情弹窗，标题栏提供完成勾选，行末三点菜单按 58 展示。搜索默认展开组合条件，不套用示例筛选值。收集箱输入关键词后可按 Enter 快捷新增。在分配、已完成和垃圾桶点新建创建个人任务，成功后回到所有。清单或标签标题旁的更多按钮打开 15，加号打开对应表单。以上补充交互待验收。

## 学习日历

新版 1:2172 替代旧版。月控件右对齐，周一开头，星期标题居中。CSS Grid 保留独立周首日。卡片高 96px、圆角与间距 8px，选中内描边 1.5px。任务条高 22px，未完成使用 #E6EEFD 与 #2372F7，已完成使用 #E4F3E8 与 #15803D。每格最多两项，额外数量可点击，底部显示选中日全部任务和新建入口。

## 通用任务详情

对照 03、45、41，沿用 TaskDetail。表格和日历使用居中 600px 的 TaskDetailDialog，内部独立滚动，按权限显示三点操作。正式画板待补。所有任务及当前列表式清单、标签保留右侧面板。

## 个人学习统计

2026-12-18 重读 17（1:2339）及 46（24:472）。复用日历学习空间菜单、TaskBoard 及 ECharts 封装。卡片高 106px，间距 14px。趋势柱形图与清单面板高 292px，清单用 el-progress。底部 164px 状态区用横向堆叠条，完成、进行中、未开始分别为 #22A06B、#2372F7、#C9CED9。图例补充占比，说明文字显示实际统计范围。

## 第九阶段 Figma 18–23、38–41、46、58

/groups 复用 TaskBoard，左栏 236px，组卡 350 × 208。group 参数标识当前组，tab=members 仅供该组组长。GroupDialog 复用 TaskDialog，分配与反馈分别扩展 TaskFormDialog、TaskProgressDialog。只读详情以 560px 紧凑模式复用 TaskDetailDialog 和 TaskDetail，按 DEC-008 去掉发送入口。成员表补充头像，分配提供类别与子项展开入口。组内汇总未限定统计周期，使用“全部任务”说明范围。

## 第十阶段 · 个人设置

画板 25、42、59、60 和交接 46。/settings 复用 StudyMenu 与 TaskBoard，双栏间距 16px，资料头像 72px。头像菜单仅保留个人设置与退出。AvatarDialog 复用 TaskDialog 的 520px 居中弹窗，左侧选择 JPG 或 PNG，右侧 96px 圆形预览，图片有效后允许保存。窄窗口单列排列。

## 第十一阶段 · 系统公告

画板 [24](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-3313) 与交接 46。/announcements 复用 StudyMenu 与 TaskBoard。表头 40px、行高 84px、状态标签 78 × 26px。表下间隔 16px 展示最新公告，详情最小高度 160px、内边距 18px、圆角 8px，允许长文换行增高。无角标和详情弹窗。

## 第十二阶段 · 注册和 403

画板 01、37、43、46。登录、注册和 403 共用 Brand 及现有 Logo。注册卡片 376 × 432，输入和按钮高 40px。沿用 Element Plus 的密码可见性控制。403 复用原页面和 Figma 17:253 的 168 × 168 透明插画，返回首页使用根路由。404 保留原组件。

## 第十三阶段 · 画板 26、27、28、43、46

/admin 使用 StudyMenu、TaskBoard 和共用统计卡片。/admin/users 搜索栏、状态标签及表格复用 Element Plus。按画板示例每页 5 条，单页只显示计数，多页显示分页控件。编辑复用 520px TaskDialog，按 DEC-009 新增时增加两项。组长按关系展示，编辑只提供平台角色。/admin/groups、/admin/categories、/admin/announcements、/admin/statistics 显示未开放提示。

## 第十四阶段 · 画板 29–32、46

2026-12-19 经 Figma MCP 核对五个节点。沿用后台导航和 TaskBoard，查询框分别宽 330、300px，原生表格按五条分页，单页隐藏分页器。TaskDialog 宽 520px，组长与状态为下拉选择。画板未提供管理员详情，按 DEC-010 用只读描述列表补充。见[实际截图](TESTING.md)。

## 第十五阶段 · 画板 33–35

2026-12-19 通过 Figma MCP 读取 33–35、24、46。沿用后台菜单、TaskBoard、TaskDialog 与 StatisticsCards。公告列表每页 5 行，单页隐藏分页。弹窗宽 520px，正文从单行随内容增高。统计卡片下方两栏基准宽 600px、490px，高 320px，组内滚动，分别使用独立 el-progress。截图见[测试记录](TESTING.md)。

## 第十六阶段 · 设计核对

画板 34 的发布与编辑共用 520px 弹窗。编辑态保留原发布状态，提交按钮显示“保存”，正文多行时弹窗自适应增高。画板 36 为组件映射，46、58 为交接及操作规则，56、57 为组内菜单状态，写权限遵循组内关系。见[画板与截图索引](FRONTEND_ACCEPTANCE.md)。

## 专注画板 61–66

[待开始](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=96-765) · [倒计时](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=96-829) · [暂停](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=96-891) · [完成](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=96-953) · [累计收获](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=96-1018) · [开发规则](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=96-746)

日历下方的 Lucide Clock 进入 /focus，无二级栏。基准 1440 × 784，内边距 24，标题行 40，控制区 300，间距 16。按用户后续确认，主按钮、线框按钮与表单输入控件统一使用 9px 圆角，覆盖画板原有的 4px 值。收集区由原稿固定 360px 改为按用户反馈填满剩余高度，底部留 24px，内部拖动区域至少 160px，圆角 12、背景 #F5F8FC、边框 #DFE7F4。原始透明玩偶位于 web/src/assets/focus/cap.png，来自 66 号画板 FocusMascot。两份 Noto Sans SC 本地子集来自 Google Fonts，沿用 [OFL 许可证](../web/src/assets/login/studyflow/OFL.txt)。随机堆叠无需与示意图逐个坐标相同。

<a id="focus-island"></a>

## 专注浮岛 67–70

[67 日历运行中](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=105-805) · [68 今天已暂停](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=105-1012) · [69 快捷操作](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=105-1164) · [70 组件规则](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=105-759)

视口顶部 24px 水平居中，收起 170 × 34、圆角 17px，展开 244 × 104、圆角 22px。运行使用冰蓝渐变，暂停使用灰蓝渐变。状态点取自 Figma，倒计时使用等宽数字。展开显示时长、进度和两个操作。点击药丸切换，外部点击、Esc 或路由变化收起。浮层不占文档流，层级低于模态框。

按用户补充授权使用 GSAP 3.15.1。单条 260ms Timeline 正反播放尺寸、圆角与两层内容的透明度和位移，减少动态效果时直接定位端点。

### 学士帽拖动（用户补充交互）

专注收集区内的奖励可用鼠标抓取。悬停放大至 1.08 倍，抓取放大至 1.15 倍并显示阴影。停住后松开垂直回落，快速释放携带惯性。GSAP Draggable 负责拖动，hatPhysics.ts 按图片宽度的 32% 估算碰撞半径，计算重力、反弹及帽子间的推挤。减少动态效果时直接呈现落点。布局仅在当前页面生效，刷新、容器尺寸或奖励集合变化时按原种子重排。奖励数据与专注计时不受影响。

### 学士帽互动与庆祝

指针靠近 150px 内的帽子时轻微歪头，移开后复位。轻点或聚焦后按 Enter、空格触发一次弹跳。拖拽位移作用于外层，弹跳和歪头作用于内层，互不覆盖。新帽子落地时散出蓝金色星星。专注页收到完成状态变化时，按帽子实际横向位置依次跳起。首次加载、提前结束和相同完成状态的重复同步不触发集体庆祝。系统开启减少动态效果时跳过上述动效。见[组件动图](ui/focus/hat-motion.gif)。

## 管理员双端导航（方案 B）

管理员登录默认进入系统概览，后台一级栏仅保留头像、管理后台和刷新。二级栏展示六项管理功能和个人设置。头像菜单的“切换至学习者端”进入所有任务，学习者端一级栏不再混排管理入口。管理员可通过同一菜单“切换至管理后台”。两端复用个人设置页面，分别使用 /admin/settings 和 /settings 保留当前导航。见[双端截图](TESTING.md#workspace-switch)。
