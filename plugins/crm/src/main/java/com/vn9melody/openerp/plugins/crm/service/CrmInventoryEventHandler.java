package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.service.CrmSalesOrderService.DeliveryLine;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * CRM outbox consumer for inventory events (DES-ARCH-S14-001 §2; AC-11, AC-17):
 * {@code inventory.voucher.posted} ({@code DELIVERY_OUT} → sales order delivery
 * ledger/status, {@code RETURN_IN} → RMA {@code STOCK_RECEIVED} + settlement)
 * and {@code inventory.voucher.reversed} (append-only ADJUSTMENT reversal).
 * Idempotent per outbox {@code eventId} via {@code crm_processed_events};
 * logs carry codes only — never payload values.
 */
@ApplicationScoped
public class CrmInventoryEventHandler implements ModuleEventHandler {

    private static final Logger LOG = Logger.getLogger(CrmInventoryEventHandler.class);
    public static final String POSTED = "inventory.voucher.posted";
    public static final String REVERSED = "inventory.voucher.reversed";

    @Inject CrmTx tx;
    @Inject CrmAuditService audit;
    @Inject CrmSalesOrderService salesOrderService;
    @Inject CrmRmaService rmaService;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        if (event == null || event.eventType() == null) {
            return false;
        }
        if (!POSTED.equals(event.eventType()) && !REVERSED.equals(event.eventType())) {
            return false;
        }
        return event.sourceModule() == null || event.sourceModule().isBlank()
            || "inventory".equals(event.sourceModule());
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
            String result = POSTED.equals(event.eventType()) ? handlePosted(event)
                : handleReversed(event);
            audit.recordProcessedEvent(event.tenantId(), event.eventId(), event.eventType(),
                "inventory", event.aggregateId(), result);
            LOG.debugf("CRM inventory event processed type=%s event_id=%s result=%s",
                event.eventType(), event.eventId(), result);
            return null;
        });
    }

    private String handlePosted(ModuleDomainEvent event) {
        Map<String, Object> payload = event.payload();
        String voucherType = CrmEventPayloads.str(payload, "voucher_type");
        String referenceType = CrmEventPayloads.str(payload, "reference_type");
        UUID referenceId = CrmEventPayloads.uuid(payload, "reference_id");
        UUID voucherId = CrmEventPayloads.uuid(payload, "voucher_id");
        String voucherNo = CrmEventPayloads.str(payload, "voucher_no");
        Instant postedAt = CrmEventPayloads.instant(payload, "posted_at");
        if ("DELIVERY_OUT".equalsIgnoreCase(voucherType)) {
            if (!"SALES_ORDER".equalsIgnoreCase(referenceType) || referenceId == null) {
                return "SKIPPED_REFERENCE";
            }
            List<DeliveryLine> lines = new ArrayList<>();
            for (Map<String, Object> row : CrmEventPayloads.mapList(payload, "lines")) {
                UUID skuId = CrmEventPayloads.uuid(row, "sku_id");
                BigDecimal qty = CrmEventPayloads.decimal(row, "base_qty");
                if (skuId != null && qty != null && qty.signum() > 0) {
                    lines.add(new DeliveryLine(skuId, qty));
                }
            }
            if (lines.isEmpty()) {
                return "NO_LINES";
            }
            boolean applied = salesOrderService.handleDeliveryPosted(event.tenantId(), referenceId,
                voucherId, voucherNo, postedAt, lines);
            return applied ? "DELIVERY_APPLIED" : "ORDER_NOT_APPLIED";
        }
        if ("RETURN_IN".equalsIgnoreCase(voucherType)) {
            if (!"SALES_RETURN".equalsIgnoreCase(referenceType) || referenceId == null) {
                return "SKIPPED_REFERENCE";
            }
            String outcome = rmaService.handleStockReceived(event.tenantId(),
                CrmContextSupport.SYSTEM_ACTOR_ID, referenceId, postedAt, voucherId, voucherNo);
            return "RMA_" + outcome;
        }
        return "IGNORED_TYPE";
    }

    private String handleReversed(ModuleDomainEvent event) {
        Map<String, Object> payload = event.payload();
        String referenceType = CrmEventPayloads.str(payload, "reference_type");
        UUID referenceId = CrmEventPayloads.uuid(payload, "reference_id");
        UUID reversalVoucherId = CrmEventPayloads.uuid(payload, "voucher_id");
        UUID reversalOfId = CrmEventPayloads.uuid(payload, "reversal_of_id");
        Instant reversedAt = CrmEventPayloads.instant(payload, "reversed_at");
        if ("SALES_ORDER".equalsIgnoreCase(referenceType) && referenceId != null) {
            boolean applied = salesOrderService.handleDeliveryReversed(event.tenantId(),
                referenceId, reversalVoucherId, reversalOfId, reversedAt);
            return applied ? "DELIVERY_REVERSED" : "ORDER_NOT_APPLIED";
        }
        if ("SALES_RETURN".equalsIgnoreCase(referenceType) && referenceId != null) {
            String outcome = rmaService.handleReturnReversed(event.tenantId(),
                CrmContextSupport.SYSTEM_ACTOR_ID, referenceId, reversalVoucherId, reversalOfId,
                reversedAt);
            return "RMA_" + outcome;
        }
        return "SKIPPED_REFERENCE";
    }
}
