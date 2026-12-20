# 学序 StudyFlow

计算机科学与技术专业毕业设计：《基于 Spring Boot 与 Vue3 的学习任务进度管理系统设计与实现》。面向学生自主学习与小组协作，目标包含任务拆解、进度跟踪、分类查询、协作评论、个人统计及管理端维护。

## 当前状态

截至 2026-12-20，认证、任务、日历、统计、小组、设置、公告和管理后台均可在前端 Mock 环境演示。刷新会重置运行期业务数据。后端工程和本机专用 MySQL 测试库已初始化，目前仅实现健康检查，前端未切换真实 API。见 [TASKS](TASKS.md) 和[前端验收报告](docs/FRONTEND_ACCEPTANCE.md)。

## 技术栈与目录

| 路径                             | 内容                                                                                                                   |
| -------------------------------- | ---------------------------------------------------------------------------------------------------------------------- |
| web/                             | Pure Admin Thin 非国际化版；Vue3、TypeScript、Element Plus、Pinia、Vue Router、Axios、ECharts，沿用 SCSS/Tailwind/Vite |
| server/                          | Java 21、Spring Boot 4.2.0、MyBatis-Plus、Maven Wrapper                                                                     |
| sql/                             | MySQL 8.4 专用测试库初始化和只读结构核验                                                                              |
| docs/                            | 来源、需求、设计、契约准备、验证及部署资料                                                                             |
| AGENTS.md                        | 开发规范、按任务阅读的文档索引及维护规则                                                                               |
| PLANS.md、TASKS.md、CHANGELOG.md | 阶段依赖、实际状态、版本变更                                                                                           |

## 后端本地运行

需要 JDK 21。本机 studyflow_test 已初始化，日常启动不要重复建库。首次在新环境运行请先看[数据库准备](docs/DEPLOYMENT.md)。从项目根目录执行以下命令，首次构建需要访问 Maven Central。

```bash
cd server
./mvnw -v
./mvnw clean verify
java -jar target/studyflow-server-0.0.1-SNAPSHOT.jar
```

在另一个终端执行 `curl -i http://127.0.0.1:8080/api/v1/health`。HTTP 200 且 data.status 为 UP 表示 SQL 探测成功。端口占用时可在启动命令前设置 SERVER_PORT=18080，检查时同步修改端口。按 Ctrl+C 停止。参见[学习文档](docs/learning/backend/01-project-initialization.md)。

## 前端本地运行

使用 web/.nvmrc 指定的 **Node.js 22.20.0**，同时满足 engines（^20.19.0 或 >=22.13.0）。依赖要求 pnpm >=9；现有验证记录使用 **pnpm 10.11.0**，pnpm 12 的配置读取差异及 workspace 占位值见 [运行配置说明](docs/DEPLOYMENT.md)，不要直接升级工具链。

在项目根目录执行：

```bash
cd web
nvm use
# 首次未安装该 Node 版本时，先执行 nvm install，再 nvm use
npx --yes pnpm@10.11.0 install --frozen-lockfile
npx --yes pnpm@10.11.0 dev --host 127.0.0.1
```

nvm 为可选的版本管理工具；不使用它时需自行切换到指定 Node。若已安装 nvm 但终端找不到命令，可先执行 source ~/.nvm/nvm.sh。安装完依赖后，日常只需进入 web、切换 Node 并执行 dev，无需每次重装。

浏览器访问终端输出的本地地址，默认 http://127.0.0.1:8848/#/login。终端保持运行，按 Control+C 停止。修改前端代码通常会自动刷新。前端环境变量会暴露给浏览器，不能存放秘密。

其他检查：

```bash
# 在 web/ 中
npx --yes pnpm@10.11.0 typecheck
npx --yes pnpm@10.11.0 build
```

本轮一级导航的检查结果和历史验证分开记录于 [TESTING](docs/TESTING.md)。导航演示账号及截图见 [导航验收](docs/ui/navigation/README.md)。当前 build 配置仍启用生产 Mock，构建成功不表示可作为真实系统部署。

安装时 prepare 在根仓库配置 web/.husky；提交钩子进入 web 调用已安装的 lint-staged/commitlint。提交说明使用 Conventional Commits，例如 `fix: 修复登录校验`；未经明确授权不提交或推送。

## 文档入口

- [AGENTS：阅读索引与长期规范](AGENTS.md)
- [PROJECT_CONTEXT：学校要求与历史交接来源](docs/PROJECT_CONTEXT.md)
- [REQUIREMENTS：必做需求与验收标准](docs/REQUIREMENTS.md)
- [PLANS：阶段和依赖](PLANS.md) · [TASKS：当前状态](TASKS.md)
- [DESIGN：画板导航与证据](docs/DESIGN.md) · [ARCHITECTURE：当前与目标架构](docs/ARCHITECTURE.md)
- [DATABASE：E-R 图与数据字典](docs/DATABASE.md) · [API：现有 Mock 与接口评审稿](docs/API.md) · [PERMISSIONS：权限边界](docs/PERMISSIONS.md)
- [TESTING：测试与记录](docs/TESTING.md) · [DEPLOYMENT：部署准备](docs/DEPLOYMENT.md)
- [DECISIONS：待确认问题](docs/DECISIONS.md) · [CHANGELOG：变更](CHANGELOG.md)

日常按任务读取，不需要反复加载所有文档。学校必做范围以 REQUIREMENTS 溯源，未确认的数据库和接口不会因文档建立而自动定稿。

## 上游与设计来源

前端来自 [Pure Admin Thin](https://github.com/pure-admin/pure-admin-thin) main，导入版本 6.2.0、来源提交 f0ff132561ab684bb78379239adf29f9a38ac7f1。保留 [MIT 许可证](web/LICENSE)、作者声明及上游说明；模板版本不等于 StudyFlow 产品发布版本。

导入后的登录页、品牌、Husky 与依赖适配以当前代码及 CHANGELOG 为准，锁文件已随已提交依赖改动更新，不能再描述为始终与上游完全一致。上游基础能力与自主实现内容应在论文中如实区分。

[官方文档](https://pure-admin.cn/pages/introduction/) · [Figma V1.1](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/) · [开发交接](https://www.figma.com/design/0LtmrgsFLFNJzPqUkDZQiW/?node-id=24-472)

一级导航已按指定画板及相关状态读取 Figma；具体开发仍按 DESIGN 索引获取当次画板，不擅自修改设计稿。
