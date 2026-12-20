# 01 · 工程初始化与 MySQL 搭建

目标是读懂应用如何启动，以及浏览器访问 GET /api/v1/health 时为什么能知道数据库是否可用。本阶段只提供基础设施和只读健康检查，前端仍用 Mock。启动命令见[根 README](../../../README.md)。

## 1. 工程结构

[server](../../../server/) 是独立 Maven 工程。src/main/java/cn/studyflow 是 Java 根包，common 保存统一响应，exception 负责异常处理，health 包含控制器和 mapper。src/main/resources 放运行配置。src/test 是测试代码和测试配置，target 是 Maven 生成目录。根目录 [sql](../../../sql/) 独立管理初始化，不跟随应用重启执行。

## 2. 从 main 到第一个 HTTP 请求

1. JVM 调用 [StudyFlowApplication.main](../../../server/src/main/java/cn/studyflow/StudyFlowApplication.java)。String[] args 可以类比 Node 的命令行参数，不要在这里传密码。
2. SpringApplication.run 读取配置、建立应用上下文并扫描根包。容器创建控制器时发现构造函数需要 HealthMapper，注入 MyBatis 创建的代理。private final 表示该引用只能在初始化时赋值。
3. 内嵌 Tomcat 开始监听本机端口。日志出现 Started 只能证明服务启动，连接池按需建连，首次查询仍可能失败。
4. 请求进入 HealthController.health，调用 mapper.ping()。返回 1 时 ApiResponse.ok 包装结果并序列化。访问数据失败时异常交给 ApiExceptionHandler，HTTP 503 和 requestId 便于定位问题。

## 3. pom.xml 管什么

[pom.xml](../../../server/pom.xml) 用 groupId、artifactId、version 标识工程。父 POM 统一依赖版本，java.version 控制编译目标。Spring MVC Starter 带来 Web 与日志能力，Validation 负责参数约束，MyBatis-Plus 使用 Boot 4 专用 Starter，MySQL 驱动的 runtime 表示运行时需要，test 范围的依赖不打入正式 JAR。Boot Maven 插件重新打包后可用 java -jar 运行。0.0.1-SNAPSHOT 表示开发构建。

## 4. Maven 和 Wrapper

Maven 负责构建，mvnw 负责取得项目指定的 Maven 并调用它。版本由 [Wrapper 配置](../../../server/.mvn/wrapper/maven-wrapper.properties)固定，首次运行需要网络和本机 JDK。clean 清理 target，verify 会经过编译、测试和打包。可用 ./mvnw dependency:tree 追踪某个间接依赖为何出现。

## 5. 配置从哪里来

[application.yml](../../../server/src/main/resources/application.yml) 设置应用名、数据源、连接池、日志和监听地址。默认 local，读取 [application-local.yml](../../../server/src/main/resources/application-local.yml) 指定的工作目录下 .env.local。文件采用 Java Properties 格式，环境变量也可提供 DB_USERNAME 和 DB_PASSWORD。不要将该文件复制到 resources。测试类用 @ActiveProfiles("test") 读取测试资源里的 application-test.yml，端口 0 表示由系统分配端口。

## 6. MySQL 连接原理

JDBC 是 Java 的数据库访问接口。Connector/J 将调用转换为 MySQL 协议，HikariCP 管理可复用的连接。连接 URL 明确选择本机 studyflow_test，utf8mb4 支持完整 Unicode。连接会话统一 UTC，避免事件时间因机器时区不同而偏移。业务截止日是本地日历日期，不能简单当作 UTC 零点。

[HealthMapper](../../../server/src/main/java/cn/studyflow/health/mapper/HealthMapper.java) 用 SELECT 1 验证 SQL 往返，不读取用户资料。这不能证明所有表存在、外键正确或账号具备写权限，因此另有结构验证。

## 7. MyBatis-Plus 的作用

Java 接口可以只声明方法签名。MyBatis 通过 @Mapper 生成实现代理，@Select 指定查询，返回值映射为 int。本阶段使用 Starter 集成和 MyBatis 注解，未创建业务 Entity 或使用 BaseMapper 的增删改查。配置已启用下划线到驼峰的自动映射。

## 8. Controller、Service、Mapper、Entity

Controller 接收 HTTP 请求并组织响应。Service 负责业务约束、权限和多步事务。Mapper 负责查询与写入。Entity 表达持久化对象。当前只有一条只读常量查询，控制器可直接调用 Mapper，不需要空的 Service、Entity 或 DTO。真实业务接入时由 Service 在事务中组织关联写入。本阶段没有多表事务、身份认证或业务授权，不能据此推断用户数据已受保护。

## 9. 注解、泛型和异常

- @SpringBootApplication 启用自动配置和组件扫描。@RestController 将方法返回值写到响应体，@GetMapping 指定 GET 路径。
- ApiResponse<T> 使用 Java record 生成构造方法和访问器。T 类似 TypeScript 泛型，成功分支传入状态对象，失败分支使用 Void。Map.of 创建不可修改的映射。
- @RestControllerAdvice 集中捕获控制器异常，@ExceptionHandler 按异常类型选择方法。失败日志记录错误码、异常类型和 requestId，不返回底层错误原文。
- [HealthTest](../../../server/src/test/java/cn/studyflow/HealthTest.java) 用 @SpringBootTest 加载上下文、@MockitoBean 替换 Mapper，MockMvc 模拟请求。测试专用端点通过 @Valid 与 @NotBlank 拦截空白输入，不进入正式应用。测试中模拟的成功需要与真实 JDBC 验证分开看。

## 10. 初始化数据库

先读[数据字典](../../DATABASE.md)，再看 [01-init.sql](../../../sql/01-init.sql)。脚本要求库名不存在，先建父表，再建外键依赖表。例如用户和小组先于成员表，任务先于子项。成员联合唯一键防止重复加入，标签关联表用联合主键避免重复标记。CHECK 约束负责单行范围，跨表权限需要后续服务端复核。MySQL DDL 会隐式提交，失败不能靠一个 ROLLBACK 恢复全部对象。

本机已执行过一次，日常启动无需再建库。只读 [02-verify.sql](../../../sql/02-verify.sql) 可核对元数据。未写预置账号或业务种子。详细步骤见[部署说明](../../DEPLOYMENT.md)。

## 11. 与 Vue 工程对照

| Vue / TypeScript | 当前 Java 工程 | 理解重点 |
| --- | --- | --- |
| main.ts | StudyFlowApplication.main | 创建应用上下文 |
| package.json 和包管理器 | pom.xml 和 Maven Wrapper | 项目依赖与构建工具分别管理 |
| .env.local | Spring 配置导入 | 浏览器变量不保密，数据库凭据只能留在服务端 |
| TypeScript 泛型响应 | ApiResponse<T> | Java 实例会在服务端序列化成 JSON |
| 前端 API 封装 | HealthController | 前者发请求，后者接请求 |
| Axios 错误拦截 | ApiExceptionHandler | 服务端先生成安全错误响应，客户端再决定展示方式 |

## 12. 答辩自测

**为什么前端不能直接连接 MySQL？** 浏览器中的凭据无法保密，也无法保证每次访问都经过可信的权限校验。

**为什么接口要返回 503？** 进程可能正常但数据库不可用。503 让调用方能区分依赖故障和正常响应，详细异常留在受控排查流程。

**为什么不让每次启动都建表？** 启动与结构变更的授权范围不同，自动执行 DDL 会增加误操作风险。当前显式初始化，应用关闭自动 SQL 初始化。

**四个测试通过能证明数据库搭好了吗？** 测试使用 Mapper 替身。还须启动真实 JAR 检查健康接口，并查询 information_schema 对照字典。

## 13. 建议阅读顺序

先读启动类和配置，再读 [HealthController](../../../server/src/main/java/cn/studyflow/health/HealthController.java) → HealthMapper → [ApiResponse](../../../server/src/main/java/cn/studyflow/common/ApiResponse.java) → [ApiExceptionHandler](../../../server/src/main/java/cn/studyflow/exception/ApiExceptionHandler.java) → HealthTest。最后对照两份 SQL，尝试解释为何同一用户可以加入多个组，却不能重复加入同一组。
