package com.vn9melody.openerp.modules.plugin.db.credential;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialListItem;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialRevocation;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialRotation;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import com.vn9melody.openerp.modules.plugin.db.settings.PluginDbSettingsGate;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-597/598 evidence on the real PostgreSQL 16.16 test database:
 * DBA settings gate, issue/rotate/revoke, encrypted secret (no plaintext),
 * new-connection denial after revoke, TTL expiry, cross-tenant isolation and
 * the {@code Cache-Control: no-store} descriptor response.
 */
@QuarkusTest
class PluginDbCredentialLifecycleTest {

    @Inject
    PluginDbCredentialService credentialService;

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDbTestFixture fixture;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "quarkus.datasource.jdbc.url")
    String jdbcUrl;

    private PluginDbTestFixture.Fixture scope;

    @BeforeEach
    void setUp() {
        scope = fixture.create();
    }

    @AfterEach
    void tearDown() {
        fixture.cleanup(scope);
    }

    @Test
    @DisplayName("Issue waits for DBA settings, then activates a NOLOGIN role and returns a one-time descriptor")
    void issueWaitsForDbaSettingsThenActivates() throws Exception {
        ApiException pending = assertThrows(ApiException.class, () -> issue(scope));
        assertEquals(PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING, pending.getCode());
        assertNotNull(pending.getParams().get("settings_deadline"));

        PluginDbTestFixture.BindingInfo binding = fixture.binding(scope.tenantId(),
                scope.pluginKey());
        assertEquals("PENDING", binding.status());
        assertEquals(PluginDbSettingsStatus.PENDING_DBA.name(), binding.settingsStatus());
        assertEquals(Boolean.FALSE, fixture.roleCanLogin(binding.roleName()));
        assertEquals(1L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.LOG_SETTINGS_PENDING.name()));

        fixture.grantConnect(scope, binding.roleName());
        settingsGate.applyPendingSettings(binding.roleName());
        assertEquals(PluginDbSettingsStatus.APPLIED.name(),
                fixture.binding(scope.tenantId(), scope.pluginKey()).settingsStatus());
        assertEquals(Boolean.FALSE, fixture.roleCanLogin(binding.roleName()),
                "APPLIED must not enable LOGIN");
        assertEquals("all", fixture.roleSetting(binding.roleName(), "log_statement"));
        assertEquals("0", fixture.roleSetting(binding.roleName(), "log_parameter_max_length"));
        assertEquals("-1", fixture.roleSetting(binding.roleName(), "log_min_duration_statement"));

        PluginDbConnectionDescriptor descriptor = issue(scope);
        assertEquals("1.0", descriptor.contractVersion());
        assertEquals(scope.tenantId(), descriptor.tenantId());
        assertEquals(scope.pluginKey(), descriptor.pluginKey());
        assertEquals(binding.roleName(), descriptor.role());
        assertEquals(1, descriptor.generation());
        assertEquals(PluginDbSettingsStatus.APPLIED, descriptor.settingsStatus());
        assertNotNull(descriptor.primary().password());
        assertEquals(SecretString.REDACTED, descriptor.primary().password().toString());
        assertFalse(descriptor.toString().contains(descriptor.primary().password().value()));
        assertEquals(Boolean.TRUE, fixture.roleCanLogin(binding.roleName()));
        assertEquals(1L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.ISSUE.name()));

        // A real direct connection succeeds with the generated credential.
        try (Connection direct = DriverManager.getConnection(jdbcUrl, descriptor.role(),
                descriptor.primary().password().value())) {
            try (Statement statement = direct.createStatement();
                 ResultSet rows = statement.executeQuery(
                         "SELECT current_user, current_setting('search_path')")) {
                rows.next();
                assertEquals(descriptor.role(), rows.getString(1));
                assertTrue(rows.getString(2).startsWith(scope.schema()));
            }
        }

        // The secret exists only as ciphertext, and list/status never expose it.
        String ciphertext = fixture.secretCiphertext(scope.tenantId());
        assertFalse(ciphertext.isBlank());
        assertFalse(ciphertext.contains(descriptor.primary().password().value()));
        PluginDbCredentialService.CredentialPage page = credentialService.list(scope.tenantId(),
                scope.pluginKey(), null, 0, 20, null);
        assertEquals(1, page.items().size());
        String json = objectMapper.writeValueAsString(page.items().get(0));
        assertFalse(json.contains(descriptor.primary().password().value()));
        assertFalse(json.contains("secret_ref"));
        assertFalse(json.contains("secret_fingerprint"));
        assertFalse(json.contains("password"));
    }

    @Test
    @DisplayName("Revoke deletes the secret, expires the role and denies new connections")
    void revokeDeletesSecretAndBlocksNewConnections() throws Exception {
        PluginDbConnectionDescriptor descriptor = activate(scope);
        PluginDbCredentialRevocation revocation = credentialService.revoke(scope.tenantId(),
                scope.pluginKey(), descriptor.credentialId(), "SECURITY_INCIDENT", "tester");
        assertEquals(descriptor.credentialId(), revocation.credentialId());
        assertEquals("SECURITY_INCIDENT", revocation.revokeReason());

        PluginDbTestFixture.CredentialInfo credential = fixture.credential(descriptor.credentialId());
        assertEquals(PluginDbCredentialStatus.REVOKED.name(), credential.status());
        assertNotNull(credential.revokedAt());
        assertFalse(fixture.secretExists(descriptor.credentialId()));
        assertEquals(Boolean.FALSE, fixture.roleCanLogin(descriptor.role()));
        assertEquals(1L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.REVOKE.name()));

        assertThrows(SQLException.class, () -> DriverManager.getConnection(jdbcUrl,
                descriptor.role(), descriptor.primary().password().value()));

        // Idempotent: a second revoke returns the same terminal state.
        PluginDbCredentialRevocation again = credentialService.revoke(scope.tenantId(),
                scope.pluginKey(), descriptor.credentialId(), "SECURITY_INCIDENT", "tester");
        assertEquals(revocation.revokedAt(), again.revokedAt());

        // Cross-tenant revoke fails closed.
        ApiException crossTenant = assertThrows(ApiException.class,
                () -> credentialService.revoke(UUID.randomUUID(), scope.pluginKey(),
                        descriptor.credentialId(), "CROSS_TENANT", "tester"));
        assertEquals(404, crossTenant.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_CREDENTIAL_NOT_FOUND, crossTenant.getCode());
    }

    @Test
    @DisplayName("TTL expiry marks EXPIRED, deletes the secret and blocks the role")
    void ttlExpiryRevokesCredential() throws Exception {
        PluginDbConnectionDescriptor descriptor = activate(scope);
        fixture.setCredentialExpired(descriptor.credentialId());

        int expired = credentialService.expireDue(scope.tenantId(), scope.pluginKey());
        assertEquals(1, expired);
        PluginDbTestFixture.CredentialInfo credential = fixture.credential(descriptor.credentialId());
        assertEquals(PluginDbCredentialStatus.EXPIRED.name(), credential.status());
        assertEquals("TTL_EXPIRED", credential.revokeReason());
        assertFalse(fixture.secretExists(descriptor.credentialId()));
        assertEquals(Boolean.FALSE, fixture.roleCanLogin(descriptor.role()));
        assertEquals(1L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.EXPIRE.name()));
        assertThrows(SQLException.class, () -> DriverManager.getConnection(jdbcUrl,
                descriptor.role(), descriptor.primary().password().value()));
    }

    @Test
    @DisplayName("Rotation creates a new generation; the new credential stays ROTATING until DBA settings")
    void rotationCreatesNewGeneration() {
        PluginDbConnectionDescriptor first = activate(scope);
        PluginDbCredentialRotation rotation = credentialService.rotate(scope.tenantId(),
                scope.pluginKey(), "SCHEDULED_ROTATION", "tester");
        assertEquals(2, rotation.generation());
        assertEquals(first.credentialId(), rotation.previousCredentialId());
        assertNotEquals(first.credentialId(), rotation.credentialId());

        PluginDbTestFixture.BindingInfo pending = fixture.binding(scope.tenantId(),
                scope.pluginKey());
        assertEquals("PENDING", pending.status());
        assertEquals(PluginDbSettingsStatus.PENDING_DBA.name(), pending.settingsStatus());
        assertEquals(Boolean.FALSE, fixture.roleCanLogin(pending.roleName()));
        assertEquals(PluginDbCredentialStatus.ROTATING.name(),
                fixture.credential(first.credentialId()).status());
        assertEquals(1L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.ROTATE.name()));

        fixture.grantConnect(scope, pending.roleName());
        settingsGate.applyPendingSettings(pending.roleName());
        PluginDbConnectionDescriptor second = issue(scope);
        assertEquals(2, second.generation());
        assertEquals(rotation.credentialId(), second.credentialId());
        assertEquals(PluginDbCredentialStatus.ACTIVE.name(),
                fixture.credential(rotation.credentialId()).status());
        assertEquals(Boolean.TRUE, fixture.roleCanLogin(pending.roleName()));
        assertNotEquals(first.primary().password().value(),
                second.primary().password().value());
    }

    @Test
    @DisplayName("Preflight fails closed when openerp_control lacks admin membership")
    void preflightFailsClosedWithoutControlAdmin() {
        fixture.revokeControlAdmin(scope.schema() + "_app");
        ApiException error = assertThrows(ApiException.class, () -> issue(scope));
        assertEquals(503, error.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_PROVISIONER_NOT_READY, error.getCode());
        assertEquals(0, fixture.credentialCount(scope.tenantId(), scope.pluginKey(), "ACTIVE"));
        assertEquals(1L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.PROVISIONER_NOT_READY.name()));
    }

    @Test
    @DisplayName("Cross-tenant list and status are isolated")
    void crossTenantQueriesAreIsolated() {
        activate(scope);
        UUID otherTenant = UUID.randomUUID();
        PluginDbCredentialService.CredentialPage page = credentialService.list(otherTenant,
                scope.pluginKey(), null, 0, 20, null);
        assertEquals(0, page.totalItems());
        assertTrue(page.items().isEmpty());
        ApiException status = assertThrows(ApiException.class,
                () -> credentialService.status(otherTenant, scope.pluginKey()));
        assertEquals(403, status.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_PLUGIN_NOT_ACTIVE, status.getCode());
    }

    @Test
    @DisplayName("Issue endpoint returns Cache-Control: no-store and the password only in the descriptor")
    void issueEndpointIsNoStore() {
        String token = jwtTokenService.generatePluginServiceToken(scope.tenantId(),
                scope.pluginKey(), "TENANT", Duration.ofMinutes(5));
        String path = "/api/v1/internal/plugin-db/" + scope.pluginKey() + "/connections";
        String body = "{\"contract_version\":\"1.0\",\"purpose\":\"READ_WRITE\"}";

        int testPort = Integer.getInteger("quarkus.http.test-port", io.restassured.RestAssured.port);
        Response pending = given().port(testPort).header("Authorization", "Bearer " + token)
                .contentType("application/json").body(body).post(path);
        assertEquals(503, pending.statusCode(), pending.asString());
        assertEquals(PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING,
                pending.jsonPath().getString("code"));

        PluginDbTestFixture.BindingInfo binding = fixture.binding(scope.tenantId(),
                scope.pluginKey());
        fixture.grantConnect(scope, binding.roleName());
        settingsGate.applyPendingSettings(binding.roleName());

        Response issued = given().port(testPort).header("Authorization", "Bearer " + token)
                .contentType("application/json").body(body).post(path);
        assertEquals(200, issued.statusCode());
        assertEquals("no-store", issued.header("Cache-Control"));
        assertEquals(PluginErrorCode.PLUGIN_DB_CONNECTION_ISSUED,
                issued.jsonPath().getString("code"));
        String password = issued.jsonPath().getString("data.primary.password");
        assertNotNull(password);
        assertFalse(password.isBlank());
        assertNull(issued.jsonPath().get("data.secret_ref"));
        assertNull(issued.jsonPath().get("data.secret_fingerprint"));
    }

    private PluginDbConnectionDescriptor issue(PluginDbTestFixture.Fixture target) {
        return credentialService.issue(target.tenantId(), target.pluginKey(), "tester",
                "1.0", PluginDbConnectionPurpose.READ_WRITE);
    }

    private PluginDbConnectionDescriptor activate(PluginDbTestFixture.Fixture target) {
        assertThrows(ApiException.class, () -> issue(target));
        PluginDbTestFixture.BindingInfo binding = fixture.binding(target.tenantId(),
                target.pluginKey());
        fixture.grantConnect(target, binding.roleName());
        settingsGate.applyPendingSettings(binding.roleName());
        return issue(target);
    }
}
