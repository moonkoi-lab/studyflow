package cn.studyflow.identity;

import cn.studyflow.identity.AuthModels.*;
import cn.studyflow.security.AccessTokens;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 注册、口令校验和会话生命周期。所有账号 ID 均来自数据库或验签后的主体。 */
@Service
public class UserService {
    private final UserMapper users;
    private final SessionMapper sessions;
    private final PasswordEncoder passwords;
    private final AccessTokens tokens;
    private final SecureRandom random = new SecureRandom();
    private final String dummyHash;

    UserService(UserMapper users, SessionMapper sessions, PasswordEncoder passwords, AccessTokens tokens) {
        this.users = users;
        this.sessions = sessions;
        this.passwords = passwords;
        this.tokens = tokens;
        // 不存在的账号也执行一次编码比对，避免直接返回造成明显的耗时差异。
        dummyHash = passwords.encode(randomToken());
    }

    /**
     * 固定以学习者身份注册。唯一索引负责裁决同时提交的同名请求。
     * @param input 已校验的注册字段
     * @return 新用户标识与用户名
     * @throws org.springframework.dao.DuplicateKeyException 用户名已占用
     */
    @Transactional
    public Registered register(Registration input) {
        users.insert(input.username(), input.email(), passwords.encode(input.password()), User.Role.LEARNER);
        User user = users.byName(input.username());
        return new Registered(Long.toString(user.id()), user.username());
    }

    /** 在事务外进行耗时的密码验证，避免占用连接或长时间持锁。 */
    User authenticate(Login input) {
        User user = users.byName(input.username().strip());
        boolean matched = passwords.matches(input.password(), user == null ? dummyHash : user.passwordHash());
        if (user == null || !matched) throw invalid();
        // 仅在本人提供正确密码后说明停用原因，避免仅凭用户名探知账号状态。
        if (!user.enabled()) {
            sessions.revokeAll(user.id());
            throw new DisabledException("账号已停用");
        }
        return user;
    }

    /** 再次检查账号状态和口令版本，保证校验到签发之间没有发生停用或改密。 */
    @Transactional(noRollbackFor = BadCredentialsException.class)
    Grant open(User verified) {
        User user = requireEnabled(users.lock(verified.id()));
        if (!verified.passwordHash().equals(user.passwordHash())) throw invalid();
        String raw = randomToken();
        byte[] digest = digest(raw);
        Instant deadline = Instant.now().truncatedTo(ChronoUnit.SECONDS).plus(7, ChronoUnit.DAYS);
        sessions.create(user.id(), digest, deadline);
        return grant(user, sessions.find(digest), raw);
    }

    /** 刷新不延长七天绝对期限。条件更新失败表示其他请求已经轮换或撤销。 */
    @Transactional(noRollbackFor = BadCredentialsException.class)
    Grant refresh(String raw) {
        if (raw == null || raw.length() != 43) throw invalid();
        byte[] old = digest(raw);
        var row = sessions.find(old);
        if (row == null) throw invalid();
        User user = requireEnabled(users.lock(row.userId()));
        String next = randomToken();
        if (sessions.rotate(row.id(), old, digest(next)) != 1) throw invalid();
        return grant(user, row, next);
    }

    /**
     * Bearer 认证期间重新加载数据库角色和有效状态。发现停用时保留撤销操作。
     * @param uid 来自已验证 JWT 的用户标识
     * @param sid 来自已验证 JWT 的会话标识
     * @return 当前平台角色
     * @throws BadCredentialsException 账号无效、会话不匹配或已撤销
     */
    public User.Role currentRole(long uid, long sid) {
        User user = requireEnabled(users.byId(uid));
        if (sessions.active(sid, uid) != 1) throw invalid();
        return user.role();
    }

    Profile profile(long uid) {
        return Profile.from(requireEnabled(users.byId(uid)));
    }

    void logout(long uid, long sid) {
        sessions.revoke(sid, uid);
    }

    private User requireEnabled(User user) {
        if (user == null) throw invalid();
        if (!user.enabled()) {
            sessions.revokeAll(user.id());
            throw invalid();
        }
        return user;
    }

    private Grant grant(User user, SessionMapper.Row row, String refresh) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiry = now.plusSeconds(900);
        if (expiry.isAfter(row.expiresAt())) expiry = row.expiresAt();
        if (!expiry.isAfter(now)) throw invalid();
        String jwt = tokens.issue(user.id(), row.id(), now, expiry);
        boolean admin = user.role() == User.Role.ADMIN;
        var session = new Session(Profile.from(user), List.of(admin ? "admin" : "common"),
                admin ? List.of("*:*:*") : List.of("permission:btn:add", "permission:btn:edit"), jwt, expiry);
        return new Grant(session, refresh, row.expiresAt());
    }

    private BadCredentialsException invalid() {
        return new BadCredentialsException("认证失败");
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // 刷新凭据是高熵随机数，库中只保存摘要。用户密码另走带盐的 Argon2id。
    private byte[] digest(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("缺少标准摘要算法", e);
        }
    }
}
