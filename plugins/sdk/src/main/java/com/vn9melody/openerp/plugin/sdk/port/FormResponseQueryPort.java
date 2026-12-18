package com.vn9melody.openerp.plugin.sdk.port;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-process form response/file query port implemented by {@code form} and
 * consumed by document-template and attendance (Sprint 22 / ADR-S22-002
 * §2.5.2 X3, X6). Replaces {@code api_form_response_v} and
 * {@code api_form_file_v}. Tenant is always the authenticated
 * {@code TenantContext}.
 */
public interface FormResponseQueryPort {

    Optional<FormResponseView> findResponse(UUID responseId);

    PageResult<FormResponseView> listResponses(UUID formId, int page, int size);

    Optional<FormFileView> findFile(UUID fileId);

    PageResult<FormFileView> listFiles(UUID responseId, UUID formId, int page, int size);

    /** Contract columns of {@code api_form_response_v}; answers is decoded JSON when possible. */
    record FormResponseView(UUID id, UUID formId, Integer formVersion, String status,
                            String responderEmail, UUID submittedByUserId, Instant submittedAt,
                            Object answers, String entityWriteStatus, String entityWriteError,
                            UUID entityWriteEventId) {
        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("form_id", formId);
            row.put("form_version", formVersion);
            row.put("status", status);
            row.put("responder_email", responderEmail);
            row.put("submitted_by_user_id", submittedByUserId);
            row.put("submitted_at", submittedAt);
            row.put("answers", answers);
            row.put("entity_write_status", entityWriteStatus);
            row.put("entity_write_error", entityWriteError);
            row.put("entity_write_event_id", entityWriteEventId);
            return row;
        }
    }

    /** Contract columns of {@code api_form_file_v}. */
    record FormFileView(UUID id, UUID formId, UUID responseId, String storageKey,
                        String originalName, String contentType, Long sizeBytes,
                        String scanStatus, Instant createdAt) {
        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("form_id", formId);
            row.put("response_id", responseId);
            row.put("storage_key", storageKey);
            row.put("original_name", originalName);
            row.put("content_type", contentType);
            row.put("size_bytes", sizeBytes);
            row.put("scan_status", scanStatus);
            row.put("created_at", createdAt);
            return row;
        }
    }
}
