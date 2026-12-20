package cn.studyflow.security;

import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

/** 只签发身份和会话标识。角色每次从数据库读取，避免旧授权持续到令牌过期。 */
@Component
public class AccessTokens {
    private final JwtEncoder encoder;

    AccessTokens(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    /**
     * 生成短期访问令牌。
     * @param userId 已认证的账号
     * @param sessionId 数据库会话
     * @param now 签发时间
     * @param expires 访问截止时间，不能晚于会话截止时间
     * @return 已签名的紧凑 JWT
     * @throws JwtEncodingException 签名失败时由调用方事务回滚会话写入
     */
    public String issue(long userId, long sessionId, Instant now, Instant expires) {
        var claims = JwtClaimsSet.builder().issuer(TokenConfig.ISSUER).audience(List.of(TokenConfig.AUDIENCE))
                .subject(Long.toString(userId)).claim("sid", Long.toString(sessionId))
                .issuedAt(now).expiresAt(expires).build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
