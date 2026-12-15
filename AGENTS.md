# 学序 StudyFlow 开发规范

本项目为计算机科学与技术毕业设计：《基于 Spring Boot 与 Vue3 的学习任务进度管理系统设计与实现》。

## 技术栈与目录

- web/：Pure Admin Thin 非国际化版、Vue3、TypeScript、Element Plus、Pinia、Vue Router、Axios、ECharts。
- server/：预留 Spring Boot 后端；sql/：数据库脚本；docs/：开发文档。
- 整个项目仅使用根目录 Git 仓库，禁止引入嵌套 .git。
- 使用 web/package.json 要求的 Node.js，优先遵循 web/.nvmrc。安装保留 pnpm-lock.yaml，使用 frozen-lockfile。

## 参考资料

- 仓库：https://github.com/moonkoi-lab/studyflow
- 上游：https://github.com/pure-admin/pure-admin-thin
- 文档：https://pure-admin.cn/pages/introduction/
- Figma V1.1：https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/
- 开发交接：https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=24-472

## 开发约束

- 保留登录、路由、权限、Token 管理和请求封装等基础能力。
- 后续 UI 严格遵循 Figma V1.1，品牌主题色 #2372F7；按用户安排逐画板实现。
- 初始化阶段不修改登录页、默认布局、主题或业务页，不编写 Java 后端或提前实现业务功能。
- 不擅自增加毕业设计无关功能；保留 MIT 许可证和开源作者版权声明。
- 禁止提交数据库密码、真实 Token、密钥或其他敏感信息。前端环境变量不能存放秘密。
- 每阶段说明变更、验证结果和已知问题；提交前检查差异，未经用户要求不推送远程。

## UI 组件库使用规范（长期约束）

全项目统一采用 Element Plus，必须优先使用原生组件，不引入其他 UI 组件库。保留 Pure Admin Thin 基础架构。

| UI 类型    | 必须优先使用          |
| ---------- | --------------------- |
| 按钮       | el-button             |
| 输入框     | el-input              |
| 表单       | el-form、el-form-item |
| 复选框     | el-checkbox           |
| 单选框     | el-radio              |
| 下拉选择框 | el-select             |
| 弹窗       | el-dialog             |
| 数据表格   | el-table              |
| 分页       | el-pagination         |
| 日期选择器 | el-date-picker        |
| 进度条     | el-progress           |
| 标签       | el-tag                |
| 头像       | el-avatar             |
| 菜单       | el-menu               |
| 选项卡     | el-tabs               |
| 消息提示   | ElMessage             |
| 确认弹窗   | ElMessageBox          |

## Figma 还原与实现规范（长期约束）

1. Figma 仅作为视觉设计依据，禁止将交互组件直接导出为 SVG 或图片用于实现，包括作为组件背景。
2. 禁止使用 SVG 绘制按钮、输入框、表单、表格、弹窗等常规交互组件。
3. SVG 仅用于 Logo、图标、插画等非交互视觉资源，优先获取设计原始资源并保留版权。
4. Element Plus 默认样式与设计不一致时，通过 CSS 变量、SCSS、组件属性和局部样式覆盖还原；页面样式不得污染全局。
5. 优先使用 Flex 和 Grid，禁止直接照搬 Figma 绝对坐标布局。
6. 所有表单组件必须有真实的数据绑定、事件处理、校验以及加载、禁用、错误和焦点等交互状态。
7. 保留 Pure Admin Thin 原有登录接口、Token 管理、Store、路由和权限体系，不引入其他 UI 组件库。
8. 保持代码可维护、可复用，不为了视觉还原牺牲组件功能性或键盘可访问性。
9. 按用户指定视口运行并截图，对照设计主动修复差异；仅验证和修改当前授权页面，不擅自修改 Figma。
