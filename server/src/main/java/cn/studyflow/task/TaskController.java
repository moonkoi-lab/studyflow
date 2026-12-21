package cn.studyflow.task;

import cn.studyflow.common.ApiResponse;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import static cn.studyflow.common.ApiResponse.ok;
import static cn.studyflow.task.TaskService.Operation.*;

/** Spring MVC 只绑定资源标识和业务字段。@AuthenticationPrincipal 取 Security 已验证的主体。 */
@RestController
@RequestMapping("/api/v1")
class TaskController {
    private final TaskService service;
    TaskController(TaskService service) { this.service = service; }
    private long uid(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }

    @GetMapping("/tasks")
    ApiResponse<?> tasks(@AuthenticationPrincipal Jwt jwt, @ModelAttribute TaskQuery query) {
        return ok(service.list(uid(jwt),query));
    }
    @GetMapping("/tasks/counts")
    ApiResponse<?> counts(@AuthenticationPrincipal Jwt jwt) {
        return ok(service.counts(uid(jwt)));
    }
    @GetMapping("/tasks/calendar")
    ApiResponse<?> calendar(@AuthenticationPrincipal Jwt jwt, @RequestParam LocalDate from, @RequestParam LocalDate to) {
        return ok(service.calendar(uid(jwt),from,to));
    }
    @GetMapping("/tasks/{id}")
    ApiResponse<?> detail(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return ok(service.detail(uid(jwt),id));
    }
    @GetMapping("/tasks/{id}/history")
    ApiResponse<?> history(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int size) {
        return ok(service.history(uid(jwt),id,page,size));
    }
    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<?> create(@AuthenticationPrincipal Jwt jwt, @RequestBody Map<String,Object> fields) {
        return ok(service.create(uid(jwt),new TaskInput(fields)));
    }

    @GetMapping("/categories")
    ApiResponse<?> categories() { return ok(service.categories()); }

    @GetMapping("/{kind:lists|tags}")
    ApiResponse<?> labels(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind) {
        return ok(service.labels(uid(jwt),kind.equals("lists")));
    }
    @PostMapping("/{kind:lists|tags}")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<?> addLabel(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind,
                            @RequestBody Map<String,Object> fields) {
        return ok(service.saveLabel(uid(jwt),kind.equals("lists"),null,null,new TaskInput(fields)));
    }
    @PatchMapping("/{kind:lists|tags}/{id}")
    ApiResponse<?> editLabel(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind, @PathVariable long id,
                             @RequestHeader(name="If-Match",required=false) String version,
                             @RequestBody Map<String,Object> fields) {
        return ok(service.saveLabel(uid(jwt),kind.equals("lists"),id,version,new TaskInput(fields)));
    }
    @DeleteMapping("/{kind:lists|tags}/{id}")
    ApiResponse<?> deleteLabel(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind, @PathVariable long id,
                               @RequestHeader(name="If-Match",required=false) String version) {
        service.deleteLabel(uid(jwt),kind.equals("lists"),id,version);
        return ok(null);
    }

    /** 修改基本资料、日期、标签或整组子项，版本始终指向主任务。 */
    @PatchMapping("/tasks/{id}")
    ApiResponse<?> edit(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @RequestBody Map<String,Object> fields,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,EDIT,null,new TaskInput(fields)));
    }

    /** 移入垃圾桶，版本始终指向主任务。 */
    @DeleteMapping("/tasks/{id}")
    ApiResponse<?> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,DELETE,null,new TaskInput(Map.of())));
    }

    /** 恢复已删除任务，版本始终指向主任务。 */
    @PostMapping("/tasks/{id}/restore")
    ApiResponse<?> restore(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,RESTORE,null,new TaskInput(Map.of())));
    }

    /** 永久删除本人垃圾桶任务，版本始终指向主任务。 */
    @DeleteMapping("/tasks/{id}/permanent")
    ApiResponse<?> purge(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,PURGE,null,new TaskInput(Map.of())));
    }

    /** 追加子项，版本始终指向主任务。 */
    @PostMapping("/tasks/{id}/steps")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<?> addStep(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @RequestBody Map<String,Object> fields,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,ADD_STEP,null,new TaskInput(fields)));
    }

    /** 改名或切换子项完成状态，版本始终指向主任务。 */
    @PatchMapping("/tasks/{id}/steps/{stepId}")
    ApiResponse<?> changeStep(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @PathVariable long stepId,
                          @RequestBody Map<String,Object> fields,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,CHANGE_STEP,stepId,new TaskInput(fields)));
    }

    /** 移除子项，版本始终指向主任务。 */
    @DeleteMapping("/tasks/{id}/steps/{stepId}")
    ApiResponse<?> dropStep(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @PathVariable long stepId,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,DROP_STEP,stepId,new TaskInput(Map.of())));
    }

    /** 完成或恢复未完成，版本始终指向主任务。 */
    @PutMapping("/tasks/{id}/completion")
    ApiResponse<?> complete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @RequestBody Map<String,Object> fields,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,COMPLETE,null,new TaskInput(fields)));
    }

    /** 记录进度或备注，版本始终指向主任务。 */
    @PutMapping("/tasks/{id}/progress")
    ApiResponse<?> progress(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                          @RequestBody Map<String,Object> fields,
                          @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.change(uid(jwt),id,version,PROGRESS,null,new TaskInput(fields)));
    }
}
