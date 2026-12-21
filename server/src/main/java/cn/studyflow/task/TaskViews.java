package cn.studyflow.task;

import java.time.*;
import java.util.*;
import java.util.function.Function;
import static cn.studyflow.task.TaskMapper.*;

/** 对外 VO 只暴露界面所需字段。数据库连接使用 UTC，业务日与截止时分不做时区换算。 */
final class TaskViews {
    static Instant utc(LocalDateTime at) { return at == null ? null : at.toInstant(ZoneOffset.UTC); }
    static String id(Long value) { return value == null ? null : value.toString(); }
    static String status(int value) {
        return value == 0 ? "NOT_STARTED" : value == 100 ? "COMPLETED" : "IN_PROGRESS";
    }
    record StepView(String id, String title, boolean done) {}
    record RecordView(String id, String taskId, String actorId, int fromProgress, int toProgress,
                      String note, Instant createdAt) {}
    record LabelView(String id, String name, String color, Instant createdAt, int version, long total) {
        LabelView(Label row) { this(row.id(),row.name(),row.color(),utc(row.created()),row.version(),row.total()); }
    }
    record Detail(String id, int version, String title, String description, String categoryId,
                  String listId, String groupId, String assigneeId, String groupName, String assigneeName, LocalDate dueDate, String dueTime,
                  int progress, String status, Instant completedAt, Instant deletedAt,
                  List<String> tags, List<String> allowedActions, String progressNote, List<StepView> steps) {}
    static Detail view(Task t, List<String> tags, List<Step> steps, GroupMapper.Assignment assignment, long uid) {
        boolean writable = assignment != null && assignment.enabled() && t.assigneeId == uid;
        var actions = t.groupId != null
                ? (writable ? List.of("view","update","comment") : List.of("view"))
                : t.deletedAt != null ? List.of("restore","purge")
                : t.progress == 100 ? List.of("view","reopen","remove")
                : List.of("view","edit","date","move","tags","remove");
        return new Detail(id(t.id), t.version,t.title,t.description,id(t.categoryId),id(t.listId),
                id(t.groupId),id(t.assigneeId),assignment == null ? null : assignment.groupName(),
                assignment == null ? null : assignment.assigneeName(),t.dueDate,t.dueTime == null ? null : t.dueTime.toString(),
                t.progress,status(t.progress),utc(t.completedAt),utc(t.deletedAt),tags,actions,t.progressNote,
                steps.stream().map(s -> new StepView(id(s.id),s.title,s.done)).toList());
    }
    record Page<T>(List<T> items, int page, int size, long total) {}
    static <T,R> Page<R> page(List<T> rows, int page, int size, Function<T,R> convert) {
        if (page < 1 || size < 1 || size > 100) throw TaskError.invalid();
        return new Page<>(rows.stream().skip((page-1L)*size).limit(size).map(convert).toList(),
                page,size,rows.size());
    }
}
