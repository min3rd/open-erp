package com.vn9melody.openerp.plugins.doctpl.dto;

import com.fasterxml.jackson.databind.JsonNode;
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

    public record DiagnosticDto(String code, String sourceKey, String fieldPath, String severity,
                                JsonNode params) {
        public static DiagnosticDto of(String code, String severity, String sourceKey) {
            return new DiagnosticDto(code, sourceKey, null, severity, null);
        }
    }

    public record FormatterDto(String code, String labelKey, JsonNode paramsSchema) {}

    public record DeletedDto(boolean deleted) {}

    // -------------------------------------------------------------- template

    public record TemplateSummaryDto(
            java.util.UUID templateId, String templateCode, String name, String moduleCode,
            String entityType, java.util.UUID formId, TemplateScopeLevel scopeLevel,
            java.util.UUID branchId, String branchName, String lang,
            TemplateDesignerMode designerMode, PaperSizePreset paperPreset,
            java.util.UUID activeVersionId, Integer activeVersionNumber,
            TemplateVersionStatus versionStatus, String sourceFormat, boolean systemReadonly,
            String status, OffsetDateTime updatedAt) {}

    public record TemplateVersionDto(
            java.util.UUID versionId, java.util.UUID templateId, int versionNumber,
            TemplateVersionStatus versionStatus, String sourceFormat, String sourceSha256,
            java.util.UUID linkedOfficeDocId, Integer linkedOfficeDocVersion,
            JsonNode visualLayout, JsonNode paperConfig, JsonNode signatureConfig,
            JsonNode watermarkPolicy, JsonNode emailTemplateConfig, JsonNode mergeFieldsUsed,
            JsonNode validationErrors, OffsetDateTime publishedAt, OffsetDateTime updatedAt) {}

    public record TemplateDetailDto(
            TemplateSummaryDto summary, List<TemplateVersionDto> versions,
            List<TemplateVersionDto> overrides, String resolvedFrom, List<String> capabilities) {}

    public record CreateTemplateRequest(
            String templateCode, String name, String moduleCode, String entityType,
            java.util.UUID formId, TemplateScopeLevel scopeLevel, java.util.UUID branchId,
            String lang, TemplateDesignerMode designerMode, PaperSizePreset paperPreset) {}

    public record CloneOverrideRequest(TemplateScopeLevel targetScope, java.util.UUID branchId,
                                       String lang, String name) {}

    public record CreateVersionRequest(java.util.UUID basedOnVersionId, String changeNote) {}

    public record UpdateTemplateRequest(String name, String lang, TemplateDesignerMode designerMode,
                                        PaperSizePreset paperPreset, java.util.UUID formId) {}

    public record UpdateVersionRequest(
            JsonNode visualLayout, JsonNode paperConfig, JsonNode signatureConfig,
            JsonNode watermarkPolicy, JsonNode emailTemplateConfig, JsonNode validationErrors,
            String changeNote) {}

    public record TemplateUploadResultDto(
            boolean changed, String sourceSha256, List<DiagnosticDto> validationErrors,
            java.util.UUID officeDocId, Integer officeDocVersion, String sourceFormat) {}

    public record OfficeDelegationSessionDto(
            java.util.UUID officeDocId, Integer officeDocVersion, String editorRoute,
            String delegationMode, String adapterStatus, List<String> warnings) {}

    public record OfficeSessionRequest(java.util.UUID officeDocId, Integer expectedVersion,
                                       Boolean forceRecreate) {}

    public record SyncFromOfficeRequest(java.util.UUID officeDocId, Integer expectedOfficeVersion) {}

    public record ArchiveRequest(String reason) {}

    public record DownloadUrlRequest(String reason) {}

    public record ResolvedTemplateDto(
            java.util.UUID templateId, String templateCode, TemplateScopeLevel resolvedFrom,
            java.util.UUID versionId, int versionNumber, String lang, JsonNode paperConfig,
            JsonNode visualLayout, String sourceFormat, List<String> fallbackChain) {}

    public record TemplateValidationDto(
            boolean valid, List<String> unresolvedTags, List<String> unusedFields,
            List<DiagnosticDto> sourceDiagnostics, OffsetDateTime validatedAt, String schemaHash) {}

    public record PreviewRequest(String entityType, java.util.UUID recordId, JsonNode sampleOverride,
                                 JsonNode runtimeParams, String format) {}

    public record PreviewResultDto(String previewToken, String format, int pageCount,
                                   List<DiagnosticDto> diagnostics, JsonNode provenance,
                                   OffsetDateTime expiresAt, String html) {}

    public record MergeFieldTreeDto(List<MergeFieldGroupDto> sources, List<FormatterDto> formatters,
                                    List<DiagnosticDto> diagnostics) {}

    public record MergeFieldGroupDto(
            String sourceKey, MergeSourceKind sourceKind, String pluginKey, String entityType,
            String namedQueryId, int queryVersion, String schemaHash, MergeCardinality cardinality,
            MergeDataSourceStatus status, List<MergeFieldDescriptorDto> fields) {}

    public record MergeFieldDescriptorDto(
            String fieldId, String sourceKey, String alias, String fieldPath, MergeFieldType fieldType,
            MergeCardinality cardinality, boolean nullable, MergeSensitivityLevel sensitivity,
            String permission, String formatter, JsonNode formatterParamsSchema, boolean deprecated) {}

    // ------------------------------------------------------------- data source

    public record DataSourceCatalogItemDto(
            String pluginKey, String entityType, String displayName, String namedQueryId,
            int queryVersion, String schemaHash, MergeCardinality cardinalityHint,
            MergeSourceKind sourceKind, List<String> requiredPermissions, boolean available,
            String unavailableReason, List<MergeFieldDescriptorDto> fields) {}

    public record JoinPathStepDto(String from, String to) {}

    public record SortSpecDto(String field, String direction) {}

    public record ProvenancePolicyDto(boolean includeRecordIds, boolean includeRowCounts,
                                      List<String> fingerprintFields) {}

    public record MergeDataSourceDescriptorDto(
            java.util.UUID id, java.util.UUID templateVersionId, String sourceKey,
            MergeSourceKind sourceKind, String pluginKey, String entityType, String namedQueryId,
            int queryVersion, String schemaHash, MergeCardinality cardinality, MergeJoinType joinType,
            List<JoinPathStepDto> joinPath, java.util.Map<String, String> fieldAliases,
            List<MergeFieldDescriptorDto> fieldSchema, List<SortSpecDto> defaultSort,
            int maxRows, int timeoutMs, boolean required, MergeMissingPolicy onMissing,
            MergeDataSourceStatus status, List<DiagnosticDto> validationErrors,
            ProvenancePolicyDto provenancePolicy, int rowVersion, OffsetDateTime updatedAt) {}

    public record DataSourceBindingDto(
            String sourceKey, MergeSourceKind sourceKind, String pluginKey, String entityType,
            String namedQueryId, int queryVersion, String schemaHash, MergeCardinality cardinality,
            MergeJoinType joinType, List<JoinPathStepDto> joinPath,
            java.util.Map<String, String> fieldAliases, List<MergeFieldDescriptorDto> fieldSchema,
            List<SortSpecDto> defaultSort, int maxRows, int timeoutMs, boolean required,
            MergeMissingPolicy onMissing, ProvenancePolicyDto provenancePolicy, int rowVersion) {}

    public record DataSourcePlanStepDto(
            String sourceKey, MergeSourceKind sourceKind, String pluginKey, String namedQueryId,
            int queryVersion, String schemaHash, MergeCardinality cardinality, MergeJoinType joinType,
            List<JoinPathStepDto> joinPath, List<SortSpecDto> defaultSort, int maxRows, int timeoutMs,
            MergeMissingPolicy onMissing, java.util.Map<String, String> params) {}

    public record DataSourceExecutionPlanDto(
            java.util.UUID planId, java.util.UUID templateVersionId, OffsetDateTime asOf,
            String queryManifestVersion, List<DataSourcePlanStepDto> sources, int totalRowBudget,
            String planHash, List<DiagnosticDto> diagnostics, boolean valid) {}

    public record DataSourcePreviewRequest(String sourceKey, java.util.UUID recordId,
                                           JsonNode sampleOverride, JsonNode runtimeParams) {}

    public record DataSourcePreviewDto(
            String sourceKey, List<MergeFieldDescriptorDto> fields, int rowCount,
            List<JsonNode> sampleRows, JsonNode provenance, List<DiagnosticDto> diagnostics) {}

    // --------------------------------------------------------------- output

    public record RenderDocumentRequest(
            String entityType, java.util.UUID recordId, java.util.UUID branchId,
            java.util.UUID templateId, String templateCode, String lang, DocumentOutputFormat format,
            String actionMode, JsonNode runtimeParams, String idempotencyKey) {}

    public record OutputSnapshotDto(
            java.util.UUID snapshotId, String sourceDocCode, String sourceEntityType,
            java.util.UUID sourceRecordId, java.util.UUID templateId, String templateCode,
            int templateVersionNumber, DocumentOutputFormat outputFormat, String actionMode,
            WatermarkType watermarkApplied, int copyNumber, boolean officialOriginal, int pageCount,
            String sha256Hash, String signedDownloadUrl, JsonNode provenanceManifest,
            OffsetDateTime createdAt, String createdByName) {}

    public record SignedUrlDto(String url, OffsetDateTime expiresAt, long expiresInSeconds,
                               String sha256Hash) {}

    public record QrVerifyResultDto(QrVerifyStatus status, String documentCode,
                                    String sourceStatus, OffsetDateTime issuedAt,
                                    OffsetDateTime verifiedAt, JsonNode maskedFields,
                                    List<String> warnings) {}

    public record OutputRevocationDto(java.util.UUID id, java.util.UUID snapshotId, String reason,
                                      OffsetDateTime revokedAt) {}

    public record ReprintOverrideRequest(String entityType, java.util.UUID recordId,
                                         String templateCode, String reason) {}

    public record ReprintOverrideDto(java.util.UUID id, String entityType, java.util.UUID recordId,
                                     String templateCode, String status, String reason,
                                     OffsetDateTime createdAt) {}

    // ---------------------------------------------------------------- email

    public record EmailPreviewRequest(String entityType, java.util.UUID recordId,
                                      java.util.UUID templateId, String lang, JsonNode runtimeParams) {}

    public record EmailDraftPreviewDto(String subject, String bodyHtml,
                                       List<String> attachments, List<String> warnings) {}

    public record SendEmailRequest(
            String entityType, java.util.UUID recordId, java.util.UUID templateId,
            java.util.UUID snapshotId, List<String> to, List<String> cc, List<String> bcc,
            String subject, String bodyHtml, List<String> extraAttachmentKeys,
            String idempotencyKey, JsonNode runtimeParams) {}

    public record EmailLogDto(
            java.util.UUID emailLogId, java.util.UUID snapshotId, String triggerMode,
            String sourceEntityType, java.util.UUID sourceRecordId, List<String> toAddresses,
            List<String> ccAddresses, String subject, String bodyHtml, EmailDeliveryStatus status,
            int retryCount, String providerMessageId, String errorCode, String errorDetail,
            String bounceType, String bounceReason, OffsetDateTime sentAt, OffsetDateTime deliveredAt,
            OffsetDateTime createdAt) {}

    // ---------------------------------------------------------------- batch

    public record CreateBatchJobRequest(
            BatchJobType jobType, String entityType, String templateCode,
            DocumentOutputFormat outputFormat, boolean duplexPadding, String fileNamePattern,
            List<java.util.UUID> recordIds, JsonNode runtimeParams, String idempotencyKey) {}

    public record BatchJobDto(
            java.util.UUID jobId, BatchJobType jobType, String entityType, String templateCode,
            String outputFormat, int totalCount, int processedCount, int failedCount,
            BatchJobStatus status, boolean duplexPadding, JsonNode errorItems,
            String signedDownloadUrl, OffsetDateTime expiresAt, OffsetDateTime createdAt) {}

    // ------------------------------------------------------------- approvals

    public record ApprovalSubmitRequest(String comment) {}

    public record ApprovalDecisionRequest(String decision, String comment) {}

    public record ApprovalActionDto(
            ApprovalTargetType targetType, java.util.UUID targetId, String action,
            java.util.UUID makerUserId, java.util.UUID checkerUserId,
            java.util.UUID workflowInstanceId, OffsetDateTime decidedAt) {}

    // ----------------------------------------------------------------- audit

    public record AuditLineageItemDto(
            String eventType, OffsetDateTime occurredAt, String actor, java.util.UUID snapshotId,
            String sha256Hash, JsonNode metadata) {}

    public record TemplateDiffDto(
            int fromVersion, int toVersion, List<String> changedFields, String beforeSha256,
            String afterSha256, JsonNode beforeJson, JsonNode afterJson) {}

    // -------------------------------------------------------------- settings

    public record MailChannelRequest(
            TemplateScopeLevel scopeLevel, java.util.UUID branchId, MailProviderType providerType,
            String host, Integer port, Boolean useTls, String username, String password,
            String apiKey, String webhookSecret, String senderName, String senderEmail) {}

    public record MailChannelDto(
            java.util.UUID id, TemplateScopeLevel scopeLevel, java.util.UUID branchId,
            MailProviderType providerType, String webhookUrl, boolean supportsBounceWebhook,
            boolean hasSecret, String senderName, String senderEmail, String status,
            OffsetDateTime updatedAt) {}

    public record TenantPolicyDto(TenantSodMode sodMode, int activeApproverCount,
                                  boolean canRelaxSod, String sodRelaxedReason,
                                  boolean maskPublicVerify, OffsetDateTime updatedAt) {}

    public record UpdateTenantPolicyRequest(TenantSodMode sodMode, String reason,
                                            Boolean maskPublicVerify) {}

    public record BrandAssetDto(java.util.UUID id, TemplateScopeLevel scopeLevel,
                                java.util.UUID branchId, String assetType, String name,
                                String sha256Hash, String mimeType, String status,
                                String signedUrl, OffsetDateTime createdAt) {}

    public record RuntimeParamBindingRequest(
            String templateCode, String entityType, TemplateScopeLevel scopeLevel,
            java.util.UUID branchId, java.util.UUID formId, Integer pinnedFormVersion,
            JsonNode systemLockedFields, Boolean active) {}

    public record RuntimeParamBindingDto(
            java.util.UUID id, String templateCode, String entityType, TemplateScopeLevel scopeLevel,
            java.util.UUID branchId, java.util.UUID formId, Integer pinnedFormVersion,
            JsonNode systemLockedFields, boolean active, OffsetDateTime updatedAt) {}

    public record SourceValuesDto(java.util.Map<String, JsonNode> sources, JsonNode provenance,
                                  List<DiagnosticDto> diagnostics) {}
}
