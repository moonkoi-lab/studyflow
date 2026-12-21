package cn.studyflow.task;

import java.util.*;
import static cn.studyflow.task.TaskError.*;
import cn.studyflow.task.TaskMapper.Step;
import cn.studyflow.task.TaskService.Operation;

/** 集中计算个人任务的子项进度和恢复快照，无数据库副作用。 */
final class TaskProgress {
    /** 空集合保持删除末项前的值。部分完成时限定 1 到 99，避免取整跨越状态边界。 */
    static void recalculate(Task task, List<Step> steps) {
        if (steps.isEmpty()) return;
        long done = steps.stream().filter(s -> s.done).count();
        int rounded = (int)Math.round(100.0 * done / steps.size());
        task.progress = done == 0 ? 0 : done == steps.size() ? 100 : Math.clamp(rounded,1,99);
    }

    /** 完整表单只能复用原主任务的子项。先检查旧 ID，防止跨任务引用和重复提交。 */
    static ArrayList<Step> replace(List<Step> old, TaskInput input) {
        var result = new ArrayList<Step>();
        if (!input.has("steps")) return result;
        Map<Long,Step> remaining = new HashMap<>();
        for (Step s : old) remaining.put(s.id,s);
        for (Object item : input.array("steps")) {
            var row = TaskInput.step(item);
            Long id = row.id("id");
            Step s = id == null ? new Step() : remaining.remove(id);
            if (s == null) throw invalid();
            s.title = row.required("title",255);
            s.done = row.flag("done");
            s.reopenPending = false;
            result.add(s);
        }
        return result;
    }

    /** 结构或勾选发生变化后旧快照不再可靠。单纯改名保留原先的恢复位置。 */
    static void step(Task t, List<Step> steps, Operation op, Long id, TaskInput body) {
        if (op == Operation.ADD_STEP) {
            body.only("title");
            var added = new Step();
            added.title = body.required("title",255);
            steps.add(added);
        } else {
            Step s = steps.stream().filter(row -> row.id.equals(id)).findFirst().orElseThrow(TaskError::missing);
            if (op == Operation.DROP_STEP) steps.remove(s);
            else {
                body.only("title","done");
                if (body.has("title")) s.title = body.required("title",255);
                if (!body.has("done") || body.flag("done") == s.done) return;
                s.done = !s.done;
            }
        }
        t.reopenProgress = null;
        steps.forEach(s -> s.reopenPending = false);
    }

    /** 一键完成只标记本次代勾的子项。自然完成没有快照，恢复时撤销最后一项。 */
    static void complete(Task t, List<Step> steps, TaskInput body) {
        body.only("completed","confirmRemaining");
        boolean done = body.flag("completed");
        if (done == (t.progress == 100)) return;
        if (steps.isEmpty()) {
            if (done) {
                t.reopenProgress = t.progress;
                t.progress = 100;
            } else {
                t.progress = Objects.requireNonNullElse(t.reopenProgress,0);
                t.reopenProgress = null;
            }
        } else if (done) {
            if (!body.has("confirmRemaining") || !body.flag("confirmRemaining"))
                throw conflict("CONFIRM_STEPS","请确认同时完成剩余子项");
            for (Step s : steps) {
                s.reopenPending = !s.done;
                s.done = true;
            }
        } else {
            if (steps.stream().noneMatch(s -> s.reopenPending)) steps.getLast().reopenPending = true;
            for (Step s : steps) {
                s.done = !s.reopenPending;
                s.reopenPending = false;
            }
        }
    }
}
