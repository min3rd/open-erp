package com.vn9melody.openerp.modules.plugin.db.credential;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialStatus;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import com.vn9melody.openerp.modules.plugin.db.settings.PluginDbSettingsGate;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-630 / OBS-01 on real PostgreSQL 16: {@link PluginDbCredentialExpirationJob}
 * discovers expired credentials across tenants, expires/revokes their PostgreSQL
 * roles, deletes their secrets, writes {@code EXPIRE} audit rows and increments
 * the revocation counter without touching non-expired credentials of other tenants.
 */
@QuarkusTest
class PluginDbCredentialExpirationJobTest {

    @Inject
    PluginDbTestFixture fixture;

    @Inject
    PluginDbCredentialService credentialService;

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDbCredentialExpirationJob expirationJob;

    @Inject
    EntityManager em;

    @Inject
    MeterRegistry meterRegistry;

    private PluginDbTestFixture.Fixture tenantA;
    private PluginDbTestFixture.Fixture tenantB;

    @BeforeEach
    void setUp() {
        tenantA = fixture.create();
        tenantB = fixture.create();
    }

    @AfterEach
    void tearDown() {
        fixture.cleanup(tenantA);
        fixture.cleanup(tenantB);
    }

    @Test
    @DisplayName("OBS-01: expiration job sweeps expired tenant credential, disables login, audits EXPIRE and leaves active tenant untouched")
    void sweepDueExpiresOverdueCredentialAndPreservesActiveOne() {
        PluginDbConnectionDescriptor credA = activate(tenantA);
        PluginDbConnectionDescriptor credB = activate(tenantB);

        // Push tenant A's credential past expires_at; leave tenant B fresh.
        QuarkusTransaction.requiringNew().run(() ->
                em.createNativeQuery("""
                                UPDATE core_meta.plugin_db_credential
                                   SET expires_at = now() - interval '5 minutes'
                                 WHERE id = ?1
                                """)
                        .setParameter(1, credA.credentialId())
                        .executeUpdate());

        double beforeMetric = ttlExpiredMetric(tenantA.pluginKey());
        int expired = expirationJob.sweepDue();
        assertTrue(expired >= 1, "Sweep must expire at least tenant A's overdue credential");

        PluginDbTestFixture.CredentialInfo infoA = fixture.credential(credA.credentialId());
        assertNotNull(infoA);
        assertEquals(PluginDbCredentialStatus.EXPIRED.name(), infoA.status());
        assertEquals("TTL_EXPIRED", infoA.revokeReason());
        assertEquals(Boolean.FALSE, fixture.roleCanLogin(credA.role()),
                "Expired role must be flipped back to NOLOGIN");
        assertEquals("REVOKED", fixture.binding(tenantA.tenantId(), tenantA.pluginKey()).status());
        assertEquals(1L, fixture.auditCount(tenantA.tenantId(), tenantA.pluginKey(),
                PluginDbCredentialAction.EXPIRE.name()));
        assertEquals(beforeMetric + 1.0, ttlExpiredMetric(tenantA.pluginKey()), 0.001);

        // Tenant B's active credential must remain untouched.
        PluginDbTestFixture.CredentialInfo infoB = fixture.credential(credB.credentialId());
        assertNotNull(infoB);
        assertEquals(PluginDbCredentialStatus.ACTIVE.name(), infoB.status());
        assertEquals(Boolean.TRUE, fixture.roleCanLogin(credB.role()));

        // Idempotent second pass expires nothing further for tenant A.
        assertEquals(0, credentialService.expireDue(tenantA.tenantId(), tenantA.pluginKey()));
    }

    private double ttlExpiredMetric(String pluginKey) {
        Counter counter = meterRegistry.find(PluginDbMetrics.CREDENTIAL_REVOCATIONS_TOTAL)
                .tag("plugin", pluginKey)
                .tag("reason", "TTL_EXPIRED")
                .counter();
        return counter == null ? 0.0 : counter.count();
    }

    private PluginDbConnectionDescriptor activate(PluginDbTestFixture.Fixture scope) {
        ApiException pending = assertThrows(ApiException.class, () ->
                credentialService.issue(scope.tenantId(), scope.pluginKey(), "tester", "1.0",
                        PluginDbConnectionPurpose.READ_WRITE));
        assertEquals(PluginErrorCode.PLUGIN_DB_LOG_SETTINGS_PENDING, pending.getCode());
        PluginDbTestFixture.BindingInfo binding = fixture.binding(scope.tenantId(), scope.pluginKey());
        assertNotNull(binding);
        fixture.grantConnect(scope, binding.roleName());
        settingsGate.applyPendingSettings(binding.roleName());
        return credentialService.issue(scope.tenantId(), scope.pluginKey(), "tester", "1.0",
                PluginDbConnectionPurpose.READ_WRITE);
    }
}
