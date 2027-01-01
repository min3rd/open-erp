package com.vn9melody.openerp.plugins.purchasing.event;

import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.entity.PurDebitNotes;
import com.vn9melody.openerp.plugins.purchasing.entity.PurPoLines;
import com.vn9melody.openerp.plugins.purchasing.entity.PurPurchaseOrders;
import com.vn9melody.openerp.plugins.purchasing.entity.PurPurchaseReturnLines;
import com.vn9melody.openerp.plugins.purchasing.entity.PurPurchaseReturns;
import com.vn9melody.openerp.plugins.purchasing.enums.PurchasingEnums.DebitNoteStatus;
import com.vn9melody.openerp.plugins.purchasing.enums.PurchasingEnums.PurchaseReturnStatus;
import com.vn9melody.openerp.plugins.purchasing.repository.PurDebitNotesRepository;
import com.vn9melody.openerp.plugins.purchasing.repository.PurPoLinesRepository;
import com.vn9melody.openerp.plugins.purchasing.repository.PurPurchaseOrdersRepository;
import com.vn9melody.openerp.plugins.purchasing.repository.PurPurchaseReturnLinesRepository;
import com.vn9melody.openerp.plugins.purchasing.repository.PurPurchaseReturnsRepository;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingExecutionAndApService;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingTx;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Handles inventory.voucher.posted for PURCHASE_IN and SUPPLIER_RETURN idempotently. */
@ApplicationScoped
public class PurchasingEventHandler implements ModuleEventHandler {

    @Inject PurchasingTx tx;
    @Inject PurchasingExecutionAndApService apService;
    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseOrdersRepository pos;
    @Inject @PersistenceUnit("pu-purchasing") PurPoLinesRepository poLines;
    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseReturnsRepository returns;
    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseReturnLinesRepository returnLines;
    @Inject @PersistenceUnit("pu-purchasing") PurDebitNotesRepository debitNotes;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        return event != null && "inventory.voucher.posted".equals(event.eventType())
                && (event.sourceModule() == null || event.sourceModule().isBlank()
                || "inventory".equals(event.sourceModule()));
    }

    @Override
    public void handle(ModuleDomainEvent event) {
        if (event == null || event.tenantId() == null || event.payload() == null) return;
        Map<String, Object> p = event.payload();
        String voucherType = stringVal(p.get("voucher_type"));
        String refIdRaw = stringVal(p.get("reference_id"));
        if (refIdRaw == null || refIdRaw.isBlank()) return;
        UUID refId;
        try {
            refId = UUID.fromString(refIdRaw);
        } catch (IllegalArgumentException e) {
            return;
        }
        UUID tenantId = event.tenantId();
        tx.run(tenantId, () -> {
            if ("SUPPLIER_RETURN".equalsIgnoreCase(voucherType)) {
                handleSupplierReturnPosted(tenantId, refId);
            } else if ("PURCHASE_IN".equalsIgnoreCase(voucherType)) {
                handlePurchaseInPosted(tenantId, refId, p);
            }
            return null;
        });
    }

    private void handleSupplierReturnPosted(UUID tenantId, UUID returnId) {
        PurPurchaseReturns ret = returns.find("id = ?1 and tenantId = ?2", returnId, tenantId).firstResult();
        if (ret == null) return;
        if (debitNotes.count("tenantId = ?1 and purchaseReturnId = ?2", tenantId, ret.id) > 0) return;

        List<PurPurchaseReturnLines> rls = returnLines.list("tenantId = ?1 and returnId = ?2", tenantId, ret.id);
        BigDecimal total = BigDecimal.ZERO;
        for (PurPurchaseReturnLines rl : rls) {
            total = total.add(PurchasingSupport.nz(rl.lineAmount));
            PurPoLines pol = poLines.findById(rl.poLineId);
            if (pol != null) {
                pol.returnedQty = PurchasingSupport.nz(pol.returnedQty).add(rl.returnQty);
            }
        }
        PurDebitNotes dn = new PurDebitNotes();
        dn.id = UUID.randomUUID();
        dn.tenantId = tenantId;
        dn.debitNoteCode = PurchasingSupport.genCode("DN");
        dn.supplierId = ret.supplierId;
        dn.purchaseReturnId = ret.id;
        dn.amount = PurchasingSupport.money(total);
        dn.appliedAmount = BigDecimal.ZERO.setScale(2);
        dn.status = DebitNoteStatus.POSTED.name();
        dn.reason = ret.returnReason;
        dn.postedAt = Instant.now();
        dn.isDemoData = Boolean.TRUE.equals(ret.isDemoData);
        dn.createdAt = Instant.now();
        debitNotes.persist(dn);

        ret.debitNoteId = dn.id;
        ret.status = PurchaseReturnStatus.RETURNED.name();
        ret.updatedAt = Instant.now();

        apService.appendApLedger(tenantId, ret.supplierId, "DEBIT_NOTE_DEBIT",
                BigDecimal.ZERO, dn.amount, "DEBIT_NOTE", dn.id, dn.debitNoteCode,
                null, ret.returnReason, null, Boolean.TRUE.equals(ret.isDemoData));
    }

    @SuppressWarnings("unchecked")
    private void handlePurchaseInPosted(UUID tenantId, UUID poId, Map<String, Object> payload) {
        PurPurchaseOrders po = pos.find("id = ?1 and tenantId = ?2", poId, tenantId).firstResult();
        if (po == null) return;
        Object rawLines = payload.get("lines");
        if (rawLines instanceof List<?> lines) {
            for (Object item : lines) {
                if (!(item instanceof Map<?, ?> ln)) continue;
                String skuRaw = stringVal(ln.get("sku_id"));
                if (skuRaw == null) continue;
                UUID skuId = UUID.fromString(skuRaw);
                BigDecimal qty = decimalVal(ln.get("qty"));
                BigDecimal accepted = ln.containsKey("accepted_qty") ? decimalVal(ln.get("accepted_qty")) : qty;
                BigDecimal failed = qty.subtract(accepted).max(BigDecimal.ZERO);
                PurPoLines pol = poLines.find("tenantId = ?1 and poId = ?2 and skuId = ?3", tenantId, po.id, skuId).firstResult();
                if (pol != null) {
                    pol.receivedQty = PurchasingSupport.nz(pol.receivedQty).add(qty);
                    pol.acceptedQty = PurchasingSupport.nz(pol.acceptedQty).add(accepted);
                    pol.qcFailedQty = PurchasingSupport.nz(pol.qcFailedQty).add(failed);
                }
            }
        }
        apService.refreshPoReceiptStatus(tenantId, po);
    }

    private static String stringVal(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private static BigDecimal decimalVal(Object v) {
        if (v == null) return BigDecimal.ZERO;
        try {
            return new BigDecimal(String.valueOf(v));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
