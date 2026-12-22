# 02 · 从 Vue 登录表单到 Spring Security

本章对应第十九阶段。Vue 已接入真实认证，以下追踪的是本仓库已经通过真实 MySQL 测试的 Java 请求链。先看[接口字段](../../API.md)，再对照[应用源码](../../../server/src/main/java/cn/studyflow/)。

## 1. 注册如何落库

POST /api/v1/register 先经过安全链的 CSRF 检查。UserController.register 用 @RequestBody 把 JSON 转为 AuthModels.Registration，@Valid 触发字段约束。用户名和邮箱去首尾空格，密码保留原值。用户名上限 64，邮箱上限 254，密码至少 8 位。若提交确认值，isConfirmed 要求一致。@JsonAnySetter 拒绝额外字段，客户端不能传角色。

UserService.register 调用 PasswordEncoder.encode，随后固定传 User.Role.LEARNER 给 UserMapper.insert。昵称初值取用户名。写入后根据唯一用户名查询新 ID，响应只返回 Registered。@Transactional 将插入和查询放在同一事务。注册不会自动赋予登录态。

两个浏览器同时注册，即使提前做查询，也可能都看到“可用”。数据库 app_user.username 的唯一索引保证只插入一次。另一笔抛出 DuplicateKeyException，事务回滚，ApiExceptionHandler 将其转换为 409。邮箱不作为唯一键。

## 2. 登录的完整执行过程

1. 客户端 GET /api/v1/csrf，保存响应 Cookie，按返回的 headerName 携带 token。
2. POST /api/v1/login 进入 UserController.login。LoginLimiter 在密码验证之前按来源 IP 限制请求，当前每个自然分钟最多 20 次，成功登录也计数。
3. UserService.authenticate 查询用户名，使用 matches 检查口令。查不到用户仍使用临时编码值执行一次比对。密码错误和账号不存在均返回 401 SESSION_INVALID。只有密码校验通过后才检查停用状态，停用时抛出 DisabledException，由 ApiExceptionHandler 返回 401 ACCOUNT_DISABLED。登录页据此提示联系管理员，避免仅凭用户名获知账号是否停用。
4. UserService.open 在事务中再次锁定账号行并检查状态与口令编码是否变化。把昂贵的密码比对放在事务外，能缩短锁占用时间。
5. 生成随机刷新凭据，写入 auth_session 的是摘要、用户 ID 和绝对截止时间。按唯一摘要读回会话 ID，再签发访问 JWT。会话写入和令牌签发在同一事务，签发异常时不保留孤立的新会话。
6. 控制器把安全资料和访问令牌放入响应，把刷新凭据单独放入 HttpOnly Cookie。Grant 仅在 Java 内部传递，不能直接返回给客户端。

## 3. Spring Security 负责什么

它在 MVC 之前处理请求。身份认证回答“你是谁”，授权回答“你能做什么”。项目用 Spring Security 的 PasswordEncoder、JWT 编解码器、Bearer 资源服务器、CSRF 和授权规则。账号查询、刷新期限、停用及撤销由项目自己的服务处理。前端即使不显示某个菜单，后端也要独立判断每一次请求。

## 4. SecurityFilterChain 怎么读

在 [SecurityConfig.api](../../../server/src/main/java/cn/studyflow/security/SecurityConfig.java) 中按顺序看配置。

- STATELESS 表示不依赖 Servlet HttpSession 保存登录身份。auth_session 是项目用于撤销和刷新的数据库记录，两者可以并存。
- CookieCsrfTokenRepository 保存 CSRF 校验材料。浏览器自动携带 Cookie，因此登录、注册、刷新等写请求还要求提交匹配的请求头。访问令牌用 Bearer 显式提交。没有配置任意来源跨域放行。
- permitAll 只免除列出的路径与方法的登录要求，不等于跳过 CSRF 校验。后台前缀要求 ADMIN，剩余接口默认需要认证。
- jwtAuthenticationConverter 在验签后读取 sub、sid，查当前角色与会话，生成 JwtAuthenticationToken。hasRole("ADMIN") 检查的是 ROLE_ADMIN。
- 过滤器的拒绝处理早于 ControllerAdvice，因此单独配置入口和拒绝处理器，仍使用同一 ApiResponse。

## 5. PasswordEncoder 的实现原理

项目调用 Argon2PasswordEncoder，参数为盐长 16 字节、输出 32 字节、并行度 1、内存 19456 KiB、迭代 2 次。Bouncy Castle 提供实现。每次注册随机生成盐，算法、参数和盐随编码结果保存。登录用 matches(用户输入, 数据库编码值)，不能重新 encode 后直接比较字符串。参数尚需在部署机器上结合并发容量实测。

## 6. 哈希、加密与签名

加密用于授权对象可以解密的内容。口令验证只需要比较，不需要还原口令，因此使用带随机盐且计算成本较高的单向编码。JWT 签名用于验证签发者和内容完整性，不保密。刷新凭据由 SecureRandom 生成 32 字节随机数，服务端使用标准 SHA-256 摘要定位对应记录。这个做法依赖凭据的高随机性，不能替代对人类密码的慢哈希。

## 7. JWT 由什么组成

紧凑 JWT 有三段，分别为头部、声明和签名。AccessTokens.issue 通过 JwsHeader 选定 RS256，通过 JwtClaimsSet 构造声明，再交给 JwtEncoder。sub 是字符串用户 ID，sid 是字符串会话 ID，iss 与 aud 分别限定签发方及使用者，iat 与 exp 是签发和到期时间。令牌中没有密码、邮箱或可直接作为授权依据的角色。

## 8. 验签、有效期、刷新及撤销

[TokenConfig](../../../server/src/main/java/cn/studyflow/security/TokenConfig.java) 从私有路径加载 PKCS#8 RSA 私钥，并从对应参数取得公钥。私钥只用于签发，NimbusJwtDecoder 用固定公钥与 RS256 验签，再检查时间、签发方、受众、正整数身份标识及最长 900 秒寿命。有效 JWT 还要通过数据库中的会话归属、有效期、撤销时间、账号启用状态检查。

刷新时不要附带过期 Bearer。UserService.refresh 先用旧摘要查找会话，锁定用户，再用旧摘要和会话 ID 做条件更新。只有影响一行才能继续。两个标签页同时提交同一刷新凭据时，只有一个成功。七天从首次签发计算，刷新不延长。新 JWT 的期限取十五分钟与会话剩余时间的较小值。

退出写入当前会话 revoked_at 并清除刷新 Cookie。即使用户仍保留旧 JWT，数据库复核也会拒绝。另一设备的会话不受影响。若认证时发现停用，revokeAll 使所有会话失效。open 和 refresh 指定 noRollbackFor=BadCredentialsException，避免因拒绝停用账号而把撤销本身回滚。后续停用或改密写操作还须主动在同一事务撤销会话。

## 9. 如何区分 HTTP 错误

| 状态 | 项目场景 | 客户端处理 |
| --- | --- | --- |
| 400 | 无效邮箱、密码不合规、非法注册字段 | 修改请求 |
| 401 | 错误口令、无令牌、令牌过期或撤销 | 普通请求可尝试刷新一次，失败回登录 |
| 403 | 真实角色权限不足或 CSRF 校验失败 | 检查权限和 CSRF，避免循环刷新 |
| 409 | 用户名冲突 | 更换用户名 |
| 429 | 同一地址尝试过多 | 稍后重试 |

## 10. Controller、Service、Mapper 和 Entity

从 [UserController](../../../server/src/main/java/cn/studyflow/identity/UserController.java) 到 [UserService](../../../server/src/main/java/cn/studyflow/identity/UserService.java)，再到 UserMapper 和 SessionMapper。前者管理 HTTP，服务层管理业务流程与事务，Mapper 用参数绑定执行 SQL。User 是 app_user 的查询实体，SessionMapper.Row 是会话投影，auth_session.user_id 指向 app_user.id。

Java record 声明一组固定字段并生成访问器。例如 user.id() 类似读取 TypeScript 的 user.id。record 默认会生成 toString，所以含凭据的类型覆盖了该方法。@JsonIgnore 是额外保护，真正的响应边界是独立的 Profile、Registered、Session。

## 11. 如何获取当前登录用户

GET /api/v1/me 使用 @AuthenticationPrincipal Jwt jwt，Spring 从完成认证的安全上下文中注入主体。控制器读取 jwt.getSubject()，按此 ID 查库。即使 URL 上附带 userId=0，也不会替换真实身份。UserMapper.byId 不取口令编码，Profile.from 只映射可公开字段。未来查任务仍要另外核验资源归属。

## 12. 平台角色与组内身份

LEARNER 和 ADMIN 来源于 app_user.role。用户可能担任某个组的组长，但不能因此取得 ROLE_ADMIN。后续组内授权需要结合 study_group.leader_id 和 group_member.removed_at 判断具体小组。本阶段没有组管理接口。测试用的 admin/probe 只存在于测试源集，不属于正式 API。

## 13. 与 Vue3 登录及路由守卫的对应

| 前端位置 | 本次接入的职责 |
| --- | --- |
| views/login/Register.vue | 保留确认密码体验，改调真实注册 |
| api/user.ts | 去掉 JSON 刷新令牌必填假设，处理 ISO 日期 |
| store/modules/user.ts | 从响应和 /me 取得资料，停止用演示账号推导角色 |
| utils/auth.ts、utils/http | 访问令牌只留运行期内存，刷新使用 Cookie 与 CSRF，合并并发刷新 |
| router/index.ts | 重载时恢复登录，403 尊重服务端拒绝，退出调用后端 |

在浏览器 Network 面板按请求顺序阅读，避免复制或分享 Cookie、密码和 Authorization。先看登录前的 GET /csrf 和 POST /login，再看路由进入时的 GET /me。刷新网页后 JavaScript 内存清空，Store 根据本地随机标记尝试 POST /refresh-token，只有服务端认可 Cookie 才能取得新的访问令牌。标记本身不能证明身份。

在 web/src/store/modules/user.ts 的 handRefreshToken 中，多个请求等待同一个 Promise。可以把它理解为多个 Vue 组件同时等待同一次数据加载。finally 清除引用，让下一轮刷新正常启动。浏览器锁协调不同标签页，数据库条件更新则保护跨客户端的并发轮换。退出时先调用服务端撤销，再清理本地路由和内存。验证记录见 [TESTING](../../TESTING.md)。

**为什么新用户没有示例任务？** 真实账号的字符串 ID 加 real: 前缀后才进入开发期任务索引。演示账号和真实账号即使重名也不会命中同一个任务集合。后续任务接口应从认证上下文取得用户 ID，不接受这个临时索引作为授权依据。

## 14. 核心代码逐步调试

在本机专用测试环境查看 [AuthenticationIT](../../../server/src/test/java/cn/studyflow/AuthenticationIT.java)。先跟进 rotatesOnceAndRevokesOnlyCurrentSession，然后观察 concurrentRefreshKeepsAbsoluteDeadline。推荐断点依次设在 authenticate、open、grant、currentRole、refresh、SessionMapper.rotate 调用处、logout。观察用户 ID、影响行数、截止时间与状态码即可。不要把 Token、密码、摘要或私钥复制到控制台和答辩截图。

## 15. 阅读顺序

1. AuthModels.java、User.java，理解请求、实体、VO 的区别。
2. UserController.java、UserService.java，跟踪请求与事务。
3. UserMapper.java、SessionMapper.java，对照数据字典中的唯一索引与会话外键。
4. AccessTokens.java、TokenConfig.java、SecurityConfig.java，先读签发，再读认证和授权。
5. LoginLimiter.java、LocalAdminBootstrap.java、AuthenticationIT.java，检查异常和边界。

## 16. 答辩问题及参考答案

**为什么 JWT 还要查数据库？** 签名说明它由可信私钥签发，但无法说明用户刚刚是否被停用。会话复核支持及时撤销，代价是受保护请求多了数据库访问。

**并发注册如何保证只有一个成功？** 数据库唯一索引负责最终约束，服务把重复键异常转为 409。两次请求先后顺序不影响最终只有一个账号。

**为什么不把管理员角色永久写进 JWT？** 在有效期内角色可能被撤销。本项目用当前数据库角色构建授权对象，旧令牌不会保留旧权限。

**为什么刷新令牌要轮换？** 成功消费后旧摘要失效，重复提交不会再次签发。客户端应避免多个标签页独立刷新。

**如何验证没有借用前端权限？** 集成测试绕过 Vue，直接向真实 Spring Boot 随机端口发送 HTTP 请求，在 MySQL 中改变测试账号角色，再用同一个令牌比较 403 和 200，最后只清理该测试身份的数据。
