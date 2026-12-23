package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** CRM Document Output & Email DTO records (DES-API-S14-001 §5.16, TASK-809). */
public final class CrmDocumentDtos {
    private CrmDocumentDtos() {}

    public record RenderCrmDocumentRequest(
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.TEMPLATE_CODE) String templateCode,
            @JsonProperty(CrmResponseKey.Json.TEMPLATE_ID) UUID templateId,
            @JsonProperty(CrmResponseKey.Json.TEMPLATE_VERSION_ID) Integer templateVersionId,
            @JsonProperty(CrmResponseKey.Json.FORMAT) String format,
            @JsonProperty(CrmResponseKey.Json.RUNTIME_PARAMS) Map<String, String> runtimeParams,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record DocumentRenderResultDto(
            @JsonProperty(CrmResponseKey.Json.SNAPSHOT_ID) UUID snapshotId,
            @JsonProperty(CrmResponseKey.Json.DOCUMENT_CODE) String documentCode,
            @JsonProperty(CrmResponseKey.Json.FORMAT) String format,
            @JsonProperty(CrmResponseKey.Json.DOCUMENT_TYPE) String documentType,
            @JsonProperty(CrmResponseKey.Json.WATERMARK_MODE) String watermarkMode,
            @JsonProperty(CrmResponseKey.Json.WATERMARKED) Boolean watermarked,
            @JsonProperty(CrmResponseKey.Json.VERIFY_TOKEN) String verifyToken,
            @JsonProperty(CrmResponseKey.Json.ISSUED_AT) Instant issuedAt) {}

    public record SendCrmEmailRequest(
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.TEMPLATE_CODE) String templateCode,
            @JsonProperty(CrmResponseKey.Json.TEMPLATE_ID) UUID templateId,
            @JsonProperty(CrmResponseKey.Json.SNAPSHOT_ID) UUID snapshotId,
            @JsonProperty(CrmResponseKey.Json.LANGUAGE) String language,
            @JsonProperty(CrmResponseKey.Json.TO) List<String> to,
            @JsonProperty(CrmResponseKey.Json.CC) List<String> cc,
            @JsonProperty(CrmResponseKey.Json.BCC) List<String> bcc,
            @JsonProperty(CrmResponseKey.Json.RUNTIME_PARAMS) Map<String, Object> runtimeParams,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record EmailSendResultDto(
            @JsonProperty(CrmResponseKey.Json.EMAIL_LOG_ID) UUID emailLogId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.QUEUED_AT) Instant queuedAt) {}

    public record DocumentLinkDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.DOCUMENT_TYPE) String documentType,
            @JsonProperty(CrmResponseKey.Json.TEMPLATE_CODE) String templateCode,
            @JsonProperty(CrmResponseKey.Json.DOCTPL_SNAPSHOT_ID) UUID doctplSnapshotId,
            @JsonProperty(CrmResponseKey.Json.DOCUMENT_CODE) String documentCode,
            @JsonProperty(CrmResponseKey.Json.FORMAT) String format,
            @JsonProperty(CrmResponseKey.Json.WATERMARK_MODE) String watermarkMode,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.ISSUED_AT) Instant issuedAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record EmailLogDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.DOCTPL_EMAIL_LOG_ID) UUID doctplEmailLogId,
            @JsonProperty(CrmResponseKey.Json.DOCTPL_SNAPSHOT_ID) UUID doctplSnapshotId,
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.RECIPIENT_COUNT) Integer recipientCount,
            @JsonProperty(CrmResponseKey.Json.SENT_AT) Instant sentAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record SignedUrlDto(
            @JsonProperty(CrmResponseKey.Json.URL) String url,
            @JsonProperty(CrmResponseKey.Json.EXPIRES_AT) Instant expiresAt) {}

    public record ResendEmailRequest(
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}
}
