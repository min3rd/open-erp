package com.vn9melody.openerp.plugins.accounting.event;

import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Safe wrapper over {@link ModuleEventPublisher} for Accounting domain events. */
@ApplicationScoped
public class AccountingEventPublisher {

    @Inject Instance<ModuleEventPublisher> publisher;

    public void publish(UUID tenantId, String eventType, String aggregateType,
                        UUID aggregateId, String docCode, Map<String, Object> extra,
                        List<UUID> recipientUserIds) {
        if (tenantId == null || publisher == null || publisher.isUnsatisfied()) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("doc_code", docCode == null ? "" : docCode);
        if (extra != null) {
            payload.putAll(extra);
        }
        if (recipientUserIds != null && !recipientUserIds.isEmpty()) {
            payload.put("recipient_user_ids", recipientUserIds.stream()
                    .filter(id -> id != null && id.getMostSignificantBits() != 0L)
                    .map(UUID::toString)
                    .distinct()
                    .toList());
        }
        publisher.get().publish(tenantId, eventType, aggregateType,
                aggregateId == null ? docCode : aggregateId.toString(), payload, "accounting");
    }
}
