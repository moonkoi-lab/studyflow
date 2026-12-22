package cn.studyflow;

import cn.studyflow.security.AccessTokens;
import java.net.URI;
import java.net.http.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 仅显式执行 -Dtest=AuthenticationIT。通过真实回环 HTTP 和专用 MySQL 测试，
 * 不打印响应正文，避免失败时将凭据写入测试报告。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@Import(AuthenticationIT.AdminProbe.class)
class AuthenticationIT {
    /** 只在集成测试提供受保护资源，生产包不含此控制器。 */
    @RestController
    static class AdminProbe {
        @GetMapping("/api/v1/admin/probe")
        Map<String, Boolean> probe() { return Map.of("ok", true); }
    }

    @Value("${local.server.port}") int port;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtDecoder decoder;
    @Autowired AccessTokens tokens;

    private final HttpClient client = HttpClient.newHttpClient();
    private final String name = "it_" + UUID.randomUUID();
    private final String password = UUID.randomUUID().toString();
    private final String email = name + "@example.invalid";
    private String header;
    private String csrf;
    private String csrfCookie;
    private boolean verified;

    @BeforeEach
    void prepare() throws Exception {
        try (var connection = Objects.requireNonNull(db.getDataSource()).getConnection()) {
            assertTrue(connection.getMetaData().getURL().startsWith("jdbc:mysql://127.0.0.1:3306/studyflow_test?"));
            assertEquals("studyflow_test", connection.getCatalog());
        }
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM app_user WHERE username=?", Integer.class, name));
        verified = true;
        var response = request("csrf", null, null, null, 200);
        var data = data(response);
        header = data.get("headerName").asString();
        csrf = data.get("token").asString();
        csrfCookie = cookie(response, "XSRF-TOKEN");
    }

    @AfterEach
    void cleanup() {
        if (!verified) return;
        // 双重匹配本次随机标识和测试邮箱。先清会话，再删除本测试创建的账号。
        db.update("""
            DELETE s FROM auth_session s JOIN app_user u ON u.id=s.user_id
            WHERE u.username=? AND u.email=?
            """, name, email);
        db.update("DELETE FROM app_user WHERE username=? AND email=?", name, email);
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM app_user WHERE username=?", Integer.class, name));
    }

    private HttpResponse<String> request(String path, Map<String, String> body, String jwt,
                                         String refresh, int expected) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/" + path));
        if (jwt != null) builder.header("Authorization", "Bearer " + jwt);
        if (body != null) {
            builder.header("Content-Type", "application/json");
            // 回环测试显式发送 Secure Cookie，不降低正式配置。
            if (csrf != null) builder.header(header, csrf).header("Cookie", csrfCookie
                    + (refresh == null ? "" : "; " + refresh));
            builder.POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        }
        var result = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        if (expected > 0) assertEquals(expected, result.statusCode(), path);
        assertFalse(result.body().contains(password) || result.body().contains("$argon2")
                || result.body().contains("passwordHash") || result.body().contains("refreshToken"));
        return result;
    }

    private JsonNode data(HttpResponse<String> response) {
        return json.readTree(response.body()).get("data");
    }

    private String cookie(HttpResponse<String> response, String key) {
        String value = response.headers().allValues("set-cookie").stream()
                .filter(v -> v.startsWith(key + "=")).findFirst().orElseThrow();
        assertTrue(value.contains("HttpOnly") && value.contains("Secure") && value.contains("SameSite=Strict"));
        return value.split(";")[0];
    }

    private Map<String, String> registration() {
        return new HashMap<>(Map.of("username", name, "email", email, "password", password));
    }

    private HttpResponse<String> login(int status) throws Exception {
        return request("login", Map.of("username",name,"password",password), null,null,status);
    }

    private String token(HttpResponse<String> response) {
        return data(response).get("accessToken").asString();
    }

    @Test
    void validatesInputAndRejectsPrivilegeFields() throws Exception {
        for (var invalid : Map.of("username"," ", "email","invalid","password","short",
                "confirmPassword","different", "role","ADMIN","groupRole","LEADER").entrySet()) {
            var payload = registration();
            payload.put(invalid.getKey(),invalid.getValue());
            request("register", payload,null,null,400);
        }
        csrf = null;
        request("register", registration(), null,null,403);
    }

    @Test
    void concurrentRegistrationAndPasswordStorage() throws Exception {
        var payload = registration();
        payload.put("confirmPassword", password);
        Callable<Integer> submit = () -> request("register",payload,null,null,0).statusCode();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(submit);
            var b = pool.submit(submit);
            assertEquals(List.of(201,409), java.util.stream.Stream.of(a.get(),b.get()).sorted().toList());
        }
        String hash = db.queryForObject("SELECT password_hash FROM app_user WHERE username=?",String.class,name);
        assertTrue(hash != null && hash.startsWith("$argon2id$") && encoder.matches(password,hash));
        assertEquals("LEARNER",db.queryForObject("SELECT role FROM app_user WHERE username=?",String.class,name));
    }

    @Test
    void rejectsInvalidCredentialsAndRevokesDisabledAccounts() throws Exception {
        var missing = login(401);
        request("register",registration(),null,null,201);
        var wrong = request("login",Map.of("username",name,"password",UUID.randomUUID().toString()),null,null,401);
        var first = login(200);
        var second = login(200);
        db.update("UPDATE app_user SET enabled=0 WHERE username=?", name);
        request("me",null,token(first),null,401);
        var disabled = login(401);
        var result = json.readTree(disabled.body());
        assertEquals("ACCOUNT_DISABLED", result.get("code").asString());
        assertEquals("账号已停用，请联系管理员", result.get("message").asString());
        assertFalse(disabled.body().contains("accessToken"));
        var disabledWrong = request("login", Map.of("username", name, "password", UUID.randomUUID().toString()), null, null, 401);
        for (var response : List.of(wrong, disabledWrong)) {
            assertEquals(json.readTree(missing.body()).get("code"), json.readTree(response.body()).get("code"));
            assertEquals(json.readTree(missing.body()).get("message"),json.readTree(response.body()).get("message"));
        }
        db.update("UPDATE app_user SET enabled=1 WHERE username=?", name);
        request("me",null,token(second),null,401);
        request("refresh-token",Map.of(),null,cookie(second,"sf_refresh"),401);
    }

    @Test
    void verifiesIdentityAndRealTimeRole() throws Exception {
        request("health",null,null,null,200);
        request("me",null,null,null,401);
        request("me",null,"invalid",null,401);
        request("register",registration(),null,null,201);
        var auth = login(200);
        String access = token(auth);
        var jwt = decoder.decode(access);
        assertEquals(900, jwt.getExpiresAt().getEpochSecond()-jwt.getIssuedAt().getEpochSecond());
        assertEquals("RS256",jwt.getHeaders().get("alg"));
        assertEquals("LEARNER",data(auth).get("role").asString());
        assertEquals(name,data(request("me?userId=0",null,access,null,200)).get("username").asString());
        int i = access.lastIndexOf('.') + 1;
        String changed = access.substring(0,i) + (access.charAt(i)=='A' ? 'B':'A') + access.substring(i+1);
        request("me",null,changed,null,401);
        String expired = tokens.issue(Long.parseLong(jwt.getSubject()),Long.parseLong(jwt.getClaimAsString("sid")),
                Instant.now().minusSeconds(1800),Instant.now().minusSeconds(900));
        request("me",null,expired,null,401);
        request("admin/probe",null,access,null,403);
        db.update("UPDATE app_user SET role='ADMIN' WHERE username=?",name);
        request("admin/probe",null,access,null,200);
        String admin = token(login(200));
        request("admin/probe",null,admin,null,200);
        db.update("UPDATE app_user SET role='LEARNER' WHERE username=?",name);
        request("admin/probe",null,admin,null,403);
    }

    @Test
    void rotatesOnceAndRevokesOnlyCurrentSession() throws Exception {
        request("register",registration(),null,null,201);
        var first = login(200);
        var other = login(200);
        String raw = cookie(first,"sf_refresh");
        var rotated = request("refresh-token",Map.of(),null,raw,200);
        String next = cookie(rotated,"sf_refresh");
        assertFalse(raw.equals(next));
        request("refresh-token",Map.of(),null,raw,401);
        request("logout",Map.of(),token(rotated),null,200);
        request("me",null,token(first),null,401);
        request("me",null,token(rotated),null,401);
        request("refresh-token",Map.of(),null,next,401);
        request("me",null,token(other),null,200);
    }

    @Test
    void concurrentRefreshKeepsAbsoluteDeadline() throws Exception {
        request("register",registration(),null,null,201);
        var login = login(200);
        long sid = Long.parseLong(decoder.decode(token(login)).getClaimAsString("sid"));
        String query = "SELECT UNIX_TIMESTAMP(expires_at) FROM auth_session WHERE id=?";
        long deadline = db.queryForObject(query, Long.class, sid);
        assertTrue(Math.abs(deadline - Instant.now().getEpochSecond() - 604800) < 10);
        String raw = cookie(login, "sf_refresh");
        Callable<Integer> submit = () -> request("refresh-token",Map.of(),null,raw,0).statusCode();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(submit);
            var b = pool.submit(submit);
            assertEquals(List.of(200,401), java.util.stream.Stream.of(a.get(),b.get()).sorted().toList());
        }
        assertEquals(deadline, db.queryForObject(query,Long.class,sid));
    }
}
