package cn.studyflow.task;

import cn.studyflow.identity.*;
import jakarta.validation.Validator;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static cn.studyflow.task.TaskError.*;
import static cn.studyflow.task.TaskInput.checkVersion;
import cn.studyflow.task.TaskViews.Page;

/** 平台管理服务。读请求只返回摘要，写请求在锁内重复鉴权，角色不由调用参数决定。 */
@Service
@Transactional(readOnly=true)
class AdminService {
    private final AdminMapper db;
    private final GroupMapper members;
    private final GroupService groups;
    private final UserMapper users;
    private final SessionMapper sessions;
    private final TaskMapper tasks;
    private final PasswordEncoder passwords;
    private final Validator validator;

    AdminService(AdminMapper db,GroupMapper members,GroupService groups,UserMapper users,
                 SessionMapper sessions,TaskMapper tasks,PasswordEncoder passwords,Validator validator) {
        this.db=db;
        this.members=members;
        this.groups=groups;
        this.users=users;
        this.sessions=sessions;
        this.tasks=tasks;
        this.passwords=passwords;
        this.validator=validator;
    }

    void authorize(long actor) {
        User u=users.byId(actor);
        if (u==null || !u.enabled() || u.role()!=User.Role.ADMIN) throw GroupService.denied();
    }

    private String role(String value) {
        if (!"ADMIN".equals(value) && !"LEARNER".equals(value)) throw invalid();
        return value;
    }

    record Member(String id,String name) {}
    record Group(String id,String name,String description,String leaderId,String leaderName,boolean enabled,
                 int version,long count,long done,List<Member> members) {}

    private Group summary(AdminMapper.GroupRow g) {
        var names=members.members(Long.parseLong(g.id())).stream().map(m -> new Member(m.id(),m.nickname())).toList();
        return new Group(g.id(),g.name(),g.description(),g.leaderId(),g.leaderName(),g.enabled(),g.version(),g.count(),g.done(),names);
    }

    Group group(long actor,long id) {
        authorize(actor);
        return summary(db.groups(id,"",0,1).stream().findFirst().orElseThrow(TaskError::missing));
    }

    Object list(long actor,String kind,String keyword,String role,Boolean leader,int number,int size) {
        authorize(actor);
        if (number<1 || size<1 || size>100) throw invalid();
        String q=keyword.strip();
        long offset=(number-1L)*size;
        return switch(kind) {
            case "users" -> {
                if (role!=null) role(role);
                yield new Page<>(db.accounts(null,q,role,leader,offset,size),number,size,
                        db.userCount(null,q,role,leader));
            }
            case "groups" -> new Page<>(db.groups(null,q,offset,size).stream().map(this::summary).toList(),
                    number,size,db.groupsCount(q));
            case "categories" -> new Page<>(db.categories(null,q,offset,size),number,size,db.categoriesCount(q));
            default -> throw missing();
        };
    }

    /** 新建和编辑共享白名单。先按主键锁住有效管理员，避免两位管理员同时停用对方。
     * @param actor JWT 用户
     * @param kind 控制器限定的资源
     * @param id 新建为空，编辑为目标主键
     * @param version 编辑前版本
     * @param input 请求字段
     * @return 新版本摘要
     * @throws TaskError 权限不足、版本过期、无效成员或非法字段
     */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    Object save(long actor,String kind,Long id,String version,TaskInput input) {
        var admins=db.administrators();
        if (!admins.contains(actor)) throw GroupService.denied();
        return switch(kind) {
            case "users" -> account(actor,admins.size(),id,version,input);
            case "groups" -> saveGroup(actor,id,version,input);
            case "categories" -> category(id,version,input);
            default -> throw missing();
        };
    }

    private AdminMapper.Account account(long actor,int count,Long id,String version,TaskInput in) {
        if (id==null) {
            in.only("username","nickname","email","password","role","enabled");
            // 密码保留原始空格，与公开注册使用同一组约束。
            if (!(in.fields().get("password") instanceof String secret)) throw invalid();
            var registration=new AuthModels.Registration(in.required("username",64),in.required("email",254),secret,null);
            if (!validator.validate(registration).isEmpty()) throw invalid();
            db.create(registration.username(),in.required("nickname",64),registration.email(),
                    passwords.encode(secret),role(in.text("role")),in.flag("enabled"));
            id=tasks.insertedId();
        } else {
            in.only("nickname","role","enabled");
            User old=users.lock(id);
            if (old==null) throw missing();
            checkVersion(version,old.version());
            String next=in.has("role") ? role(in.text("role")) : old.role().name();
            boolean enabled=in.has("enabled") ? in.flag("enabled") : old.enabled();
            if ((!enabled || !next.equals("ADMIN")) && old.enabled() && old.role()==User.Role.ADMIN
                    && (id==actor || count<=1)) throw conflict("PROTECTED_ADMIN","不能停用或降级当前或最后一个有效管理员");
            db.edit(id,in.has("nickname") ? in.required("nickname",64) : old.nickname(),next,enabled);
            if (!enabled) sessions.revokeAll(id);
        }
        return db.accounts(id,"",null,null,0,1).getFirst();
    }

    /** 复用建组事务和邀请码生成。转让仅改变组长指针，不修改任何任务负责人或成员身份行。 */
    private Group saveGroup(long actor,Long id,String version,TaskInput in) {
        in.only("name","description","leaderId","enabled");
        if (id==null) {
            Long leader=in.id("leaderId");
            if (leader==null || tasks.lockUser(leader)==null) throw invalid();
            var fields=new HashMap<>(in.fields());
            fields.remove("leaderId");
            fields.remove("enabled");
            id=Long.valueOf(groups.create(leader,new TaskInput(fields)).id());
            if (!in.flag("enabled")) db.group(id,in.text("name"),in.text("description"),leader,false);
        } else {
            members.lock(id);
            var old=group(actor,id);
            checkVersion(version,old.version());
            Long leader=in.has("leaderId") ? in.id("leaderId") : Long.valueOf(old.leaderId());
            if (leader==null || (!leader.toString().equals(old.leaderId()) &&
                    (members.active(id,leader)==null || tasks.lockUser(leader)==null))) throw invalid();
            db.group(id,in.has("name") ? in.required("name",100) : old.name(),
                    in.has("description") ? in.text("description") : old.description(),leader,
                    in.has("enabled") ? in.flag("enabled") : old.enabled());
        }
        return group(actor,id);
    }

    private AdminMapper.CategoryRow category(Long id,String version,TaskInput in) {
        in.only("name","description","enabled");
        try {
            if (id==null) {
                db.createCategory(in.required("name",100),in.text("description"),in.flag("enabled"));
                id=tasks.insertedId();
            } else {
                if (db.lockCategory(id)==null) throw missing();
                var old=db.categories(id,"",0,1).getFirst();
                checkVersion(version,old.version());
                db.category(id,in.has("name") ? in.required("name",100) : old.name(),
                        in.has("description") ? in.text("description") : old.description(),
                        in.has("enabled") ? in.flag("enabled") : old.enabled());
            }
        } catch (DuplicateKeyException e) { throw conflict("DUPLICATE_CATEGORY","类别名称重复"); }
        return db.categories(id,"",0,1).getFirst();
    }
}
