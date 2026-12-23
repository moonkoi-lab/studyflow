package cn.studyflow.focus;

import cn.studyflow.task.TaskError;
import cn.studyflow.task.TaskInput;
import java.time.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static cn.studyflow.focus.FocusMapper.*;

/** 专注状态机。每次请求先按认证用户加锁，再按服务器时间结算，最后执行显式操作。 */
@Service
@Transactional
class FocusService {
    private static final long UNIT = 25 * 60_000L;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final FocusMapper db;
    private final FocusClock clock;

    FocusService(FocusMapper db,FocusClock clock) {
        this.db=db;
        this.clock=clock;
    }

    record Session(String id,int minutes,String state,long startedMs,Long endedMs,long elapsedMs,
                   long pausedMs,int version,int earned) {}
    record Snapshot(long nowMs,long todayMs,Session session,long total,List<Reward> rewards) {}

    private boolean running(Row r) { return r.state().equals("RUNNING"); }
    private boolean active(Row r) { return running(r) || r.state().equals("PAUSED"); }

    private long elapsed(Row r,long now) {
        long delta=running(r) ? Math.max(0,now-r.changedMs()) : 0;
        return Math.min(r.minutes()*60_000L,r.elapsedMs()+delta);
    }

    private Session view(Row r,long now) {
        long value=elapsed(r,now);
        long end=active(r) ? now : r.changedMs();
        return new Session(Long.toString(r.id()),r.minutes(),r.state(),r.startedMs(),active(r)?null:end,
                value,Math.max(0,end-r.startedMs()-value),r.version(),(int)(value/UNIT));
    }

    private long lock(long uid) {
        if (db.lock(uid)==null) throw TaskError.missing();
        return clock.millis();
    }

    /** 仅补齐本段穿过的阈值。迟到请求也按真实达标时刻发奖并在目标截止点封口。 */
    private Row settle(long uid,long now) {
        Row r=db.latest(uid);
        if (r==null || !running(r)) return r;
        long value=elapsed(r,now);
        for (int n=db.issued(r.id())+1;n<=value/UNIT;n++) {
            long at=r.changedMs()+n*UNIT-r.elapsedMs();
            db.issue(r.id(),n,at,ThreadLocalRandom.current().nextInt());
        }
        if (value<r.minutes()*60_000L) return r;
        transition(uid,r,"COMPLETED",r.changedMs()+value-r.elapsedMs());
        return db.latest(uid);
    }

    private void transition(long uid,Row r,String next,long at) {
        if (running(r)) db.segment(r.id(),r.changedMs(),at);
        db.change(uid,r.id(),next,at,elapsed(r,at));
    }

    /** @param uid JWT 用户
     * @return 最近会话、今天有效毫秒和最近奖励，按需补结算离线期间的进度
     */
    Snapshot state(long uid) {
        long now=lock(uid);
        return snapshot(uid,settle(uid,now),now);
    }

    private Snapshot snapshot(long uid,Row r,long now) {
        long midnight=Instant.ofEpochMilli(now).atZone(ZONE).toLocalDate().atStartOfDay(ZONE).toInstant().toEpochMilli();
        long today=db.today(uid,midnight,now);
        if (r!=null && running(r)) today+=Math.max(0,now-Math.max(midnight,r.changedMs()));
        return new Snapshot(now,today,r==null?null:view(r,now),db.total(uid),db.rewards(uid,now));
    }

    /** @param uid JWT 用户
     * @param minutes 目标分钟数
     * @param key 单次点击生成的请求标识，重试返回当前状态
     * @return 开始后的快照
     * @throws TaskError 已有未结束会话
     */
    Snapshot start(long uid,int minutes,String key) {
        long now=lock(uid);
        Row r=settle(uid,now);
        if (db.started(uid,key)>0) return snapshot(uid,r,now);
        if (r!=null && active(r)) throw TaskError.conflict("FOCUS_ACTIVE","已有专注正在进行");
        db.start(uid,key,minutes,now);
        return snapshot(uid,db.latest(uid),now);
    }

    /** @param uid JWT 用户
     * @param id 目标会话，仅允许操作自己的最近会话
     * @param action 状态转换动作
     * @param version 浏览器看到的版本，避免旧标签页覆盖新操作
     * @return 转换后的快照，重复完成不再写入
     * @throws TaskError 当前用户不可见、版本过期或状态不允许操作
     */
    Snapshot act(long uid,long id,String action,String version) {
        long now=lock(uid);
        Row r=settle(uid,now);
        if (r==null || r.id()!=id) throw TaskError.missing();
        if (r.state().equals("COMPLETED")) return snapshot(uid,r,now);
        TaskInput.checkVersion(version,r.version());
        String next=switch(action) {
            case "pause" -> running(r)?"PAUSED":null;
            case "resume" -> r.state().equals("PAUSED")?"RUNNING":null;
            case "end" -> active(r)?"ENDED":null;
            default -> null; // complete 只能由上面的时间结算成功，客户端不能强制归零。
        };
        if (next==null || now<r.changedMs()) throw TaskError.conflict("FOCUS_STATE","专注状态已变化或尚未到时");
        transition(uid,r,next,now);
        return snapshot(uid,db.latest(uid),now);
    }

    /** @param uid JWT 用户
     * @param before 上页最后的会话 ID，不含该行
     * @return 按会话 ID 倒序的个人历史，每页最多 20 行
     */
    List<Session> history(long uid,long before) {
        long now=lock(uid);
        settle(uid,now);
        return db.history(uid,before).stream().map(row->view(row,now)).toList();
    }
}
