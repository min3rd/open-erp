package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import com.vn9melody.openerp.modules.plugin.repository.PluginOperationLogRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Durable audit row for a producer/field authorization deny
 * (HANDOFF-S21-026 M-11). The request transaction is about to roll back with a
 * 403, so the row must commit on its own ({@code REQUIRES_NEW}).
 *
 * <p>The detail records field <em>names</em> only; a record value is never
 * written, so a denied PII field cannot leak through the audit trail.</p>
 */
@ApplicationScoped
public class CrossPluginWriteDenyAudit {

    public static final String STEP_REQUEST_DENIED = CrossPluginWriteService.STEP_REQUEST_DENIED;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    PluginOperationLogRepository operationLogRepository;

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void record(UUID tenantId, String producer, String targetPlugin, String targetEntity,
            String reason, String code, List<String> fields) {
        ObjectNode detail = objectMapper.createObjectNode();
        detail.put(CrossPluginWritePayloadKey.DECISION.wireName(),
                CrossPluginWriteService.AUDIT_DECISION_DENY);
        detail.put(CrossPluginWritePayloadKey.REASON.wireName(), reason);
        detail.put(CrossPluginWritePayloadKey.CODE.wireName(), code);
        detail.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), targetPlugin);
        detail.put(CrossPluginWritePayloadKey.TARGET_ENTITY.wireName(), targetEntity);
        String traceId = CrossPluginWriteService.currentTraceId();
        detail.put(CrossPluginWritePayloadKey.TRACE.wireName(), traceId == null ? "" : traceId);
        if (fields != null && !fields.isEmpty()) {
            ArrayNode array = detail.putArray(CrossPluginWritePayloadKey.FIELDS.wireName());
            for (String field : fields) {
                array.add(field);
            }
        }

        PluginOperationLog entry = new PluginOperationLog();
        entry.operationId = UUID.randomUUID();
        entry.tenantId = tenantId;
        entry.pluginKey = producer == null || producer.isBlank()
                ? CrossPluginWriteService.PLUGIN_KEY_UNAUTHENTICATED : producer;
        entry.operation = CrossPluginWriteService.OPERATION;
        entry.step = STEP_REQUEST_DENIED;
        entry.result = CrossPluginWriteService.RESULT_FAILED;
        entry.detail = detail;
        entry.createdAt = Instant.now();
        operationLogRepository.persist(entry);
    }
}
