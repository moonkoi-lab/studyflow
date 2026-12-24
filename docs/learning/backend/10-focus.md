# 10 · 个人专注计时与学士帽

## 从点击 50 分钟读起

建议先打开 `web/src/views/focus/index.vue`，看按钮如何调用 `web/src/store/modules/focus.ts` 的 submit。点击一次便提交目标分钟数和一个随机请求编号。前端不传“已经专注了多久”。`web/src/api/focus.ts` 复用 modules.ts 的 api 和已有 Axios 客户端，写请求先取 CSRF，拦截器负责 Bearer 认证。

接着读 `server/src/main/java/cn/studyflow/focus/`，按以下顺序跟踪断点。

1. **FocusController.java** 的 start。Spring Security 已验签及复查会话，`@AuthenticationPrincipal` 把已验证的 JWT 注入方法。getSubject 是当前用户 ID。TaskInput.only 限制请求字段，避免客户端夹带奖励数、用户 ID。控制器使用项目已有的 Map 输入方式，响应则通过 ApiResponse 包装 Snapshot。
2. **FocusService.java** 的 start、settle、transition、snapshot。先锁用户，再结算旧会话，随后决定能否新建。相同用户的相同 requestId 重试返回当前快照。重复点击产生不同编号时，已有活动会话会得到 409。
3. **FocusMapper.java** 的 lock、latest、segment、issue 和 today。MyBatis 用 `@Mapper` 生成代理，`#{uid}` 作为绑定参数。先看 [三表字典](../../DATABASE.md)，再对照查询里的用户条件。Row 对应数据库投影，Session 是传给浏览器的视图，避免输出内部请求键。
4. **FocusClock.java** 和 `server/src/test/java/cn/studyflow/focus/TestClock.java`。线上只有系统时间。TaskIT 显式导入测试时钟，用 @Primary 让专注服务在测试上下文优先使用它，不改变 JWT 的时间来源。

## 一次跨午夜的会话

假设在上海时间 23:50 开始，次日 00:15 暂停。第一段 25 分钟封口，累计一顶帽子，今天只算 15 分钟。暂停到 00:30 再继续，00:55 就到 50 分钟目标，今日应为 40 分钟，两顶都升为 120px。

- 运行时有效时间等于已封口毫秒加上当前时刻减 changedMs，结果限制在目标以内。暂停或终态只读已封口时长。暂停时间由经过时间减去有效时间得出。
- 今天的每段贡献是运行区间和上海当天区间的交集。SQL 使用 LEAST 取较早结束点，GREATEST 取较晚起点。还在运行的最后一段单独计算，避免算两次。
- 关闭页面后没有常驻后台定时任务。下次专注请求调用 settle，按真实截止点写入结束时间。即使十分钟后才访问，超出部分也不会多计。数据库中原始状态可能在下一次请求前仍为 RUNNING。

## 并发、事务与奖励

`@Transactional` 让会话转换、片段写入和发奖共同提交。若中途抛出 TaskError 这样的运行时异常，事务回滚。只锁“当前会话”有漏洞，首次创建时还没有行可锁。所以对 app_user 按主键 SELECT FOR UPDATE，再读最新会话。不同用户各锁各自的行。数据库还用唯一生成列限制每人最多一条活动会话。

浏览器带 If-Match 表达“我是在这个版本上操作”。例如另一页已经暂停再继续，原标签页的旧版本就不能再次暂停。版本校验解决过期意图，行锁解决同时写入，两者用途不同。所有小组身份和平台角色都不扩展个人会话访问范围。

Java 中两个正整数相除舍弃小数，`value / UNIT` 相当于 TypeScript 的 `Math.floor(value / 1500000)`。settle 从已发数量加一开始补齐，数据库用会话和序号联合唯一兜底。达标时间等于当前段起点加上序号对应的总时长，再减之前已完成的时长。75 分钟有三顶中号，90 分钟才升为大号。余下 15 分钟仍进入今日统计，下一次从零计奖。

## 浏览器展示与联调

Java record 类似 TypeScript 的只读数据对象，编译器生成构造器和同名访问方法。比如 `r.minutes()` 对应前端 `session.minutes`。前端只在服务端快照基础上用 performance.now() 估算显示时间。200 毫秒的回调负责刷新画面，阈值、切回前台、跨标签页通知和定期校准都会重新请求。只有后端返回的新奖励可以触发动画。

FocusCollection.vue 通过 ResizeObserver 获取绘制区域。pile.ts 以持久化种子决定角度和落点候选，用圆形碰撞近似透明玩偶。两圆心距离等于半径之和时相切，已知水平间距就能求垂直高度。Web Animations API 按重力轨迹和衰减反弹播放新奖励，已有奖励直接定位。容器宽度变动会重新排布，同一宽度、同一批种子可复现。只取最新 64 顶，放不下时优先保留最新收获，数据库总数不受影响。

## 自测与答辩

按 [接口说明](../../API.md) 查看专注路径，按 [验证记录](../../TESTING.md#focus24) 运行专用库测试。可在浏览器 Network 观察一次 start、pause、resume，检查版本递增和暂停期间 elapsedMs 不变。调试时不复制真实 Token 或 Cookie 到文档。

- **为什么不在前端每秒减一？** 浏览器可能冻结后台页面，回调次数不代表实际时间。服务端时间差还能防止客户端自行提交奖励。
- **为什么要保留片段？** 只保存总时长无法判断跨午夜暂停了多久，也就不能可靠计算今天的有效时长。
- **两个标签页同时完成会发两次吗？** 按用户行锁串行结算，第二个请求看到终态直接返回。奖励序号另有数据库唯一约束。TaskIT.focus 对此做了并发验证。
- **没有持久化像素坐标为何能刷新复现？** 同一批记录按固定顺序使用同一种子计算，位置可适应屏幕。改变容器宽度会重新排布。

## 跨页计时为什么不会重复发奖

从 `web/src/layout/components/primary-navigation/Workspace.vue` 开始读。工作区挂载调用一次 connect，专注页和 FocusIsland.vue 都读取同一个 Pinia Store。切换路由只更换展示组件。退出工作区时释放定时器、跨标签页通道、监听器和会话快照。

在 `store/modules/focus.ts` 中，服务端返回的 elapsedMs 是起点。tick 通过 performance.now() 与收到快照时的差值估算经过时间，暂停时增量为零。可见页面每 15 秒校准，重新可见时再次请求。到时提交 complete，写入前等待查询并复查会话 ID 和版本，最终以服务端结算为准。GSAP 只观察展开状态，播放动画、刷新或切换页面不会调用 start。可在浏览器 Network 对照[回归记录](../../TESTING.md#focus-island)检查。
