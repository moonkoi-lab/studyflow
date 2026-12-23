package cn.studyflow.focus;

import java.util.List;
import org.apache.ibatis.annotations.*;

/** 只在服务层持有对应用户锁的事务中读写会话。子表通过会话外键确定所有者。 */
@Mapper
interface FocusMapper {
    record Row(long id, int minutes, String state, long startedMs, long changedMs, long elapsedMs, int version) {}
    record Reward(String id, int seed, int size, long earnedMs) {}

    /** 即使尚无会话，也能通过已存在的用户行串行化并发开始和结算。 */
    @Select("SELECT id FROM app_user WHERE id=#{uid} AND enabled=1 FOR UPDATE")
    Long lock(long uid);

    String SELECT = "SELECT id,minutes,state,started_ms,changed_ms,elapsed_ms,version FROM focus_session WHERE user_id=#{uid} ";
    @Select(SELECT+"ORDER BY id DESC LIMIT 1")
    Row latest(long uid);

    @Select(SELECT+"AND id < #{before} ORDER BY id DESC LIMIT 20")
    List<Row> history(long uid,long before);

    @Select("SELECT COUNT(*) FROM focus_session WHERE user_id=#{uid} AND request_id=#{key}")
    int started(long uid,String key);

    @Insert("""
        INSERT INTO focus_session(user_id,request_id,minutes,state,started_ms,changed_ms)
        VALUES(#{uid},#{key},#{minutes},'RUNNING',#{now},#{now})
        """)
    void start(long uid,String key,int minutes,long now);

    @Update("""
        UPDATE focus_session SET state=#{state},changed_ms=#{at},elapsed_ms=#{elapsed},version=version+1
        WHERE user_id=#{uid} AND id=#{id}
        """)
    void change(long uid,long id,String state,long at,long elapsed);

    @Insert("INSERT INTO focus_segment(session_id,start_ms,end_ms) VALUES(#{id},#{start},#{end})")
    void segment(long id,long start,long end);

    /** 将每段裁剪到今天，避免把昨日时长或跨午夜的暂停计入今天。 */
    @Select("""
        SELECT COALESCE(SUM(LEAST(end_ms,#{now})-GREATEST(start_ms,#{midnight})),0)
        FROM focus_segment f JOIN focus_session s ON s.id=f.session_id
        WHERE s.user_id=#{uid} AND end_ms>#{midnight} AND start_ms<#{now}
        """)
    long today(long uid,long midnight,long now);

    @Select("SELECT COUNT(*) FROM focus_reward WHERE session_id=#{id}")
    int issued(long id);

    @Insert("INSERT INTO focus_reward(session_id,ordinal_no,earned_ms,seed) VALUES(#{id},#{ordinal},#{at},#{seed})")
    void issue(long id,int ordinal,long at,int seed);

    @Select("SELECT COUNT(*) FROM focus_reward r JOIN focus_session s ON s.id=r.session_id WHERE s.user_id=#{uid}")
    long total(long uid);

    /** 终态按封口时长定档，运行中按服务端当前有效时长定档，历史尺寸不会随新会话改变。 */
    @Select("""
        SELECT CAST(r.id AS CHAR),r.seed,
          CASE WHEN effective>=5400000 THEN 160 WHEN effective>=3000000 THEN 120 ELSE 84 END AS size,r.earned_ms
        FROM focus_reward r JOIN
          (SELECT id,IF(state='RUNNING',elapsed_ms+GREATEST(0,#{now}-changed_ms),elapsed_ms) AS effective
           FROM focus_session WHERE user_id=#{uid}) s ON s.id=r.session_id
        ORDER BY r.id DESC LIMIT 64
        """)
    List<Reward> rewards(long uid,long now);
}
