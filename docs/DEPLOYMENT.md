# 运行与部署准备

更新：2026-12-20。前端使用 Mock，后端仅开放本地健康探测。没有经验证的生产部署方案。

## 本地开发现状

日常安装与启动只在 [根 README](../README.md) 维护，避免多份命令漂移。Node 以 web/.nvmrc 的 22.20.0 为基线并满足 engines；历史验证使用 pnpm 10.11.0，项目尚未以 packageManager 固定版本。

现有配置：

| 配置                       | 当前值/行为                                           | 注意事项                                                     |
| -------------------------- | ----------------------------------------------------- | ------------------------------------------------------------ |
| VITE_PORT                  | .env/.env.development 为 8848                         | 以终端实际地址为准，冲突时检查占用                           |
| server.host                | vite.config.ts 为 0.0.0.0                             | README 用 --host 127.0.0.1 限定本机开发                      |
| VITE_PUBLIC_PATH           | 各模式为 /                                            | 子路径部署需要另行确认和测试                                 |
| VITE_ROUTER_HISTORY        | 各模式为 hash                                         | 不能宣称已配置 history fallback                              |
| VITE_CDN                   | production=false、staging=true                        | 预发布与生产依赖加载有差异，部署前核验目标网络               |
| VITE_COMPRESSION           | production/staging 为 none                            | 不推定服务端已有压缩                                         |
| Vite proxy / Axios baseURL | proxy 为空，封装未设置 baseURL                        | 真实后端地址、反向代理和跨域方案未定                         |
| 生产 Mock                  | build/plugins.ts 中 enableProd=true                   | 当前构建仅可作演示，正式部署前必须关闭并测试                 |
| 构建产物                   | web/dist/                                             | 不提交 Git；本轮未重新生成                                   |
| Dockerfile                 | 模板 Node 20 Alpine 构建、nginx 静态托管、pnpm@latest | 未验证，与本地固定 Node 基线不一致，不能直接视为最终部署文件 |

pnpm-workspace.yaml 的构建许可值仍有占位文本，package.json 也保留旧位置的 pnpm 配置。不要根据文件存在就认定所有 pnpm 版本可用；见 TASKS I-01 / DEC-P12。缺少依赖时先核对 Node/pnpm 与安装日志，再按锁文件安装，不删除锁文件或无故升级。

## 正式部署前必须确认

1. DEC-P01/P09/P12：后端与数据库版本、构建工具、目标主机/容器、域名/TLS、固定工具链。
2. DEC-P02：真实认证、授权与刷新失败退出；关闭 Mock 并验证构建产物不再使用模拟认证。
3. DATABASE：经确认的初始化/迁移脚本、演示数据、备份、恢复和升级策略。
4. API：请求路由、跨域/代理、错误协议、会话策略；所有秘密只在服务端环境或安全配置。
5. 前端资源路径、路由刷新、缓存、CDN 依赖及故障回退；具体 Web 服务配置待目标环境确认。
6. 完成正常/异常/越权/一致性测试，并以最小权限运行服务；日志不得包含密码/完整 Token。
7. 交付从干净环境可复现的启动说明，记录工具版本、构建版本、迁移步骤、健康检查及失败恢复。

不在确认前给出虚构端口、数据库名、管理员默认密码、服务地址或可直接用于生产的配置。

## 论文与答辩交付

准备源码版本、数据库脚本及脱敏示例数据、设计/权限/API 文档、测试记录、部署/恢复说明和演示流程。论文描述应区分上游模板能力与自主业务实现；引用 PROJECT_CONTEXT 中书目之前实际核验来源，不编造测试数据。具体学校提交格式和日期见 DEC-P10。

## 本机后端与专用测试库

本机 127.0.0.1:3306 的 studyflow_test 已初始化。服务从 server 目录运行，启动命令见[根 README](../README.md)。没有全局 Maven 时使用仓库自带的 Apache Wrapper 3.3.4 纯脚本，首次运行需联网。

1. 准备 JDK 21 和运行中的 MySQL 8.4。仅在另行获得授权的全新本机测试环境，从项目根目录执行下方首次初始化命令。将 DB_USER 换成本机授权账号，-p 交互输入密码，禁止把密码写进命令。已有同名库时直接停止，禁止使用 --force、删库或从中间语句盲目重跑。
2. 使用只读核验脚本检查表、约束和索引。没有预置账号、系统种子或业务测试数据。MySQL 的 DDL 会隐式提交，中途失败需人工检查已创建对象。
3. 仅当 server/.env.local 不存在时，运行 `umask 077; cp -n server/.env.example server/.env.local`。填写 DB_USERNAME、DB_PASSWORD，或使用同名环境变量。Properties 文件中反斜线需转义，不使用 shell 引号。已有私有配置不要覆盖。日常运行账号应与建表账号分离并按最小权限配置。本轮没有创建数据库用户或修改授权。
4. 仅监听回环地址。健康探测失败先检查服务状态、工作目录、凭据和目标库授权。连接会话使用 UTC，字符集 utf8mb4。生产环境仍需另行设计安全配置。

```bash
# 仅首次初始化，当前机器已经执行，无需再次运行
mysql --no-defaults --protocol=TCP -h127.0.0.1 -P3306 -u DB_USER -p --default-character-set=utf8mb4 < sql/01-init.sql
# 只读复查
mysql --no-defaults --protocol=TCP -h127.0.0.1 -P3306 -u DB_USER -p --default-character-set=utf8mb4 < sql/02-verify.sql
```
