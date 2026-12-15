package top.hcode.hoj.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import top.hcode.hoj.shiro.ShiroConstant;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtils {
    private final SecretKey key;
    private final JwtParser parser;
    private final RedisUtils redis;
    private final int expire;
    private final int refresh;

    public JwtUtils(RedisUtils redis, @Value("${hoj.jwt.secret}") String secret,
                    @Value("${hoj.jwt.expire}") int expire,
                    @Value("${hoj.jwt.check-refresh-expire:${hoj.jwt.checkRefreshExpire:43200}}") int refresh) {
        byte[] bytes = Decoders.BASE64.decode(secret);
        if (bytes.length < 64) throw new IllegalArgumentException("hoj.jwt.secret requires at least 64 decoded bytes for HS512");
        this.key = Keys.hmacShaKeyFor(bytes);
        this.parser = Jwts.parser().verifyWith(key).build();
        this.redis = redis;
        this.expire = expire;
        this.refresh = refresh;
    }

    public String generateToken(String uid) {
        String cacheKey = ShiroConstant.SHIRO_TOKEN_KEY + uid;
        // Concurrent devices share an opaque id until logout or password change.
        return issue(uid, redis.getOrCreateSession(cacheKey, expire));
    }

    public String refreshToken(Claims claims) {
        // Never recreate a logged-out session during an in-flight refresh.
        return issue(claims.getSubject(), claims.get("sid", String.class));
    }

    private String issue(String uid, String sid) {
        Date now = new Date();
        String token = Jwts.builder().subject(uid).claim("sid", sid).issuedAt(now)
                .expiration(new Date(now.getTime() + expire * 1000L))
                .signWith(key, Jwts.SIG.HS512).compact();
        redis.expire(ShiroConstant.SHIRO_TOKEN_KEY + uid, expire);
        redis.set(ShiroConstant.SHIRO_TOKEN_REFRESH + uid, "1", refresh);
        return token;
    }

    public Claims getClaimByToken(String token) {
        try {
            var signed = parser.parseSignedClaims(token);
            var claims = signed.getPayload();
            if (!"HS512".equals(signed.getHeader().getAlgorithm()) || claims.getExpiration() == null
                    || claims.getSubject() == null || !(claims.get("sid") instanceof String)) return null;
            return claims;
        } catch (JwtException | IllegalArgumentException invalid) {
            return null;
        }
    }

    public boolean hasToken(Claims claims) {
        return claims.get("sid").equals(redis.get(ShiroConstant.SHIRO_TOKEN_KEY + claims.getSubject()));
    }

    public void cleanToken(String uid) {
        redis.del(ShiroConstant.SHIRO_TOKEN_KEY + uid, ShiroConstant.SHIRO_TOKEN_REFRESH + uid);
    }
}
