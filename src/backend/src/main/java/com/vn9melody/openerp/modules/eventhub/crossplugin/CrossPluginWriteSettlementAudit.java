package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.modules.plugin.model.PluginOperationLog;
import com.vn9melody.openerp.modules.plugin.repository.PluginOperationLogRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.UUID;

/**
 * Settlement conflict audit in its own transaction.
 *
 * <p>The losing writer of a settlement race is about to roll back (409), so the
 * conflict row must commit independently; {@code REQUIRES_NEW} suspends the
 * failed transaction. The detail contains ids/codes only, never the record.</p>
 */
@ApplicationScoped
public class CrossPluginWriteSettlementAudit {

    public static final String STEP_SETTLEMENT_CONFLICT = "SETTLEMENT_CONFLICT";

    @Inject
    ObjectMapper objectMapper;

    @Inject
    PluginOperationLogRepository operationLogRepository;

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void settlementConflict(UUID requestEventId, UUID tenantId, String targetPlugin,
            String idempotencyKey, String existingType, String attemptedType) {
        ObjectNode detail = objectMapper.createObjectNode();
        detail.put(CrossPluginWritePayloadKey.REQUEST_EVENT_ID.wireName(), requestEventId.toString());
        detail.put(CrossPluginWritePayloadKey.TARGET_PLUGIN.wireName(), targetPlugin);
        detail.put(CrossPluginWritePayloadKey.IDEMPOTENCY_KEY.wireName(), idempotencyKey);
        detail.put(CrossPluginWritePayloadKey.SETTLEMENT_TYPE.wireName(), existingType);
        detail.put(CrossPluginWritePayloadKey.ERROR_CODE.wireName(),
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ALREADY_SETTLED);
        detail.put(CrossPluginWritePayloadKey.ATTEMPTED_SETTLEMENT_TYPE.wireName(), attemptedType);

        PluginOperationLog entry = new PluginOperationLog();
        entry.operationId = requestEventId;
        entry.tenantId = tenantId;
        entry.pluginKey = targetPlugin;
        entry.operation = CrossPluginWriteService.OPERATION;
        entry.step = STEP_SETTLEMENT_CONFLICT;
        entry.result = "FAILED";
        entry.detail = detail;
        entry.createdAt = Instant.now();
        operationLogRepository.persist(entry);
    }
}
