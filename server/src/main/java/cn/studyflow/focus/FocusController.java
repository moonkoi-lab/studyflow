package cn.studyflow.focus;

import cn.studyflow.common.ApiResponse;
import cn.studyflow.task.TaskError;
import cn.studyflow.task.TaskInput;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import static cn.studyflow.common.ApiResponse.ok;
import static cn.studyflow.focus.FocusService.*;

/** 身份只来自已验证的 JWT。请求不接受用户、时长累计值或奖励数。 */
@RestController
@RequestMapping("/api/v1/focus")
class FocusController {
    private final FocusService service;
    FocusController(FocusService service) { this.service=service; }

    /** 查询专注页完整快照。 */
    @GetMapping
    ApiResponse<Snapshot> state(@AuthenticationPrincipal Jwt jwt) {
        return ok(service.state(Long.parseLong(jwt.getSubject())));
    }

    /** 限定目标时长和幂等键，拒绝多余字段。 */
    @PostMapping("/start")
    ApiResponse<Snapshot> start(@AuthenticationPrincipal Jwt jwt,@RequestBody Map<String,Object> body) {
        var input=new TaskInput(body);
        input.only("minutes","requestId");
        if (!(body.get("minutes") instanceof Integer minutes) || !Set.of(25,50,90).contains(minutes))
            throw TaskError.invalid();
        String key=input.required("requestId",36);
        if (!key.matches("[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}")) throw TaskError.invalid();
        return ok(service.start(Long.parseLong(jwt.getSubject()),minutes,key));
    }

    /** 四个动作共用版本与权限检查，是否完成以服务端时间为准。 */
    @PostMapping("/{id}/{action:pause|resume|end|complete}")
    ApiResponse<Snapshot> act(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@PathVariable String action,
            @RequestHeader(name="If-Match",required=false) String version) {
        return ok(service.act(Long.parseLong(jwt.getSubject()),id,action,version));
    }

    /** 按游标查询本人的专注历史。 */
    @GetMapping("/history")
    ApiResponse<List<Session>> history(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) Long before) {
        return ok(service.history(Long.parseLong(jwt.getSubject()),before==null?Long.MAX_VALUE:before));
    }
}
