package com.vn9melody.openerp.plugins.purchasing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryPurchasingApi;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingResponseKey;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.dto.PurchasingDtos.*;
import com.vn9melody.openerp.plugins.purchasing.entity.*;
import com.vn9melody.openerp.plugins.purchasing.enums.PurchasingEnums.*;
import com.vn9melody.openerp.plugins.purchasing.repository.*;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** RFQ, Bid Comparison, Split Award, BAFO, Blanket Orders & Purchase Orders (FL05–FL07). */
@ApplicationScoped
public class PurchasingRfqAndOrderService {

    @Inject PurchasingContextSupport ctx;
    @Inject PurchasingTx tx;
    @Inject PurSodGuard sod;
    @Inject PurchasingAuditService audit;
    @Inject PurchasingSupplierService supplierService;
    @Inject PurchasingBudgetAndPrService budgetService;
    @Inject ObjectMapper mapper;
    @Inject Instance<InventoryPurchasingApi> inventoryApi;
    @Inject Instance<DocumentEmailApi> emailApi;

    @Inject @PersistenceUnit("pu-purchasing") EntityManager em;
    @Inject @PersistenceUnit("pu-purchasing") PurRfqsRepository rfqs;
    @Inject @PersistenceUnit("pu-purchasing") PurRfqLinesRepository rfqLines;
    @Inject @PersistenceUnit("pu-purchasing") PurRfqSuppliersRepository rfqSuppliers;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierQuotationsRepository quotations;
    @Inject @PersistenceUnit("pu-purchasing") PurQuotationLinesRepository quotationLines;
    @Inject @PersistenceUnit("pu-purchasing") PurSuppliersRepository suppliers;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierContactsRepository contacts;
    @Inject @PersistenceUnit("pu-purchasing") PurBlanketOrdersRepository blankets;
    @Inject @PersistenceUnit("pu-purchasing") PurBlanketLinesRepository blanketLines;
    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseOrdersRepository pos;
    @Inject @PersistenceUnit("pu-purchasing") PurPoLinesRepository poLines;
    @Inject @PersistenceUnit("pu-purchasing") PurPoRevisionsRepository poRevisions;
    @Inject @PersistenceUnit("pu-purchasing") PurPoDeliverySchedulesRepository schedules;
    @Inject @PersistenceUnit("pu-purchasing") PurTenantPoliciesRepository policies;

    // ---------------- RFQ ----------------

    public PageResult<RfqDto> listRfqs(String statusRaw, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        RfqStatus status = PurchasingSupport.parseEnum(RfqStatus.class, statusRaw, "status");
        return tx.run(tenantId, () -> {
            List<RfqDto> out = rfqs.list("tenantId", tenantId).stream()
                    .filter(r -> status == null || status.name().equals(r.status))
                    .sorted(Comparator.comparing((PurRfqs r) -> r.createdAt == null ? Instant.EPOCH : r.createdAt).reversed())
                    .map(r -> toRfqDto(tenantId, r)).toList();
            return PurchasingSupplierService.slice(out, p, s);
        });
    }

    public RfqDto createRfq(RfqReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String title = PurchasingSupport.requireText(req == null ? null : req.title(), "title");
        return tx.run(tenantId, () -> {
            if (req.supplierIds() != null) {
                for (UUID sid : req.supplierIds()) {
                    PurSuppliers sup = supplierService.requireSupplier(tenantId, sid);
                    if (SupplierLifecycleStatus.BLACKLISTED.name().equals(sup.lifecycleStatus)) {
                        throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_SUPPLIER_BLACKLISTED,
                                "Cannot invite blacklisted supplier", Map.of("supplier_code", sup.supplierCode));
                    }
                }
            }
            PurRfqs r = new PurRfqs();
            r.id = UUID.randomUUID();
            r.tenantId = tenantId;
            r.rfqCode = PurchasingSupport.genCode("RFQ");
            r.title = title;
            r.quoteRound = 1;
            r.quoteDeadline = req.quoteDeadline() == null ? LocalDate.now().plusDays(5) : req.quoteDeadline();
            r.deliveryTerms = PurchasingSupport.trimToNull(req.deliveryTerms());
            r.status = RfqStatus.DRAFT.name();
            r.requiresAwardApproval = false;
            r.isDemoData = false;
            r.createdBy = actorId;
            r.updatedBy = actorId;
            r.createdAt = Instant.now();
            r.updatedAt = Instant.now();
            rfqs.persist(r);

            if (req.lines() != null) {
                int idx = 1;
                for (RfqLineDto l : req.lines()) {
                    PurRfqLines rl = new PurRfqLines();
                    rl.id = UUID.randomUUID();
                    rl.tenantId = tenantId;
                    rl.rfqId = r.id;
                    rl.lineNo = idx++;
                    rl.itemType = l.itemType() == null ? PurchaseItemType.STOCKABLE.name() : l.itemType();
                    rl.skuId = l.skuId();
                    rl.itemName = PurchasingSupport.requireText(l.itemName(), "item_name");
                    rl.baseUomCode = l.baseUomCode() == null ? "UNIT" : l.baseUomCode();
                    rl.qty = PurchasingSupport.qty(l.qty());
                    rl.isDemoData = false;
                    rfqLines.persist(rl);
                }
            }
            if (req.supplierIds() != null) {
                for (UUID sid : req.supplierIds()) {
                    PurSupplierContacts primary = contacts.find("tenantId = ?1 and supplierId = ?2 and isPrimary = true", tenantId, sid).firstResult();
                    PurRfqSuppliers rs = new PurRfqSuppliers();
                    rs.id = UUID.randomUUID();
                    rs.tenantId = tenantId;
                    rs.rfqId = r.id;
                    rs.supplierId = sid;
                    rs.inviteEmail = primary == null ? null : primary.email;
                    rs.inviteStatus = "PENDING";
                    rs.isDemoData = false;
                    rfqSuppliers.persist(rs);
                }
            }
            return toRfqDto(tenantId, r);
        });
    }

    public RfqDto getRfq(UUID id) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> toRfqDto(tenantId, requireRfq(tenantId, id)));
    }

    public RfqDto sendInvitations(UUID rfqId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            PurRfqs r = requireRfq(tenantId, rfqId);
            List<PurRfqSuppliers> invited = rfqSuppliers.list("tenantId = ?1 and rfqId = ?2", tenantId, rfqId);
            for (PurRfqSuppliers rs : invited) {
                if (rs.inviteEmail != null && !rs.inviteEmail.isBlank()
                        && ctx.isModuleActive("document-template")
                        && emailApi != null && !emailApi.isUnsatisfied()) {
                    try {
                        var res = emailApi.get().send(new DocumentEmailApi.SendEmailCommand(
                                "PUR_RFQ", r.id, null, null, "vi",
                                List.of(rs.inviteEmail), List.of(), List.of(),
                                Map.of("rfq_code", r.rfqCode, "title", r.title),
                                "pur-rfq-invite:" + r.id + ":" + rs.supplierId + ":r" + r.quoteRound,
                                "PUR_TPL_RFQ"));
                        rs.emailLogId = res.emailLogId();
                    } catch (RuntimeException ignored) {
                        // Email infra optional in local dev; status still marked SENT
                    }
                }
                rs.inviteStatus = "SENT";
                rs.sentAt = Instant.now();
            }
            r.status = RfqStatus.SENT.name();
            r.updatedAt = Instant.now();
            return toRfqDto(tenantId, r);
        });
    }

    public BidMatrixDto enterQuotation(UUID rfqId, QuotationReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.supplierId() == null || req.lines() == null || req.lines().isEmpty()) {
            throw PurchasingSupport.validation("supplier_id", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            PurRfqs r = requireRfq(tenantId, rfqId);
            int round = r.quoteRound == null ? 1 : r.quoteRound;
            BigDecimal shipping = PurchasingSupport.money(req.shippingFee());
            PurSupplierQuotations q = quotations.find(
                    "tenantId = ?1 and rfqId = ?2 and supplierId = ?3 and quoteRound = ?4",
                    tenantId, rfqId, req.supplierId(), round).firstResult();
            if (q == null) {
                q = new PurSupplierQuotations();
                q.id = UUID.randomUUID();
                q.tenantId = tenantId;
                q.rfqId = rfqId;
                q.supplierId = req.supplierId();
                q.quoteRound = round;
                q.isDemoData = Boolean.TRUE.equals(r.isDemoData);
                q.createdBy = actorId;
                q.createdAt = Instant.now();
                quotations.persist(q);
            }
            q.quoteNo = PurchasingSupport.trimToNull(req.quoteNo());
            q.currencyCode = req.currencyCode() == null ? "VND" : req.currencyCode();
            q.leadTimeDays = req.leadTimeDays() == null ? 0 : Math.max(0, req.leadTimeDays());
            q.paymentTermCode = PurchasingSupport.trimToNull(req.paymentTermCode());
            q.shippingFee = shipping;
            q.validUntil = req.validUntil();
            q.status = QuotationStatus.RECEIVED.name();
            q.updatedAt = Instant.now();

            BigDecimal netTotal = BigDecimal.ZERO;
            Map<UUID, BigDecimal> lineNet = new HashMap<>();
            Map<UUID, PurRfqLines> rlMap = new HashMap<>();
            for (QuotationLineReq lr : req.lines()) {
                PurRfqLines rl = rfqLines.findById(lr.rfqLineId());
                if (rl == null) continue;
                rlMap.put(rl.id, rl);
                BigDecimal factor = PurchasingSupport.nz(lr.uomFactor()).compareTo(BigDecimal.ZERO) > 0 ? lr.uomFactor() : BigDecimal.ONE;
                BigDecimal basePrice = PurchasingSupport.nz(lr.quotedUnitPrice()).divide(factor, 4, RoundingMode.HALF_UP);
                BigDecimal disc = PurchasingSupport.nz(lr.discountPct());
                BigDecimal afterDisc = basePrice.multiply(BigDecimal.ONE.subtract(disc.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP)));
                BigDecimal ln = afterDisc.multiply(PurchasingSupport.nz(rl.qty));
                lineNet.put(rl.id, ln);
                netTotal = netTotal.add(ln);
            }

            quotationLines.delete("tenantId = ?1 and quotationId = ?2", tenantId, q.id);
            for (QuotationLineReq lr : req.lines()) {
                PurRfqLines rl = rlMap.get(lr.rfqLineId());
                if (rl == null) continue;
                BigDecimal factor = PurchasingSupport.nz(lr.uomFactor()).compareTo(BigDecimal.ZERO) > 0 ? lr.uomFactor() : BigDecimal.ONE;
                BigDecimal basePrice = PurchasingSupport.nz(lr.quotedUnitPrice()).divide(factor, 4, RoundingMode.HALF_UP);
                BigDecimal ln = lineNet.getOrDefault(rl.id, BigDecimal.ZERO);
                BigDecimal allocShip = netTotal.compareTo(BigDecimal.ZERO) > 0
                        ? shipping.multiply(ln).divide(netTotal, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                BigDecimal effUnit = PurchasingSupport.nz(rl.qty).compareTo(BigDecimal.ZERO) > 0
                        ? ln.add(allocShip).divide(rl.qty, 4, RoundingMode.HALF_UP) : basePrice;

                PurQuotationLines ql = new PurQuotationLines();
                ql.id = UUID.randomUUID();
                ql.tenantId = tenantId;
                ql.quotationId = q.id;
                ql.rfqLineId = rl.id;
                ql.quotedUomCode = lr.quotedUomCode() == null ? rl.baseUomCode : lr.quotedUomCode();
                ql.uomFactor = factor;
                ql.quotedUnitPrice = PurchasingSupport.price(lr.quotedUnitPrice());
                ql.baseUnitPrice = basePrice;
                ql.discountPct = PurchasingSupport.nz(lr.discountPct());
                ql.taxRate = PurchasingSupport.nz(lr.taxRate());
                ql.effectiveLandedUnitPrice = effUnit;
                ql.isAwarded = false;
                ql.isDemoData = Boolean.TRUE.equals(r.isDemoData);
                quotationLines.persist(ql);
            }
            q.totalLandedAmount = PurchasingSupport.money(netTotal.add(shipping));
            PurRfqSuppliers rs = rfqSuppliers.find("tenantId = ?1 and rfqId = ?2 and supplierId = ?3", tenantId, rfqId, req.supplierId()).firstResult();
            if (rs != null) rs.inviteStatus = "QUOTED";
            r.status = RfqStatus.EVALUATING.name();
            r.updatedAt = Instant.now();
            return buildBidMatrix(tenantId, r);
        });
    }

    public BidMatrixDto getBidMatrix(UUID rfqId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> buildBidMatrix(tenantId, requireRfq(tenantId, rfqId)));
    }

    public RfqDto submitAward(UUID rfqId, AwardReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.selections() == null || req.selections().isEmpty()) {
            throw PurchasingSupport.validation("selections", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            PurRfqs r = requireRfq(tenantId, rfqId);
            BidMatrixDto matrix = buildBidMatrix(tenantId, r);
            boolean nonLowestSelected = false;
            for (AwardSelection sel : req.selections()) {
                BidRowDto row = matrix.rows().stream().filter(x -> x.rfqLineId().equals(sel.rfqLineId())).findFirst().orElse(null);
                if (row != null) {
                    BidCellDto cell = row.cells().stream().filter(c -> c.supplierId().equals(sel.supplierId())).findFirst().orElse(null);
                    if (cell != null && !cell.isLowest()) nonLowestSelected = true;
                }
            }
            if (nonLowestSelected && (req.justification() == null || req.justification().isBlank())) {
                throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_AWARD_JUSTIFICATION_REQUIRED,
                        "Justification is required when not selecting lowest bid", Map.of());
            }
            for (AwardSelection sel : req.selections()) {
                PurRfqLines rl = rfqLines.findById(sel.rfqLineId());
                if (rl != null && rl.rfqId.equals(rfqId)) {
                    rl.awardedSupplierId = sel.supplierId();
                    rl.awardedQuotationLineId = sel.quotationLineId();
                }
                if (sel.quotationLineId() != null) {
                    PurQuotationLines ql = quotationLines.findById(sel.quotationLineId());
                    if (ql != null) ql.isAwarded = true;
                }
            }
            r.awardJustification = PurchasingSupport.trimToNull(req.justification());
            r.requiresAwardApproval = nonLowestSelected;
            r.status = nonLowestSelected ? RfqStatus.PENDING_AWARD_APPROVAL.name() : RfqStatus.AWARDED.name();
            r.updatedBy = actorId;
            r.updatedAt = Instant.now();
            audit.logApproval(tenantId, "RFQ", r.id, 1, actorId, ctx.primaryRole(), "SUBMIT",
                    r.awardJustification, "WEB", Boolean.TRUE.equals(r.isDemoData));
            return toRfqDto(tenantId, r);
        });
    }

    public RfqDto decideAward(UUID rfqId, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        DecisionAction action = PurchasingSupport.parseEnum(DecisionAction.class, req == null ? null : req.decision(), "decision");
        if (action == null) throw PurchasingSupport.validation("decision", "VALIDATION_REQUIRED", Map.of());
        return tx.run(tenantId, () -> {
            PurRfqs r = requireRfq(tenantId, rfqId);
            if (!RfqStatus.PENDING_AWARD_APPROVAL.name().equals(r.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            sod.requireDifferentUser(actorId, r.createdBy, "RFQ_AWARD_APPROVAL", true);
            r.status = action == DecisionAction.APPROVE ? RfqStatus.AWARDED.name() : RfqStatus.EVALUATING.name();
            r.updatedBy = actorId;
            r.updatedAt = Instant.now();
            audit.logApproval(tenantId, "RFQ", r.id, 2, actorId, ctx.primaryRole(), action.name(),
                    req.comment(), "WEB", Boolean.TRUE.equals(r.isDemoData));
            return toRfqDto(tenantId, r);
        });
    }

    public RfqDto requoteBafo(UUID rfqId, RequoteReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            PurRfqs r = requireRfq(tenantId, rfqId);
            r.quoteRound = (r.quoteRound == null ? 1 : r.quoteRound) + 1;
            if (req != null && req.newDeadline() != null) r.quoteDeadline = req.newDeadline();
            r.status = RfqStatus.QUOTING.name();
            r.updatedBy = actorId;
            r.updatedAt = Instant.now();
            audit.logDiff(tenantId, "RFQ", r.id, "quote_round", r.quoteRound - 1, r.quoteRound,
                    req == null ? "BAFO round" : req.note(), actorId, Boolean.TRUE.equals(r.isDemoData));
            return toRfqDto(tenantId, r);
        });
    }

    // ---------------- Blanket Orders ----------------

    public PageResult<BlanketDto> listBlankets(int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                blankets.list("tenantId", tenantId).stream()
                        .sorted(Comparator.comparing((PurBlanketOrders b) -> b.createdAt == null ? Instant.EPOCH : b.createdAt).reversed())
                        .map(b -> toBlanketDto(tenantId, b)).toList(), p, s));
    }

    public BlanketDto createBlanket(BlanketReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.supplierId() == null || req.validFrom() == null || req.validTo() == null) {
            throw PurchasingSupport.validation("supplier_id", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            PurSuppliers sup = supplierService.requireSupplier(tenantId, req.supplierId());
            if (SupplierLifecycleStatus.BLACKLISTED.name().equals(sup.lifecycleStatus)) {
                throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_SUPPLIER_BLACKLISTED, "Supplier is blacklisted", Map.of());
            }
            PurBlanketOrders b = new PurBlanketOrders();
            b.id = UUID.randomUUID();
            b.tenantId = tenantId;
            b.blanketCode = PurchasingSupport.genCode("BPA");
            b.supplierId = req.supplierId();
            b.capType = req.capType() == null ? BlanketCapType.AMOUNT.name() : req.capType();
            b.maxAmount = PurchasingSupport.money(req.maxAmount());
            b.usedAmount = BigDecimal.ZERO.setScale(2);
            b.validFrom = req.validFrom();
            b.validTo = req.validTo();
            b.status = BlanketStatus.ACTIVE.name();
            b.threshold85Notified = false;
            b.note = PurchasingSupport.trimToNull(req.note());
            b.isDemoData = false;
            b.createdBy = actorId;
            b.updatedBy = actorId;
            b.createdAt = Instant.now();
            b.updatedAt = Instant.now();
            blankets.persist(b);
            if (req.lines() != null) {
                int idx = 1;
                for (BlanketLineDto l : req.lines()) {
                    PurBlanketLines bl = new PurBlanketLines();
                    bl.id = UUID.randomUUID();
                    bl.tenantId = tenantId;
                    bl.blanketId = b.id;
                    bl.lineNo = idx++;
                    bl.itemType = l.itemType() == null ? PurchaseItemType.STOCKABLE.name() : l.itemType();
                    bl.skuId = l.skuId();
                    bl.itemName = PurchasingSupport.requireText(l.itemName(), "item_name");
                    bl.uomCode = l.uomCode() == null ? "UNIT" : l.uomCode();
                    bl.agreedUnitPrice = PurchasingSupport.price(l.agreedUnitPrice());
                    bl.maxQty = l.maxQty();
                    bl.usedQty = BigDecimal.ZERO;
                    bl.isDemoData = false;
                    blanketLines.persist(bl);
                }
            }
            return toBlanketDto(tenantId, b);
        });
    }

    public PoDto createReleasePo(UUID blanketId, PoReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.lines() == null || req.lines().isEmpty()) {
            throw PurchasingSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            PurBlanketOrders b = em.find(PurBlanketOrders.class, blanketId, LockModeType.PESSIMISTIC_WRITE);
            if (b == null || !tenantId.equals(b.tenantId)) {
                throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            }
            if (!BlanketStatus.ACTIVE.name().equals(b.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            BigDecimal total = BigDecimal.ZERO;
            for (PoLineDto l : req.lines()) {
                total = total.add(PurchasingSupport.nz(l.orderedQty()).multiply(PurchasingSupport.nz(l.unitPrice())));
            }
            total = PurchasingSupport.money(total);
            BigDecimal nextUsed = PurchasingSupport.nz(b.usedAmount).add(total);
            if (PurchasingSupport.nz(b.maxAmount).compareTo(BigDecimal.ZERO) > 0 && nextUsed.compareTo(b.maxAmount) > 0) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_BLANKET_CAP_EXCEEDED,
                        Map.of(PurchasingResponseKey.AMOUNT, total,
                                PurchasingResponseKey.LIMIT, b.maxAmount,
                                PurchasingResponseKey.REMAINING, b.maxAmount.subtract(PurchasingSupport.nz(b.usedAmount))));
            }
            b.usedAmount = nextUsed;
            if (PurchasingSupport.nz(b.maxAmount).compareTo(BigDecimal.ZERO) > 0
                    && nextUsed.compareTo(b.maxAmount) >= 0) {
                b.status = BlanketStatus.EXHAUSTED.name();
            }
            b.updatedAt = Instant.now();
            PoDto created = createPoInternal(tenantId, actorId, PoType.RELEASE, blanketId, b.supplierId, req);
            audit.linkDocs(tenantId, "BLANKET", b.id, b.blanketCode, "PO", created.id(), created.poCode(), "RELEASE_PO", false);
            return created;
        });
    }

    public BlanketDto closeBlanket(UUID blanketId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            PurBlanketOrders b = blankets.find("id = ?1 and tenantId = ?2", blanketId, tenantId).firstResult();
            if (b == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            b.status = BlanketStatus.CLOSED.name();
            b.updatedAt = Instant.now();
            return toBlanketDto(tenantId, b);
        });
    }

    // ---------------- PO ----------------

    public PageResult<PoDto> listPos(String statusRaw, UUID supplierId, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        PoStatus status = PurchasingSupport.parseEnum(PoStatus.class, statusRaw, "status");
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                pos.list("tenantId", tenantId).stream()
                        .filter(o -> status == null || status.name().equals(o.status))
                        .filter(o -> supplierId == null || supplierId.equals(o.supplierId))
                        .sorted(Comparator.comparing((PurPurchaseOrders o) -> o.createdAt == null ? Instant.EPOCH : o.createdAt).reversed())
                        .map(o -> toPoDto(tenantId, o)).toList(), p, s));
    }

    public PoDto createPo(PoReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.supplierId() == null || req.lines() == null || req.lines().isEmpty()) {
            throw PurchasingSupport.validation("supplier_id", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> createPoInternal(tenantId, actorId, PoType.STANDARD, null, req.supplierId(), req));
    }

    public PoDto getPo(UUID id) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> toPoDto(tenantId, requirePo(tenantId, id)));
    }

    public PoDto submitPo(UUID id) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            PurPurchaseOrders po = requirePo(tenantId, id);
            if (!PoStatus.DRAFT.name().equals(po.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            po.status = PoStatus.PENDING_APPROVAL.name();
            po.updatedBy = actorId;
            po.updatedAt = Instant.now();
            audit.logApproval(tenantId, "PO", po.id, 1, actorId, ctx.primaryRole(), "SUBMIT", "PO submitted", "WEB", Boolean.TRUE.equals(po.isDemoData));
            return toPoDto(tenantId, po);
        });
    }

    public PoDto decidePo(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        DecisionAction action = PurchasingSupport.parseEnum(DecisionAction.class, req == null ? null : req.decision(), "decision");
        if (action == null) throw PurchasingSupport.validation("decision", "VALIDATION_REQUIRED", Map.of());
        return tx.run(tenantId, () -> {
            PurPurchaseOrders po = requirePo(tenantId, id);
            if (!PoStatus.PENDING_APPROVAL.name().equals(po.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            sod.requireDifferentUser(actorId, po.createdBy, "PO_APPROVAL", true);
            if (action == DecisionAction.APPROVE) {
                if (po.departmentId != null && PurchasingSupport.nz(po.grandTotal).compareTo(BigDecimal.ZERO) > 0) {
                    budgetService.lockAndCommitBudget(tenantId, po.departmentId, "GENERAL",
                            po.grandTotal, "PO", po.id, po.poCode, actorId, Boolean.TRUE.equals(po.isDemoData));
                }
                po.status = PoStatus.CONFIRMED.name();
                List<PurPoLines> lines = poLines.list("tenantId = ?1 and poId = ?2", tenantId, po.id);
                List<InventoryPurchasingApi.IncomingLine> stockLines = lines.stream()
                        .filter(l -> PurchaseItemType.STOCKABLE.name().equals(l.itemType) && l.skuId != null)
                        .map(l -> new InventoryPurchasingApi.IncomingLine(l.skuId, l.orderedQty, l.uomCode))
                        .toList();
                if (!stockLines.isEmpty() && po.warehouseId != null
                        && ctx.isModuleActive("inventory")
                        && inventoryApi != null && !inventoryApi.isUnsatisfied()) {
                    var res = inventoryApi.get().syncPurchaseIncoming(
                            new InventoryPurchasingApi.PurchaseIncomingCommand(
                                    po.id, po.poCode, po.warehouseId, po.expectedDate,
                                    "po-inc:" + po.id, stockLines));
                    po.incomingSyncId = res.incomingSyncId();
                }
            } else {
                po.status = PoStatus.DRAFT.name();
            }
            po.updatedBy = actorId;
            po.updatedAt = Instant.now();
            audit.logApproval(tenantId, "PO", po.id, 2, actorId, ctx.primaryRole(), action.name(),
                    req.comment(), "WEB", Boolean.TRUE.equals(po.isDemoData));
            return toPoDto(tenantId, po);
        });
    }

    public PoDto createChangeOrder(UUID poId, PoChangeReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String reason = PurchasingSupport.requireText(req == null ? null : req.reason(), "reason");
        return tx.run(tenantId, () -> {
            PurPurchaseOrders po = requirePo(tenantId, poId);
            BigDecimal beforeTotal = PurchasingSupport.nz(po.grandTotal);
            BigDecimal sub = BigDecimal.ZERO;
            BigDecimal tax = BigDecimal.ZERO;
            List<PurPoLines> lines = poLines.list("tenantId = ?1 and poId = ?2", tenantId, poId);
            Map<UUID, PoChangeLineReq> edits = new HashMap<>();
            if (req.lines() != null) for (PoChangeLineReq e : req.lines()) edits.put(e.poLineId(), e);
            for (PurPoLines l : lines) {
                PoChangeLineReq e = edits.get(l.id);
                if (e != null) {
                    if (e.newQty() != null) {
                        BigDecimal minQty = PurchasingSupport.nz(l.receivedQty).max(PurchasingSupport.nz(l.billedQty));
                        if (e.newQty().compareTo(minQty) < 0) {
                            throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_PO_QTY_BELOW_RECEIVED_OR_BILLED,
                                    "Cannot reduce PO quantity below received or billed quantity",
                                    Map.of("min_qty", minQty));
                        }
                        l.orderedQty = PurchasingSupport.qty(e.newQty());
                    }
                    if (e.newUnitPrice() != null) l.unitPrice = PurchasingSupport.price(e.newUnitPrice());
                }
                BigDecimal lt = PurchasingSupport.money(l.orderedQty.multiply(l.unitPrice));
                l.lineTotal = lt;
                sub = sub.add(lt);
                tax = tax.add(lt.multiply(PurchasingSupport.nz(l.taxRate)).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP));
            }
            BigDecimal afterTotal = PurchasingSupport.money(sub.add(tax));
            BigDecimal delta = afterTotal.subtract(beforeTotal);
            int nextRev = (po.currentRevision == null ? 1 : po.currentRevision) + 1;
            po.currentRevision = nextRev;
            po.subtotal = PurchasingSupport.money(sub);
            po.taxTotal = PurchasingSupport.money(tax);
            po.grandTotal = afterTotal;
            boolean reapprove = beforeTotal.compareTo(BigDecimal.ZERO) > 0
                    && delta.abs().multiply(new BigDecimal("100")).divide(beforeTotal, 2, RoundingMode.HALF_UP)
                            .compareTo(new BigDecimal("5")) > 0;
            if (reapprove) po.status = PoStatus.PENDING_APPROVAL.name();
            po.updatedBy = actorId;
            po.updatedAt = Instant.now();

            PurPoRevisions rev = new PurPoRevisions();
            rev.id = UUID.randomUUID();
            rev.tenantId = tenantId;
            rev.poId = po.id;
            rev.revisionNo = nextRev;
            rev.changeReason = reason;
            rev.beforeSnapshot = mapper.createObjectNode().put("grand_total", beforeTotal);
            rev.afterSnapshot = mapper.createObjectNode().put("grand_total", afterTotal);
            rev.deltaAmount = delta;
            rev.requiresReapproval = reapprove;
            rev.isDemoData = Boolean.TRUE.equals(po.isDemoData);
            rev.changedBy = actorId;
            rev.createdAt = Instant.now();
            poRevisions.persist(rev);
            return toPoDto(tenantId, po);
        });
    }

    public PoDto closeShort(UUID poId, String reason) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            PurPurchaseOrders po = requirePo(tenantId, poId);
            if (!PoStatus.PARTIALLY_RECEIVED.name().equals(po.status) && !PoStatus.CONFIRMED.name().equals(po.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            BigDecimal unreceivedValue = poLines.list("tenantId = ?1 and poId = ?2", tenantId, poId).stream()
                    .map(l -> PurchasingSupport.nz(l.orderedQty).subtract(PurchasingSupport.nz(l.receivedQty)).max(BigDecimal.ZERO)
                            .multiply(PurchasingSupport.nz(l.unitPrice)))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (po.departmentId != null && unreceivedValue.compareTo(BigDecimal.ZERO) > 0) {
                budgetService.releaseBudgetCommit(tenantId, po.departmentId, "GENERAL",
                        PurchasingSupport.money(unreceivedValue), "PO", po.id, po.poCode, actorId);
            }
            po.status = PoStatus.CLOSED_SHORT.name();
            po.updatedBy = actorId;
            po.updatedAt = Instant.now();
            audit.logDiff(tenantId, "PO", po.id, "status", "PARTIALLY_RECEIVED", "CLOSED_SHORT", reason, actorId, Boolean.TRUE.equals(po.isDemoData));
            return toPoDto(tenantId, po);
        });
    }

    public List<PoRevisionDto> listRevisions(UUID poId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> poRevisions.list("tenantId = ?1 and poId = ?2", tenantId, poId).stream()
                .sorted(Comparator.comparing(r -> r.revisionNo))
                .map(r -> new PoRevisionDto(r.id, r.revisionNo, r.changeReason, r.deltaAmount,
                        Boolean.TRUE.equals(r.requiresReapproval), r.changedBy, r.createdAt))
                .toList());
    }

    public List<DeliveryScheduleDto> listSchedules(UUID poId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> schedules.list("tenantId = ?1 and poId = ?2", tenantId, poId).stream()
                .sorted(Comparator.comparing(s -> s.batchNo))
                .map(s -> new DeliveryScheduleDto(s.id, s.poLineId, s.batchNo, s.expectedDate,
                        s.scheduledQty, s.receivedQty, s.note))
                .toList());
    }

    public List<DeliveryScheduleDto> saveSchedules(UUID poId, List<DeliveryScheduleDto> items) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            requirePo(tenantId, poId);
            schedules.delete("tenantId = ?1 and poId = ?2", tenantId, poId);
            List<DeliveryScheduleDto> out = new ArrayList<>();
            if (items != null) {
                int batch = 1;
                for (DeliveryScheduleDto d : items) {
                    PurPoDeliverySchedules s = new PurPoDeliverySchedules();
                    s.id = UUID.randomUUID();
                    s.tenantId = tenantId;
                    s.poId = poId;
                    s.poLineId = d.poLineId();
                    s.batchNo = d.batchNo() == null ? batch++ : d.batchNo();
                    s.expectedDate = d.expectedDate() == null ? LocalDate.now().plusDays(7) : d.expectedDate();
                    s.scheduledQty = PurchasingSupport.qty(d.scheduledQty());
                    s.receivedQty = PurchasingSupport.qty(d.receivedQty());
                    s.note = d.note();
                    s.isDemoData = false;
                    schedules.persist(s);
                    out.add(new DeliveryScheduleDto(s.id, s.poLineId, s.batchNo, s.expectedDate, s.scheduledQty, s.receivedQty, s.note));
                }
            }
            return out;
        });
    }

    // ---------------- Helpers ----------------

    private PoDto createPoInternal(UUID tenantId, UUID actorId, PoType type, UUID blanketId,
                                   UUID supplierId, PoReq req) {
        PurSuppliers sup = supplierService.requireSupplier(tenantId, supplierId);
        if (SupplierLifecycleStatus.BLACKLISTED.name().equals(sup.lifecycleStatus)) {
            throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_SUPPLIER_BLACKLISTED,
                    "Supplier is blacklisted", Map.of());
        }
        PurPurchaseOrders po = new PurPurchaseOrders();
        po.id = UUID.randomUUID();
        po.tenantId = tenantId;
        po.poCode = PurchasingSupport.genCode(type == PoType.RELEASE ? "RPO" : "PO");
        po.poType = type.name();
        po.blanketOrderId = blanketId;
        po.supplierId = supplierId;
        po.branchId = req.branchId();
        po.departmentId = req.departmentId();
        po.warehouseId = req.warehouseId();
        po.buyerUserId = actorId;
        po.currencyCode = req.currencyCode() == null ? "VND" : req.currencyCode();
        po.paymentTermCode = PurchasingSupport.trimToNull(req.paymentTermCode());
        po.prepaymentPct = PurchasingSupport.nz(req.prepaymentPct());
        po.expectedDate = req.expectedDate() == null ? LocalDate.now().plusDays(7) : req.expectedDate();
        po.currentRevision = 1;
        po.subtotal = BigDecimal.ZERO;
        po.taxTotal = BigDecimal.ZERO;
        po.grandTotal = BigDecimal.ZERO;
        po.status = PoStatus.DRAFT.name();
        po.note = PurchasingSupport.trimToNull(req.note());
        po.isDemoData = false;
        po.createdBy = actorId;
        po.updatedBy = actorId;
        po.createdAt = Instant.now();
        po.updatedAt = Instant.now();
        pos.persist(po);

        BigDecimal sub = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        int idx = 1;
        for (PoLineDto l : req.lines()) {
            BigDecimal q = PurchasingSupport.qty(l.orderedQty());
            BigDecimal p = PurchasingSupport.price(l.unitPrice());
            BigDecimal disc = PurchasingSupport.nz(l.discountPct());
            BigDecimal lineNet = q.multiply(p).multiply(BigDecimal.ONE.subtract(disc.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP)));
            BigDecimal tr = PurchasingSupport.nz(l.taxRate());
            BigDecimal lineTax = lineNet.multiply(tr).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            PurPoLines row = new PurPoLines();
            row.id = UUID.randomUUID();
            row.tenantId = tenantId;
            row.poId = po.id;
            row.lineNo = idx++;
            row.itemType = l.itemType() == null ? PurchaseItemType.STOCKABLE.name() : l.itemType();
            row.skuId = l.skuId();
            row.itemName = PurchasingSupport.requireText(l.itemName(), "item_name");
            row.uomCode = l.uomCode() == null ? "UNIT" : l.uomCode();
            row.baseUomCode = row.uomCode;
            row.uomFactor = PurchasingSupport.nz(l.uomFactor()).compareTo(BigDecimal.ZERO) > 0 ? l.uomFactor() : BigDecimal.ONE;
            row.orderedQty = q;
            row.receivedQty = BigDecimal.ZERO;
            row.acceptedQty = BigDecimal.ZERO;
            row.qcFailedQty = BigDecimal.ZERO;
            row.billedQty = BigDecimal.ZERO;
            row.returnedQty = BigDecimal.ZERO;
            row.unitPrice = p;
            row.discountPct = disc;
            row.taxRate = tr;
            row.lineTotal = PurchasingSupport.money(lineNet);
            row.isDemoData = false;
            poLines.persist(row);
            sub = sub.add(row.lineTotal);
            tax = tax.add(lineTax);
        }
        po.subtotal = PurchasingSupport.money(sub);
        po.taxTotal = PurchasingSupport.money(tax);
        po.grandTotal = PurchasingSupport.money(sub.add(tax));
        return toPoDto(tenantId, po);
    }

    private BidMatrixDto buildBidMatrix(UUID tenantId, PurRfqs r) {
        List<PurRfqLines> lines = rfqLines.list("tenantId = ?1 and rfqId = ?2", tenantId, r.id);
        List<PurSupplierQuotations> qs = quotations.list("tenantId = ?1 and rfqId = ?2 and quoteRound = ?3",
                tenantId, r.id, r.quoteRound == null ? 1 : r.quoteRound);
        List<BidRowDto> rows = new ArrayList<>();
        for (PurRfqLines rl : lines) {
            List<BidCellDto> cells = new ArrayList<>();
            BigDecimal lowest = null;
            for (PurSupplierQuotations q : qs) {
                PurQuotationLines ql = quotationLines.find("tenantId = ?1 and quotationId = ?2 and rfqLineId = ?3",
                        tenantId, q.id, rl.id).firstResult();
                if (ql == null) continue;
                if (lowest == null || ql.effectiveLandedUnitPrice.compareTo(lowest) < 0) {
                    lowest = ql.effectiveLandedUnitPrice;
                }
            }
            for (PurSupplierQuotations q : qs) {
                PurQuotationLines ql = quotationLines.find("tenantId = ?1 and quotationId = ?2 and rfqLineId = ?3",
                        tenantId, q.id, rl.id).firstResult();
                if (ql == null) continue;
                PurSuppliers sup = suppliers.findById(q.supplierId);
                boolean isLow = lowest != null && ql.effectiveLandedUnitPrice.compareTo(lowest) == 0;
                cells.add(new BidCellDto(q.supplierId, sup == null ? "" : sup.name, ql.id,
                        ql.baseUnitPrice, ql.effectiveLandedUnitPrice, q.leadTimeDays, isLow, Boolean.TRUE.equals(ql.isAwarded)));
            }
            rows.add(new BidRowDto(rl.id, rl.itemName, rl.baseUomCode, rl.qty, cells));
        }
        return new BidMatrixDto(r.id, r.rfqCode, r.quoteRound, r.status, rows);
    }

    private PurRfqs requireRfq(UUID tenantId, UUID id) {
        PurRfqs r = rfqs.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
        if (r == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
        return r;
    }

    private PurPurchaseOrders requirePo(UUID tenantId, UUID id) {
        PurPurchaseOrders o = pos.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
        if (o == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
        return o;
    }

    private RfqDto toRfqDto(UUID tenantId, PurRfqs r) {
        List<RfqLineDto> ls = rfqLines.list("tenantId = ?1 and rfqId = ?2", tenantId, r.id).stream()
                .sorted(Comparator.comparing(l -> l.lineNo))
                .map(l -> new RfqLineDto(l.id, l.lineNo, l.itemType, l.skuId, l.itemName, l.baseUomCode, l.qty, l.awardedSupplierId)).toList();
        List<RfqSupplierDto> ss = rfqSuppliers.list("tenantId = ?1 and rfqId = ?2", tenantId, r.id).stream()
                .map(s -> {
                    PurSuppliers sup = suppliers.findById(s.supplierId);
                    return new RfqSupplierDto(s.supplierId, sup == null ? "" : sup.supplierCode, sup == null ? "" : sup.name, s.inviteEmail, s.inviteStatus);
                }).toList();
        return new RfqDto(r.id, r.rfqCode, r.title, r.quoteRound, r.quoteDeadline, r.deliveryTerms,
                r.status, r.awardJustification, Boolean.TRUE.equals(r.isDemoData), ls, ss, r.createdAt);
    }

    private BlanketDto toBlanketDto(UUID tenantId, PurBlanketOrders b) {
        PurSuppliers sup = suppliers.findById(b.supplierId);
        BigDecimal max = PurchasingSupport.nz(b.maxAmount);
        BigDecimal used = PurchasingSupport.nz(b.usedAmount);
        BigDecimal pct = max.compareTo(BigDecimal.ZERO) > 0
                ? used.multiply(new BigDecimal("100")).divide(max, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        List<BlanketLineDto> ls = blanketLines.list("tenantId = ?1 and blanketId = ?2", tenantId, b.id).stream()
                .map(l -> new BlanketLineDto(l.id, l.lineNo, l.itemType, l.skuId, l.itemName, l.uomCode, l.agreedUnitPrice, l.maxQty, l.usedQty)).toList();
        return new BlanketDto(b.id, b.blanketCode, b.supplierId, sup == null ? "" : sup.name,
                b.capType, b.maxAmount, b.usedAmount, pct, b.validFrom, b.validTo, b.status, ls);
    }

    public PoDto toPoDto(UUID tenantId, PurPurchaseOrders o) {
        PurSuppliers sup = suppliers.findById(o.supplierId);
        List<PoLineDto> ls = poLines.list("tenantId = ?1 and poId = ?2", tenantId, o.id).stream()
                .sorted(Comparator.comparing(l -> l.lineNo))
                .map(l -> new PoLineDto(l.id, l.lineNo, l.itemType, l.skuId, l.itemName, l.uomCode,
                        l.uomFactor, l.orderedQty, l.receivedQty, l.acceptedQty, l.qcFailedQty,
                        l.billedQty, l.returnedQty, l.unitPrice, l.discountPct, l.taxRate, l.lineTotal)).toList();
        return new PoDto(o.id, o.poCode, o.poType, o.blanketOrderId, o.supplierId,
                sup == null ? "" : sup.name, o.branchId, o.departmentId, o.warehouseId,
                o.buyerUserId, o.currencyCode, o.prepaymentPct, o.expectedDate,
                o.subtotal, o.taxTotal, o.grandTotal, o.currentRevision, o.status,
                o.incomingSyncId, Boolean.TRUE.equals(o.isDemoData), ls, o.createdAt);
    }
}
