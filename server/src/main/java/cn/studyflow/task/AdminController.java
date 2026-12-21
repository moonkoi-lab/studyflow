package cn.studyflow.task;

import cn.studyflow.common.ApiResponse;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** 路径白名单复用分页和版本绑定，具体写权限由服务层再次判断。 */
@RestController
@RequestMapping("/api/v1/admin")
class AdminController {
    private final AdminService service;
    AdminController(AdminService service) { this.service=service; }

    @GetMapping("/{kind:users|groups|categories}")
    ApiResponse<?> list(@AuthenticationPrincipal Jwt jwt,@PathVariable String kind,
            @RequestParam(defaultValue="") String keyword,@RequestParam(required=false) String role,
            @RequestParam(required=false) Boolean isLeader,@RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size) {
        return ApiResponse.ok(service.list(Long.parseLong(jwt.getSubject()),kind,keyword,role,isLeader,page,size));
    }

    @GetMapping("/groups/{id}")
    ApiResponse<?> group(@AuthenticationPrincipal Jwt jwt,@PathVariable long id) {
        return ApiResponse.ok(service.group(Long.parseLong(jwt.getSubject()),id));
    }

    @PostMapping("/{kind:users|groups|categories}")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<?> create(@AuthenticationPrincipal Jwt jwt,@PathVariable String kind,@RequestBody Map<String,Object> body) {
        return ApiResponse.ok(service.save(Long.parseLong(jwt.getSubject()),kind,null,null,new TaskInput(body)));
    }

    @PatchMapping("/{kind:users|groups|categories}/{id}")
    ApiResponse<?> edit(@AuthenticationPrincipal Jwt jwt,@PathVariable String kind,@PathVariable long id,
            @RequestHeader(value="If-Match",required=false) String version,@RequestBody Map<String,Object> body) {
        return ApiResponse.ok(service.save(Long.parseLong(jwt.getSubject()),kind,id,version,new TaskInput(body)));
    }
}
