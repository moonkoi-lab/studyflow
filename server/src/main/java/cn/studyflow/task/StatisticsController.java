package cn.studyflow.task;

import cn.studyflow.common.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** 个人统计只接受周期，管理入口由 Security 和服务层共同验证。 */
@RestController
@RequestMapping("/api/v1")
class StatisticsController {
    private final StatisticsService service;
    StatisticsController(StatisticsService service) { this.service=service; }

    @GetMapping("/statistics/me")
    ApiResponse<?> personal(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="7") int days) {
        return ApiResponse.ok(service.personal(Long.parseLong(jwt.getSubject()),days));
    }

    @GetMapping("/admin/overview")
    ApiResponse<?> overview(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(service.platform(Long.parseLong(jwt.getSubject()),true));
    }

    @GetMapping("/admin/statistics")
    ApiResponse<?> platform(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(service.platform(Long.parseLong(jwt.getSubject()),false));
    }
}
