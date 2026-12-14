package com.vn9melody.openerp.modules.plugin.db.secret;

import jakarta.enterprise.context.ApplicationScoped;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * AES-256-GCM envelope used by the encrypted database secret store
 * (DES-DB-S21-001 section 3.2: {@code ciphertext}/{@code nonce} columns).
 *
 * <p>The key is supplied by the deployment secret manager through
 * {@code openerp.plugin.db.secret.encryption-key}, falling back to the existing
 * {@code openerp.security.aes-key}; no key material is hardcoded. A missing or
 * malformed key fails closed with {@code PLUGIN_DB_SECRET_UNAVAILABLE}.</p>
 */
@ApplicationScoped
public class SecretCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String ALGORITHM = "AES";
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_BYTES = 32;

    @ConfigProperty(name = "openerp.plugin.db.secret.encryption-key")
    java.util.Optional<String> encryptionKeyBase64;

    @ConfigProperty(name = "openerp.security.aes-key")
    java.util.Optional<String> fallbackKeyBase64;

    @ConfigProperty(name = "openerp.plugin.db.secret.key-version", defaultValue = "1")
    int keyVersion;

    private final SecureRandom random = new SecureRandom();
    private volatile SecretKeySpec key;

    public record EncryptedSecret(byte[] ciphertext, byte[] nonce, int keyVersion) {}

    public EncryptedSecret encrypt(String plaintext) {
        if (plaintext == null) {
            throw new SecretStoreException("Secret value is required");
        }
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes(nonce);
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, nonce));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            return new EncryptedSecret(ciphertext, nonce, keyVersion);
        } catch (Exception e) {
            throw new SecretStoreException("Secret encryption failed", e);
        }
    }

    public String decrypt(byte[] ciphertext, byte[] nonce) {
        if (ciphertext == null || nonce == null) {
            throw new SecretStoreException("Secret ciphertext is incomplete");
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, nonce));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (SecretStoreException e) {
            throw e;
        } catch (Exception e) {
            throw new SecretStoreException("Secret decryption failed", e);
        }
    }

    private SecretKeySpec key() {
        SecretKeySpec current = key;
        if (current == null) {
            synchronized (this) {
                current = key;
                if (current == null) {
                    String configured = encryptionKeyBase64.orElse("");
                    if (configured.isBlank()) {
                        configured = fallbackKeyBase64.orElse("");
                    }
                    current = decodeKey(configured);
                    key = current;
                }
            }
        }
        return current;
    }

    /** Package-visible for the missing-key fail-closed test. */
    static SecretKeySpec decodeKey(String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new SecretStoreException("Secret encryption key is not configured");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(base64Key.trim());
        } catch (IllegalArgumentException e) {
            throw new SecretStoreException("Secret encryption key is not valid Base64", e);
        }
        if (decoded.length != KEY_BYTES) {
            throw new SecretStoreException("Secret encryption key must decode to 32 bytes");
        }
        return new SecretKeySpec(decoded, ALGORITHM);
    }
}
