package com.vn9melody.openerp.modules.plugin.db.secret;

import com.vn9melody.openerp.modules.plugin.db.api.SecretProvider;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Selects the active {@link SecretStore} from
 * {@code openerp.plugin.db.secret.provider} (default
 * {@code ENCRYPTED_DATABASE}). The router is the only bean exposed as the
 * {@link SecretStore} type, so callers do not depend on a concrete provider.
 */
@ApplicationScoped
@Typed(SecretStore.class)
public class SecretStoreRouter implements SecretStore {

    @Inject
    EncryptedDatabaseSecretStore encrypted;

    @Inject
    VaultSecretStore vault;

    @ConfigProperty(name = "openerp.plugin.db.secret.provider", defaultValue = "ENCRYPTED_DATABASE")
    String providerName;

    @Override
    public SecretProvider provider() {
        return delegate().provider();
    }

    @Override
    public void put(UUID tenantId, String secretRef, SecretString secret) {
        delegate().put(tenantId, secretRef, secret);
    }

    @Override
    public Optional<SecretString> get(UUID tenantId, String secretRef) {
        return delegate().get(tenantId, secretRef);
    }

    @Override
    public void rotate(UUID tenantId, String secretRef, SecretString secret) {
        delegate().rotate(tenantId, secretRef, secret);
    }

    @Override
    public void delete(UUID tenantId, String secretRef) {
        delegate().delete(tenantId, secretRef);
    }

    @Override
    public void put(Connection connection, UUID tenantId, String secretRef, SecretString secret) {
        if (vaultSelected()) {
            vault.put(tenantId, secretRef, secret);
        } else {
            encrypted.put(connection, tenantId, secretRef, secret);
        }
    }

    @Override
    public Optional<SecretString> get(Connection connection, UUID tenantId, String secretRef) {
        return vaultSelected()
                ? vault.get(tenantId, secretRef)
                : encrypted.get(connection, tenantId, secretRef);
    }

    @Override
    public void rotate(Connection connection, UUID tenantId, String secretRef, SecretString secret) {
        if (vaultSelected()) {
            vault.rotate(tenantId, secretRef, secret);
        } else {
            encrypted.rotate(connection, tenantId, secretRef, secret);
        }
    }

    @Override
    public void delete(Connection connection, UUID tenantId, String secretRef) {
        if (vaultSelected()) {
            vault.delete(tenantId, secretRef);
        } else {
            encrypted.delete(connection, tenantId, secretRef);
        }
    }

    private SecretStore delegate() {
        return vaultSelected() ? vault : encrypted;
    }

    private boolean vaultSelected() {
        return "VAULT".equalsIgnoreCase(providerName != null ? providerName.trim() : "");
    }
}
