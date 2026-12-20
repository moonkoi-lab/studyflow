package cn.studyflow.security;

import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.io.IOException;
import java.security.*;
import java.security.interfaces.*;
import java.security.spec.RSAPublicKeySpec;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

/** 只允许 RS256。生产和本机密钥从应用包外读取，测试上下文单独生成短期密钥。 */
@Configuration
class TokenConfig {
    static final String ISSUER = "studyflow";
    static final String AUDIENCE = "studyflow-api";

    /** 读取 PKCS#8 私钥，未配置或密钥过短时拒绝启动。 */
    @Bean
    @Profile("!test")
    KeyPair signingKeys(@Value("${studyflow.jwt.key}") Resource file)
            throws IOException, GeneralSecurityException {
        try (var stream = file.getInputStream()) {
            var key = (RSAPrivateCrtKey) RsaKeyConverters.pkcs8().convert(stream);
            if (key == null || key.getModulus().bitLength() < 3072) {
                throw new InvalidKeyException("需要至少 3072 位 RSA 密钥");
            }
            var spec = new RSAPublicKeySpec(key.getModulus(), key.getPublicExponent());
            return new KeyPair(KeyFactory.getInstance("RSA").generatePublic(spec), key);
        }
    }

    /** 将签名工作委托给 Spring Security 使用的 Nimbus 实现。 */
    @Bean
    JwtEncoder encoder(KeyPair keys) {
        var rsa = new com.nimbusds.jose.jwk.RSAKey.Builder((RSAPublicKey) keys.getPublic()).privateKey(keys.getPrivate()).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsa)));
    }

    /** 固定验签公钥与算法，再验证时间、签发者、受众和必要标识。 */
    @Bean
    JwtDecoder decoder(KeyPair keys) {
        var decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) keys.getPublic())
                .signatureAlgorithm(SignatureAlgorithm.RS256).build();
        OAuth2TokenValidator<Jwt> required = jwt -> {
            Instant issued = jwt.getIssuedAt();
            Instant expires = jwt.getExpiresAt();
            if (issued != null && !issued.isAfter(Instant.now()) && expires != null
                    && expires.isAfter(issued) && !expires.isAfter(issued.plusSeconds(900))
                    && jwt.getAudience() != null && jwt.getAudience().contains(AUDIENCE)
                    && validId(jwt.getClaims().get("sub")) && validId(jwt.getClaims().get("sid"))) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtIssuerValidator(ISSUER),
                new JwtTimestampValidator(Duration.ZERO), required));
        return decoder;
    }

    private boolean validId(Object value) {
        if (!(value instanceof String text)) return false;
        try {
            return Long.parseLong(text) > 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
}
