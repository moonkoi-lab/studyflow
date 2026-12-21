package cn.studyflow.task;

import cn.studyflow.common.ApiResponse;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import static cn.studyflow.common.ApiResponse.ok;


/** 小组协作入口。所有操作者均来自 Security 验证的 JWT，路径参数只定位资源。 */
@RestController
@RequestMapping("/api/v1")
class GroupController {
    private final GroupService groups;
    private final TaskService tasks;

    GroupController(GroupService groups, TaskService tasks) {
        this.groups = groups;
        this.tasks = tasks;
    }

    private long uid(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }

    @GetMapping("/groups")
    ApiResponse<?> mine(@AuthenticationPrincipal Jwt jwt) {
        return ok(groups.mine(uid(jwt)));
    }

    @PostMapping("/groups")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<?> create(@AuthenticationPrincipal Jwt jwt,
            @RequestBody Map<String,Object> fields) {
        return ok(groups.create(uid(jwt), new TaskInput(fields)));
    }

    @PostMapping("/groups/join")
    ApiResponse<?> join(@AuthenticationPrincipal Jwt jwt,
            @RequestBody Map<String,Object> fields) {
        return ok(groups.join(uid(jwt), new TaskInput(fields)));
    }

    @GetMapping("/groups/{id}")
    ApiResponse<?> detail(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id) {
        return ok(groups.detail(uid(jwt), id));
    }

    @GetMapping("/groups/{id}/members")
    ApiResponse<?> members(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id) {
        return ok(groups.members(uid(jwt), id));
    }

    @GetMapping("/groups/{id}/candidates")
    ApiResponse<?> candidates(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @RequestParam(defaultValue="") String keyword,
            @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size) {
        return ok(groups.candidates(uid(jwt), id, keyword, page, size));
    }

    @PostMapping("/groups/{id}/members")
    ApiResponse<?> add(@AuthenticationPrincipal Jwt jwt,
            @RequestHeader(name="If-Match",required=false) String version,
            @PathVariable long id,
            @RequestBody Map<String,Object> fields) {
        return ok(groups.add(uid(jwt), id, version, new TaskInput(fields)));
    }

    @DeleteMapping("/groups/{id}/members/{user}")
    ApiResponse<?> remove(@AuthenticationPrincipal Jwt jwt,
            @RequestHeader(name="If-Match",required=false) String version,
            @PathVariable long id,
            @PathVariable long user) {
        return ok(groups.remove(uid(jwt), id, version, user));
    }

    @GetMapping("/groups/{id}/tasks")
    ApiResponse<?> list(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size) {
        return ok(tasks.groupTasks(uid(jwt), id, page, size));
    }

    @PostMapping("/groups/{id}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<?> assign(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @RequestBody Map<String,Object> fields) {
        return ok(tasks.assign(uid(jwt), id, new TaskInput(fields)));
    }

    @GetMapping("/tasks/{id}/comments")
    ApiResponse<?> comments(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size) {
        return ok(tasks.comments(uid(jwt), id, page, size));
    }

    @PostMapping("/tasks/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<?> publish(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @RequestBody Map<String,Object> fields) {
        return ok(tasks.publish(uid(jwt), id, new TaskInput(fields)));
    }
}
