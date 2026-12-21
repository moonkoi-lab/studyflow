package cn.studyflow.task;

import java.security.SecureRandom;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static cn.studyflow.task.GroupMapper.*;
import static cn.studyflow.task.TaskError.*;
import static cn.studyflow.task.TaskViews.*;

/** 成员资格只取自当前组。平台管理员和其他组的组长都没有隐式授权。 */
@Service
@Transactional(readOnly=true)
class GroupService {
    private final GroupMapper db;
    private final TaskMapper tasks;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    GroupService(GroupMapper db,TaskMapper tasks) {
        this.db=db;
        this.tasks=tasks;
    }

    List<Summary> mine(long uid) { return db.groups(uid,null); }

    /** 非成员与组不存在统一隐藏。停用组允许查历史，但不能管理。 */
    Summary require(long uid,long id,boolean manage) {
        Summary group=db.groups(uid,id).stream().findFirst().orElseThrow(TaskError::missing);
        if (manage && (!group.enabled() || !"LEADER".equals(group.myRole()))) throw denied();
        return group;
    }

    static TaskError denied() { return new TaskError(403,"FORBIDDEN","当前操作未获授权"); }

    record Detail(String id,String name,String description,String leaderId,String inviteCode,
                  boolean enabled,int version,String myRole,int memberCount,int total,int done,List<Member> members) {}

    /** 同一事务快照内读取组汇总和成员进度，避免计数与列表错位。 */
    Detail detail(long uid,long id) {
        var g=require(uid,id,false);
        return new Detail(g.id(),g.name(),g.description(),g.leaderId(),g.inviteCode(),g.enabled(),
                g.version(),g.myRole(),g.memberCount(),g.total(),g.done(),db.members(id));
    }

    List<Member> members(long uid,long id) {
        require(uid,id,false);
        return db.members(id);
    }

    Page<Member> candidates(long uid,long id,String keyword,int number,int size) {
        require(uid,id,true);
        if (number<1 || size<1 || size>100) throw invalid();
        String search=keyword.strip();
        return new Page<>(db.candidates(id,search,(number-1L)*size,size),number,size,db.candidateCount(id,search));
    }

    /** 建组与首个成员必须同时成功。邀请码冲突时依靠唯一索引拒绝并有限重试。
     * @param uid 当前账号
     * @param input 名称和可选说明
     * @return 含邀请码的组长摘要
     * @throws TaskError 参数非法或多次碰撞
     */
    @Transactional
    Summary create(long uid,TaskInput input) {
        input.only("name","description");
        for (int attempt=0;attempt<5;attempt++) {
            StringBuilder code=new StringBuilder();
            for(int i=0;i<6;i++) code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            try {
                db.create(input.required("name",100),input.text("description"),uid,code.toString());
            } catch (DuplicateKeyException collision) {
                continue;
            }
            long id=tasks.insertedId();
            db.add(id,uid);
            return require(uid,id,true);
        }
        throw conflict("CODE_BUSY","请稍后重新创建");
    }

    /** 调用方已锁组。已有离组记录只恢复资格，历史任务与评论不迁移。 */
    private void enroll(long id,long user) {
        if (tasks.lockUser(user)==null) throw invalid();
        if (db.active(id,user)!=null) throw conflict("ALREADY_MEMBER","该用户已加入小组");
        if (db.reactivate(id,user)==0) db.add(id,user);
    }

    @Transactional
    Summary join(long uid,TaskInput input) {
        input.only("inviteCode");
        String code=input.required("inviteCode",6).toUpperCase(Locale.ROOT);
        Long id=code.matches("[A-Z0-9]{6}") ? db.invited(code) : null;
        if (id==null) throw new TaskError(400,"INVALID_CODE","邀请码无效或小组已停用");
        enroll(id,uid);
        db.bump(id);
        return require(uid,id,false);
    }

    /** 批量添加按用户主键排序加锁，避免两个小组逆序添加相同账号。任一失败整批回滚。 */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    Summary add(long uid,long id,String version,TaskInput input) {
        db.lock(id);
        TaskInput.checkVersion(version,require(uid,id,true).version());
        input.only("userIds");
        var ids=new TreeSet<Long>();
        for (var item: input.array("userIds")) {
            if (!(item instanceof String s) || !ids.add(TaskInput.parseId(s))) throw invalid();
        }
        if (ids.isEmpty()) throw invalid();
        for(long user:ids) enroll(id,user);
        db.bump(id);
        return require(uid,id,true);
    }

    /** 与分配和进度修改争用同一组锁，避免检查后又被分配未完成任务。 */
    @Transactional
    Summary remove(long uid,long id,String version,long user) {
        db.lock(id);
        TaskInput.checkVersion(version,require(uid,id,true).version());
        var member=db.members(id).stream().filter(m -> m.id().equals(id(user))).findFirst().orElseThrow(TaskError::missing);
        if ("LEADER".equals(member.role())) throw denied();
        if (member.total()!=member.done()) throw conflict("MEMBER_BUSY","成员仍有未完成任务");
        db.remove(id,user);
        db.bump(id);
        return require(uid,id,true);
    }
}
