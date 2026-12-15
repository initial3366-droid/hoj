package top.hcode.hoj.utils;

import cn.hutool.crypto.SecureUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Read both formats during rollout. Enable writes only after all API nodes can read them. */
@Component
public final class AccountPasswords {
    private static final String PREFIX = "{pbkdf2-sha256-v1}";
    private final Pbkdf2PasswordEncoder encoder = new Pbkdf2PasswordEncoder("", 16, 600_000,
            Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    private final boolean upgrade;

    public AccountPasswords(@Value("${hoj.password.upgrade:false}") boolean upgrade) {
        this.upgrade = upgrade;
        encoder.setEncodeHashAsBase64(true);
    }

    public boolean needsUpgrade(String stored) {
        return upgrade && stored != null && stored.matches("[a-fA-F0-9]{32}");
    }

    public String encode(String raw) {
        return upgrade ? PREFIX + encoder.encode(raw) : SecureUtil.md5(raw);
    }

    public String replace(String raw, String previous) {
        return previous.startsWith(PREFIX) ? PREFIX + encoder.encode(raw) : encode(raw);
    }

    public boolean matches(String raw, String stored) {
        if (raw == null || stored == null) return false;
        if (stored.startsWith(PREFIX)) {
            String hash = stored.substring(PREFIX.length());
            return hash.matches("[a-zA-Z0-9+/]{64}") && encoder.matches(raw, hash);
        }
        return stored.length() == 32 && MessageDigest.isEqual(
                SecureUtil.md5(raw).getBytes(StandardCharsets.US_ASCII),
                stored.getBytes(StandardCharsets.US_ASCII));
    }
}
