# 07 · 公告的发布状态和阅读状态

## 跟着一条公告走读

建议顺序为 [NoticeController、NoticeService、NoticeMapper](../../../server/src/main/java/cn/studyflow/task/)，再看 [学习者 Store](../../../web/src/store/modules/announcements.ts) 和 [管理弹窗](../../../web/src/views/admin/NoticeDialog.vue)。公告面向全部已登录用户。管理台和学习者共享 announcement，阅读关联单独存在 announcement_read。

1. POST /admin/announcements 接收 title、body。Spring Security 检查平台身份，AdminService.authorize 复查，作者取已验签的 uid。数据库 CURRENT_TIMESTAMP(3) 记录首次发布。Controller 固定传入管理或学习者标记，请求参数不能扩大范围。
2. NoticeMapper.rows 关联 app_user 展示昵称，按发布时间及主键倒排。LEFT JOIN 的读者限制放在 ON 内，没有匹配行的公告仍显示为未读。若把读者条件放在 WHERE，未读公告可能被过滤。MyBatis 的 @Select 绑定查询参数，分页偏移使用 long 防止整数乘法溢出。
3. 首条预览及 GET 详情不改阅读记录。Vue 点击查看时先读取详情，再 PUT /announcements/{id}/read。read 在事务内锁公告并校验仍已发布，联合主键拒绝重复行。ON DUPLICATE KEY UPDATE 保持 read_at，重复请求等价于对同一个 Set 元素重复 add，区别是数据库同时处理并发和持久化。
4. 管理端编辑要求 If-Match，更新 edited_at，保留公告 ID、发布时间和阅读记录。下线更新状态及 withdrawn_at，拒绝再次发布或修改。下线后的学习者查询与标记都返回 404。Spring 的 @Transactional 在抛出 TaskError 时回滚。管理端查阅不会写入阅读关系。
5. 前端使用已有 Axios 和 CSRF，请求成功后重新读取列表。正文通过 Vue 插值输出纯文本，换行用样式处理。用户切换时清空快照，避免旧读者状态串入新页面。

## 答辩练习

- 为什么不用公告表的一个 read 布尔字段？一个公告有多位读者，每个人的首次阅读时间不同。
- 编辑是否意味着重新发布？不意味着。原发布时间不变，已有阅读记录不重置。管理员下线后仍可查询历史。
- 如何验证？在 TaskIT.notices 中按两个 JWT 对照首次阅读时间、编辑前后 read 和下线后的 404。
