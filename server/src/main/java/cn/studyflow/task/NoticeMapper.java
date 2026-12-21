package cn.studyflow.task;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.*;

/** 管理端和学习者端共享公告，阅读状态仅通过当前用户的关联行计算。 */
@Mapper
interface NoticeMapper {
    record Notice(String id,String title,String body,String publisher,Instant publishedAt,String status,
                  Instant updatedAt,Instant withdrawnAt,int version,boolean read) {}

    String SOURCE="""
        FROM announcement a JOIN app_user u ON u.id=a.publisher_id
        LEFT JOIN announcement_read r ON r.announcement_id=a.id AND r.user_id=#{uid}
        WHERE (#{admin} OR a.status='PUBLISHED') AND LOCATE(LOWER(#{keyword}),LOWER(a.title))
        AND (#{id} IS NULL OR a.id=#{id})
        """;

    @Select("SELECT COUNT(*) "+SOURCE)
    long count(long uid,boolean admin,String keyword,Long id);

    @Select("""
        SELECT CAST(a.id AS CHAR),a.title,a.body,u.nickname,a.published_at,a.status,
            a.edited_at,a.withdrawn_at,a.version,r.user_id IS NOT NULL
        """+SOURCE+" ORDER BY a.published_at DESC,a.id DESC LIMIT #{size} OFFSET #{offset}")
    List<Notice> rows(long uid,boolean admin,String keyword,Long id,long offset,int size);

    @Insert("INSERT INTO announcement(publisher_id,title,body,published_at) VALUES(#{uid},#{title},#{body},CURRENT_TIMESTAMP(3))")
    void publish(long uid,String title,String body);

    @Select("SELECT version FROM announcement WHERE id=#{id} FOR UPDATE")
    Integer lock(long id);

    @Update("UPDATE announcement SET title=#{title},body=#{body},version=version+1,edited_at=CURRENT_TIMESTAMP(3) WHERE id=#{id}")
    void edit(long id,String title,String body);

    @Update("UPDATE announcement SET status='WITHDRAWN',version=version+1,withdrawn_at=CURRENT_TIMESTAMP(3) WHERE id=#{id}")
    void withdraw(long id);

    /** 同一公告同一读者的重复请求保留首次时间，唯一键同时处理并发。 */
    @Insert("""
        INSERT INTO announcement_read(user_id,announcement_id) VALUES(#{uid},#{id})
        ON DUPLICATE KEY UPDATE read_at=read_at
        """)
    void mark(long uid,long id);

    @Select("SELECT read_at FROM announcement_read WHERE user_id=#{uid} AND announcement_id=#{id}")
    Instant firstRead(long uid,long id);
}
