package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugins.doctpl.data.PluginDataClient;
import com.vn9melody.openerp.plugins.doctpl.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.DocumentOutputFormat;
import com.vn9melody.openerp.plugins.doctpl.enums.QrVerifyStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.WatermarkType;
import com.vn9melody.openerp.plugins.doctpl.render.DocumentRenderService;
import com.vn9melody.openerp.plugins.doctpl.render.PdfLayoutEngine;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/** Render pipeline, paper security, snapshots, QR verify and print counter. */
@ApplicationScoped
public class OutputService {

    private static final Logger LOG = Logger.getLogger(OutputService.class);

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    TemplateRegistryService registry;

    @Inject
    MergeContextService mergeContext;

    @Inject
    DocumentRenderService renderer;

    @Inject
    BlobStore blobStore;

    @Inject
    ModuleEventPublisher eventPublisher;

    @ConfigProperty(name = "doctpl.verify.hmac-secret", defaultValue = "openerp-doctpl-dev-qr-verify-secret")
    String verifySecret;

    public record RenderOutcome(DocumentTemplateDtos.OutputSnapshotDto snapshot, byte[] bytes) {}

    /** Render outcome for in-process callers (adds the QR verify token and applied watermark). */
    public record ApiRenderOutcome(DocumentTemplateDtos.OutputSnapshotDto snapshot, byte[] bytes,
                                   String verifyToken, String watermark) {}

    @Transactional
    public RenderOutcome render(DocumentTemplateDtos.RenderDocumentRequest request, boolean previewOnly) {
        ApiRenderOutcome outcome = doRender(request, previewOnly, null, null, null, null);
        return new RenderOutcome(outcome.snapshot(), outcome.bytes());
    }

    /**
     * In-process render entry point (ADR-S14-002 §3): supports an explicit
     * template version number, a forced watermark, caller-supplied merge data
     * and a deterministic snapshot id for idempotency. Runs in the caller's
     * JTA transaction (or opens one for the REST path).
     */
    @Transactional
    public ApiRenderOutcome renderForApi(DocumentTemplateDtos.RenderDocumentRequest request,
                                         boolean previewOnly, Integer templateVersionNumber,
                                         String forcedWatermark, Map<String, Object> mergeData,
                                         UUID snapshotIdOverride) {
        return doRender(request, previewOnly, templateVersionNumber, forcedWatermark,
                mergeData, snapshotIdOverride);
    }

    private ApiRenderOutcome doRender(DocumentTemplateDtos.RenderDocumentRequest request,
                                      boolean previewOnly, Integer templateVersionNumber,
                                      String forcedWatermark, Map<String, Object> mergeData,
                                      UUID snapshotIdOverride) {
        require(request != null && request.entityType() != null, "entity_type is required");
        require(request.recordId() != null, "record_id is required");
        Map<String, Object> template = resolveTemplate(request);
        Map<String, Object> version = templateVersionNumber == null
                ? registry.activeVersion(template, !previewOnly)
                : registry.versionByNumber(Rows.uuid(template, "id"), templateVersionNumber);
        String versionStatus = Rows.str(version, "version_status");
        if (!previewOnly && templateVersionNumber != null
                && !"PUBLISHED".equalsIgnoreCase(versionStatus)) {
            throw new ApiException(409, DocumentTemplateErrorCode.TEMPLATE_NOT_PUBLISHED,
                    "Template version is not published");
        }
        DocumentOutputFormat format = request.format() == null ? DocumentOutputFormat.PDF : request.format();
        String actionMode = request.actionMode() == null ? "EXPORT" : request.actionMode().toUpperCase(Locale.ROOT);
        if (!previewOnly && !"PUBLISHED".equalsIgnoreCase(versionStatus)
                && (format == DocumentOutputFormat.DOCX || format == DocumentOutputFormat.XLSX)
                && Rows.bool(version, "block_editable_export_on_draft", true)) {
            throw new ApiException(403, DocumentTemplateErrorCode.DRAFT_EXPORT_BLOCKED,
                    "Editable exports are blocked while the template is not published");
        }
        List<MergeContextService.LoadedSource> sources = mergeContext.loadSources(Rows.uuid(version, "id"));
        JsonNode runtimeParams = request.runtimeParams() == null ? Json.MAPPER.createObjectNode() : request.runtimeParams();
        boolean hasMergeData = mergeData != null && !mergeData.isEmpty();
        MergeContextService.MergeContext merge = hasMergeData
                ? mergeContext.buildContext(template, version, List.of(), request.recordId(),
                        request.branchId(), runtimeParams, true, mergeData)
                : mergeContext.buildContext(template, version, sources,
                        request.recordId(), request.branchId(), runtimeParams, true);

        int copyNumber = 0;
        if (!previewOnly && "PRINT".equals(actionMode)
                && Rows.bool(version, "track_reprint_copy", true)) {
            copyNumber = nextCopyNumber(Rows.str(template, "entity_type"), request.recordId(),
                    Rows.str(template, "template_code"));
        }
        String watermark = forcedWatermark != null
                ? forcedWatermark
                : watermarkFor(versionStatus, actionMode, copyNumber);
        JsonNode layout = Rows.json(version, "visual_layout");
        String rawHtml = renderer.html(layout, merge.context(), watermark);
        byte[] bytes;
        int pageCount;
        switch (format) {
            case HTML -> {
                bytes = rawHtml.getBytes(StandardCharsets.UTF_8);
                pageCount = 1;
            }
            case DOCX -> {
                bytes = renderer.docx(layout, merge.context(), Rows.str(template, "name"));
                pageCount = 1;
            }
            case XLSX -> {
                bytes = renderer.xlsx(layout, merge.context(), Rows.str(template, "name"));
                pageCount = 1;
            }
            default -> {
                PdfLayoutEngine.RenderResult result = renderer.pdf(layout, merge.context(), watermark);
                bytes = result.bytes();
                pageCount = result.pageCount();
            }
        }
        if (bytes.length == 0) {
            throw new ApiException(500, DocumentTemplateErrorCode.RENDER_FAILED, "Renderer produced no output");
        }
        String extension = format.name().toLowerCase(Locale.ROOT);
        BlobStore.StoredBlob blob = blobStore.store(bytes, extension);
        String fingerprint = fingerprint(merge.context(), Rows.uuid(version, "id"));
        UUID snapshotId = snapshotIdOverride == null ? UUID.randomUUID() : snapshotIdOverride;
        String qrToken = Rows.bool(version, "enable_qr_verification", true)
                ? issueVerifyToken(snapshotId, fingerprint) : null;
        var plan = mergeContext.validate(Rows.uuid(version, "id"), sources, OffsetDateTime.now());
        ObjectNode provenance = Json.MAPPER.createObjectNode();
        provenance.put("as_of", OffsetDateTime.now().toString());
        provenance.put("plan_hash", plan.planHash());
        provenance.put("query_manifest_version", plan.queryManifestVersion());
        provenance.set("sources", merge.provenance());
        if (previewOnly) {
            DocumentTemplateDtos.OutputSnapshotDto dto = new DocumentTemplateDtos.OutputSnapshotDto(
                    null, Rows.str(template, "template_code") + "-PREVIEW",
                    Rows.str(template, "entity_type"), request.recordId(), Rows.uuid(template, "id"),
                    Rows.str(template, "template_code"), Rows.integer(version, "version_number", 1),
                    format, "PREVIEW", WatermarkType.valueOf(watermark), copyNumber, false, pageCount,
                    blob.sha256(), null, provenance, OffsetDateTime.now(), null);
            return new ApiRenderOutcome(dto, bytes, null, watermark);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", snapshotId);
        params.put("branch_id", request.branchId());
        params.put("source_plugin_key", "document-template");
        params.put("source_entity_type", request.entityType());
        params.put("source_record_id", request.recordId());
        params.put("source_doc_code", Rows.str(template, "template_code") + "-"
                + request.recordId().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        params.put("source_status", versionStatus);
        params.put("source_fingerprint_sha256", fingerprint);
        params.put("template_id", Rows.uuid(template, "id"));
        params.put("template_version_id", Rows.uuid(version, "id"));
        params.put("template_version_number", Rows.integer(version, "version_number", 1));
        params.put("form_id", Rows.uuid(template, "form_id"));
        params.put("form_version", null);
        params.put("runtime_params_data", runtimeParams.toString());
        params.put("output_format", format.name());
        params.put("action_mode", actionMode);
        params.put("watermark_applied", watermark);
        params.put("copy_number", copyNumber);
        params.put("is_official_original", copyNumber == 0);
        params.put("page_count", pageCount);
        params.put("file_size_bytes", (long) bytes.length);
        params.put("sha256_hash", blob.sha256());
        params.put("storage_key", blob.storageKey());
        params.put("qr_verify_token_hash", qrToken == null ? null : Json.sha256(qrToken));
        params.put("reprint_override_id", null);
        params.put("execution_plan_hash", plan.planHash());
        params.put("provenance_manifest", provenance.toString());
        params.put("created_by", context.userId());
        write("doctpl.output.insert", params);
        insertLedger(snapshotId, "PRINT".equals(actionMode)
                ? (copyNumber == 0 ? "PRINT_ORIGINAL" : "PRINT_COPY") : "PREVIEW_EXPORT", copyNumber);
        publishOutputIssued(snapshotId, Rows.str(params, "source_doc_code"),
                Rows.str(params, "source_entity_type"), request.recordId(), format.name());
        BlobStore.SignedDownload signed = blobStore.signedUrl(snapshotId, blob.storageKey(), false);
        DocumentTemplateDtos.OutputSnapshotDto dto = new DocumentTemplateDtos.OutputSnapshotDto(
                snapshotId, Rows.str(params, "source_doc_code"), Rows.str(params, "source_entity_type"),
                request.recordId(), Rows.uuid(template, "id"), Rows.str(template, "template_code"),
                Rows.integer(version, "version_number", 1), format, actionMode,
                WatermarkType.valueOf(watermark), copyNumber, copyNumber == 0, pageCount, blob.sha256(),
                signed.url(), provenance, OffsetDateTime.now(), null);
        return new ApiRenderOutcome(dto, bytes, qrToken, watermark);
    }

    /** Best-effort outbox publish (same transaction as the snapshot insert). */
    private void publishOutputIssued(UUID snapshotId, String documentCode, String entityType,
                                     UUID recordId, String format) {
        if (eventPublisher == null) {
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("snapshot_id", snapshotId == null ? null : snapshotId.toString());
            payload.put("document_code", documentCode);
            payload.put("source_entity_type", entityType);
            payload.put("source_record_id", recordId == null ? null : recordId.toString());
            payload.put("format", format);
            payload.put("issued_at", OffsetDateTime.now().toString());
            eventPublisher.publish("doctpl.output.issued", "OutputSnapshot",
                    snapshotId == null ? null : snapshotId.toString(), payload,
                    "doctpl-output-issued:" + snapshotId);
        } catch (RuntimeException e) {
            LOG.warnf("doctpl.output.issued publish skipped snapshot_id=%s reason=%s",
                    snapshotId, e.getClass().getSimpleName());
        }
    }

    /** Returns the raw snapshot row when present (used for idempotent API renders). */
    public Map<String, Object> findSnapshotRow(UUID snapshotId) {
        if (snapshotId == null) {
            return null;
        }
        var rows = query("doctpl.output.get", Map.of("id", snapshotId)).rows();
        return rows.isEmpty() ? null : rows.get(0);
    }

    public byte[] previewBytes(UUID templateId, UUID versionId, DocumentTemplateDtos.PreviewRequest request) {
        Map<String, Object> template = registry.loadTemplate(templateId);
        Map<String, Object> version = versionId == null ? registry.activeVersion(template, false)
                : registry.loadVersion(versionId);
        List<MergeContextService.LoadedSource> sources = mergeContext.loadSources(Rows.uuid(version, "id"));
        JsonNode runtime = request != null && request.runtimeParams() != null
                ? request.runtimeParams() : Json.MAPPER.createObjectNode();
        MergeContextService.MergeContext merge = mergeContext.buildContext(template, version, sources,
                request == null ? null : request.recordId(), null, runtime, true);
        String watermark = watermarkFor(Rows.str(version, "version_status"), "EXPORT", 0);
        String format = request == null || request.format() == null ? "PDF" : request.format();
        if ("HTML".equalsIgnoreCase(format)) {
            return renderer.html(Rows.json(version, "visual_layout"), merge.context(), watermark)
                    .getBytes(StandardCharsets.UTF_8);
        }
        return renderer.pdf(Rows.json(version, "visual_layout"), merge.context(), watermark).bytes();
    }

    public PagedData<DocumentTemplateDtos.OutputSnapshotDto> list(String entityType, UUID recordId,
            String format, String actionMode, int page, int size) {
        List<Map<String, Object>> rows = query("doctpl.output.list", Map.of("size", 500)).rows();
        List<Map<String, Object>> filtered = rows.stream()
                .filter(row -> entityType == null || entityType.isBlank()
                        || entityType.equals(Rows.str(row, "source_entity_type")))
                .filter(row -> recordId == null || recordId.toString().equals(Rows.str(row, "source_record_id")))
                .filter(row -> format == null || format.isBlank() || format.equalsIgnoreCase(Rows.str(row, "output_format")))
                .filter(row -> actionMode == null || actionMode.isBlank() || actionMode.equalsIgnoreCase(Rows.str(row, "action_mode")))
                .toList();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int from = Math.min(filtered.size(), safePage * safeSize);
        int to = Math.min(filtered.size(), from + safeSize);
        List<DocumentTemplateDtos.OutputSnapshotDto> items = filtered.subList(from, to).stream()
                .map(this::snapshotDto).toList();
        return PagedData.of(items, safePage, safeSize, filtered.size());
    }

    public DocumentTemplateDtos.OutputSnapshotDto get(UUID snapshotId) {
        return snapshotDto(loadSnapshot(snapshotId));
    }

    public Map<String, Object> loadSnapshot(UUID snapshotId) {
        var rows = query("doctpl.output.get", Map.of("id", snapshotId)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, DocumentTemplateErrorCode.SNAPSHOT_NOT_FOUND, "Output snapshot was not found");
        }
        return rows.get(0);
    }

    public DocumentTemplateDtos.SignedUrlDto downloadUrl(UUID snapshotId, String reason) {
        Map<String, Object> snapshot = loadSnapshot(snapshotId);
        ensureNotRevoked(snapshotId);
        BlobStore.SignedDownload signed = blobStore.signedUrl(snapshotId, Rows.str(snapshot, "storage_key"), false);
        insertLedger(snapshotId, "DOWNLOAD", Rows.integer(snapshot, "copy_number", 0));
        return new DocumentTemplateDtos.SignedUrlDto(signed.url(), signed.expiresAt().atOffset(java.time.ZoneOffset.UTC),
                signed.expiresInSeconds(), Rows.str(snapshot, "sha256_hash"));
    }

    public DownloadResult downloadSigned(String tenantIdValue, String token, String signature, String expires) {
        BlobStore.SignedPayload payload = blobStore.verifySigned(tenantIdValue, token, signature, expires);
        if (payload.snapshotId() != null) {
            Map<String, Object> snapshot = loadSnapshot(payload.snapshotId());
            if (!tenantIdValue.equals(Rows.str(snapshot, "tenant_id"))) {
                throw new ApiException(401, DocumentTemplateErrorCode.SIGNED_URL_INVALID, "Tenant mismatch");
            }
            ensureNotRevoked(payload.snapshotId());
        }
        byte[] bytes = blobStore.readForSignedTenant(payload.tenantId(), payload.storageKey());
        String fileName = payload.storageKey().substring(payload.storageKey().lastIndexOf('/') + 1);
        return new DownloadResult(bytes, fileName);
    }

    public record DownloadResult(byte[] bytes, String fileName) {}

    public DocumentTemplateDtos.OutputRevocationDto revoke(UUID snapshotId, String reason) {
        loadSnapshot(snapshotId);
        ensureNotRevoked(snapshotId);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("snapshot_id", snapshotId);
        params.put("reason", reason == null || reason.isBlank() ? "Revoked by operator" : reason);
        params.put("revoked_by", context.userId());
        params.put("revoked_at", OffsetDateTime.now());
        var row = write("doctpl.revocation.insert", params).first();
        return new DocumentTemplateDtos.OutputRevocationDto(Rows.uuid(row, "id"), snapshotId,
                reason, Rows.time(row, "revoked_at"));
    }

    public DocumentTemplateDtos.ReprintOverrideDto requestReprint(DocumentTemplateDtos.ReprintOverrideRequest request) {
        if (request.reason() == null || request.reason().trim().length() < 10) {
            throw new ApiException(422, DocumentTemplateErrorCode.REASON_TOO_SHORT,
                    "Reason must be at least 10 characters");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("entity_type", request.entityType());
        params.put("record_id", request.recordId());
        params.put("template_code", request.templateCode());
        params.put("reason", request.reason());
        params.put("status", "PENDING");
        params.put("requested_by", context.userId());
        params.put("workflow_instance_id", null);
        var row = write("doctpl.reprint.insert", params).first();
        insertApprovalLog("REPRINT_OVERRIDE", Rows.uuid(row, "id"), "SUBMIT",
                context.userId(), null, request.reason());
        return new DocumentTemplateDtos.ReprintOverrideDto(Rows.uuid(row, "id"), request.entityType(),
                request.recordId(), request.templateCode(), "PENDING", request.reason(),
                Rows.time(row, "created_at"));
    }

    public PagedData<DocumentTemplateDtos.ReprintOverrideDto> reprintOverrides(int page, int size) {
        List<Map<String, Object>> rows = query("doctpl.reprint.list", Map.of("size", 500)).rows();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int from = Math.min(rows.size(), safePage * safeSize);
        int to = Math.min(rows.size(), from + safeSize);
        List<DocumentTemplateDtos.ReprintOverrideDto> items = rows.subList(from, to).stream()
                .map(row -> new DocumentTemplateDtos.ReprintOverrideDto(Rows.uuid(row, "id"),
                        Rows.str(row, "entity_type"), Rows.uuid(row, "record_id"),
                        Rows.str(row, "template_code"), Rows.str(row, "status"), Rows.str(row, "reason"),
                        Rows.time(row, "created_at")))
                .toList();
        return PagedData.of(items, safePage, safeSize, rows.size());
    }

    public DocumentTemplateDtos.ApprovalActionDto decideReprint(UUID overrideId, String decision, String comment) {
        var rows = query("doctpl.reprint.get", Map.of("id", overrideId)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, DocumentTemplateErrorCode.NOT_FOUND, "Reprint override was not found");
        }
        Map<String, Object> row = rows.get(0);
        boolean approve = "APPROVE".equalsIgnoreCase(decision);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", overrideId);
        params.put("status", approve ? "APPROVED" : "REJECTED");
        params.put("approved_by", context.userId());
        params.put("decided_at", OffsetDateTime.now());
        write("doctpl.reprint.update", params);
        insertApprovalLog("REPRINT_OVERRIDE", overrideId, approve ? "APPROVE" : "REJECT",
                Rows.uuid(row, "requested_by"), context.userId(), comment);
        return new DocumentTemplateDtos.ApprovalActionDto(
                com.vn9melody.openerp.plugins.doctpl.enums.ApprovalTargetType.REPRINT_OVERRIDE,
                overrideId, approve ? "APPROVE" : "REJECT", Rows.uuid(row, "requested_by"),
                context.userId(), null, OffsetDateTime.now());
    }

    // ------------------------------------------------------------ QR verify

    @Transactional
    public DocumentTemplateDtos.QrVerifyResultDto verify(String token) {
        VerifyPayload payload = parseVerifyToken(token);
        Map<String, Object> snapshot = loadSnapshot(payload.snapshotId());
        boolean revoked = isRevoked(payload.snapshotId());
        QrVerifyStatus status;
        List<String> warnings = new ArrayList<>();
        if (revoked) {
            status = QrVerifyStatus.REVOKED;
            warnings.add("DOCTPL_QR_REVOKED");
        } else if (!payload.fingerprint().equals(Rows.str(snapshot, "source_fingerprint_sha256"))) {
            status = QrVerifyStatus.STALE_MODIFIED;
            warnings.add("DOCTPL_QR_STALE_MODIFIED");
        } else if ("CANCELLED".equalsIgnoreCase(Rows.str(snapshot, "source_status"))) {
            status = QrVerifyStatus.SOURCE_CANCELLED;
            warnings.add("DOCTPL_QR_SOURCE_CANCELLED");
        } else {
            status = QrVerifyStatus.VALID;
        }
        insertLedger(payload.snapshotId(), "QR_VERIFIED", 0);
        ObjectNode masked = Json.MAPPER.createObjectNode();
        masked.put("document_code", Rows.str(snapshot, "source_doc_code"));
        masked.put("source_status", Rows.str(snapshot, "source_status"));
        return new DocumentTemplateDtos.QrVerifyResultDto(status, Rows.str(snapshot, "source_doc_code"),
                Rows.str(snapshot, "source_status"), Rows.time(snapshot, "created_at"),
                OffsetDateTime.now(), masked, warnings);
    }

    public String issueVerifyToken(UUID snapshotId, String fingerprint) {
        ObjectNode payload = Json.MAPPER.createObjectNode();
        payload.put("snapshot", snapshotId == null ? "" : snapshotId.toString());
        payload.put("tenant", context.tenantId() == null ? "" : context.tenantId().toString());
        payload.put("fingerprint", fingerprint);
        payload.put("issued", OffsetDateTime.now().toString());
        byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
        byte[] signature = hmac(bytes);
        return "dtv1." + base64Url(bytes) + "." + base64Url(signature);
    }

    private VerifyPayload parseVerifyToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3 || !"dtv1".equals(parts[0])) {
                throw new IllegalArgumentException("format");
            }
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            byte[] signature = Base64.getUrlDecoder().decode(parts[2]);
            if (!java.security.MessageDigest.isEqual(hmac(payloadBytes), signature)) {
                throw new IllegalArgumentException("signature");
            }
            JsonNode payload = Json.parse(new String(payloadBytes, StandardCharsets.UTF_8));
            return new VerifyPayload(UUID.fromString(payload.path("snapshot").asText()),
                    payload.path("fingerprint").asText(""));
        } catch (Exception e) {
            throw new ApiException(404, DocumentTemplateErrorCode.QR_TOKEN_INVALID,
                    "QR verification token is invalid");
        }
    }

    private record VerifyPayload(UUID snapshotId, String fingerprint) {}

    private byte[] hmac(byte[] payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(verifySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] full = mac.doFinal(payload);
            byte[] truncated = new byte[16];
            System.arraycopy(full, 0, truncated, 0, 16);
            return truncated;
        } catch (Exception e) {
            throw new IllegalStateException("HMAC unavailable", e);
        }
    }

    // --------------------------------------------------------------- helpers

    private Map<String, Object> resolveTemplate(DocumentTemplateDtos.RenderDocumentRequest request) {
        if (request.templateId() != null) {
            return registry.loadTemplate(request.templateId());
        }
        if (request.templateCode() != null) {
            var resolved = registry.resolve(request.entityType(), request.templateCode(),
                    request.branchId(), request.lang());
            return registry.loadTemplate(resolved.templateId());
        }
        var resolved = registry.resolve(request.entityType(), null, request.branchId(), request.lang());
        return registry.loadTemplate(resolved.templateId());
    }

    private String fingerprint(JsonNode context, UUID versionId) {
        return Json.sha256(Json.canonical(Map.of("version", versionId.toString(),
                "context", context)));
    }

    private int nextCopyNumber(String entityType, UUID recordId, String templateCode) {
        var rows = query("doctpl.printcounter.get", Map.of(
                "entity_type", entityType, "record_id", recordId, "template_code", templateCode)).rows();
        if (rows.isEmpty()) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("entity_type", entityType);
            params.put("record_id", recordId);
            params.put("template_code", templateCode);
            params.put("print_count", 1);
            params.put("last_printed_by", context.userId());
            params.put("last_printed_at", OffsetDateTime.now());
            write("doctpl.printcounter.insert", params);
            return 0;
        }
        Map<String, Object> row = rows.get(0);
        int current = Rows.integer(row, "print_count", 0);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", Rows.uuid(row, "id"));
        params.put("print_count", current + 1);
        params.put("last_printed_by", context.userId());
        params.put("last_printed_at", OffsetDateTime.now());
        write("doctpl.printcounter.update", params);
        return current;
    }

    private String watermarkFor(String versionStatus, String actionMode, int copyNumber) {
        if (copyNumber >= 1 && "PRINT".equalsIgnoreCase(actionMode)) {
            return "COPY_N";
        }
        if ("DRAFT".equalsIgnoreCase(versionStatus)) return "DRAFT";
        if ("PENDING_APPROVAL".equalsIgnoreCase(versionStatus)) return "PENDING_APPROVAL";
        if ("CANCELLED".equalsIgnoreCase(versionStatus)) return "CANCELLED";
        return "NONE";
    }

    public String watermarkText(String watermark) {
        return switch (watermark) {
            case "DRAFT" -> "BẢN NHÁP";
            case "PENDING_APPROVAL" -> "CHỜ DUYỆT";
            case "CANCELLED" -> "ĐÃ HỦY";
            case "COPY_N" -> "BẢN SAO";
            default -> "";
        };
    }

    private DocumentTemplateDtos.OutputSnapshotDto snapshotDto(Map<String, Object> row) {
        UUID snapshotId = Rows.uuid(row, "id");
        String templateCode = null;
        try {
            Map<String, Object> template = registry.loadTemplate(Rows.uuid(row, "template_id"));
            templateCode = Rows.str(template, "template_code");
        } catch (Exception ignored) {
            // Archived/deleted templates keep the snapshot readable.
        }
        BlobStore.SignedDownload signed = snapshotId == null ? null
                : blobStore.signedUrl(snapshotId, Rows.str(row, "storage_key"), false);
        return new DocumentTemplateDtos.OutputSnapshotDto(
                snapshotId, Rows.str(row, "source_doc_code"), Rows.str(row, "source_entity_type"),
                Rows.uuid(row, "source_record_id"), Rows.uuid(row, "template_id"), templateCode,
                Rows.integer(row, "template_version_number", 1),
                DocumentOutputFormat.valueOf(Rows.str(row, "output_format")),
                Rows.str(row, "action_mode"), WatermarkType.valueOf(Rows.str(row, "watermark_applied")),
                Rows.integer(row, "copy_number", 0), Rows.bool(row, "is_official_original", false),
                Rows.integer(row, "page_count", 1), Rows.str(row, "sha256_hash"),
                signed == null ? null : signed.url(), Rows.json(row, "provenance_manifest"),
                Rows.time(row, "created_at"), null);
    }

    private void insertLedger(UUID snapshotId, String eventType, int copyNumber) {
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("snapshot_id", snapshotId);
            params.put("event_type", eventType);
            params.put("copy_number", copyNumber);
            params.put("actor_id", context.userId());
            params.put("metadata", "{}");
            write("doctpl.ledger.insert", params);
        } catch (Exception e) {
            LOG.debugf("Cannot append distribution ledger: %s", e.getMessage());
        }
    }

    private void insertApprovalLog(String targetType, UUID targetId, String action, UUID maker,
                                   UUID checker, String comment) {
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("target_type", targetType);
            params.put("target_id", targetId);
            params.put("action", action);
            params.put("maker_user_id", maker == null
                    ? UUID.fromString("00000000-0000-0000-0000-000000000000") : maker);
            params.put("checker_user_id", checker);
            params.put("comment", comment);
            write("doctpl.approval.insert", params);
        } catch (Exception e) {
            LOG.debugf("Cannot append approval log: %s", e.getMessage());
        }
    }

    private boolean isRevoked(UUID snapshotId) {
        try {
            return query("doctpl.revocation.list", Map.of("size", 500)).rows().stream()
                    .anyMatch(row -> snapshotId.toString().equals(Rows.str(row, "snapshot_id")));
        } catch (Exception e) {
            return false;
        }
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    private PluginQueryResult write(String queryId, Map<String, ?> params) {
        return client.write(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    private void ensureNotRevoked(UUID snapshotId) {
        if (isRevoked(snapshotId)) {
            throw new ApiException(403, DocumentTemplateErrorCode.OUTPUT_REVOKED_CODE,
                    "This output has been revoked");
        }
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST, message);
        }
    }

    public byte[] mergePdfs(List<byte[]> documents, boolean duplexPadding) {
        try (PDDocument output = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDFMergerUtility merger = new PDFMergerUtility();
            for (byte[] documentBytes : documents) {
                try (PDDocument input = Loader.loadPDF(documentBytes)) {
                    merger.appendDocument(output, input);
                }
            }
            if (duplexPadding && output.getNumberOfPages() % 2 == 1) {
                output.addPage(new org.apache.pdfbox.pdmodel.PDPage(
                        output.getPage(0).getMediaBox()));
            }
            output.save(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new ApiException(500, DocumentTemplateErrorCode.RENDER_FAILED, "Cannot merge PDF files");
        }
    }
}
