package com.vn9melody.openerp.plugins.form.service;

import com.vn9melody.openerp.plugins.form.repository.FormOperation;
import com.vn9melody.openerp.plugins.form.repository.FormRepository;
import com.vn9melody.openerp.plugins.form.repository.TypedPage;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugin.sdk.port.EntityWritePort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.form.api.FormErrorCode;
import com.vn9melody.openerp.plugins.form.dto.FormResponseDto;
import com.vn9melody.openerp.plugins.form.engine.FormDocumentValidator;
import com.vn9melody.openerp.plugins.form.model.FormDefinition;
import com.vn9melody.openerp.plugins.form.model.FormResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Response submission (AC-F06, AC-F13, AC-F14): idempotent insert pinned to the
 * form version, optional entity write and an outbox event that triggers the
 * workflow plugin.
 *
 * <p>Sprint 22 / ADR-S22-002 §2.5.1 X5: the mapped entity write is applied
 * directly in-process through {@link EntityWritePort} (same JVM, idempotent
 * inbox per target module). There is no Core command plane / outbox retry
 * path and no service-token requirement; {@code entity_write_status} is
 * {@code OK}, {@code FAILED} or {@code SKIPPED}.</p>
 */
@ApplicationScoped
public class FormResponseService {

    public static final String EVENT_RESPONSE_SUBMITTED = "form.response.submitted";
    public static final String ERROR_TARGET_DISABLED = "FORM_ENTITY_WRITE_TARGET_DISABLED";

    private static final Logger LOG = Logger.getLogger(FormResponseService.class);

    @Inject
    FormRepository repository;

    @Inject
    TenantContext context;

    @Inject
    Instance<EntityWritePort> entityWritePorts;

    @Inject
    ModuleEventPublisher eventPublisher;

    public FormResponseDto submit(String formSlug, Map<String, Object> answers,
            String responderEmail, String idempotencyKey, String ipHash,
            String captchaError, UUID authenticatedUserId) {
        FormDefinition form = loadBySlug(formSlug);

        // Idempotency wins over the accepting-window checks: a duplicate submit
        // returns the stored response instead of creating a second one after
        // the form closes.
        var existing = query(FormOperation.FORM_RESPONSE_BY_KEY,
                Map.of("idempotency_key", idempotencyKey)).rows();
        if (!existing.isEmpty()) {
            return FormResponseDto.from(FormResponse.from(existing.get(0)));
        }

        requireAccepting(form);
        requireAnswers(answers, form);
        if (captchaError != null) {
            throw new ApiException(400, captchaError, "Captcha verification failed");
        }

        MappingPlan plan = planMapping(form, answers);
        String entityWriteStatus = "SKIPPED";
        String entityWriteError = null;
        String entityWriteEventId = null;
        if (plan.hasMapping()) {
            if (plan.failure()) {
                entityWriteStatus = "FAILED";
                entityWriteError = plan.failureCode();
            } else {
                DirectWriteResult direct = directWrite(plan, idempotencyKey);
                entityWriteStatus = direct.status();
                entityWriteError = direct.errorCode();
                entityWriteEventId = direct.eventId();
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
        params.put("entity_write_event_id", entityWriteEventId);
        params.put("ip_hash", ipHash);
        params.put("idempotency_key", idempotencyKey);
        var result = write(FormOperation.FORM_RESPONSE_INSERT, params);
        FormResponse response = FormResponse.from(result.first());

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
        var rows = query(FormOperation.FORM_RESPONSE_GET, Map.of("id", responseId)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, FormErrorCode.FORM_NOT_FOUND,
                    "Response was not found");
        }
        return FormResponseDto.from(FormResponse.from(rows.get(0)));
    }

    public List<FormResponseDto> list(UUID formId) {
        return query(FormOperation.FORM_RESPONSE_LIST,
                Map.of("form_id", formId)).rows().stream()
                .map(FormResponse::from)
                .map(FormResponseDto::from)
                .toList();
    }

    /** Summary per question ref across versions (AC-F10, DES-ARCH §6.5). */
    public Map<String, Object> summary(UUID formId) {
        List<Map<String, Object>> rows = query(FormOperation.FORM_RESPONSE_LIST,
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
        List<Map<String, Object>> rows = query(FormOperation.FORM_RESPONSE_LIST,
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
            TypedPage<Map<String, Object>> countResult = query(FormOperation.FORM_RESPONSE_COUNT,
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

    private record DirectWriteResult(String status, String errorCode, String eventId) {
    }

    /**
     * Synchronous in-process write through the target module's
     * {@link EntityWritePort} (ADR-S22-002 §2.5.1 X5). Never throws: mapping
     * failures are projected into {@code entity_write_status=FAILED} with the
     * standard error code; a disabled/unavailable target module maps to
     * {@code FORM_ENTITY_WRITE_TARGET_DISABLED} / {@code MODULE_DISABLED_FOR_TENANT}.
     */
    private DirectWriteResult directWrite(MappingPlan plan, String idempotencyKey) {
        EntityWritePort port = portFor(plan.targetPlugin());
        if (port == null) {
            return new DirectWriteResult("FAILED", ERROR_TARGET_DISABLED, null);
        }
        String key = "form:" + idempotencyKey + ":" + plan.targetEntity();
        UUID eventId = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
        try {
            EntityWritePort.Outcome outcome = port.apply("form", plan.targetEntity(), eventId, key,
                    plan.record());
            if (outcome == null) {
                return new DirectWriteResult("FAILED", ERROR_TARGET_DISABLED, null);
            }
            return new DirectWriteResult("OK", null, eventId.toString());
        } catch (ApiException e) {
            return new DirectWriteResult("FAILED", e.getCode(), null);
        } catch (RuntimeException e) {
            LOG.warnf("In-process entity write failed target=%s.%s: %s",
                    plan.targetPlugin(), plan.targetEntity(), e.getMessage());
            return new DirectWriteResult("FAILED", "FORM_ENTITY_WRITE_FAILED", null);
        }
    }

    private EntityWritePort portFor(String moduleKey) {
        if (entityWritePorts == null || entityWritePorts.isUnsatisfied() || moduleKey == null) {
            return null;
        }
        for (EntityWritePort port : entityWritePorts) {
            try {
                if (moduleKey.equals(port.moduleKey())) {
                    return port;
                }
            } catch (RuntimeException ignored) {
                // Port not resolvable in this context.
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Iterable<Map.Entry<String, Object>> mappingEntries(FormDefinition form) {
        Map<String, Object> mapping = form.entityMapping();
        return mapping == null ? Map.<String, Object>of().entrySet() : mapping.entrySet();
    }

    private FormDefinition loadBySlug(String slug) {
        var rows = query(FormOperation.FORM_GET_BY_SLUG, Map.of("slug", slug)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, FormErrorCode.FORM_NOT_FOUND, "Form was not found");
        }
        return FormDefinition.from(rows.get(0));
    }

    private TypedPage<Map<String, Object>> query(FormOperation operation, Map<String, ?> params) {
        return repository.query(operation, params, context.tenantId());
    }

    private TypedPage<Map<String, Object>> write(FormOperation operation, Map<String, ?> params) {
        return new TypedPage<>(repository.write(operation, params, context.tenantId()), 0, 0);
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
    }
}
