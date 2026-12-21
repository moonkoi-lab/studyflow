package cn.studyflow.task;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

import static cn.studyflow.task.TaskError.*;
import static cn.studyflow.task.TaskInput.checkVersion;
import static cn.studyflow.task.TaskMapper.*;
import static cn.studyflow.task.TaskViews.*;

/** 个人与小组任务聚合服务。所有入口的 uid 均来自已验签的 JWT，管理员也不能放宽数据范围。 */
@Service
@Transactional(readOnly = true)
class TaskService {
    private final TaskMapper db;
    private final GroupService groups;
    private final GroupMapper collaboration;

    TaskService(TaskMapper db, GroupService groups, GroupMapper collaboration) {
        this.db = db;
        this.groups = groups;
        this.collaboration = collaboration;
    }

    /** 个人任务严格归属本人，小组任务必须仍在组中。写请求在读已提交隔离下先定位，再加锁复查。 */
    private Task accessible(long uid, long id, boolean write) {
        Task t = db.selectById(id);
        if (t == null) throw missing();
        if (t.groupId == null) {
            if (t.assigneeId != uid) throw missing();
            if (write) {
                lock(uid);
                t = db.selectOne(Wrappers.<Task>query().eq("id",id).last("FOR UPDATE"));
                if (t == null || t.groupId != null || t.assigneeId != uid) throw missing();
            }
        } else {
            long groupId = t.groupId;
            if (write) collaboration.lock(groupId);
            var group = groups.require(uid,groupId,false);
            if (write) {
                t = db.selectOne(Wrappers.<Task>query().eq("id",id).last("FOR UPDATE"));
                if (t == null || !Objects.equals(t.groupId,groupId)) throw missing();
                if (!group.enabled() || t.assigneeId != uid) throw GroupService.denied();
            }
        }
        return t;
    }

    private void lock(long uid) {
        if (db.lockUser(uid) == null) throw new TaskError(401,"SESSION_INVALID","请重新登录");
    }
    private Map<Long,List<String>> links(long uid) {
        return db.links(uid).stream().collect(Collectors.groupingBy(Link::taskId,
                Collectors.mapping(Link::tagId,Collectors.toList())));
    }
    private List<Task> rows(long uid) {
        return db.selectList(Wrappers.<Task>query().eq("assignee_id",uid).isNull("group_id")
                .orderByDesc("created_at","id"));
    }
    /** 先按用户限定 SQL，再批量装配当页子项。LIMIT 只使用校验后的整数，不接受原始字符串。 */
    Page<Detail> list(long uid, TaskQuery q) {
        int number = q.page()==null ? 1 : q.page();
        int size = q.size()==null ? 20 : q.size();
        if (number<1 || size<1 || size>100) throw invalid();
        var query = q.criteria(uid,LocalDate.now(TaskQuery.ZONE));
        long total = db.selectCount(query);
        if (q.scope().equals("week")) query.orderByAsc("due_date","due_time IS NULL","due_time");
        query.orderByDesc("created_at","id").last("LIMIT " + size + " OFFSET " + (number-1L)*size);
        return new Page<>(details(uid,db.selectList(query)),number,size,total);
    }
    private List<Detail> details(long uid, List<Task> rows) {
        if (rows.isEmpty()) return List.of();
        var links = links(uid);
        var ids = rows.stream().filter(t -> t.groupId != null).map(Task::getId).toList();
        Map<Long,GroupMapper.Assignment> assignments = ids.isEmpty() ? Map.of()
                : collaboration.assignments(ids).stream().collect(Collectors.toMap(GroupMapper.Assignment::taskId,a -> a));
        var steps = db.pageSteps(rows.stream().map(Task::getId).toList()).stream()
                .collect(Collectors.groupingBy(s -> s.taskId));
        return rows.stream().map(t -> view(t,links.getOrDefault(t.id,List.of()),
                steps.getOrDefault(t.id,List.of()),assignments.get(t.id),uid)).toList();
    }
    Map<LocalDate,List<Detail>> calendar(long uid, LocalDate from, LocalDate to) {
        var query = new TaskQuery("all",null,null,null,null,null,from,to,null,null);
        var rows = db.selectList(query.criteria(uid,LocalDate.now(TaskQuery.ZONE),true)
                .orderByAsc("due_date","due_time IS NULL","due_time","id"));
        return details(uid,rows).stream().collect(Collectors.groupingBy(Detail::dueDate,TreeMap::new,
                Collectors.toList()));
    }
    /** 普通角标统计未完成项，归档入口统计各自全集。 */
    Map<String,Long> counts(long uid) {
        var today = LocalDate.now(TaskQuery.ZONE);
        var counts = new LinkedHashMap<String,Long>();
        var links = links(uid);
        var views = List.of("all","today","tomorrow","week","completed","inbox","trash");
        views.forEach(v -> counts.put(v,0L));
        db.lists(uid).forEach(l -> counts.put("list-"+l.id(),0L));
        db.tags(uid).forEach(l -> counts.put("tag-"+l.id(),0L));
        for (Task t : rows(uid)) {
            if (t.deletedAt != null || t.progress == 100) {
                counts.merge(t.deletedAt != null ? "trash":"completed",1L,Long::sum);
                continue;
            }
            for (String v : views) if (TaskQuery.inView(t,v,today)) counts.merge(v,1L,Long::sum);
            if (t.listId != null) counts.merge("list-"+t.listId,1L,Long::sum);
            for (String tag : links.getOrDefault(t.id,List.of())) counts.merge("tag-"+tag,1L,Long::sum);
        }
        var assigned = new TaskQuery("assigned",null,null,null,null,null,null,null,null,null);
        counts.put("assigned",db.selectCount(assigned.criteria(uid,today).lt("progress",100)));
        return counts;
    }
    Detail detail(long uid, long id) {
        Task t = accessible(uid,id,false);
        if (t.deletedAt != null) throw missing();
        return details(uid,List.of(t)).getFirst();
    }
    Page<RecordView> history(long uid, long id, int number, int size) {
        if (accessible(uid,id,false).deletedAt != null) throw missing();
        return page(db.history(id),number,size,h -> new RecordView(h.id(),Long.toString(id),h.actorId(),
                h.fromProgress(),h.toProgress(),h.note(),utc(h.time())));
    }
    List<Category> categories() { return db.categories(); }
    List<LabelView> labels(long uid, boolean list) {
        return (list ? db.lists(uid) : db.tags(uid)).stream().map(LabelView::new).toList();
    }
    private LabelView label(long uid, boolean list, long id) {
        return labels(uid,list).stream().filter(l -> l.id().equals(Long.toString(id)))
                .findFirst().orElseThrow(TaskError::missing);
    }
    private String name(String value, boolean list) {
        String normalized = list ? value.strip() : value.strip().replaceFirst("^#+","").strip();
        if (normalized.isBlank() || normalized.length()>100) throw invalid();
        return normalized;
    }

    /** 标签改名会让旧草稿的 tagNames 失效，同步递增关联任务版本避免旧名称被重新创建。 */
    @Transactional
    LabelView saveLabel(long uid, boolean list, Long id, String version, TaskInput body) {
        lock(uid);
        if (list) body.only("name","color"); else body.only("name");
        LabelView old = id == null ? null : label(uid,list,id);
        if (old != null) checkVersion(version,old.version());
        String title = old != null && !body.has("name") ? old.name() : name(body.required("name",100),list);
        String color = body.has("color") ? body.required("color",7) : old==null?"#2372F7":old.color();
        if (list && !color.matches("#[a-fA-F0-9]{6}")) throw invalid();
        try {
            if (id == null) {
                if (list) db.addList(uid,title,color); else db.addTag(uid,title);
                id = db.insertedId();
            } else if (list) db.editList(uid,id,title,color);
            else {
                db.touchTagged(uid,id);
                db.editTag(uid,id,title);
            }
        } catch (DuplicateKeyException ex) {
            throw conflict("DUPLICATE","名称已存在");
        }
        return label(uid,list,id);
    }

    /** 清单先移除所有外键，标签依靠 task_tag 级联解除。两种操作均保留任务。 */
    @Transactional
    void deleteLabel(long uid, boolean list, long id, String version) {
        lock(uid);
        checkVersion(version,label(uid,list,id).version());
        if (list) {
            db.detachList(uid,id);
            db.deleteList(uid,id);
        } else {
            db.touchTagged(uid,id);
            db.deleteTag(uid,id);
        }
    }
    private void fields(long uid, Task t, TaskInput body) {
        body.only("title","description","categoryId","listId","dueDate","dueTime","steps","tagNames");
        if (t.id == null || body.has("title")) t.title = body.required("title",255);
        if (body.has("description")) t.description = body.text("description");
        if (body.has("categoryId")) {
            Long next = body.id("categoryId");
            if (next != null && !next.equals(t.categoryId) && !Boolean.TRUE.equals(db.enabled(next))) throw invalid();
            t.categoryId = next;
        }
        if (body.has("listId")) {
            t.listId = body.id("listId");
            if (t.listId != null) label(uid,true,t.listId);
        }
        try {
            if (body.has("dueDate")) {
                String date = body.text("dueDate");
                t.dueDate = date == null ? null : LocalDate.parse(date);
                if (t.dueDate == null) t.dueTime = null;
                else if (t.dueDate.getYear()<1000 || t.dueDate.getYear()>9999) throw invalid();
            }
            if (body.has("dueTime")) {
                String time = body.text("dueTime");
                if (time != null && (t.dueDate == null || time.length()!=5)) throw invalid();
                t.dueTime = time == null ? null : LocalTime.parse(time);
            }
        } catch (DateTimeException e) { throw invalid(); }
    }
    /** 仅在本人的命名空间按名称解析标签。客户端不能传别人的 tagId 写关联。 */
    private void setTags(long uid, long task, TaskInput body) {
        if (!body.has("tagNames")) return;
        var names = new LinkedHashSet<String>();
        for (Object raw : body.array("tagNames")) {
            if (!(raw instanceof String value)) throw invalid();
            names.add(name(value,false));
        }
        var existing = new HashMap<String,Long>();
        for (var tag : db.tags(uid)) existing.put(tag.name(),Long.valueOf(tag.id()));
        db.unlink(task);
        for (String key : names) {
            Long id = existing.get(key);
            if (id == null) {
                db.addTag(uid,key);
                id = db.insertedId();
            }
            db.link(task,id);
        }
    }

    /**
     * 新建时直接计算初值，不伪造一次由 0 开始的进度变化。
     * @param uid 已认证的创建人，也是个人任务的唯一负责人
     * @param body 前端草稿，不包含所有者与初始进度
     * @return 回读生成的主键、标签、子项及版本
     * @throws TaskError 分类无效、子项越权或内容不合法时撤销本次创建
     */
    @Transactional
    Detail create(long uid, TaskInput body) {
        lock(uid);
        Task t = new Task();
        t.creatorId = t.assigneeId = uid;
        fields(uid,t,body);
        var steps = TaskProgress.replace(List.of(),body);
        TaskProgress.recalculate(t,steps);
        if (t.progress == 100) t.completedAt = LocalDateTime.now(ZoneOffset.UTC);
        db.insert(t);
        persist(t,List.of(),steps);
        setTags(uid,t.id,body);
        return detail(uid,t.id);
    }

    private void persist(Task task, List<Step> old, List<Step> steps) {
        Set<Long> kept = new HashSet<>();
        int index = 0;
        for (Step s : steps) {
            s.taskId = task.id;
            s.position = index++;
            if (s.id == null) db.insertStep(s);
            else {
                kept.add(s.id);
                db.updateStep(s);
            }
        }
        for (Step s : old) if (!kept.contains(s.id)) db.deleteStep(task.id,s.id);
    }

    /** 所有任务变更共用版本、事务与权限边界，controller 决定命令类型。
     * @param uid 安全上下文的用户
     * @param id 任务主键
     * @param version 带引号的 If-Match
     * @param op 对应 HTTP 资源的操作
     * @param stepId 单项操作时的子项主键
     * @param body 已解析的请求字段
     * @return 最新详情、删除回执或空值
     * @throws TaskError 版本冲突、不可访问或参数错误，事务回滚
     */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    Object change(long uid, long id, String version, Operation op, Long stepId, TaskInput body) {
        var t = accessible(uid,id,true);
        if (t.groupId != null) {
            if (op == Operation.CHANGE_STEP) body.only("done");
            else if (op != Operation.COMPLETE && op != Operation.PROGRESS) throw GroupService.denied();
        }
        checkVersion(version,t.version);
        boolean archived = op == Operation.RESTORE || op == Operation.PURGE;
        if (archived != (t.deletedAt != null)) throw missing();
        if (op == Operation.PURGE) {
            db.deleteById(id);
            return null;
        }
        int before = t.progress;
        String note = null;
        var original = db.steps(id);
        var steps = new ArrayList<>(original);
        switch (op) {
            case DELETE -> t.deletedAt = LocalDateTime.now(ZoneOffset.UTC);
            case RESTORE -> t.deletedAt = null;
            case EDIT -> {
                if (before == 100) throw conflict("COMPLETED","请先恢复未完成");
                fields(uid,t,body);
                setTags(uid,id,body);
                if (body.has("steps")) {
                    steps = TaskProgress.replace(original,body);
                    t.reopenProgress = null;
                }
            }
            case ADD_STEP, CHANGE_STEP, DROP_STEP -> TaskProgress.step(t,steps,op,stepId,body);
            case COMPLETE -> TaskProgress.complete(t,steps,body);
            case PROGRESS -> {
                body.only("progress","note");
                note = body.text("note");
                int next = body.percent();
                if (next != before && !steps.isEmpty()) throw conflict("AUTO_PROGRESS","请通过学习子项更新进度");
                if (next == before && body.has("note")) {
                    var history = db.history(id);
                    if (!history.isEmpty() && history.getFirst().toProgress()==before)
                        db.note(id,history.getFirst().id(),note);
                    else t.progressNote = note;
                } else if (next != before) {
                    t.reopenProgress = next == 100 ? before : null;
                    t.progress = next;
                }
            }
            default -> throw invalid();
        }
        if (op == Operation.COMPLETE || op == Operation.EDIT && body.has("steps")
                || op == Operation.ADD_STEP || op == Operation.CHANGE_STEP || op == Operation.DROP_STEP) {
            TaskProgress.recalculate(t,steps);
            persist(t,original,steps);
        }
        t.version++;
        if (before != t.progress) {
            t.completedAt = t.progress == 100 ? LocalDateTime.now(ZoneOffset.UTC) : null;
            t.progressNote = null;
            db.log(t,before,note);
        }
        db.updateById(t);
        if (op == Operation.DELETE) return Map.of("id",id(t.id),"deletedAt",utc(t.deletedAt),"version",t.version);
        return detail(uid,id);
    }
    Page<Detail> groupTasks(long uid,long groupId,int number,int size) {
        groups.require(uid,groupId,false);
        if (number<1 || size<1 || size>100) throw invalid();
        var query=Wrappers.<Task>query().eq("group_id",groupId).isNull("deleted_at");
        long total=db.selectCount(query);
        query.orderByDesc("created_at","id").last("LIMIT "+size+" OFFSET "+(number-1L)*size);
        return new Page<>(details(uid,db.selectList(query)),number,size,total);
    }

    /** 分配只插入一个主任务。组锁保护成员资格，账号锁保护启用状态。
     * @param uid 登录组长
     * @param groupId 目标组
     * @param input 单个负责人及任务草稿
     * @return 包含新子项的任务详情
     * @throws TaskError 非组长、负责人无效或预填进度
     */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    Detail assign(long uid,long groupId,TaskInput input) {
        collaboration.lock(groupId);
        groups.require(uid,groupId,true);
        input.only("assigneeId","title","description","categoryId","dueDate","dueTime","steps");
        Long user=input.id("assigneeId");
        if (user==null || collaboration.active(groupId,user)==null || db.lockUser(user)==null) throw invalid();
        var draft=new HashMap<>(input.fields());
        draft.remove("assigneeId");
        Task task=new Task();
        task.groupId=groupId;
        task.creatorId=uid;
        task.assigneeId=user;
        fields(uid,task,new TaskInput(draft));
        var steps=TaskProgress.replace(List.of(),input);
        if (steps.stream().anyMatch(s -> s.done)) throw invalid();
        db.insert(task);
        persist(task,List.of(),steps);
        return detail(uid,task.id);
    }

    record CommentView(String id,String taskId,String authorId,String nickname,String avatar,String body,Instant createdAt) {
        CommentView(GroupMapper.Comment c) {
            this(c.id(),c.taskId(),c.authorId(),c.nickname(),c.avatar(),c.body(),utc(c.createdAt()));
        }
    }

    Page<CommentView> comments(long uid,long task,int number,int size) {
        if (accessible(uid,task,false).deletedAt!=null) throw missing();
        if (number<1 || size<1 || size>100) throw invalid();
        var rows=collaboration.comments(task,null,(number-1L)*size,size);
        return new Page<>(rows.stream().map(CommentView::new).toList(),number,size,collaboration.commentCount(task));
    }

    /** 评论作者只来自认证上下文，写入前按更新进度的同一规则检查负责人和组状态。 */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    CommentView publish(long uid,long task,TaskInput input) {
        if (accessible(uid,task,true).deletedAt!=null) throw missing();
        input.only("body");
        collaboration.publish(task,uid,input.required("body",65535));
        return new CommentView(collaboration.comments(task,db.insertedId(),0,1).getFirst());
    }

    enum Operation { EDIT, DELETE, RESTORE, PURGE, ADD_STEP, CHANGE_STEP, DROP_STEP, COMPLETE, PROGRESS }
}
