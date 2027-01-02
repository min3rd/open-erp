package com.vn9melody.openerp.plugins.accounting.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.accounting.entity.AccInboxEvents;
import com.vn9melody.openerp.plugins.accounting.repository.AccInboxEventsRepository;
import com.vn9melody.openerp.plugins.accounting.service.AccountingTx;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Idempotent inbound outbox event processor for Accounting (DES-ARCH-S17-001 §2 & §4.2).
 * Deduplicates strictly by event_id in acc_inbox_events.
 */
@ApplicationScoped
public class AccountingOutboxEventHandler {

    @Inject AccountingTx tx;
    @Inject ObjectMapper mapper;
    @Inject @PersistenceUnit("pu-accounting") AccInboxEventsRepository inbox;

    public boolean processIdempotent(UUID tenantId, String eventId, String eventType,
                                     String sourceModule, Map<String, Object> payload) {
        return tx.run(tenantId, () -> {
            if (inbox.findById(eventId) != null) {
                return false;
            }
            AccInboxEvents row = new AccInboxEvents();
            row.eventId = eventId;
            row.tenantId = tenantId;
            row.eventType = eventType;
            row.sourceModule = sourceModule;
            row.payloadJson = mapper.valueToTree(payload == null ? Map.of() : payload);
            row.status = "PROCESSED";
            row.isDemoData = false;
            row.processedAt = Instant.now();
            inbox.persist(row);
            return true;
        });
    }
}
