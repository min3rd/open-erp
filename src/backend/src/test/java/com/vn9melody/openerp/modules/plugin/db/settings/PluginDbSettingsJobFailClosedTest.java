package com.vn9melody.openerp.modules.plugin.db.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-630 / OBS-02 on real PostgreSQL 16: proves {@link PluginDbSettingsGate}
 * and {@link PluginDbSettingsJob} fail closed (throwing
 * {@link IllegalStateException} and incrementing
 * {@code plugin_db_settings_job_errors_total}) when the DBA identity is missing
 * or lacks {@code SUPERUSER}, instead of falling back to {@code openerp_app}
 * and silently returning 0 rows.
 */
@QuarkusTest
@TestProfile(PluginDbSettingsJobFailClosedTest.MissingDbaProfile.class)
class PluginDbSettingsJobFailClosedTest {

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDbSettingsJob settingsJob;

    @Inject
    TenantDatasourceService datasourceService;

    @Inject
    MeterRegistry meterRegistry;

    private String nonSuperRole;

    @AfterEach
    void tearDown() {
        if (nonSuperRole != null) {
            try (Connection conn = datasourceService.openAdminConnection();
                 Statement st = conn.createStatement()) {
                String db = queryDatabase(st);
                st.execute("REVOKE CONNECT ON DATABASE \"" + db + "\" FROM \"" + nonSuperRole + "\"");
                st.execute("DROP ROLE IF EXISTS \"" + nonSuperRole + "\"");
            } catch (Exception ignored) {
                // best effort
            }
            nonSuperRole = null;
        }
    }

    @Test
    @DisplayName("OBS-02: missing DBA username fails closed with IllegalStateException and increments error metric")
    void missingDbaIdentityFailsClosedAndIncrementsMetric() throws Exception {
        double before = errorCount("dba_identity_missing");

        IllegalStateException gateError = assertThrows(IllegalStateException.class,
                () -> settingsGate.runOnce());
        assertTrue(gateError.getMessage().contains("PLUGIN_DB_PROVISIONER_NOT_READY"));

        IllegalStateException jobError = assertThrows(IllegalStateException.class,
                () -> settingsJob.executeSweep());
        assertTrue(jobError.getMessage().contains("PLUGIN_DB_PROVISIONER_NOT_READY"));

        // Async sweepNow() must fail its Future rather than silently returning 0 rows.
        Throwable asyncFailure = assertThrows(Exception.class,
                () -> settingsJob.sweepNow().toCompletionStage().toCompletableFuture()
                        .get(10, TimeUnit.SECONDS));
        assertTrue(asyncFailure.getCause() instanceof IllegalStateException,
                "Expected IllegalStateException cause, got: " + asyncFailure.getCause());

        assertTrue(errorCount("dba_identity_missing") >= before + 3.0,
                "plugin_db_settings_job_errors_total{reason=dba_identity_missing} must increment");
    }

    @Test
    @DisplayName("OBS-02: non-superuser DB role fails closed instead of silently returning 0 rows under RLS")
    void nonSuperuserDbaRoleFailsClosed() throws Exception {
        nonSuperRole = "s21_nonsuper_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String password = "Pwd_" + UUID.randomUUID();
        try (Connection conn = datasourceService.openAdminConnection();
             Statement st = conn.createStatement()) {
            String db = queryDatabase(st);
            st.execute("CREATE ROLE \"" + nonSuperRole + "\" LOGIN PASSWORD '" + password
                    + "' NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE");
            st.execute("GRANT CONNECT ON DATABASE \"" + db + "\" TO \"" + nonSuperRole + "\"");
        }

        double before = errorCount("dba_not_superuser");
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> settingsGate.validateDbaIdentity(nonSuperRole, password));
        assertTrue(error.getMessage().contains("SUPERUSER"),
                "Error message must explain missing SUPERUSER privilege: " + error.getMessage());
        assertEquals(before + 1.0, errorCount("dba_not_superuser"), 0.001);
    }

    private double errorCount(String reason) {
        Counter counter = meterRegistry.find(PluginDbMetrics.SETTINGS_JOB_ERRORS_TOTAL)
                .tag("reason", reason)
                .counter();
        return counter == null ? 0.0 : counter.count();
    }

    private static String queryDatabase(Statement st) throws Exception {
        try (var rs = st.executeQuery("SELECT current_database()")) {
            rs.next();
            return rs.getString(1);
        }
    }

    public static class MissingDbaProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            // Explicitly blank out DBA username while jobs-enabled=false so the
            // Quarkus context starts and the test exercises fail-closed execution.
            return Map.of(
                    "openerp.plugin.db.settings.jobs-enabled", "false",
                    "openerp.plugin.db.settings.dba.username", "",
                    "openerp.plugin.db.settings.dba.password", "");
        }
    }
}
