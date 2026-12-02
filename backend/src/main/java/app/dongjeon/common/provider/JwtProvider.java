package app.dongjeon.common.provider;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

// 토큰에는 사용자 식별자만 담는다. 역할과 상태는 JwtAuthFilter 가 요청마다 DB 에서 읽는다.
@Component
public class JwtProvider {

    private final SecretKey secretKey;
    private final Long expiration;

    public JwtProvider(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}") Long expiration) {
        this.secretKey =  Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expiration = expiration;
    }

    public String generateToken(Integer userId) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("userId", userId)
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(secretKey)
                .compact();
    }

    // 남은 유효시간이 전체의 절반보다 적으면 연장 대상이다.
    public boolean needsRenewal(Claims claims) {
        long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
        return remaining < expiration / 2;
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            Claims claims = parseClaims(token);
            return claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    public Integer getUserId(Claims claims) {
        return claims.get("userId", Integer.class);
    }

}
