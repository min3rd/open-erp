package com.vn9melody.openerp.modules.plugin.db.secret;

import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import jakarta.enterprise.context.ApplicationScoped;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * One-way HMAC/leak-detection fingerprint for a credential secret
 * (DES-DB-S21-001 section 3.1: {@code secret_fingerprint} must never be
 * reversible). The HMAC key comes from the deployment secret manager; a
 * missing key fails closed.
 */
@ApplicationScoped
public class SecretFingerprint {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int KEY_BYTES = 32;

    @ConfigProperty(name = "openerp.plugin.db.secret.fingerprint-key")
    java.util.Optional<String> fingerprintKeyBase64;

    @ConfigProperty(name = "openerp.plugin.db.secret.encryption-key")
    java.util.Optional<String> encryptionKeyBase64;

    @ConfigProperty(name = "openerp.security.aes-key")
    java.util.Optional<String> fallbackKeyBase64;

    private volatile SecretKeySpec key;

    public String compute(SecretString secret) {
        if (secret == null) {
            throw new SecretStoreException("Secret value is required for the fingerprint");
        }
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key());
            byte[] digest = mac.doFinal(secret.value().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (SecretStoreException e) {
            throw e;
        } catch (Exception e) {
            throw new SecretStoreException("Secret fingerprint failed", e);
        }
    }

    private SecretKeySpec key() {
        SecretKeySpec current = key;
        if (current == null) {
            synchronized (this) {
                current = key;
                if (current == null) {
                    String configured = firstNonBlank(fingerprintKeyBase64.orElse(""),
                            encryptionKeyBase64.orElse(""), fallbackKeyBase64.orElse(""));
                    current = decodeKey(configured);
                    key = current;
                }
            }
        }
        return current;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    /** Package-visible for the missing-key fail-closed test. */
    static SecretKeySpec decodeKey(String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new SecretStoreException("Secret fingerprint key is not configured");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(base64Key.trim());
        } catch (IllegalArgumentException e) {
            throw new SecretStoreException("Secret fingerprint key is not valid Base64", e);
        }
        if (decoded.length != KEY_BYTES) {
            throw new SecretStoreException("Secret fingerprint key must decode to 32 bytes");
        }
        return new SecretKeySpec(decoded, ALGORITHM);
    }
}
