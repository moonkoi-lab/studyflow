# 05 · 个人资料、头像与修改密码

## 从表单跟踪请求

建议依次阅读 [SettingsController、SettingsService、AvatarFiles、UserMapper 和 SessionMapper](../../../server/src/main/java/cn/studyflow/identity/)，再看 [Vue 设置页](../../../web/src/views/settings/) 和 [请求封装](../../../web/src/api/modules.ts)。个人资料从登录或 GET /me 获取。页面先修改 reactive 草稿，保存后才用服务端 Profile 更新 Pinia，导航也随之更新。If-Match 携带读取时的版本，防止旧表单覆盖并发更新。

1. @AuthenticationPrincipal 注入验签后的 JWT，账号只取 subject。PATCH /me 用 TaskInput.only 限定昵称和邮箱，Validator 校验邮箱，数据库不要求邮箱唯一。UserMapper.lock 按 ID 加行锁，保存只更新允许的列并递增版本。TaskError 由全局处理器转换为错误响应。
2. PUT /me/avatar 接收 MultipartFile，对应浏览器的 FormData。AvatarFiles.encode 先看文件内容、格式和尺寸，再解码。5 MiB 和 4096 像素分别限制传输量与解码开销。最长边缩到最多 512 像素，按比例输出 PNG，原名不参与路径。app_user.avatar_key 存随机键。UserAvatar.vue 用 Axios 带认证读取 Blob，组件销毁或键改变时释放临时 URL。
3. @Transactional 只管理数据库。save 先生成新文件，再更新引用。TransactionSynchronization.afterCompletion 类似等待最终提交结果的回调。提交后删除旧文件，回滚时删新文件。进程突然停止仍可能留下孤立文件，需要运维核查。
4. PUT /me/password 要求三个口令字段。PasswordEncoder.matches 验旧密码，encode 编码新密码。更新 password_hash 和撤销 auth_session 中全部会话在同一事务内完成。浏览器清除本地认证状态并跳回登录，其他客户端下次认证失败。Java 的 try-with-resources 类似 JS finally，在异常路径也会关闭图片流。

## 答辩练习

- 为什么不在图片 URL 里放 JWT？URL 可能进入历史和日志，使用现有请求头可以避免泄露。
- 为什么只有 SQL 回滚还不够？文件系统独立于 MySQL，必须根据提交结果回收文件。
- 为什么没有允许用户名和角色一起更新？客户端字段不可信，普通用户只能改自己的公开资料，平台角色必须走管理入口。
