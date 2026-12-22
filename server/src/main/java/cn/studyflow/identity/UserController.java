package cn.studyflow.identity;

import cn.studyflow.common.ApiResponse;
import cn.studyflow.identity.AuthModels.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.*;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

/** 认证控制器只负责 HTTP 参数、Cookie 和安全响应，不接收当前用户 ID。 */
@RestController
@RequestMapping("/api/v1")
public class UserController {
    private static final String REFRESH = "sf_refresh";
    private final UserService users;
    private final LoginLimiter limiter;

    UserController(UserService users, LoginLimiter limiter) {
        this.users = users;
        this.limiter = limiter;
    }

    /** 取出 Spring Security 的 CSRF 令牌，浏览器使用返回的请求头名提交。 */
    @GetMapping("/csrf")
    ApiResponse<Map<String, String>> csrf(CsrfToken token) {
        return ApiResponse.ok(Map.of("headerName", token.getHeaderName(), "token", token.getToken()));
    }

    /** 注册成功后仍需单独登录。 */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<Registered> register(@Valid @RequestBody Registration input) {
        return ApiResponse.ok(users.register(input));
    }

    /** 密码正确后才区分账号停用，其他凭据错误使用统一提示。 */
    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody Login input, HttpServletRequest request) {
        if (!limiter.acquire(request.getRemoteAddr())) {
            return ResponseEntity.status(429).body(ApiResponse.error("RATE_LIMITED", "请稍后重试", Map.of()));
        }
        return respond(users.open(users.authenticate(input)));
    }

    /** 登录过期时仅凭刷新 Cookie 和 CSRF 令牌轮换，不应附带过期 Bearer。 */
    @PostMapping("/refresh-token")
    ResponseEntity<ApiResponse<Session>> refresh(@CookieValue(name=REFRESH, required=false) String raw) {
        return respond(users.refresh(raw));
    }

    /** 从安全上下文获取不可由查询参数替换的用户标识。 */
    @GetMapping("/me")
    ApiResponse<Profile> me(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(users.profile(Long.parseLong(jwt.getSubject())));
    }

    /** 撤销当前 JWT 所属会话并通知浏览器清除刷新 Cookie。 */
    @PostMapping("/logout")
    ResponseEntity<ApiResponse<Void>> logout(@AuthenticationPrincipal Jwt jwt) {
        users.logout(Long.parseLong(jwt.getSubject()), Long.parseLong(jwt.getClaimAsString("sid")));
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie("", 0)).body(ApiResponse.ok(null));
    }

    private ResponseEntity<ApiResponse<Session>> respond(Grant grant) {
        long ttl = Duration.between(Instant.now(), grant.deadline()).toSeconds();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(grant.refresh(), ttl))
                .body(ApiResponse.ok(grant.session()));
    }

    private String cookie(String value, long ttl) {
        return ResponseCookie.from(REFRESH, value).httpOnly(true).secure(true).sameSite("Strict")
                .path("/api/v1").maxAge(ttl).build().toString();
    }
}
