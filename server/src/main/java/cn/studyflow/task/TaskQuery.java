package cn.studyflow.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.*;
import java.util.*;

/** 只在当前用户负责且可见的任务集合上求交集。截止日期以北京时间的自然日为准。 */
record TaskQuery(String view, String keyword, Long categoryId, Long listId, Long tagId,
                 String status, LocalDate from, LocalDate to, Integer page, Integer size) {
    static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    String scope() { return view == null ? "all" : view; }
    void validate() {
        if (!Set.of("assigned","all","today","tomorrow","week","inbox","completed","trash","search").contains(scope())
                || status != null && !Set.of("NOT_STARTED","IN_PROGRESS","COMPLETED").contains(status)
                || from != null && to != null && from.isAfter(to)) throw TaskError.invalid();
    }
    /** 同一组过滤条件用于计数与分页，列名和 SQL 片段由服务端限定。 */
    QueryWrapper<Task> criteria(long uid, LocalDate today) {
        return criteria(uid,today,false);
    }
    QueryWrapper<Task> criteria(long uid, LocalDate today, boolean calendar) {
        validate();
        var query = new QueryWrapper<Task>().eq("assignee_id",uid);
        String member = "EXISTS (SELECT 1 FROM group_member m WHERE m.group_id=study_task.group_id AND m.user_id={0} AND m.removed_at IS NULL)";
        if (calendar) query.and(q -> q.isNull("group_id").or().apply(member,uid));
        else if (scope().equals("assigned")) query.apply(member,uid);
        else query.isNull("group_id");
        if (scope().equals("trash")) query.isNotNull("deleted_at");
        else query.isNull("deleted_at");
        switch (scope()) {
            case "today" -> query.eq("due_date",today);
            case "tomorrow" -> query.eq("due_date",today.plusDays(1));
            case "week" -> query.between("due_date",today,today.plusDays(6));
            case "completed" -> query.eq("progress",100);
            case "inbox" -> query.isNull("list_id");
        }
        if (keyword != null && !keyword.isBlank())
            query.apply("LOCATE(LOWER({0}),LOWER(title)) > 0",keyword.strip());
        if (categoryId != null) query.eq("category_id",categoryId);
        if (listId != null) query.eq("list_id",listId);
        if (tagId != null) query.apply("""
            EXISTS (SELECT 1 FROM task_tag a JOIN study_tag s ON s.id=a.tag_id
            WHERE a.task_id=study_task.id AND s.user_id={0} AND a.tag_id={1})
            """,uid,tagId);
        if (status != null) switch (status) {
            case "NOT_STARTED" -> query.eq("progress",0);
            case "IN_PROGRESS" -> query.between("progress",1,99);
            case "COMPLETED" -> query.eq("progress",100);
        }
        if (from != null) query.ge("due_date",from);
        if (to != null) query.le("due_date",to);
        return query;
    }
    static boolean inView(Task t, String scope, LocalDate today) {
        if (t.deletedAt != null) return scope.equals("trash");
        return switch (scope) {
            case "today" -> today.equals(t.dueDate);
            case "tomorrow" -> today.plusDays(1).equals(t.dueDate);
            case "week" -> t.dueDate != null && !t.dueDate.isBefore(today) && t.dueDate.isBefore(today.plusDays(7));
            case "inbox" -> t.listId == null;
            case "completed" -> t.progress == 100;
            default -> !scope.equals("trash");
        };
    }
}
