package com.vn9melody.openerp.modules.plugin.db.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbCredentialService;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbTestFixture;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-619 evidence on the real PostgreSQL 16.16 test database: the role stays
 * NOLOGIN until the DBA settings are APPLIED, the settings are applied
 * idempotently, and an overdue PENDING role is dropped with
 * {@code LOG_SETTINGS_PENDING} audit.
 */
@QuarkusTest
class PluginDbSettingsGateTest {

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDbCredentialService credentialService;

    @Inject
    PluginDbTestFixture fixture;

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
    @DisplayName("PENDING role stays NOLOGIN; applying settings is idempotent and never enables LOGIN")
    void pendingRoleStaysNologinUntilApplied() {
        assertThrows(ApiException.class, this::issuePending);
        PluginDbTestFixture.BindingInfo binding = fixture.binding(scope.tenantId(),
                scope.pluginKey());
        assertEquals("PENDING", binding.status());
        assertEquals(PluginDbSettingsStatus.PENDING_DBA.name(), binding.settingsStatus());
        assertEquals(Boolean.FALSE, fixture.roleCanLogin(binding.roleName()));

        PluginDbSettingsGate.SettingsResult first =
                settingsGate.applyPendingSettings(binding.roleName());
        assertEquals(PluginDbSettingsStatus.APPLIED, first.status());
        PluginDbSettingsGate.SettingsResult second =
                settingsGate.applyPendingSettings(binding.roleName());
        assertEquals(PluginDbSettingsStatus.APPLIED, second.status());

        PluginDbTestFixture.BindingInfo applied = fixture.binding(scope.tenantId(),
                scope.pluginKey());
        assertEquals(PluginDbSettingsStatus.APPLIED.name(), applied.settingsStatus());
        assertEquals(Boolean.FALSE, fixture.roleCanLogin(binding.roleName()),
                "APPLIED must not flip the role to LOGIN");
        assertEquals("all", fixture.roleSetting(binding.roleName(), "log_statement"));
        assertEquals("0", fixture.roleSetting(binding.roleName(), "log_parameter_max_length"));
        assertEquals("-1", fixture.roleSetting(binding.roleName(),
                "log_min_duration_statement"));
        assertEquals(1L, fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.LOG_SETTINGS_APPLIED.name()));
        assertEquals(0, fixture.credentialCount(scope.tenantId(), scope.pluginKey(), "ACTIVE"));
    }

    @Test
    @DisplayName("Overdue PENDING role is dropped, binding revoked and LOG_SETTINGS_PENDING audited")
    void deadlineDropsRoleAndAudits() {
        assertThrows(ApiException.class, this::issuePending);
        PluginDbTestFixture.BindingInfo binding = fixture.binding(scope.tenantId(),
                scope.pluginKey());
        assertTrue(fixture.roleExists(binding.roleName()));
        fixture.expirePendingBinding(scope.tenantId(), scope.pluginKey());

        PluginDbSettingsGate.SweepResult result = settingsGate.runOnce();
        assertTrue(result.dropped() >= 1);
        assertFalse(fixture.roleExists(binding.roleName()),
                "overdue role must be dropped");
        PluginDbTestFixture.BindingInfo revoked = fixture.binding(scope.tenantId(),
                scope.pluginKey());
        assertEquals("REVOKED", revoked.status());
        long pendingAudits = fixture.auditCount(scope.tenantId(), scope.pluginKey(),
                PluginDbCredentialAction.LOG_SETTINGS_PENDING.name());
        assertTrue(pendingAudits >= 1,
                "deadline drop must be audited (pending denial plus deadline audit)");
        assertEquals(0, fixture.credentialCount(scope.tenantId(), scope.pluginKey(), "ACTIVE"));

        // Idempotent: a second pass has nothing left to drop for this binding.
        PluginDbSettingsGate.SweepResult again = settingsGate.runOnce();
        assertEquals(0, again.dropped());
    }

    @Test
    @DisplayName("Invalid dynamic role names are rejected")
    void rejectsInvalidRoleNames() {
        ApiException error = assertThrows(ApiException.class,
                () -> settingsGate.applyPendingSettings("postgres"));
        assertEquals(400, error.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_REQUEST_INVALID, error.getCode());
    }

    private void issuePending() {
        credentialService.issue(scope.tenantId(), scope.pluginKey(), "tester", "1.0",
                PluginDbConnectionPurpose.READ_WRITE);
    }
}
