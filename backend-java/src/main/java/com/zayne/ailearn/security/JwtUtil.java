package com.zayne.ailearn.security;

import com.zayne.ailearn.common.exception.AuthenticationException;
import com.zayne.ailearn.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * JWT 工具。
 *
 * <p>算法 HS256，payload 含 userId / username。
 */
@Component
public class JwtUtil {

    private final AppProperties appProperties;
    private final SecretKey key;

    public JwtUtil(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.key = Keys.hmacShaKeyFor(
                appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String createToken(Long userId, String username) {
        Duration expiry = Duration.ofMinutes(appProperties.getJwt().getExpireMinutes());
        Instant now = Instant.now();
        return Jwts.builder()
                .claim("userId", userId)
                .claim("username", username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiry)))
                .signWith(key)
                .compact();
    }

    /** 解析 token，失败抛 AuthenticationException */
    public Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            throw new AuthenticationException("登录已过期或凭证无效，请重新登录");
        }
    }

    public Long extractUserId(Claims claims) {
        Object v = claims.get("userId");
        return v == null ? null : ((Number) v).longValue();
    }
}
