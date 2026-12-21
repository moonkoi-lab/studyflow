package cn.studyflow.task;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.*;

/** 管理台仅返回业务摘要。即使管理员也不能通过管理列表获取密码、私人任务正文或邀请码。 */
@Mapper
interface AdminMapper {
    record Account(String id,String username,String nickname,String role,boolean enabled,
                   Instant createdAt,int version,boolean isLeader) {}
    record GroupRow(String id,String name,String description,String leaderId,String leaderName,
                    boolean enabled,int version,long count,long done) {}
    record CategoryRow(String id,String name,String description,boolean enabled,int version,long count) {}

    /** 串行处理管理员降级与停用，锁内检查操作者是否仍是有效管理员。 */
    @Select("SELECT id FROM app_user WHERE enabled=1 AND role='ADMIN' ORDER BY id FOR UPDATE")
    List<Long> administrators();

    String LEADER = """
        EXISTS(SELECT 1 FROM study_group g JOIN group_member m ON g.id=m.group_id
        WHERE g.leader_id=u.id AND m.user_id=u.id AND m.removed_at IS NULL)
        """;
    String USERS = """
        FROM app_user u WHERE (#{id} IS NULL OR u.id=#{id})
        AND (LOCATE(LOWER(#{q}),LOWER(username)) OR LOCATE(LOWER(#{q}),LOWER(nickname)))
        AND (#{role} IS NULL OR role=#{role})
        AND (#{leader} IS NULL OR #{leader}=
        """ + LEADER + ")";

    @Select("SELECT COUNT(*) " + USERS)
    long userCount(Long id,String q,String role,Boolean leader);

    @Select("SELECT CAST(u.id AS CHAR),username,nickname,role,enabled,created_at,version,"
            + LEADER + USERS + " ORDER BY created_at DESC,u.id DESC LIMIT #{size} OFFSET #{offset}")
    List<Account> accounts(Long id,String q,String role,Boolean leader,long offset,int size);

    @Insert("""
        INSERT INTO app_user(username,nickname,email,password_hash,role,enabled)
        VALUES(#{username},#{nickname},#{email},#{hash},#{role},#{enabled})
        """)
    void create(String username,String nickname,String email,String hash,String role,boolean enabled);

    @Update("UPDATE app_user SET nickname=#{name},role=#{role},enabled=#{enabled},version=version+1 WHERE id=#{id}")
    void edit(long id,String name,String role,boolean enabled);

    @Select("SELECT COUNT(*) FROM study_group WHERE LOCATE(LOWER(#{q}),LOWER(name))")
    long groupsCount(String q);

    @Select("""
        SELECT CAST(g.id AS CHAR),g.name,g.description,CAST(g.leader_id AS CHAR),u.nickname,
        g.enabled,g.version,COUNT(t.id),COALESCE(SUM(t.progress=100),0)
        FROM study_group g JOIN app_user u ON g.leader_id=u.id
        LEFT JOIN study_task t ON t.group_id=g.id AND t.deleted_at IS NULL
        WHERE (#{id} IS NULL OR g.id=#{id}) AND LOCATE(LOWER(#{q}),LOWER(g.name))
        GROUP BY g.id,u.id ORDER BY g.created_at DESC,g.id DESC LIMIT #{size} OFFSET #{offset}
        """)
    List<GroupRow> groups(Long id,String q,long offset,int size);

    @Update("""
        UPDATE study_group SET name=#{name},description=#{description},leader_id=#{leader},enabled=#{enabled},
        version=version+1 WHERE id=#{id}
        """)
    void group(long id,String name,String description,long leader,boolean enabled);

    @Select("SELECT COUNT(*) FROM task_category WHERE LOCATE(LOWER(#{q}),LOWER(name))")
    long categoriesCount(String q);

    @Select("""
        SELECT CAST(c.id AS CHAR),c.name,c.description,c.enabled,c.version,COUNT(t.id)
        FROM task_category c LEFT JOIN study_task t ON t.category_id=c.id AND t.deleted_at IS NULL
        WHERE (#{id} IS NULL OR c.id=#{id}) AND LOCATE(LOWER(#{q}),LOWER(c.name))
        GROUP BY c.id ORDER BY c.created_at DESC,c.id DESC LIMIT #{size} OFFSET #{offset}
        """)
    List<CategoryRow> categories(Long id,String q,long offset,int size);

    @Select("SELECT id FROM task_category WHERE id=#{id} FOR UPDATE")
    Long lockCategory(long id);

    @Insert("INSERT INTO task_category(name,description,enabled) VALUES(#{name},#{description},#{enabled})")
    void createCategory(String name,String description,boolean enabled);

    @Update("UPDATE task_category SET name=#{name},description=#{description},enabled=#{enabled},version=version+1 WHERE id=#{id}")
    void category(long id,String name,String description,boolean enabled);
}
