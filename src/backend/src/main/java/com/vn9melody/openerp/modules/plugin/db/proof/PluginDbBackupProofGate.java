package com.vn9melody.openerp.modules.plugin.db.proof;

import com.vn9melody.openerp.modules.plugin.data.PluginMigrationExecutor;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbProofOperation;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Migration/lifecycle hook for the M-07 backup proof gate
 * (DES-DB-S21-001 0.8 section 4.4, DES-ARCH-S21-001 0.8 section 9.2).
 *
 * <p>{@link PluginMigrationExecutor} invokes this bean for
 * {@code destructive=true}/{@code requires_backup=true} migrations. The bean
 * verifies the real artifact, issues a short-lived one-time attestation and
 * immediately consumes it through {@code op_assert_backup_proof}; without a
 * verified backup the DDL is blocked and {@code BACKUP_PROOF_DENIED} is
 * audited by the proof service. The temporary token never leaves this call.</p>
 */
@ApplicationScoped
public class PluginDbBackupProofGate implements PluginMigrationExecutor.BackupProofGate {

    private static final Logger LOG = Logger.getLogger(PluginDbBackupProofGate.class);

    @Inject
    PluginDbBackupProofService proofService;

    @Override
    public void assertProof(UUID tenantId, String pluginKey, String schema, String version,
                            String operation, boolean requiresBackup) {
        PluginDbProofOperation proofOperation = operation(operation);
        LOG.debugf("Backup proof gate: tenant=%s plugin=%s schema=%s version=%s operation=%s",
                tenantId, pluginKey, schema, version, proofOperation);
        proofService.issueAndAssert(tenantId, pluginKey, schema, proofOperation,
                "openerp_migrator", version == null ? null : "migration:" + version);
    }

    private PluginDbProofOperation operation(String value) {
        if (value == null || value.isBlank()) {
            return PluginDbProofOperation.MIGRATION_DESTRUCTIVE;
        }
        try {
            return PluginDbProofOperation.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return PluginDbProofOperation.MIGRATION_DESTRUCTIVE;
        }
    }
}
