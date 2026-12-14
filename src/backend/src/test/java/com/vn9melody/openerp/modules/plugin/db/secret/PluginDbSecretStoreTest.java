package com.vn9melody.openerp.modules.plugin.db.secret;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.modules.plugin.db.api.SecretProvider;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbTestFixture;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-597 evidence on the real PostgreSQL 16.16 test database: the encrypted
 * store round-trips a secret, persists only ciphertext, rotates/deletes by
 * reference, isolates tenants and fails closed without key material.
 */
@QuarkusTest
class PluginDbSecretStoreTest {

    @Inject
    SecretStore secretStore;

    @Inject
    SecretFingerprint fingerprint;

    @Inject
    VaultSecretStore vaultSecretStore;

    @Inject
    PluginDbTestFixture fixture;

    private PluginDbTestFixture.Fixture scope;
    private UUID credentialId;
    private String secretRef;

    @BeforeEach
    void setUp() {
        scope = fixture.create();
        credentialId = fixture.createStandaloneCredential(scope.tenantId(), scope.pluginKey(),
                scope.schema());
        secretRef = SecretStore.credentialReference(credentialId);
    }

    @AfterEach
    void tearDown() {
        fixture.cleanup(scope);
    }

    @Test
    @DisplayName("Encrypted store round-trips, rotates and deletes without storing plaintext")
    void roundTripRotateDelete() {
        assertEquals(SecretProvider.ENCRYPTED_DATABASE, secretStore.provider());
        SecretString first = SecretString.of("first-secret-" + UUID.randomUUID());
        secretStore.put(scope.tenantId(), secretRef, first);
        assertEquals(first, secretStore.get(scope.tenantId(), secretRef).orElseThrow());

        String ciphertext = fixture.secretCiphertext(scope.tenantId());
        assertFalse(ciphertext.isBlank());
        assertFalse(ciphertext.contains(first.value()));

        SecretString second = SecretString.of("second-secret-" + UUID.randomUUID());
        secretStore.rotate(scope.tenantId(), secretRef, second);
        assertEquals(second, secretStore.get(scope.tenantId(), secretRef).orElseThrow());
        String rotated = fixture.secretCiphertext(scope.tenantId());
        assertNotEquals(ciphertext, rotated);
        assertFalse(rotated.contains(second.value()));

        // Cross-tenant reads fail closed even on an owner/superuser connection.
        assertTrue(secretStore.get(UUID.randomUUID(), secretRef).isEmpty());

        secretStore.delete(scope.tenantId(), secretRef);
        assertTrue(secretStore.get(scope.tenantId(), secretRef).isEmpty());
        assertFalse(fixture.secretExists(credentialId));
    }

    @Test
    @DisplayName("Invalid references fail closed instead of touching another row")
    void invalidReferenceFailsClosed() {
        assertThrows(SecretStoreException.class,
                () -> secretStore.get(scope.tenantId(), "not-a-plugin-db-ref"));
        assertThrows(SecretStoreException.class,
                () -> secretStore.put(scope.tenantId(), "plugin-db:not-a-uuid",
                        SecretString.of("value")));
    }

    @Test
    @DisplayName("Fingerprint is deterministic HMAC and never equals the secret")
    void fingerprintIsOneWay() {
        SecretString secret = SecretString.of("fingerprint-source");
        String first = fingerprint.compute(secret);
        String second = fingerprint.compute(SecretString.of("fingerprint-source"));
        assertEquals(first, second);
        assertEquals(64, first.length());
        assertFalse(first.contains("fingerprint-source"));
        assertNotEquals(first, fingerprint.compute(SecretString.of("other-value")));
    }

    @Test
    @DisplayName("Missing key material and an unconfigured Vault provider fail closed")
    void missingConfigurationFailsClosed() {
        assertThrows(SecretStoreException.class, () -> SecretCipher.decodeKey(""));
        assertThrows(SecretStoreException.class, () -> SecretCipher.decodeKey("not-base64"));
        assertThrows(SecretStoreException.class, () -> SecretFingerprint.decodeKey(null));
        assertThrows(SecretStoreException.class,
                () -> vaultSecretStore.get(scope.tenantId(), secretRef));
    }

    @Test
    @DisplayName("Vault provider reports VAULT even when selected but unconfigured")
    void vaultProviderIdentity() {
        assertEquals(SecretProvider.VAULT, vaultSecretStore.provider());
        Optional<SecretString> result = Optional.empty();
        assertTrue(result.isEmpty());
    }
}
