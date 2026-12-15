# 学序 StudyFlow

计算机科学与技术专业毕业设计：《基于 Spring Boot 与 Vue3 的学习任务进度管理系统设计与实现》。

## 项目结构
- web/：Pure Admin Thin 非国际化版 Vue3 前端
- server/：预留 Spring Boot 后端
- sql/：预留数据库脚本
- docs/：开发文档
- AGENTS.md：开发约束与参考资料

## 前端开发
上游要求 Node.js ^20.19.0 或 >=22.13.0、pnpm >=9；web/.nvmrc 推荐 v22.20.0。
本机 Node.js v24.19.0 符合要求。建议使用 pnpm 10.11.0，pnpm 12 不再读取上游 package.json 中的部分 pnpm 配置。

```bash
cd web
nvm use # 可选，需要预先安装对应 Node.js
npx --yes pnpm@10.11.0 install --frozen-lockfile
npx --yes pnpm@10.11.0 dev
# 其他验证
npx --yes pnpm@10.11.0 typecheck
npx --yes pnpm@10.11.0 build
```

访问开发服务器终端打印的地址。当前保留上游演示页面及 mock 数据，不代表已连接真实后端。
安装时 prepare 在根仓库注册 web/.husky；钩子进入 web 执行 lint-staged 和 commitlint。
提交信息遵循 Conventional Commits。

## 上游与设计
前端完整引入 [Pure Admin Thin](https://github.com/pure-admin/pure-admin-thin) main 分支，版本 6.2.0，
来源提交 f0ff132561ab684bb78379239adf29f9a38ac7f1。保留原始依赖锁、配置和 [MIT 许可证](web/LICENSE) 及作者声明。
初始化仅适配子目录 Git 钩子，不修改页面或主题。

[官方文档](https://pure-admin.cn/pages/introduction/) ·
[Figma V1.1](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/) ·
[开发交接](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=24-472)

后续按画板逐步开发，品牌色 #2372F7。不得提交真实凭据。
