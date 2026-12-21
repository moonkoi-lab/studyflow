package cn.studyflow.task;

import cn.studyflow.common.ApiResponse;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import static cn.studyflow.common.ApiResponse.ok;


/** 具体路径决定读取范围，客户端参数不能切换到管理视图。 */
@RestController
@RequestMapping("/api/v1")
class NoticeController {
    private final NoticeService service;
    NoticeController(NoticeService service) { this.service=service; }
    private long uid(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }

    @GetMapping("/announcements")
    ApiResponse<?> publicRows(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="") String keyword,
            @RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size) {
        return ok(service.list(uid(jwt),false,keyword.strip(),page,size));
    }

    @GetMapping("/announcements/{id}")
    ApiResponse<?> publicDetail(@AuthenticationPrincipal Jwt jwt,@PathVariable long id) {
        return ok(service.detail(uid(jwt),false,id));
    }

    @GetMapping("/admin/announcements")
    ApiResponse<?> adminRows(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="") String keyword,
            @RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size) {
        return ok(service.list(uid(jwt),true,keyword.strip(),page,size));
    }

    @GetMapping("/admin/announcements/{id}")
    ApiResponse<?> adminDetail(@AuthenticationPrincipal Jwt jwt,@PathVariable long id) {
        return ok(service.detail(uid(jwt),true,id));
    }

    @PutMapping("/announcements/{id}/read")
    ApiResponse<?> read(@AuthenticationPrincipal Jwt jwt,@PathVariable long id) {
        return ok(service.read(uid(jwt),id));
    }

    @PostMapping("/admin/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<?> publish(@AuthenticationPrincipal Jwt jwt,@RequestBody Map<String,Object> body) {
        return ok(service.save(uid(jwt),null,null,new TaskInput(body)));
    }

    @PatchMapping("/admin/announcements/{id}")
    ApiResponse<?> edit(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,
            @RequestHeader(name="If-Match",required=false) String version,@RequestBody Map<String,Object> body) {
        return ok(service.save(uid(jwt),id,version,new TaskInput(body)));
    }

    @PostMapping("/admin/announcements/{id}/withdraw")
    ApiResponse<?> withdraw(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,
            @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.save(uid(jwt),id,version,null));
    }
}
