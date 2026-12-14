package com.vn9melody.openerp.modules.plugin.db.view;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractCatalog.ContractSpec;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractCatalog.TenantScope;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Provisions cross-plugin contract views (DES-DB-S21-001 0.8 section 7.5,
 * ADR-S21-001 0.8 section 2.6). A contract view lives in the producer schema,
 * is owned by the NOLOGIN {@code openerp_meta} role, filters by
 * {@code public.op_plugin_tenant()} (session_user mapping, never a client GUC)
 * and is granted for SELECT to the consumer's stable {@code <schema>_app} role
 * so credential rotation never needs a re-grant.
 *
 * <p>The service is fail-closed: every contract must be present in
 * {@link PluginDbContractCatalog}, the consumer must be allowlisted, the
 * consumer role/producer schema must exist and {@code openerp_meta} must
 * already hold USAGE plus the exact source column allowlist (Phase 0
 * bootstrap, {@link #bootstrapProducerSource}). A missing precondition aborts
 * with {@code PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED}; nothing is auto-granted.
 *
 * <p>Provisioning runs through {@code openerp_provisioner ->
 * openerp_migrator -> <producer>_owner / openerp_meta} in one transaction with
 * an advisory lock. {@code META_ROLE_USED}, {@code VIEW_GRANT} and
 * {@code VIEW_REVOKE} audit rows are written by {@code openerp_migrator} in a
 * separate transaction (S-17) and never contain secrets or PII.
 */
@ApplicationScoped
public class PluginDbContractViewService {

    private static final Logger LOG = Logger.getLogger(PluginDbContractViewService.class);

    public static final String CODE_CONTRACT_UNSUPPORTED =
            PluginErrorCode.PLUGIN_DB_CONTRACT_UNSUPPORTED;
    public static final String CODE_CONTRACT_PREFLIGHT_FAILED =
            "PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED";
    public static final String CODE_PROVISIONER_NOT_READY =
            TenantDatasourceService.CODE_PROVISIONER_NOT_READY;

    private static final String META_ROLE = "openerp_meta";
    private static final String LEGACY_EMPLOYEE_DOCUMENT_VIEW = "api_employee_document_v";
    private static final String ACTION_META_ROLE_USED = "META_ROLE_USED";
    private static final String ACTION_VIEW_GRANT = "VIEW_GRANT";
    private static final String ACTION_VIEW_REVOKE = "VIEW_REVOKE";
    private static final String PHASE_STARTED = "STARTED";
    private static final String PHASE_SUCCEEDED = "SUCCEEDED";
    private static final String PHASE_FAILED = "FAILED";
    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("[A-Za-z0-9_]+");

    @Inject
    TenantDatasourceService datasourceService;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.plugin.db.migrator.role", defaultValue = "openerp_migrator")
    String migratorRole;

    @ConfigProperty(name = "openerp.plugin.db.provisioner.role", defaultValue = "openerp_provisioner")
    String provisionerRole;

    @ConfigProperty(name = "openerp.plugin.datasource.schema-prefix", defaultValue = "tenant_")
    String schemaPrefix;

    @ConfigProperty(name = "openerp.plugin.db.contract.lock-timeout-ms", defaultValue = "5000")
    long lockTimeoutMs;

    /** Result of a contract-view bootstrap/provision/revoke operation. */
    public record ContractViewResult(UUID tenantId, String consumerPlugin, String producerPlugin,
                                     String contractName, String contractVersion,
                                     String viewName, String consumerRole,
                                     boolean viewCreated, boolean viewExists,
                                     List<String> columns) {}

    private record ProvisionTransactionOutcome(ContractViewResult result,
                                               boolean replacedColumns) {}

    private record ViewRecreateOutcome(boolean viewCreated, boolean replacedColumns) {}

    private interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    /**
     * Phase 0 bootstrap: grants the producer schema USAGE and the allowlisted
     * source columns to {@code openerp_meta}. Runs as the producer owner and is
     * idempotent. Contract provisioning deliberately does not perform this
     * grant itself (DES-DB §7.5 S-01).
     */
    public ContractViewResult bootstrapProducerSource(UUID tenantId, String producerPlugin,
                                                      String contractName, String contractVersion,
                                                      String traceId) {
        ContractSpec spec = requireSpec(contractName, contractVersion);
        if (producerPlugin == null || !spec.producerPlugin().equalsIgnoreCase(producerPlugin.trim())) {
            throw new ApiException(400, CODE_CONTRACT_UNSUPPORTED,
                    "Producer plugin does not match contract " + spec.contractName());
        }
        String schema = schemaFor(tenantId, spec.producerPlugin());
        auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_STARTED, "SOURCE_GRANT",
                spec, null, null, null);
        try {
            ContractViewResult result = inProvisioningTransaction(schema, connection -> {
                requireProducerSchema(connection, spec, schema);
                setLocalRole(connection, migratorRole);
                setLocalRole(connection, schema + "_owner");
                execute(connection, "GRANT USAGE ON SCHEMA " + quote(schema)
                        + " TO " + quote(META_ROLE));
                execute(connection, "GRANT SELECT (" + quoteCsv(spec.sourceColumns()) + ")"
                        + " ON " + qualified(schema, spec.sourceTable()) + " TO " + quote(META_ROLE));
                resetRole(connection);
                return new ContractViewResult(tenantId, null, spec.producerPlugin(),
                        spec.contractName(), spec.contractVersion(), spec.viewName(), null,
                        false, false, spec.viewColumns());
            });
            auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_SUCCEEDED, "SOURCE_GRANT",
                    spec, null, null, null);
            LOG.infof("Contract source bootstrap: %s@%s schema=%s", spec.contractName(),
                    spec.contractVersion(), schema);
            return result;
        } catch (RuntimeException e) {
            auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_FAILED, "SOURCE_GRANT",
                    spec, null, null, errorCode(e));
            throw e;
        }
    }

    /**
     * Creates or refreshes one allowlisted contract view and grants SELECT to
     * the consumer's stable application role.
     */
    public ContractViewResult provision(UUID tenantId, String consumerPlugin,
                                        String contractName, String contractVersion,
                                        String traceId) {
        ContractSpec spec = requireSpec(contractName, contractVersion);
        String consumer = requireConsumer(spec, consumerPlugin);
        String producerSchema = schemaFor(tenantId, spec.producerPlugin());
        String consumerSchema = schemaFor(tenantId, consumer);
        if (producerSchema.equals(consumerSchema)) {
            throw new ApiException(400, CODE_CONTRACT_UNSUPPORTED,
                    "Producer and consumer schemas must differ");
        }
        String consumerRole = consumerSchema + "_app";
        auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_STARTED, "VIEW_PROVISION",
                spec, consumer, consumerRole, null);
        try {
            ProvisionTransactionOutcome outcome = inProvisioningTransaction(producerSchema,
                    connection -> {
                        preflight(connection, spec, producerSchema, consumerRole);
                        List<String> existingActiveConsumers = activeConsumersForView(connection,
                                tenantId, spec);
                        grantViewOwnerPrivileges(connection, producerSchema);
                        ViewRecreateOutcome viewOutcome = recreateView(connection, tenantId, spec,
                                producerSchema);
                        grantConsumers(connection, tenantId, spec, producerSchema, consumerRole,
                                existingActiveConsumers);
                        upsertGrant(connection, tenantId, consumer, spec);
                        ContractViewResult result = new ContractViewResult(tenantId, consumer,
                                spec.producerPlugin(), spec.contractName(), spec.contractVersion(),
                                spec.viewName(), consumerRole, viewOutcome.viewCreated(), true,
                                spec.viewColumns());
                        return new ProvisionTransactionOutcome(result,
                                viewOutcome.replacedColumns());
                    });
            auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_SUCCEEDED, "VIEW_PROVISION",
                    spec, consumer, consumerRole, null);
            if (outcome.replacedColumns()) {
                auditView(tenantId, spec.producerPlugin(), traceId, ACTION_VIEW_REVOKE, consumer,
                        consumerRole, spec, "UPGRADE_REPLACED", null);
            }
            auditView(tenantId, spec.producerPlugin(), traceId, ACTION_VIEW_GRANT, consumer,
                    consumerRole, spec, "GRANTED", null);
            LOG.infof("Contract view provisioned: %s@%s consumer=%s schema=%s",
                    spec.contractName(), spec.contractVersion(), consumer, producerSchema);
            return outcome.result();
        } catch (RuntimeException e) {
            auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_FAILED, "VIEW_PROVISION",
                    spec, consumer, consumerRole, errorCode(e));
            throw e;
        }
    }

    /**
     * Revokes the SELECT grant of one contract from the consumer's stable role
     * and marks the grant row REVOKED. The view and the producer schema stay in
     * place because other contracts may share them.
     */
    public ContractViewResult revoke(UUID tenantId, String consumerPlugin,
                                     String contractName, String contractVersion,
                                     String traceId) {
        ContractSpec spec = requireSpec(contractName, contractVersion);
        String consumer = requireConsumer(spec, consumerPlugin);
        String producerSchema = schemaFor(tenantId, spec.producerPlugin());
        String consumerRole = schemaFor(tenantId, consumer) + "_app";
        auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_STARTED, "VIEW_REVOKE",
                spec, consumer, consumerRole, null);
        try {
            ContractViewResult result = inProvisioningTransaction(producerSchema, connection -> {
                boolean exists = viewExists(connection, producerSchema, spec.viewName());
                if (exists) {
                    setLocalRole(connection, migratorRole);
                    setLocalRole(connection, META_ROLE);
                    execute(connection, "REVOKE ALL ON " + qualified(producerSchema, spec.viewName())
                            + " FROM " + quote(consumerRole));
                    resetRole(connection);
                }
                setLocalRole(connection, migratorRole);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE core_meta.plugin_cross_plugin_grant"
                                + " SET status = 'REVOKED', revoked_at = now()"
                                + " WHERE tenant_id = ? AND consumer_plugin = ?"
                                + " AND producer_plugin = ? AND contract_name = ?"
                                + " AND contract_version = ?")) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, consumer);
                    statement.setString(3, spec.producerPlugin());
                    statement.setString(4, spec.contractName());
                    statement.setString(5, spec.contractVersion());
                    statement.executeUpdate();
                } finally {
                    resetRole(connection);
                }
                if (exists && hasTablePrivilege(connection, consumerRole,
                        qualified(producerSchema, spec.viewName()), "SELECT")) {
                    throw preflight("consumer still has SELECT after revoke");
                }
                return new ContractViewResult(tenantId, consumer, spec.producerPlugin(),
                        spec.contractName(), spec.contractVersion(), spec.viewName(),
                        consumerRole, false, exists, spec.viewColumns());
            });
            auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_SUCCEEDED, "VIEW_REVOKE",
                    spec, consumer, consumerRole, null);
            auditView(tenantId, spec.producerPlugin(), traceId, ACTION_VIEW_REVOKE, consumer,
                    consumerRole, spec, "REVOKED", null);
            LOG.infof("Contract view revoked: %s@%s consumer=%s schema=%s",
                    spec.contractName(), spec.contractVersion(), consumer, producerSchema);
            return result;
        } catch (RuntimeException e) {
            auditMeta(tenantId, spec.producerPlugin(), traceId, PHASE_FAILED, "VIEW_REVOKE",
                    spec, consumer, consumerRole, errorCode(e));
            throw e;
        }
    }

    /** Read-only view definition used for diagnostics/tests. */
    public List<ContractSpec> allowlist() {
        return PluginDbContractCatalog.all();
    }

    private void preflight(Connection connection, ContractSpec spec, String producerSchema,
                           String consumerRole) throws SQLException {
        if (!roleExists(connection, consumerRole)) {
            throw preflight("consumer role " + consumerRole + " is missing");
        }
        requireProducerSchema(connection, spec, producerSchema);
        if (!roleExists(connection, producerSchema + "_owner")) {
            throw preflight("producer owner role is missing");
        }
        if (!roleExists(connection, provisionerRole)) {
            throw preflight("provisioner role is missing");
        }
        if (!hasSchemaPrivilege(connection, META_ROLE, producerSchema, "USAGE")) {
            throw preflight("openerp_meta lacks USAGE on producer schema");
        }
        for (String column : spec.sourceColumns()) {
            if (!hasColumnPrivilege(connection, META_ROLE, producerSchema, spec.sourceTable(),
                    column)) {
                throw preflight("openerp_meta lacks SELECT on source column " + column);
            }
        }
        if (!hasSetMembership(connection, migratorRole, META_ROLE)) {
            throw preflight("openerp_migrator cannot SET ROLE openerp_meta");
        }
    }

    private void requireProducerSchema(Connection connection, ContractSpec spec, String schema)
            throws SQLException {
        if (!schemaExists(connection, schema)) {
            throw preflight("producer schema " + schema + " is missing");
        }
        if (!tableExists(connection, schema, spec.sourceTable())) {
            throw preflight("source table " + spec.sourceTable() + " is missing");
        }
        for (String column : spec.sourceColumns()) {
            if (!columnExists(connection, schema, spec.sourceTable(), column)) {
                throw preflight("source column " + column + " is missing");
            }
        }
    }

    private void grantViewOwnerPrivileges(Connection connection, String producerSchema)
            throws SQLException {
        setLocalRole(connection, migratorRole);
        setLocalRole(connection, producerSchema + "_owner");
        try {
            execute(connection, "GRANT USAGE ON SCHEMA " + quote(producerSchema)
                    + " TO " + quote(META_ROLE));
            execute(connection, "GRANT CREATE ON SCHEMA " + quote(producerSchema)
                    + " TO " + quote(META_ROLE));
        } finally {
            resetRole(connection);
        }
    }

    private ViewRecreateOutcome recreateView(Connection connection, UUID tenantId,
                                             ContractSpec spec, String schema)
            throws SQLException {
        String view = qualified(schema, spec.viewName());
        boolean existed;
        List<String> previousColumns = List.of();
        boolean droppedLegacyDraft = false;
        setLocalRole(connection, migratorRole);
        setLocalRole(connection, META_ROLE);
        try {
            existed = viewExists(connection, schema, spec.viewName());
            if (existed) {
                String owner = relationOwner(connection, view);
                if (!META_ROLE.equals(owner)) {
                    throw preflight("contract view owner is not openerp_meta");
                }
                previousColumns = viewColumns(connection, view);
            }
            // DES-DB-S21-001 0.12 §7.7: always DROP VIEW IF EXISTS + CREATE VIEW
            // inside the provisioning transaction to avoid SQLSTATE 42P16 when
            // expanding or reordering allowlist columns on an existing view.
            execute(connection, "DROP VIEW IF EXISTS " + view);
            execute(connection, createViewSql(spec, schema));
            execute(connection, "ALTER VIEW " + view + " OWNER TO " + quote(META_ROLE));
            execute(connection, "REVOKE ALL ON " + view + " FROM PUBLIC");
            if ("employee".equals(spec.producerPlugin())
                    && viewExists(connection, schema, LEGACY_EMPLOYEE_DOCUMENT_VIEW)) {
                String legacyView = qualified(schema, LEGACY_EMPLOYEE_DOCUMENT_VIEW);
                if (META_ROLE.equals(relationOwner(connection, legacyView))) {
                    execute(connection, "DROP VIEW IF EXISTS " + legacyView);
                    droppedLegacyDraft = true;
                }
            }
        } finally {
            resetRole(connection);
        }
        if (droppedLegacyDraft) {
            revokeLegacyDraftGrants(connection, tenantId);
        }
        boolean replacedColumns = existed && !previousColumns.equals(spec.viewColumns());
        boolean viewCreated = !existed || replacedColumns;
        return new ViewRecreateOutcome(viewCreated, replacedColumns);
    }

    private void revokeLegacyDraftGrants(Connection connection, UUID tenantId) throws SQLException {
        setLocalRole(connection, migratorRole);
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE core_meta.plugin_cross_plugin_grant"
                        + " SET status = 'REVOKED', revoked_at = now()"
                        + " WHERE tenant_id = ? AND producer_plugin = 'employee'"
                        + " AND view_name = ? AND status = 'ACTIVE'")) {
            statement.setObject(1, tenantId);
            statement.setString(2, LEGACY_EMPLOYEE_DOCUMENT_VIEW);
            statement.executeUpdate();
        } finally {
            resetRole(connection);
        }
    }

    private List<String> activeConsumersForView(Connection connection, UUID tenantId,
                                                ContractSpec spec) throws SQLException {
        List<String> consumers = new ArrayList<>();
        setLocalRole(connection, migratorRole);
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT DISTINCT consumer_plugin"
                        + " FROM core_meta.plugin_cross_plugin_grant"
                        + " WHERE tenant_id = ? AND producer_plugin = ?"
                        + " AND view_name = ? AND status = 'ACTIVE'"
                        + " ORDER BY consumer_plugin")) {
            statement.setObject(1, tenantId);
            statement.setString(2, spec.producerPlugin());
            statement.setString(3, spec.viewName());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    consumers.add(rows.getString(1));
                }
            }
        } finally {
            resetRole(connection);
        }
        return consumers;
    }

    private void grantConsumers(Connection connection, UUID tenantId, ContractSpec spec,
                                String producerSchema, String consumerRole,
                                List<String> existingActiveConsumers) throws SQLException {
        String view = qualified(producerSchema, spec.viewName());
        Set<String> targetRoles = new LinkedHashSet<>();
        targetRoles.add(consumerRole);
        for (String activeConsumer : existingActiveConsumers) {
            if (!spec.allowsConsumer(activeConsumer)) {
                continue;
            }
            String activeRole = schemaFor(tenantId, activeConsumer) + "_app";
            if (roleExists(connection, activeRole)) {
                targetRoles.add(activeRole);
            }
        }

        setLocalRole(connection, migratorRole);
        setLocalRole(connection, producerSchema + "_owner");
        try {
            execute(connection, "REVOKE CREATE ON SCHEMA " + quote(producerSchema)
                    + " FROM " + quote(META_ROLE));
            for (String role : targetRoles) {
                execute(connection, "GRANT USAGE ON SCHEMA " + quote(producerSchema)
                        + " TO " + quote(role));
            }
        } finally {
            resetRole(connection);
        }

        setLocalRole(connection, migratorRole);
        setLocalRole(connection, META_ROLE);
        try {
            execute(connection, "REVOKE ALL ON " + view + " FROM PUBLIC");
            for (String role : targetRoles) {
                execute(connection, "GRANT SELECT ON " + view + " TO " + quote(role));
            }
        } finally {
            resetRole(connection);
        }

        for (String role : targetRoles) {
            if (!hasTablePrivilege(connection, role, view, "SELECT")) {
                throw preflight("consumer SELECT grant was not applied for " + role);
            }
            if (hasSchemaPrivilege(connection, role, producerSchema, "CREATE")) {
                throw preflight("consumer must not have CREATE on the producer schema");
            }
            for (String privilege : List.of("INSERT", "UPDATE", "DELETE", "TRUNCATE",
                    "REFERENCES", "TRIGGER")) {
                if (hasTablePrivilege(connection, role, view, privilege)) {
                    throw preflight("contract view is not read-only for privilege " + privilege);
                }
            }
        }
        if (insteadOfTriggerCount(connection, view) > 0) {
            throw preflight("contract view has an INSTEAD OF trigger");
        }
    }

    private void upsertGrant(Connection connection, UUID tenantId, String consumer,
                             ContractSpec spec) throws SQLException {
        String columnsJson = toJson(spec.viewColumns());
        setLocalRole(connection, migratorRole);
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO core_meta.plugin_cross_plugin_grant"
                        + " (tenant_id, consumer_plugin, producer_plugin, contract_name,"
                        + " contract_version, view_name, columns, status, granted_by)"
                        + " VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb), 'ACTIVE', current_user)"
                        + " ON CONFLICT (tenant_id, consumer_plugin, producer_plugin,"
                        + " contract_name, contract_version)"
                        + " DO UPDATE SET status = 'ACTIVE', revoked_at = NULL,"
                        + " granted_at = now(), view_name = EXCLUDED.view_name,"
                        + " columns = EXCLUDED.columns, granted_by = EXCLUDED.granted_by")) {
            statement.setObject(1, tenantId);
            statement.setString(2, consumer);
            statement.setString(3, spec.producerPlugin());
            statement.setString(4, spec.contractName());
            statement.setString(5, spec.contractVersion());
            statement.setString(6, spec.viewName());
            statement.setString(7, columnsJson);
            statement.executeUpdate();
        } finally {
            resetRole(connection);
        }
    }

    private String createViewSql(ContractSpec spec, String schema) {
        StringBuilder sql = new StringBuilder("CREATE VIEW ")
                .append(qualified(schema, spec.viewName()))
                .append(" WITH (security_barrier = true) AS SELECT ");
        List<String> projections = new ArrayList<>();
        for (Map.Entry<String, String> entry : spec.columns().entrySet()) {
            String source = "s." + quote(entry.getKey());
            projections.add(entry.getKey().equals(entry.getValue())
                    ? source
                    : source + " AS " + quote(entry.getValue()));
        }
        sql.append(String.join(", ", projections));
        sql.append(" FROM ").append(qualified(schema, spec.sourceTable())).append(" s");
        if (spec.tenantScope() == TenantScope.TENANT_OR_SYSTEM) {
            // REV-S21-001 1.6 S-37: fail-closed when op_plugin_tenant() is NULL
            // so revoked/rogue roles always receive 0 rows (including system rows).
            sql.append(" WHERE public.op_plugin_tenant() IS NOT NULL")
                    .append(" AND (s.tenant_id IS NULL OR s.tenant_id = public.op_plugin_tenant())");
        } else {
            sql.append(" WHERE s.tenant_id = public.op_plugin_tenant()");
        }
        return sql.toString();
    }

    private <T> T inProvisioningTransaction(String lockKey, SqlWork<T> work) {
        try (Connection connection = datasourceService.openProvisionerConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                datasourceService.assertProvisionerReady(connection);
                setLocal(connection, "lock_timeout", String.valueOf(lockTimeoutMs));
                advisoryLock(connection, "plugin_contract_view:" + lockKey);
                T result = work.run(connection);
                resetRole(connection);
                connection.commit();
                return result;
            } catch (SQLException e) {
                rollbackQuietly(connection);
                LOG.errorf("Contract view provisioning SQL failure schema=%s sqlstate=%s: %s",
                        lockKey, e.getSQLState(), e.getMessage());
                throw new ApiException(500, PluginErrorCode.PLUGIN_DB_PREFLIGHT_FAILED,
                        "Contract view provisioning failed (SQLState " + e.getSQLState() + ")");
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // connection is closed below
                }
            }
        } catch (SQLException e) {
            LOG.errorf("Contract provisioning connection failed: %s", e.getMessage());
            throw new ApiException(503, CODE_PROVISIONER_NOT_READY,
                    "Cannot open the plugin provisioning connection");
        }
    }

    private void auditMeta(UUID tenantId, String pluginKey, String traceId, String phase,
                           String operation, ContractSpec spec, String consumer,
                           String consumerRole, String errorCode) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("phase", phase);
        detail.put("operation", operation);
        detail.put("contract", spec.contractName());
        detail.put("contract_version", spec.contractVersion());
        detail.put("view", spec.viewName());
        detail.put("producer", spec.producerPlugin());
        detail.put("data_classification", spec.dataClassification().name());
        if (consumer != null) {
            detail.put("consumer", consumer);
        }
        if (consumerRole != null) {
            detail.put("consumer_role", consumerRole);
        }
        if (errorCode != null) {
            detail.put("error_code", errorCode);
        }
        writeAudit(tenantId, pluginKey, traceId, ACTION_META_ROLE_USED, detail);
    }

    private void auditView(UUID tenantId, String pluginKey, String traceId, String action,
                           String consumer, String consumerRole, ContractSpec spec,
                           String status, String errorCode) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("contract", spec.contractName());
        detail.put("contract_version", spec.contractVersion());
        detail.put("view", spec.viewName());
        detail.put("producer", spec.producerPlugin());
        detail.put("data_classification", spec.dataClassification().name());
        detail.put("consumer", consumer);
        detail.put("consumer_role", consumerRole);
        detail.put("status", status);
        if (errorCode != null) {
            detail.put("error_code", errorCode);
        }
        writeAudit(tenantId, pluginKey, traceId, action, detail);
    }

    private void writeAudit(UUID tenantId, String pluginKey, String traceId, String action,
                            Map<String, Object> detail) {
        if (tenantId == null) {
            return;
        }
        try (Connection connection = datasourceService.openProvisionerConnection()) {
            if (!relationExists(connection, "core_meta.plugin_db_audit")) {
                LOG.debugf("Audit table absent; skipping %s for %s/%s",
                        action, tenantId, pluginKey);
                return;
            }
            connection.setAutoCommit(false);
            try {
                setLocalRole(connection, migratorRole);
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO core_meta.plugin_db_audit"
                                + " (tenant_id, plugin_key, action, actor, trace_id, detail)"
                                + " VALUES (?, ?, ?, session_user, ?, CAST(? AS jsonb))")) {
                    statement.setObject(1, tenantId);
                    statement.setString(2, pluginKey);
                    statement.setString(3, action);
                    statement.setString(4, traceId);
                    statement.setString(5, toJson(detail));
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(connection);
                LOG.warnf("Audit %s failed for %s/%s: %s", action, tenantId, pluginKey,
                        e.getMessage());
            }
        } catch (SQLException e) {
            LOG.warnf("Audit connection failed for %s/%s: %s", tenantId, pluginKey,
                    e.getMessage());
        }
    }

    private ContractSpec requireSpec(String contractName, String contractVersion) {
        if (contractName == null || contractVersion == null) {
            throw new ApiException(400, CODE_CONTRACT_UNSUPPORTED,
                    "Contract name and version are required");
        }
        Optional<ContractSpec> spec = PluginDbContractCatalog.find(contractName, contractVersion);
        return spec.orElseThrow(() -> new ApiException(400, CODE_CONTRACT_UNSUPPORTED,
                "Contract is not in the Core allowlist: " + contractName + "@" + contractVersion));
    }

    private String requireConsumer(ContractSpec spec, String consumerPlugin) {
        if (consumerPlugin == null || consumerPlugin.isBlank()) {
            throw new ApiException(400, CODE_CONTRACT_UNSUPPORTED,
                    "Consumer plugin is required");
        }
        // Manifest plugin keys may contain '-' (document-template); the
        // allowlist and audit/ledger use the raw key, only schema/role names
        // are sanitized.
        String consumer = consumerPlugin.trim().toLowerCase(Locale.ROOT);
        if (!spec.allowsConsumer(consumer)) {
            throw new ApiException(403, CODE_CONTRACT_UNSUPPORTED,
                    "Consumer is not allowed for contract " + spec.contractName());
        }
        return consumer;
    }

    private String schemaFor(UUID tenantId, String pluginKey) {
        if (tenantId == null) {
            throw new ApiException(400, PluginErrorCode.PLUGIN_DB_TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
        String suffix = tenantId.toString().replace("-", "").substring(0, 8)
                .toLowerCase(Locale.ROOT);
        String schema = schemaPrefix + suffix + "_" + sanitize(pluginKey);
        if (!SAFE_IDENTIFIER.matcher(schema).matches() || schema.length() > 63) {
            throw new ApiException(500, CODE_CONTRACT_PREFLIGHT_FAILED,
                    "Invalid plugin schema name");
        }
        return schema;
    }

    private static String sanitize(String pluginKey) {
        String value = pluginKey == null ? ""
                : pluginKey.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        return value.length() > 40 ? value.substring(0, 40) : value;
    }

    private ApiException preflight(String reason) {
        return new ApiException(409, CODE_CONTRACT_PREFLIGHT_FAILED,
                "Contract view preflight failed: " + reason);
    }

    private String errorCode(RuntimeException e) {
        if (e instanceof ApiException apiException) {
            return apiException.getCode();
        }
        return PluginErrorCode.PLUGIN_DB_PREFLIGHT_FAILED;
    }

    private boolean roleExists(Connection connection, String role) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_roles WHERE rolname = ?")) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean schemaExists(Connection connection, String schema) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_namespace WHERE nspname = ?")) {
            statement.setString(1, schema);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean tableExists(Connection connection, String schema, String table)
            throws SQLException {
        return relationExists(connection, qualified(schema, table));
    }

    private boolean relationExists(Connection connection, String qualifiedName)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT to_regclass(?)")) {
            statement.setString(1, qualifiedName);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getObject(1) != null;
            }
        }
    }

    private boolean columnExists(Connection connection, String schema, String table,
                                 String column) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM information_schema.columns"
                        + " WHERE table_schema = ? AND table_name = ? AND column_name = ?")) {
            statement.setString(1, schema);
            statement.setString(2, table);
            statement.setString(3, column);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private boolean viewExists(Connection connection, String schema, String viewName)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace"
                        + " WHERE n.nspname = ? AND c.relname = ? AND c.relkind = 'v'")) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private String relationOwner(Connection connection, String qualifiedName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT pg_get_userbyid(relowner) FROM pg_class WHERE oid = to_regclass(?)")) {
            statement.setString(1, qualifiedName);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    private List<String> viewColumns(Connection connection, String qualifiedName)
            throws SQLException {
        List<String> columns = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT a.attname FROM pg_attribute a"
                        + " WHERE a.attrelid = to_regclass(?) AND a.attnum > 0"
                        + " AND NOT a.attisdropped ORDER BY a.attnum")) {
            statement.setString(1, qualifiedName);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    columns.add(rows.getString(1));
                }
            }
        }
        return columns;
    }

    private int insteadOfTriggerCount(Connection connection, String qualifiedName)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT count(*) FROM pg_trigger WHERE tgrelid = to_regclass(?)"
                        + " AND NOT tgisinternal")) {
            statement.setString(1, qualifiedName);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private boolean hasSchemaPrivilege(Connection connection, String role, String schema,
                                       String privilege) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT has_schema_privilege(CAST(? AS name), CAST(? AS name), CAST(? AS text))")) {
            statement.setString(1, role);
            statement.setString(2, schema);
            statement.setString(3, privilege);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        }
    }

    private boolean hasTablePrivilege(Connection connection, String role, String table,
                                      String privilege) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT has_table_privilege(CAST(? AS name), ?, CAST(? AS text))")) {
            statement.setString(1, role);
            statement.setString(2, table);
            statement.setString(3, privilege);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        }
    }

    private boolean hasColumnPrivilege(Connection connection, String role, String schema,
                                       String table, String column) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT has_column_privilege(CAST(? AS name), ?, CAST(? AS text),"
                        + " CAST(? AS text))")) {
            statement.setString(1, role);
            statement.setString(2, qualified(schema, table));
            statement.setString(3, column);
            statement.setString(4, "SELECT");
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        }
    }

    private boolean hasSetMembership(Connection connection, String member, String role)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM pg_auth_members m"
                        + " JOIN pg_roles granted ON granted.oid = m.roleid"
                        + " JOIN pg_roles member_role ON member_role.oid = m.member"
                        + " WHERE granted.rolname = ? AND member_role.rolname = ?"
                        + " AND m.set_option")) {
            statement.setString(1, role);
            statement.setString(2, member);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private void advisoryLock(Connection connection, String key) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT pg_advisory_xact_lock(hashtext(?))")) {
            statement.setString(1, key);
            statement.execute();
        }
    }

    private void setLocalRole(Connection connection, String role) throws SQLException {
        if (role == null || !SAFE_IDENTIFIER.matcher(role).matches()) {
            throw new ApiException(500, CODE_CONTRACT_PREFLIGHT_FAILED,
                    "Invalid database role name");
        }
        execute(connection, "SET LOCAL ROLE " + quote(role));
    }

    private void resetRole(Connection connection) throws SQLException {
        execute(connection, "RESET ROLE");
    }

    private void setLocal(Connection connection, String key, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT set_config(?, ?, true)")) {
            statement.setString(1, key);
            statement.setString(2, value);
            statement.execute();
        }
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // best effort
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new ApiException(500, CODE_CONTRACT_PREFLIGHT_FAILED,
                    "Cannot serialize audit detail");
        }
    }

    private String qualified(String schema, String relation) {
        return quote(schema) + "." + quote(relation);
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private String quoteCsv(List<String> identifiers) {
        List<String> quoted = new ArrayList<>();
        for (String identifier : identifiers) {
            quoted.add(quote(identifier));
        }
        return String.join(", ", quoted);
    }
}
