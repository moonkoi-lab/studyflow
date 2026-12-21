package cn.studyflow.task;

import java.time.*;
import java.util.List;
import org.apache.ibatis.annotations.*;

/** 只返回聚合值，避免将全站明细或其他用户的任务内容发送到前端。 */
@Mapper
interface StatisticsMapper {
    record Counts(long total,long done,long active,long pending) {}
    record Bucket(String id,String name,long total,long done) {}
    record Day(LocalDate date,long count) {}

    String COUNTS="""
        SELECT COUNT(*),COUNT(CASE WHEN progress=100 THEN 1 END),
        COUNT(CASE WHEN progress BETWEEN 1 AND 99 THEN 1 END),
        COUNT(CASE WHEN progress=0 THEN 1 END) FROM study_task t WHERE t.deleted_at IS NULL
        """;
    String PERSONAL="""
         AND t.assignee_id=#{uid} AND t.group_id IS NULL
         AND (t.progress<100 OR (t.completed_at>=#{start} AND t.completed_at<#{end}))
        """;

    @Select(COUNTS+PERSONAL)
    Counts personal(long uid,LocalDateTime start,LocalDateTime end);

    /** 数据库存 UTC，先用原列做范围过滤，再转为上海自然日分桶，避免过滤列套函数。 */
    @Select("""
        SELECT DATE(DATE_ADD(completed_at, INTERVAL 8 HOUR)),COUNT(*) FROM study_task
        WHERE assignee_id=#{uid} AND group_id IS NULL AND deleted_at IS NULL AND progress=100
        AND completed_at>=#{start} AND completed_at<#{end}
        GROUP BY DATE(DATE_ADD(completed_at, INTERVAL 8 HOUR))
        """)
    List<Day> trend(long uid,LocalDateTime start,LocalDateTime end);

    /** 过滤条件在 ON 中，空清单也返回一行，COUNT(id) 排除空关联。 */
    @Select("""
        SELECT CAST(l.id AS CHAR),l.name,COUNT(t.id),COUNT(CASE WHEN t.progress=100 THEN 1 END)
        FROM study_list l LEFT JOIN study_task t ON t.list_id=l.id AND t.deleted_at IS NULL
        """+PERSONAL+" WHERE l.user_id=#{uid} GROUP BY l.id ORDER BY l.id")
    List<Bucket> lists(long uid,LocalDateTime start,LocalDateTime end);

    @Select(COUNTS)
    Counts platform();

    @Select("SELECT COUNT(*) FROM app_user")
    long userCount();

    @Select("SELECT COUNT(*) FROM study_group WHERE enabled=1")
    long groupCount();

    @Select("""
        SELECT CAST(g.id AS CHAR),g.name,COUNT(t.id),COUNT(CASE WHEN t.progress=100 THEN 1 END)
        FROM study_group g LEFT JOIN study_task t ON t.group_id=g.id AND t.deleted_at IS NULL
        WHERE g.enabled=1 GROUP BY g.id ORDER BY g.id
        """)
    List<Bucket> groups();
}
