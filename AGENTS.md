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
