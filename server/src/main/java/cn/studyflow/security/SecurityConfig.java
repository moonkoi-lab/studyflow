package cn.studyflow.security;

import cn.studyflow.common.ApiResponse;
import cn.studyflow.identity.UserService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.*;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import tools.jackson.databind.ObjectMapper;

/** 请求先经过安全过滤器，再到控制器。保持同源策略，不向任意来源开放带凭据的跨域请求。 */
@Configuration
class SecurityConfig {
    /** 使用随机盐、32 字节结果、单路并行、19 MiB 内存和两轮运算。 */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(16, 32, 1, 19456, 2);
    }

    /** 只开放明确的匿名入口，后台统一要求数据库中的 ADMIN 身份。 */
    @Bean
    SecurityFilterChain api(HttpSecurity http, UserService users, ObjectMapper json) throws Exception {
        var csrf = new CookieCsrfTokenRepository();
        csrf.setCookieCustomizer(c -> c.path("/api/v1").secure(true).httpOnly(true).sameSite("Strict"));
        AuthenticationEntryPoint unauthenticated = (request, response, error) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            write(json, response, 401, "SESSION_INVALID", "请重新登录");
        };
        AccessDeniedHandler denied = (request, response, error) -> write(json, response, 403, "FORBIDDEN",
                "无权访问或请求校验失败");

        http.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(c -> c.csrfTokenRepository(csrf))
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthenticated).accessDeniedHandler(denied))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/register", "/api/v1/login",
                                "/api/v1/refresh-token")
                        .permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.authenticationEntryPoint(unauthenticated)
                        .accessDeniedHandler(denied)
                        .jwt(j -> j.jwtAuthenticationConverter(jwt -> {
                            // JwtDecoder 已验签和校验声明。这里复核实时授权，不使用客户端角色。
                            long uid = Long.parseLong(jwt.getSubject());
                            long sid = Long.parseLong(jwt.getClaimAsString("sid"));
                            var role = users.currentRole(uid, sid);
                            return new JwtAuthenticationToken(jwt,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
                        })));
        return http.build();
    }

    // 过滤器异常不会进入 ControllerAdvice，因此在这里使用同一响应模型。
    private void write(ObjectMapper json, HttpServletResponse response, int status,
            String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), ApiResponse.error(code, message, Map.of()));
    }
}
