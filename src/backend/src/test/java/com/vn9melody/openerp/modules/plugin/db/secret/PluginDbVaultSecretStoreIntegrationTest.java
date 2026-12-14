package com.vn9melody.openerp.modules.plugin.db.secret;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.SecretProvider;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-628 / AC-S21-01 / AC-S21-05 integration evidence on real
 * {@code openerp-vault} (HashiCorp Vault KV v2 at {@code http://localhost:8200}):
 *
 * <ul>
 *   <li>Store secret → read secret → cross-tenant read denied → rotate
 *       (KV v2 version increments 1 → 2) → revoke/delete metadata → read
 *       returns empty (fail-closed).</li>
 *   <li>Unreachable Vault or wrong token fails closed with
 *       {@code 503 PLUGIN_DB_SECRET_UNAVAILABLE} and never leaks the token or
 *       secret value in exception messages or stack traces.</li>
 *   <li>{@link SecretStoreRouter} delegates cleanly to {@link VaultSecretStore}
 *       when {@code openerp.plugin.db.secret.provider=VAULT}.</li>
 * </ul>
 */
class PluginDbVaultSecretStoreIntegrationTest {

    private static final String VAULT_ADDR =
            System.getProperty("s21.vault.address", "http://localhost:8200");
    private static final String VAULT_TOKEN =
            System.getProperty("s21.vault.token", "openerp-dev-vault-token");
    private static final String VAULT_MOUNT =
            System.getProperty("s21.vault.mount", "secret");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @BeforeAll
    static void assumeVaultAvailable() {
        try {
            URI uri = URI.create(VAULT_ADDR);
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(uri.getHost(),
                        uri.getPort() > 0 ? uri.getPort() : 8200), 2000);
            }
        } catch (Exception e) {
            Assumptions.assumeTrue(false, "Vault container is not reachable at " + VAULT_ADDR);
        }
    }

    @Test
    @DisplayName("Vault KV v2 stores, reads, isolates tenants, rotates versions and revokes secrets")
    void vaultKvV2StoreReadRotateRevokeLifecycle() {
        VaultSecretStore store = VaultSecretStore.create(
                MAPPER, VAULT_ADDR, VAULT_TOKEN, VAULT_MOUNT, null, 2000L);
        assertEquals(SecretProvider.VAULT, store.provider());

        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        UUID credentialId = UUID.randomUUID();
        String secretRef = SecretStore.credentialReference(credentialId);

        SecretString first = SecretString.of("vault-v1-" + UUID.randomUUID());
        SecretString second = SecretString.of("vault-v2-" + UUID.randomUUID());
        try {
            // Store (version 1)
            store.put(tenantA, secretRef, first);
            assertEquals(Optional.of(first), store.get(tenantA, secretRef));
            assertEquals(OptionalInt.of(1), store.currentVersion(secretRef));

            // Cross-tenant isolation defense-in-depth
            assertTrue(store.get(tenantB, secretRef).isEmpty(),
                    "Tenant B must not read Tenant A secret from Vault");

            // Rotate (version 2)
            store.rotate(tenantA, secretRef, second);
            assertEquals(Optional.of(second), store.get(tenantA, secretRef));
            assertEquals(OptionalInt.of(2), store.currentVersion(secretRef));

            // Revoke / permanent metadata delete
            store.delete(tenantA, secretRef);
            assertTrue(store.get(tenantA, secretRef).isEmpty(),
                    "Deleted Vault secret must fail closed as empty");
            assertTrue(store.currentVersion(secretRef).isEmpty());

            // Idempotent delete on already-deleted ref
            store.delete(tenantA, secretRef);
        } finally {
            try {
                store.delete(tenantA, secretRef);
            } catch (RuntimeException ignored) {
                // best effort
            }
        }
    }

    @Test
    @DisplayName("SecretStoreRouter delegates to VaultSecretStore when provider=VAULT")
    void secretStoreRouterDelegatesToVault() throws Exception {
        VaultSecretStore vault = VaultSecretStore.create(
                MAPPER, VAULT_ADDR, VAULT_TOKEN, VAULT_MOUNT, null, 2000L);
        SecretStoreRouter router = new SecretStoreRouter();
        setField(router, "vault", vault);
        setField(router, "providerName", "VAULT");

        UUID tenantId = UUID.randomUUID();
        String ref = SecretStore.credentialReference(UUID.randomUUID());
        SecretString secret = SecretString.of("router-vault-" + UUID.randomUUID());
        try {
            assertEquals(SecretProvider.VAULT, router.provider());
            router.put(tenantId, ref, secret);
            assertEquals(Optional.of(secret), router.get(tenantId, ref));
            router.delete(tenantId, ref);
            assertTrue(router.get(tenantId, ref).isEmpty());
        } finally {
            try {
                router.delete(tenantId, ref);
            } catch (RuntimeException ignored) {
                // best effort
            }
        }
    }

    @Test
    @DisplayName("Vault fails closed 503 when token is wrong or endpoint is down without leaking secrets")
    void vaultFailsClosedOnWrongTokenOrUnreachableAndNeverLeaksSecrets() {
        String sentinelToken = "invalid-vault-token-sentinel-987654";
        String sentinelSecret = "super-sensitive-password-sentinel-123456";
        UUID tenantId = UUID.randomUUID();
        String ref = SecretStore.credentialReference(UUID.randomUUID());

        VaultSecretStore wrongTokenStore = VaultSecretStore.create(
                MAPPER, VAULT_ADDR, sentinelToken, VAULT_MOUNT, null, 2000L);
        SecretStoreException wrongTokenError = assertThrows(SecretStoreException.class,
                () -> wrongTokenStore.put(tenantId, ref, SecretString.of(sentinelSecret)));
        assertEquals(503, wrongTokenError.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_SECRET_UNAVAILABLE, wrongTokenError.getCode());
        assertNoSecretLeak(wrongTokenError, sentinelToken, sentinelSecret);

        VaultSecretStore downStore = VaultSecretStore.create(
                MAPPER, "http://127.0.0.1:18299", sentinelToken, VAULT_MOUNT, null, 1000L);
        SecretStoreException downError = assertThrows(SecretStoreException.class,
                () -> downStore.get(tenantId, ref));
        assertEquals(503, downError.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_SECRET_UNAVAILABLE, downError.getCode());
        assertNoSecretLeak(downError, sentinelToken, sentinelSecret);

        // Path traversal ref must fail closed before reaching Vault.
        VaultSecretStore validStore = VaultSecretStore.create(
                MAPPER, VAULT_ADDR, VAULT_TOKEN, VAULT_MOUNT, null, 2000L);
        assertThrows(SecretStoreException.class,
                () -> validStore.get(tenantId, "../sys/auth"));
    }

    private static void assertNoSecretLeak(Throwable error, String token, String secret) {
        StringWriter buffer = new StringWriter();
        error.printStackTrace(new PrintWriter(buffer));
        String trace = buffer.toString();
        assertFalse(trace.contains(token), "Exception/trace must never contain the Vault token");
        assertFalse(trace.contains(secret), "Exception/trace must never contain the secret value");
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        java.lang.reflect.Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
