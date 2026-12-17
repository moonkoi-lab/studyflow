# 二级任务菜单

原稿为 Figma 1:61 / 1:98，补读 1:2011。宽236px、背景#F5F6FB、行高36px、图标17px、间距7px、选中#E1E7FC。数量、清单颜色、折叠与管理入口是用户明确授权补充的待验收设计，不声称为原稿已有状态。

组件：`web/src/components/TaskMenu/index.vue` 接收 data/active，发出 select/action；MenuItems.vue 复用菜单行；types.ts 定义展示数据。Mock 集中在 `web/src/mocks/taskMenu.ts`，Workspace 负责注入与路由适配，组件不导入 Mock。用户资料继续使用已有 Store 和登录 Mock。

选中保存在 /welcome?task=…，不新增后端接口。清单和标签管理仍为消息提示。任务列表已接入共用 Store 并动态统计数量，右侧详情与列表共用同一任务数据。清单/标签可独立折叠；过滤器为空态。

原始 SVG 在 web/src/assets/task-menu，来自上述画板的 folder、calendar、sunrise、user、finished、delete 图层，未重绘。字体使用 Noto Sans SC 名称及系统回退，未新增完整字体资源，字形仍可能与 Figma 有差异。

[当前截图](task-menu-six-shortcuts.png) 已按画板 1:61 移除「摘要」，保留独立个人统计入口。[初版截图](task-menu-1440x784.png) 仅供历史追溯。当前为补充交互版，无法与原稿空状态进行整栏相同像素比较；仅比较基础尺寸、配色与图标，补充样式等待用户验收。

验证：Node 22.20.0 下 tsc --noEmit、vue-tsc --noEmit --skipLibCheck、vite build 通过；ESLint、Stylelint 通过。Playwright/Chrome 验证236px宽度、各菜单选中、查询参数刷新恢复、清单折叠、新建占位提示、无页面异常。后续需验收补充样式，正式增删改及真实接口均未实现。
