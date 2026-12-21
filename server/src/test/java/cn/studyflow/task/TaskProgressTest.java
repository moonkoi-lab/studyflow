package cn.studyflow.task;

import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 验证自然日区间和进度边界，不依赖测试机的时钟。 */
class TaskProgressTest {
    @Test
    void roundingNeverCompletesPartialTasks() {
        Task t = new Task();
        var steps = new ArrayList<TaskMapper.Step>();
        for (int i=0; i<300; i++) steps.add(new TaskMapper.Step());
        steps.getFirst().done = true;
        TaskProgress.recalculate(t,steps);
        assertEquals(1,t.progress);
        steps.forEach(s -> s.done=true);
        steps.getLast().done=false;
        TaskProgress.recalculate(t,steps);
        assertEquals(99,t.progress);
        TaskProgress.recalculate(t,List.of());
        assertEquals(99,t.progress);
    }

    @Test
    void naturalDays() {
        Task t = new Task();
        for (LocalDate start : List.of(LocalDate.of(2027,12,30),LocalDate.of(2028,2,27))) {
            for (int i=-1;i<=7;i++) {
                t.dueDate=start.plusDays(i);
                assertEquals(i>=0 && i<7,TaskQuery.inView(t,"week",start));
                assertEquals(i==1,TaskQuery.inView(t,"tomorrow",start));
            }
        }
    }
}
