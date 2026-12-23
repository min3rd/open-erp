package com.vn9melody.openerp.plugins.doctpl.api;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.api.ResponseKey;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.DocumentOutputFormat;
import com.vn9melody.openerp.plugins.doctpl.service.Json;
import com.vn9melody.openerp.plugins.doctpl.service.OutputService;
import com.vn9melody.openerp.plugins.doctpl.service.Rows;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * CDI implementation of {@link DocumentOutputApi} (Sprint 14 / ADR-S14-002
 * §3). Delegates rendering to the existing {@code OutputService} pipeline and
 * adds: module-disabled fail-closed, caller-supplied merge data, forced draft
 * watermark, deterministic snapshot id idempotency, and the
 * {@code doctpl.output.issued} outbox event (published by {@code OutputService}
 * in the same transaction).
 */
@ApplicationScoped
public class DocumentOutputApiImpl implements DocumentOutputApi {

    private static final String MODULE_KEY = "document-template";
    private static final Set<String> OUTPUT_MODES =
            Set.of("EXPORT", "PRINT", "EMAIL_ATTACHMENT", "BATCH");

    @Inject
    OutputService outputs;

    @Inject
    TenantContext context;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    @Transactional
    public RenderResult render(RenderRequest request) {
        requireActive();
        UUID tenantId = requireTenant();
        if (request == null || request.entityType() == null || request.entityType().isBlank()) {
            throw invalid("entity_type is required");
        }
        if (request.recordId() == null) {
            throw invalid("record_id is required");
        }
        DocumentOutputFormat format = parseFormat(request.format());
        String outputMode = parseOutputMode(request.outputMode());
        WatermarkMode watermarkMode = request.watermarkMode() == null
                ? WatermarkMode.NONE : request.watermarkMode();
        String forcedWatermark = watermarkMode == WatermarkMode.DRAFT_PENDING_APPROVAL
                ? "PENDING_APPROVAL" : null;

        String idempotencyKey = request.idempotencyKey();
        UUID fixedSnapshotId = null;
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            fixedSnapshotId = UUID.nameUUIDFromBytes(("doctpl-render:" + tenantId + ":"
                    + idempotencyKey.trim()).getBytes(StandardCharsets.UTF_8));
            Map<String, Object> existing = outputs.findSnapshotRow(fixedSnapshotId);
            if (existing != null) {
                return resultFromRow(existing);
            }
        }

        ObjectNode runtimeParams = runtimeParamsNode(request.runtimeParams());
        DocumentTemplateDtos.RenderDocumentRequest renderRequest =
                new DocumentTemplateDtos.RenderDocumentRequest(
                        request.entityType(), request.recordId(), null, request.templateId(),
                        request.templateCode(), null, format, outputMode, runtimeParams,
                        idempotencyKey);
        OutputService.ApiRenderOutcome outcome = outputs.renderForApi(renderRequest, false,
                request.templateVersionId(), forcedWatermark, request.mergeData(), fixedSnapshotId);
        DocumentTemplateDtos.OutputSnapshotDto snapshot = outcome.snapshot();
        OffsetDateTime createdAt = snapshot.createdAt();
        return new RenderResult(snapshot.snapshotId(), snapshot.sourceDocCode(),
                snapshot.outputFormat().name(), "ISSUED",
                snapshot.watermarkApplied() != null
                        && snapshot.watermarkApplied() != com.vn9melody.openerp.plugins.doctpl.enums.WatermarkType.NONE,
                outcome.verifyToken(), createdAt == null ? Instant.now() : createdAt.toInstant());
    }

    @Override
    @Transactional
    public SignedUrl downloadUrl(UUID snapshotId, String reason) {
        requireActive();
        requireTenant();
        if (snapshotId == null) {
            throw invalid("snapshot_id is required");
        }
        DocumentTemplateDtos.SignedUrlDto signed = outputs.downloadUrl(snapshotId, reason);
        return new SignedUrl(signed.url(), signed.expiresAt().toInstant(),
                signed.expiresInSeconds(), signed.sha256Hash());
    }

    private RenderResult resultFromRow(Map<String, Object> row) {
        UUID snapshotId = Rows.uuid(row, "id");
        String fingerprint = Rows.str(row, "source_fingerprint_sha256");
        String verifyToken = Rows.str(row, "qr_verify_token_hash") != null
                ? outputs.issueVerifyToken(snapshotId, fingerprint) : null;
        String watermark = Rows.str(row, "watermark_applied");
        OffsetDateTime createdAt = Rows.time(row, "created_at");
        return new RenderResult(snapshotId, Rows.str(row, "source_doc_code"),
                Rows.str(row, "output_format"), "ISSUED",
                watermark != null && !"NONE".equalsIgnoreCase(watermark),
                verifyToken, createdAt == null ? Instant.now() : createdAt.toInstant());
    }

    private DocumentOutputFormat parseFormat(String raw) {
        if (raw == null || raw.isBlank()) {
            return DocumentOutputFormat.PDF;
        }
        try {
            return DocumentOutputFormat.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw invalid("format must be PDF, DOCX, XLSX or HTML");
        }
    }

    private String parseOutputMode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "EXPORT";
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (!OUTPUT_MODES.contains(normalized)) {
            throw invalid("output_mode must be EXPORT, PRINT, EMAIL_ATTACHMENT or BATCH");
        }
        return normalized;
    }

    private ObjectNode runtimeParamsNode(Map<String, String> runtimeParams) {
        ObjectNode node = Json.MAPPER.createObjectNode();
        if (runtimeParams != null) {
            runtimeParams.forEach((key, value) -> {
                if (key == null || key.isBlank()) {
                    return;
                }
                if (value == null) {
                    node.putNull(key);
                } else {
                    node.put(key, value);
                }
            });
        }
        return node;
    }

    private void requireActive() {
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive(MODULE_KEY)) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(ResponseKey.MODULE.getKey(), MODULE_KEY));
        }
    }

    private UUID requireTenant() {
        UUID tenantId = context == null ? null : context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
        return tenantId;
    }

    private static ApiException invalid(String message) {
        return new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST, message);
    }
}
