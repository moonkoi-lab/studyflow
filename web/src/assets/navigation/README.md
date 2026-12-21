# 一级导航原始资源

来源：用户提供的 [StudyFlow Figma](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=1-61)，2026-12-16 通过 Figma MCP 获取并下载。没有重绘、编辑 SVG 路径或使用整页截图实现界面。

| 文件                                                            | 设计层 / 来源                                                                      |
| --------------------------------------------------------------- | ---------------------------------------------------------------------------------- |
| tasks.svg、tasks-active.svg                                     | finished；默认态 1:3494，选中态 1:67                                               |
| calendar.svg、calendar-active.svg                               | calendar；默认态 1:70，选中态 1:2181                                               |
| groups.svg、groups-active.svg                                   | user；默认态 1:78，选中态 1:3170                                                   |
| statistics.svg、statistics-active.svg                           | analysis；默认态 1:84，选中态 1:2362                                               |
| search.svg、search-active.svg                                   | search；默认态 1:87，选中态 1:1309                                                 |
| announcements.svg、announcements-active.svg                     | bell；默认态 1:94，选中态 1:3346                                                   |
| refresh.svg                                                     | refresh；1:91                                                                      |
| admin.svg                                                       | grid；1:3508。原稿为选中蓝色；非选中状态用同一原 SVG 遮罩与 CSS 默认色，不改动资源 |
| [演示头像](../../../../docs/design-assets/studyflow-avatar.jpg) | Avatar；1:64 / 13:975 原始图片，仅作文档资料，应用头像由认证接口读取               |

SVG 原始画布均为 21×21；通过普通图片元素或图标遮罩在 Element Plus 菜单内展示。头像显示为 34×34、圆形裁剪。SVG 仅代表图标，不包含菜单点击区域、按钮背景、Tooltip 或下拉菜单。

调用入口：[配置](../../layout/components/primary-navigation/navigation.ts)、[导航组件](../../layout/components/primary-navigation/index.vue)。后续按指定画板更新资源；保留上游 [MIT 许可证](../../../LICENSE)，不将图标来源或模板功能描述成自主原创。
