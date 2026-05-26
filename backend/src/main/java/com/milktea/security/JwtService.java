package com.milktea.security;

import com.milktea.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtService {

    private final JwtProperties properties;
    private final SecretKey key;

    /** 创建 JwtService 实例。 */
    public JwtService(JwtProperties properties) {
        this.properties = properties;
        byte[] bytes = properties.getSecret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            /** 处理JWT的 IllegalStateException 逻辑。 */
            throw new IllegalStateException("milktea.jwt.secret must be at least 256 bits (32 bytes)");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    /** 新建令牌。 */
    public String createToken(Long userId, String username, String role, Long branchId) {
        /** 处理JWT的 Date 逻辑。 */
        Date now = new Date();
        /** 处理JWT的 Date 逻辑。 */
        Date exp = new Date(now.getTime() + properties.getExpirationMs());
        var b = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(exp);
        if (branchId != null) {
            b.claim("branchId", branchId);
        }
        return b.signWith(key).compact();
    }

    /** 解析JWT。 */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
