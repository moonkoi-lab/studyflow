# 运行与部署准备

更新：2026-12-22。全部业务模块已在本机通过同源代理接入，生产包已本地预览。未验证生产部署。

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
| Vite proxy / Axios | 同源 /api/v1 转发至 STUDYFLOW_API_TARGET，默认 http://127.0.0.1:8080 | 部署时需独立配置 HTTPS 反向代理，证书见根 README |
| 生产 Mock | 已移除 Fake Server 插件与模拟路由 | 发布前验证同源 /api/v1 及未登录拒绝响应 |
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

## 第十九阶段 · 本地密钥和管理员引导

在 server 目录执行 ./generate-local-key.sh 生成 PKCS#8 格式的 3072 位 RSA 私钥，已存在则拒绝覆盖。默认 .keys/access.pem，目录和文件由 Git 忽略。STUDYFLOW_JWT_KEY 可指定外部 file: 路径，私钥权限应为 600。测试配置使用临时密钥，不复制真实私钥。生产应单独托管和规划轮换。浏览器须通过同源 HTTPS 访问以发送 Secure Cookie。当前 HTTP 仅本机调试，未放宽 Cookie 设置。

**仅在另行授权后**，可将 SF_ADMIN_USERNAME、SF_ADMIN_EMAIL、SF_ADMIN_PASSWORD 填入 server/.env.local，使用独立强密码。先在 server 执行 ./mvnw clean verify，再执行以下本机命令：

```bash
java -jar target/studyflow-server-0.0.1-SNAPSHOT.jar --spring.profiles.active=local,bootstrap-admin
```

LocalAdminBootstrap 只在两个配置同时激活时执行，先校验再插入 ADMIN，用户名已存在则失败，不提升同名账号。成功后停止进程、从私有文件移除三个引导值并按常规方式重启。不要把密码放进命令行。此次未执行长期管理员初始化。

## 头像文件

STUDYFLOW_AVATAR_DIR 默认指向运行账号的 ~/.studyflow/avatars。使用仓库和静态站点之外的持久目录，仅应用账号可读写，挂载时禁用执行，禁止静态代理直接暴露。备份与恢复时配套保存 app_user.avatar_key 和文件。单文件最多 5 MiB，multipart 请求上限 6 MiB。进程异常退出后可对照数据库核查孤立文件，确认无引用再处理。
