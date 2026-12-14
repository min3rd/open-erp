package com.vn9melody.openerp.modules.plugin.db.secret;

import com.vn9melody.openerp.modules.plugin.db.api.SecretProvider;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Encrypted-database {@link SecretStore}: the only persistence is
 * {@code core_meta.plugin_db_secret} ({@code ciphertext}, {@code nonce},
 * {@code key_version}); no plaintext, {@code secret_ref} or ciphertext is ever
 * returned to a plugin API other than the one-time connection descriptor
 * (DES-DB-S21-001 section 3.2, DES-API-S21-001 section 4.2).
 *
 * <p>Every statement sets the validated tenant GUC before touching the RLS
 * protected table. Tenant isolation is also enforced by an explicit
 * {@code tenant_id} predicate, so the store stays safe even when a deployment
 * connects with a database owner/superuser identity.</p>
 */
@ApplicationScoped
@Typed(EncryptedDatabaseSecretStore.class)
public class EncryptedDatabaseSecretStore implements SecretStore {

    private static final Logger LOG = Logger.getLogger(EncryptedDatabaseSecretStore.class);

    @Inject
    SecretCipher cipher;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    @ConfigProperty(name = "quarkus.datasource.username")
    java.util.Optional<String> username;

    @ConfigProperty(name = "quarkus.datasource.password")
    java.util.Optional<String> password;

    @Override
    public SecretProvider provider() {
        return SecretProvider.ENCRYPTED_DATABASE;
    }

    @Override
    public void put(UUID tenantId, String secretRef, SecretString secret) {
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                put(connection, tenantId, secretRef, secret);
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw map(e);
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new SecretStoreException("Secret store is unavailable", e);
        }
    }

    @Override
    public void put(Connection connection, UUID tenantId, String secretRef, SecretString secret) {
        UUID credentialId = requireCredentialId(secretRef);
        SecretCipher.EncryptedSecret encrypted = cipher.encrypt(secret.value());
        applyTenant(connection, tenantId);
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO core_meta.plugin_db_secret
                    (credential_id, tenant_id, ciphertext, nonce, key_version)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (credential_id) DO UPDATE
                   SET tenant_id = EXCLUDED.tenant_id,
                       ciphertext = EXCLUDED.ciphertext,
                       nonce = EXCLUDED.nonce,
                       key_version = EXCLUDED.key_version,
                       rotated_at = now()
                """)) {
            statement.setObject(1, credentialId);
            statement.setObject(2, tenantId);
            statement.setBytes(3, encrypted.ciphertext());
            statement.setBytes(4, encrypted.nonce());
            statement.setInt(5, encrypted.keyVersion());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw map(e);
        }
    }

    @Override
    public Optional<SecretString> get(UUID tenantId, String secretRef) {
        try (Connection connection = openConnection()) {
            return get(connection, tenantId, secretRef);
        } catch (SQLException e) {
            throw new SecretStoreException("Secret store is unavailable", e);
        }
    }

    @Override
    public Optional<SecretString> get(Connection connection, UUID tenantId, String secretRef) {
        UUID credentialId = requireCredentialId(secretRef);
        applyTenant(connection, tenantId);
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT ciphertext, nonce
                  FROM core_meta.plugin_db_secret
                 WHERE credential_id = ? AND tenant_id = ?
                """)) {
            statement.setObject(1, credentialId);
            statement.setObject(2, tenantId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                return Optional.of(SecretString.of(
                        cipher.decrypt(rows.getBytes(1), rows.getBytes(2))));
            }
        } catch (SQLException e) {
            throw map(e);
        }
    }

    @Override
    public void rotate(UUID tenantId, String secretRef, SecretString secret) {
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                rotate(connection, tenantId, secretRef, secret);
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw map(e);
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new SecretStoreException("Secret store is unavailable", e);
        }
    }

    @Override
    public void rotate(Connection connection, UUID tenantId, String secretRef, SecretString secret) {
        UUID credentialId = requireCredentialId(secretRef);
        SecretCipher.EncryptedSecret encrypted = cipher.encrypt(secret.value());
        applyTenant(connection, tenantId);
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE core_meta.plugin_db_secret
                   SET ciphertext = ?, nonce = ?, key_version = ?, rotated_at = now()
                 WHERE credential_id = ? AND tenant_id = ?
                """)) {
            statement.setBytes(1, encrypted.ciphertext());
            statement.setBytes(2, encrypted.nonce());
            statement.setInt(3, encrypted.keyVersion());
            statement.setObject(4, credentialId);
            statement.setObject(5, tenantId);
            if (statement.executeUpdate() == 0) {
                throw new SecretStoreException("Secret reference does not exist");
            }
        } catch (SQLException e) {
            throw map(e);
        }
    }

    @Override
    public void delete(UUID tenantId, String secretRef) {
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                delete(connection, tenantId, secretRef);
                connection.commit();
            } catch (SQLException e) {
                rollbackQuietly(connection);
                throw map(e);
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new SecretStoreException("Secret store is unavailable", e);
        }
    }

    @Override
    public void delete(Connection connection, UUID tenantId, String secretRef) {
        UUID credentialId = requireCredentialId(secretRef);
        applyTenant(connection, tenantId);
        try (PreparedStatement statement = connection.prepareStatement("""
                DELETE FROM core_meta.plugin_db_secret
                 WHERE credential_id = ? AND tenant_id = ?
                """)) {
            statement.setObject(1, credentialId);
            statement.setObject(2, tenantId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw map(e);
        }
    }

    private Connection openConnection() throws SQLException {
        String user = username.orElse("");
        if (user.isBlank()) {
            throw new SecretStoreException("Secret store database identity is not configured");
        }
        return DriverManager.getConnection(jdbcUrl, user, password.orElse(""));
    }

    private void applyTenant(Connection connection, UUID tenantId) {
        if (tenantId == null) {
            throw new SecretStoreException("Tenant context is required for the secret store");
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT set_config('app.current_tenant_id', ?, true)")) {
            statement.setString(1, tenantId.toString());
            statement.execute();
        } catch (SQLException e) {
            throw map(e);
        }
    }

    private UUID requireCredentialId(String secretRef) {
        return SecretStore.credentialId(secretRef)
                .orElseThrow(() -> new SecretStoreException("Secret reference is invalid"));
    }

    private SecretStoreException map(SQLException e) {
        LOG.debugf("Secret store SQL failure state=%s", e.getSQLState());
        return new SecretStoreException("Secret store operation failed", e);
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // best effort
        }
    }
}
