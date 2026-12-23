# MySQL 数据库设计与数据字典

第十八阶段已确认基线，2026-12-20。依据[学校要求](PROJECT_CONTEXT.md)、[业务规则](REQUIREMENTS.md)及[决策记录](DECISIONS.md)。用户批准 14 张表、116 个字段、21 个外键。[初始化脚本](../sql/01-init.sql)已在本机新建的 studyflow_test 执行，无种子数据。使用[只读脚本](../sql/02-verify.sql)核对结构。约束与索引见下文，业务层事务仍待实现。

## E-R 图

左侧为被引用表，右侧为引用表。双竖线表示恰好一个，圆圈表示允许零个，分叉表示多条。关系名就是右表外键列。GitHub 可按 Mermaid 查看。

```mermaid
erDiagram
  app_user ||--o{ auth_session : user_id
  app_user ||--o{ study_group : leader_id
  study_group ||--o{ group_member : group_id
  app_user ||--o{ group_member : user_id
  app_user ||--o{ study_list : user_id
  app_user ||--o{ study_tag : user_id
  app_user ||--o{ study_task : creator_id
  app_user ||--o{ study_task : assignee_id
  study_group |o--o{ study_task : group_id
  task_category |o--o{ study_task : category_id
  study_list |o--o{ study_task : list_id
  study_task ||--o{ task_step : task_id
  study_task ||--o{ task_tag : task_id
  study_tag ||--o{ task_tag : tag_id
  study_task ||--o{ progress_record : task_id
  app_user ||--o{ progress_record : actor_id
  study_task ||--o{ task_comment : task_id
  app_user ||--o{ task_comment : author_id
  app_user ||--o{ announcement : publisher_id
  app_user ||--o{ announcement_read : user_id
  announcement ||--o{ announcement_read : announcement_id
```

用户与小组由 group_member 表达多对多，组长唯一来源为 study_group.leader_id，必须有有效成员行。任务与标签通过 task_tag 多对多关联。阅读是用户与公告之间的关系。学习日历、菜单、统计从同一任务集合计算。按 DEC-008 单任务只有一名负责人，无需为同一分配复制个人任务。

## 数据字典读法

- InnoDB、utf8mb4。默认建议 utf8mb4_0900_bin，保留前端用户名及个人清单、标签精确比较语义。系统类别名单独使用忽略大小写规则，建议保留原名并用唯一函数索引 U(LOWER(name)) 查重。
- PK 主键，U 唯一索引，I 普通联合索引，按括号顺序。每个 FK 引用父表 id，未被现有索引最左前缀覆盖时补单列索引。默认限制删除和改键，例外见后文。ID 正整数，JSON 以十进制字符串传递，避免 JS 精度损失。
- 必填表示无默认值，应用提供。NOW 表示 CURRENT_TIMESTAMP(3)，连接时区 UTC。业务日和截止时间单独存本地 DATE、TIME，建议 Asia/Shanghai。布尔值限定 0/1，枚举限定字典取值，version 非负。TEXT 按字节容量校验，禁止静默截断。字段限制通过请求校验、数据库约束共同实施。

### app_user · 账号与资料/F-01、11

PK(id) U(username) I(role,enabled)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| username | VARCHAR(64) | 否 | 必填 | 用户名，去首尾空格后唯一且只读 |
| nickname | VARCHAR(64) | 否 | 必填 | 昵称，注册时取用户名 |
| email | VARCHAR(254) | 否 | 必填 | 邮箱，格式校验，暂不唯一 |
| password_hash | VARCHAR(255) | 否 | 必填 | 自适应口令编码结果，含算法参数 |
| avatar_key | VARCHAR(255) | 是 | NULL | 头像存储键，空用默认头像 |
| role | VARCHAR(16) | 否 | LEARNER | LEARNER或ADMIN |
| enabled | TINYINT | 否 | 1 | 启用标志 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### auth_session · 登录会话/F-01

PK(id) U(refresh_digest) I(user_id,revoked_at) I(expires_at)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| user_id | BIGINT | 否 | 必填 | 账号，FK → app_user.id |
| refresh_digest | BINARY(32) | 否 | 必填 | 刷新凭据摘要，轮换替换 |
| expires_at | DATETIME(3) | 否 | 必填 | 绝对失效时刻 |
| revoked_at | DATETIME(3) | 是 | NULL | 退出或撤销时刻 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### study_group · 学习小组/F-07、12

PK(id) U(invite_code) I(leader_id,enabled)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| name | VARCHAR(100) | 否 | 必填 | 组名 |
| description | TEXT | 是 | NULL | 小组说明 |
| leader_id | BIGINT | 否 | 必填 | 当前组长，FK → app_user.id |
| invite_code | CHAR(6) | 否 | 必填 | 大写字母与数字，长期有效 |
| enabled | TINYINT | 否 | 1 | 停用后组内只读 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### group_member · 成员关系/F-07、08、12

PK(id) U(group_id,user_id) I(user_id,removed_at,group_id)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| group_id | BIGINT | 否 | 必填 | 所属组，FK → study_group.id |
| user_id | BIGINT | 否 | 必填 | 成员，FK → app_user.id |
| joined_at | DATETIME(3) | 否 | NOW | 最近一次入组时间 |
| removed_at | DATETIME(3) | 是 | NULL | 空表示当前在组 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### task_category · 全站任务类别/F-13

PK(id) U(LOWER(name))

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| name | VARCHAR(100) | 否 | 必填 | 名称，去首尾空格且忽略大小写 |
| description | TEXT | 是 | NULL | 说明 |
| enabled | TINYINT | 否 | 1 | 是否允许新关联 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### study_list · 个人清单/F-05、06

PK(id) U(user_id,name)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| user_id | BIGINT | 否 | 必填 | 所有者，FK → app_user.id |
| name | VARCHAR(100) | 否 | 必填 | 清单名称 |
| color | CHAR(7) | 否 | #2372F7 | 十六进制颜色 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### study_tag · 个人标签/F-05、06

PK(id) U(user_id,name)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| user_id | BIGINT | 否 | 必填 | 所有者，FK → app_user.id |
| name | VARCHAR(100) | 否 | 必填 | 规范化标签名 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### study_task · 统一任务/F-02、04、06、08、10、15

PK(id) I(assignee_id,deleted_at,due_date) I(group_id,progress) I(category_id,deleted_at) I(list_id,deleted_at) I(assignee_id,group_id,deleted_at,completed_at)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| creator_id | BIGINT | 否 | 必填 | 创建者或分配人，FK → app_user.id |
| assignee_id | BIGINT | 否 | 必填 | 唯一负责人，个人任务即所有者，FK → app_user.id |
| group_id | BIGINT | 是 | NULL | 空为个人任务，FK → study_group.id |
| category_id | BIGINT | 是 | NULL | 系统类别，FK → task_category.id |
| list_id | BIGINT | 是 | NULL | 个人任务空值表示收集箱，FK → study_list.id |
| title | VARCHAR(255) | 否 | 必填 | 任务名称 |
| description | TEXT | 是 | NULL | 学习内容 |
| due_date | DATE | 是 | NULL | 业务截止日 |
| due_time | TIME | 是 | NULL | 截止时分，须有日期 |
| progress | TINYINT UNSIGNED | 否 | 0 | 当前整数百分比 |
| progress_note | TEXT | 是 | NULL | 无历史时当前进度说明 |
| reopen_progress | TINYINT UNSIGNED | 是 | NULL | 手动完成前的进度快照 |
| completed_at | DATETIME(3) | 是 | NULL | 当前这次完成时刻 |
| deleted_at | DATETIME(3) | 是 | NULL | 个人任务进入垃圾桶时刻 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### task_step · 学习子项/F-03、04

PK(id) I(task_id,position,id)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| task_id | BIGINT | 否 | 必填 | 主任务，FK → study_task.id |
| title | VARCHAR(255) | 否 | 必填 | 子项名称 |
| position | INT | 否 | 0 | 显示顺序 |
| done | TINYINT | 否 | 0 | 是否勾选 |
| reopen_pending | TINYINT | 否 | 0 | 一键完成前是否未勾选 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### task_tag · 任务标签关联/F-05

PK(task_id,tag_id) I(tag_id,task_id)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| task_id | BIGINT | 否 | 必填 | 个人任务，FK → study_task.id |
| tag_id | BIGINT | 否 | 必填 | 同属一人的标签，FK → study_tag.id |

### progress_record · 进度变更/F-04、08

PK(id) U(task_id,task_version) I(task_id,created_at,id)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| task_id | BIGINT | 否 | 必填 | 变更任务，FK → study_task.id |
| actor_id | BIGINT | 否 | 必填 | 操作者，FK → app_user.id |
| task_version | INT | 否 | 必填 | 产生变更的任务版本 |
| from_progress | TINYINT UNSIGNED | 否 | 必填 | 原百分比 |
| to_progress | TINYINT UNSIGNED | 否 | 必填 | 新百分比 |
| note | TEXT | 是 | NULL | 可修改的进度备注 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### task_comment · 评论/F-09

PK(id) I(task_id,created_at,id)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| task_id | BIGINT | 否 | 必填 | 关联任务，FK → study_task.id |
| author_id | BIGINT | 否 | 必填 | 评论作者，FK → app_user.id |
| body | TEXT | 否 | 必填 | 评论纯文本 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### announcement · 公告/F-14

PK(id) I(status,published_at,id)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | 自增 | 主键 |
| publisher_id | BIGINT | 否 | 必填 | 原发布人，FK → app_user.id |
| title | VARCHAR(255) | 否 | 必填 | 公告标题 |
| body | TEXT | 否 | 必填 | 正文纯文本 |
| status | VARCHAR(16) | 否 | PUBLISHED | PUBLISHED或WITHDRAWN |
| published_at | DATETIME(3) | 否 | NOW | 首次发布时间，编辑保留 |
| edited_at | DATETIME(3) | 是 | NULL | 最近编辑时间，对应前端updatedAt |
| withdrawn_at | DATETIME(3) | 是 | NULL | 下线时间 |
| created_at | DATETIME(3) | 否 | NOW | 创建时间 |
| updated_at | DATETIME(3) | 否 | NOW | 最后写入时间，更新时刷新 |
| version | INT | 否 | 0 | 乐观锁版本，每次更新加一 |

### announcement_read · 首次阅读/F-14

PK(user_id,announcement_id) I(announcement_id,user_id)

| 字段 | MySQL 类型 | 可空 | 默认 | 含义及外键 |
| --- | --- | --- | --- | --- |
| user_id | BIGINT | 否 | 必填 | 读者，FK → app_user.id |
| announcement_id | BIGINT | 否 | 必填 | 已查看的公告，FK → announcement.id |
| read_at | DATETIME(3) | 否 | NOW | 首次主动查看时间 |

## 一致性、事务与查询

### 写入约束

1. 个人任务 group_id 为空，创建者等于负责人。清单和每个标签都必须归属该用户。组任务必须有组，个人清单为空、无个人标签、不可进垃圾桶。创建时核验有效组长和在组的已启用负责人。历史分配保留原账号外键，不依赖成员一直有效。类别可空，停用后保留旧关联，禁止新选。
2. 同一事务创建组和组长成员行。转让仅更新组长指向。移除、分配及组任务恢复均先锁组行，复查成员状态和未完成任务。禁止移除当前组长或仍有未完成任务者。再次加入建议复用原行，更新加入时间、清空移除时间。只保存最近成员状态，多次进出审计待确认。
3. 任务和历史百分比须在 0–100，变更前后不同。progress 为 100 当且仅当 completed_at 非空。状态由百分比派生。手动快照仅允许 0–99。无日期不得填时间，时间限制 00:00–23:59。公告下线状态与下线时间同步。以上行内规则用 CHECK 配合服务校验，跨表归属与聚合必须由事务复核。
4. 删除清单先对含回收站的关联任务清空 list_id 并递增版本。删除标签只清理连接行并更新受影响任务版本。永久删除限本人垃圾桶中的任务，确认后级联清除子项、标签关联、进度及评论。普通删除仅写 deleted_at，恢复保留完成时间和历史。用户、组、类别停用不删数据。公告下线不删阅读行。

### 进度与并发

依据 [taskModel.ts](../web/src/store/taskModel.ts) 与 [tasks.ts](../web/src/store/modules/tasks.ts)。建议写入按账号、组、分类资源、任务、子项顺序取得必要的行锁，同类按 ID 排序。锁定后复核权限和 version，旧版本返回 409。读改写放在同一事务，失败全部回滚。跨表操作必须统一锁序，死锁回滚后由调用方刷新。

- 有子项时统计完成数 d 和总数 n。d=0 得 0，d=n 得 100，其余按 100d/n 四舍五入并限制在 1–99。无子项才允许直接设进度。删除末项保留删除前值。批量保存只按最终集合重算一次。
- 一键完成前按子项记 reopen_pending 或保存手动值到 reopen_progress。恢复时还原这些标记，缺少快照则撤销末项或恢复 0。改变子项集合或勾选状态时清除无效快照，单纯改名不清除。进入完成写完成时刻，撤销清空，再完成重新计时。
- 新建直接完成时写完成时间，初始历史为空。后续仅实际百分比变化时追加一条记录，任务版本唯一约束防重复。同值只更新最新匹配记录备注，无匹配时保存当前进度备注字段 progress_note，不能手动覆盖自动进度。
- 示例：3 项完成 1 项显示 33%，一键完成保存其余 2 项标记并写 33→100，恢复写 100→33。若第二个客户端仍提交原版本，拒绝并返回最新版本提示。

### 查询与统计

- 所有任务取本人个人任务与有效成员可见的组任务，停用组历史只读。使用 EXISTS 判断成员关系，按标签筛选同理，防止多标签重复计数。分配给我仅限本人负责的组任务。普通角标只计未完成，归档分别按完成和删除过滤。未来七天含今天至第六天，日历按截止日、时间空值最后、ID 排序。
- 个人统计排除所有组任务和删除项。第 22 阶段沿用前端 7/30 日口径，所有未完成加周期内最后完成的任务，趋势按完成日补零。清单按同一集合分组并保留空清单。查询边界取业务日起点至次日零点的半开区间再转 UTC。
- 全站按未删除任务每行一次，含停用组历史。有效组图只含启用组，用户总数按实际账号，含停用账号。分布按 0、1–99、100 分桶。完成率四舍五入，分母为零显示 0%。例：4 项完成 1 项为 25%，不能取进度均值。
- 索引是候选。实现后用脱敏样本核查执行计划，重点测按组、截止日、标签过滤及分页。包含式标题查询不承诺普通索引加速。迁移阶段另行提供从空库重建、备份和回滚验证记录。

## 第二十阶段 · 本地类别与任务事务

未修改表结构。仅在已初始化的本机 studyflow_test 使用 [03-test-categories.sql](../sql/03-test-categories.sql)，通过本地私有凭据运行 mysql 客户端并执行 SOURCE sql/03-test-categories.sql。只补语言学习、编程学习、毕业设计，不重置已有类别。2026-12-20 首次新增 3 条，重跑新增 0 条。勿重跑首次建库脚本。

个人写入先锁 app_user 行，再核验本人任务和版本。此阶段同一账号的任务写入串行，未实现跨组写入。业务日按 Asia/Shanghai，完成和删除时刻使用 UTC。删除清单先将含垃圾桶在内的关联任务 list_id 置空。删除标签仅级联关联行。永久删除沿用现有外键，见 DECISIONS 第二十阶段。

## 第 23 阶段 · 系统联调

本机 studyflow_test 只读核查见[报告](SYSTEM_ACCEPTANCE.md)。本轮未执行建库、迁移或重建索引。临时数据按本轮唯一用户名、邮箱和外键关系定向清理。

## 第 24 阶段 · 专注增量字典

在原 14 表基础上执行一次 [04-focus.sql](../sql/04-focus.sql)，合计 17 表。先选定数据库，检查三张表均不存在，再用 MySQL 客户端执行 `SOURCE sql/04-focus.sql`（项目根目录）。DDL 隐式提交，遇到同名表停止并核查，切勿重建原库。已迁移的本机 test、demo 无需重复执行。

```mermaid
erDiagram
  app_user ||--o{ focus_session : user_id
  focus_session ||--o{ focus_segment : session_id
  focus_session ||--o{ focus_reward : session_id
```

三表 id 均为 BIGINT 自增主键。外键不级联删除。时间轴统一为 UTC Unix 毫秒，应用层按上海时区划分日期。

| 表 | 字段与类型 | 约束和用途 |
|---|---|---|
| focus_session | user_id BIGINT、request_id CHAR(36) | 用户外键和请求 UUID 联合唯一，(user_id,id) 支持历史游标 |
| focus_session | minutes INT、state VARCHAR(12) | 25/50/90，RUNNING、PAUSED、COMPLETED、ENDED |
| focus_session | started_ms、changed_ms、elapsed_ms 均为 BIGINT | 开始、最近状态变更、已封口有效时长。后者默认 0，不得超过目标。终态 changed_ms 即结束时间 |
| focus_session | version INT、active_user BIGINT 生成列 | 版本从 0 递增。活动时生成用户 ID 并唯一，终态为 NULL，允许多条历史 |
| focus_segment | session_id、start_ms、end_ms 均为 BIGINT | 外键，半开区间，结束不早于开始，索引 (session_id,end_ms) |
| focus_reward | session_id BIGINT、ordinal_no INT | 会话外键与 1 至 3 的序号联合唯一 |
| focus_reward | earned_ms BIGINT、seed INT | 达标时间与布局种子。通过会话确定归属和尺寸 |

除生成列的终态外各列非空。暂停累计时间由总经过时间减有效时间得到。当前运行段由 changed_ms 起算，暂停或结束才落片段，避免每秒写库。
