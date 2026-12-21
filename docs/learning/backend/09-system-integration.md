# 09 · 从勾选子项到重启后回读

目标是能在浏览器和 Java 断点之间跟踪一次写入，并说明数据归属、事务和界面同步。建议同时打开[验收报告](../../SYSTEM_ACCEPTANCE.md)和[接口契约](../../API.md)。

## 1. 从前端开始

在 [任务 Store](../../../web/src/store/modules/tasks.ts) 找到 commit。传入的 operation 是返回 Promise 的函数，延迟到通过保存状态检查后执行。保存前记住当前账号，等待网络返回后再次比较，避免账号切换后把旧结果选到新页面。saving 防止同一页面快速重复提交，无法防止两个浏览器同时操作。

[任务请求](../../../web/src/api/tasks.ts) 的 write 先获取 CSRF 请求头，再检查会话标识是否改变。更新子项时向 `PATCH /api/v1/tasks/{id}/steps/{stepId}` 发送 done 布尔值，If-Match 使用主任务版本。URL 中两个 ID 只定位数据，不能证明调用者有权限。

[Axios 封装](../../../web/src/utils/http/index.ts) 在受保护请求中附加 Bearer。登录后的访问令牌保存在内存，刷新凭据由浏览器通过受保护 Cookie 发送。页面重载时从 [用户 Store](../../../web/src/store/modules/user.ts) 的 ensureSession 跟踪会话恢复。用开发者工具观察请求顺序即可，截图和日志中要遮盖认证头及 Cookie。

## 2. 在 Java 中按这个顺序打断点

1. [SecurityConfig](../../../server/src/main/java/cn/studyflow/security/SecurityConfig.java) 的 api 配置过滤器链。JwtDecoder 先验证签名及声明，再按用户和会话查询有效状态与平台角色。无有效认证返回 401，已登录但无管理角色访问后台返回 403。CSRF 也能产生 403，应结合请求头判断原因。
2. [TaskController](../../../server/src/main/java/cn/studyflow/task/TaskController.java) 接收路径、版本和请求体，从认证上下文取当前用户 ID。Spring 的映射注解类似 Vue Router 的路径匹配，但这里还要区分 HTTP 方法。
3. [TaskService](../../../server/src/main/java/cn/studyflow/task/TaskService.java) 的 change 先调用 accessible，再核对版本、任务类型和删除状态。其他用户的私人任务返回 404，避免暴露存在性。小组任务只允许获授权的执行者更新进度，子项请求只接受 done。操作枚举和 switch 类似 TypeScript 联合类型分支。
4. [TaskProgress](../../../server/src/main/java/cn/studyflow/task/TaskProgress.java) 的 step 修改目标子项，recalculate 汇总已完成比例。两项完成一项为 50%，只有全部完成才是 100%。删除最后一项保留此前进度。只在有效进度变化时记录历史。
5. [TaskMapper](../../../server/src/main/java/cn/studyflow/task/TaskMapper.java) 执行 SQL。study_task 是主表，task_step 和 progress_record 通过任务 ID 关联。TaskService.persist 区分新增、修改及移除子项。change 上的 @Transactional 令这些数据库操作处于同一事务。未捕获的运行时异常触发回滚。JS 的 Promise.all 只负责等待，无法撤回其他请求已经提交的数据。
6. Vue 在成功后 reload，重新读取服务器版本、任务与计数。发生版本冲突时检查 409，先看新值再决定是否重做。统计页面独立请求 /statistics/me，使用完成时间计算趋势，所以改变截止日期不会凭空增加完成次数。

## 3. 如何判断是哪一层出了问题

| 现象 | 检查顺序 |
| --- | --- |
| 表单提交没有请求 | 校验、saving、loading、事件绑定 |
| 健康检查成功但刷新掉登录 | 检查同源 HTTPS、Secure Cookie、刷新请求和会话撤销状态 |
| 403 或 404 | 先区分 CSRF 和平台角色，再查任务归属、有效成员关系及删除状态 |
| 更新成功但页面没变化 | 比较写入后的 GET、账号标识和当前筛选条件，检查是否已移至已完成分组 |
| 统计接口失败 | 查网络、代理、请求 ID 和服务日志。失败页应明确提示错误，避免把失败显示成零任务 |

本轮先用测试账号完成一条带子项的任务，再同时重启前后端，刷新后按原 ID 查到 100% 且日历有该任务。这个实验验证应用进程重启后的回读，未重启 MySQL，也不证明备份可恢复。

## 4. 答辩练习

- **为什么有 JWT 还查数据库？** 签名有效的令牌仍可能关联已停用用户。服务端复查当前会话和角色，让撤销与停用及时生效。
- **管理员如何知道任务数量却看不到任务？** 类别汇总只返回计数，任务详情独立校验资源归属。对照 [TaskIT](../../../server/src/test/java/cn/studyflow/TaskIT.java) 的 categoryAndAccountContinuity，计数为 1，同一管理员读取详情却收到 404。
- **如何证明刷新没有切到假数据？** 核对真实接口返回的任务 ID、进度及账号，观察服务重启后的回读，再中断统计请求。系统会显示加载失败，恢复请求后才能看到真实数据。
- **跨年是否需要特殊分支？** 按自然日期计算范围。calendarAcrossYears 在边界两侧各放一条区间外任务，验证 12 月 31 日和 1 月 1 日均被包含，同时检查另一账号查询为空。
