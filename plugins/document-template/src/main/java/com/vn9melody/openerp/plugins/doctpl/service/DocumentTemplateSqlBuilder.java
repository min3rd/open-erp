package com.vn9melody.openerp.plugins.doctpl.service;

import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Parameterized PostgreSQL builder matching every one of the 51 own-schema query
 * descriptors in {@code plugins/document-template/plugin.json} 1:1 plus the 6 approved
 * cross-plugin contract views (TASK-625 / TASK-626 / DES-ARCH 0.12 §17.5 /
 * DES-DB 0.12 §7.4 / CONF 1.3 A2):
 * <ul>
 *   <li>{@code tenant_<id8>_employee.api_employee_profile_v} (32 cols, PII A2)</li>
 *   <li>{@code tenant_<id8>_employee.api_employee_assignment_v} (11 cols)</li>
 *   <li>{@code tenant_<id8>_form.api_form_response_v} (11 cols, PII A2)</li>
 *   <li>{@code tenant_<id8>_form.api_form_file_v} (9 cols)</li>
 *   <li>{@code tenant_<id8>_workflow.api_workflow_instance_v} (10 cols)</li>
 *   <li>{@code tenant_<id8>_org_structure.api_org_branch_v} (9 cols)</li>
 * </ul>
 *
 * <p>All bind values use positional {@code ?} placeholders; identifiers are
 * compile-time constants or strictly validated {@code tenant_<id8>_<plugin>};
 * cross-plugin reads select only allowlisted contract view columns (never base
 * tables of another plugin).</p>
 */
public final class DocumentTemplateSqlBuilder {

    // --- Own-schema column lists (explicit projections, never SELECT *) ---
    private static final String TEMPLATE_COLS =
            "t.id, t.tenant_id, t.template_code, t.name, t.module_code, t.entity_type, t.form_id, "
            + "t.scope_level, t.branch_id, t.lang, t.designer_mode, t.paper_preset, "
            + "t.is_system_readonly, t.parent_template_id, t.active_version_id, t.status, "
            + "t.created_by, t.created_at, t.updated_at";
    private static final String VERSION_COLS =
            "t.id, t.tenant_id, t.template_id, t.version_number, t.version_status, t.source_format, "
            + "t.source_storage_key, t.source_sha256, t.linked_office_doc_id, t.linked_office_doc_version, "
            + "t.visual_layout, t.paper_config, t.signature_config, t.watermark_policy, "
            + "t.email_template_config, t.merge_fields_used, t.validation_errors, "
            + "t.block_editable_export_on_draft, t.track_reprint_copy, t.enable_qr_verification, "
            + "t.change_note, t.is_locked_immutable, t.is_system_readonly, t.created_by, "
            + "t.approved_by, t.published_at, t.created_at, t.updated_at";
    private static final String DATASOURCE_COLS =
            "t.id, t.tenant_id, t.template_id, t.template_version_id, t.source_key, t.created_at, "
            + "t.source_kind, t.plugin_key, t.entity_type, t.named_query_id, t.query_version, "
            + "t.schema_hash, t.cardinality, t.join_type, t.join_path, t.field_aliases, "
            + "t.field_schema, t.default_sort, t.max_rows, t.timeout_ms, t.is_required, t.on_missing, "
            + "t.status, t.validation_errors, t.provenance_policy, t.is_system_readonly, "
            + "t.row_version, t.created_by, t.updated_at";
    private static final String OUTPUT_COLS =
            "t.id, t.tenant_id, t.branch_id, t.source_plugin_key, t.source_entity_type, "
            + "t.source_record_id, t.source_doc_code, t.source_status, t.source_fingerprint_sha256, "
            + "t.template_id, t.template_version_id, t.template_version_number, t.form_id, "
            + "t.form_version, t.runtime_params_data, t.output_format, t.action_mode, "
            + "t.watermark_applied, t.copy_number, t.is_official_original, t.page_count, "
            + "t.file_size_bytes, t.sha256_hash, t.storage_key, t.qr_verify_token_hash, "
            + "t.reprint_override_id, t.execution_plan_hash, t.provenance_manifest, "
            + "t.created_by, t.created_at";
    private static final String REVOCATION_COLS =
            "t.id, t.tenant_id, t.snapshot_id, t.reason, t.revoked_by, t.revoked_at, t.created_at";
    private static final String PRINT_COUNTER_COLS =
            "t.id, t.tenant_id, t.entity_type, t.record_id, t.template_code, t.created_at, "
            + "t.print_count, t.last_printed_by, t.last_printed_at";
    private static final String REPRINT_COLS =
            "t.id, t.tenant_id, t.entity_type, t.record_id, t.template_code, t.reason, t.status, "
            + "t.requested_by, t.approved_by, t.workflow_instance_id, t.consumed_snapshot_id, "
            + "t.created_at, t.decided_at";
    private static final String LEDGER_COLS =
            "t.id, t.tenant_id, t.branch_id, t.snapshot_id, t.batch_job_id, t.email_log_id, "
            + "t.mail_channel_id, t.provider_event_id, t.event_type, t.copy_number, t.actor_id, "
            + "t.ip_address, t.user_agent, t.reason, t.metadata, t.created_at";
    private static final String EMAIL_COLS =
            "t.id, t.tenant_id, t.branch_id, t.mail_channel_id, t.snapshot_id, t.parent_email_log_id, "
            + "t.trigger_mode, t.source_entity_type, t.source_record_id, t.to_addresses, "
            + "t.cc_addresses, t.bcc_addresses, t.subject, t.body_html, t.extra_attachments, "
            + "t.status, t.retry_count, t.provider_message_id, t.error_code, t.error_detail, "
            + "t.bounce_type, t.bounce_reason, t.delivered_at, t.bounced_at, t.last_provider_event_at, "
            + "t.provider_event_count, t.idempotency_key, t.sent_by, t.sent_at, t.created_at";
    private static final String BATCH_COLS =
            "t.id, t.tenant_id, t.branch_id, t.job_type, t.entity_type, t.template_code, "
            + "t.output_format, t.duplex_padding, t.file_name_pattern, t.record_ids, t.total_count, "
            + "t.processed_count, t.failed_count, t.error_items, t.status, t.result_storage_key, "
            + "t.result_sha256, t.result_size_bytes, t.expires_at, t.requested_by, t.created_at, "
            + "t.completed_at";
    private static final String APPROVAL_COLS =
            "t.id, t.tenant_id, t.target_type, t.target_id, t.workflow_instance_id, t.action, "
            + "t.maker_user_id, t.checker_user_id, t.comment, t.created_at";
    private static final String DIFF_COLS =
            "t.id, t.tenant_id, t.template_id, t.from_version_id, t.to_version_id, t.changed_fields, "
            + "t.before_json, t.after_json, t.before_blob_sha256, t.after_blob_sha256, t.actor_id, "
            + "t.created_at";
    private static final String CHANNEL_COLS =
            "t.id, t.tenant_id, t.scope_level, t.branch_id, t.created_at, t.provider_type, t.host, "
            + "t.port, t.use_tls, t.username, t.password_enc, t.api_key_enc, t.webhook_channel_token, "
            + "t.webhook_secret_enc, t.webhook_secret_prev_enc, t.webhook_secret_rotated_at, "
            + "t.webhook_tolerance_seconds, t.provider_config, t.supports_bounce_webhook, "
            + "t.sender_name, t.sender_email, t.status, t.created_by, t.approved_by, t.updated_at";
    private static final String BRAND_COLS =
            "t.id, t.tenant_id, t.scope_level, t.branch_id, t.asset_type, t.name, t.storage_key, "
            + "t.sha256_hash, t.mime_type, t.status, t.created_by, t.approved_by, t.created_at";
    private static final String POLICY_COLS =
            "t.id, t.tenant_id, t.created_at, t.sod_mode, t.sod_relaxed_reason, t.mask_public_verify, "
            + "t.default_watermark_policy, t.updated_by, t.updated_at";
    private static final String PARAM_COLS =
            "t.id, t.tenant_id, t.template_code, t.entity_type, t.scope_level, t.created_at, "
            + "t.branch_id, t.form_id, t.pinned_form_version, t.system_locked_fields, t.is_active, "
            + "t.created_by, t.updated_at";

    // --- Cross-plugin contract view allowlisted columns (CONF 1.3 A2 / DES-DB 0.12 §7.4) ---
    private static final String EMP_PROFILE_VIEW_COLS =
            "t.id, t.employee_code, t.user_id, t.status, t.employee_type, t.full_name, "
            + "t.date_of_birth, t.gender, t.nationality, t.marital_status, t.national_id, "
            + "t.national_id_issue_date, t.national_id_issue_place, t.tax_code, "
            + "t.social_insurance_no, t.health_insurance_no, t.personal_email, t.work_email, "
            + "t.phone, t.current_address, t.permanent_address, t.emergency_contact_name, "
            + "t.emergency_contact_relationship, t.emergency_contact_phone, t.education_level, "
            + "t.school, t.major, t.graduation_year, t.exit_date, t.exit_reason, "
            + "t.created_at, t.updated_at";
    private static final String EMP_ASSIGNMENT_VIEW_COLS =
            "t.id, t.employee_id, t.branch_id, t.department_id, t.job_title, t.manager_employee_id, "
            + "t.is_primary, t.valid_from, t.valid_to, t.status, t.updated_at";
    private static final String FORM_RESPONSE_VIEW_COLS =
            "t.id, t.form_id, t.form_version, t.status, t.responder_email, t.submitted_by_user_id, "
            + "t.submitted_at, t.answers, t.entity_write_status, t.entity_write_error, "
            + "t.entity_write_event_id";
    private static final String FORM_FILE_VIEW_COLS =
            "t.id, t.form_id, t.response_id, t.storage_key, t.original_name, t.content_type, "
            + "t.size_bytes, t.scan_status, t.created_at";
    private static final String WORKFLOW_INSTANCE_VIEW_COLS =
            "t.id, t.definition_id, t.definition_version, t.status, t.outcome, t.trigger_type, "
            + "t.source_ref, t.initiated_by, t.created_at, t.completed_at";
    private static final String ORG_BRANCH_VIEW_COLS =
            "t.id, t.code, t.name, t.phone, t.address, t.is_default, t.status, "
            + "t.created_at, t.updated_at";

    private enum ValueKind {
        PLAIN,
        UUID,
        TIMESTAMPTZ,
        JSONB,
        INT,
        LONG,
        BOOL
    }

    private record FieldSpec(String column, String param, ValueKind kind,
                             boolean optional, boolean allowNull) {
    }

    private DocumentTemplateSqlBuilder() {
    }

    public static String producerSchema(UUID tenantId, String producerPlugin) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        String suffix = tenantId.toString().replace("-", "").substring(0, 8)
                .toLowerCase(Locale.ROOT);
        String sanitized = producerPlugin == null ? ""
                : producerPlugin.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        if (sanitized.isEmpty()) {
            throw new IllegalArgumentException("producerPlugin is required");
        }
        return "tenant_" + suffix + "_" + sanitized;
    }

    public static PluginSqlQuery buildOrNull(String queryId, Map<String, ?> params, TenantContext context) {
        UUID tenantId = context != null ? context.tenantId() : null;
        return tenantId != null ? build(queryId, params, tenantId) : null;
    }

    public static PluginSqlQuery build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- TEMPLATES (4) ---
            case "doctpl.template.list" -> pagedList(
                    "plg_doctpl_templates", TEMPLATE_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.updated_at DESC", params, 500, 500);
            case "doctpl.template.get" -> singleRow(
                    "plg_doctpl_templates", TEMPLATE_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.template.insert" -> insert(
                    "plg_doctpl_templates",
                    List.of(
                            new FieldSpec("template_code", "template_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("module_code", "module_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("form_id", "form_id", ValueKind.UUID, true, true),
                            new FieldSpec("scope_level", "scope_level", ValueKind.PLAIN, false, false),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("lang", "lang", ValueKind.PLAIN, false, false),
                            new FieldSpec("designer_mode", "designer_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("paper_preset", "paper_preset", ValueKind.PLAIN, false, false),
                            new FieldSpec("is_system_readonly", "is_system_readonly", ValueKind.BOOL, true, true),
                            new FieldSpec("parent_template_id", "parent_template_id", ValueKind.UUID, true, true),
                            new FieldSpec("active_version_id", "active_version_id", ValueKind.UUID, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, template_code, scope_level, active_version_id, status, created_at, updated_at",
                    params, tenantId);
            case "doctpl.template.update" -> update(
                    "plg_doctpl_templates",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, true),
                            new FieldSpec("module_code", "module_code", ValueKind.PLAIN, true, true),
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("form_id", "form_id", ValueKind.UUID, true, true),
                            new FieldSpec("scope_level", "scope_level", ValueKind.PLAIN, true, true),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("lang", "lang", ValueKind.PLAIN, true, true),
                            new FieldSpec("designer_mode", "designer_mode", ValueKind.PLAIN, true, true),
                            new FieldSpec("paper_preset", "paper_preset", ValueKind.PLAIN, true, true),
                            new FieldSpec("active_version_id", "active_version_id", ValueKind.UUID, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("parent_template_id", "parent_template_id", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, active_version_id, status, updated_at", params);

            // --- VERSIONS (4) ---
            case "doctpl.version.list" -> pagedList(
                    "plg_doctpl_template_versions", VERSION_COLS,
                    List.of("t.tenant_id = ?", "t.template_id = ?"),
                    List.of(tenantId, requireUuid(params, "template_id")),
                    "t.version_number DESC", params, 500, 500);
            case "doctpl.version.get" -> singleRow(
                    "plg_doctpl_template_versions", VERSION_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.version.insert" -> insert(
                    "plg_doctpl_template_versions",
                    List.of(
                            new FieldSpec("template_id", "template_id", ValueKind.UUID, false, false),
                            new FieldSpec("version_number", "version_number", ValueKind.INT, false, false),
                            new FieldSpec("version_status", "version_status", ValueKind.PLAIN, false, false),
                            new FieldSpec("source_format", "source_format", ValueKind.PLAIN, true, true),
                            new FieldSpec("source_storage_key", "source_storage_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("source_sha256", "source_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("linked_office_doc_id", "linked_office_doc_id", ValueKind.UUID, true, true),
                            new FieldSpec("linked_office_doc_version", "linked_office_doc_version", ValueKind.INT, true, true),
                            new FieldSpec("visual_layout", "visual_layout", ValueKind.JSONB, true, true),
                            new FieldSpec("paper_config", "paper_config", ValueKind.JSONB, true, true),
                            new FieldSpec("signature_config", "signature_config", ValueKind.JSONB, true, true),
                            new FieldSpec("watermark_policy", "watermark_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("email_template_config", "email_template_config", ValueKind.JSONB, true, true),
                            new FieldSpec("merge_fields_used", "merge_fields_used", ValueKind.JSONB, true, true),
                            new FieldSpec("validation_errors", "validation_errors", ValueKind.JSONB, true, true),
                            new FieldSpec("block_editable_export_on_draft", "block_editable_export_on_draft", ValueKind.BOOL, true, true),
                            new FieldSpec("track_reprint_copy", "track_reprint_copy", ValueKind.BOOL, true, true),
                            new FieldSpec("enable_qr_verification", "enable_qr_verification", ValueKind.BOOL, true, true),
                            new FieldSpec("change_note", "change_note", ValueKind.PLAIN, true, true),
                            new FieldSpec("is_locked_immutable", "is_locked_immutable", ValueKind.BOOL, true, true),
                            new FieldSpec("is_system_readonly", "is_system_readonly", ValueKind.BOOL, true, true),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, template_id, version_number, version_status, created_at, updated_at",
                    params, tenantId);
            case "doctpl.version.update" -> update(
                    "plg_doctpl_template_versions",
                    List.of(
                            new FieldSpec("version_status", "version_status", ValueKind.PLAIN, true, true),
                            new FieldSpec("source_format", "source_format", ValueKind.PLAIN, true, true),
                            new FieldSpec("source_storage_key", "source_storage_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("source_sha256", "source_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("linked_office_doc_id", "linked_office_doc_id", ValueKind.UUID, true, true),
                            new FieldSpec("linked_office_doc_version", "linked_office_doc_version", ValueKind.INT, true, true),
                            new FieldSpec("visual_layout", "visual_layout", ValueKind.JSONB, true, true),
                            new FieldSpec("paper_config", "paper_config", ValueKind.JSONB, true, true),
                            new FieldSpec("signature_config", "signature_config", ValueKind.JSONB, true, true),
                            new FieldSpec("watermark_policy", "watermark_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("email_template_config", "email_template_config", ValueKind.JSONB, true, true),
                            new FieldSpec("merge_fields_used", "merge_fields_used", ValueKind.JSONB, true, true),
                            new FieldSpec("validation_errors", "validation_errors", ValueKind.JSONB, true, true),
                            new FieldSpec("block_editable_export_on_draft", "block_editable_export_on_draft", ValueKind.BOOL, true, true),
                            new FieldSpec("track_reprint_copy", "track_reprint_copy", ValueKind.BOOL, true, true),
                            new FieldSpec("enable_qr_verification", "enable_qr_verification", ValueKind.BOOL, true, true),
                            new FieldSpec("change_note", "change_note", ValueKind.PLAIN, true, true),
                            new FieldSpec("is_locked_immutable", "is_locked_immutable", ValueKind.BOOL, true, true),
                            new FieldSpec("approved_by", "approved_by", ValueKind.UUID, true, true),
                            new FieldSpec("published_at", "published_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, template_id, version_status, updated_at", params);

            // --- DATA SOURCES (5) ---
            case "doctpl.datasource.list" -> pagedList(
                    "plg_doctpl_data_sources", DATASOURCE_COLS,
                    List.of("t.tenant_id = ?", "t.template_version_id = ?"),
                    List.of(tenantId, requireUuid(params, "template_version_id")),
                    "t.source_key ASC", params, 500, 500);
            case "doctpl.datasource.get" -> singleRow(
                    "plg_doctpl_data_sources", DATASOURCE_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.datasource.insert" -> insert(
                    "plg_doctpl_data_sources",
                    List.of(
                            new FieldSpec("template_id", "template_id", ValueKind.UUID, false, false),
                            new FieldSpec("template_version_id", "template_version_id", ValueKind.UUID, false, false),
                            new FieldSpec("source_key", "source_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("source_kind", "source_kind", ValueKind.PLAIN, false, false),
                            new FieldSpec("plugin_key", "plugin_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("named_query_id", "named_query_id", ValueKind.PLAIN, false, false),
                            new FieldSpec("query_version", "query_version", ValueKind.INT, false, false),
                            new FieldSpec("schema_hash", "schema_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("cardinality", "cardinality", ValueKind.PLAIN, false, false),
                            new FieldSpec("join_type", "join_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("join_path", "join_path", ValueKind.JSONB, true, true),
                            new FieldSpec("field_aliases", "field_aliases", ValueKind.JSONB, true, true),
                            new FieldSpec("field_schema", "field_schema", ValueKind.JSONB, true, true),
                            new FieldSpec("default_sort", "default_sort", ValueKind.JSONB, true, true),
                            new FieldSpec("max_rows", "max_rows", ValueKind.INT, true, true),
                            new FieldSpec("timeout_ms", "timeout_ms", ValueKind.INT, true, true),
                            new FieldSpec("is_required", "is_required", ValueKind.BOOL, true, true),
                            new FieldSpec("on_missing", "on_missing", ValueKind.PLAIN, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("validation_errors", "validation_errors", ValueKind.JSONB, true, true),
                            new FieldSpec("provenance_policy", "provenance_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("is_system_readonly", "is_system_readonly", ValueKind.BOOL, true, true),
                            new FieldSpec("row_version", "row_version", ValueKind.INT, true, true),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, source_key, status, row_version, updated_at", params, tenantId);
            case "doctpl.datasource.update" -> update(
                    "plg_doctpl_data_sources",
                    List.of(
                            new FieldSpec("source_kind", "source_kind", ValueKind.PLAIN, true, true),
                            new FieldSpec("plugin_key", "plugin_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("named_query_id", "named_query_id", ValueKind.PLAIN, true, true),
                            new FieldSpec("query_version", "query_version", ValueKind.INT, true, true),
                            new FieldSpec("schema_hash", "schema_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("cardinality", "cardinality", ValueKind.PLAIN, true, true),
                            new FieldSpec("join_type", "join_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("join_path", "join_path", ValueKind.JSONB, true, true),
                            new FieldSpec("field_aliases", "field_aliases", ValueKind.JSONB, true, true),
                            new FieldSpec("field_schema", "field_schema", ValueKind.JSONB, true, true),
                            new FieldSpec("default_sort", "default_sort", ValueKind.JSONB, true, true),
                            new FieldSpec("max_rows", "max_rows", ValueKind.INT, true, true),
                            new FieldSpec("timeout_ms", "timeout_ms", ValueKind.INT, true, true),
                            new FieldSpec("is_required", "is_required", ValueKind.BOOL, true, true),
                            new FieldSpec("on_missing", "on_missing", ValueKind.PLAIN, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("validation_errors", "validation_errors", ValueKind.JSONB, true, true),
                            new FieldSpec("provenance_policy", "provenance_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("row_version", "row_version", ValueKind.INT, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, source_key, status, row_version, updated_at", params);
            case "doctpl.datasource.delete" -> PluginSqlQuery.writeReturning(
                    "DELETE FROM plg_doctpl_data_sources t WHERE t.tenant_id = ? AND t.id = ? RETURNING id",
                    List.of(tenantId, requireUuid(params, "id")));

            // --- OUTPUTS, REVOCATIONS, PRINT COUNTERS, REPRINTS (12) ---
            case "doctpl.output.list" -> pagedList(
                    "plg_doctpl_output_snapshots", OUTPUT_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 500, 500);
            case "doctpl.output.get" -> singleRow(
                    "plg_doctpl_output_snapshots", OUTPUT_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.output.insert" -> insert(
                    "plg_doctpl_output_snapshots",
                    List.of(
                            new FieldSpec("id", "id", ValueKind.UUID, true, true),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("source_plugin_key", "source_plugin_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("source_entity_type", "source_entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("source_record_id", "source_record_id", ValueKind.UUID, false, false),
                            new FieldSpec("source_doc_code", "source_doc_code", ValueKind.PLAIN, true, true),
                            new FieldSpec("source_status", "source_status", ValueKind.PLAIN, false, false),
                            new FieldSpec("source_fingerprint_sha256", "source_fingerprint_sha256", ValueKind.PLAIN, false, false),
                            new FieldSpec("template_id", "template_id", ValueKind.UUID, false, false),
                            new FieldSpec("template_version_id", "template_version_id", ValueKind.UUID, false, false),
                            new FieldSpec("template_version_number", "template_version_number", ValueKind.INT, false, false),
                            new FieldSpec("form_id", "form_id", ValueKind.UUID, true, true),
                            new FieldSpec("form_version", "form_version", ValueKind.INT, true, true),
                            new FieldSpec("runtime_params_data", "runtime_params_data", ValueKind.JSONB, true, true),
                            new FieldSpec("output_format", "output_format", ValueKind.PLAIN, false, false),
                            new FieldSpec("action_mode", "action_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("watermark_applied", "watermark_applied", ValueKind.PLAIN, false, false),
                            new FieldSpec("copy_number", "copy_number", ValueKind.INT, false, false),
                            new FieldSpec("is_official_original", "is_official_original", ValueKind.BOOL, false, false),
                            new FieldSpec("page_count", "page_count", ValueKind.INT, false, false),
                            new FieldSpec("file_size_bytes", "file_size_bytes", ValueKind.LONG, false, false),
                            new FieldSpec("sha256_hash", "sha256_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("storage_key", "storage_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("qr_verify_token_hash", "qr_verify_token_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("reprint_override_id", "reprint_override_id", ValueKind.UUID, true, true),
                            new FieldSpec("execution_plan_hash", "execution_plan_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("provenance_manifest", "provenance_manifest", ValueKind.JSONB, true, true),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, false, false)),
                    "id, sha256_hash, copy_number, created_at", params, tenantId);
            case "doctpl.revocation.list" -> pagedList(
                    "plg_doctpl_output_revocations", REVOCATION_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.revoked_at DESC", params, 500, 500);
            case "doctpl.revocation.insert" -> insert(
                    "plg_doctpl_output_revocations",
                    List.of(
                            new FieldSpec("snapshot_id", "snapshot_id", ValueKind.UUID, false, false),
                            new FieldSpec("reason", "reason", ValueKind.PLAIN, false, false),
                            new FieldSpec("revoked_by", "revoked_by", ValueKind.UUID, false, false),
                            new FieldSpec("revoked_at", "revoked_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, snapshot_id, revoked_at", params, tenantId);
            case "doctpl.printcounter.get" -> singleRow(
                    "plg_doctpl_print_counters", PRINT_COUNTER_COLS,
                    List.of("t.tenant_id = ?", "t.entity_type = ?", "t.record_id = ?", "t.template_code = ?"),
                    List.of(tenantId, requireParam(params, "entity_type"),
                            requireUuid(params, "record_id"), requireParam(params, "template_code")));
            case "doctpl.printcounter.insert" -> insert(
                    "plg_doctpl_print_counters",
                    List.of(
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("record_id", "record_id", ValueKind.UUID, false, false),
                            new FieldSpec("template_code", "template_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("print_count", "print_count", ValueKind.INT, false, false),
                            new FieldSpec("last_printed_by", "last_printed_by", ValueKind.UUID, true, true),
                            new FieldSpec("last_printed_at", "last_printed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    "id, print_count", params, tenantId);
            case "doctpl.printcounter.update" -> update(
                    "plg_doctpl_print_counters",
                    List.of(
                            new FieldSpec("print_count", "print_count", ValueKind.INT, false, false),
                            new FieldSpec("last_printed_by", "last_printed_by", ValueKind.UUID, true, true),
                            new FieldSpec("last_printed_at", "last_printed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, print_count", params);
            case "doctpl.reprint.list" -> pagedList(
                    "plg_doctpl_reprint_overrides", REPRINT_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 500, 500);
            case "doctpl.reprint.get" -> singleRow(
                    "plg_doctpl_reprint_overrides", REPRINT_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.reprint.insert" -> insert(
                    "plg_doctpl_reprint_overrides",
                    List.of(
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("record_id", "record_id", ValueKind.UUID, false, false),
                            new FieldSpec("template_code", "template_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("reason", "reason", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("requested_by", "requested_by", ValueKind.UUID, false, false),
                            new FieldSpec("workflow_instance_id", "workflow_instance_id", ValueKind.UUID, true, true)),
                    "id, entity_type, record_id, status, created_at", params, tenantId);
            case "doctpl.reprint.update" -> update(
                    "plg_doctpl_reprint_overrides",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("approved_by", "approved_by", ValueKind.UUID, true, true),
                            new FieldSpec("consumed_snapshot_id", "consumed_snapshot_id", ValueKind.UUID, true, true),
                            new FieldSpec("workflow_instance_id", "workflow_instance_id", ValueKind.UUID, true, true),
                            new FieldSpec("decided_at", "decided_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, decided_at", params);

            // --- LEDGER, EMAIL, BATCH, APPROVAL, DIFF (14) ---
            case "doctpl.ledger.list" -> pagedList(
                    "plg_doctpl_distribution_ledger", LEDGER_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 500, 500);
            case "doctpl.ledger.insert" -> insert(
                    "plg_doctpl_distribution_ledger",
                    List.of(
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("snapshot_id", "snapshot_id", ValueKind.UUID, true, true),
                            new FieldSpec("batch_job_id", "batch_job_id", ValueKind.UUID, true, true),
                            new FieldSpec("email_log_id", "email_log_id", ValueKind.UUID, true, true),
                            new FieldSpec("mail_channel_id", "mail_channel_id", ValueKind.UUID, true, true),
                            new FieldSpec("provider_event_id", "provider_event_id", ValueKind.PLAIN, true, true),
                            new FieldSpec("event_type", "event_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("copy_number", "copy_number", ValueKind.INT, true, true),
                            new FieldSpec("actor_id", "actor_id", ValueKind.UUID, true, true),
                            new FieldSpec("ip_address", "ip_address", ValueKind.PLAIN, true, true),
                            new FieldSpec("user_agent", "user_agent", ValueKind.PLAIN, true, true),
                            new FieldSpec("reason", "reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("metadata", "metadata", ValueKind.JSONB, true, true)),
                    "id, event_type, created_at", params, tenantId);
            case "doctpl.email.list" -> pagedList(
                    "plg_doctpl_email_logs", EMAIL_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 500, 500);
            case "doctpl.email.get" -> singleRow(
                    "plg_doctpl_email_logs", EMAIL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.email.insert" -> insert(
                    "plg_doctpl_email_logs",
                    List.of(
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("mail_channel_id", "mail_channel_id", ValueKind.UUID, true, true),
                            new FieldSpec("snapshot_id", "snapshot_id", ValueKind.UUID, false, false),
                            new FieldSpec("parent_email_log_id", "parent_email_log_id", ValueKind.UUID, true, true),
                            new FieldSpec("trigger_mode", "trigger_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("source_entity_type", "source_entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("source_record_id", "source_record_id", ValueKind.UUID, false, false),
                            new FieldSpec("to_addresses", "to_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("cc_addresses", "cc_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("bcc_addresses", "bcc_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("subject", "subject", ValueKind.PLAIN, false, false),
                            new FieldSpec("body_html", "body_html", ValueKind.PLAIN, false, false),
                            new FieldSpec("extra_attachments", "extra_attachments", ValueKind.JSONB, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("retry_count", "retry_count", ValueKind.INT, true, true),
                            new FieldSpec("idempotency_key", "idempotency_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("sent_by", "sent_by", ValueKind.UUID, false, false)),
                    "id, status, created_at", params, tenantId);
            case "doctpl.email.update" -> update(
                    "plg_doctpl_email_logs",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("retry_count", "retry_count", ValueKind.INT, true, true),
                            new FieldSpec("provider_message_id", "provider_message_id", ValueKind.PLAIN, true, true),
                            new FieldSpec("error_code", "error_code", ValueKind.PLAIN, true, true),
                            new FieldSpec("error_detail", "error_detail", ValueKind.PLAIN, true, true),
                            new FieldSpec("bounce_type", "bounce_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("bounce_reason", "bounce_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("delivered_at", "delivered_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("bounced_at", "bounced_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("sent_at", "sent_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("to_addresses", "to_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("cc_addresses", "cc_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("bcc_addresses", "bcc_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("subject", "subject", ValueKind.PLAIN, true, true),
                            new FieldSpec("body_html", "body_html", ValueKind.PLAIN, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, sent_at", params);
            case "doctpl.batch.list" -> pagedList(
                    "plg_doctpl_batch_jobs", BATCH_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 500, 500);
            case "doctpl.batch.get" -> singleRow(
                    "plg_doctpl_batch_jobs", BATCH_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.batch.insert" -> insert(
                    "plg_doctpl_batch_jobs",
                    List.of(
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("job_type", "job_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("template_code", "template_code", ValueKind.PLAIN, true, true),
                            new FieldSpec("output_format", "output_format", ValueKind.PLAIN, false, false),
                            new FieldSpec("duplex_padding", "duplex_padding", ValueKind.BOOL, true, true),
                            new FieldSpec("file_name_pattern", "file_name_pattern", ValueKind.PLAIN, true, true),
                            new FieldSpec("record_ids", "record_ids", ValueKind.JSONB, true, true),
                            new FieldSpec("total_count", "total_count", ValueKind.INT, false, false),
                            new FieldSpec("processed_count", "processed_count", ValueKind.INT, false, false),
                            new FieldSpec("failed_count", "failed_count", ValueKind.INT, false, false),
                            new FieldSpec("error_items", "error_items", ValueKind.JSONB, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("result_storage_key", "result_storage_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("result_sha256", "result_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("result_size_bytes", "result_size_bytes", ValueKind.LONG, true, true),
                            new FieldSpec("expires_at", "expires_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("requested_by", "requested_by", ValueKind.UUID, false, false)),
                    "id, status, total_count, created_at", params, tenantId);
            case "doctpl.batch.update" -> update(
                    "plg_doctpl_batch_jobs",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("processed_count", "processed_count", ValueKind.INT, true, true),
                            new FieldSpec("failed_count", "failed_count", ValueKind.INT, true, true),
                            new FieldSpec("error_items", "error_items", ValueKind.JSONB, true, true),
                            new FieldSpec("result_storage_key", "result_storage_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("result_sha256", "result_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("result_size_bytes", "result_size_bytes", ValueKind.LONG, true, true),
                            new FieldSpec("expires_at", "expires_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("completed_at", "completed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, processed_count, failed_count", params);
            case "doctpl.approval.list" -> pagedList(
                    "plg_doctpl_approval_logs", APPROVAL_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 500, 500);
            case "doctpl.approval.insert" -> insert(
                    "plg_doctpl_approval_logs",
                    List.of(
                            new FieldSpec("target_type", "target_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("target_id", "target_id", ValueKind.UUID, false, false),
                            new FieldSpec("workflow_instance_id", "workflow_instance_id", ValueKind.UUID, true, true),
                            new FieldSpec("action", "action", ValueKind.PLAIN, false, false),
                            new FieldSpec("maker_user_id", "maker_user_id", ValueKind.UUID, false, false),
                            new FieldSpec("checker_user_id", "checker_user_id", ValueKind.UUID, true, true),
                            new FieldSpec("comment", "comment", ValueKind.PLAIN, true, true)),
                    "id, action, created_at", params, tenantId);
            case "doctpl.diff.list" -> pagedList(
                    "plg_doctpl_template_diffs", DIFF_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 500, 500);
            case "doctpl.diff.insert" -> insert(
                    "plg_doctpl_template_diffs",
                    List.of(
                            new FieldSpec("template_id", "template_id", ValueKind.UUID, false, false),
                            new FieldSpec("from_version_id", "from_version_id", ValueKind.UUID, true, true),
                            new FieldSpec("to_version_id", "to_version_id", ValueKind.UUID, false, false),
                            new FieldSpec("changed_fields", "changed_fields", ValueKind.JSONB, true, true),
                            new FieldSpec("before_json", "before_json", ValueKind.JSONB, true, true),
                            new FieldSpec("after_json", "after_json", ValueKind.JSONB, true, true),
                            new FieldSpec("before_blob_sha256", "before_blob_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("after_blob_sha256", "after_blob_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("actor_id", "actor_id", ValueKind.UUID, false, false)),
                    "id, created_at", params, tenantId);

            // --- SETTINGS: CHANNELS, BRAND ASSETS, POLICY, PARAMS (12) ---
            case "doctpl.channel.list" -> pagedList(
                    "plg_doctpl_mail_channels", CHANNEL_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.updated_at DESC", params, 500, 500);
            case "doctpl.channel.get" -> singleRow(
                    "plg_doctpl_mail_channels", CHANNEL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.channel.insert" -> insert(
                    "plg_doctpl_mail_channels",
                    List.of(
                            new FieldSpec("scope_level", "scope_level", ValueKind.PLAIN, false, false),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("provider_type", "provider_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("host", "host", ValueKind.PLAIN, true, true),
                            new FieldSpec("port", "port", ValueKind.INT, true, true),
                            new FieldSpec("use_tls", "use_tls", ValueKind.BOOL, true, true),
                            new FieldSpec("username", "username", ValueKind.PLAIN, true, true),
                            new FieldSpec("password_enc", "password_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("api_key_enc", "api_key_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhook_channel_token", "webhook_channel_token", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhook_secret_enc", "webhook_secret_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhook_tolerance_seconds", "webhook_tolerance_seconds", ValueKind.INT, true, true),
                            new FieldSpec("provider_config", "provider_config", ValueKind.JSONB, true, true),
                            new FieldSpec("supports_bounce_webhook", "supports_bounce_webhook", ValueKind.BOOL, true, true),
                            new FieldSpec("sender_name", "sender_name", ValueKind.PLAIN, false, false),
                            new FieldSpec("sender_email", "sender_email", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, provider_type, status, created_at", params, tenantId);
            case "doctpl.channel.update" -> update(
                    "plg_doctpl_mail_channels",
                    List.of(
                            new FieldSpec("host", "host", ValueKind.PLAIN, true, true),
                            new FieldSpec("port", "port", ValueKind.INT, true, true),
                            new FieldSpec("use_tls", "use_tls", ValueKind.BOOL, true, true),
                            new FieldSpec("username", "username", ValueKind.PLAIN, true, true),
                            new FieldSpec("password_enc", "password_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("api_key_enc", "api_key_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhook_secret_enc", "webhook_secret_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhook_secret_prev_enc", "webhook_secret_prev_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhook_tolerance_seconds", "webhook_tolerance_seconds", ValueKind.INT, true, true),
                            new FieldSpec("provider_config", "provider_config", ValueKind.JSONB, true, true),
                            new FieldSpec("supports_bounce_webhook", "supports_bounce_webhook", ValueKind.BOOL, true, true),
                            new FieldSpec("sender_name", "sender_name", ValueKind.PLAIN, true, true),
                            new FieldSpec("sender_email", "sender_email", ValueKind.PLAIN, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("approved_by", "approved_by", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, provider_type, status, updated_at", params);
            case "doctpl.brand.list" -> pagedList(
                    "plg_doctpl_brand_assets", BRAND_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 500, 500);
            case "doctpl.brand.insert" -> insert(
                    "plg_doctpl_brand_assets",
                    List.of(
                            new FieldSpec("scope_level", "scope_level", ValueKind.PLAIN, false, false),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("asset_type", "asset_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("storage_key", "storage_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("sha256_hash", "sha256_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("mime_type", "mime_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, false, false)),
                    "id, asset_type, created_at", params, tenantId);
            case "doctpl.policy.list" -> pagedList(
                    "plg_doctpl_tenant_policies", POLICY_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.updated_at DESC", params, 1, 1);
            case "doctpl.policy.insert" -> insert(
                    "plg_doctpl_tenant_policies",
                    List.of(
                            new FieldSpec("sod_mode", "sod_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("sod_relaxed_reason", "sod_relaxed_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("mask_public_verify", "mask_public_verify", ValueKind.BOOL, false, false),
                            new FieldSpec("default_watermark_policy", "default_watermark_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("updated_by", "updated_by", ValueKind.UUID, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, sod_mode, updated_at", params, tenantId);
            case "doctpl.policy.update" -> update(
                    "plg_doctpl_tenant_policies",
                    List.of(
                            new FieldSpec("sod_mode", "sod_mode", ValueKind.PLAIN, true, true),
                            new FieldSpec("sod_relaxed_reason", "sod_relaxed_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("mask_public_verify", "mask_public_verify", ValueKind.BOOL, true, true),
                            new FieldSpec("default_watermark_policy", "default_watermark_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("updated_by", "updated_by", ValueKind.UUID, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, sod_mode, updated_at", params);
            case "doctpl.param.list" -> pagedList(
                    "plg_doctpl_runtime_param_bindings", PARAM_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.updated_at DESC", params, 500, 500);
            case "doctpl.param.insert" -> insert(
                    "plg_doctpl_runtime_param_bindings",
                    List.of(
                            new FieldSpec("template_code", "template_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("scope_level", "scope_level", ValueKind.PLAIN, false, false),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("form_id", "form_id", ValueKind.UUID, false, false),
                            new FieldSpec("pinned_form_version", "pinned_form_version", ValueKind.INT, true, true),
                            new FieldSpec("system_locked_fields", "system_locked_fields", ValueKind.JSONB, true, true),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, false, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, template_code, form_id, updated_at", params, tenantId);
            case "doctpl.param.update" -> update(
                    "plg_doctpl_runtime_param_bindings",
                    List.of(
                            new FieldSpec("form_id", "form_id", ValueKind.UUID, true, true),
                            new FieldSpec("pinned_form_version", "pinned_form_version", ValueKind.INT, true, true),
                            new FieldSpec("system_locked_fields", "system_locked_fields", ValueKind.JSONB, true, true),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, template_code, form_id, updated_at", params);

            // --- CROSS-PLUGIN CONTRACT VIEW READS (6 approved views, CONF 1.3 A2 / DES-DB 0.12 §7.4) ---
            case "employee.get" -> employeeProfileGet(params, tenantId);
            case "employee.list" -> employeeProfileList(params, tenantId);
            case "employee.assignment.list" -> employeeAssignmentList(params, tenantId);
            case "form.response.get" -> formResponseGet(params, tenantId);
            case "form.response.list" -> formResponseList(params, tenantId);
            case "form.file.get" -> formFileGet(params, tenantId);
            case "form.file.list" -> formFileList(params, tenantId);
            case "instance.list", "workflow.instance.list" -> workflowInstanceList(params, tenantId);
            case "org-structure.branch.list" -> orgBranchList(params, tenantId);

            default -> throw new IllegalArgumentException("Unsupported document-template queryId: " + queryId);
        };
    }

    // --- Cross-plugin contract view queries (tenant-scoped via view's op_plugin_tenant()) ---

    private static PluginSqlQuery employeeProfileGet(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_profile_v";
        return singleViewRow(view, EMP_PROFILE_VIEW_COLS,
                List.of("t.id = ?"), List.of(requireUuid(params, "id")));
    }

    private static PluginSqlQuery employeeProfileList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_profile_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, EMP_PROFILE_VIEW_COLS, where, args,
                "t.employee_code ASC", params, 200, 500);
    }

    private static PluginSqlQuery employeeAssignmentList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_assignment_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("employee_id"))) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        return pagedViewList(view, EMP_ASSIGNMENT_VIEW_COLS, where, args,
                "t.is_primary DESC, t.valid_from DESC", params, 200, 500);
    }

    private static PluginSqlQuery formResponseGet(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "form") + ".api_form_response_v";
        return singleViewRow(view, FORM_RESPONSE_VIEW_COLS,
                List.of("t.id = ?"), List.of(requireUuid(params, "id")));
    }

    private static PluginSqlQuery formResponseList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "form") + ".api_form_response_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("form_id"))) {
            where.add("t.form_id = ?");
            args.add(toUuid(params.get("form_id")));
        }
        return pagedViewList(view, FORM_RESPONSE_VIEW_COLS, where, args,
                "t.submitted_at DESC", params, 200, 500);
    }

    private static PluginSqlQuery formFileGet(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "form") + ".api_form_file_v";
        if (hasText(params.get("id"))) {
            return singleViewRow(view, FORM_FILE_VIEW_COLS,
                    List.of("t.id = ?"), List.of(toUuid(params.get("id"))));
        }
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("response_id"))) {
            where.add("t.response_id = ?");
            args.add(toUuid(params.get("response_id")));
        }
        return pagedViewList(view, FORM_FILE_VIEW_COLS, where, args,
                "t.created_at DESC", params, 200, 500);
    }

    private static PluginSqlQuery formFileList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "form") + ".api_form_file_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("response_id"))) {
            where.add("t.response_id = ?");
            args.add(toUuid(params.get("response_id")));
        }
        if (hasText(params.get("form_id"))) {
            where.add("t.form_id = ?");
            args.add(toUuid(params.get("form_id")));
        }
        return pagedViewList(view, FORM_FILE_VIEW_COLS, where, args,
                "t.created_at DESC", params, 200, 500);
    }

    private static PluginSqlQuery workflowInstanceList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "workflow") + ".api_workflow_instance_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("id"))) {
            where.add("t.id = ?");
            args.add(toUuid(params.get("id")));
        }
        if (hasText(params.get("definition_id"))) {
            where.add("t.definition_id = ?");
            args.add(toUuid(params.get("definition_id")));
        }
        if (hasText(params.get("source_ref"))) {
            String ref = String.valueOf(params.get("source_ref"));
            where.add("(t.source_ref->>'aggregate_id' = ? OR t.source_ref::text = ?)");
            args.add(ref);
            args.add(ref);
        }
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, WORKFLOW_INSTANCE_VIEW_COLS, where, args,
                "t.created_at DESC", params, 200, 500);
    }

    private static PluginSqlQuery orgBranchList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "org-structure") + ".api_org_branch_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, ORG_BRANCH_VIEW_COLS, where, args,
                "t.is_default DESC, t.code ASC", params, 200, 500);
    }

    // --- Core SQL building helpers ---

    private static PluginSqlQuery singleRow(String table, String cols,
                                            List<String> where, List<Object> baseArgs) {
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause + " LIMIT 1";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        return PluginSqlQuery.readPage(sql, countSql, baseArgs, baseArgs);
    }

    private static PluginSqlQuery singleViewRow(String view, String cols,
                                                List<String> where, List<Object> baseArgs) {
        String whereClause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + view + " t" + whereClause + " LIMIT 1";
        String countSql = "SELECT count(*) AS total FROM " + view + " t" + whereClause;
        return PluginSqlQuery.readPage(sql, countSql, baseArgs, baseArgs);
    }

    private static PluginSqlQuery pagedList(String table, String cols,
                                            List<String> where, List<Object> baseArgs,
                                            String orderBy, Map<String, ?> params,
                                            int defaultSize, int maxSize) {
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        int offset = page * size;
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        List<Object> pageArgs = new ArrayList<>(baseArgs.size() + 2);
        pageArgs.addAll(baseArgs);
        pageArgs.add(size);
        pageArgs.add(offset);
        return PluginSqlQuery.readPage(sql, countSql, pageArgs, baseArgs);
    }

    private static PluginSqlQuery pagedViewList(String view, String cols,
                                                List<String> where, List<Object> baseArgs,
                                                String orderBy, Map<String, ?> params,
                                                int defaultSize, int maxSize) {
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        int offset = page * size;
        String whereClause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + view + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + view + " t" + whereClause;
        List<Object> pageArgs = new ArrayList<>(baseArgs.size() + 2);
        pageArgs.addAll(baseArgs);
        pageArgs.add(size);
        pageArgs.add(offset);
        return PluginSqlQuery.readPage(sql, countSql, pageArgs, baseArgs);
    }

    private static PluginSqlQuery insert(String table, List<FieldSpec> specs,
                                         String returning, Map<String, ?> params, UUID tenantId) {
        List<String> columns = new ArrayList<>();
        List<String> placeholders = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) {
                    columns.add(spec.column());
                    placeholders.add(placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            columns.add(spec.column());
            placeholders.add(placeholder(spec.kind()));
            args.add(convertValue(raw, spec.kind()));
        }
        columns.add("tenant_id");
        placeholders.add("?");
        args.add(tenantId);
        String sql = "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES ("
                + String.join(", ", placeholders) + ") RETURNING " + returning;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static PluginSqlQuery update(String table, List<FieldSpec> specs,
                                         List<String> where, List<Object> whereArgs,
                                         String returning, Map<String, ?> params) {
        List<String> assignments = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) {
                    assignments.add(spec.column() + " = " + placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            assignments.add(spec.column() + " = " + placeholder(spec.kind()));
            args.add(convertValue(raw, spec.kind()));
        }
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("UPDATE has no bound values for table " + table);
        }
        args.addAll(whereArgs);
        String sql = "UPDATE " + table + " t SET " + String.join(", ", assignments)
                + " WHERE " + String.join(" AND ", where) + " RETURNING " + returning;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static String placeholder(ValueKind kind) {
        return kind == ValueKind.JSONB ? "CAST(? AS jsonb)" : "?";
    }

    private static Object convertValue(Object raw, ValueKind kind) {
        if (raw == null) return null;
        return switch (kind) {
            case UUID -> toUuid(raw);
            case TIMESTAMPTZ -> toTimestamp(raw);
            case JSONB -> raw instanceof String s ? s : Json.write(raw);
            case INT -> toInt(raw);
            case LONG -> toLong(raw);
            case BOOL -> toBool(raw);
            case PLAIN -> raw;
        };
    }

    private static boolean hasText(Object value) {
        return value != null && !String.valueOf(value).isBlank();
    }

    private static int intParam(Map<String, ?> params, String key, int fallback) {
        Object value = params.get(key);
        if (value == null) return fallback;
        if (value instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Object requireParam(Map<String, ?> params, String key) {
        Object value = params.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return value;
    }

    private static UUID requireUuid(Map<String, ?> params, String key) {
        return toUuid(requireParam(params, key));
    }

    private static UUID toUuid(Object value) {
        if (value == null) return null;
        if (value instanceof UUID u) return u;
        return UUID.fromString(String.valueOf(value).trim());
    }

    private static Object toTimestamp(Object value) {
        if (value == null) return null;
        if (value instanceof OffsetDateTime || value instanceof Instant) return value;
        String text = String.valueOf(value).trim();
        try {
            return OffsetDateTime.parse(text);
        } catch (DateTimeParseException ignored) {
            return Instant.parse(text);
        }
    }

    private static int toInt(Object value) {
        if (value instanceof Number n) return n.intValue();
        return Integer.parseInt(String.valueOf(value).trim());
    }

    private static long toLong(Object value) {
        if (value instanceof Number n) return n.longValue();
        return Long.parseLong(String.valueOf(value).trim());
    }

    private static boolean toBool(Object value) {
        if (value instanceof Boolean b) return b;
        return Boolean.parseBoolean(String.valueOf(value).trim());
    }
}
