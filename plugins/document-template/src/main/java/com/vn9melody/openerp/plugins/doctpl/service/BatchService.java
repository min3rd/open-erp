package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugins.doctpl.data.PluginDataClient;
import com.vn9melody.openerp.plugins.doctpl.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.BatchJobStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.BatchJobType;
import com.vn9melody.openerp.plugins.doctpl.enums.DocumentOutputFormat;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.ByteArrayOutputStream;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/** Merged PDF / bulk ZIP jobs (sync for small batches, queued for large ones). */
@ApplicationScoped
public class BatchService {

    private static final Logger LOG = Logger.getLogger(BatchService.class);

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    OutputService outputService;

    @Inject
    BlobStore blobStore;

    @ConfigProperty(name = "doctpl.batch.max-records", defaultValue = "500")
    int maxRecords;

    public DocumentTemplateDtos.BatchJobDto create(DocumentTemplateDtos.CreateBatchJobRequest request) {
        if (request == null || request.recordIds() == null || request.recordIds().isEmpty()) {
            throw new ApiException(422, DocumentTemplateErrorCode.BATCH_EMPTY, "record_ids is required");
        }
        if (request.recordIds().size() > maxRecords) {
            throw new ApiException(422, DocumentTemplateErrorCode.BATCH_LIMIT_EXCEEDED,
                    "A batch supports at most " + maxRecords + " records");
        }
        BatchJobType jobType = request.jobType() == null ? BatchJobType.MERGED_PDF : request.jobType();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("branch_id", null);
        params.put("job_type", jobType.name());
        params.put("entity_type", request.entityType());
        params.put("template_code", request.templateCode());
        params.put("output_format", (request.outputFormat() == null
                ? DocumentOutputFormat.PDF : request.outputFormat()).name());
        params.put("duplex_padding", request.duplexPadding());
        params.put("file_name_pattern", request.fileNamePattern());
        params.put("record_ids", Json.write(request.recordIds()));
        params.put("total_count", request.recordIds().size());
        params.put("processed_count", 0);
        params.put("failed_count", 0);
        params.put("error_items", "[]");
        params.put("status", BatchJobStatus.QUEUED.name());
        params.put("result_storage_key", null);
        params.put("result_sha256", null);
        params.put("result_size_bytes", null);
        params.put("expires_at", OffsetDateTime.now().plusDays(1));
        params.put("requested_by", context.userId());
        var row = write("doctpl.batch.insert", params).first();
        UUID jobId = Rows.uuid(row, "id");
        if (request.recordIds().size() <= 20) {
            process(jobId, request);
            return get(jobId);
        }
        // Large jobs are materialised on the next poll inside the caller's
        // tenant context (DB job queue behaviour without a background thread).
        return get(jobId);
    }

    public PagedData<DocumentTemplateDtos.BatchJobDto> list(String status, String jobType, int page, int size) {
        processQueued();
        List<Map<String, Object>> rows = query("doctpl.batch.list", Map.of("size", 500)).rows();
        List<Map<String, Object>> filtered = rows.stream()
                .filter(row -> status == null || status.isBlank() || status.equalsIgnoreCase(Rows.str(row, "status")))
                .filter(row -> jobType == null || jobType.isBlank() || jobType.equalsIgnoreCase(Rows.str(row, "job_type")))
                .toList();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int from = Math.min(filtered.size(), safePage * safeSize);
        int to = Math.min(filtered.size(), from + safeSize);
        return PagedData.of(filtered.subList(from, to).stream().map(this::dto).toList(),
                safePage, safeSize, filtered.size());
    }

    public DocumentTemplateDtos.BatchJobDto get(UUID jobId) {
        processIfQueued(jobId);
        return dto(load(jobId));
    }

    public DocumentTemplateDtos.BatchJobDto retryFailed(UUID jobId) {
        Map<String, Object> row = load(jobId);
        JsonNode errors = Rows.json(row, "error_items");
        List<UUID> ids = new ArrayList<>();
        if (errors.isArray()) {
            errors.forEach(item -> {
                String recordId = item.path("record_id").asText("");
                try {
                    ids.add(UUID.fromString(recordId));
                } catch (IllegalArgumentException ignored) {
                    // skip malformed legacy row
                }
            });
        }
        if (ids.isEmpty()) {
            return dto(row);
        }
        CreateBatchJobRequestLike request = new CreateBatchJobRequestLike(
                BatchJobType.valueOf(Rows.str(row, "job_type")), Rows.str(row, "entity_type"),
                Rows.str(row, "template_code"), DocumentOutputFormat.valueOf(Rows.str(row, "output_format")),
                Rows.bool(row, "duplex_padding", false), ids);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", jobId);
        params.put("status", BatchJobStatus.QUEUED.name());
        params.put("error_items", "[]");
        write("doctpl.batch.update", params);
        process(jobId, request.toRequest());
        return get(jobId);
    }

    private record CreateBatchJobRequestLike(BatchJobType jobType, String entityType, String templateCode,
                                             DocumentOutputFormat outputFormat, boolean duplexPadding,
                                             List<UUID> ids) {
        DocumentTemplateDtos.CreateBatchJobRequest toRequest() {
            return new DocumentTemplateDtos.CreateBatchJobRequest(jobType, entityType, templateCode,
                    outputFormat, duplexPadding, null, ids, null, "retry:" + UUID.randomUUID());
        }
    }

    private void processQueued() {
        try {
            List<Map<String, Object>> rows = query("doctpl.batch.list", Map.of("size", 500)).rows();
            for (Map<String, Object> row : rows) {
                if (BatchJobStatus.QUEUED.name().equalsIgnoreCase(Rows.str(row, "status"))) {
                    processIfQueued(Rows.uuid(row, "id"));
                }
            }
        } catch (Exception e) {
            LOG.debugf("Cannot process queued batches: %s", e.getMessage());
        }
    }

    private void processIfQueued(UUID jobId) {
        try {
            Map<String, Object> row = load(jobId);
            if (!BatchJobStatus.QUEUED.name().equalsIgnoreCase(Rows.str(row, "status"))) {
                return;
            }
            List<UUID> ids = new ArrayList<>();
            JsonNode records = Rows.json(row, "record_ids");
            if (records.isArray()) {
                records.forEach(item -> {
                    try {
                        ids.add(UUID.fromString(item.asText()));
                    } catch (Exception ignored) {
                        // skip malformed id
                    }
                });
            }
            process(jobId, new DocumentTemplateDtos.CreateBatchJobRequest(
                    BatchJobType.valueOf(Rows.str(row, "job_type")), Rows.str(row, "entity_type"),
                    Rows.str(row, "template_code"),
                    DocumentOutputFormat.valueOf(Rows.str(row, "output_format")),
                    Rows.bool(row, "duplex_padding", false), Rows.str(row, "file_name_pattern"),
                    ids, null, "batch:" + jobId));
        } catch (Exception e) {
            LOG.warnf("Batch job %s failed: %s", jobId, e.getMessage());
        }
    }

    private void process(UUID jobId, DocumentTemplateDtos.CreateBatchJobRequest request) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", jobId);
        params.put("status", BatchJobStatus.PROCESSING.name());
        write("doctpl.batch.update", params);
        BatchJobType jobType = request.jobType() == null ? BatchJobType.MERGED_PDF : request.jobType();
        DocumentOutputFormat format = request.outputFormat() == null
                ? DocumentOutputFormat.PDF : request.outputFormat();
        List<byte[]> pdfs = new ArrayList<>();
        List<byte[]> files = new ArrayList<>();
        List<String> names = new ArrayList<>();
        ArrayNode errorItems = Json.MAPPER.createArrayNode();
        int processed = 0;
        int failed = 0;
        for (UUID recordId : request.recordIds()) {
            try {
                DocumentTemplateDtos.RenderDocumentRequest render = new DocumentTemplateDtos.RenderDocumentRequest(
                        request.entityType(), recordId, null, null, request.templateCode(), null,
                        jobType == BatchJobType.MERGED_PDF ? DocumentOutputFormat.PDF : format,
                        "BATCH", request.runtimeParams(), "batch:" + jobId + ":" + recordId);
                OutputService.RenderOutcome outcome = outputService.render(render, false);
                if (jobType == BatchJobType.MERGED_PDF) {
                    pdfs.add(outcome.bytes());
                } else {
                    files.add(outcome.bytes());
                    names.add(recordId + "." + format.name().toLowerCase(Locale.ROOT));
                }
                processed++;
            } catch (Exception e) {
                failed++;
                var error = Json.MAPPER.createObjectNode();
                error.put("record_id", recordId.toString());
                error.put("code", e instanceof ApiException api ? api.getCode() : DocumentTemplateErrorCode.RENDER_FAILED);
                errorItems.add(error);
            }
        }
        byte[] result;
        String extension;
        if (jobType == BatchJobType.MERGED_PDF) {
            result = outputService.mergePdfs(pdfs, request.duplexPadding());
            extension = "pdf";
        } else {
            result = zip(files, names);
            extension = "zip";
        }
        BlobStore.StoredBlob blob = blobStore.store(result, extension);
        Map<String, Object> done = new LinkedHashMap<>();
        done.put("id", jobId);
        done.put("status", failed == 0 ? BatchJobStatus.COMPLETED.name()
                : processed == 0 ? BatchJobStatus.FAILED.name() : BatchJobStatus.PARTIAL_FAILED.name());
        done.put("processed_count", processed);
        done.put("failed_count", failed);
        done.put("error_items", errorItems.toString());
        done.put("result_storage_key", blob.storageKey());
        done.put("result_sha256", blob.sha256());
        done.put("result_size_bytes", blob.size());
        done.put("expires_at", OffsetDateTime.now().plusDays(1));
        done.put("completed_at", OffsetDateTime.now());
        write("doctpl.batch.update", done);
        try {
            Map<String, Object> ledger = new LinkedHashMap<>();
            ledger.put("batch_job_id", jobId);
            ledger.put("event_type", "BATCH_GENERATED");
            ledger.put("metadata", "{}");
            write("doctpl.ledger.insert", ledger);
        } catch (Exception ignored) {
            // ledger is best effort
        }
    }

    private byte[] zip(List<byte[]> files, List<String> names) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int index = 0; index < files.size(); index++) {
                ZipEntry entry = new ZipEntry(names.get(index));
                zip.putNextEntry(entry);
                zip.write(files.get(index));
                zip.closeEntry();
            }
            zip.finish();
            return out.toByteArray();
        } catch (Exception e) {
            throw new ApiException(500, DocumentTemplateErrorCode.RENDER_FAILED, "Cannot create ZIP archive");
        }
    }

    private Map<String, Object> load(UUID jobId) {
        var rows = query("doctpl.batch.get", Map.of("id", jobId)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, DocumentTemplateErrorCode.BATCH_NOT_FOUND, "Batch job was not found");
        }
        return rows.get(0);
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    private PluginQueryResult write(String queryId, Map<String, ?> params) {
        return client.write(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    private DocumentTemplateDtos.BatchJobDto dto(Map<String, Object> row) {
        String storageKey = Rows.str(row, "result_storage_key");
        String signed = null;
        if (storageKey != null && !storageKey.isBlank()) {
            signed = blobStore.signedUrl(Rows.uuid(row, "id"), storageKey, true).url();
        }
        UUID jobId = Rows.uuid(row, "id");
        return new DocumentTemplateDtos.BatchJobDto(jobId,
                BatchJobType.valueOf(Rows.str(row, "job_type")), Rows.str(row, "entity_type"),
                Rows.str(row, "template_code"), Rows.str(row, "output_format"),
                Rows.integer(row, "total_count", 0), Rows.integer(row, "processed_count", 0),
                Rows.integer(row, "failed_count", 0),
                BatchJobStatus.valueOf(Rows.str(row, "status")), Rows.bool(row, "duplex_padding", false),
                Rows.json(row, "error_items"), signed, Rows.time(row, "expires_at"),
                Rows.time(row, "created_at"));
    }
}
