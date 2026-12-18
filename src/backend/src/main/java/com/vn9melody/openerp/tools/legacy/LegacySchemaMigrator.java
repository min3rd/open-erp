package com.vn9melody.openerp.tools.legacy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Legacy schema data migrator for Sprint 22 / W1 (DES-DB-S22-001 9).
 *
 * <p>Copies tenant data from legacy per-tenant plugin schemas
 * {@code tenant_<id8>_<plugin>} into the unified {@code public} schema tables
 * created by Flyway V12. Mapping is driven strictly by the
 * {@code public.tenant_plugins} ledger ({@code storage_schema}); the migrator
 * never guesses a tenant from the schema prefix.</p>
 *
 * <p>Modes: {@code dry-run}, {@code apply}, {@code verify}, {@code rollback}.
 * Pure JDBC + Jackson; no CLI library.</p>
 */
public class LegacySchemaMigrator {

    public static final String SYSTEM_TENANT_ID = "00000000-0000-0000-0000-000000000001";
    public static final String MIGRATION_LOCK_KEY = "openerp_legacy_schema_migration";

    public static final List<String> MODULE_ORDER = List.of(
            "catalog", "org-structure", "employee", "form", "workflow",
            "attendance", "document-template", "in-app-notification",
            "office-webapp", "inventory");

    public static final Map<String, List<String>> MODULE_TABLES = buildModuleTables();

    /**
     * Catalog tables whose tenant_id column is nullable (shared system rows).
     * The Sprint 21 baseline counted 4; migration source V1.0.1 also seeds
     * catalog_type_relations with tenant_id NULL, so it is included here.
     */
    public static final Set<String> NULLABLE_TENANT_TABLES = Set.of(
            "catalog_types", "catalog_items", "catalog_item_edges", "catalog_audit",
            "catalog_type_relations");

    /** Legacy plugin_key / schema suffix -> module key mapping (fail-closed). */
    public static final Map<String, String> LEGACY_PLUGIN_TO_MODULE_KEY = buildLegacyPluginMap();

    public static final String ERR_FORBIDDEN_ROLE = "LEGACY_MIGRATION_FORBIDDEN_ROLE";
    public static final String ERR_TARGET_NOT_READY = "LEGACY_MIGRATION_TARGET_NOT_READY";
    public static final String ERR_UNKNOWN_PLUGIN = "LEGACY_MIGRATION_UNKNOWN_PLUGIN";
    public static final String ERR_SCHEMA_CONFLICT = "LEGACY_MIGRATION_SCHEMA_CONFLICT";
    public static final String ERR_ORPHAN_SCHEMA = "LEGACY_MIGRATION_ORPHAN_SCHEMA";
    public static final String ERR_UNKNOWN_TABLE = "LEGACY_MIGRATION_UNKNOWN_TABLE";
    public static final String ERR_COLUMN_MISMATCH = "LEGACY_MIGRATION_COLUMN_MISMATCH";
    public static final String ERR_TENANT_MISMATCH = "LEGACY_MIGRATION_TENANT_MISMATCH";
    public static final String ERR_NULL_TENANT = "LEGACY_MIGRATION_NULL_TENANT";
    public static final String ERR_NO_PRIMARY_KEY = "LEGACY_MIGRATION_NO_PRIMARY_KEY";
    public static final String ERR_CONFLICT_DIFF = "LEGACY_MIGRATION_CONFLICT_DIFF";
    public static final String ERR_TRIGGER_REJECTED = "LEGACY_MIGRATION_TRIGGER_REJECTED";
    public static final String ERR_VERIFY_FAILED = "LEGACY_MIGRATION_VERIFY_FAILED";
    public static final String ERR_ROLLBACK_CONFLICT = "LEGACY_MIGRATION_ROLLBACK_CONFLICT";
    public static final String ERR_RUN_REQUIRED = "LEGACY_MIGRATION_RUN_REQUIRED";
    public static final String ERR_RUN_NOT_FOUND = "LEGACY_MIGRATION_RUN_NOT_FOUND";
    public static final String ERR_RUN_NOT_APPLY = "LEGACY_MIGRATION_RUN_NOT_APPLY";
    public static final String ERR_BACKUP_REQUIRED = "LEGACY_MIGRATION_BACKUP_REQUIRED";
    public static final String ERR_UNKNOWN_MODULE = "LEGACY_MIGRATION_UNKNOWN_MODULE";
    public static final String ERR_USAGE = "LEGACY_MIGRATION_USAGE";
    public static final String ERR_CONNECTION_FAILED = "LEGACY_MIGRATION_CONNECTION_FAILED";
    public static final String ERR_DB_ERROR = "LEGACY_MIGRATION_DB_ERROR";
    public static final String ERR_INTERNAL = "LEGACY_MIGRATION_INTERNAL_ERROR";

    private static final Set<String> MODES = Set.of("dry-run", "apply", "verify", "rollback");
    private static final Pattern SCHEMA_PATTERN = Pattern.compile("^tenant_([0-9a-f]{8})_([a-z0-9_-]+)$");
    private static final ObjectMapper MAPPER = newMapper();

    // -----------------------------------------------------------------
    // CLI options
    // -----------------------------------------------------------------

    public record Options(
            String mode,
            UUID tenantFilter,
            String moduleFilter,
            String jdbcUrl,
            String user,
            String password,
            String backupConfirmed,
            UUID rollbackRunId,
            String reportOut) {

        public static Options parse(String[] args) {
            String mode = "dry-run";
            UUID tenant = null;
            String module = null;
            String jdbcUrl = envOrDefault("OPENERP_MIGRATION_JDBC_URL",
                    "jdbc:postgresql://localhost:5432/openerp");
            String user = envOrDefault("OPENERP_MIGRATION_DB_USER", "openerp");
            String password = envOrDefault("OPENERP_MIGRATION_DB_PASSWORD",
                    envOrDefault("OPENERP_DB_PASSWORD", ""));
            String backup = null;
            UUID run = null;
            String reportOut = null;

            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    String arg = args[i];
                    if ("--help".equals(arg) || "-h".equals(arg)) {
                        return null;
                    }
                    if (!arg.startsWith("--")) {
                        throw new LegacySchemaMigrationException(ERR_USAGE, "Unexpected argument: " + arg);
                    }
                    if (i + 1 >= args.length) {
                        throw new LegacySchemaMigrationException(ERR_USAGE, "Missing value for option " + arg);
                    }
                    String value = args[++i];
                    switch (arg) {
                        case "--mode" -> mode = value;
                        case "--tenant" -> tenant = parseUuid(value, "--tenant");
                        case "--module" -> module = normalizeModuleKey(value);
                        case "--jdbc-url" -> jdbcUrl = value;
                        case "--user" -> user = value;
                        case "--password" -> password = value;
                        case "--backup-confirmed" -> backup = value;
                        case "--run" -> run = parseUuid(value, "--run");
                        case "--report-out" -> reportOut = value;
                        default -> throw new LegacySchemaMigrationException(ERR_USAGE, "Unknown option: " + arg);
                    }
                }
            }
            if (!MODES.contains(mode)) {
                throw new LegacySchemaMigrationException(ERR_USAGE,
                        "Unsupported --mode '" + mode + "' (expected dry-run|apply|verify|rollback)");
            }
            return new Options(mode, tenant, module, jdbcUrl, user, password, backup, run, reportOut);
        }

        public static String usage() {
            return """
                    Usage: LegacySchemaMigrator --mode dry-run|apply|verify|rollback [options]

                      --mode <mode>               dry-run (default) | apply | verify | rollback
                      --tenant <uuid>             restrict to one tenant
                      --module <key>              restrict to one module (module key or legacy alias)
                      --jdbc-url <url>            PostgreSQL JDBC URL (default: jdbc:postgresql://localhost:5432/openerp)
                      --user <user>               migration role (never openerp_app)
                      --password <password>       password (or env OPENERP_MIGRATION_DB_PASSWORD)
                      --backup-confirmed <path>   mandatory for apply; readable pre-migration backup file
                      --run <run_id>              mandatory for rollback; run_id of an apply run
                      --report-out <file.json>    write the JSON report to a file instead of stdout
                    """;
        }
    }

    public static void main(String[] args) {
        int exit = 0;
        try {
            Options options = Options.parse(args);
            if (options == null) {
                System.out.println(Options.usage());
                return;
            }
            LegacySchemaMigrator migrator = new LegacySchemaMigrator();
            LegacySchemaMigrationReport report = migrator.execute(options);
            String json = toJson(report);
            if (options.reportOut() != null && !options.reportOut().isBlank()) {
                Path out = Path.of(options.reportOut());
                if (out.getParent() != null) {
                    Files.createDirectories(out.getParent());
                }
                Files.writeString(out, json, StandardCharsets.UTF_8);
            } else {
                System.out.println(json);
            }
            exit = "OK".equals(report.status()) || "ROLLED_BACK".equals(report.status()) ? 0 : 1;
        } catch (LegacySchemaMigrationException e) {
            System.err.println(errorJson(e.getErrorCode(), e.getMessage()));
            exit = 1;
        } catch (Exception e) {
            System.err.println(errorJson(ERR_INTERNAL, e.getMessage()));
            exit = 1;
        }
        System.exit(exit);
    }

    public static String toJson(LegacySchemaMigrationReport report) {
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(report);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize report: " + e.getMessage(), e);
        }
    }

    private static String errorJson(String code, String message) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("status", "FAILED");
        error.put("error_code", code);
        error.put("error_message", message);
        try {
            return MAPPER.writeValueAsString(error);
        } catch (Exception e) {
            return "{\"status\":\"FAILED\",\"error_code\":\"" + code + "\"}";
        }
    }

    public static String normalizeModuleKey(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new LegacySchemaMigrationException(ERR_UNKNOWN_MODULE, "Module key is blank");
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        String mapped = LEGACY_PLUGIN_TO_MODULE_KEY.get(lower);
        if (mapped != null) {
            return mapped;
        }
        if (MODULE_ORDER.contains(lower)) {
            return lower;
        }
        throw new LegacySchemaMigrationException(ERR_UNKNOWN_MODULE, "Unknown module key: " + raw);
    }

    private static ObjectMapper newMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        return mapper;
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static UUID parseUuid(String value, String option) {
        try {
            return UUID.fromString(value);
        } catch (Exception e) {
            throw new LegacySchemaMigrationException(ERR_USAGE, "Invalid UUID for " + option + ": " + value);
        }
    }

    // -----------------------------------------------------------------
    // Main execution
    // -----------------------------------------------------------------

    public LegacySchemaMigrationReport execute(Options options) {
        if (options == null) {
            throw new LegacySchemaMigrationException(ERR_USAGE, "Options are required");
        }
        Instant startedInstant = Instant.now();
        UUID runId = UUID.randomUUID();
        List<String> warnings = new ArrayList<>();
        Map<UUID, TenantAcc> tenantAccs = new LinkedHashMap<>();
        String errorCode = null;
        String errorMessage = null;
        Connection conn = null;
        Connection runConn = null;
        boolean locked = false;
        boolean runStarted = false;
        Map<String, Object> detailsRoot = new LinkedHashMap<>();

        try {
            conn = connect(options);
            String currentUser = queryString(conn, "SELECT current_user");
            if ("openerp_app".equalsIgnoreCase(currentUser)) {
                throw new LegacySchemaMigrationException(ERR_FORBIDDEN_ROLE,
                        "LegacySchemaMigrator must not run as runtime role openerp_app");
            }
            collectRoleWarnings(conn, warnings);
            if (!tableExists(conn, "public", "legacy_migration_runs")) {
                throw new LegacySchemaMigrationException(ERR_TARGET_NOT_READY,
                        "public.legacy_migration_runs is missing; apply the V12 migrations first");
            }
            runConn = connect(options);
            insertRunStart(runConn, runId, options, startedInstant);
            runStarted = true;

            advisoryLock(conn);
            locked = true;

            ensureTargetReady(conn);

            if ("rollback".equals(options.mode())) {
                executeRollback(conn, options, tenantAccs, detailsRoot);
            } else {
                if ("apply".equals(options.mode())) {
                    requireBackup(options.backupConfirmed());
                }
                List<LedgerRow> ledger = readLedger(conn, warnings);
                List<LedgerRow> selected = selectLedgerRows(ledger, options);
                List<TableTask> tasks = validateAndBuildTasks(conn, ledger, selected, options, warnings);
                switch (options.mode()) {
                    case "dry-run" -> executeDryRun(conn, tasks, tenantAccs);
                    case "verify" -> executeVerify(conn, tasks, tenantAccs);
                    case "apply" -> executeApply(conn, options, tasks, tenantAccs, detailsRoot);
                    default -> throw new LegacySchemaMigrationException(ERR_USAGE,
                            "Unsupported mode: " + options.mode());
                }
            }
        } catch (LegacySchemaMigrationException e) {
            errorCode = e.getErrorCode();
            errorMessage = e.getMessage();
        } catch (SQLException e) {
            errorCode = ERR_DB_ERROR;
            errorMessage = e.getMessage();
        } catch (RuntimeException e) {
            errorCode = ERR_INTERNAL;
            errorMessage = e.getMessage();
        }

        Instant finishedInstant = Instant.now();
        String status = errorCode == null
                ? ("rollback".equals(options.mode()) ? "ROLLED_BACK" : "OK")
                : "FAILED";

        if (runStarted && runConn != null) {
            try {
                Map<String, Object> summary = buildSummary(tenantAccs, warnings);
                updateRunFinal(runConn, runId, status, finishedInstant, summary, detailsRoot,
                        errorCode, errorMessage);
            } catch (Exception ignored) {
                // Journal update is best effort.
            }
        }
        if (locked && conn != null) {
            unlockQuietly(conn);
        }
        closeQuietly(conn);
        closeQuietly(runConn);

        return new LegacySchemaMigrationReport(
                runId.toString(), options.mode(), status, errorCode, errorMessage,
                startedInstant.toString(), finishedInstant.toString(),
                toTenantReports(tenantAccs), warnings);
    }

    // -----------------------------------------------------------------
    // Static module catalog / legacy mapping
    // -----------------------------------------------------------------

    private static Map<String, List<String>> buildModuleTables() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put("catalog", List.of(
                "catalog_types", "catalog_items", "catalog_item_edges", "catalog_type_grants",
                "catalog_audit", "catalog_type_relations",
                "plg_catalog_cross_plugin_inbox", "plg_catalog_catalog_sync_inbox"));
        map.put("org-structure", List.of(
                "plg_organization_branches", "plg_organization_departments",
                "plg_organization_memberships", "plg_organization_branch_access",
                "plg_organization_outbox"));
        map.put("employee", List.of(
                "plg_employee_profiles", "plg_employee_assignments",
                "plg_employee_reporting_relationships", "plg_employee_documents",
                "plg_employee_contracts", "plg_employee_job_history",
                "plg_employee_field_config", "plg_employee_approval_config",
                "plg_employee_change_requests", "plg_employee_change_request_steps",
                "plg_employee_onboarding_invites", "plg_employee_update_campaigns",
                "plg_employee_update_campaign_recipients", "plg_employee_consents",
                "plg_employee_privacy_requests", "plg_employee_outbox",
                "plg_employee_cross_plugin_inbox"));
        map.put("form", List.of(
                "plg_form_definitions", "plg_form_definitions_versions", "plg_form_responses",
                "plg_form_files", "plg_form_public_events"));
        map.put("workflow", List.of(
                "plg_workflow_definitions", "plg_workflow_instances", "plg_workflow_tasks",
                "plg_workflow_events", "plg_workflow_triggers", "plg_workflow_webhook_endpoints"));
        map.put("attendance", List.of(
                "plg_attendance_shift_definitions", "plg_attendance_shift_templates",
                "plg_attendance_shift_assignments", "plg_attendance_holidays",
                "plg_attendance_logs", "plg_attendance_records", "plg_attendance_ot_windows",
                "plg_attendance_hanging_checks", "plg_attendance_devices",
                "plg_attendance_settings", "plg_attendance_employee_refs",
                "plg_attendance_outbox", "plg_attendance_request_types",
                "plg_attendance_requests", "plg_attendance_leave_types",
                "plg_attendance_leave_ledger", "plg_attendance_leave_balances",
                "plg_attendance_timesheets", "plg_attendance_timesheet_confirmations",
                "plg_attendance_export_templates", "plg_attendance_audit_logs"));
        map.put("document-template", List.of(
                "plg_doctpl_templates", "plg_doctpl_template_versions",
                "plg_doctpl_runtime_param_bindings", "plg_doctpl_data_sources",
                "plg_doctpl_approval_logs", "plg_doctpl_template_diffs",
                "plg_doctpl_output_snapshots", "plg_doctpl_output_revocations",
                "plg_doctpl_print_counters", "plg_doctpl_reprint_overrides",
                "plg_doctpl_distribution_ledger", "plg_doctpl_email_logs",
                "plg_doctpl_batch_jobs", "plg_doctpl_mail_channels",
                "plg_doctpl_brand_assets", "plg_doctpl_tenant_policies"));
        map.put("in-app-notification", List.of(
                "plg_in_app_notification_notifications", "plg_in_app_notification_preferences"));
        map.put("office-webapp", List.of(
                "plg_office_documents", "plg_office_document_versions",
                "plg_office_document_permissions"));
        map.put("inventory", List.of(
                "warehouses", "warehouse_zones", "warehouse_racks", "warehouse_bins", "skus",
                "sku_uoms", "lots", "serials", "stock_ledger_entries", "stock_balances",
                "stock_reservations", "period_locks", "avco_cost_history", "inventory_vouchers",
                "inventory_voucher_lines", "qc_inspections", "transfer_discrepancies",
                "stocktake_sessions", "stocktake_lines", "approval_history",
                "inventory_audit_logs", "inventory_lineage", "inventory_outbox",
                "inventory_inbox", "inventory_form_snapshots"));
        Map<String, List<String>> immutable = new LinkedHashMap<>();
        map.forEach((key, value) -> immutable.put(key, List.copyOf(value)));
        return Collections.unmodifiableMap(immutable);
    }

    private static Map<String, String> buildLegacyPluginMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("catalog", "catalog");
        for (String key : List.of("org-structure", "organization", "organization-plugin",
                "organization_plugin", "org_structure")) {
            map.put(key, "org-structure");
        }
        map.put("employee", "employee");
        map.put("form", "form");
        map.put("workflow", "workflow");
        map.put("attendance", "attendance");
        for (String key : List.of("document-template", "doctpl", "document_template",
                "document-template-plugin")) {
            map.put(key, "document-template");
        }
        for (String key : List.of("in-app-notification", "in_app_notification", "notification",
                "notification-plugin", "notification_plugin")) {
            map.put(key, "in-app-notification");
        }
        for (String key : List.of("office-webapp", "office_webapp", "office",
                "office-webapp-plugin")) {
            map.put(key, "office-webapp");
        }
        map.put("inventory", "inventory");
        return Collections.unmodifiableMap(map);
    }

    private static String moduleOfTable(String table) {
        for (Map.Entry<String, List<String>> entry : MODULE_TABLES.entrySet()) {
            if (entry.getValue().contains(table)) {
                return entry.getKey();
            }
        }
        return null;
    }

    // -----------------------------------------------------------------
    // Data model
    // -----------------------------------------------------------------

    private record LedgerRow(UUID tenantId, String pluginKey, String status, String storageSchema) {}

    private record ColumnMeta(
            String name,
            int ordinal,
            boolean nullable,
            String defaultExpr,
            String generated,
            String identity) {

        boolean hasDefault() {
            return defaultExpr != null && !defaultExpr.isBlank();
        }

        boolean isGenerated() {
            return generated != null && !generated.isEmpty();
        }

        boolean isIdentity() {
            return identity != null && !identity.isEmpty();
        }

        boolean isIdentityAlways() {
            return "a".equals(identity);
        }

        boolean isSequenceBacked() {
            return isIdentity() || (defaultExpr != null && defaultExpr.contains("nextval("));
        }
    }

    private record FkMeta(
            String name,
            String parentSchema,
            String parentTable,
            List<String> childColumns,
            List<String> parentColumns) {}

    private record TableMeta(
            String schema,
            String table,
            List<ColumnMeta> columns,
            List<String> pkColumns,
            List<FkMeta> fks) {

        Map<String, ColumnMeta> byName() {
            Map<String, ColumnMeta> map = new LinkedHashMap<>();
            for (ColumnMeta column : columns) {
                map.put(column.name(), column);
            }
            return map;
        }
    }

    private record TableTask(
            LedgerRow ledger,
            String moduleKey,
            String sourceSchema,
            String table,
            TableMeta source,
            TableMeta target,
            List<String> commonColumns,
            List<String> insertColumns,
            List<String> checksumColumns,
            List<String> pkColumns,
            List<FkMeta> fks) {}

    private record TableStats(
            TableTask task,
            long sourceRows,
            long targetRowsExisting,
            long conflictDiffCount,
            String sourceChecksum,
            String targetChecksum,
            long fkOrphans) {}

    private record ValidationError(String code, String message) {}

    private record ApplyResult(
            long inserted,
            String targetChecksum,
            String insertedChecksum,
            List<Map<String, Object>> insertedRows) {}

    private record RollbackTable(
            String tenantId,
            String moduleKey,
            String sourceSchema,
            String table,
            List<String> pkColumns,
            List<String> checksumColumns,
            List<Map<String, String>> insertedRows,
            String insertedChecksum) {}

    private record RollbackResult(
            String table,
            long existingCount,
            long deleted,
            String currentChecksum,
            String status) {}

    private static final class TableAcc {
        final String table;
        final long sourceRows;
        final long targetRowsExisting;
        final long inserted;
        final long skippedExisting;
        final String sourceChecksum;
        final String targetChecksum;
        final long conflictDiffCount;
        final long insertedEstimate;
        final String status;
        final List<String> pkColumns;
        final List<String> checksumColumns;
        final List<Map<String, Object>> insertedRows;
        final String insertedChecksum;

        TableAcc(String table, long sourceRows, long targetRowsExisting, long inserted,
                 long skippedExisting, String sourceChecksum, String targetChecksum,
                 long conflictDiffCount, long insertedEstimate, String status,
                 List<String> pkColumns, List<String> checksumColumns,
                 List<Map<String, Object>> insertedRows, String insertedChecksum) {
            this.table = table;
            this.sourceRows = sourceRows;
            this.targetRowsExisting = targetRowsExisting;
            this.inserted = inserted;
            this.skippedExisting = skippedExisting;
            this.sourceChecksum = sourceChecksum;
            this.targetChecksum = targetChecksum;
            this.conflictDiffCount = conflictDiffCount;
            this.insertedEstimate = insertedEstimate;
            this.status = status;
            this.pkColumns = pkColumns == null ? List.of() : pkColumns;
            this.checksumColumns = checksumColumns == null ? List.of() : checksumColumns;
            this.insertedRows = insertedRows == null ? List.of() : insertedRows;
            this.insertedChecksum = insertedChecksum == null ? "" : insertedChecksum;
        }
    }

    private static final class ModuleAcc {
        final String moduleKey;
        final String sourceSchema;
        final List<TableAcc> tables = new ArrayList<>();

        ModuleAcc(String moduleKey, String sourceSchema) {
            this.moduleKey = moduleKey;
            this.sourceSchema = sourceSchema;
        }
    }

    private static final class TenantAcc {
        final UUID tenantId;
        final Map<String, ModuleAcc> modules = new LinkedHashMap<>();

        TenantAcc(UUID tenantId) {
            this.tenantId = tenantId;
        }
    }

    // -----------------------------------------------------------------
    // Validation + task building
    // -----------------------------------------------------------------

    private List<TableTask> validateAndBuildTasks(
            Connection conn,
            List<LedgerRow> fullLedger,
            List<LedgerRow> selected,
            Options options,
            List<String> warnings) throws SQLException {

        List<ValidationError> errors = new ArrayList<>();
        Map<String, LedgerRow> schemaOwners = new LinkedHashMap<>();
        Map<String, LedgerRow> tenantModuleOwners = new LinkedHashMap<>();
        Set<String> allLedgerSchemas = new HashSet<>();

        for (LedgerRow row : fullLedger) {
            String pluginKey = row.pluginKey() == null ? "" : row.pluginKey().toLowerCase(Locale.ROOT);
            String schema = row.storageSchema();
            allLedgerSchemas.add(schema);
            String moduleKey = LEGACY_PLUGIN_TO_MODULE_KEY.get(pluginKey);
            if (moduleKey == null) {
                if (schema != null && schemaExists(conn, schema)) {
                    errors.add(new ValidationError(ERR_UNKNOWN_PLUGIN,
                            "Unknown plugin_key '" + row.pluginKey() + "' with existing schema " + schema
                                    + " (tenant " + row.tenantId() + ")"));
                } else {
                    addWarning(warnings, "SKIPPED_UNKNOWN_PLUGIN:tenant=" + row.tenantId()
                            + ":plugin=" + row.pluginKey() + ":schema=" + schema);
                }
                continue;
            }
            Matcher matcher = SCHEMA_PATTERN.matcher(schema == null ? "" : schema);
            if (!matcher.matches()) {
                // Legacy/corrupt ledger rows (for example storage_schema='public'
                // written by old bootstrap migrations) are not managed tenant
                // schemas; skip them with a warning instead of failing the run.
                addWarning(warnings, "SKIPPED_NON_MANAGED_SCHEMA:tenant=" + row.tenantId()
                        + ":plugin=" + row.pluginKey() + ":schema=" + schema);
                continue;
            }
            String suffix = matcher.group(2).toLowerCase(Locale.ROOT);
            String suffixModule = LEGACY_PLUGIN_TO_MODULE_KEY.get(suffix);
            if (suffixModule == null || !suffixModule.equals(moduleKey)) {
                errors.add(new ValidationError(ERR_SCHEMA_CONFLICT,
                        "Schema " + schema + " (module " + (suffixModule == null ? "unknown" : suffixModule)
                                + ") conflicts with plugin_key '" + row.pluginKey() + "' (module " + moduleKey + ")"));
            }
            LedgerRow previous = schemaOwners.putIfAbsent(schema, row);
            if (previous != null && !(previous.tenantId().equals(row.tenantId())
                    && previous.pluginKey().equals(row.pluginKey()))) {
                errors.add(new ValidationError(ERR_SCHEMA_CONFLICT,
                        "storage_schema " + schema + " is shared by multiple ledger rows: "
                                + previous.tenantId() + "/" + previous.pluginKey() + " and "
                                + row.tenantId() + "/" + row.pluginKey()));
            }
            String tenantModuleKey = row.tenantId() + "|" + moduleKey;
            LedgerRow prevTm = tenantModuleOwners.putIfAbsent(tenantModuleKey, row);
            if (prevTm != null) {
                errors.add(new ValidationError(ERR_SCHEMA_CONFLICT,
                        "Multiple ledger rows map to tenant " + row.tenantId() + " module " + moduleKey));
            }
        }

        // Orphan schema scan: every tenant_<id8>_* schema must be present in the ledger.
        List<String> allSchemas = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT nspname FROM pg_namespace WHERE nspname ~ '^tenant_[0-9a-f]{8}_.+' ORDER BY nspname");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                allSchemas.add(rs.getString(1));
            }
        }
        for (String schema : allSchemas) {
            if (allLedgerSchemas.contains(schema)) {
                continue;
            }
            if (!orphanRelevant(schema, options)) {
                continue;
            }
            errors.add(new ValidationError(ERR_ORPHAN_SCHEMA,
                    "Orphan legacy schema not present in tenant_plugins ledger: " + schema));
        }

        List<TableTask> tasks = new ArrayList<>();
        Map<String, TableMeta> targetCache = new HashMap<>();

        for (LedgerRow row : selected) {
            String pluginKey = row.pluginKey() == null ? "" : row.pluginKey().toLowerCase(Locale.ROOT);
            String moduleKey = LEGACY_PLUGIN_TO_MODULE_KEY.get(pluginKey);
            String schema = row.storageSchema();
            if (moduleKey == null || schema == null || !SCHEMA_PATTERN.matcher(schema).matches()) {
                continue;
            }
            if (!schemaExists(conn, schema)) {
                addWarning(warnings, "SKIPPED_MISSING_SCHEMA:tenant=" + row.tenantId()
                        + ":module=" + moduleKey + ":schema=" + schema);
                continue;
            }
            List<String> moduleTables = MODULE_TABLES.get(moduleKey);
            List<String> sourceTables = listBaseTables(conn, schema);
            List<String> knownTables = new ArrayList<>();
            for (String sourceTable : sourceTables) {
                if (!moduleTables.contains(sourceTable)) {
                    errors.add(new ValidationError(ERR_UNKNOWN_TABLE,
                            "Unknown source table " + schema + "." + sourceTable + " for module " + moduleKey));
                } else {
                    knownTables.add(sourceTable);
                }
            }
            Collections.sort(knownTables);
            List<TableTask> schemaTasks = new ArrayList<>();
            for (String table : knownTables) {
                TableMeta source = loadMeta(conn, schema, table, false);
                TableMeta target = targetCache.get(table);
                if (target == null) {
                    target = loadMeta(conn, "public", table, true);
                    targetCache.put(table, target);
                }
                if (source.columns().isEmpty() || target.columns().isEmpty()) {
                    errors.add(new ValidationError(ERR_COLUMN_MISMATCH,
                            "Cannot inspect columns for " + schema + "." + table + " / public." + table));
                    continue;
                }
                Map<String, ColumnMeta> sourceByName = source.byName();
                Map<String, ColumnMeta> targetByName = target.byName();
                boolean columnsOk = true;
                for (ColumnMeta sourceColumn : source.columns()) {
                    if (!targetByName.containsKey(sourceColumn.name())) {
                        errors.add(new ValidationError(ERR_COLUMN_MISMATCH,
                                "Source column " + schema + "." + table + "." + sourceColumn.name()
                                        + " does not exist in public." + table));
                        columnsOk = false;
                    }
                }
                for (ColumnMeta targetColumn : target.columns()) {
                    if (!sourceByName.containsKey(targetColumn.name())
                            && !targetColumn.nullable()
                            && !targetColumn.hasDefault()
                            && !targetColumn.isGenerated()
                            && !targetColumn.isIdentity()) {
                        errors.add(new ValidationError(ERR_COLUMN_MISMATCH,
                                "Target NOT NULL column public." + table + "." + targetColumn.name()
                                        + " has no default and is missing in " + schema + "." + table));
                        columnsOk = false;
                    }
                }
                List<String> commonColumns = new ArrayList<>();
                List<String> insertColumns = new ArrayList<>();
                for (ColumnMeta targetColumn : target.columns()) {
                    if (sourceByName.containsKey(targetColumn.name())) {
                        commonColumns.add(targetColumn.name());
                        if (!targetColumn.isGenerated()) {
                            insertColumns.add(targetColumn.name());
                        }
                    }
                }
                List<String> pkColumns = target.pkColumns();
                if (pkColumns == null || pkColumns.isEmpty()
                        || source.pkColumns() == null || source.pkColumns().isEmpty()) {
                    errors.add(new ValidationError(ERR_NO_PRIMARY_KEY,
                            "Table " + schema + "." + table + " has no primary key (source/target)"));
                    columnsOk = false;
                } else if (!new HashSet<>(source.pkColumns()).equals(new HashSet<>(pkColumns))) {
                    errors.add(new ValidationError(ERR_COLUMN_MISMATCH,
                            "Primary key columns differ between " + schema + "." + table
                                    + " and public." + table));
                    columnsOk = false;
                } else if (!commonColumns.containsAll(pkColumns)) {
                    errors.add(new ValidationError(ERR_COLUMN_MISMATCH,
                            "Primary key columns missing in common column set for " + schema + "." + table));
                    columnsOk = false;
                }
                if (columnsOk) {
                    ColumnMeta targetTenant = targetByName.get("tenant_id");
                    boolean targetTenantNullable = targetTenant == null || targetTenant.nullable();
                    if (sourceByName.containsKey("tenant_id")) {
                        long mismatch = count(conn,
                                "SELECT count(*) FROM " + qualified(schema, table)
                                        + " WHERE tenant_id IS NOT NULL AND tenant_id <> ?",
                                row.tenantId());
                        if (mismatch > 0) {
                            errors.add(new ValidationError(ERR_TENANT_MISMATCH,
                                    "Source rows in " + schema + "." + table + " have tenant_id <> "
                                            + row.tenantId() + " (" + mismatch + " rows)"));
                            columnsOk = false;
                        }
                        if (!targetTenantNullable) {
                            long nullTenant = count(conn,
                                    "SELECT count(*) FROM " + qualified(schema, table)
                                            + " WHERE tenant_id IS NULL");
                            if (nullTenant > 0) {
                                errors.add(new ValidationError(ERR_NULL_TENANT,
                                        "Source rows in " + schema + "." + table
                                                + " have tenant_id NULL on a non-nullable target table ("
                                                + nullTenant + " rows)"));
                                columnsOk = false;
                            }
                        }
                    }
                }
                if (columnsOk) {
                    schemaTasks.add(new TableTask(row, moduleKey, schema, table, source, target,
                            commonColumns, insertColumns, commonColumns, pkColumns, target.fks()));
                }
            }
            tasks.addAll(orderTables(schemaTasks, moduleKey, warnings));
        }

        if (!errors.isEmpty()) {
            ValidationError first = errors.get(0);
            StringBuilder message = new StringBuilder();
            for (int i = 0; i < errors.size(); i++) {
                if (i > 0) {
                    message.append(" | ");
                }
                message.append(errors.get(i).code()).append(": ").append(errors.get(i).message());
            }
            throw new LegacySchemaMigrationException(first.code(), message.toString());
        }
        return tasks;
    }

    private boolean orphanRelevant(String schema, Options options) {
        Matcher matcher = SCHEMA_PATTERN.matcher(schema);
        if (!matcher.matches()) {
            return true;
        }
        if (options.tenantFilter() != null) {
            String tenantId8 = options.tenantFilter().toString().replace("-", "")
                    .substring(0, 8).toLowerCase(Locale.ROOT);
            if (!tenantId8.equals(matcher.group(1))) {
                return false;
            }
        }
        if (options.moduleFilter() != null) {
            String suffixModule = LEGACY_PLUGIN_TO_MODULE_KEY.get(matcher.group(2).toLowerCase(Locale.ROOT));
            if (suffixModule != null && !suffixModule.equals(options.moduleFilter())) {
                return false;
            }
        }
        return true;
    }

    private List<TableTask> orderTables(List<TableTask> tasks, String moduleKey, List<String> warnings) {
        Map<String, TableTask> byName = new LinkedHashMap<>();
        for (TableTask task : tasks) {
            byName.put(task.table(), task);
        }
        Map<String, Set<String>> parents = new LinkedHashMap<>();
        Map<String, Set<String>> children = new LinkedHashMap<>();
        for (TableTask task : tasks) {
            parents.put(task.table(), new TreeSet<>());
        }
        for (TableTask task : tasks) {
            for (FkMeta fk : task.fks()) {
                String parentModule = moduleOfTable(fk.parentTable());
                if (!"public".equals(fk.parentSchema()) || parentModule == null
                        || !parentModule.equals(moduleKey)) {
                    addWarning(warnings, "CROSS_MODULE_FK:" + task.table() + "->"
                            + fk.parentSchema() + "." + fk.parentTable());
                    continue;
                }
                if (fk.parentTable().equals(task.table()) || !byName.containsKey(fk.parentTable())) {
                    continue;
                }
                if (parents.get(task.table()).add(fk.parentTable())) {
                    children.computeIfAbsent(fk.parentTable(), k -> new TreeSet<>()).add(task.table());
                }
            }
        }
        TreeSet<String> ready = new TreeSet<>();
        for (Map.Entry<String, Set<String>> entry : parents.entrySet()) {
            if (entry.getValue().isEmpty()) {
                ready.add(entry.getKey());
            }
        }
        List<TableTask> ordered = new ArrayList<>();
        Set<String> emitted = new HashSet<>();
        while (!ready.isEmpty()) {
            String name = ready.pollFirst();
            if (!emitted.add(name)) {
                continue;
            }
            ordered.add(byName.get(name));
            for (String child : children.getOrDefault(name, Set.of())) {
                parents.get(child).remove(name);
                if (parents.get(child).isEmpty()) {
                    ready.add(child);
                }
            }
        }
        if (ordered.size() < tasks.size()) {
            for (TableTask task : tasks) {
                if (!emitted.contains(task.table())) {
                    ordered.add(task);
                }
            }
        }
        return ordered;
    }

    private List<String> listBaseTables(Connection conn, String schema) throws SQLException {
        List<String> tables = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT table_name FROM information_schema.tables "
                        + "WHERE table_schema = ? AND table_type = 'BASE TABLE' ORDER BY table_name")) {
            ps.setString(1, schema);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }
        }
        return tables;
    }

    private TableMeta loadMeta(Connection conn, String schema, String table, boolean withFks)
            throws SQLException {
        List<ColumnMeta> columns = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT a.attname, a.attnum, NOT a.attnotnull AS nullable,
                       pg_get_expr(ad.adbin, ad.adrelid) AS default_expr,
                       a.attgenerated, a.attidentity
                  FROM pg_attribute a
                  JOIN pg_class c ON c.oid = a.attrelid
                  JOIN pg_namespace n ON n.oid = c.relnamespace
                  LEFT JOIN pg_attrdef ad ON ad.adrelid = a.attrelid AND ad.adnum = a.attnum
                 WHERE n.nspname = ? AND c.relname = ? AND c.relkind = 'r'
                   AND a.attnum > 0 AND NOT a.attisdropped
                 ORDER BY a.attnum
                """)) {
            ps.setString(1, schema);
            ps.setString(2, table);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    columns.add(new ColumnMeta(
                            rs.getString("attname"),
                            rs.getInt("attnum"),
                            rs.getBoolean("nullable"),
                            rs.getString("default_expr"),
                            rs.getString("attgenerated"),
                            rs.getString("attidentity")));
                }
            }
        }
        List<String> pkColumns = new ArrayList<>();
        if (!columns.isEmpty()) {
            try (PreparedStatement ps = conn.prepareStatement("""
                    SELECT a.attname
                      FROM pg_index i
                      JOIN pg_class c ON c.oid = i.indrelid
                      JOIN pg_namespace n ON n.oid = c.relnamespace
                      JOIN unnest(i.indkey::smallint[]) WITH ORDINALITY AS k(attnum, ord) ON true
                      JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = k.attnum
                     WHERE n.nspname = ? AND c.relname = ? AND i.indisprimary
                     ORDER BY k.ord
                    """)) {
                ps.setString(1, schema);
                ps.setString(2, table);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        pkColumns.add(rs.getString(1));
                    }
                }
            }
        }
        List<FkMeta> fks = new ArrayList<>();
        if (withFks && !columns.isEmpty()) {
            try (PreparedStatement ps = conn.prepareStatement("""
                    SELECT con.conname,
                           pn.nspname AS parent_schema,
                           pc.relname AS parent_table,
                           ARRAY(SELECT a.attname
                                   FROM unnest(con.conkey) WITH ORDINALITY AS k(attnum, ord)
                                   JOIN pg_attribute a ON a.attrelid = con.conrelid AND a.attnum = k.attnum
                                  ORDER BY k.ord) AS child_cols,
                           ARRAY(SELECT a.attname
                                   FROM unnest(con.confkey) WITH ORDINALITY AS k(attnum, ord)
                                   JOIN pg_attribute a ON a.attrelid = con.confrelid AND a.attnum = k.attnum
                                  ORDER BY k.ord) AS parent_cols
                      FROM pg_constraint con
                      JOIN pg_class cc ON cc.oid = con.conrelid
                      JOIN pg_namespace cn ON cn.oid = cc.relnamespace
                      JOIN pg_class pc ON pc.oid = con.confrelid
                      JOIN pg_namespace pn ON pn.oid = pc.relnamespace
                     WHERE con.contype = 'f' AND cn.nspname = 'public' AND cc.relname = ?
                     ORDER BY con.conname
                    """)) {
                ps.setString(1, table);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        fks.add(new FkMeta(
                                rs.getString("conname"),
                                rs.getString("parent_schema"),
                                rs.getString("parent_table"),
                                arrayToList(rs, "child_cols"),
                                arrayToList(rs, "parent_cols")));
                    }
                }
            }
        }
        return new TableMeta(schema, table, columns, pkColumns, fks);
    }

    private static List<String> arrayToList(ResultSet rs, String column) throws SQLException {
        java.sql.Array array = rs.getArray(column);
        if (array == null) {
            return List.of();
        }
        Object[] values = (Object[]) array.getArray();
        List<String> list = new ArrayList<>(values.length);
        for (Object value : values) {
            list.add(String.valueOf(value));
        }
        return list;
    }

    // -----------------------------------------------------------------
    // Connection / journal helpers
    // -----------------------------------------------------------------

    private static Connection connect(Options options) {
        try {
            Connection conn = DriverManager.getConnection(
                    options.jdbcUrl(), options.user(),
                    options.password() == null ? "" : options.password());
            try (Statement st = conn.createStatement()) {
                st.execute("SET TIME ZONE 'UTC'");
            }
            return conn;
        } catch (SQLException e) {
            throw new LegacySchemaMigrationException(ERR_CONNECTION_FAILED,
                    "Cannot connect to " + options.jdbcUrl() + ": " + e.getMessage(), e);
        }
    }

    private static void closeQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.close();
        } catch (SQLException ignored) {
            // ignore
        }
    }

    private static void rollbackQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // ignore
        }
    }

    private static void unlockQuietly(Connection conn) {
        try (PreparedStatement ps = conn.prepareStatement("SELECT pg_advisory_unlock(hashtext(?))")) {
            ps.setString(1, MIGRATION_LOCK_KEY);
            ps.execute();
        } catch (SQLException ignored) {
            // advisory lock is also released when the session closes
        }
    }

    private static void advisoryLock(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT pg_advisory_lock(hashtext(?))")) {
            ps.setString(1, MIGRATION_LOCK_KEY);
            ps.execute();
        }
    }

    private void collectRoleWarnings(Connection conn, List<String> warnings) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT rolsuper, rolbypassrls FROM pg_roles WHERE rolname = current_user");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && !rs.getBoolean(1) && !rs.getBoolean(2)) {
                addWarning(warnings, "MIGRATION_ROLE_WITHOUT_RLS_BYPASS:current_user="
                        + queryString(conn, "SELECT current_user"));
            }
        }
    }

    private void ensureTargetReady(Connection conn) throws SQLException {
        List<String> required = new ArrayList<>();
        required.add("tenant_modules");
        required.add("module_outbox_events");
        required.add("legacy_migration_runs");
        for (List<String> tables : MODULE_TABLES.values()) {
            required.addAll(tables);
        }
        List<String> missing = new ArrayList<>();
        for (String table : required) {
            if (!tableExists(conn, "public", table)) {
                missing.add(table);
            }
        }
        if (!missing.isEmpty()) {
            throw new LegacySchemaMigrationException(ERR_TARGET_NOT_READY,
                    "V12 target tables missing in public schema: " + String.join(", ", missing));
        }
    }

    private void requireBackup(String backupPath) {
        if (backupPath == null || backupPath.isBlank()) {
            throw new LegacySchemaMigrationException(ERR_BACKUP_REQUIRED,
                    "--backup-confirmed <file> is required for --mode apply");
        }
        Path path = Path.of(backupPath);
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new LegacySchemaMigrationException(ERR_BACKUP_REQUIRED,
                    "Backup file is missing or not readable: " + backupPath);
        }
    }

    private void insertRunStart(Connection runConn, UUID runId, Options options, Instant startedAt)
            throws SQLException {
        try (PreparedStatement ps = runConn.prepareStatement(
                "INSERT INTO public.legacy_migration_runs "
                        + "(run_id, mode, status, started_at, tenant_filter, module_filter, backup_ref) "
                        + "VALUES (?, ?, 'RUNNING', ?, ?, ?, ?)")) {
            ps.setObject(1, runId);
            ps.setString(2, options.mode());
            ps.setTimestamp(3, Timestamp.from(startedAt));
            if (options.tenantFilter() == null) {
                ps.setNull(4, Types.OTHER);
            } else {
                ps.setObject(4, options.tenantFilter());
            }
            if (options.moduleFilter() == null) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, options.moduleFilter());
            }
            if (options.backupConfirmed() == null) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, options.backupConfirmed());
            }
            ps.executeUpdate();
        }
    }

    private void updateRunFinal(Connection runConn, UUID runId, String status, Instant finishedAt,
                                Map<String, Object> summary, Map<String, Object> details,
                                String errorCode, String errorMessage) throws Exception {
        String summaryJson = MAPPER.writeValueAsString(summary == null ? Map.of() : summary);
        String detailsJson = MAPPER.writeValueAsString(details == null ? Map.of() : details);
        try (PreparedStatement ps = runConn.prepareStatement(
                "UPDATE public.legacy_migration_runs SET status = ?, finished_at = ?, "
                        + "summary = CAST(? AS jsonb), details = CAST(? AS jsonb), "
                        + "error_code = ?, error_message = ? WHERE run_id = ?")) {
            ps.setString(1, status);
            ps.setTimestamp(2, Timestamp.from(finishedAt));
            ps.setString(3, summaryJson);
            ps.setString(4, detailsJson);
            if (errorCode == null) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, errorCode);
            }
            if (errorMessage == null) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, errorMessage);
            }
            ps.setObject(7, runId);
            ps.executeUpdate();
        }
    }

    private static boolean tableExists(Connection conn, String schema, String table) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT to_regclass(?) IS NOT NULL")) {
            ps.setString(1, qualified(schema, table));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private static boolean schemaExists(Connection conn, String schema) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT EXISTS (SELECT 1 FROM pg_namespace WHERE nspname = ?)")) {
            ps.setString(1, schema);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private static String queryString(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static long count(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    private List<LedgerRow> readLedger(Connection conn, List<String> warnings) throws SQLException {
        if (!tableExists(conn, "public", "tenant_plugins")) {
            addWarning(warnings, "LEDGER_TABLE_MISSING");
            return List.of();
        }
        List<LedgerRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT tenant_id, plugin_key, status, storage_schema FROM public.tenant_plugins "
                        + "WHERE storage_schema IS NOT NULL AND storage_schema <> '' "
                        + "ORDER BY tenant_id, plugin_key");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new LedgerRow(
                        (UUID) rs.getObject(1),
                        rs.getString(2),
                        rs.getString(3),
                        rs.getString(4)));
            }
        }
        return rows;
    }

    private List<LedgerRow> selectLedgerRows(List<LedgerRow> ledger, Options options) {
        List<LedgerRow> selected = new ArrayList<>();
        for (LedgerRow row : ledger) {
            if (options.tenantFilter() != null && !options.tenantFilter().equals(row.tenantId())) {
                continue;
            }
            if (options.moduleFilter() != null) {
                String moduleKey = LEGACY_PLUGIN_TO_MODULE_KEY.get(
                        row.pluginKey() == null ? "" : row.pluginKey().toLowerCase(Locale.ROOT));
                if (!options.moduleFilter().equals(moduleKey)) {
                    continue;
                }
            }
            selected.add(row);
        }
        selected.sort(Comparator
                .comparing((LedgerRow row) -> row.tenantId().toString())
                .thenComparingInt(row -> {
                    String moduleKey = LEGACY_PLUGIN_TO_MODULE_KEY.get(
                            row.pluginKey() == null ? "" : row.pluginKey().toLowerCase(Locale.ROOT));
                    return moduleKey == null ? 999 : MODULE_ORDER.indexOf(moduleKey);
                })
                .thenComparing(row -> row.pluginKey() == null ? "" : row.pluginKey()));
        return selected;
    }

    // -----------------------------------------------------------------
    // Dry-run / verify
    // -----------------------------------------------------------------

    private void executeDryRun(Connection conn, List<TableTask> tasks, Map<UUID, TenantAcc> accs)
            throws SQLException {
        for (TableTask task : tasks) {
            TableStats stats = computeStats(conn, task, false);
            long identicalExisting = Math.max(0, stats.targetRowsExisting() - stats.conflictDiffCount());
            long insertedEstimate = Math.max(0, stats.sourceRows() - stats.targetRowsExisting());
            TableAcc acc = new TableAcc(
                    task.table(), stats.sourceRows(), stats.targetRowsExisting(), 0,
                    identicalExisting, stats.sourceChecksum(), stats.targetChecksum(),
                    stats.conflictDiffCount(), insertedEstimate, "OK",
                    task.pkColumns(), task.checksumColumns(), List.of(), "");
            addTableAcc(accs, task.ledger(), task.moduleKey(), task.sourceSchema(), acc);
        }
    }

    private void executeVerify(Connection conn, List<TableTask> tasks, Map<UUID, TenantAcc> accs)
            throws SQLException {
        List<String> failures = new ArrayList<>();
        for (TableTask task : tasks) {
            TableStats stats = computeStats(conn, task, true);
            boolean ok = stats.sourceRows() == stats.targetRowsExisting()
                    && stats.sourceChecksum().equals(stats.targetChecksum())
                    && stats.conflictDiffCount() == 0
                    && stats.fkOrphans() == 0;
            if (!ok) {
                failures.add(task.ledger().tenantId() + "/" + task.moduleKey() + "/" + task.table()
                        + "(source=" + stats.sourceRows() + ",target=" + stats.targetRowsExisting()
                        + ",conflict=" + stats.conflictDiffCount() + ",orphans=" + stats.fkOrphans() + ")");
            }
            TableAcc acc = new TableAcc(
                    task.table(), stats.sourceRows(), stats.targetRowsExisting(), 0,
                    Math.max(0, stats.sourceRows() - stats.conflictDiffCount()),
                    stats.sourceChecksum(), stats.targetChecksum(), stats.conflictDiffCount(), 0,
                    ok ? "OK" : "FAILED", task.pkColumns(), task.checksumColumns(), List.of(), "");
            addTableAcc(accs, task.ledger(), task.moduleKey(), task.sourceSchema(), acc);
        }
        if (!failures.isEmpty()) {
            throw new LegacySchemaMigrationException(ERR_VERIFY_FAILED,
                    "Verify failed: " + String.join("; ", failures));
        }
    }

    private void addTableAcc(Map<UUID, TenantAcc> accs, LedgerRow ledger, String moduleKey,
                             String sourceSchema, TableAcc acc) {
        TenantAcc tenantAcc = accs.computeIfAbsent(ledger.tenantId(), TenantAcc::new);
        ModuleAcc moduleAcc = tenantAcc.modules.computeIfAbsent(moduleKey,
                key -> new ModuleAcc(moduleKey, sourceSchema));
        moduleAcc.tables.add(acc);
    }

    // -----------------------------------------------------------------
    // Apply
    // -----------------------------------------------------------------

    private void executeApply(Connection conn, Options options, List<TableTask> tasks,
                              Map<UUID, TenantAcc> accs, Map<String, Object> detailsRoot)
            throws SQLException {
        for (TableTask task : tasks) {
            TableStats stats = computeStats(conn, task, false);
            if (stats.conflictDiffCount() > 0) {
                TableAcc failed = new TableAcc(
                        task.table(), stats.sourceRows(), stats.targetRowsExisting(), 0,
                        Math.max(0, stats.sourceRows() - stats.targetRowsExisting()),
                        stats.sourceChecksum(), stats.targetChecksum(), stats.conflictDiffCount(),
                        0, "FAILED", task.pkColumns(), task.checksumColumns(), List.of(), "");
                addTableAcc(accs, task.ledger(), task.moduleKey(), task.sourceSchema(), failed);
                throw new LegacySchemaMigrationException(ERR_CONFLICT_DIFF,
                        "Content conflict on public." + task.table() + " for tenant "
                                + task.ledger().tenantId() + ": " + stats.conflictDiffCount()
                                + " existing rows differ from " + task.sourceSchema());
            }
            ApplyResult result;
            try {
                result = applyTable(options, task, stats);
            } catch (LegacySchemaMigrationException e) {
                TableAcc failed = new TableAcc(
                        task.table(), stats.sourceRows(), stats.targetRowsExisting(), 0,
                        Math.max(0, stats.sourceRows() - stats.targetRowsExisting()),
                        stats.sourceChecksum(), stats.targetChecksum(), stats.conflictDiffCount(),
                        0, "FAILED", task.pkColumns(), task.checksumColumns(), List.of(), "");
                addTableAcc(accs, task.ledger(), task.moduleKey(), task.sourceSchema(), failed);
                throw e;
            }
            long skippedExisting = Math.max(0, stats.sourceRows() - result.inserted());
            TableAcc acc = new TableAcc(
                    task.table(), stats.sourceRows(), stats.targetRowsExisting(), result.inserted(),
                    skippedExisting, stats.sourceChecksum(), result.targetChecksum(), 0,
                    result.inserted(), "OK", task.pkColumns(), task.checksumColumns(),
                    result.insertedRows(), result.insertedChecksum());
            addTableAcc(accs, task.ledger(), task.moduleKey(), task.sourceSchema(), acc);
            if (!result.insertedRows().isEmpty()) {
                appendApplyDetail(detailsRoot, task, acc);
            }
        }
    }

    private ApplyResult applyTable(Options options, TableTask task, TableStats stats) throws SQLException {
        try (Connection tx = connect(options)) {
            try {
                tx.setAutoCommit(false);
                long conflict = conflictDiffCount(tx, task);
                if (conflict > 0) {
                    throw new LegacySchemaMigrationException(ERR_CONFLICT_DIFF,
                            "Content conflict on public." + task.table() + " for tenant "
                                    + task.ledger().tenantId() + ": " + conflict + " existing rows differ");
                }
                List<Map<String, Object>> missing = selectMissingPkRows(tx, task);
                long inserted;
                try (PreparedStatement ps = tx.prepareStatement(buildInsertSql(task))) {
                    inserted = ps.executeUpdate();
                } catch (SQLException e) {
                    throw translateInsertError(task, e);
                }
                if (inserted != missing.size()) {
                    throw new LegacySchemaMigrationException(ERR_VERIFY_FAILED,
                            "Insert count mismatch on public." + task.table() + ": planned "
                                    + missing.size() + ", inserted " + inserted);
                }
                updateSequences(tx, task.target());
                long targetCount = targetExistingCount(tx, task);
                if (targetCount != stats.sourceRows()) {
                    throw new LegacySchemaMigrationException(ERR_VERIFY_FAILED,
                            "Verification count mismatch on public." + task.table() + ": target="
                                    + targetCount + ", source=" + stats.sourceRows());
                }
                String sourceChecksum = queryString(tx, checksumQuery(
                        sourceFq(task), task.checksumColumns(), task.pkColumns(), null));
                String targetChecksum = queryString(tx, checksumQuery(
                        targetFq(task), task.checksumColumns(), task.pkColumns(),
                        existsSourceCondition(task, "x")));
                if (sourceChecksum == null || !sourceChecksum.equals(targetChecksum)) {
                    throw new LegacySchemaMigrationException(ERR_VERIFY_FAILED,
                            "Verification checksum mismatch on public." + task.table());
                }
                long orphans = fkOrphanCount(tx, task);
                if (orphans > 0) {
                    throw new LegacySchemaMigrationException(ERR_VERIFY_FAILED,
                            "Verification FK orphan mismatch on public." + task.table() + ": " + orphans);
                }
                String insertedChecksum = missing.isEmpty() ? "" : checksumForPkRows(tx, task, missing);
                tx.commit();
                return new ApplyResult(inserted, targetChecksum, insertedChecksum, missing);
            } catch (SQLException e) {
                rollbackQuietly(tx);
                throw new LegacySchemaMigrationException(ERR_DB_ERROR,
                        "Apply failed for " + task.table() + ": " + e.getMessage(), e);
            } catch (RuntimeException e) {
                rollbackQuietly(tx);
                throw e;
            }
        }
    }

    private String buildInsertSql(TableTask task) {
        String columns = task.insertColumns().stream()
                .map(LegacySchemaMigrator::q)
                .collect(java.util.stream.Collectors.joining(", "));
        boolean overriding = false;
        for (ColumnMeta column : task.target().columns()) {
            if (task.insertColumns().contains(column.name()) && column.isIdentityAlways()) {
                overriding = true;
                break;
            }
        }
        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO ").append(targetFq(task)).append(" (").append(columns).append(")");
        if (overriding) {
            sql.append(" OVERRIDING SYSTEM VALUE");
        }
        sql.append(" SELECT ").append(columns).append(" FROM ").append(sourceFq(task));
        sql.append(" ON CONFLICT DO NOTHING");
        return sql.toString();
    }

    private void updateSequences(Connection tx, TableMeta target) throws SQLException {
        for (ColumnMeta column : target.columns()) {
            if (!column.isSequenceBacked()) {
                continue;
            }
            String sequence;
            try (PreparedStatement ps = tx.prepareStatement("SELECT pg_get_serial_sequence(?, ?)")) {
                ps.setString(1, "public." + target.table());
                ps.setString(2, column.name());
                try (ResultSet rs = ps.executeQuery()) {
                    sequence = rs.next() ? rs.getString(1) : null;
                }
            }
            if (sequence == null) {
                continue;
            }
            String sql = "SELECT setval(?::regclass, COALESCE((SELECT max(" + q(column.name())
                    + ") FROM " + qualified("public", target.table()) + "), 0) + 1, false)";
            try (PreparedStatement ps = tx.prepareStatement(sql)) {
                ps.setString(1, sequence);
                ps.execute();
            }
        }
    }

    private static LegacySchemaMigrationException translateInsertError(TableTask task, SQLException e) {
        String message = e.getMessage() == null ? "" : e.getMessage();
        String lower = message.toLowerCase(Locale.ROOT);
        if (lower.contains("err_negative_stock_blocked") || lower.contains("immutable")
                || lower.contains("system readonly") || lower.contains("trigger")) {
            return new LegacySchemaMigrationException(ERR_TRIGGER_REJECTED,
                    "Trigger rejected historical data in public." + task.table() + ": " + message, e);
        }
        if ("23505".equals(e.getSQLState())) {
            return new LegacySchemaMigrationException(ERR_CONFLICT_DIFF,
                    "Unique conflict in public." + task.table() + ": " + message, e);
        }
        return new LegacySchemaMigrationException(ERR_DB_ERROR,
                "Insert failed for public." + task.table() + ": " + message, e);
    }

    // -----------------------------------------------------------------
    // Statistics & SQL builders
    // -----------------------------------------------------------------

    private TableStats computeStats(Connection conn, TableTask task, boolean includeFk)
            throws SQLException {
        long sourceRows = count(conn, "SELECT count(*) FROM " + sourceFq(task));
        long targetRowsExisting = targetExistingCount(conn, task);
        long conflicts = conflictDiffCount(conn, task);
        String sourceChecksum = queryString(conn, checksumQuery(
                sourceFq(task), task.checksumColumns(), task.pkColumns(), null));
        String targetChecksum = queryString(conn, checksumQuery(
                targetFq(task), task.checksumColumns(), task.pkColumns(),
                existsSourceCondition(task, "x")));
        long orphans = includeFk ? fkOrphanCount(conn, task) : 0L;
        return new TableStats(task, sourceRows, targetRowsExisting, conflicts,
                sourceChecksum == null ? "" : sourceChecksum,
                targetChecksum == null ? "" : targetChecksum, orphans);
    }

    private long targetExistingCount(Connection conn, TableTask task) throws SQLException {
        return count(conn, "SELECT count(*) FROM " + targetFq(task) + " t WHERE EXISTS (SELECT 1 FROM "
                + sourceFq(task) + " s WHERE " + pkEquality("t", "s", task.pkColumns()) + ")");
    }

    private long conflictDiffCount(Connection conn, TableTask task) throws SQLException {
        String selectColumns = task.commonColumns().stream()
                .map(LegacySchemaMigrator::q)
                .collect(java.util.stream.Collectors.joining(", "));
        String on = task.pkColumns().stream()
                .map(col -> "t." + q(col) + " = s." + q(col))
                .collect(java.util.stream.Collectors.joining(" AND "));
        String sql = "SELECT count(*) FROM (SELECT " + selectColumns + " FROM " + sourceFq(task)
                + ") s JOIN (SELECT " + selectColumns + " FROM " + targetFq(task) + ") t ON " + on
                + " WHERE md5(row_to_json(s)::text) <> md5(row_to_json(t)::text)";
        return count(conn, sql);
    }

    private long fkOrphanCount(Connection conn, TableTask task) throws SQLException {
        long total = 0L;
        for (FkMeta fk : task.fks()) {
            String parentFq = qualified(fk.parentSchema(), fk.parentTable());
            StringBuilder join = new StringBuilder();
            for (int i = 0; i < fk.parentColumns().size(); i++) {
                if (i > 0) {
                    join.append(" AND ");
                }
                join.append("p.").append(q(fk.parentColumns().get(i)))
                        .append(" = c.").append(q(fk.childColumns().get(i)));
            }
            String sql = "SELECT count(*) FROM " + targetFq(task) + " c WHERE EXISTS (SELECT 1 FROM "
                    + sourceFq(task) + " s WHERE " + pkEquality("c", "s", task.pkColumns())
                    + ") AND NOT EXISTS (SELECT 1 FROM " + parentFq + " p WHERE " + join + ")";
            total += count(conn, sql);
        }
        return total;
    }

    private String checksumQuery(String fromFq, List<String> columns, List<String> pkColumns,
                                 String whereClause) {
        String selectColumns = columns.stream()
                .map(LegacySchemaMigrator::q)
                .collect(java.util.stream.Collectors.joining(", "));
        String pkExpr = pkColumns.stream()
                .map(col -> "x." + q(col) + "::text")
                .collect(java.util.stream.Collectors.joining(" || ':' || "));
        String order = pkColumns.stream()
                .map(col -> "x." + q(col))
                .collect(java.util.stream.Collectors.joining(", "));
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT COALESCE(md5(string_agg(").append(pkExpr)
                .append(" || ':' || md5(row_to_json(x)::text), '|' ORDER BY ").append(order)
                .append(")), '') FROM (SELECT ").append(selectColumns).append(" FROM ")
                .append(fromFq).append(") x");
        if (whereClause != null && !whereClause.isBlank()) {
            sql.append(" WHERE ").append(whereClause);
        }
        return sql.toString();
    }

    private String existsSourceCondition(TableTask task, String targetAlias) {
        return "EXISTS (SELECT 1 FROM " + sourceFq(task) + " s WHERE "
                + pkEquality(targetAlias, "s", task.pkColumns()) + ")";
    }

    private static String pkEquality(String leftAlias, String rightAlias, List<String> pkColumns) {
        StringBuilder sql = new StringBuilder();
        for (int i = 0; i < pkColumns.size(); i++) {
            if (i > 0) {
                sql.append(" AND ");
            }
            sql.append(leftAlias).append(".").append(q(pkColumns.get(i))).append(" = ")
                    .append(rightAlias).append(".").append(q(pkColumns.get(i)));
        }
        return sql.toString();
    }

    private List<Map<String, Object>> selectMissingPkRows(Connection conn, TableTask task)
            throws SQLException {
        String pkSelect = task.pkColumns().stream()
                .map(col -> "s." + q(col))
                .collect(java.util.stream.Collectors.joining(", "));
        String sql = "SELECT " + pkSelect + " FROM " + sourceFq(task)
                + " s WHERE NOT EXISTS (SELECT 1 FROM " + targetFq(task) + " t WHERE "
                + pkEquality("t", "s", task.pkColumns()) + ")";
        List<Map<String, Object>> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 0; i < task.pkColumns().size(); i++) {
                    row.put(task.pkColumns().get(i), normalizeValue(rs.getObject(i + 1)));
                }
                rows.add(row);
            }
        }
        return rows;
    }

    private static Object normalizeValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof UUID uuid) {
            return uuid.toString();
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof String) {
            return value;
        }
        return value.toString();
    }

    private String checksumForPkRows(Connection conn, TableTask task,
                                     List<Map<String, Object>> rows) throws SQLException {
        if (rows.isEmpty()) {
            return "";
        }
        String condition = pkTextCondition("x", task.pkColumns(), rows);
        List<Object> params = pkTextParams(task.pkColumns(), rows);
        String value = queryString(conn, checksumQuery(
                targetFq(task), task.checksumColumns(), task.pkColumns(), condition),
                params.toArray());
        return value == null ? "" : value;
    }

    private static String pkTextCondition(String alias, List<String> pkColumns,
                                          List<? extends Map<String, ?>> rows) {
        if (rows.isEmpty()) {
            return "FALSE";
        }
        StringBuilder sql = new StringBuilder("(");
        for (int r = 0; r < rows.size(); r++) {
            if (r > 0) {
                sql.append(" OR ");
            }
            sql.append("(");
            for (int i = 0; i < pkColumns.size(); i++) {
                if (i > 0) {
                    sql.append(" AND ");
                }
                sql.append(alias).append(".").append(q(pkColumns.get(i))).append("::text = ?");
            }
            sql.append(")");
        }
        sql.append(")");
        return sql.toString();
    }

    private static List<Object> pkTextParams(List<String> pkColumns,
                                             List<? extends Map<String, ?>> rows) {
        List<Object> params = new ArrayList<>();
        for (Map<String, ?> row : rows) {
            for (String pk : pkColumns) {
                Object value = row.get(pk);
                params.add(value == null ? null : String.valueOf(value));
            }
        }
        return params;
    }

    private static String q(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static String qualified(String schema, String table) {
        return q(schema) + "." + q(table);
    }

    private static String sourceFq(TableTask task) {
        return qualified(task.sourceSchema(), task.table());
    }

    private static String targetFq(TableTask task) {
        return qualified("public", task.table());
    }

    private static String targetFq(String table) {
        return qualified("public", table);
    }

    // -----------------------------------------------------------------
    // Rollback
    // -----------------------------------------------------------------

    private void executeRollback(Connection conn, Options options, Map<UUID, TenantAcc> accs,
                                 Map<String, Object> detailsRoot) throws SQLException {
        if (options.rollbackRunId() == null) {
            throw new LegacySchemaMigrationException(ERR_RUN_REQUIRED,
                    "--run <run_id> is required for --mode rollback");
        }
        String mode = null;
        String detailsJson = null;
        boolean found = false;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT mode, details::text FROM public.legacy_migration_runs WHERE run_id = ?")) {
            ps.setObject(1, options.rollbackRunId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    found = true;
                    mode = rs.getString(1);
                    detailsJson = rs.getString(2);
                }
            }
        }
        if (!found) {
            throw new LegacySchemaMigrationException(ERR_RUN_NOT_FOUND,
                    "No legacy_migration_runs row for run_id " + options.rollbackRunId());
        }
        if (!"apply".equals(mode)) {
            throw new LegacySchemaMigrationException(ERR_RUN_NOT_APPLY,
                    "Run " + options.rollbackRunId() + " is not an apply run (mode=" + mode + ")");
        }
        List<RollbackTable> tables = parseRollbackTables(detailsJson);
        Collections.reverse(tables);
        List<Map<String, Object>> rolledBack = new ArrayList<>();
        for (RollbackTable rt : tables) {
            RollbackResult result = rollbackTable(options, rt);
            UUID tenantId = UUID.fromString(rt.tenantId());
            LedgerRow ledger = new LedgerRow(tenantId, rt.moduleKey(), "ROLLBACK", rt.sourceSchema());
            TableAcc acc = new TableAcc(
                    rt.table(), rt.insertedRows().size(), result.existingCount(), result.deleted(),
                    0, rt.insertedChecksum() == null ? "" : rt.insertedChecksum(),
                    result.currentChecksum() == null ? "" : result.currentChecksum(),
                    0, 0, result.status(), rt.pkColumns(), rt.checksumColumns(), List.of(), "");
            addTableAcc(accs, ledger, rt.moduleKey(), rt.sourceSchema(), acc);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("table", rt.table());
            entry.put("deleted", result.deleted());
            entry.put("status", result.status());
            rolledBack.add(entry);
        }
        detailsRoot.put("source_run_id", options.rollbackRunId().toString());
        detailsRoot.put("rolled_back", rolledBack);
    }

    private List<RollbackTable> parseRollbackTables(String detailsJson) {
        List<RollbackTable> tables = new ArrayList<>();
        if (detailsJson == null || detailsJson.isBlank()) {
            return tables;
        }
        try {
            JsonNode root = MAPPER.readTree(detailsJson);
            for (JsonNode tenant : root.path("tenants")) {
                String tenantId = tenant.path("tenant_id").asText(null);
                for (JsonNode module : tenant.path("modules")) {
                    String moduleKey = module.path("module_key").asText();
                    String sourceSchema = module.path("source_schema").asText();
                    for (JsonNode table : module.path("tables")) {
                        List<String> pkColumns = textList(table.path("pk_columns"));
                        List<String> checksumColumns = textList(table.path("checksum_columns"));
                        List<Map<String, String>> rows = new ArrayList<>();
                        for (JsonNode rawRow : table.path("inserted_rows")) {
                            Map<String, String> row = new LinkedHashMap<>();
                            for (String pk : pkColumns) {
                                JsonNode value = rawRow.path(pk);
                                row.put(pk, value.isMissingNode() || value.isNull()
                                        ? null : value.asText());
                            }
                            rows.add(row);
                        }
                        if (rows.isEmpty()) {
                            continue;
                        }
                        tables.add(new RollbackTable(
                                tenantId, moduleKey, sourceSchema,
                                table.path("table").asText(), pkColumns, checksumColumns,
                                rows, table.path("inserted_checksum").asText("")));
                    }
                }
            }
        } catch (Exception e) {
            throw new LegacySchemaMigrationException(ERR_RUN_NOT_FOUND,
                    "Cannot parse legacy_migration_runs details: " + e.getMessage(), e);
        }
        return tables;
    }

    private static List<String> textList(JsonNode array) {
        List<String> list = new ArrayList<>();
        if (array != null && array.isArray()) {
            for (JsonNode node : array) {
                list.add(node.asText());
            }
        }
        return list;
    }

    private RollbackResult rollbackTable(Options options, RollbackTable rt) throws SQLException {
        try (Connection tx = connect(options)) {
            try {
                tx.setAutoCommit(false);
                try (Statement st = tx.createStatement()) {
                    st.execute("SET LOCAL session_replication_role = replica");
                } catch (SQLException ignored) {
                    // Only superusers may disable triggers; fall back to normal FK/trigger checks.
                }
                String condition = pkTextCondition("x", rt.pkColumns(), rt.insertedRows());
                List<Object> params = pkTextParams(rt.pkColumns(), rt.insertedRows());
                long existingCount = count(tx, "SELECT count(*) FROM " + targetFq(rt.table())
                        + " x WHERE " + condition, params.toArray());
                if (existingCount == 0) {
                    tx.rollback();
                    return new RollbackResult(rt.table(), 0, 0, "", "ALREADY_ABSENT");
                }
                if (existingCount != rt.insertedRows().size()) {
                    throw new LegacySchemaMigrationException(ERR_ROLLBACK_CONFLICT,
                            "Rollback conflict in public." + rt.table() + ": expected "
                                    + rt.insertedRows().size() + " rows, found " + existingCount);
                }
                String currentChecksum = queryString(tx, checksumQuery(
                        targetFq(rt.table()), rt.checksumColumns(), rt.pkColumns(), condition),
                        params.toArray());
                if (currentChecksum == null) {
                    currentChecksum = "";
                }
                if (!currentChecksum.equals(rt.insertedChecksum() == null ? "" : rt.insertedChecksum())) {
                    throw new LegacySchemaMigrationException(ERR_ROLLBACK_CONFLICT,
                            "Rollback conflict in public." + rt.table()
                                    + ": row content changed since apply");
                }
                StringBuilder deleteSql = new StringBuilder("DELETE FROM ")
                        .append(targetFq(rt.table())).append(" WHERE ");
                for (int i = 0; i < rt.pkColumns().size(); i++) {
                    if (i > 0) {
                        deleteSql.append(" AND ");
                    }
                    deleteSql.append(q(rt.pkColumns().get(i))).append("::text = ?");
                }
                long deleted = 0L;
                try (PreparedStatement ps = tx.prepareStatement(deleteSql.toString())) {
                    for (Map<String, String> row : rt.insertedRows()) {
                        for (int i = 0; i < rt.pkColumns().size(); i++) {
                            ps.setString(i + 1, row.get(rt.pkColumns().get(i)));
                        }
                        int updated = ps.executeUpdate();
                        if (updated != 1) {
                            throw new LegacySchemaMigrationException(ERR_ROLLBACK_CONFLICT,
                                    "Rollback delete count " + updated + " for public." + rt.table());
                        }
                        deleted += updated;
                    }
                }
                tx.commit();
                return new RollbackResult(rt.table(), existingCount, deleted, currentChecksum, "OK");
            } catch (SQLException e) {
                rollbackQuietly(tx);
                throw new LegacySchemaMigrationException(ERR_DB_ERROR,
                        "Rollback failed for public." + rt.table() + ": " + e.getMessage(), e);
            } catch (RuntimeException e) {
                rollbackQuietly(tx);
                throw e;
            }
        }
    }

    // -----------------------------------------------------------------
    // Details / summary / report conversion
    // -----------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private void appendApplyDetail(Map<String, Object> detailsRoot, TableTask task, TableAcc acc) {
        Object existingTenants = detailsRoot.get("tenants");
        List<Map<String, Object>> tenants;
        if (existingTenants instanceof List<?> list) {
            tenants = (List<Map<String, Object>>) list;
        } else {
            tenants = new ArrayList<>();
            detailsRoot.put("tenants", tenants);
        }
        String tenantId = task.ledger().tenantId().toString();
        Map<String, Object> tenantMap = null;
        for (Map<String, Object> candidate : tenants) {
            if (tenantId.equals(candidate.get("tenant_id"))) {
                tenantMap = candidate;
                break;
            }
        }
        if (tenantMap == null) {
            tenantMap = new LinkedHashMap<>();
            tenantMap.put("tenant_id", tenantId);
            tenantMap.put("modules", new ArrayList<Map<String, Object>>());
            tenants.add(tenantMap);
        }
        List<Map<String, Object>> modules = (List<Map<String, Object>>) tenantMap.get("modules");
        Map<String, Object> moduleMap = null;
        for (Map<String, Object> candidate : modules) {
            if (task.moduleKey().equals(candidate.get("module_key"))) {
                moduleMap = candidate;
                break;
            }
        }
        if (moduleMap == null) {
            moduleMap = new LinkedHashMap<>();
            moduleMap.put("module_key", task.moduleKey());
            moduleMap.put("source_schema", task.sourceSchema());
            moduleMap.put("tables", new ArrayList<Map<String, Object>>());
            modules.add(moduleMap);
        }
        List<Map<String, Object>> tables = (List<Map<String, Object>>) moduleMap.get("tables");
        Map<String, Object> tableMap = new LinkedHashMap<>();
        tableMap.put("table", task.table());
        tableMap.put("pk_columns", task.pkColumns());
        tableMap.put("checksum_columns", task.checksumColumns());
        tableMap.put("inserted", acc.inserted);
        tableMap.put("inserted_checksum", acc.insertedChecksum);
        tableMap.put("inserted_rows", acc.insertedRows);
        tables.add(tableMap);
    }

    private Map<String, Object> buildSummary(Map<UUID, TenantAcc> accs, List<String> warnings) {
        long tables = 0;
        long sourceRows = 0;
        long targetExisting = 0;
        long inserted = 0;
        long skipped = 0;
        long conflicts = 0;
        long failed = 0;
        for (TenantAcc tenant : accs.values()) {
            for (ModuleAcc module : tenant.modules.values()) {
                for (TableAcc table : module.tables) {
                    tables++;
                    sourceRows += table.sourceRows;
                    targetExisting += table.targetRowsExisting;
                    inserted += table.inserted;
                    skipped += table.skippedExisting;
                    conflicts += table.conflictDiffCount;
                    if (!"OK".equals(table.status) && !"ALREADY_ABSENT".equals(table.status)) {
                        failed++;
                    }
                }
            }
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("tenants", accs.size());
        summary.put("tables", tables);
        summary.put("source_rows", sourceRows);
        summary.put("target_rows_existing", targetExisting);
        summary.put("inserted", inserted);
        summary.put("skipped_existing", skipped);
        summary.put("conflict_diff", conflicts);
        summary.put("failed_tables", failed);
        summary.put("warnings", warnings.size());
        return summary;
    }

    private List<LegacySchemaMigrationReport.TenantReport> toTenantReports(
            Map<UUID, TenantAcc> accs) {
        List<TenantAcc> orderedTenants = new ArrayList<>(accs.values());
        orderedTenants.sort(Comparator.comparing(tenant -> tenant.tenantId.toString()));
        List<LegacySchemaMigrationReport.TenantReport> result = new ArrayList<>();
        for (TenantAcc tenant : orderedTenants) {
            List<ModuleAcc> orderedModules = new ArrayList<>(tenant.modules.values());
            orderedModules.sort(Comparator.comparingInt(module -> {
                int index = MODULE_ORDER.indexOf(module.moduleKey);
                return index < 0 ? MODULE_ORDER.size() : index;
            }));
            List<LegacySchemaMigrationReport.ModuleReport> modules = new ArrayList<>();
            for (ModuleAcc module : orderedModules) {
                List<LegacySchemaMigrationReport.TableReport> tables = new ArrayList<>();
                for (TableAcc table : module.tables) {
                    tables.add(new LegacySchemaMigrationReport.TableReport(
                            table.table, table.sourceRows, table.targetRowsExisting,
                            table.inserted, table.skippedExisting, table.sourceChecksum,
                            table.targetChecksum, table.conflictDiffCount,
                            table.insertedEstimate, table.status));
                }
                modules.add(new LegacySchemaMigrationReport.ModuleReport(
                        module.moduleKey, module.sourceSchema, tables));
            }
            result.add(new LegacySchemaMigrationReport.TenantReport(
                    tenant.tenantId.toString(), modules));
        }
        return result;
    }

    private static void addWarning(List<String> warnings, String warning) {
        if (warnings != null && !warnings.contains(warning)) {
            warnings.add(warning);
        }
    }
}
