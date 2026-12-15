package top.hcode.hoj.shiro;

import io.jsonwebtoken.Claims;
import org.apache.shiro.authc.AuthenticationToken;
import top.hcode.hoj.utils.JwtUtils;

/** Construct only from a verified signed token. Session revocation is checked per request. */
public final class JwtToken implements AuthenticationToken {
    private final String raw;
    private final String uid;
    private final transient Claims claims;

    private JwtToken(String raw, Claims claims) {
        this.raw = raw;
        this.uid = claims.getSubject();
        this.claims = claims;
    }

    static JwtToken verify(String raw, JwtUtils verifier) {
        Claims claims = verifier.getClaimByToken(raw);
        return claims == null ? null : new JwtToken(raw, claims);
    }

    String uid() { return uid; }
    Claims claims() { return claims; }
    @Override public Object getPrincipal() { return raw; }
    @Override public Object getCredentials() { return raw; }
}
