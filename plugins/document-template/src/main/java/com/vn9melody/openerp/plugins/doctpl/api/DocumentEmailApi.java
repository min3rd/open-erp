package com.vn9melody.openerp.plugins.doctpl.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In-process document email contract published by {@code document-template}
 * for other modules (Sprint 14 / ADR-S14-002 1.1 §3). Reuses the existing
 * {@code EmailService} pipeline (template email config, SMTP delivery,
 * idempotent email log) and publishes the {@code doctpl.email.sent} outbox
 * event when the delivery status becomes {@code SENT}.
 */
public interface DocumentEmailApi {

    /**
     * Sends (or returns the already logged email for) one email with the
     * rendered document attached.
     *
     * @param command email command; {@code entityType}, {@code recordId} and at
     *                least one recipient are required
     */
    EmailResult send(SendEmailCommand command);

    /**
     * @param entityType     source entity type (e.g. {@code CRM_QUOTATION})
     * @param recordId       source record id
     * @param snapshotId     existing output snapshot to attach; null renders one
     * @param templateId     template id; null resolves from snapshot, template code or entity type
     * @param language       template language
     * @param to             primary recipients
     * @param cc             carbon-copy recipients
     * @param bcc            blind carbon-copy recipients
     * @param runtimeParams  runtime parameters bound to the template
     * @param idempotencyKey stable caller key; repeated calls return the same email log
     * @param templateCode   optional template code resolved for the entity type
     *                       when neither {@code snapshotId} nor {@code templateId}
     *                       resolves one (TASK-812 additive field; existing
     *                       10-argument constructor delegates with {@code null})
     */
    record SendEmailCommand(String entityType, UUID recordId, UUID snapshotId, UUID templateId,
                            String language, List<String> to, List<String> cc, List<String> bcc,
                            Map<String, Object> runtimeParams, String idempotencyKey,
                            String templateCode) {

        public SendEmailCommand(String entityType, UUID recordId, UUID snapshotId,
                                UUID templateId, String language, List<String> to, List<String> cc,
                                List<String> bcc, Map<String, Object> runtimeParams,
                                String idempotencyKey) {
            this(entityType, recordId, snapshotId, templateId, language, to, cc, bcc,
                    runtimeParams, idempotencyKey, null);
        }
    }

    /**
     * @param emailLogId persisted email log id
     * @param status     delivery status ({@code QUEUED}/{@code SENT}/{@code FAILED}/...)
     * @param subject    rendered subject
     * @param queuedAt   email log creation timestamp
     */
    record EmailResult(UUID emailLogId, String status, String subject, Instant queuedAt) {
    }
}
