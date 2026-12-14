package com.vn9melody.openerp.modules.plugin.db.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.concurrent.TimeUnit;
import org.jboss.logging.Logger;

/**
 * Centralized Micrometer / Prometheus instrumentation for the Sprint 21 plugin
 * direct-DB control plane (DES-ARCH-S21-001 0.12 §11.1, TASK-630).
 *
 * <p>Never records secrets, passwords, tokens or PII in metric tags. Every
 * recording call is wrapped defensively so telemetry failures never interrupt a
 * business or security control flow.</p>
 */
@ApplicationScoped
public class PluginDbMetrics {

    private static final Logger LOG = Logger.getLogger(PluginDbMetrics.class);

    public static final String CONNECTION_ISSUE_TOTAL = "plugin_db_connection_issue_total";
    public static final String CONNECTION_ISSUE_DURATION_SECONDS = "plugin_db_connection_issue_duration_seconds";
    public static final String AUTH_FAILURES_TOTAL = "plugin_db_auth_failures_total";
    public static final String CREDENTIAL_ROTATIONS_TOTAL = "plugin_db_credential_rotations_total";
    public static final String CREDENTIAL_REVOCATIONS_TOTAL = "plugin_db_credential_revocations_total";
    public static final String BACKUP_RUNS_TOTAL = "plugin_db_backup_runs_total";
    public static final String BACKUP_VERIFY_TOTAL = "plugin_db_backup_verify_total";
    public static final String BACKUP_PROOF_DENIED_TOTAL = "plugin_db_backup_proof_denied_total";
    public static final String BACKUP_PROOF_ATTESTED_TOTAL = "plugin_db_backup_proof_attested_total";
    public static final String BACKUP_PROOF_TOKEN_REJECTED_TOTAL = "plugin_db_backup_proof_token_rejected_total";
    public static final String RESTORE_DRILL_TOTAL = "plugin_db_restore_drill_total";
    public static final String RESTORE_RUNS_TOTAL = "plugin_db_restore_runs_total";
    public static final String RESTORE_DURATION_SECONDS = "plugin_db_restore_duration_seconds";
    public static final String HEALTH_REPORTS_TOTAL = "plugin_db_health_reports_total";
    public static final String HEALTH_STALE_TOTAL = "plugin_db_health_stale_total";
    public static final String PLATFORM_ACCESS_TOTAL = "plugin_db_platform_access_total";
    public static final String SETTINGS_JOB_ERRORS_TOTAL = "plugin_db_settings_job_errors_total";

    @Inject
    MeterRegistry meterRegistry;

    public void recordConnectionIssue(String plugin, String status, long durationNanos) {
        record(() -> {
            String p = safe(plugin);
            meterRegistry.counter(CONNECTION_ISSUE_TOTAL,
                    "plugin", p, "status", safe(status)).increment();
            if (durationNanos >= 0L) {
                meterRegistry.timer(CONNECTION_ISSUE_DURATION_SECONDS, "plugin", p)
                        .record(durationNanos, TimeUnit.NANOSECONDS);
            }
        });
    }

    public void recordAuthFailure(String plugin, String code) {
        record(() -> meterRegistry.counter(AUTH_FAILURES_TOTAL,
                "plugin", safe(plugin), "code", safe(code)).increment());
    }

    public void recordCredentialRotation(String plugin) {
        record(() -> meterRegistry.counter(CREDENTIAL_ROTATIONS_TOTAL,
                "plugin", safe(plugin)).increment());
    }

    public void recordCredentialRevocation(String plugin, String reason) {
        record(() -> meterRegistry.counter(CREDENTIAL_REVOCATIONS_TOTAL,
                "plugin", safe(plugin), "reason", safe(reason)).increment());
    }

    public void recordBackupRun(String plugin, String status) {
        record(() -> meterRegistry.counter(BACKUP_RUNS_TOTAL,
                "plugin", safe(plugin), "status", safe(status)).increment());
    }

    public void recordBackupVerify(String provider, String status) {
        record(() -> meterRegistry.counter(BACKUP_VERIFY_TOTAL,
                "provider", safe(provider), "status", safe(status)).increment());
    }

    public void recordBackupProofDenied(String plugin, String code) {
        record(() -> meterRegistry.counter(BACKUP_PROOF_DENIED_TOTAL,
                "plugin", safe(plugin), "code", safe(code)).increment());
    }

    public void recordBackupProofAttested(String plugin, String operation) {
        record(() -> meterRegistry.counter(BACKUP_PROOF_ATTESTED_TOTAL,
                "plugin", safe(plugin), "operation", safe(operation)).increment());
    }

    public void recordBackupProofTokenRejected(String plugin, String code) {
        record(() -> meterRegistry.counter(BACKUP_PROOF_TOKEN_REJECTED_TOTAL,
                "plugin", safe(plugin), "code", safe(code)).increment());
    }

    public void recordRestoreDrill(String plugin, String status) {
        record(() -> meterRegistry.counter(RESTORE_DRILL_TOTAL,
                "plugin", safe(plugin), "status", safe(status)).increment());
    }

    public void recordRestoreRun(String plugin, String mode, String status, long durationNanos) {
        record(() -> {
            String p = safe(plugin);
            String m = safe(mode);
            meterRegistry.counter(RESTORE_RUNS_TOTAL,
                    "plugin", p, "mode", m, "status", safe(status)).increment();
            if (durationNanos >= 0L) {
                meterRegistry.timer(RESTORE_DURATION_SECONDS, "plugin", p, "mode", m)
                        .record(durationNanos, TimeUnit.NANOSECONDS);
            }
        });
    }

    public void recordHealthReport(String plugin, String status) {
        record(() -> meterRegistry.counter(HEALTH_REPORTS_TOTAL,
                "plugin", safe(plugin), "status", safe(status)).increment());
    }

    public void recordHealthStale(String plugin) {
        record(() -> meterRegistry.counter(HEALTH_STALE_TOTAL,
                "plugin", safe(plugin)).increment());
    }

    public void recordPlatformAccess(String endpoint, String action) {
        record(() -> meterRegistry.counter(PLATFORM_ACCESS_TOTAL,
                "endpoint", safe(endpoint), "action", safe(action)).increment());
    }

    public void recordSettingsJobError(String reason) {
        record(() -> meterRegistry.counter(SETTINGS_JOB_ERRORS_TOTAL,
                "reason", safe(reason)).increment());
    }

    private void record(Runnable action) {
        if (meterRegistry == null) {
            return;
        }
        try {
            action.run();
        } catch (RuntimeException e) {
            LOG.debugf("Plugin DB metric skipped: %s", e.getMessage());
        }
    }

    private static String safe(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String trimmed = value.trim();
        return trimmed.length() > 120 ? trimmed.substring(0, 120) : trimmed;
    }
}
