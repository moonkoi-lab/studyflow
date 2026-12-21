package cn.studyflow.task;

import com.baomidou.mybatisplus.annotation.*;
import java.time.*;

/** study_task 持久化实体。可清空列需要 ALWAYS，否则 MyBatis-Plus 会跳过 null 更新。 */
@TableName("study_task")
class Task {
    @TableId(type = IdType.AUTO) public Long id;
    public Long creatorId;
    public Long assigneeId;
    public Long groupId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public Long categoryId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public Long listId;
    public String title;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public String description;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public LocalDate dueDate;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public LocalTime dueTime;
    public int progress;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public String progressNote;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public Integer reopenProgress;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public LocalDateTime completedAt;
    @TableField(updateStrategy = FieldStrategy.ALWAYS) public LocalDateTime deletedAt;
    public int version;

    public Long getAssigneeId() { return assigneeId; }
    public Long getGroupId() { return groupId; }
    public Long getId() { return id; }
}
