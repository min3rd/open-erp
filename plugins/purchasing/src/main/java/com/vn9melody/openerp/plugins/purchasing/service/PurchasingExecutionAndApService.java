package com.vn9melody.openerp.plugins.purchasing.service;

import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.inventory.api.InventoryPurchasingApi;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.dto.PurchasingDtos.*;
import com.vn9melody.openerp.plugins.purchasing.entity.*;
import com.vn9melody.openerp.plugins.purchasing.enums.PurchasingEnums.*;
import com.vn9melody.openerp.plugins.purchasing.repository.*;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** SES, Landed Cost, Vendor Bills & 3-Way Match, Payments, AP, Returns, Debit Notes & Audit (FL08–FL12). */
@ApplicationScoped
public class PurchasingExecutionAndApService {

    @Inject PurchasingContextSupport ctx;
    @Inject PurchasingTx tx;
    @Inject PurSodGuard sod;
    @Inject PurchasingAuditService audit;
    @Inject PurchasingBudgetAndPrService budgetService;
    @Inject Instance<InventoryPurchasingApi> inventoryApi;
    @Inject Instance<ModuleEventPublisher> eventPublisher;

    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseOrdersRepository pos;
    @Inject @PersistenceUnit("pu-purchasing") PurPoLinesRepository poLines;
    @Inject @PersistenceUnit("pu-purchasing") PurSuppliersRepository suppliers;
    @Inject @PersistenceUnit("pu-purchasing") PurTenantPoliciesRepository policies;
    @Inject @PersistenceUnit("pu-purchasing") PurServiceEntrySheetsRepository sesRepo;
    @Inject @PersistenceUnit("pu-purchasing") PurSesLinesRepository sesLines;
    @Inject @PersistenceUnit("pu-purchasing") PurLandedCostVouchersRepository lcvRepo;
    @Inject @PersistenceUnit("pu-purchasing") PurLandedCostAllocationsRepository lcvAllocs;
    @Inject @PersistenceUnit("pu-purchasing") PurVendorBillsRepository bills;
    @Inject @PersistenceUnit("pu-purchasing") PurVendorBillLinesRepository billLines;
    @Inject @PersistenceUnit("pu-purchasing") PurVendorPaymentsRepository payments;
    @Inject @PersistenceUnit("pu-purchasing") PurPaymentAllocationsRepository payAllocs;
    @Inject @PersistenceUnit("pu-purchasing") PurApLedgerRepository apLedger;
    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseReturnsRepository returns;
    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseReturnLinesRepository returnLines;
    @Inject @PersistenceUnit("pu-purchasing") PurDebitNotesRepository debitNotes;
    @Inject @PersistenceUnit("pu-purchasing") PurApprovalLogsRepository approvalLogs;
    @Inject @PersistenceUnit("pu-purchasing") PurFieldAuditDiffsRepository fieldDiffs;
    @Inject @PersistenceUnit("pu-purchasing") PurDocumentLineageRepository lineage;

    // ---------------- SES ----------------

    public PageResult<SesDto> listSes(int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                sesRepo.list("tenantId", tenantId).stream()
                        .sorted(Comparator.comparing((PurServiceEntrySheets s) -> s.createdAt == null ? Instant.EPOCH : s.createdAt).reversed())
                        .map(s -> toSesDto(tenantId, s)).toList(),
                PurchasingSupport.page(page), PurchasingSupport.size(size)));
    }

    public SesDto createSes(SesReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.poId() == null || req.lines() == null || req.lines().isEmpty()) {
            throw PurchasingSupport.validation("po_id", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            PurPurchaseOrders po = requirePo(tenantId, req.poId());
            // Strict SoD: Buyer who owns PO cannot accept SES for it!
            sod.requireDifferentUserStrict(actorId, po.buyerUserId, "SES_ACCEPTANCE");

            PurServiceEntrySheets ses = new PurServiceEntrySheets();
            ses.id = UUID.randomUUID();
            ses.tenantId = tenantId;
            ses.sesCode = PurchasingSupport.genCode("SES");
            ses.poId = po.id;
            ses.acceptanceDate = req.acceptanceDate() == null ? LocalDate.now() : req.acceptanceDate();
            ses.acceptorUserId = actorId;
            ses.totalAcceptedAmount = BigDecimal.ZERO;
            ses.status = SesStatus.PENDING_APPROVAL.name();
            ses.note = PurchasingSupport.trimToNull(req.note());
            ses.isDemoData = Boolean.TRUE.equals(po.isDemoData);
            ses.createdBy = actorId;
            ses.updatedBy = actorId;
            ses.createdAt = Instant.now();
            ses.updatedAt = Instant.now();
            sesRepo.persist(ses);

            BigDecimal total = BigDecimal.ZERO;
            for (SesLineDto l : req.lines()) {
                PurPoLines pol = poLines.find("id = ?1 and tenantId = ?2 and poId = ?3",
                        l.poLineId(), tenantId, po.id).firstResult();
                if (pol == null) {
                    throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND,
                            Map.of("po_line_id", String.valueOf(l.poLineId()), "po_id", po.id.toString()));
                }
                BigDecimal avail = PurchasingSupport.nz(pol.orderedQty).subtract(PurchasingSupport.nz(pol.acceptedQty));
                if (l.acceptedQty().compareTo(avail) > 0) {
                    throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_SES_QTY_EXCEEDED,
                            "Accepted quantity exceeds remaining ordered quantity", Map.of("remaining", avail));
                }
                BigDecimal amt = PurchasingSupport.money(l.acceptedQty().multiply(PurchasingSupport.nz(pol.unitPrice)));
                PurSesLines sl = new PurSesLines();
                sl.id = UUID.randomUUID();
                sl.tenantId = tenantId;
                sl.sesId = ses.id;
                sl.poLineId = pol.id;
                sl.acceptedQty = PurchasingSupport.qty(l.acceptedQty());
                sl.completionPct = l.completionPct() == null ? new BigDecimal("100") : l.completionPct();
                sl.unitPrice = pol.unitPrice;
                sl.lineAmount = amt;
                sl.isDemoData = Boolean.TRUE.equals(po.isDemoData);
                sesLines.persist(sl);
                total = total.add(amt);
            }
            ses.totalAcceptedAmount = PurchasingSupport.money(total);
            return toSesDto(tenantId, ses);
        });
    }

    public SesDto decideSes(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        DecisionAction action = PurchasingSupport.parseEnum(DecisionAction.class, req == null ? null : req.decision(), "decision");
        if (action == null) throw PurchasingSupport.validation("decision", "VALIDATION_REQUIRED", Map.of());
        return tx.run(tenantId, () -> {
            PurServiceEntrySheets ses = sesRepo.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
            if (ses == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            PurPurchaseOrders po = requirePo(tenantId, ses.poId);
            sod.requireDifferentUserStrict(actorId, ses.acceptorUserId, "SES_APPROVE");
            if (action == DecisionAction.APPROVE) {
                ses.status = SesStatus.APPROVED.name();
                for (PurSesLines sl : sesLines.list("tenantId = ?1 and sesId = ?2", tenantId, ses.id)) {
                    PurPoLines pol = poLines.find("id = ?1 and tenantId = ?2 and poId = ?3",
                            sl.poLineId, tenantId, po.id).firstResult();
                    if (pol != null) {
                        pol.receivedQty = PurchasingSupport.nz(pol.receivedQty).add(sl.acceptedQty);
                        pol.acceptedQty = PurchasingSupport.nz(pol.acceptedQty).add(sl.acceptedQty);
                    }
                }
                refreshPoReceiptStatus(tenantId, po);
                audit.linkDocs(tenantId, "PO", po.id, po.poCode, "SES", ses.id, ses.sesCode, "ACCEPTED_BY_SES", Boolean.TRUE.equals(po.isDemoData));
            } else {
                ses.status = SesStatus.REJECTED.name();
            }
            ses.updatedBy = actorId;
            ses.updatedAt = Instant.now();
            return toSesDto(tenantId, ses);
        });
    }

    // ---------------- Landed Cost ----------------

    public PageResult<LandedCostDto> listLandedCosts(int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                lcvRepo.list("tenantId", tenantId).stream()
                        .map(v -> toLcvDto(tenantId, v)).toList(),
                PurchasingSupport.page(page), PurchasingSupport.size(size)));
    }

    public List<LandedCostAllocationDto> previewLandedCost(LandedCostReq req) {
        LandedCostMethod method = req.allocationMethod() == null ? LandedCostMethod.BY_VALUE
                : PurchasingSupport.parseEnum(LandedCostMethod.class, req.allocationMethod(), "allocation_method");
        List<LandedCostAllocationDto> items = req.items() == null ? List.of() : req.items();
        if (items.isEmpty()) return List.of();
        BigDecimal totalCharge = PurchasingSupport.money(req.totalChargeAmount());
        BigDecimal denom = BigDecimal.ZERO;
        for (LandedCostAllocationDto it : items) {
            BigDecimal driver = driverFor(method, it);
            if (method == LandedCostMethod.BY_WEIGHT_VOLUME && driver.compareTo(BigDecimal.ZERO) <= 0) {
                throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_LANDED_COST_WEIGHT_MISSING,
                        "Weight is required for BY_WEIGHT_VOLUME allocation", Map.of());
            }
            denom = denom.add(driver);
        }
        List<LandedCostAllocationDto> out = new ArrayList<>();
        BigDecimal allocatedSoFar = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            LandedCostAllocationDto it = items.get(i);
            BigDecimal alloc;
            if (i == items.size() - 1) {
                // Assign rounding remainder strictly to the last line so sum == 100%
                alloc = totalCharge.subtract(allocatedSoFar);
            } else {
                alloc = denom.compareTo(BigDecimal.ZERO) > 0
                        ? totalCharge.multiply(driverFor(method, it)).divide(denom, 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                allocatedSoFar = allocatedSoFar.add(alloc);
            }
            out.add(new LandedCostAllocationDto(it.grVoucherId(), it.grVoucherCode(), it.skuId(),
                    it.baseValue(), it.weight(), alloc, alloc, BigDecimal.ZERO));
        }
        return out;
    }

    public LandedCostDto createLandedCost(LandedCostReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        List<LandedCostAllocationDto> preview = previewLandedCost(req);
        return tx.run(tenantId, () -> {
            PurLandedCostVouchers v = new PurLandedCostVouchers();
            v.id = UUID.randomUUID();
            v.tenantId = tenantId;
            v.lcvCode = PurchasingSupport.genCode("LCV");
            v.allocationMethod = req.allocationMethod() == null ? LandedCostMethod.BY_VALUE.name() : req.allocationMethod();
            v.totalChargeAmount = PurchasingSupport.money(req.totalChargeAmount());
            v.status = LandedCostStatus.DRAFT.name();
            v.note = PurchasingSupport.trimToNull(req.note());
            v.isDemoData = false;
            v.createdBy = actorId;
            v.createdAt = Instant.now();
            v.updatedAt = Instant.now();
            lcvRepo.persist(v);
            for (LandedCostAllocationDto a : preview) {
                PurLandedCostAllocations row = new PurLandedCostAllocations();
                row.id = UUID.randomUUID();
                row.tenantId = tenantId;
                row.lcvId = v.id;
                row.grVoucherId = a.grVoucherId() == null ? UUID.randomUUID() : a.grVoucherId();
                row.grVoucherCode = a.grVoucherCode();
                row.skuId = a.skuId();
                row.baseValue = PurchasingSupport.money(a.baseValue());
                row.allocatedAmount = PurchasingSupport.money(a.allocatedAmount());
                row.stockPortion = row.allocatedAmount;
                row.cogsPortion = BigDecimal.ZERO;
                row.isDemoData = false;
                lcvAllocs.persist(row);
            }
            return toLcvDto(tenantId, v);
        });
    }

    public LandedCostDto postLandedCost(UUID id) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            PurLandedCostVouchers v = lcvRepo.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
            if (v == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            List<PurLandedCostAllocations> rows = lcvAllocs.list("tenantId = ?1 and lcvId = ?2", tenantId, id);
            if (ctx.isModuleActive("inventory") && inventoryApi != null && !inventoryApi.isUnsatisfied()) {
                inventoryApi.get().applyLandedCost(new InventoryPurchasingApi.LandedCostApplyCommand(
                        v.id, v.lcvCode, rows.stream().map(a -> new InventoryPurchasingApi.LandedCostLine(
                                a.grVoucherId, a.skuId, a.allocatedAmount)).toList()));
            }
            v.status = LandedCostStatus.POSTED.name();
            v.postedAt = Instant.now();
            v.postedBy = actorId;
            v.updatedAt = Instant.now();
            return toLcvDto(tenantId, v);
        });
    }

    // ---------------- Vendor Bills & 3-Way Match ----------------

    public PageResult<BillDto> listBills(String matchStatusRaw, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        BillMatchStatus ms = PurchasingSupport.parseEnum(BillMatchStatus.class, matchStatusRaw, "match_status");
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                bills.list("tenantId", tenantId).stream()
                        .filter(b -> ms == null || ms.name().equals(b.matchStatus))
                        .sorted(Comparator.comparing((PurVendorBills b) -> b.createdAt == null ? Instant.EPOCH : b.createdAt).reversed())
                        .map(b -> toBillDto(tenantId, b)).toList(),
                PurchasingSupport.page(page), PurchasingSupport.size(size)));
    }

    public BillDto createBill(BillReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String series = PurchasingSupport.requireText(req == null ? null : req.invoiceSeries(), "invoice_series");
        String number = PurchasingSupport.requireText(req.invoiceNumber(), "invoice_number");
        if (req.supplierId() == null || req.lines() == null || req.lines().isEmpty()) {
            throw PurchasingSupport.validation("supplier_id", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            long dup = bills.count(
                    "tenantId = ?1 and supplierId = ?2 and invoiceSeries = ?3 and invoiceNumber = ?4 and status <> 'CANCELLED'",
                    tenantId, req.supplierId(), series, number);
            if (dup > 0) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_DUPLICATE_INVOICE, Map.of());
            }
            PurVendorBills b = new PurVendorBills();
            b.id = UUID.randomUUID();
            b.tenantId = tenantId;
            b.billCode = PurchasingSupport.genCode("BILL");
            b.supplierId = req.supplierId();
            b.poId = req.poId();
            b.invoiceSeries = series;
            b.invoiceNumber = number;
            b.invoiceDate = req.invoiceDate() == null ? LocalDate.now() : req.invoiceDate();
            b.dueDate = req.dueDate() == null ? b.invoiceDate.plusDays(30) : req.dueDate();
            b.paidAmount = BigDecimal.ZERO.setScale(2);
            b.subtotal = BigDecimal.ZERO.setScale(2);
            b.taxTotal = BigDecimal.ZERO.setScale(2);
            b.grandTotal = BigDecimal.ZERO.setScale(2);
            b.matchStatus = BillMatchStatus.PENDING.name();
            b.status = BillStatus.DRAFT.name();
            b.isDemoData = false;
            b.createdBy = actorId;
            b.updatedBy = actorId;
            b.createdAt = Instant.now();
            b.updatedAt = Instant.now();
            bills.persist(b);

            BigDecimal sub = BigDecimal.ZERO;
            BigDecimal tax = BigDecimal.ZERO;
            for (BillLineDto l : req.lines()) {
                BigDecimal q = PurchasingSupport.qty(l.billedQty());
                BigDecimal factor = PurchasingSupport.nz(l.uomFactor()).compareTo(BigDecimal.ZERO) > 0 ? l.uomFactor() : BigDecimal.ONE;
                BigDecimal price = PurchasingSupport.price(l.billedUnitPrice());
                BigDecimal lt = PurchasingSupport.money(q.multiply(price));
                BigDecimal tr = PurchasingSupport.nz(l.taxRate());
                BigDecimal ltax = lt.multiply(tr).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                PurVendorBillLines row = new PurVendorBillLines();
                row.id = UUID.randomUUID();
                row.tenantId = tenantId;
                row.billId = b.id;
                row.poLineId = l.poLineId();
                row.skuId = l.skuId();
                row.itemName = PurchasingSupport.requireText(l.itemName(), "item_name");
                row.billedUomCode = l.billedUomCode() == null ? "UNIT" : l.billedUomCode();
                row.uomFactor = factor;
                row.billedQty = q;
                row.baseBilledQty = q.multiply(factor).setScale(6, RoundingMode.HALF_UP);
                row.billedUnitPrice = price;
                row.baseUnitPrice = price.divide(factor, 4, RoundingMode.HALF_UP);
                row.poUnitPriceSnapshot = BigDecimal.ZERO;
                row.acceptedQtySnapshot = BigDecimal.ZERO;
                row.qtyVariance = BigDecimal.ZERO;
                row.priceVariancePct = BigDecimal.ZERO;
                row.taxRate = tr;
                row.lineTotal = lt;
                row.lineMatchResult = "MATCHED";
                row.isDemoData = false;
                billLines.persist(row);
                sub = sub.add(lt);
                tax = tax.add(ltax);
            }
            b.subtotal = PurchasingSupport.money(sub);
            b.taxTotal = PurchasingSupport.money(tax);
            b.grandTotal = PurchasingSupport.money(sub.add(tax));
            runThreeWayMatchInternal(tenantId, b);
            return toBillDto(tenantId, b);
        });
    }

    public ThreeWayMatchDto getThreeWayMatch(UUID billId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> toMatchDto(tenantId, requireBill(tenantId, billId)));
    }

    public ThreeWayMatchDto rerunMatch(UUID billId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            PurVendorBills b = requireBill(tenantId, billId);
            if (BillStatus.READY_FOR_PAYMENT.name().equals(b.status) || BillStatus.PAID.name().equals(b.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            runThreeWayMatchInternal(tenantId, b);
            return toMatchDto(tenantId, b);
        });
    }

    public BillDto decideVarianceOverride(UUID billId, VarianceOverrideReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String reason = PurchasingSupport.requireText(req == null ? null : req.reason(), "reason");
        return tx.run(tenantId, () -> {
            PurVendorBills b = requireBill(tenantId, billId);
            sod.requireDifferentUserStrict(actorId, b.createdBy, "VARIANCE_OVERRIDE");
            b.matchStatus = BillMatchStatus.OVERRIDE_APPROVED.name();
            b.status = BillStatus.MATCHED.name();
            b.overrideReason = reason;
            b.overrideByUserId = actorId;
            b.updatedBy = actorId;
            b.updatedAt = Instant.now();
            audit.logApproval(tenantId, "BILL", b.id, 2, actorId, ctx.primaryRole(), "APPROVE",
                    "Variance override: " + reason, "WEB", Boolean.TRUE.equals(b.isDemoData));
            return toBillDto(tenantId, b);
        });
    }

    public BillDto postBill(UUID billId) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            PurVendorBills b = requireBill(tenantId, billId);
            if (!BillMatchStatus.MATCHED.name().equals(b.matchStatus)
                    && !BillMatchStatus.OVERRIDE_APPROVED.name().equals(b.matchStatus)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_THREE_WAY_MISMATCH, Map.of());
            }
            b.status = BillStatus.READY_FOR_PAYMENT.name();
            b.updatedBy = actorId;
            b.updatedAt = Instant.now();
            for (PurVendorBillLines l : billLines.list("tenantId = ?1 and billId = ?2", tenantId, b.id)) {
                if (l.poLineId != null) {
                    PurPoLines pol = poLines.findById(l.poLineId);
                    if (pol != null) {
                        pol.billedQty = PurchasingSupport.nz(pol.billedQty).add(l.baseBilledQty);
                    }
                }
            }
            if (b.poId != null) {
                PurPurchaseOrders po = pos.findById(b.poId);
                if (po != null && po.departmentId != null) {
                    budgetService.moveCommitToActual(tenantId, po.departmentId, "GENERAL",
                            b.grandTotal, "BILL", b.id, b.billCode, actorId);
                }
                if (po != null) {
                    audit.linkDocs(tenantId, "PO", po.id, po.poCode, "BILL", b.id, b.billCode, "BILLED", Boolean.TRUE.equals(b.isDemoData));
                }
            }
            appendApLedger(tenantId, b.supplierId, "BILL_CREDIT", b.grandTotal, BigDecimal.ZERO,
                    "BILL", b.id, b.billCode, b.dueDate, "Posted vendor bill", actorId, Boolean.TRUE.equals(b.isDemoData));
            if (eventPublisher != null && !eventPublisher.isUnsatisfied()) {
                PurSuppliers sup = b.supplierId == null ? null : suppliers.findById(b.supplierId);
                Map<String, Object> evtPayload = new java.util.LinkedHashMap<>();
                evtPayload.put("bill_id", b.id.toString());
                evtPayload.put("bill_code", b.billCode);
                evtPayload.put("supplier_id", b.supplierId == null ? null : b.supplierId.toString());
                evtPayload.put("supplier_name", sup == null ? "" : sup.name);
                evtPayload.put("amount", PurchasingSupport.nz(b.grandTotal));
                evtPayload.put("subtotal", PurchasingSupport.nz(b.subtotal));
                evtPayload.put("tax_amount", PurchasingSupport.nz(b.taxTotal));
                evtPayload.put("currency_code", sup != null && sup.currencyCode != null ? sup.currencyCode : "VND");
                evtPayload.put("due_date", b.dueDate == null ? null : b.dueDate.toString());
                eventPublisher.get().publish(tenantId, "purchasing.vendor_bill.posted",
                        "VENDOR_BILL", b.id.toString(), evtPayload, "purchasing");
            }
            return toBillDto(tenantId, b);
        });
    }

    // ---------------- Payments / AP Ledger / AP Aging ----------------

    public PageResult<PaymentDto> listPayments(int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                payments.list("tenantId", tenantId).stream()
                        .sorted(Comparator.comparing((PurVendorPayments p) -> p.createdAt == null ? Instant.EPOCH : p.createdAt).reversed())
                        .map(p -> {
                            PurSuppliers s = suppliers.findById(p.supplierId);
                            return new PaymentDto(p.id, p.paymentCode, p.supplierId, s == null ? "" : s.name,
                                    p.paymentType, p.paymentDate, p.methodCode, p.amount,
                                    p.unallocatedAmount, p.status, p.note);
                        }).toList(),
                PurchasingSupport.page(page), PurchasingSupport.size(size)));
    }

    public PaymentDto createPayment(PaymentReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.supplierId() == null || req.amount() == null) {
            throw PurchasingSupport.validation("supplier_id", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            PurSuppliers sup = suppliers.find("id = ?1 and tenantId = ?2", req.supplierId(), tenantId).firstResult();
            if (sup == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_SUPPLIER_NOT_FOUND, Map.of());
            if (Boolean.TRUE.equals(sup.paymentHoldPendingBank)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_BANK_CHANGE_PENDING_APPROVAL, Map.of());
            }
            BigDecimal amt = PurchasingSupport.money(req.amount());
            PaymentType ptype = req.paymentType() == null ? PaymentType.BILL_PAYMENT
                    : PurchasingSupport.parseEnum(PaymentType.class, req.paymentType(), "payment_type");
            PurVendorPayments p = new PurVendorPayments();
            p.id = UUID.randomUUID();
            p.tenantId = tenantId;
            p.paymentCode = PurchasingSupport.genCode("PAY");
            p.supplierId = sup.id;
            p.paymentType = ptype.name();
            p.paymentDate = req.paymentDate() == null ? LocalDate.now() : req.paymentDate();
            p.methodCode = req.methodCode() == null ? "BANK_TRANSFER" : req.methodCode();
            p.amount = amt;
            p.unallocatedAmount = amt;
            p.status = PaymentStatus.POSTED.name();
            p.note = PurchasingSupport.trimToNull(req.note());
            p.isDemoData = false;
            p.createdBy = actorId;
            p.createdAt = Instant.now();
            p.updatedAt = Instant.now();
            payments.persist(p);

            if (req.billId() != null) {
                PurVendorBills b = requireBill(tenantId, req.billId());
                BigDecimal remain = PurchasingSupport.nz(b.grandTotal).subtract(PurchasingSupport.nz(b.paidAmount));
                BigDecimal applied = amt.min(remain).max(BigDecimal.ZERO);
                if (applied.compareTo(BigDecimal.ZERO) > 0) {
                    b.paidAmount = PurchasingSupport.money(PurchasingSupport.nz(b.paidAmount).add(applied));
                    b.status = b.paidAmount.compareTo(b.grandTotal) >= 0 ? BillStatus.PAID.name() : BillStatus.PARTIALLY_PAID.name();
                    p.unallocatedAmount = amt.subtract(applied);
                    PurPaymentAllocations pa = new PurPaymentAllocations();
                    pa.id = UUID.randomUUID();
                    pa.tenantId = tenantId;
                    pa.paymentId = p.id;
                    pa.billId = b.id;
                    pa.allocatedAmount = applied;
                    pa.isDemoData = false;
                    pa.createdAt = Instant.now();
                    payAllocs.persist(pa);
                }
            }
            appendApLedger(tenantId, sup.id, ptype == PaymentType.PREPAYMENT ? "PREPAYMENT_DEBIT" : "PAYMENT_DEBIT",
                    BigDecimal.ZERO, amt, "PAYMENT", p.id, p.paymentCode, null, p.note, actorId, false);
            return new PaymentDto(p.id, p.paymentCode, p.supplierId, sup.name, p.paymentType,
                    p.paymentDate, p.methodCode, p.amount, p.unallocatedAmount, p.status, p.note);
        });
    }

    public PaymentDto offsetPayment(UUID paymentId, OffsetReq req) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            PurVendorPayments p = payments.find("id = ?1 and tenantId = ?2", paymentId, tenantId).firstResult();
            if (p == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            BigDecimal amt = PurchasingSupport.money(req.amount());
            if (amt.compareTo(PurchasingSupport.nz(p.unallocatedAmount)) > 0) {
                throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_VALIDATION_FAILED, "Amount exceeds unallocated balance", Map.of());
            }
            PurVendorBills b = requireBill(tenantId, req.billId());
            b.paidAmount = PurchasingSupport.money(PurchasingSupport.nz(b.paidAmount).add(amt));
            b.status = b.paidAmount.compareTo(b.grandTotal) >= 0 ? BillStatus.PAID.name() : BillStatus.PARTIALLY_PAID.name();
            p.unallocatedAmount = p.unallocatedAmount.subtract(amt);
            PurPaymentAllocations pa = new PurPaymentAllocations();
            pa.id = UUID.randomUUID();
            pa.tenantId = tenantId;
            pa.paymentId = p.id;
            pa.billId = b.id;
            pa.debitNoteId = req.debitNoteId();
            pa.allocatedAmount = amt;
            pa.isDemoData = false;
            pa.createdAt = Instant.now();
            payAllocs.persist(pa);
            PurSuppliers s = suppliers.findById(p.supplierId);
            return new PaymentDto(p.id, p.paymentCode, p.supplierId, s == null ? "" : s.name, p.paymentType,
                    p.paymentDate, p.methodCode, p.amount, p.unallocatedAmount, p.status, p.note);
        });
    }

    public PaymentDto reversePayment(UUID paymentId, String reason) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String r = PurchasingSupport.requireText(reason, "reason");
        return tx.run(tenantId, () -> {
            PurVendorPayments p = payments.find("id = ?1 and tenantId = ?2", paymentId, tenantId).firstResult();
            if (p == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            sod.requireDifferentUserStrict(actorId, p.createdBy, "PAYMENT_REVERSAL");
            if (PaymentStatus.REVERSED.name().equals(p.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            p.status = PaymentStatus.REVERSED.name();
            p.reversalReason = r;
            p.updatedAt = Instant.now();
            appendApLedger(tenantId, p.supplierId, "REVERSAL", p.amount, BigDecimal.ZERO,
                    "PAYMENT", p.id, p.paymentCode, null, "Reversal: " + r, actorId, Boolean.TRUE.equals(p.isDemoData));
            PurSuppliers s = suppliers.findById(p.supplierId);
            return new PaymentDto(p.id, p.paymentCode, p.supplierId, s == null ? "" : s.name, p.paymentType,
                    p.paymentDate, p.methodCode, p.amount, p.unallocatedAmount, p.status, p.note);
        });
    }

    public PageResult<ApLedgerDto> listApLedger(UUID supplierId, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                (supplierId == null ? apLedger.list("tenantId", tenantId)
                        : apLedger.list("tenantId = ?1 and supplierId = ?2", tenantId, supplierId)).stream()
                        .sorted(Comparator.comparing((PurApLedger l) -> l.createdAt).reversed())
                        .map(l -> {
                            PurSuppliers s = suppliers.findById(l.supplierId);
                            return new ApLedgerDto(l.id, l.supplierId, s == null ? "" : s.name, l.entryType,
                                    l.creditAmount, l.debitAmount, l.runningBalance, l.refDocType,
                                    l.refDocCode, l.dueDate, l.createdAt);
                        }).toList(),
                PurchasingSupport.page(page), PurchasingSupport.size(size)));
    }

    public ApAgingReportDto getApAging(LocalDate asOf) {
        UUID tenantId = ctx.tenantId();
        LocalDate ref = asOf == null ? LocalDate.now() : asOf;
        return tx.run(tenantId, () -> {
            List<PurVendorBills> openBills = bills.list("tenantId", tenantId).stream()
                    .filter(b -> BillStatus.READY_FOR_PAYMENT.name().equals(b.status) || BillStatus.PARTIALLY_PAID.name().equals(b.status))
                    .toList();
            Map<UUID, BigDecimal[]> buckets = new HashMap<>();
            for (PurVendorBills b : openBills) {
                BigDecimal due = PurchasingSupport.nz(b.grandTotal).subtract(PurchasingSupport.nz(b.paidAmount)).max(BigDecimal.ZERO);
                if (due.compareTo(BigDecimal.ZERO) <= 0) continue;
                long days = ChronoUnit.DAYS.between(b.dueDate == null ? ref : b.dueDate, ref);
                BigDecimal[] arr = buckets.computeIfAbsent(b.supplierId, k -> new BigDecimal[]{
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
                if (days <= 0) arr[0] = arr[0].add(due);
                else if (days <= 30) arr[1] = arr[1].add(due);
                else if (days <= 60) arr[2] = arr[2].add(due);
                else if (days <= 90) arr[3] = arr[3].add(due);
                else arr[4] = arr[4].add(due);
            }
            List<ApAgingRowDto> rows = new ArrayList<>();
            BigDecimal[] totals = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
            for (var e : buckets.entrySet()) {
                BigDecimal[] a = e.getValue();
                BigDecimal tot = a[0].add(a[1]).add(a[2]).add(a[3]).add(a[4]);
                for (int i = 0; i < 5; i++) totals[i] = totals[i].add(a[i]);
                PurSuppliers s = suppliers.findById(e.getKey());
                rows.add(new ApAgingRowDto(e.getKey(), s == null ? "" : s.name, a[0], a[1], a[2], a[3], a[4], tot));
            }
            BigDecimal grand = totals[0].add(totals[1]).add(totals[2]).add(totals[3]).add(totals[4]);
            return new ApAgingReportDto(ref, totals[0], totals[1], totals[2], totals[3], totals[4], grand, rows);
        });
    }

    public List<SpendReportRowDto> getSpendReport() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            Map<UUID, BigDecimal> spend = new HashMap<>();
            Map<UUID, Long> count = new HashMap<>();
            for (PurPurchaseOrders po : pos.list("tenantId", tenantId)) {
                if (PoStatus.CANCELLED.name().equals(po.status)) continue;
                spend.merge(po.supplierId, PurchasingSupport.nz(po.grandTotal), BigDecimal::add);
                count.merge(po.supplierId, 1L, Long::sum);
            }
            return spend.entrySet().stream()
                    .map(e -> {
                        PurSuppliers s = suppliers.findById(e.getKey());
                        return new SpendReportRowDto(e.getKey(), s == null ? "" : s.name, count.getOrDefault(e.getKey(), 0L), e.getValue());
                    })
                    .sorted(Comparator.comparing(SpendReportRowDto::totalSpend).reversed())
                    .toList();
        });
    }

    // ---------------- Returns & Debit Notes ----------------

    public PageResult<PurchaseReturnDto> listReturns(int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                returns.list("tenantId", tenantId).stream()
                        .sorted(Comparator.comparing((PurPurchaseReturns r) -> r.createdAt == null ? Instant.EPOCH : r.createdAt).reversed())
                        .map(r -> toReturnDto(tenantId, r)).toList(),
                PurchasingSupport.page(page), PurchasingSupport.size(size)));
    }

    public PurchaseReturnDto createReturn(PurchaseReturnReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.poId() == null || req.lines() == null || req.lines().isEmpty()) {
            throw PurchasingSupport.validation("po_id", "VALIDATION_REQUIRED", Map.of());
        }
        String reason = PurchasingSupport.requireText(req.returnReason(), "return_reason");
        return tx.run(tenantId, () -> {
            PurPurchaseOrders po = requirePo(tenantId, req.poId());
            PurPurchaseReturns ret = new PurPurchaseReturns();
            ret.id = UUID.randomUUID();
            ret.tenantId = tenantId;
            ret.returnCode = PurchasingSupport.genCode("RET");
            ret.poId = po.id;
            ret.grVoucherId = req.grVoucherId();
            ret.supplierId = po.supplierId;
            ret.returnSourceType = req.returnSourceType() == null ? ReturnSourceType.POST_RECEIPT.name() : req.returnSourceType();
            ret.returnReason = reason;
            ret.status = PurchaseReturnStatus.DRAFT.name();
            ret.isDemoData = Boolean.TRUE.equals(po.isDemoData);
            ret.createdBy = actorId;
            ret.updatedBy = actorId;
            ret.createdAt = Instant.now();
            ret.updatedAt = Instant.now();
            returns.persist(ret);

            for (ReturnLineDto l : req.lines()) {
                PurPoLines pol = poLines.findById(l.poLineId());
                if (pol == null) continue;
                BigDecimal maxRet = PurchasingSupport.nz(pol.receivedQty).subtract(PurchasingSupport.nz(pol.returnedQty));
                if (l.returnQty().compareTo(maxRet) > 0) {
                    throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_RETURN_QTY_EXCEEDED,
                            "Return quantity exceeds received minus already returned quantity", Map.of("max", maxRet));
                }
                PurPurchaseReturnLines rl = new PurPurchaseReturnLines();
                rl.id = UUID.randomUUID();
                rl.tenantId = tenantId;
                rl.returnId = ret.id;
                rl.poLineId = pol.id;
                rl.skuId = pol.skuId;
                rl.returnQty = PurchasingSupport.qty(l.returnQty());
                rl.unitPriceSnapshot = pol.unitPrice;
                rl.lineAmount = PurchasingSupport.money(l.returnQty().multiply(PurchasingSupport.nz(pol.unitPrice)));
                rl.conditionCode = l.conditionCode();
                rl.isDemoData = Boolean.TRUE.equals(po.isDemoData);
                returnLines.persist(rl);
            }
            return toReturnDto(tenantId, ret);
        });
    }

    public PurchaseReturnDto submitReturn(UUID id) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            PurPurchaseReturns ret = returns.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
            if (ret == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            PurPurchaseOrders po = requirePo(tenantId, ret.poId);
            if (ctx.isModuleActive("inventory") && po.warehouseId != null
                    && inventoryApi != null && !inventoryApi.isUnsatisfied()) {
                List<PurPurchaseReturnLines> rls = returnLines.list("tenantId = ?1 and returnId = ?2", tenantId, ret.id);
                var res = inventoryApi.get().createSupplierReturn(new InventoryPurchasingApi.SupplierReturnCommand(
                        ret.id, ret.returnCode, po.id, ret.grVoucherId, po.warehouseId,
                        "pur-ret:" + ret.id,
                        rls.stream().map(x -> new InventoryPurchasingApi.SupplierReturnLine(
                                x.skuId, x.returnQty, "UNIT", x.conditionCode)).toList()));
                ret.inventoryVoucherId = res.voucherId();
            }
            ret.status = PurchaseReturnStatus.WAITING_WAREHOUSE.name();
            ret.updatedAt = Instant.now();
            return toReturnDto(tenantId, ret);
        });
    }

    public PageResult<DebitNoteDto> listDebitNotes(int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> PurchasingSupplierService.slice(
                debitNotes.list("tenantId", tenantId).stream()
                        .sorted(Comparator.comparing((PurDebitNotes d) -> d.postedAt).reversed())
                        .map(d -> {
                            PurSuppliers s = suppliers.findById(d.supplierId);
                            return new DebitNoteDto(d.id, d.debitNoteCode, d.supplierId, s == null ? "" : s.name,
                                    d.purchaseReturnId, d.amount, d.appliedAmount, d.status, d.reason, d.postedAt);
                        }).toList(),
                PurchasingSupport.page(page), PurchasingSupport.size(size)));
    }

    public DebitNoteDto refundReceipt(UUID dnId, RefundReceiptReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            PurDebitNotes dn = debitNotes.find("id = ?1 and tenantId = ?2", dnId, tenantId).firstResult();
            if (dn == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            BigDecimal rem = PurchasingSupport.nz(dn.amount).subtract(PurchasingSupport.nz(dn.appliedAmount));
            BigDecimal amt = PurchasingSupport.money(req.amount());
            if (amt.compareTo(rem) > 0 || amt.compareTo(BigDecimal.ZERO) <= 0) {
                throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_VALIDATION_FAILED, "Invalid refund amount", Map.of());
            }
            dn.appliedAmount = PurchasingSupport.money(PurchasingSupport.nz(dn.appliedAmount).add(amt));
            dn.status = dn.appliedAmount.compareTo(dn.amount) >= 0 ? DebitNoteStatus.APPLIED.name() : DebitNoteStatus.PARTIALLY_APPLIED.name();
            appendApLedger(tenantId, dn.supplierId, "REFUND_RECEIPT", BigDecimal.ZERO, amt,
                    "DEBIT_NOTE", dn.id, dn.debitNoteCode, null, req.note(), actorId, Boolean.TRUE.equals(dn.isDemoData));
            PurSuppliers s = suppliers.findById(dn.supplierId);
            return new DebitNoteDto(dn.id, dn.debitNoteCode, dn.supplierId, s == null ? "" : s.name,
                    dn.purchaseReturnId, dn.amount, dn.appliedAmount, dn.status, dn.reason, dn.postedAt);
        });
    }

    // ---------------- Audit 4 Layers ----------------

    public AuditFourLayerDto getAudit(String entityType, UUID entityId) {
        UUID tenantId = ctx.tenantId();
        String et = entityType == null ? "" : entityType.toUpperCase();
        return tx.run(tenantId, () -> {
            var aprs = approvalLogs.list("tenantId = ?1 and entityType = ?2 and entityId = ?3", tenantId, et, entityId).stream()
                    .sorted(Comparator.comparing(a -> a.decidedAt))
                    .map(a -> new ApprovalLogDto(a.stepNo, a.actorUserId, a.actorRole, a.decision, a.comment, a.deviceChannel, a.decidedAt)).toList();
            var diffs = fieldDiffs.list("tenantId = ?1 and entityType = ?2 and entityId = ?3", tenantId, et, entityId).stream()
                    .sorted(Comparator.comparing((PurFieldAuditDiffs d) -> d.changedAt).reversed())
                    .map(d -> new FieldDiffDto(d.fieldName, d.oldValueJson == null ? null : d.oldValueJson.toString(),
                            d.newValueJson == null ? null : d.newValueJson.toString(), d.reason, d.changedBy, d.changedAt)).toList();
            var edges = lineage.list("tenantId = ?1 and (fromDocId = ?2 or toDocId = ?2)", tenantId, entityId).stream()
                    .map(e -> new LineageEdgeDto(e.fromDocType, e.fromDocCode, e.toDocType, e.toDocCode, e.relationType, e.createdAt)).toList();
            return new AuditFourLayerDto(et, entityId, aprs, diffs, edges);
        });
    }

    // ---------------- Internal helpers ----------------

    private void runThreeWayMatchInternal(UUID tenantId, PurVendorBills b) {
        PurTenantPolicies pol = policies.find("tenantId", tenantId).firstResult();
        BigDecimal qtyTolPct = pol == null ? BigDecimal.ZERO : PurchasingSupport.nz(pol.matchQtyTolerancePct);
        BigDecimal priceTolPct = pol == null ? new BigDecimal("2") : PurchasingSupport.nz(pol.matchPriceTolerancePct);
        BigDecimal priceTolAmt = pol == null ? new BigDecimal("500000") : PurchasingSupport.nz(pol.matchPriceToleranceAmt);

        boolean anyQtyMismatch = false;
        boolean anyPriceMismatch = false;
        for (PurVendorBillLines l : billLines.list("tenantId = ?1 and billId = ?2", tenantId, b.id)) {
            if (l.poLineId == null) continue;
            PurPoLines poline = poLines.findById(l.poLineId);
            if (poline == null) continue;
            l.poUnitPriceSnapshot = PurchasingSupport.price(poline.unitPrice);
            l.acceptedQtySnapshot = PurchasingSupport.qty(poline.acceptedQty);

            BigDecimal allowedQty = PurchasingSupport.nz(poline.acceptedQty)
                    .multiply(BigDecimal.ONE.add(qtyTolPct.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP)));
            BigDecimal qtyDiff = PurchasingSupport.nz(l.baseBilledQty).subtract(PurchasingSupport.nz(poline.acceptedQty));
            l.qtyVariance = qtyDiff;
            boolean qtyBad = PurchasingSupport.nz(l.baseBilledQty).compareTo(allowedQty) > 0;

            BigDecimal poPrice = PurchasingSupport.nz(poline.unitPrice);
            BigDecimal priceDiff = PurchasingSupport.nz(l.baseUnitPrice).subtract(poPrice).abs();
            BigDecimal pctDiff = poPrice.compareTo(BigDecimal.ZERO) > 0
                    ? priceDiff.multiply(new BigDecimal("100")).divide(poPrice, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            l.priceVariancePct = pctDiff;
            boolean priceBad = pctDiff.compareTo(priceTolPct) > 0 && priceDiff.compareTo(priceTolAmt) > 0;

            if (qtyBad && priceBad) {
                l.lineMatchResult = "BOTH_EXCEEDED";
                anyQtyMismatch = true;
                anyPriceMismatch = true;
            } else if (qtyBad) {
                l.lineMatchResult = "QTY_EXCEEDED";
                anyQtyMismatch = true;
            } else if (priceBad) {
                l.lineMatchResult = "PRICE_EXCEEDED";
                anyPriceMismatch = true;
            } else {
                l.lineMatchResult = "MATCHED";
            }
        }
        if (anyQtyMismatch || anyPriceMismatch) {
            b.matchStatus = BillMatchStatus.BLOCKED_MISMATCH.name();
            b.status = BillStatus.BLOCKED_MISMATCH.name();
        } else {
            b.matchStatus = BillMatchStatus.MATCHED.name();
            b.status = BillStatus.MATCHED.name();
        }
    }

    private ThreeWayMatchDto toMatchDto(UUID tenantId, PurVendorBills b) {
        List<BillLineDto> ls = billLines.list("tenantId = ?1 and billId = ?2", tenantId, b.id).stream()
                .map(this::toBillLineDto).toList();
        boolean qtyBad = ls.stream().anyMatch(x -> "QTY_EXCEEDED".equals(x.lineMatchResult()) || "BOTH_EXCEEDED".equals(x.lineMatchResult()));
        boolean priceBad = ls.stream().anyMatch(x -> "PRICE_EXCEEDED".equals(x.lineMatchResult()) || "BOTH_EXCEEDED".equals(x.lineMatchResult()));
        String code = qtyBad && priceBad ? MatchResultCode.BLOCKED_BOTH.name()
                : qtyBad ? MatchResultCode.BLOCKED_QTY_MISMATCH.name()
                : priceBad ? MatchResultCode.BLOCKED_PRICE_MISMATCH.name()
                : MatchResultCode.MATCHED_EXACT.name();
        return new ThreeWayMatchDto(b.id, b.billCode, b.matchStatus, code, ls);
    }

    public void appendApLedger(UUID tenantId, UUID supplierId, String type,
                               BigDecimal credit, BigDecimal debit,
                               String refType, UUID refId, String refCode,
                               LocalDate dueDate, String note, UUID actorId, boolean demo) {
        List<PurApLedger> existing = apLedger.list("tenantId = ?1 and supplierId = ?2", tenantId, supplierId);
        BigDecimal prevBal = existing.stream()
                .max(Comparator.comparing(l -> l.createdAt))
                .map(l -> PurchasingSupport.nz(l.runningBalance))
                .orElse(BigDecimal.ZERO);
        BigDecimal nextBal = PurchasingSupport.money(prevBal.add(PurchasingSupport.nz(credit)).subtract(PurchasingSupport.nz(debit)));
        PurApLedger row = new PurApLedger();
        row.id = UUID.randomUUID();
        row.tenantId = tenantId;
        row.supplierId = supplierId;
        row.entryType = type;
        row.creditAmount = PurchasingSupport.money(credit);
        row.debitAmount = PurchasingSupport.money(debit);
        row.runningBalance = nextBal;
        row.refDocType = refType;
        row.refDocId = refId;
        row.refDocCode = refCode;
        row.dueDate = dueDate;
        row.note = note;
        row.isDemoData = demo;
        row.createdBy = actorId;
        row.createdAt = Instant.now();
        apLedger.persist(row);
    }

    public void refreshPoReceiptStatus(UUID tenantId, PurPurchaseOrders po) {
        List<PurPoLines> lines = poLines.list("tenantId = ?1 and poId = ?2", tenantId, po.id);
        boolean any = lines.stream().anyMatch(l -> PurchasingSupport.nz(l.receivedQty).compareTo(BigDecimal.ZERO) > 0);
        boolean all = !lines.isEmpty() && lines.stream().allMatch(l -> PurchasingSupport.nz(l.receivedQty).compareTo(PurchasingSupport.nz(l.orderedQty)) >= 0);
        if (all) po.status = PoStatus.FULLY_RECEIVED.name();
        else if (any) po.status = PoStatus.PARTIALLY_RECEIVED.name();
        po.updatedAt = Instant.now();
    }

    private BigDecimal driverFor(LandedCostMethod method, LandedCostAllocationDto it) {
        return switch (method) {
            case BY_QUANTITY -> BigDecimal.ONE;
            case BY_WEIGHT_VOLUME -> PurchasingSupport.nz(it.weight());
            default -> PurchasingSupport.nz(it.baseValue());
        };
    }

    private PurPurchaseOrders requirePo(UUID tenantId, UUID id) {
        PurPurchaseOrders o = pos.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
        if (o == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
        return o;
    }

    private PurVendorBills requireBill(UUID tenantId, UUID id) {
        PurVendorBills b = bills.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
        if (b == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
        return b;
    }

    private SesDto toSesDto(UUID tenantId, PurServiceEntrySheets s) {
        PurPurchaseOrders po = pos.findById(s.poId);
        List<SesLineDto> ls = sesLines.list("tenantId = ?1 and sesId = ?2", tenantId, s.id).stream()
                .map(l -> new SesLineDto(l.id, l.poLineId, l.acceptedQty, l.completionPct, l.unitPrice, l.lineAmount)).toList();
        return new SesDto(s.id, s.sesCode, s.poId, po == null ? "" : po.poCode, s.acceptanceDate,
                s.acceptorUserId, s.totalAcceptedAmount, s.status, s.note, ls);
    }

    private LandedCostDto toLcvDto(UUID tenantId, PurLandedCostVouchers v) {
        List<LandedCostAllocationDto> ls = lcvAllocs.list("tenantId = ?1 and lcvId = ?2", tenantId, v.id).stream()
                .map(a -> new LandedCostAllocationDto(a.grVoucherId, a.grVoucherCode, a.skuId,
                        a.baseValue, BigDecimal.ZERO, a.allocatedAmount, a.stockPortion, a.cogsPortion)).toList();
        return new LandedCostDto(v.id, v.lcvCode, v.allocationMethod, v.totalChargeAmount, v.status, v.note, ls);
    }

    private BillDto toBillDto(UUID tenantId, PurVendorBills b) {
        PurSuppliers s = suppliers.findById(b.supplierId);
        List<BillLineDto> ls = billLines.list("tenantId = ?1 and billId = ?2", tenantId, b.id).stream()
                .map(this::toBillLineDto).toList();
        return new BillDto(b.id, b.billCode, b.supplierId, s == null ? "" : s.name, b.poId,
                b.invoiceSeries, b.invoiceNumber, b.invoiceDate, b.dueDate, b.subtotal, b.taxTotal,
                b.grandTotal, b.paidAmount, b.matchStatus, b.status, b.overrideReason,
                Boolean.TRUE.equals(b.isDemoData), ls);
    }

    private BillLineDto toBillLineDto(PurVendorBillLines l) {
        return new BillLineDto(l.id, l.poLineId, l.skuId, l.itemName, l.billedUomCode, l.uomFactor,
                l.billedQty, l.baseBilledQty, l.billedUnitPrice, l.poUnitPriceSnapshot,
                l.acceptedQtySnapshot, l.qtyVariance, l.priceVariancePct, l.lineMatchResult,
                l.taxRate, l.lineTotal);
    }

    private PurchaseReturnDto toReturnDto(UUID tenantId, PurPurchaseReturns r) {
        PurPurchaseOrders po = pos.findById(r.poId);
        PurSuppliers s = suppliers.findById(r.supplierId);
        List<ReturnLineDto> ls = returnLines.list("tenantId = ?1 and returnId = ?2", tenantId, r.id).stream()
                .map(l -> new ReturnLineDto(l.id, l.poLineId, l.skuId, l.returnQty, l.unitPriceSnapshot, l.lineAmount, l.conditionCode)).toList();
        return new PurchaseReturnDto(r.id, r.returnCode, r.poId, po == null ? "" : po.poCode,
                r.supplierId, s == null ? "" : s.name, r.returnSourceType, r.returnReason,
                r.status, r.debitNoteId, ls);
    }
}
