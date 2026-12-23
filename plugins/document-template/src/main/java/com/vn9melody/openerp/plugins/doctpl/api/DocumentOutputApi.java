package com.vn9melody.openerp.plugins.doctpl.api;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * In-process document render contract published by {@code document-template}
 * for other modules (Sprint 14 / ADR-S14-002 1.1 §3). DTOs are records and no
 * JPA entity leaks across the module boundary.
 *
 * <p>The implementation reuses the existing {@code OutputService} pipeline
 * (template registry, merge context, PDF/DOCX/XLSX/HTML renderer, QR verify
 * token, snapshot ledger) and fails closed with
 * {@code 403 MODULE_DISABLED_FOR_TENANT} ({@code module="document-template"})
 * when the module is disabled for the authenticated tenant.</p>
 */
public interface DocumentOutputApi {

    /**
     * Renders (or returns the already issued snapshot for) one document.
     *
     * @param request render request; {@code entityType} and {@code recordId}
     *                are required, {@code format} defaults to {@code PDF},
     *                {@code outputMode} defaults to {@code EXPORT},
     *                {@code watermarkMode} defaults to {@code NONE}
     */
    RenderResult render(RenderRequest request);

    /**
     * Issues a short-lived signed download URL for an already persisted output
     * snapshot. Reuses the existing signed-download HMAC/TTL pipeline and
     * appends a {@code DOWNLOAD} entry to the distribution ledger.
     *
     * @param snapshotId persisted output snapshot id
     * @param reason     optional caller reason recorded in the audit trail
     * @return signed URL metadata (never logs or persists the signed token)
     */
    SignedUrl downloadUrl(UUID snapshotId, String reason);

    /**
     * @param entityType       source entity type (e.g. {@code CRM_QUOTATION})
     * @param recordId         source record id
     * @param templateId       explicit template id; null resolves by template code or entity type
     * @param templateVersionId template version number (1-based); null uses the
     *                          active version
     * @param format           {@code PDF}, {@code DOCX}, {@code XLSX} or {@code HTML}
     * @param outputMode       {@code EXPORT}, {@code PRINT}, {@code EMAIL_ATTACHMENT}
     *                         or {@code BATCH}
     * @param mergeData        pre-built merge context supplied by the caller so
     *                         the module does not read another module's tables
     * @param runtimeParams    runtime parameters bound to the template
     * @param watermarkMode    {@code DRAFT_PENDING_APPROVAL} forces the
     *                         PENDING_APPROVAL watermark; {@code NONE} keeps the
     *                         template version status default
     * @param idempotencyKey   stable caller key; repeated calls return the same snapshot
     * @param templateCode     optional template code resolved for the entity
     *                         type when {@code templateId} is null (TASK-812
     *                         additive field; existing 10-argument constructor
     *                         delegates with {@code templateCode=null})
     */
    record RenderRequest(String entityType, UUID recordId, UUID templateId, Integer templateVersionId,
                         String format, String outputMode, Map<String, Object> mergeData,
                         Map<String, String> runtimeParams, WatermarkMode watermarkMode,
                         String idempotencyKey, String templateCode) {

        public RenderRequest(String entityType, UUID recordId, UUID templateId,
                             Integer templateVersionId, String format, String outputMode,
                             Map<String, Object> mergeData, Map<String, String> runtimeParams,
                             WatermarkMode watermarkMode, String idempotencyKey) {
            this(entityType, recordId, templateId, templateVersionId, format, outputMode,
                    mergeData, runtimeParams, watermarkMode, idempotencyKey, null);
        }
    }

    /**
     * @param url              signed download URL (path + HMAC signature + expiry)
     * @param expiresAt        absolute expiry timestamp
     * @param expiresInSeconds validity window in seconds
     * @param sha256Hash       snapshot blob SHA-256 hash for integrity verification
     */
    record SignedUrl(String url, Instant expiresAt, long expiresInSeconds, String sha256Hash) {
    }

    /**
     * @param snapshotId  persisted output snapshot id
     * @param documentCode generated document code
     * @param format      output format name
     * @param status      issuance status ({@code ISSUED})
     * @param watermarked true when a watermark was applied
     * @param verifyToken QR verify token (null when QR verification is disabled)
     * @param issuedAt    snapshot creation timestamp
     */
    record RenderResult(UUID snapshotId, String documentCode, String format, String status,
                        boolean watermarked, String verifyToken, Instant issuedAt) {
    }

    enum WatermarkMode {
        NONE,
        DRAFT_PENDING_APPROVAL
    }
}
