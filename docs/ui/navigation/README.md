# 一级导航实现与验收

日期：2026-12-16；基线：98ea482 上的未提交工作区。任务状态见 [TASKS T-03a](../../../TASKS.md)。本次仅覆盖主界面最左侧一级导航；右侧是占位内容，不是任务页面或整个主界面的视觉验收。

## 设计与实现

原稿：[1:61](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-61)，补读管理员导航、头像菜单及其他选中状态。参数与设计缺口见 [DESIGN](../../DESIGN.md)。

| 文件                                                                                                                                           | 职责                                                                                                                        |
| ---------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| [index.vue](../../../web/src/layout/components/primary-navigation/index.vue)                                                                   | 可复用一级导航；el-menu、el-menu-item、el-tooltip、el-avatar、el-dropdown、el-button；数据通过 props 输入、动作通过事件发出 |
| [navigation.ts](../../../web/src/layout/components/primary-navigation/navigation.ts)                                                           | TypeScript 菜单数据、顺序、图标、页面路径、roles；账号入口配置和权限过滤函数                                                |
| [Workspace.vue](../../../web/src/layout/components/primary-navigation/Workspace.vue)                                                           | 现有 Pinia 用户资料、Vue Router 当前路由、导航事件与登出的适配层                                                            |
| [Layout](../../../web/src/layout/index.vue)、[home.ts](../../../web/src/router/modules/home.ts)、[router.d.ts](../../../web/types/router.d.ts) | 通过 meta.primaryNavigation 启用外壳，配置生成静态路由，其余模板布局保留                                                    |
| [router/index.ts](../../../web/src/router/index.ts)                                                                                            | 拒绝角色访问后立即 return，跳转已有静态 /access-denied，避免重复 next                                                       |
| [占位页](../../../web/src/views/navigation-placeholder/index.vue)                                                                              | 所有尚未开发入口共用，仅显示名称和“页面待开发”                                                                              |
| [Mock 登录](../../../web/mock/login.ts)                                                                                                        | 演示头像、用户资料、普通学习者 / 组长 / 管理员身份                                                                          |
| [资源说明](../../../web/src/assets/navigation/README.md)                                                                                       | Figma 原始 SVG 图标及本地演示头像来源                                                                                       |

组件的导航事件交给现有 Router，选中状态来自 route.meta.activePath / route.path；浏览器前进、后退和刷新可恢复当前入口。头像菜单复用现有 Store.logOut()。没有新增后端 API、认证 Store 或第三方项目依赖。

## 查看与模拟数据

服务启动方法见根 README，默认访问 http://127.0.0.1:8848/#/login。登录页未改动。

| Mock 用户名                              | 一级导航行为                                                             |
| ---------------------------------------- | ------------------------------------------------------------------------ |
| common（或除以下两个名称外的非空用户名） | 普通学习者，不展示管理后台                                               |
| leader                                   | 组长演示身份，与学习者共享一级入口；头像菜单显示“小组组长”，无系统管理权 |
| admin                                    | 增加管理后台入口，位于小组协作之后、个人统计之前                         |

当前 Mock 仍接受任意非空密码，不是真实认证；组长演示标记不代表最终角色存储或服务端授权。不要在此输入真实账号秘密。真实资料接入时替换现有用户 Store 的数据来源，无需更换组件。

## 截图与验证

- [普通学习者 1440×784](navigation-common-1440x784.png)
- [组长 1440×784](navigation-leader-1440x784.png)
- [管理员 1440×784](navigation-admin-1440x784.png) / [管理入口选中](navigation-admin-active-1440x784.png)
- [Hover 与 Tooltip](navigation-hover-1440x784.png)
- [头像菜单](navigation-account-1440x784.png)
- [Figma 原稿](figma-reference.png) / [局部对比](navigation-comparison.png)：左为原稿、中为实机、右为差异，比较范围仅左侧 48×784。

机器检查详情见 [verification.json](verification.json)，可复跑脚本为 [verify.cjs](verify.cjs)。实际通过 17 组浏览器检查，无 pageerror 或 HTTP 4xx/5xx：菜单/路由/选中、Hover/Tooltip、Enter/Space、前进后退、刷新、头像入口、三类身份、越权页面拒绝和退出。另检查 1024×768、1280×720、1920×1080 均无横向溢出，导航保持 48px，底部入口随高度适配。

环境：前端服务及构建使用 Node.js 22.20.0、pnpm 10.11.0；临时浏览器脚本由宿主 Node.js 24.19.0 执行，使用 Playwright 1.66.0、Google Chrome 159.0.8154.59、设备缩放 1。首轮发现菜单默认缩进造成图标挤压、Enter 未触发跳转，已修复后重跑通过。403 返回首页测试改为点击真实按钮，等待页面初始化完成，未把测试竞态当作业务修复。

最终 `pnpm typecheck`、`pnpm build`、变更代码的 ESLint / Stylelint / Prettier 均通过；9 份受影响 Markdown 的 79 个本地链接及 14 个 SVG 资源尺寸检查通过。构建只出现已有浏览器兼容数据库过期提示，未升级依赖。

局部比较 threshold=0.1 时有 211 / 37632 像素差异（约 0.56%），集中在图标与头像边缘；尺寸、位置、背景与原始资源已核对，不宣称逐像素完全一致。头像弹层遵循下方用户确认的间距调整。

## 复跑方式

先启动前端，再在仓库根目录执行以下命令。浏览器工具仅安装在临时目录，不改项目 package.json 或锁文件。脚本使用本机 Google Chrome，并覆盖本目录验收图片和 JSON。

```bash
npm install --prefix /tmp/studyflow-navigation-review --no-audit --no-fund playwright@1.66.0 pngjs@7.0.0 pixelmatch@8.0.0
NODE_PATH=/tmp/studyflow-navigation-review/node_modules node docs/ui/navigation/verify.cjs
# 可通过 STUDYFLOW_URL 指定另一个本地服务地址
cd web
nvm use
npx --yes pnpm@10.11.0 typecheck
npx --yes pnpm@10.11.0 build
```

## 范围与待验收事项

- 仅一级导航已实现；二级菜单、任务/小组/统计/公告/设置/资料等业务均未开发。
- 头像按当前 Figma 位于顶部；底部 refresh 按图层名称实现页面刷新，不声称已有数据同步服务。
- Figma 未提供 Hover 变体，白色 12% 透明高亮及键盘焦点为补充交互，待验收。
- 头像菜单的 5px 附加间隔及自适应高度为用户在 2026-12-16 明确要求保留的调整，与原稿固定高度不完全相同。
- 角色只实现前端展示和路由拦截；组内权限、服务端授权、密码校验及接口契约仍待后续阶段。
- 未改登录页、二级任务菜单、其他业务页、Java、依赖及 Figma；上述验证完成时未提交或推送，后续用户已授权提交和推送。提交不等同于业务验收。
