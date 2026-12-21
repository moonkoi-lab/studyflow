package cn.studyflow.task;

import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import java.util.List;

/** 小组与任务共用同一数据库。只投影成员公开资料，不加载密码和邮箱。 */
@Mapper
interface GroupMapper {
    record Summary(String id, String name, String description, String leaderId, String inviteCode,
                   boolean enabled, int version, String myRole, int memberCount, int total, int done) {}
    record Member(String id, String username, String nickname, String avatar, boolean enabled,
                  String role, int total, int done) {
        /** 返回整数百分比，空任务成员显示 0%。 */
        @com.fasterxml.jackson.annotation.JsonProperty("rate")
        int rate() { return total == 0 ? 0 : (int)Math.round(100.0 * done / total); }
    }
    record Comment(String id, String taskId, String authorId, String nickname, String avatar,
                   String body, LocalDateTime createdAt) {}

    /** 在 SQL 中限定有效成员和邀请码可见性，避免把私密字段传给其他成员。 */
    @Select("""
        SELECT CAST(g.id AS CHAR),g.name,g.description,CAST(g.leader_id AS CHAR),
          IF(g.enabled AND g.leader_id=#{uid},g.invite_code,NULL),g.enabled,g.version,
          IF(g.leader_id=#{uid},'LEADER','MEMBER'),
          (SELECT COUNT(*) FROM group_member x WHERE x.group_id=g.id AND x.removed_at IS NULL),
          (SELECT COUNT(*) FROM study_task t WHERE t.group_id=g.id AND t.deleted_at IS NULL),
          (SELECT COUNT(*) FROM study_task t WHERE t.group_id=g.id AND t.deleted_at IS NULL AND t.progress=100)
        FROM study_group g JOIN group_member m ON m.group_id=g.id
        WHERE m.user_id=#{uid} AND m.removed_at IS NULL AND (#{id} IS NULL OR g.id=#{id})
        ORDER BY g.created_at DESC,g.id DESC
        """)
    List<Summary> groups(long uid, Long id);

    /** 同一小组的增减成员、分配、进度写入及评论在此串行化。 */
    @Select("SELECT id FROM study_group WHERE id=#{id} FOR UPDATE")
    Long lock(long id);

    /** 成员集合变化后旧版管理页面必须重新读取，避免基于过期名单操作。 */
    @Update("UPDATE study_group SET version=version+1 WHERE id=#{id}")
    void bump(long id);

    record Assignment(long taskId,String groupName,boolean enabled,String assigneeName) {}

    /** 仅批量补齐已授权任务的显示信息，移除成员后仍能查看历史负责人的昵称。 */
    @Select("""
        <script>
        SELECT t.id,g.name,g.enabled,u.nickname FROM study_task t
        JOIN study_group g ON g.id=t.group_id JOIN app_user u ON u.id=t.assignee_id
        WHERE t.id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
        </script>
        """)
    List<Assignment> assignments(@Param("ids") List<Long> ids);

    @Select("SELECT id FROM study_group WHERE invite_code=#{code} AND enabled=1 FOR UPDATE")
    Long invited(String code);

    @Insert("INSERT INTO study_group(name,description,leader_id,invite_code) VALUES(#{name},#{description},#{uid},#{code})")
    void create(String name, String description, long uid, String code);

    @Select("""
        SELECT CAST(u.id AS CHAR),u.username,u.nickname,CONCAT('/api/v1/avatars/',u.avatar_key),u.enabled,
          IF(g.leader_id=u.id,'LEADER','MEMBER'),COUNT(t.id),COALESCE(SUM(t.progress=100),0)
        FROM group_member m JOIN app_user u ON u.id=m.user_id JOIN study_group g ON g.id=m.group_id
        LEFT JOIN study_task t ON t.group_id=g.id AND t.assignee_id=u.id AND t.deleted_at IS NULL
        WHERE g.id=#{id} AND m.removed_at IS NULL
        GROUP BY u.id,g.id,m.id ORDER BY m.joined_at DESC,m.id DESC
        """)
    List<Member> members(long id);

    String CANDIDATES = """
        FROM app_user u WHERE u.enabled AND
        (LOCATE(#{keyword},u.username)>0 OR LOCATE(#{keyword},u.nickname)>0)
        AND NOT EXISTS(SELECT 1 FROM group_member m WHERE m.group_id=#{id} AND m.user_id=u.id AND m.removed_at IS NULL)
        """;

    @Select("SELECT COUNT(*) " + CANDIDATES)
    long candidateCount(long id,String keyword);

    @Select("SELECT CAST(u.id AS CHAR),u.username,u.nickname,CONCAT('/api/v1/avatars/',u.avatar_key),u.enabled,NULL,0,0 "
            + CANDIDATES + " ORDER BY u.created_at DESC,u.id DESC LIMIT #{size} OFFSET #{offset}")
    List<Member> candidates(long id,String keyword,long offset,int size);

    @Select("SELECT id FROM group_member WHERE group_id=#{id} AND user_id=#{user} AND removed_at IS NULL")
    Long active(long id,long user);

    @Insert("INSERT INTO group_member(group_id,user_id) VALUES(#{id},#{user})")
    void add(long id,long user);

    @Update("""
        UPDATE group_member SET removed_at=NULL,joined_at=CURRENT_TIMESTAMP(3),version=version+1
        WHERE group_id=#{id} AND user_id=#{user} AND removed_at IS NOT NULL
        """)
    int reactivate(long id,long user);

    @Update("UPDATE group_member SET removed_at=CURRENT_TIMESTAMP(3),version=version+1 WHERE group_id=#{id} AND user_id=#{user}")
    void remove(long id,long user);

    @Select("""
        SELECT CAST(c.id AS CHAR),CAST(c.task_id AS CHAR),CAST(c.author_id AS CHAR),
        u.nickname,CONCAT('/api/v1/avatars/',u.avatar_key),c.body,c.created_at FROM task_comment c JOIN app_user u ON u.id=c.author_id
        WHERE c.task_id=#{task} AND (#{id} IS NULL OR c.id=#{id})
        ORDER BY c.created_at DESC,c.id DESC LIMIT #{size} OFFSET #{offset}
        """)
    List<Comment> comments(long task, Long id, long offset,int size);

    @Select("SELECT COUNT(*) FROM task_comment WHERE task_id=#{task}")
    long commentCount(long task);

    @Insert("INSERT INTO task_comment(task_id,author_id,body) VALUES(#{task},#{uid},#{body})")
    void publish(long task,long uid,String body);
}
