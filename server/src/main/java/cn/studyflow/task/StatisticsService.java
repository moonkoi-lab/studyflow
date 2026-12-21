package cn.studyflow.task;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static cn.studyflow.task.StatisticsMapper.*;

/** 同一只读事务内读取各分区，避免边读取边完成任务导致分项与合计错位。 */
@Service
@Transactional(readOnly=true)
class StatisticsService {
    private final StatisticsMapper db;
    private final AdminService admins;
    private final NoticeMapper notices;

    StatisticsService(StatisticsMapper db,AdminService admins,NoticeMapper notices) {
        this.db=db;
        this.admins=admins;
        this.notices=notices;
    }

    private static long percent(long done,long total) {
        return total==0 ? 0 : Math.round(done*100.0/total);
    }
    record Rate(String id,String name,long total,long done,long rate) {
        Rate(Bucket row) { this(row.id(),row.name(),row.total(),row.done(),percent(row.done(),row.total())); }
    }
    record Personal(long total,long done,long active,long pending,long rate,List<Day> trend,List<Rate> lists) {}
    record Platform(long userCount,long groupCount,long total,long done,long active,long pending,long rate,
                    List<Rate> groups,List<NoticeMapper.Notice> recentAnnouncements) {}

    /** 上海日界换算为数据库 UTC。自然日运算由 LocalDate 处理闰年及跨年。
     * @param uid 当前用户，不能从查询参数指定
     * @param days 7 或 30 天，含今天
     * @return 排除组任务及垃圾桶的周期汇总
     * @throws TaskError 不支持的周期
     */
    Personal personal(long uid,int days) {
        if (days!=7 && days!=30) throw TaskError.invalid();
        LocalDate tomorrow=LocalDate.now(TaskQuery.ZONE).plusDays(1);
        LocalDate first=tomorrow.minusDays(days);
        LocalDateTime start=utc(first),end=utc(tomorrow);
        var counts=db.personal(uid,start,end);
        Map<LocalDate,Long> daily=new HashMap<>();
        for (Day day:db.trend(uid,start,end)) daily.put(day.date(),day.count());
        var trend=first.datesUntil(tomorrow).map(date -> new Day(date,daily.getOrDefault(date,0L))).toList();
        var lists=db.lists(uid,start,end).stream().map(Rate::new).toList();
        return new Personal(counts.total(),counts.done(),counts.active(),counts.pending(),
                percent(counts.done(),counts.total()),trend,lists);
    }

    static LocalDateTime utc(LocalDate date) {
        return date.atStartOfDay(TaskQuery.ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    /** 概览和统计共用同一全站口径。仅概览读取近期五条公告，统计页只返回汇总。 */
    Platform platform(long uid,boolean overview) {
        admins.authorize(uid);
        var c=db.platform();
        return new Platform(db.userCount(),db.groupCount(),c.total(),c.done(),c.active(),c.pending(),
                percent(c.done(),c.total()),overview ? List.of() : db.groups().stream().map(Rate::new).toList(),
                overview ? notices.rows(uid,true,"",null,0,5) : List.of());
    }
}
