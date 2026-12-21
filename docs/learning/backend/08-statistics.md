# 08 · 同一张任务表的三种统计视角

## 阅读路线

在 [Java 任务包](../../../server/src/main/java/cn/studyflow/task/) 先看 StatisticsController 三个入口，再读 StatisticsService.personal、utc、platform，最后对照 StatisticsMapper 中的条件聚合。前端看 [个人统计](../../../web/src/views/statistics/)、[管理端概览与全站统计](../../../web/src/views/admin/) 和 [TaskIT.statistics](../../../server/src/test/java/cn/studyflow/TaskIT.java)。

## 1. 个人范围与时间

GET /statistics/me 只接收 days=7 或 30，用户从 JWT 获取。LocalDate 按上海时区取明天零点，向前减 days 天得到开始日。两端转为 UTC，在 MySQL 中使用左闭右开的范围。这样即使月底或跨年也不需要自己计算每月天数。

PERSONAL 条件限定 assignee_id 为本人、group_id 为空，并排除逻辑删除。未完成任务全部算入，已完成只算最后完成时间在窗口内的行。收集箱计入总体。个人视图、清单分母和状态分布共用该范围。比如未开始一项、进行中一项、昨天完成两项、上月完成一项，若上月那项已超出窗口，本期完成率是 2/4，即 50%。

## 2. SQL 聚合与补零

- COUNT(CASE WHEN ... THEN 1 END) 只统计非空结果。三个进度区间覆盖全部合法任务，完成率由已完成数量除以总数计算，空分母直接返回零。不能把单项任务的百分比求平均当作完成率。
- 趋势使用 study_task.completed_at，恢复未完成后完成时间被清空，重新完成也只出现一次。过滤直接比较 UTC 列，分组按当前上海时差加八小时。现有 idx_assignee_id_group_id 包含负责人、组、删除和完成时刻。此处检查了索引列，未做大数据性能基准。
- Java 把 SQL 返回的有记录日期放入 Map。first.datesUntil(tomorrow) 遍历所有自然日，getOrDefault 补零，类似 TypeScript 的 dates.map(d => counts.get(d) ?? 0)。列表从 study_list 做 LEFT JOIN，关联条件放在 ON 中，COUNT(t.id) 保留无任务清单。
- @Transactional(readOnly=true) 让同一请求的多次查询使用同一事务。在本项目 MySQL 默认可重复读下共享一致性快照。不同请求间仍可能发生写入。

## 3. 全站范围和 Vue 联调

/admin/overview 和 /admin/statistics 共用 platform，Security 和 AdminService.authorize 校验管理员。账号含停用账号，有效组数只计启用组。全站任务只查未删除主表行，含停用组历史。小组完成率从启用组左连接该组的任务，排除个人任务。概览附最近五条公告，统计接口只返回聚合值。

Vue 切换周期或重新进入页面会请求最新数据。chartData 映射日期、状态、颜色和图例。ECharts 仍显示柱状趋势和堆叠条形分布，StudyChart 用 ResizeObserver 自适应，卸载时断开观察并 dispose。管理台只拿汇总数据，没有把私人任务列表发送给管理员。

## 答辩练习

- 为什么没有统计表？目前直接聚合能够避免双写不一致，后续先看实际数据量和执行计划再优化。
- 为什么不能按截止时间算趋势？截止日期表示计划，完成时间才代表成果。
- 为什么各组总量不同于全站总量？全站还包括个人任务与停用组历史。
