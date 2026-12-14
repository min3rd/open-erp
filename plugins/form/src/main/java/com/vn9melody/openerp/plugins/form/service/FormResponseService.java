package com.vn9melody.openerp.plugins.form.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.event.PluginEventPublisher;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.form.api.FormEntityWriteMode;
import com.vn9melody.openerp.plugins.form.api.FormErrorCode;
import com.vn9melody.openerp.plugins.form.dto.FormResponseDto;
import com.vn9melody.openerp.plugins.form.engine.FormDocumentValidator;
import com.vn9melody.openerp.plugins.form.model.FormDefinition;
import com.vn9melody.openerp.plugins.form.model.FormResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Response submission (AC-F06, AC-F13, AC-F14): idempotent insert pinned to the
 * form version, optional entity write and an outbox event that triggers the
 * workflow plugin.
 *
 * <p>TASK-621 / DES-ARCH-S21-001 0.9 section 16: in {@code OUTBOX} mode the
 * response is committed first with {@code entity_write_status=PENDING}, then an
 * idempotent command is enqueued on the Core command plane. Strict two-phase
 * atomicity is a user-approved residual; {@code PROXY} keeps the previous
 * synchronous behaviour as the rollback path until
 * {@code entity-write-proxy-retired=true}.</p>
 */
@ApplicationScoped
public class FormResponseService {

    public static final String EVENT_RESPONSE_SUBMITTED = "form.response.submitted";

    private static final Logger LOG = Logger.getLogger(FormResponseService.class);
    private static final int STATUS_API_MAX_KEYS = 200;

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    /**
     * Lazily resolved only in PROXY mode: OUTBOX has no dependency on the
     * retired synchronous proxy. The plain field is a test seam.
     */
    @Inject
    jakarta.enterprise.inject.Instance<EntityWriteProxyClient> entityWriteProxyClients;

    EntityWriteProxyClient entityWriteProxyClient;

    @Inject
    FormEntityWriteClient entityWriteClient;

    @Inject
    PluginEventPublisher eventPublisher;

    @ConfigProperty(name = "form.entity-write.mode", defaultValue = "OUTBOX")
    String entityWriteMode;

    @ConfigProperty(name = "form.entity-write.status-refresh.max-keys", defaultValue = "100")
    int statusRefreshMaxKeys;

    @ConfigProperty(name = "form.entity-write.enqueue-timeout-seconds", defaultValue = "300")
    long enqueueTimeoutSeconds;

    public FormResponseDto submit(String formSlug, Map<String, Object> answers,
            String responderEmail, String idempotencyKey, String ipHash,
            String captchaError, UUID authenticatedUserId) {
        FormDefinition form = loadBySlug(formSlug);

        // Idempotency wins over the accepting-window checks: a duplicate submit
        // returns the stored response and retries a PENDING enqueue instead of
        // creating a second response after the form closes.
        var existing = query("form.response.by_key",
                Map.of("idempotency_key", idempotencyKey)).rows();
        if (!existing.isEmpty()) {
            FormResponse stored = refreshPending(List.of(FormResponse.from(existing.get(0)))).get(0);
            if (mode().outbox() && "PENDING".equals(stored.entityWriteStatus())) {
                Map<String, Object> retryAnswers = stored.answers() == null
                        ? answers : stored.answers();
                stored = retryEnqueue(form, retryAnswers, stored);
            }
            return FormResponseDto.from(stored);
        }

        requireAccepting(form);
        requireAnswers(answers, form);
        if (captchaError != null) {
            throw new ApiException(400, captchaError, "Captcha verification failed");
        }

        MappingPlan plan = planMapping(form, answers);
        String entityWriteStatus = "SKIPPED";
        String entityWriteError = null;
        boolean enqueueAfterInsert = false;
        if (plan.hasMapping()) {
            if (plan.failure()) {
                entityWriteStatus = "FAILED";
                entityWriteError = plan.failureCode();
            } else if (!mode().outbox()) {
                var writeResult = proxyWrite(plan, idempotencyKey);
                entityWriteStatus = writeResult.getKey();
                entityWriteError = writeResult.getValue();
            } else if (context.serviceToken() == null || context.serviceToken().isBlank()) {
                // No background path can mint a token; fail the local projection
                // instead of silently leaving an un-enqueueable PENDING row.
                entityWriteStatus = "FAILED";
                entityWriteError = "UNAUTHORIZED";
            } else {
                entityWriteStatus = "PENDING";
                enqueueAfterInsert = true;
            }
        }

        Map<String, Object> params = new HashMap<>();
        params.put("form_id", form.id());
        params.put("form_version", form.latestVersion());
        params.put("answers", writeJson(answers));
        params.put("responder_email", responderEmail);
        params.put("submitted_by_user_id", authenticatedUserId);
        params.put("entity_write_status", entityWriteStatus);
        params.put("entity_write_error", entityWriteError);
        params.put("ip_hash", ipHash);
        params.put("idempotency_key", idempotencyKey);
        var result = write("form.response.insert", params);
        FormResponse response = FormResponse.from(result.first());

        if (enqueueAfterInsert) {
            FormEntityWriteClient.EnqueueResult enqueue = entityWriteClient.enqueue(
                    plan.targetPlugin(), plan.targetEntity(), plan.record(),
                    "form:" + response.id());
            response = applyEnqueueResult(response, enqueue);
        }

        eventPublisher.publish(EVENT_RESPONSE_SUBMITTED, "FormResponse",
                response.id().toString(),
                Map.of(
                        "response_id", response.id().toString(),
                        "form_id", form.id().toString(),
                        "form_slug", form.slug(),
                        "form_version", response.formVersion(),
                        "responder_email", responderEmail == null ? "" : responderEmail,
                        "answers", answers),
                "form:response:" + response.id());
        return FormResponseDto.from(response);
    }

    public FormResponseDto get(UUID responseId) {
        var rows = query("form.response.get", Map.of("id", responseId)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, FormErrorCode.FORM_NOT_FOUND,
                    "Response was not found");
        }
        FormResponse response = refreshPending(List.of(FormResponse.from(rows.get(0)))).get(0);
        return FormResponseDto.from(response);
    }

    public List<FormResponseDto> list(UUID formId) {
        List<FormResponse> responses = query("form.response.list",
                Map.of("form_id", formId)).rows().stream()
                .map(FormResponse::from)
                .toList();
        return refreshPending(responses).stream()
                .map(FormResponseDto::from)
                .toList();
    }

    /** Summary per question ref across versions (AC-F10, DES-ARCH §6.5). */
    public Map<String, Object> summary(UUID formId) {
        List<Map<String, Object>> rows = query("form.response.list",
                Map.of("form_id", formId)).rows();
        Map<String, Integer> choiceCounts = new LinkedHashMap<>();
        Map<String, Double> numericSum = new LinkedHashMap<>();
        Map<String, Integer> numericCount = new LinkedHashMap<>();
        int total = rows.size();
        for (Map<String, Object> row : rows) {
            FormResponse response = FormResponse.from(row);
            if (response.answers() == null) {
                continue;
            }
            for (Map.Entry<String, Object> entry : response.answers().entrySet()) {
                Object value = entry.getValue();
                if (value instanceof Number number) {
                    numericSum.merge(entry.getKey(), number.doubleValue(), Double::sum);
                    numericCount.merge(entry.getKey(), 1, Integer::sum);
                } else if (value != null) {
                    choiceCounts.merge(entry.getKey() + ":" + value, 1, Integer::sum);
                }
            }
        }
        Map<String, Object> numericAverages = new LinkedHashMap<>();
        for (String ref : numericSum.keySet()) {
            numericAverages.put(ref, numericSum.get(ref) / numericCount.get(ref));
        }
        return Map.of(
                "total_responses", total,
                "choice_counts", choiceCounts,
                "numeric_averages", numericAverages);
    }

    /** CSV export with columns = union of refs (stable across versions, AC-F11). */
    public String exportCsv(UUID formId) {
        List<Map<String, Object>> rows = query("form.response.list",
                Map.of("form_id", formId)).rows();
        java.util.LinkedHashSet<String> refs = new java.util.LinkedHashSet<>();
        List<FormResponse> responses = rows.stream().map(FormResponse::from).toList();
        for (FormResponse response : responses) {
            if (response.answers() != null) {
                refs.addAll(response.answers().keySet());
            }
        }
        StringBuilder csv = new StringBuilder();
        csv.append("response_id,submitted_at,responder_email");
        for (String ref : refs) {
            csv.append(',').append(csvEscape(ref));
        }
        csv.append('\n');
        for (FormResponse response : responses) {
            csv.append(csvEscape(response.id().toString())).append(',')
                    .append(csvEscape(response.submittedAt() == null
                            ? "" : response.submittedAt().toString())).append(',')
                    .append(csvEscape(response.responderEmail() == null
                            ? "" : response.responderEmail()));
            for (String ref : refs) {
                Object value = response.answers() == null ? null : response.answers().get(ref);
                csv.append(',').append(csvEscape(value == null ? "" : String.valueOf(value)));
            }
            csv.append('\n');
        }
        return csv.toString();
    }

    private String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    /** jsonb descriptor params expect a pre-serialized JSON string. */
    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(value);
        } catch (Exception e) {
            throw new ApiException(400, FormErrorCode.FORM_DOCUMENT_INVALID,
                    "Cannot serialize answers");
        }
    }

    private void requireAccepting(FormDefinition form) {
        if (!"PUBLISHED".equals(form.publishStatus())) {
            throw new ApiException(404, FormErrorCode.FORM_NOT_PUBLISHED,
                    "This form is not accepting responses");
        }
        if (Boolean.FALSE.equals(form.acceptResponses())) {
            throw new ApiException(409, FormErrorCode.FORM_RESPONSE_CLOSED,
                    "This form is closed");
        }
        if (form.closeAt() != null && form.closeAt().isBefore(OffsetDateTime.now())) {
            throw new ApiException(409, FormErrorCode.FORM_RESPONSE_CLOSED,
                    "This form closed at " + form.closeAt());
        }
        if (form.responseLimit() != null && form.responseLimit() > 0) {
            PluginQueryResult countResult = query("form.response.count",
                    Map.of("form_id", form.id()));
            long count = Math.max(countResult.rows().size(), countResult.totalRows());
            if (count >= form.responseLimit()) {
                throw new ApiException(409, FormErrorCode.FORM_RESPONSE_CLOSED,
                        "This form reached its response limit");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void requireAnswers(Map<String, Object> answers, FormDefinition form) {
        if (answers == null) {
            throw new ApiException(400, FormErrorCode.FORM_DOCUMENT_INVALID, "answers are required");
        }
        Map<String, Object> document = form.document();
        if (document != null && document.get("items") instanceof List<?> items) {
            for (Object itemObj : items) {
                if (!(itemObj instanceof Map<?, ?> rawItem)) {
                    continue;
                }
                Map<String, Object> item = (Map<String, Object>) rawItem;
                String type = String.valueOf(item.get("type"));
                if (FormDocumentValidator.CONTAINER_TYPES.contains(type)
                        || FormDocumentValidator.NON_VALUE_TYPES.contains(type)) {
                    continue;
                }
                String ref = String.valueOf(item.get("ref"));
                boolean required = Boolean.TRUE.equals(item.get("required"));
                if (required) {
                    Object val = answers.get(ref);
                    if (val == null || "".equals(val) || (val instanceof List<?> l && l.isEmpty())) {
                        throw new ApiException(400, FormErrorCode.FORM_DOCUMENT_INVALID,
                                "Answer for '" + ref + "' is required");
                    }
                }
            }
        }
    }

    private FormEntityWriteMode mode() {
        return FormEntityWriteMode.from(entityWriteMode);
    }

    /**
     * Mapping shape: {ref: {target_plugin, target_entity, target_field}}. All
     * mapped fields target ONE plugin+entity per form (v1): the first entry
     * decides the target, remaining entries must agree.
     */
    @SuppressWarnings("unchecked")
    private MappingPlan planMapping(FormDefinition form, Map<String, Object> answers) {
        String targetPlugin = null;
        String targetEntity = null;
        Map<String, Object> record = new LinkedHashMap<>();
        boolean anyMapping = false;
        for (Map.Entry<String, Object> entry : mappingEntries(form)) {
            if (!(entry.getValue() instanceof Map<?, ?> rawMapping)) {
                continue;
            }
            anyMapping = true;
            Map<String, Object> mapping = (Map<String, Object>) rawMapping;
            String plugin = String.valueOf(mapping.get("target_plugin"));
            String entity = String.valueOf(mapping.get("target_entity"));
            String field = String.valueOf(mapping.get("target_field"));
            if (targetPlugin == null) {
                targetPlugin = plugin;
                targetEntity = entity;
            } else if (!targetPlugin.equals(plugin) || !targetEntity.equals(entity)) {
                return MappingPlan.failed("MAPPING_TARGET_MISMATCH");
            }
            Object value = answers.get(entry.getKey());
            if (value != null) {
                record.put(field, value);
            }
        }
        if (!anyMapping || targetPlugin == null || "null".equals(targetPlugin)
                || "null".equals(targetEntity) || record.isEmpty()) {
            return MappingPlan.skipped();
        }
        return MappingPlan.ready(targetPlugin, targetEntity, record);
    }

    /** PROXY rollback path: synchronous Core proxy before the local insert. */
    private Map.Entry<String, String> proxyWrite(MappingPlan plan, String idempotencyKey) {
        EntityWriteProxyClient proxy = entityWriteProxyClient != null
                ? entityWriteProxyClient : entityWriteProxyClients.get();
        var result = proxy.write(plan.targetPlugin(), plan.targetEntity(),
                plan.record(), "form:" + idempotencyKey + ":" + plan.targetEntity());
        return result.ok()
                ? new java.util.AbstractMap.SimpleImmutableEntry<>("OK", null)
                : new java.util.AbstractMap.SimpleImmutableEntry<>("FAILED",
                        result.error() == null ? "WRITE_FAILED" : result.error());
    }

    private FormResponse retryEnqueue(FormDefinition form, Map<String, Object> answers,
                                      FormResponse stored) {
        MappingPlan plan = planMapping(form, answers);
        if (!plan.usable()) {
            return stored;
        }
        FormEntityWriteClient.EnqueueResult enqueue = entityWriteClient.enqueue(
                plan.targetPlugin(), plan.targetEntity(), plan.record(),
                "form:" + stored.id());
        return applyEnqueueResult(stored, enqueue);
    }

    private FormResponse applyEnqueueResult(FormResponse response,
                                            FormEntityWriteClient.EnqueueResult enqueue) {
        if (enqueue.accepted()) {
            UUID eventId = parseUuid(enqueue.eventId());
            return persistEntityWrite(response, "PENDING", null, eventId);
        }
        if (enqueue.retryable()) {
            // Keep PENDING: a later read/submit retries the same idempotent key.
            return response;
        }
        String error = enqueue.errorCode() == null
                ? "CROSS_PLUGIN_WRITE_ENQUEUE_FAILED" : enqueue.errorCode();
        return persistEntityWrite(response, "FAILED", error, null);
    }

    /** Conditional update on PENDING; a duplicate ack never overwrites a terminal row. */
    private FormResponse persistEntityWrite(FormResponse response, String status,
                                            String error, UUID eventId) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("response_id", response.id());
            params.put("expected_status", "PENDING");
            params.put("entity_write_status", status);
            params.put("entity_write_error", error);
            params.put("entity_write_event_id", eventId);
            write("form.response.entity_write_update", params);
            return response.withEntityWrite(status, error, eventId);
        } catch (RuntimeException e) {
            // The Core status remains the source of truth; the next read performs
            // another conditional update. Never fail the response request itself.
            LOG.warnf("Form entity write projection update failed response_id=%s target_status=%s",
                    response.id(), status);
            return response;
        }
    }

    /**
     * Read-repair local PENDING rows from the Core status API in bounded chunks.
     * Transport/5xx leaves rows PENDING; NOT_FOUND only fails after the enqueue
     * timeout. The form never downgrades OK or re-opens FAILED.
     */
    private List<FormResponse> refreshPending(List<FormResponse> responses) {
        List<FormResponse> pending = responses.stream()
                .filter(row -> "PENDING".equals(row.entityWriteStatus()) && row.id() != null)
                .toList();
        if (pending.isEmpty()) {
            return responses;
        }
        int chunkSize = statusRefreshMaxKeys <= 0
                ? 100 : Math.min(statusRefreshMaxKeys, STATUS_API_MAX_KEYS);
        Map<UUID, FormResponse> updated = new HashMap<>();
        for (int start = 0; start < pending.size(); start += chunkSize) {
            List<FormResponse> slice = pending.subList(start,
                    Math.min(pending.size(), start + chunkSize));
            List<String> keys = slice.stream()
                    .map(row -> "form:" + row.id())
                    .toList();
            FormEntityWriteClient.StatusResult status = entityWriteClient.status(keys);
            if (!status.available()) {
                continue;
            }
            for (FormResponse row : slice) {
                FormEntityWriteClient.StatusItem item = status.items().get("form:" + row.id());
                FormResponse next = applyStatus(row, item);
                if (next != row) {
                    updated.put(row.id(), next);
                }
            }
        }
        if (updated.isEmpty()) {
            return responses;
        }
        return responses.stream()
                .map(row -> updated.getOrDefault(row.id(), row))
                .toList();
    }

    private FormResponse applyStatus(FormResponse row, FormEntityWriteClient.StatusItem item) {
        if (item == null || item.status() == null) {
            return row;
        }
        switch (item.status()) {
            case "APPLIED" -> {
                return persistEntityWrite(row, "OK", null, row.entityWriteEventId());
            }
            case "FAILED" -> {
                String error = item.errorCode() == null
                        ? "CROSS_PLUGIN_WRITE_FAILED" : item.errorCode();
                return persistEntityWrite(row, "FAILED", error, row.entityWriteEventId());
            }
            case "NOT_FOUND" -> {
                if (isPastEnqueueTimeout(row)) {
                    return persistEntityWrite(row, "FAILED",
                            "CROSS_PLUGIN_WRITE_NOT_ENQUEUED", null);
                }
                return row;
            }
            default -> {
                return row;
            }
        }
    }

    private boolean isPastEnqueueTimeout(FormResponse row) {
        if (row.submittedAt() == null) {
            return false;
        }
        return row.submittedAt().plusSeconds(Math.max(1, enqueueTimeoutSeconds))
                .isBefore(OffsetDateTime.now());
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Iterable<Map.Entry<String, Object>> mappingEntries(FormDefinition form) {
        Map<String, Object> mapping = form.entityMapping();
        return mapping == null ? Map.<String, Object>of().entrySet() : mapping.entrySet();
    }

    private FormDefinition loadBySlug(String slug) {
        var rows = query("form.get_by_slug", Map.of("slug", slug)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, FormErrorCode.FORM_NOT_FOUND, "Form was not found");
        }
        return FormDefinition.from(rows.get(0));
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, FormSqlBuilder.build(queryId, params, context.tenantId()), params);
    }

    private PluginQueryResult write(String queryId, Map<String, ?> params) {
        return client.write(queryId, FormSqlBuilder.build(queryId, params, context.tenantId()), params);
    }

    private record MappingPlan(boolean hasMapping, String targetPlugin, String targetEntity,
                               Map<String, Object> record, String failureCode) {

        static MappingPlan skipped() {
            return new MappingPlan(false, null, null, Map.of(), null);
        }

        static MappingPlan failed(String code) {
            return new MappingPlan(true, null, null, Map.of(), code);
        }

        static MappingPlan ready(String plugin, String entity, Map<String, Object> record) {
            return new MappingPlan(true, plugin, entity, record, null);
        }

        boolean failure() {
            return failureCode != null;
        }

        boolean usable() {
            return hasMapping && !failure() && targetPlugin != null
                    && targetEntity != null && record != null && !record.isEmpty();
        }
    }
}
