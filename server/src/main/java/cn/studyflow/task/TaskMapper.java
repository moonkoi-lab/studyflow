package cn.studyflow.task;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.time.LocalDateTime;

/** 主表复用 MyBatis-Plus，跨表更新显式列出关联条件。所有写入都在服务层的账号锁内执行。 */
@Mapper
interface TaskMapper extends BaseMapper<Task> {
    /** 同一用户的任务和分类共用写入顺序，不让删除清单与新建任务交错。 */
    @Select("SELECT id FROM app_user WHERE id=#{uid} AND enabled=1 FOR UPDATE")
    Long lockUser(long uid);

    /** 仅允许新关联启用类别，读锁保持到事务完成。 */
    @Select("SELECT enabled FROM task_category WHERE id=#{id} FOR SHARE")
    Boolean enabled(long id);

    record Category(String id, String name, boolean enabled) {}
    /** 保留已停用类别供旧任务回显。 */
    @Select("SELECT CAST(id AS CHAR),name,enabled FROM task_category ORDER BY id")
    List<Category> categories();

    /** 分类与关联数量读模型。表名由固定 SQL 分支确定，不插入客户端表名。 */
    record Label(String id, String name, String color, LocalDateTime created, int version, long total) {}
    /** 查询本人清单，关联数量包含已完成项，排除垃圾桶。 */
    @Select("""
        SELECT CAST(l.id AS CHAR),l.name,l.color,l.created_at,l.version,
          (SELECT COUNT(*) FROM study_task t WHERE t.list_id=l.id AND t.assignee_id=#{uid}
           AND t.group_id IS NULL AND t.deleted_at IS NULL)
        FROM study_list l WHERE l.user_id=#{uid} ORDER BY l.created_at DESC,l.id DESC
        """)
    List<Label> lists(long uid);
    /** 只计当前用户范围内标签关联的有效任务。 */
    @Select("""
        SELECT CAST(l.id AS CHAR),l.name,NULL,l.created_at,l.version,
          (SELECT COUNT(*) FROM task_tag a JOIN study_task t ON t.id=a.task_id
           WHERE a.tag_id=l.id AND t.assignee_id=#{uid} AND t.group_id IS NULL AND t.deleted_at IS NULL)
        FROM study_tag l WHERE l.user_id=#{uid} ORDER BY l.created_at DESC,l.id DESC
        """)
    List<Label> tags(long uid);
    /** 新建本人清单，唯一性由用户和名称联合索引保证。 */
    @Insert("INSERT INTO study_list(user_id,name,color) VALUES(#{uid},#{name},#{color})")
    void addList(long uid, String name, String color);
    /** 新建本人标签，写任务草稿时也复用此语句。 */
    @Insert("INSERT INTO study_tag(user_id,name) VALUES(#{uid},#{name})")
    void addTag(long uid, String name);
    /** 在相同事务连接内读取上一次插入的自增 ID。 */
    @Select("SELECT LAST_INSERT_ID()")
    long insertedId();
    /** 更新清单元数据，不改变关联任务的清单主键。 */
    @Update("UPDATE study_list SET name=#{name},color=#{color},version=version+1 WHERE user_id=#{uid} AND id=#{id}")
    void editList(long uid, long id, String name, String color);
    /** 原地修改标签名称，保留多对多关系。 */
    @Update("UPDATE study_tag SET name=#{name},version=version+1 WHERE user_id=#{uid} AND id=#{id}")
    void editTag(long uid, long id, String name);
    /** 垃圾桶内任务也必须解除外键，恢复时自然进入收集箱。 */
    @Update("UPDATE study_task SET list_id=NULL,version=version+1 WHERE assignee_id=#{uid} AND group_id IS NULL AND list_id=#{id}")
    void detachList(long uid, long id);
    /** 服务层已移除任务引用，删除本人清单。 */
    @Delete("DELETE FROM study_list WHERE user_id=#{uid} AND id=#{id}")
    void deleteList(long uid, long id);
    /** 使带旧标签名称或已删除标签的草稿失效。 */
    @Update("""
        UPDATE study_task t JOIN task_tag a ON t.id=a.task_id SET t.version=t.version+1
        WHERE t.assignee_id=#{uid} AND t.group_id IS NULL AND a.tag_id=#{id}
        """)
    void touchTagged(long uid, long id);
    /** 级联只删除 task_tag 关联行。 */
    @Delete("DELETE FROM study_tag WHERE user_id=#{uid} AND id=#{id}")
    void deleteTag(long uid, long id);

    record Link(long taskId, String tagId) {}
    /** 联查时同时校验标签和任务的用户范围。 */
    @Select("""
        SELECT a.task_id,CAST(a.tag_id AS CHAR) FROM task_tag a JOIN study_task t ON t.id=a.task_id
        JOIN study_tag g ON g.id=a.tag_id WHERE t.assignee_id=#{uid} AND g.user_id=#{uid}
        AND t.group_id IS NULL ORDER BY a.tag_id
        """)
    List<Link> links(long uid);
    /** 重建标签关联前移除已核验任务的旧关系。 */
    @Delete("DELETE FROM task_tag WHERE task_id=#{id}")
    void unlink(long id);
    /** 绑定已验证属于同一人的任务和标签。 */
    @Insert("INSERT INTO task_tag(task_id,tag_id) VALUES(#{task},#{tag})")
    void link(long task, long tag);

    /** 子项实体，reopenPending 只供恢复快照使用。 */
    class Step {
        public Long id;
        public Long taskId;
        public String title;
        public boolean done;
        public boolean reopenPending;
        public int position;
    }
    /** 读取已通过归属检查的主任务子项，按显示顺序排列。 */
    @Select("SELECT * FROM task_step WHERE task_id=#{id} ORDER BY position,id")
    List<Step> steps(long id);
    /** 一页任务只查一次子项，传入的 ID 必须来自本次本人范围查询。 */
    @Select("""
        <script>
        SELECT * FROM task_step WHERE task_id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
        ORDER BY task_id, position, id
        </script>
        """)
    List<Step> pageSteps(@Param("ids") List<Long> ids);
    /** 插入子项，主任务外键由服务端填写。 */
    @Insert("""
        INSERT INTO task_step(task_id,title,position,done,reopen_pending)
        VALUES(#{taskId},#{title},#{position},#{done},#{reopenPending})
        """)
    void insertStep(Step step);
    /** 双键条件约束子项必须属于当前主任务。 */
    @Update("""
        UPDATE task_step SET title=#{title},position=#{position},done=#{done},
          reopen_pending=#{reopenPending},version=version+1 WHERE id=#{id} AND task_id=#{taskId}
        """)
    void updateStep(Step step);
    /** 删除已验证的主任务下指定子项。 */
    @Delete("DELETE FROM task_step WHERE task_id=#{task} AND id=#{id}")
    void deleteStep(long task, long id);

    record History(String id, String actorId, int fromProgress, int toProgress, String note, LocalDateTime time) {}
    /** 进度历史按时间倒序，同毫秒按主键倒序。 */
    @Select("""
        SELECT CAST(id AS CHAR),CAST(actor_id AS CHAR),from_progress,to_progress,note,created_at
        FROM progress_record WHERE task_id=#{id} ORDER BY created_at DESC,id DESC
        """)
    List<History> history(long id);
    /** 每次进度变更与主任务版本一一对应。 */
    @Insert("""
        INSERT INTO progress_record(task_id,actor_id,task_version,from_progress,to_progress,note)
        VALUES(#{task.id},#{task.assigneeId},#{task.version},#{old},#{task.progress},#{note})
        """)
    void log(Task task, int old, String note);
    /** 同值仅更新最新一条对应记录的备注，保留原操作者与时间。 */
    @Update("UPDATE progress_record SET note=#{note},version=version+1 WHERE task_id=#{task} AND id=#{id}")
    void note(long task, String id, String note);
}
