package com.vn9melody.openerp.plugins.doctpl.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vn9melody.openerp.plugins.doctpl.enums.ApprovalTargetType;
import com.vn9melody.openerp.plugins.doctpl.enums.BatchJobStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.BatchJobType;
import com.vn9melody.openerp.plugins.doctpl.enums.DocumentOutputFormat;
import com.vn9melody.openerp.plugins.doctpl.enums.EmailDeliveryStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.EmailTriggerMode;
import com.vn9melody.openerp.plugins.doctpl.enums.MailProviderType;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeCardinality;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeDataSourceStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeFieldType;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeJoinType;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeMissingPolicy;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeSensitivityLevel;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeSourceKind;
import com.vn9melody.openerp.plugins.doctpl.enums.PaperSizePreset;
import com.vn9melody.openerp.plugins.doctpl.enums.QrVerifyStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateDesignerMode;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateScopeLevel;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateVersionStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.TenantSodMode;
import com.vn9melody.openerp.plugins.doctpl.enums.WatermarkType;
import java.time.OffsetDateTime;
import java.util.List;

/** Typed request/response contracts. No free-form Map payloads cross the API. */
public final class DocumentTemplateDtos {

    private DocumentTemplateDtos() {}

    // ---------------------------------------------------------------- common

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DiagnosticDto(String code, String sourceKey, String fieldPath, String severity,
                                JsonNode params) {
        public static DiagnosticDto of(String code, String severity, String sourceKey) {
            return new DiagnosticDto(code, sourceKey, null, severity, null);
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record FormatterDto(String code, String labelKey, JsonNode paramsSchema) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DeletedDto(boolean deleted) {}

    // -------------------------------------------------------------- template

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TemplateSummaryDto(
            java.util.UUID templateId, String templateCode, String name, String moduleCode,
            String entityType, java.util.UUID formId, TemplateScopeLevel scopeLevel,
            java.util.UUID branchId, String branchName, String lang,
            TemplateDesignerMode designerMode, PaperSizePreset paperPreset,
            java.util.UUID activeVersionId, Integer activeVersionNumber,
            TemplateVersionStatus versionStatus, String sourceFormat, boolean systemReadonly,
            String status, OffsetDateTime updatedAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TemplateVersionDto(
            java.util.UUID versionId, java.util.UUID templateId, int versionNumber,
            TemplateVersionStatus versionStatus, String sourceFormat, String sourceSha256,
            java.util.UUID linkedOfficeDocId, Integer linkedOfficeDocVersion,
            JsonNode visualLayout, JsonNode paperConfig, JsonNode signatureConfig,
            JsonNode watermarkPolicy, JsonNode emailTemplateConfig, JsonNode mergeFieldsUsed,
            JsonNode validationErrors, OffsetDateTime publishedAt, OffsetDateTime updatedAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TemplateDetailDto(
            TemplateSummaryDto summary, List<TemplateVersionDto> versions,
            List<TemplateVersionDto> overrides, String resolvedFrom, List<String> capabilities) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateTemplateRequest(
            String templateCode, String name, String moduleCode, String entityType,
            java.util.UUID formId, TemplateScopeLevel scopeLevel, java.util.UUID branchId,
            String lang, TemplateDesignerMode designerMode, PaperSizePreset paperPreset) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CloneOverrideRequest(TemplateScopeLevel targetScope, java.util.UUID branchId,
                                       String lang, String name) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateVersionRequest(java.util.UUID basedOnVersionId, String changeNote) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UpdateTemplateRequest(String name, String lang, TemplateDesignerMode designerMode,
                                        PaperSizePreset paperPreset, java.util.UUID formId) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UpdateVersionRequest(
            JsonNode visualLayout, JsonNode paperConfig, JsonNode signatureConfig,
            JsonNode watermarkPolicy, JsonNode emailTemplateConfig, JsonNode validationErrors,
            String changeNote) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TemplateUploadResultDto(
            boolean changed, String sourceSha256, List<DiagnosticDto> validationErrors,
            java.util.UUID officeDocId, Integer officeDocVersion, String sourceFormat) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record OfficeDelegationSessionDto(
            java.util.UUID officeDocId, Integer officeDocVersion, String editorRoute,
            String delegationMode, String adapterStatus, List<String> warnings) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record OfficeSessionRequest(java.util.UUID officeDocId, Integer expectedVersion,
                                       Boolean forceRecreate) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SyncFromOfficeRequest(java.util.UUID officeDocId, Integer expectedOfficeVersion) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ArchiveRequest(String reason) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DownloadUrlRequest(String reason) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ResolvedTemplateDto(
            java.util.UUID templateId, String templateCode, TemplateScopeLevel resolvedFrom,
            java.util.UUID versionId, int versionNumber, String lang, JsonNode paperConfig,
            JsonNode visualLayout, String sourceFormat, List<String> fallbackChain) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TemplateValidationDto(
            boolean valid, List<String> unresolvedTags, List<String> unusedFields,
            List<DiagnosticDto> sourceDiagnostics, OffsetDateTime validatedAt, String schemaHash) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PreviewRequest(String entityType, java.util.UUID recordId, JsonNode sampleOverride,
                                 JsonNode runtimeParams, String format) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PreviewResultDto(String previewToken, String format, int pageCount,
                                   List<DiagnosticDto> diagnostics, JsonNode provenance,
                                   OffsetDateTime expiresAt, String html) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MergeFieldTreeDto(List<MergeFieldGroupDto> sources, List<FormatterDto> formatters,
                                    List<DiagnosticDto> diagnostics) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MergeFieldGroupDto(
            String sourceKey, MergeSourceKind sourceKind, String pluginKey, String entityType,
            String namedQueryId, int queryVersion, String schemaHash, MergeCardinality cardinality,
            MergeDataSourceStatus status, List<MergeFieldDescriptorDto> fields) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MergeFieldDescriptorDto(
            String fieldId, String sourceKey, String alias, String fieldPath, MergeFieldType fieldType,
            MergeCardinality cardinality, boolean nullable, MergeSensitivityLevel sensitivity,
            String permission, String formatter, JsonNode formatterParamsSchema, boolean deprecated) {}

    // ------------------------------------------------------------- data source

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DataSourceCatalogItemDto(
            String pluginKey, String entityType, String displayName, String namedQueryId,
            int queryVersion, String schemaHash, MergeCardinality cardinalityHint,
            MergeSourceKind sourceKind, List<String> requiredPermissions, boolean available,
            String unavailableReason, List<MergeFieldDescriptorDto> fields) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record JoinPathStepDto(String from, String to) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SortSpecDto(String field, String direction) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ProvenancePolicyDto(boolean includeRecordIds, boolean includeRowCounts,
                                      List<String> fingerprintFields) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MergeDataSourceDescriptorDto(
            java.util.UUID id, java.util.UUID templateVersionId, String sourceKey,
            MergeSourceKind sourceKind, String pluginKey, String entityType, String namedQueryId,
            int queryVersion, String schemaHash, MergeCardinality cardinality, MergeJoinType joinType,
            List<JoinPathStepDto> joinPath, java.util.Map<String, String> fieldAliases,
            List<MergeFieldDescriptorDto> fieldSchema, List<SortSpecDto> defaultSort,
            int maxRows, int timeoutMs, boolean required, MergeMissingPolicy onMissing,
            MergeDataSourceStatus status, List<DiagnosticDto> validationErrors,
            ProvenancePolicyDto provenancePolicy, int rowVersion, OffsetDateTime updatedAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DataSourceBindingDto(
            String sourceKey, MergeSourceKind sourceKind, String pluginKey, String entityType,
            String namedQueryId, int queryVersion, String schemaHash, MergeCardinality cardinality,
            MergeJoinType joinType, List<JoinPathStepDto> joinPath,
            java.util.Map<String, String> fieldAliases, List<MergeFieldDescriptorDto> fieldSchema,
            List<SortSpecDto> defaultSort, int maxRows, int timeoutMs, boolean required,
            MergeMissingPolicy onMissing, ProvenancePolicyDto provenancePolicy, int rowVersion) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DataSourcePlanStepDto(
            String sourceKey, MergeSourceKind sourceKind, String pluginKey, String namedQueryId,
            int queryVersion, String schemaHash, MergeCardinality cardinality, MergeJoinType joinType,
            List<JoinPathStepDto> joinPath, List<SortSpecDto> defaultSort, int maxRows, int timeoutMs,
            MergeMissingPolicy onMissing, java.util.Map<String, String> params) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DataSourceExecutionPlanDto(
            java.util.UUID planId, java.util.UUID templateVersionId, OffsetDateTime asOf,
            String queryManifestVersion, List<DataSourcePlanStepDto> sources, int totalRowBudget,
            String planHash, List<DiagnosticDto> diagnostics, boolean valid) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DataSourcePreviewRequest(String sourceKey, java.util.UUID recordId,
                                           JsonNode sampleOverride, JsonNode runtimeParams) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DataSourcePreviewDto(
            String sourceKey, List<MergeFieldDescriptorDto> fields, int rowCount,
            List<JsonNode> sampleRows, JsonNode provenance, List<DiagnosticDto> diagnostics) {}

    // --------------------------------------------------------------- output

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RenderDocumentRequest(
            String entityType, java.util.UUID recordId, java.util.UUID branchId,
            java.util.UUID templateId, String templateCode, String lang, DocumentOutputFormat format,
            String actionMode, JsonNode runtimeParams, String idempotencyKey) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record OutputSnapshotDto(
            java.util.UUID snapshotId, String sourceDocCode, String sourceEntityType,
            java.util.UUID sourceRecordId, java.util.UUID templateId, String templateCode,
            int templateVersionNumber, DocumentOutputFormat outputFormat, String actionMode,
            WatermarkType watermarkApplied, int copyNumber, boolean officialOriginal, int pageCount,
            String sha256Hash, String signedDownloadUrl, JsonNode provenanceManifest,
            OffsetDateTime createdAt, String createdByName) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SignedUrlDto(String url, OffsetDateTime expiresAt, long expiresInSeconds,
                               String sha256Hash) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record QrVerifyResultDto(QrVerifyStatus status, String documentCode,
                                    String sourceStatus, OffsetDateTime issuedAt,
                                    OffsetDateTime verifiedAt, JsonNode maskedFields,
                                    List<String> warnings) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record OutputRevocationDto(java.util.UUID id, java.util.UUID snapshotId, String reason,
                                      OffsetDateTime revokedAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReprintOverrideRequest(String entityType, java.util.UUID recordId,
                                         String templateCode, String reason) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReprintOverrideDto(java.util.UUID id, String entityType, java.util.UUID recordId,
                                     String templateCode, String status, String reason,
                                     OffsetDateTime createdAt) {}

    // ---------------------------------------------------------------- email

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EmailPreviewRequest(String entityType, java.util.UUID recordId,
                                      java.util.UUID templateId, String lang, JsonNode runtimeParams) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EmailDraftPreviewDto(String subject, String bodyHtml,
                                       List<String> attachments, List<String> warnings) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SendEmailRequest(
            String entityType, java.util.UUID recordId, java.util.UUID templateId,
            java.util.UUID snapshotId, List<String> to, List<String> cc, List<String> bcc,
            String subject, String bodyHtml, List<String> extraAttachmentKeys,
            String idempotencyKey, JsonNode runtimeParams) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EmailLogDto(
            java.util.UUID emailLogId, java.util.UUID snapshotId, String triggerMode,
            String sourceEntityType, java.util.UUID sourceRecordId, List<String> toAddresses,
            List<String> ccAddresses, String subject, String bodyHtml, EmailDeliveryStatus status,
            int retryCount, String providerMessageId, String errorCode, String errorDetail,
            String bounceType, String bounceReason, OffsetDateTime sentAt, OffsetDateTime deliveredAt,
            OffsetDateTime createdAt) {}

    // ---------------------------------------------------------------- batch

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateBatchJobRequest(
            BatchJobType jobType, String entityType, String templateCode,
            DocumentOutputFormat outputFormat, boolean duplexPadding, String fileNamePattern,
            List<java.util.UUID> recordIds, JsonNode runtimeParams, String idempotencyKey) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BatchJobDto(
            java.util.UUID jobId, BatchJobType jobType, String entityType, String templateCode,
            String outputFormat, int totalCount, int processedCount, int failedCount,
            BatchJobStatus status, boolean duplexPadding, JsonNode errorItems,
            String signedDownloadUrl, OffsetDateTime expiresAt, OffsetDateTime createdAt) {}

    // ------------------------------------------------------------- approvals

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ApprovalSubmitRequest(String comment) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ApprovalDecisionRequest(String decision, String comment) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ApprovalActionDto(
            ApprovalTargetType targetType, java.util.UUID targetId, String action,
            java.util.UUID makerUserId, java.util.UUID checkerUserId,
            java.util.UUID workflowInstanceId, OffsetDateTime decidedAt) {}

    // ----------------------------------------------------------------- audit

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AuditLineageItemDto(
            String eventType, OffsetDateTime occurredAt, String actor, java.util.UUID snapshotId,
            String sha256Hash, JsonNode metadata) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TemplateDiffDto(
            int fromVersion, int toVersion, List<String> changedFields, String beforeSha256,
            String afterSha256, JsonNode beforeJson, JsonNode afterJson) {}

    // -------------------------------------------------------------- settings

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MailChannelRequest(
            TemplateScopeLevel scopeLevel, java.util.UUID branchId, MailProviderType providerType,
            String host, Integer port, Boolean useTls, String username, String password,
            String apiKey, String webhookSecret, String senderName, String senderEmail) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MailChannelDto(
            java.util.UUID id, TemplateScopeLevel scopeLevel, java.util.UUID branchId,
            MailProviderType providerType, String webhookUrl, boolean supportsBounceWebhook,
            boolean hasSecret, String senderName, String senderEmail, String status,
            OffsetDateTime updatedAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TenantPolicyDto(TenantSodMode sodMode, int activeApproverCount,
                                  boolean canRelaxSod, String sodRelaxedReason,
                                  boolean maskPublicVerify, OffsetDateTime updatedAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UpdateTenantPolicyRequest(TenantSodMode sodMode, String reason,
                                            Boolean maskPublicVerify) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BrandAssetDto(java.util.UUID id, TemplateScopeLevel scopeLevel,
                                java.util.UUID branchId, String assetType, String name,
                                String sha256Hash, String mimeType, String status,
                                String signedUrl, OffsetDateTime createdAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RuntimeParamBindingRequest(
            String templateCode, String entityType, TemplateScopeLevel scopeLevel,
            java.util.UUID branchId, java.util.UUID formId, Integer pinnedFormVersion,
            JsonNode systemLockedFields, Boolean active) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RuntimeParamBindingDto(
            java.util.UUID id, String templateCode, String entityType, TemplateScopeLevel scopeLevel,
            java.util.UUID branchId, java.util.UUID formId, Integer pinnedFormVersion,
            JsonNode systemLockedFields, boolean active, OffsetDateTime updatedAt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SourceValuesDto(java.util.Map<String, JsonNode> sources, JsonNode provenance,
                                  List<DiagnosticDto> diagnostics) {}
}
