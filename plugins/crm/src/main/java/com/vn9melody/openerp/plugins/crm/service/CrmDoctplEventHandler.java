package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * CRM outbox consumer for {@code document-template} events (DES-ARCH-S14-001 §2;
 * AC-26): {@code doctpl.output.issued} and {@code doctpl.email.sent} write the
 * CRM document link / email log and the email timeline activity idempotently
 * (only for {@code CRM_*} source entities). Logs carry codes only.
 */
@ApplicationScoped
public class CrmDoctplEventHandler implements ModuleEventHandler {

    private static final Logger LOG = Logger.getLogger(CrmDoctplEventHandler.class);
    public static final String OUTPUT_ISSUED = "doctpl.output.issued";
    public static final String EMAIL_SENT = "doctpl.email.sent";
    private static final UUID SYSTEM = CrmContextSupport.SYSTEM_ACTOR_ID;

    @Inject CrmTx tx;
    @Inject CrmAuditService audit;
    @Inject CrmDocumentService documentService;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        if (event == null || event.eventType() == null) {
            return false;
        }
        if (!OUTPUT_ISSUED.equals(event.eventType()) && !EMAIL_SENT.equals(event.eventType())) {
            return false;
        }
        return event.sourceModule() == null || event.sourceModule().isBlank()
            || "document-template".equals(event.sourceModule());
    }

    @Override
    public void handle(ModuleDomainEvent event) {
        if (event == null || event.tenantId() == null || event.eventId() == null) {
            return;
        }
        tx.run(event.tenantId(), () -> {
            CrmProcessedEvent existing = processedEvents.find(
                "tenantId = ?1 and eventId = ?2", event.tenantId(), event.eventId()).firstResult();
            if (existing != null) {
                return null;
            }
            Map<String, Object> payload = event.payload();
            String sourceEntityType = CrmEventPayloads.str(payload, "source_entity_type");
            if (sourceEntityType == null
                || !sourceEntityType.toUpperCase(Locale.ROOT).startsWith("CRM_")) {
                audit.recordProcessedEvent(event.tenantId(), event.eventId(), event.eventType(),
                    "document-template", event.aggregateId(), "IGNORED_NON_CRM");
                return null;
            }
            String result;
            if (OUTPUT_ISSUED.equals(event.eventType())) {
                result = documentService.applyOutputIssued(event.tenantId(), SYSTEM,
                    CrmEventPayloads.uuid(payload, "snapshot_id"),
                    CrmEventPayloads.str(payload, "document_code"), sourceEntityType,
                    CrmEventPayloads.uuid(payload, "source_record_id"),
                    CrmEventPayloads.str(payload, "format"),
                    CrmEventPayloads.instant(payload, "issued_at"));
            } else {
                result = documentService.applyEmailSent(event.tenantId(), SYSTEM, event.eventId(),
                    CrmEventPayloads.uuid(payload, "email_log_id"),
                    CrmEventPayloads.uuid(payload, "snapshot_id"), sourceEntityType,
                    CrmEventPayloads.uuid(payload, "source_record_id"),
                    CrmEventPayloads.str(payload, "status"),
                    CrmEventPayloads.instant(payload, "sent_at"));
            }
            audit.recordProcessedEvent(event.tenantId(), event.eventId(), event.eventType(),
                "document-template", event.aggregateId(), result);
            LOG.debugf("CRM doctpl event processed type=%s event_id=%s result=%s",
                event.eventType(), event.eventId(), result);
            return null;
        });
    }
}
