package cn.studyflow.task;

import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static cn.studyflow.task.TaskError.*;
import cn.studyflow.task.NoticeMapper.Notice;

/** GET 只预览，主动阅读单独写入。管理端预览也不改变阅读记录。 */
@Service
@Transactional(readOnly=true)
class NoticeService {
    private final NoticeMapper notices;
    private final AdminService admins;
    private final TaskMapper tasks;
    NoticeService(NoticeMapper notices,AdminService admins,TaskMapper tasks) {
        this.notices=notices;
        this.admins=admins;
        this.tasks=tasks;
    }

    TaskViews.Page<Notice> list(long uid,boolean admin,String keyword,int number,int size) {
        if (admin) admins.authorize(uid);
        if (number<1 || size<1 || size>100) throw invalid();
        var items=notices.rows(uid,admin,keyword,null,(number-1L)*size,size);
        return new TaskViews.Page<>(items,number,size,notices.count(uid,admin,keyword,null));
    }

    Notice detail(long uid,boolean admin,long id) {
        if (admin) admins.authorize(uid);
        return notices.rows(uid,admin,"",id,0,1).stream().findFirst().orElseThrow(TaskError::missing);
    }

    /** 锁住公告再复查发布状态，避免下线和新阅读交错。 */
    @Transactional
    Map<String,Object> read(long uid,long id) {
        if (notices.lock(id)==null) throw missing();
        detail(uid,false,id);
        notices.mark(uid,id);
        return Map.of("read",true,"readAt",notices.firstRead(uid,id));
    }

    /** 编辑只改标题、正文及编辑时间。下线为终态，保留原作者、发布时间和阅读历史。 */
    @Transactional
    Notice save(long uid,Long id,String version,TaskInput input) {
        Integer current=id==null ? null : notices.lock(id);
        admins.authorize(uid);
        if (id!=null) {
            if (current==null) throw missing();
            TaskInput.checkVersion(version,current);
            if (!detail(uid,true,id).status().equals("PUBLISHED")) throw conflict("WITHDRAWN","公告已下线");
        }
        if (input==null) notices.withdraw(id);
        else {
            input.only("title","body");
            String title=input.required("title",255);
            String body=input.required("body",65535);
            if (id==null) {
                notices.publish(uid,title,body);
                id=tasks.insertedId();
            } else notices.edit(id,title,body);
        }
        return detail(uid,true,id);
    }
}
