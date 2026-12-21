package cn.studyflow.identity;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** 认证输入和响应白名单。使用不同类型，避免把凭据或数据库实体返回给浏览器。 */
public final class AuthModels {
    private AuthModels() {}

    /** 只接受文档列明的字段。可选确认密码用于兼容现有前端的三字段契约。 */
    public record Registration(@NotBlank @Size(max=64) String username,
                               @NotBlank @Email @Size(max=254) String email,
                               @NotBlank @Size(min=8) String password, String confirmPassword) {
        public Registration {
            if (username != null) username = username.strip();
            if (email != null) email = email.strip();
        }

        /** 一旦提交确认值，必须和原密码完全相同。 */
        @AssertTrue
        public boolean isConfirmed() {
            return confirmPassword == null || Objects.equals(password, confirmPassword);
        }

        /** 禁止通过额外字段指定管理员或组内角色。 */
        @JsonAnySetter
        public void reject(String field, Object value) {
            throw new IllegalArgumentException("不支持的注册字段");
        }

        @Override public String toString() { return "Registration[已脱敏]"; }
    }

    /** 登录不接受外部身份作为授权依据。 */
    public record Login(@NotBlank @Size(max=64) String username, @NotBlank String password) {
        @Override public String toString() { return "Login[已脱敏]"; }
    }

    /** 使用字符串 ID 避免浏览器丢失 BIGINT 精度。 */
    public record Registered(String id, String username) {}

    /** 只暴露当前用户允许查看的字段。 */
    public record Profile(String id, String username, String nickname, String email, String avatar,
                          User.Role role, User.Status status, boolean enabled, int version) {
        static Profile from(User user) {
            return new Profile(Long.toString(user.id()), user.username(), user.nickname(), user.email(),
                    user.avatarKey()==null ? null : "/api/v1/avatars/"+user.avatarKey(), user.role(), user.enabled() ? User.Status.ENABLED : User.Status.DISABLED,
                    user.enabled(), user.version());
        }
    }

    /** 平铺个人信息以对接现有登录 VO，刷新凭据仅经 Cookie 发送。 */
    public record Session(@com.fasterxml.jackson.annotation.JsonUnwrapped Profile profile,
                          List<String> roles, List<String> permissions, String accessToken, Instant expires) {
        @Override public String toString() { return "Session[已脱敏]"; }
    }

    /** 仅在服务与控制器间传递，禁止用此对象作为 HTTP 正文。 */
    record Grant(Session session, String refresh, Instant deadline) {
        @Override public String toString() { return "Grant[已脱敏]"; }
    }
}
