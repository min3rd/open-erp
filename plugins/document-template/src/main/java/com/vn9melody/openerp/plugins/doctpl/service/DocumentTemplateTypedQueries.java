package com.vn9melody.openerp.plugins.doctpl.service;

import com.vn9melody.openerp.plugins.doctpl.data.TypedStatement;
import com.vn9melody.openerp.plugins.doctpl.entity.*;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
public final class DocumentTemplateTypedQueries {

    // --- Own-schema column lists (explicit projections, never SELECT *) ---
    private static final String TEMPLATE_COLS =
            "t.id, t.tenantId, t.templateCode, t.name, t.moduleCode, t.entityType, t.formId, "
            + "t.scopeLevel, t.branchId, t.lang, t.designerMode, t.paperPreset, "
            + "t.isSystemReadonly, t.parentTemplateId, t.activeVersionId, t.status, "
            + "t.createdBy, t.createdAt, t.updatedAt";
    private static final String VERSION_COLS =
            "t.id, t.tenantId, t.templateId, t.versionNumber, t.versionStatus, t.sourceFormat, "
            + "t.sourceStorageKey, t.sourceSha256, t.linkedOfficeDocId, t.linkedOfficeDocVersion, "
            + "t.visualLayout, t.paperConfig, t.signatureConfig, t.watermarkPolicy, "
            + "t.emailTemplateConfig, t.mergeFieldsUsed, t.validationErrors, "
            + "t.blockEditableExportOnDraft, t.trackReprintCopy, t.enableQrVerification, "
            + "t.changeNote, t.isLockedImmutable, t.isSystemReadonly, t.createdBy, "
            + "t.approvedBy, t.publishedAt, t.createdAt, t.updatedAt";
    private static final String DATASOURCE_COLS =
            "t.id, t.tenantId, t.templateId, t.templateVersionId, t.sourceKey, t.createdAt, "
            + "t.sourceKind, t.pluginKey, t.entityType, t.namedQueryId, t.queryVersion, "
            + "t.schemaHash, t.cardinality, t.joinType, t.joinPath, t.fieldAliases, "
            + "t.fieldSchema, t.defaultSort, t.maxRows, t.timeoutMs, t.isRequired, t.onMissing, "
            + "t.status, t.validationErrors, t.provenancePolicy, t.isSystemReadonly, "
            + "t.rowVersion, t.createdBy, t.updatedAt";
    private static final String OUTPUT_COLS =
            "t.id, t.tenantId, t.branchId, t.sourcePluginKey, t.sourceEntityType, "
            + "t.sourceRecordId, t.sourceDocCode, t.sourceStatus, t.sourceFingerprintSha256, "
            + "t.templateId, t.templateVersionId, t.templateVersionNumber, t.formId, "
            + "t.formVersion, t.runtimeParamsData, t.outputFormat, t.actionMode, "
            + "t.watermarkApplied, t.copyNumber, t.isOfficialOriginal, t.pageCount, "
            + "t.fileSizeBytes, t.sha256Hash, t.storageKey, t.qrVerifyTokenHash, "
            + "t.reprintOverrideId, t.executionPlanHash, t.provenanceManifest, "
            + "t.createdBy, t.createdAt";
    private static final String REVOCATION_COLS =
            "t.id, t.tenantId, t.snapshotId, t.reason, t.revokedBy, t.revokedAt, t.createdAt";
    private static final String PRINT_COUNTER_COLS =
            "t.id, t.tenantId, t.entityType, t.recordId, t.templateCode, t.createdAt, "
            + "t.printCount, t.lastPrintedBy, t.lastPrintedAt";
    private static final String REPRINT_COLS =
            "t.id, t.tenantId, t.entityType, t.recordId, t.templateCode, t.reason, t.status, "
            + "t.requestedBy, t.approvedBy, t.workflowInstanceId, t.consumedSnapshotId, "
            + "t.createdAt, t.decidedAt";
    private static final String LEDGER_COLS =
            "t.id, t.tenantId, t.branchId, t.snapshotId, t.batchJobId, t.emailLogId, "
            + "t.mailChannelId, t.providerEventId, t.eventType, t.copyNumber, t.actorId, "
            + "t.ipAddress, t.userAgent, t.reason, t.metadata, t.createdAt";
    private static final String EMAIL_COLS =
            "t.id, t.tenantId, t.branchId, t.mailChannelId, t.snapshotId, t.parentEmailLogId, "
            + "t.triggerMode, t.sourceEntityType, t.sourceRecordId, t.toAddresses, "
            + "t.ccAddresses, t.bccAddresses, t.subject, t.bodyHtml, t.extraAttachments, "
            + "t.status, t.retryCount, t.providerMessageId, t.errorCode, t.errorDetail, "
            + "t.bounceType, t.bounceReason, t.deliveredAt, t.bouncedAt, t.lastProviderEventAt, "
            + "t.providerEventCount, t.idempotencyKey, t.sentBy, t.sentAt, t.createdAt";
    private static final String BATCH_COLS =
            "t.id, t.tenantId, t.branchId, t.jobType, t.entityType, t.templateCode, "
            + "t.outputFormat, t.duplexPadding, t.fileNamePattern, t.recordIds, t.totalCount, "
            + "t.processedCount, t.failedCount, t.errorItems, t.status, t.resultStorageKey, "
            + "t.resultSha256, t.resultSizeBytes, t.expiresAt, t.requestedBy, t.createdAt, "
            + "t.completedAt";
    private static final String APPROVAL_COLS =
            "t.id, t.tenantId, t.targetType, t.targetId, t.workflowInstanceId, t.action, "
            + "t.makerUserId, t.checkerUserId, t.comment, t.createdAt";
    private static final String DIFF_COLS =
            "t.id, t.tenantId, t.templateId, t.fromVersionId, t.toVersionId, t.changedFields, "
            + "t.beforeJson, t.afterJson, t.beforeBlobSha256, t.afterBlobSha256, t.actorId, "
            + "t.createdAt";
    private static final String CHANNEL_COLS =
            "t.id, t.tenantId, t.scopeLevel, t.branchId, t.createdAt, t.providerType, t.host, "
            + "t.port, t.useTls, t.username, t.passwordEnc, t.apiKeyEnc, t.webhookChannelToken, "
            + "t.webhookSecretEnc, t.webhookSecretPrevEnc, t.webhookSecretRotatedAt, "
            + "t.webhookToleranceSeconds, t.providerConfig, t.supportsBounceWebhook, "
            + "t.senderName, t.senderEmail, t.status, t.createdBy, t.approvedBy, t.updatedAt";
    private static final String BRAND_COLS =
            "t.id, t.tenantId, t.scopeLevel, t.branchId, t.assetType, t.name, t.storageKey, "
            + "t.sha256Hash, t.mimeType, t.status, t.createdBy, t.approvedBy, t.createdAt";
    private static final String POLICY_COLS =
            "t.id, t.tenantId, t.createdAt, t.sodMode, t.sodRelaxedReason, t.maskPublicVerify, "
            + "t.defaultWatermarkPolicy, t.updatedBy, t.updatedAt";
    private static final String PARAM_COLS =
            "t.id, t.tenantId, t.templateCode, t.entityType, t.scopeLevel, t.createdAt, "
            + "t.branchId, t.formId, t.pinnedFormVersion, t.systemLockedFields, t.isActive, "
            + "t.createdBy, t.updatedAt";

    // --- Cross-plugin contract view allowlisted columns (CONF 1.3 A2 / DES-DB 0.12 §7.4) ---
    private static final String EMP_PROFILE_VIEW_COLS =
            "t.id, t.employee_code, t.user_id, t.status, t.employee_type, t.full_name, "
            + "t.date_of_birth, t.gender, t.nationality, t.marital_status, t.national_id, "
            + "t.national_id_issue_date, t.national_id_issue_place, t.tax_code, "
            + "t.social_insurance_no, t.health_insurance_no, t.personal_email, t.work_email, "
            + "t.phone, t.current_address, t.permanent_address, t.emergency_contact_name, "
            + "t.emergency_contact_relationship, t.emergency_contact_phone, t.education_level, "
            + "t.school, t.major, t.graduation_year, t.exit_date, t.exit_reason, "
            + "t.createdAt, t.updatedAt";
    private static final String EMP_ASSIGNMENT_VIEW_COLS =
            "t.id, t.employee_id, t.branchId, t.department_id, t.job_title, t.manager_employee_id, "
            + "t.is_primary, t.valid_from, t.valid_to, t.status, t.updatedAt";
    private static final String FORM_RESPONSE_VIEW_COLS =
            "t.id, t.formId, t.formVersion, t.status, t.responder_email, t.submitted_by_user_id, "
            + "t.submitted_at, t.answers, t.entity_write_status, t.entity_write_error, "
            + "t.entity_write_event_id";
    private static final String FORM_FILE_VIEW_COLS =
            "t.id, t.formId, t.response_id, t.storageKey, t.original_name, t.content_type, "
            + "t.size_bytes, t.scan_status, t.createdAt";
    private static final String WORKFLOW_INSTANCE_VIEW_COLS =
            "t.id, t.definition_id, t.definition_version, t.status, t.outcome, t.trigger_type, "
            + "t.source_ref, t.initiated_by, t.createdAt, t.completedAt";
    private static final String ORG_BRANCH_VIEW_COLS =
            "t.id, t.code, t.name, t.phone, t.address, t.is_default, t.status, "
            + "t.createdAt, t.updatedAt";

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

    private DocumentTemplateTypedQueries() {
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

    public static TypedStatement build(String queryId, Map<String, ?> params, TenantContext context) {
        UUID tenantId = context != null ? context.tenantId() : null;
        return tenantId != null ? build(queryId, params, tenantId) : null;
    }

    public static TypedStatement build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- TEMPLATES (4) ---
            case "doctpl.template.list" -> pagedList(
                    DoctplTemplatesEntity.class, TEMPLATE_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.updatedAt DESC", params, 500, 500);
            case "doctpl.template.get" -> singleRow(
                    DoctplTemplatesEntity.class, TEMPLATE_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.template.insert" -> insert(
                    DoctplTemplatesEntity.class,
                    List.of(
                            new FieldSpec("templateCode", "template_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("moduleCode", "module_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("formId", "form_id", ValueKind.UUID, true, true),
                            new FieldSpec("scopeLevel", "scope_level", ValueKind.PLAIN, false, false),
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("lang", "lang", ValueKind.PLAIN, false, false),
                            new FieldSpec("designerMode", "designer_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("paperPreset", "paper_preset", ValueKind.PLAIN, false, false),
                            new FieldSpec("isSystemReadonly", "is_system_readonly", ValueKind.BOOL, true, true),
                            new FieldSpec("parentTemplateId", "parent_template_id", ValueKind.UUID, true, true),
                            new FieldSpec("activeVersionId", "active_version_id", ValueKind.UUID, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, template_code, scope_level, active_version_id, status, created_at, updated_at",
                    params, tenantId);
            case "doctpl.template.update" -> update(
                    DoctplTemplatesEntity.class,
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, true),
                            new FieldSpec("moduleCode", "module_code", ValueKind.PLAIN, true, true),
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("formId", "form_id", ValueKind.UUID, true, true),
                            new FieldSpec("scopeLevel", "scope_level", ValueKind.PLAIN, true, true),
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("lang", "lang", ValueKind.PLAIN, true, true),
                            new FieldSpec("designerMode", "designer_mode", ValueKind.PLAIN, true, true),
                            new FieldSpec("paperPreset", "paper_preset", ValueKind.PLAIN, true, true),
                            new FieldSpec("activeVersionId", "active_version_id", ValueKind.UUID, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("parentTemplateId", "parent_template_id", ValueKind.UUID, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, active_version_id, status, updated_at", params);

            // --- VERSIONS (4) ---
            case "doctpl.version.list" -> pagedList(
                    DoctplTemplateVersionsEntity.class, VERSION_COLS,
                    List.of("t.tenantId = ?", "t.templateId = ?"),
                    List.of(tenantId, requireUuid(params, "template_id")),
                    "t.versionNumber DESC", params, 500, 500);
            case "doctpl.version.get" -> singleRow(
                    DoctplTemplateVersionsEntity.class, VERSION_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.version.insert" -> insert(
                    DoctplTemplateVersionsEntity.class,
                    List.of(
                            new FieldSpec("templateId", "template_id", ValueKind.UUID, false, false),
                            new FieldSpec("versionNumber", "version_number", ValueKind.INT, false, false),
                            new FieldSpec("versionStatus", "version_status", ValueKind.PLAIN, false, false),
                            new FieldSpec("sourceFormat", "source_format", ValueKind.PLAIN, true, true),
                            new FieldSpec("sourceStorageKey", "source_storage_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("sourceSha256", "source_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("linkedOfficeDocId", "linked_office_doc_id", ValueKind.UUID, true, true),
                            new FieldSpec("linkedOfficeDocVersion", "linked_office_doc_version", ValueKind.INT, true, true),
                            new FieldSpec("visualLayout", "visual_layout", ValueKind.JSONB, true, true),
                            new FieldSpec("paperConfig", "paper_config", ValueKind.JSONB, true, true),
                            new FieldSpec("signatureConfig", "signature_config", ValueKind.JSONB, true, true),
                            new FieldSpec("watermarkPolicy", "watermark_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("emailTemplateConfig", "email_template_config", ValueKind.JSONB, true, true),
                            new FieldSpec("mergeFieldsUsed", "merge_fields_used", ValueKind.JSONB, true, true),
                            new FieldSpec("validationErrors", "validation_errors", ValueKind.JSONB, true, true),
                            new FieldSpec("blockEditableExportOnDraft", "block_editable_export_on_draft", ValueKind.BOOL, true, true),
                            new FieldSpec("trackReprintCopy", "track_reprint_copy", ValueKind.BOOL, true, true),
                            new FieldSpec("enableQrVerification", "enable_qr_verification", ValueKind.BOOL, true, true),
                            new FieldSpec("changeNote", "change_note", ValueKind.PLAIN, true, true),
                            new FieldSpec("isLockedImmutable", "is_locked_immutable", ValueKind.BOOL, true, true),
                            new FieldSpec("isSystemReadonly", "is_system_readonly", ValueKind.BOOL, true, true),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, template_id, version_number, version_status, created_at, updated_at",
                    params, tenantId);
            case "doctpl.version.update" -> update(
                    DoctplTemplateVersionsEntity.class,
                    List.of(
                            new FieldSpec("versionStatus", "version_status", ValueKind.PLAIN, true, true),
                            new FieldSpec("sourceFormat", "source_format", ValueKind.PLAIN, true, true),
                            new FieldSpec("sourceStorageKey", "source_storage_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("sourceSha256", "source_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("linkedOfficeDocId", "linked_office_doc_id", ValueKind.UUID, true, true),
                            new FieldSpec("linkedOfficeDocVersion", "linked_office_doc_version", ValueKind.INT, true, true),
                            new FieldSpec("visualLayout", "visual_layout", ValueKind.JSONB, true, true),
                            new FieldSpec("paperConfig", "paper_config", ValueKind.JSONB, true, true),
                            new FieldSpec("signatureConfig", "signature_config", ValueKind.JSONB, true, true),
                            new FieldSpec("watermarkPolicy", "watermark_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("emailTemplateConfig", "email_template_config", ValueKind.JSONB, true, true),
                            new FieldSpec("mergeFieldsUsed", "merge_fields_used", ValueKind.JSONB, true, true),
                            new FieldSpec("validationErrors", "validation_errors", ValueKind.JSONB, true, true),
                            new FieldSpec("blockEditableExportOnDraft", "block_editable_export_on_draft", ValueKind.BOOL, true, true),
                            new FieldSpec("trackReprintCopy", "track_reprint_copy", ValueKind.BOOL, true, true),
                            new FieldSpec("enableQrVerification", "enable_qr_verification", ValueKind.BOOL, true, true),
                            new FieldSpec("changeNote", "change_note", ValueKind.PLAIN, true, true),
                            new FieldSpec("isLockedImmutable", "is_locked_immutable", ValueKind.BOOL, true, true),
                            new FieldSpec("approvedBy", "approved_by", ValueKind.UUID, true, true),
                            new FieldSpec("publishedAt", "published_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, template_id, version_status, updated_at", params);

            // --- DATA SOURCES (5) ---
            case "doctpl.datasource.list" -> pagedList(
                    DoctplDataSourcesEntity.class, DATASOURCE_COLS,
                    List.of("t.tenantId = ?", "t.templateVersionId = ?"),
                    List.of(tenantId, requireUuid(params, "template_version_id")),
                    "t.sourceKey ASC", params, 500, 500);
            case "doctpl.datasource.get" -> singleRow(
                    DoctplDataSourcesEntity.class, DATASOURCE_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.datasource.insert" -> insert(
                    DoctplDataSourcesEntity.class,
                    List.of(
                            new FieldSpec("templateId", "template_id", ValueKind.UUID, false, false),
                            new FieldSpec("templateVersionId", "template_version_id", ValueKind.UUID, false, false),
                            new FieldSpec("sourceKey", "source_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("sourceKind", "source_kind", ValueKind.PLAIN, false, false),
                            new FieldSpec("pluginKey", "plugin_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("namedQueryId", "named_query_id", ValueKind.PLAIN, false, false),
                            new FieldSpec("queryVersion", "query_version", ValueKind.INT, false, false),
                            new FieldSpec("schemaHash", "schema_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("cardinality", "cardinality", ValueKind.PLAIN, false, false),
                            new FieldSpec("joinType", "join_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("joinPath", "join_path", ValueKind.JSONB, true, true),
                            new FieldSpec("fieldAliases", "field_aliases", ValueKind.JSONB, true, true),
                            new FieldSpec("fieldSchema", "field_schema", ValueKind.JSONB, true, true),
                            new FieldSpec("defaultSort", "default_sort", ValueKind.JSONB, true, true),
                            new FieldSpec("maxRows", "max_rows", ValueKind.INT, true, true),
                            new FieldSpec("timeoutMs", "timeout_ms", ValueKind.INT, true, true),
                            new FieldSpec("isRequired", "is_required", ValueKind.BOOL, true, true),
                            new FieldSpec("onMissing", "on_missing", ValueKind.PLAIN, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("validationErrors", "validation_errors", ValueKind.JSONB, true, true),
                            new FieldSpec("provenancePolicy", "provenance_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("isSystemReadonly", "is_system_readonly", ValueKind.BOOL, true, true),
                            new FieldSpec("rowVersion", "row_version", ValueKind.INT, true, true),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, source_key, status, row_version, updated_at", params, tenantId);
            case "doctpl.datasource.update" -> update(
                    DoctplDataSourcesEntity.class,
                    List.of(
                            new FieldSpec("sourceKind", "source_kind", ValueKind.PLAIN, true, true),
                            new FieldSpec("pluginKey", "plugin_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("namedQueryId", "named_query_id", ValueKind.PLAIN, true, true),
                            new FieldSpec("queryVersion", "query_version", ValueKind.INT, true, true),
                            new FieldSpec("schemaHash", "schema_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("cardinality", "cardinality", ValueKind.PLAIN, true, true),
                            new FieldSpec("joinType", "join_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("joinPath", "join_path", ValueKind.JSONB, true, true),
                            new FieldSpec("fieldAliases", "field_aliases", ValueKind.JSONB, true, true),
                            new FieldSpec("fieldSchema", "field_schema", ValueKind.JSONB, true, true),
                            new FieldSpec("defaultSort", "default_sort", ValueKind.JSONB, true, true),
                            new FieldSpec("maxRows", "max_rows", ValueKind.INT, true, true),
                            new FieldSpec("timeoutMs", "timeout_ms", ValueKind.INT, true, true),
                            new FieldSpec("isRequired", "is_required", ValueKind.BOOL, true, true),
                            new FieldSpec("onMissing", "on_missing", ValueKind.PLAIN, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("validationErrors", "validation_errors", ValueKind.JSONB, true, true),
                            new FieldSpec("provenancePolicy", "provenance_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("rowVersion", "row_version", ValueKind.INT, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, source_key, status, row_version, updated_at", params);
            case "doctpl.datasource.delete" -> TypedStatement.bulk("DELETE FROM DoctplDataSourcesEntity t WHERE t.tenantId = :tid AND t.id = :id", Map.of("tid", tenantId, "id", requireUuid(params, "id")));

            // --- OUTPUTS, REVOCATIONS, PRINT COUNTERS, REPRINTS (12) ---
            case "doctpl.output.list" -> pagedList(
                    DoctplOutputSnapshotsEntity.class, OUTPUT_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 500, 500);
            case "doctpl.output.get" -> singleRow(
                    DoctplOutputSnapshotsEntity.class, OUTPUT_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.output.insert" -> insert(
                    DoctplOutputSnapshotsEntity.class,
                    List.of(
                            new FieldSpec("id", "id", ValueKind.UUID, true, true),
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("sourcePluginKey", "source_plugin_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("sourceEntityType", "source_entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("sourceRecordId", "source_record_id", ValueKind.UUID, false, false),
                            new FieldSpec("sourceDocCode", "source_doc_code", ValueKind.PLAIN, true, true),
                            new FieldSpec("sourceStatus", "source_status", ValueKind.PLAIN, false, false),
                            new FieldSpec("sourceFingerprintSha256", "source_fingerprint_sha256", ValueKind.PLAIN, false, false),
                            new FieldSpec("templateId", "template_id", ValueKind.UUID, false, false),
                            new FieldSpec("templateVersionId", "template_version_id", ValueKind.UUID, false, false),
                            new FieldSpec("templateVersionNumber", "template_version_number", ValueKind.INT, false, false),
                            new FieldSpec("formId", "form_id", ValueKind.UUID, true, true),
                            new FieldSpec("formVersion", "form_version", ValueKind.INT, true, true),
                            new FieldSpec("runtimeParamsData", "runtime_params_data", ValueKind.JSONB, true, true),
                            new FieldSpec("outputFormat", "output_format", ValueKind.PLAIN, false, false),
                            new FieldSpec("actionMode", "action_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("watermarkApplied", "watermark_applied", ValueKind.PLAIN, false, false),
                            new FieldSpec("copyNumber", "copy_number", ValueKind.INT, false, false),
                            new FieldSpec("isOfficialOriginal", "is_official_original", ValueKind.BOOL, false, false),
                            new FieldSpec("pageCount", "page_count", ValueKind.INT, false, false),
                            new FieldSpec("fileSizeBytes", "file_size_bytes", ValueKind.LONG, false, false),
                            new FieldSpec("sha256Hash", "sha256_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("storageKey", "storage_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("qrVerifyTokenHash", "qr_verify_token_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("reprintOverrideId", "reprint_override_id", ValueKind.UUID, true, true),
                            new FieldSpec("executionPlanHash", "execution_plan_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("provenanceManifest", "provenance_manifest", ValueKind.JSONB, true, true),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, false, false)),
                    "id, sha256_hash, copy_number, created_at", params, tenantId);
            case "doctpl.revocation.list" -> pagedList(
                    DoctplOutputRevocationsEntity.class, REVOCATION_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.revokedAt DESC", params, 500, 500);
            case "doctpl.revocation.insert" -> insert(
                    DoctplOutputRevocationsEntity.class,
                    List.of(
                            new FieldSpec("snapshotId", "snapshot_id", ValueKind.UUID, false, false),
                            new FieldSpec("reason", "reason", ValueKind.PLAIN, false, false),
                            new FieldSpec("revokedBy", "revoked_by", ValueKind.UUID, false, false),
                            new FieldSpec("revokedAt", "revoked_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, snapshot_id, revoked_at", params, tenantId);
            case "doctpl.printcounter.get" -> singleRow(
                    DoctplPrintCountersEntity.class, PRINT_COUNTER_COLS,
                    List.of("t.tenantId = ?", "t.entityType = ?", "t.recordId = ?", "t.templateCode = ?"),
                    List.of(tenantId, requireParam(params, "entity_type"),
                            requireUuid(params, "record_id"), requireParam(params, "template_code")));
            case "doctpl.printcounter.insert" -> insert(
                    DoctplPrintCountersEntity.class,
                    List.of(
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("recordId", "record_id", ValueKind.UUID, false, false),
                            new FieldSpec("templateCode", "template_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("printCount", "print_count", ValueKind.INT, false, false),
                            new FieldSpec("lastPrintedBy", "last_printed_by", ValueKind.UUID, true, true),
                            new FieldSpec("lastPrintedAt", "last_printed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    "id, print_count", params, tenantId);
            case "doctpl.printcounter.update" -> update(
                    DoctplPrintCountersEntity.class,
                    List.of(
                            new FieldSpec("printCount", "print_count", ValueKind.INT, false, false),
                            new FieldSpec("lastPrintedBy", "last_printed_by", ValueKind.UUID, true, true),
                            new FieldSpec("lastPrintedAt", "last_printed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, print_count", params);
            case "doctpl.reprint.list" -> pagedList(
                    DoctplReprintOverridesEntity.class, REPRINT_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 500, 500);
            case "doctpl.reprint.get" -> singleRow(
                    DoctplReprintOverridesEntity.class, REPRINT_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.reprint.insert" -> insert(
                    DoctplReprintOverridesEntity.class,
                    List.of(
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("recordId", "record_id", ValueKind.UUID, false, false),
                            new FieldSpec("templateCode", "template_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("reason", "reason", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("requestedBy", "requested_by", ValueKind.UUID, false, false),
                            new FieldSpec("workflowInstanceId", "workflow_instance_id", ValueKind.UUID, true, true)),
                    "id, entity_type, record_id, status, created_at", params, tenantId);
            case "doctpl.reprint.update" -> update(
                    DoctplReprintOverridesEntity.class,
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("approvedBy", "approved_by", ValueKind.UUID, true, true),
                            new FieldSpec("consumedSnapshotId", "consumed_snapshot_id", ValueKind.UUID, true, true),
                            new FieldSpec("workflowInstanceId", "workflow_instance_id", ValueKind.UUID, true, true),
                            new FieldSpec("decidedAt", "decided_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, decided_at", params);

            // --- LEDGER, EMAIL, BATCH, APPROVAL, DIFF (14) ---
            case "doctpl.ledger.list" -> pagedList(
                    DoctplDistributionLedgerEntity.class, LEDGER_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 500, 500);
            case "doctpl.ledger.insert" -> insert(
                    DoctplDistributionLedgerEntity.class,
                    List.of(
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("snapshotId", "snapshot_id", ValueKind.UUID, true, true),
                            new FieldSpec("batchJobId", "batch_job_id", ValueKind.UUID, true, true),
                            new FieldSpec("emailLogId", "email_log_id", ValueKind.UUID, true, true),
                            new FieldSpec("mailChannelId", "mail_channel_id", ValueKind.UUID, true, true),
                            new FieldSpec("providerEventId", "provider_event_id", ValueKind.PLAIN, true, true),
                            new FieldSpec("eventType", "event_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("copyNumber", "copy_number", ValueKind.INT, true, true),
                            new FieldSpec("actorId", "actor_id", ValueKind.UUID, true, true),
                            new FieldSpec("ipAddress", "ip_address", ValueKind.PLAIN, true, true),
                            new FieldSpec("userAgent", "user_agent", ValueKind.PLAIN, true, true),
                            new FieldSpec("reason", "reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("metadata", "metadata", ValueKind.JSONB, true, true)),
                    "id, event_type, created_at", params, tenantId);
            case "doctpl.email.list" -> pagedList(
                    DoctplEmailLogsEntity.class, EMAIL_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 500, 500);
            case "doctpl.email.get" -> singleRow(
                    DoctplEmailLogsEntity.class, EMAIL_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.email.insert" -> insert(
                    DoctplEmailLogsEntity.class,
                    List.of(
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("mailChannelId", "mail_channel_id", ValueKind.UUID, true, true),
                            new FieldSpec("snapshotId", "snapshot_id", ValueKind.UUID, false, false),
                            new FieldSpec("parentEmailLogId", "parent_email_log_id", ValueKind.UUID, true, true),
                            new FieldSpec("triggerMode", "trigger_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("sourceEntityType", "source_entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("sourceRecordId", "source_record_id", ValueKind.UUID, false, false),
                            new FieldSpec("toAddresses", "to_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("ccAddresses", "cc_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("bccAddresses", "bcc_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("subject", "subject", ValueKind.PLAIN, false, false),
                            new FieldSpec("bodyHtml", "body_html", ValueKind.PLAIN, false, false),
                            new FieldSpec("extraAttachments", "extra_attachments", ValueKind.JSONB, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("retryCount", "retry_count", ValueKind.INT, true, true),
                            new FieldSpec("idempotencyKey", "idempotency_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("sentBy", "sent_by", ValueKind.UUID, false, false)),
                    "id, status, created_at", params, tenantId);
            case "doctpl.email.update" -> update(
                    DoctplEmailLogsEntity.class,
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("retryCount", "retry_count", ValueKind.INT, true, true),
                            new FieldSpec("providerMessageId", "provider_message_id", ValueKind.PLAIN, true, true),
                            new FieldSpec("errorCode", "error_code", ValueKind.PLAIN, true, true),
                            new FieldSpec("errorDetail", "error_detail", ValueKind.PLAIN, true, true),
                            new FieldSpec("bounceType", "bounce_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("bounceReason", "bounce_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("deliveredAt", "delivered_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("bouncedAt", "bounced_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("sentAt", "sent_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("toAddresses", "to_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("ccAddresses", "cc_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("bccAddresses", "bcc_addresses", ValueKind.JSONB, true, true),
                            new FieldSpec("subject", "subject", ValueKind.PLAIN, true, true),
                            new FieldSpec("bodyHtml", "body_html", ValueKind.PLAIN, true, true)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, sent_at", params);
            case "doctpl.batch.list" -> pagedList(
                    DoctplBatchJobsEntity.class, BATCH_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 500, 500);
            case "doctpl.batch.get" -> singleRow(
                    DoctplBatchJobsEntity.class, BATCH_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.batch.insert" -> insert(
                    DoctplBatchJobsEntity.class,
                    List.of(
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("jobType", "job_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("templateCode", "template_code", ValueKind.PLAIN, true, true),
                            new FieldSpec("outputFormat", "output_format", ValueKind.PLAIN, false, false),
                            new FieldSpec("duplexPadding", "duplex_padding", ValueKind.BOOL, true, true),
                            new FieldSpec("fileNamePattern", "file_name_pattern", ValueKind.PLAIN, true, true),
                            new FieldSpec("recordIds", "record_ids", ValueKind.JSONB, true, true),
                            new FieldSpec("totalCount", "total_count", ValueKind.INT, false, false),
                            new FieldSpec("processedCount", "processed_count", ValueKind.INT, false, false),
                            new FieldSpec("failedCount", "failed_count", ValueKind.INT, false, false),
                            new FieldSpec("errorItems", "error_items", ValueKind.JSONB, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("resultStorageKey", "result_storage_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("resultSha256", "result_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("resultSizeBytes", "result_size_bytes", ValueKind.LONG, true, true),
                            new FieldSpec("expiresAt", "expires_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("requestedBy", "requested_by", ValueKind.UUID, false, false)),
                    "id, status, total_count, created_at", params, tenantId);
            case "doctpl.batch.update" -> update(
                    DoctplBatchJobsEntity.class,
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("processedCount", "processed_count", ValueKind.INT, true, true),
                            new FieldSpec("failedCount", "failed_count", ValueKind.INT, true, true),
                            new FieldSpec("errorItems", "error_items", ValueKind.JSONB, true, true),
                            new FieldSpec("resultStorageKey", "result_storage_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("resultSha256", "result_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("resultSizeBytes", "result_size_bytes", ValueKind.LONG, true, true),
                            new FieldSpec("expiresAt", "expires_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("completedAt", "completed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, processed_count, failed_count", params);
            case "doctpl.approval.list" -> pagedList(
                    DoctplApprovalLogsEntity.class, APPROVAL_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 500, 500);
            case "doctpl.approval.insert" -> insert(
                    DoctplApprovalLogsEntity.class,
                    List.of(
                            new FieldSpec("targetType", "target_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("targetId", "target_id", ValueKind.UUID, false, false),
                            new FieldSpec("workflowInstanceId", "workflow_instance_id", ValueKind.UUID, true, true),
                            new FieldSpec("action", "action", ValueKind.PLAIN, false, false),
                            new FieldSpec("makerUserId", "maker_user_id", ValueKind.UUID, false, false),
                            new FieldSpec("checkerUserId", "checker_user_id", ValueKind.UUID, true, true),
                            new FieldSpec("comment", "comment", ValueKind.PLAIN, true, true)),
                    "id, action, created_at", params, tenantId);
            case "doctpl.diff.list" -> pagedList(
                    DoctplTemplateDiffsEntity.class, DIFF_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 500, 500);
            case "doctpl.diff.insert" -> insert(
                    DoctplTemplateDiffsEntity.class,
                    List.of(
                            new FieldSpec("templateId", "template_id", ValueKind.UUID, false, false),
                            new FieldSpec("fromVersionId", "from_version_id", ValueKind.UUID, true, true),
                            new FieldSpec("toVersionId", "to_version_id", ValueKind.UUID, false, false),
                            new FieldSpec("changedFields", "changed_fields", ValueKind.JSONB, true, true),
                            new FieldSpec("beforeJson", "before_json", ValueKind.JSONB, true, true),
                            new FieldSpec("afterJson", "after_json", ValueKind.JSONB, true, true),
                            new FieldSpec("beforeBlobSha256", "before_blob_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("afterBlobSha256", "after_blob_sha256", ValueKind.PLAIN, true, true),
                            new FieldSpec("actorId", "actor_id", ValueKind.UUID, false, false)),
                    "id, created_at", params, tenantId);

            // --- SETTINGS: CHANNELS, BRAND ASSETS, POLICY, PARAMS (12) ---
            case "doctpl.channel.list" -> pagedList(
                    DoctplMailChannelsEntity.class, CHANNEL_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.updatedAt DESC", params, 500, 500);
            case "doctpl.channel.get" -> singleRow(
                    DoctplMailChannelsEntity.class, CHANNEL_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "doctpl.channel.insert" -> insert(
                    DoctplMailChannelsEntity.class,
                    List.of(
                            new FieldSpec("scopeLevel", "scope_level", ValueKind.PLAIN, false, false),
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("providerType", "provider_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("host", "host", ValueKind.PLAIN, true, true),
                            new FieldSpec("port", "port", ValueKind.INT, true, true),
                            new FieldSpec("useTls", "use_tls", ValueKind.BOOL, true, true),
                            new FieldSpec("username", "username", ValueKind.PLAIN, true, true),
                            new FieldSpec("passwordEnc", "password_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("apiKeyEnc", "api_key_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhookChannelToken", "webhook_channel_token", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhookSecretEnc", "webhook_secret_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhookToleranceSeconds", "webhook_tolerance_seconds", ValueKind.INT, true, true),
                            new FieldSpec("providerConfig", "provider_config", ValueKind.JSONB, true, true),
                            new FieldSpec("supportsBounceWebhook", "supports_bounce_webhook", ValueKind.BOOL, true, true),
                            new FieldSpec("senderName", "sender_name", ValueKind.PLAIN, false, false),
                            new FieldSpec("senderEmail", "sender_email", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, false, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, provider_type, status, created_at", params, tenantId);
            case "doctpl.channel.update" -> update(
                    DoctplMailChannelsEntity.class,
                    List.of(
                            new FieldSpec("host", "host", ValueKind.PLAIN, true, true),
                            new FieldSpec("port", "port", ValueKind.INT, true, true),
                            new FieldSpec("useTls", "use_tls", ValueKind.BOOL, true, true),
                            new FieldSpec("username", "username", ValueKind.PLAIN, true, true),
                            new FieldSpec("passwordEnc", "password_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("apiKeyEnc", "api_key_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhookSecretEnc", "webhook_secret_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhookSecretPrevEnc", "webhook_secret_prev_enc", ValueKind.PLAIN, true, true),
                            new FieldSpec("webhookToleranceSeconds", "webhook_tolerance_seconds", ValueKind.INT, true, true),
                            new FieldSpec("providerConfig", "provider_config", ValueKind.JSONB, true, true),
                            new FieldSpec("supportsBounceWebhook", "supports_bounce_webhook", ValueKind.BOOL, true, true),
                            new FieldSpec("senderName", "sender_name", ValueKind.PLAIN, true, true),
                            new FieldSpec("senderEmail", "sender_email", ValueKind.PLAIN, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, true),
                            new FieldSpec("approvedBy", "approved_by", ValueKind.UUID, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, provider_type, status, updated_at", params);
            case "doctpl.brand.list" -> pagedList(
                    DoctplBrandAssetsEntity.class, BRAND_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 500, 500);
            case "doctpl.brand.insert" -> insert(
                    DoctplBrandAssetsEntity.class,
                    List.of(
                            new FieldSpec("scopeLevel", "scope_level", ValueKind.PLAIN, false, false),
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("assetType", "asset_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("storageKey", "storage_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("sha256Hash", "sha256_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("mimeType", "mime_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, false, false)),
                    "id, asset_type, created_at", params, tenantId);
            case "doctpl.policy.list" -> pagedList(
                    DoctplTenantPoliciesEntity.class, POLICY_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.updatedAt DESC", params, 1, 1);
            case "doctpl.policy.insert" -> insert(
                    DoctplTenantPoliciesEntity.class,
                    List.of(
                            new FieldSpec("sodMode", "sod_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("sodRelaxedReason", "sod_relaxed_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("maskPublicVerify", "mask_public_verify", ValueKind.BOOL, false, false),
                            new FieldSpec("defaultWatermarkPolicy", "default_watermark_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("updatedBy", "updated_by", ValueKind.UUID, false, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, sod_mode, updated_at", params, tenantId);
            case "doctpl.policy.update" -> update(
                    DoctplTenantPoliciesEntity.class,
                    List.of(
                            new FieldSpec("sodMode", "sod_mode", ValueKind.PLAIN, true, true),
                            new FieldSpec("sodRelaxedReason", "sod_relaxed_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("maskPublicVerify", "mask_public_verify", ValueKind.BOOL, true, true),
                            new FieldSpec("defaultWatermarkPolicy", "default_watermark_policy", ValueKind.JSONB, true, true),
                            new FieldSpec("updatedBy", "updated_by", ValueKind.UUID, false, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, sod_mode, updated_at", params);
            case "doctpl.param.list" -> pagedList(
                    DoctplRuntimeParamBindingsEntity.class, PARAM_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.updatedAt DESC", params, 500, 500);
            case "doctpl.param.insert" -> insert(
                    DoctplRuntimeParamBindingsEntity.class,
                    List.of(
                            new FieldSpec("templateCode", "template_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("scopeLevel", "scope_level", ValueKind.PLAIN, false, false),
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("formId", "form_id", ValueKind.UUID, false, false),
                            new FieldSpec("pinnedFormVersion", "pinned_form_version", ValueKind.INT, true, true),
                            new FieldSpec("systemLockedFields", "system_locked_fields", ValueKind.JSONB, true, true),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, false, false),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, false, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, template_code, form_id, updated_at", params, tenantId);
            case "doctpl.param.update" -> update(
                    DoctplRuntimeParamBindingsEntity.class,
                    List.of(
                            new FieldSpec("formId", "form_id", ValueKind.UUID, true, true),
                            new FieldSpec("pinnedFormVersion", "pinned_form_version", ValueKind.INT, true, true),
                            new FieldSpec("systemLockedFields", "system_locked_fields", ValueKind.JSONB, true, true),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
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

    private static TypedStatement employeeProfileGet(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_profile_v";
        return singleViewRow(view, EMP_PROFILE_VIEW_COLS,
                List.of("t.id = ?"), List.of(requireUuid(params, "id")));
    }

    private static TypedStatement employeeProfileList(Map<String, ?> params, UUID tenantId) {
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

    private static TypedStatement employeeAssignmentList(Map<String, ?> params, UUID tenantId) {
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

    private static TypedStatement formResponseGet(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "form") + ".api_form_response_v";
        return singleViewRow(view, FORM_RESPONSE_VIEW_COLS,
                List.of("t.id = ?"), List.of(requireUuid(params, "id")));
    }

    private static TypedStatement formResponseList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "form") + ".api_form_response_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("form_id"))) {
            where.add("t.formId = ?");
            args.add(toUuid(params.get("form_id")));
        }
        return pagedViewList(view, FORM_RESPONSE_VIEW_COLS, where, args,
                "t.submitted_at DESC", params, 200, 500);
    }

    private static TypedStatement formFileGet(Map<String, ?> params, UUID tenantId) {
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
                "t.createdAt DESC", params, 200, 500);
    }

    private static TypedStatement formFileList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "form") + ".api_form_file_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("response_id"))) {
            where.add("t.response_id = ?");
            args.add(toUuid(params.get("response_id")));
        }
        if (hasText(params.get("form_id"))) {
            where.add("t.formId = ?");
            args.add(toUuid(params.get("form_id")));
        }
        return pagedViewList(view, FORM_FILE_VIEW_COLS, where, args,
                "t.createdAt DESC", params, 200, 500);
    }

    private static TypedStatement workflowInstanceList(Map<String, ?> params, UUID tenantId) {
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
                "t.createdAt DESC", params, 200, 500);
    }

    private static TypedStatement orgBranchList(Map<String, ?> params, UUID tenantId) {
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

    // --- typed JPQL building helpers (entity names + mapped field paths only) ---

    private static TypedStatement singleRow(Class<?> entity, String cols,
                                            List<String> where, List<Object> baseArgs) {
        return readStatement(entity, where, baseArgs, null, false, Map.of(), 1, 1);
    }

    private static TypedStatement pagedList(Class<?> entity, String cols,
                                            List<String> where, List<Object> baseArgs,
                                            String orderBy, Map<String, ?> params,
                                            int defaultSize, int maxSize) {
        return readStatement(entity, where, baseArgs, orderBy, false, params, defaultSize, maxSize);
    }

    private static TypedStatement readStatement(Class<?> entity, List<String> where,
                                                List<Object> baseArgs, String orderBy,
                                                boolean descending, Map<String, ?> params,
                                                int defaultSize, int maxSize) {
        String name = entity.getSimpleName();
        Map<String, Object> bound = new LinkedHashMap<>();
        List<String> clauses = new ArrayList<>();
        for (int i = 0; i < where.size(); i++) {
            String clause = where.get(i);
            String param = "p" + (i + 1);
            clauses.add(clause.replace("?", ":" + param));
            bound.put(param, baseArgs.get(i));
        }
        String whereClause = clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
        String jpql = "SELECT t FROM " + name + " t" + whereClause;
        String countJpql = "SELECT count(t) FROM " + name + " t" + whereClause;
        if (orderBy != null && !orderBy.isBlank()) {
            jpql += " ORDER BY " + orderBy;
        }
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        return TypedStatement.readPage(jpql, bound, countJpql, bound, size, page * size);
    }

    private static TypedStatement singleViewRow(String view, String cols,
                                                List<String> where, List<Object> baseArgs) {
        String whereClause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + view + " t" + whereClause + " LIMIT 1";
        String countSql = "SELECT count(*) AS total FROM " + view + " t" + whereClause;
        return TypedStatement.viewRead(sql, List.copyOf(baseArgs), countSql, List.copyOf(baseArgs), 1, 0);
    }

    private static TypedStatement pagedViewList(String view, String cols,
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
        return TypedStatement.viewRead(sql, pageArgs, countSql, List.copyOf(baseArgs), size, offset);
    }

    private static TypedStatement insert(Class<?> entity, List<FieldSpec> specs,
                                         String returning, Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", UUID.randomUUID());
        fields.put("tenantId", tenantId);
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) { fields.put(spec.column(), null); continue; }
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            fields.put(spec.column(), convertValue(raw, spec.kind()));
        }
        return TypedStatement.insert(entity, fields);
    }

    private static TypedStatement update(Class<?> entity, List<FieldSpec> specs,
                                         List<String> where, List<Object> whereArgs,
                                         String returning, Map<String, ?> params) {
        Map<String, Object> match = new LinkedHashMap<>();
        for (int i = 0; i < where.size(); i++) {
            Matcher matcher = Pattern.compile("t\\.(\\w+)\\s*=\\s*\\?").matcher(where.get(i));
            if (!matcher.matches()) {
                throw new IllegalArgumentException("Only equality predicates are supported for typed update");
            }
            match.put(matcher.group(1), whereArgs.get(i));
        }
        Map<String, Object> fields = new LinkedHashMap<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) { fields.put(spec.column(), null); continue; }
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            fields.put(spec.column(), convertValue(raw, spec.kind()));
        }
        if (fields.isEmpty()) {
            throw new IllegalArgumentException("UPDATE has no bound values for " + entity.getSimpleName());
        }
        return TypedStatement.update(entity, match, fields);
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
