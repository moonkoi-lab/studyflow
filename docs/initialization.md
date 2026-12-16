# 初始化验证（2026-12-15）

> 历史记录：描述初始化当时的源码与验证，不代表后续版本状态。当前运行方式见 [README](../README.md)，任务及风险见 [TASKS](../TASKS.md)。以下历史条目保留。

- 上游 main：f0ff132561ab684bb78379239adf29f9a38ac7f1，非国际化精简版 6.2.0。
- Node.js 24.19.0 满足 engines；上游 .nvmrc 为 22.20.0。
- 使用 pnpm 10.11.0 安装成功；系统 pnpm 12.6.0 忽略部分上游 pnpm 配置，建议使用 10.11.0。
- 镜像的 @iconify/json 下载缓慢，使用 npm 官方源下载同版本 tarball，通过原锁文件 integrity 校验安装；临时 tarball 路径已从锁文件恢复，提交的锁文件与上游完全一致。
- typecheck（tsc 和 vue-tsc）：通过。
- build：通过。浏览器兼容性数据库过旧提示暂保留，不擅自升级依赖。
- dev：启动成功；GET / 和 /src/main.ts 均返回 200。未进行浏览器交互和完整登录流程验收。
- Husky prepare 已适配根仓库，core.hooksPath 为 web/.husky/_；钩子进入 web 执行。
- 修正上游 .lintstagedrc 中 --write--parser 缺失空格的问题。
- 保留 MIT、作者信息、锁文件及配置；不导入上游 .git。
- 本阶段未实现 Java 后端、业务功能或 Figma 页面，主题色暂未应用。
