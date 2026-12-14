package com.vn9melody.openerp.modules.plugin.db.secret;

import com.vn9melody.openerp.modules.plugin.db.api.SecretProvider;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import java.sql.Connection;
import java.util.Optional;
import java.util.UUID;

/**
 * Secret-store SPI for plugin direct-DB credentials (ADR-S21-002 section 2.3,
 * DES-DB-S21-001 section 3.2).
 *
 * <p>The default implementation encrypts the secret with AES-256-GCM and stores
 * only ciphertext + nonce in {@code core_meta.plugin_db_secret}; a Vault-backed
 * implementation can be selected through
 * {@code openerp.plugin.db.secret.provider=VAULT}. Callers never log or persist
 * the plaintext value; {@link SecretString} redacts every string form.</p>
 *
 * <p>The {@link Connection}-aware overloads let the credential activation write
 * the credential row and the encrypted secret in the same short transaction.
 * Implementations that cannot participate in the database transaction (Vault)
 * fall back to the standalone methods.</p>
 */
public interface SecretStore {

    SecretProvider provider();

    void put(UUID tenantId, String secretRef, SecretString secret);

    Optional<SecretString> get(UUID tenantId, String secretRef);

    void rotate(UUID tenantId, String secretRef, SecretString secret);

    void delete(UUID tenantId, String secretRef);

    default void put(Connection connection, UUID tenantId, String secretRef, SecretString secret) {
        put(tenantId, secretRef, secret);
    }

    default Optional<SecretString> get(Connection connection, UUID tenantId, String secretRef) {
        return get(tenantId, secretRef);
    }

    default void rotate(Connection connection, UUID tenantId, String secretRef, SecretString secret) {
        rotate(tenantId, secretRef, secret);
    }

    default void delete(Connection connection, UUID tenantId, String secretRef) {
        delete(tenantId, secretRef);
    }

    /** Stable reference used by the encrypted database provider. */
    static String credentialReference(UUID credentialId) {
        return "plugin-db:" + credentialId;
    }

    /** Credential UUID encoded in {@link #credentialReference(UUID)}. */
    static Optional<UUID> credentialId(String secretRef) {
        if (secretRef == null || !secretRef.startsWith("plugin-db:")) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(secretRef.substring("plugin-db:".length())));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
