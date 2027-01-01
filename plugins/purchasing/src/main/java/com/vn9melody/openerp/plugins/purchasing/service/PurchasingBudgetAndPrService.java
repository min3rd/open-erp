package com.vn9melody.openerp.plugins.purchasing.service;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmBackToBackDemandApi;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Department Budgets (SELECT FOR UPDATE) & Purchase Requisitions service (FL03–FL04). */
@ApplicationScoped
public class PurchasingBudgetAndPrService {

    @Inject PurchasingContextSupport ctx;
    @Inject PurchasingTx tx;
    @Inject PurSodGuard sod;
    @Inject PurchasingAuditService audit;
    @Inject Instance<InventoryPurchasingApi> inventoryApi;
    @Inject Instance<CrmBackToBackDemandApi> crmDemandApi;

    private EntityManager em() {
        return budgets.getEntityManager();
    }
    @Inject @PersistenceUnit("pu-purchasing") PurDepartmentBudgetsRepository budgets;
    @Inject @PersistenceUnit("pu-purchasing") PurBudgetLedgerRepository budgetLedger;
    @Inject @PersistenceUnit("pu-purchasing") PurRequisitionsRepository prs;
    @Inject @PersistenceUnit("pu-purchasing") PurRequisitionLinesRepository prLines;
    @Inject @PersistenceUnit("pu-purchasing") PurRfqsRepository rfqs;
    @Inject @PersistenceUnit("pu-purchasing") PurRfqLinesRepository rfqLines;
    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseOrdersRepository pos;
    @Inject @PersistenceUnit("pu-purchasing") PurPoLinesRepository poLines;
    @Inject @PersistenceUnit("pu-purchasing") PurPoPrAllocationsRepository poPrAllocs;

    // ---------------- Budgets ----------------

    public PageResult<BudgetDto> listBudgets(UUID departmentId, String periodKey, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        return tx.run(tenantId, () -> {
            List<PurDepartmentBudgets> all = budgets.list("tenantId", tenantId);
            List<BudgetDto> out = all.stream()
                    .filter(b -> departmentId == null || departmentId.equals(b.departmentId))
                    .filter(b -> periodKey == null || periodKey.isBlank() || periodKey.equalsIgnoreCase(b.periodKey))
                    .sorted(Comparator.comparing(b -> b.periodKey))
                    .map(this::toBudgetDto)
                    .toList();
            return PurchasingSupplierService.slice(out, p, s);
        });
    }

    public BudgetDto createBudget(BudgetReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.departmentId() == null || req.budgetLimit() == null) {
            throw PurchasingSupport.validation("department_id", "VALIDATION_REQUIRED", Map.of());
        }
        String category = req.expenseCategoryCode() == null || req.expenseCategoryCode().isBlank()
                ? "GENERAL" : req.expenseCategoryCode().trim().toUpperCase();
        String periodKey = req.periodKey() == null || req.periodKey().isBlank()
                ? currentPeriodKey() : req.periodKey().trim();
        BudgetPeriodType pt = req.periodType() == null ? BudgetPeriodType.MONTH
                : PurchasingSupport.parseEnum(BudgetPeriodType.class, req.periodType(), "period_type");
        OverBudgetPolicy pol = req.overBudgetPolicy() == null ? OverBudgetPolicy.WARN_ESCALATE
                : PurchasingSupport.parseEnum(OverBudgetPolicy.class, req.overBudgetPolicy(), "over_budget_policy");
        return tx.run(tenantId, () -> {
            if (budgets.count("tenantId = ?1 and departmentId = ?2 and expenseCategoryCode = ?3 and periodKey = ?4",
                    tenantId, req.departmentId(), category, periodKey) > 0) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_BUDGET_DUPLICATE, Map.of());
            }
            PurDepartmentBudgets b = new PurDepartmentBudgets();
            b.id = UUID.randomUUID();
            b.tenantId = tenantId;
            b.branchId = req.branchId();
            b.departmentId = req.departmentId();
            b.costCenterCode = PurchasingSupport.trimToNull(req.costCenterCode());
            b.expenseCategoryCode = category;
            b.periodType = pt.name();
            b.periodKey = periodKey;
            b.budgetLimit = PurchasingSupport.money(req.budgetLimit());
            b.committedAmount = BigDecimal.ZERO.setScale(2);
            b.actualSpent = BigDecimal.ZERO.setScale(2);
            b.overBudgetPolicy = pol.name();
            b.status = "ACTIVE";
            b.isDemoData = false;
            b.createdBy = actorId;
            b.updatedBy = actorId;
            b.createdAt = Instant.now();
            b.updatedAt = Instant.now();
            budgets.persist(b);
            writeBudgetLedger(tenantId, b, BudgetEntryType.INIT.name(), b.budgetLimit, "BUDGET", b.id, periodKey, "Initial budget", actorId);
            return toBudgetDto(b);
        });
    }

    public BudgetDto adjustBudget(UUID id, BudgetAdjustReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.newLimit() == null) {
            throw PurchasingSupport.validation("new_limit", "VALIDATION_REQUIRED", Map.of());
        }
        String reason = PurchasingSupport.requireText(req.reason(), "reason");
        return tx.run(tenantId, () -> {
            PurDepartmentBudgets b = em().find(PurDepartmentBudgets.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (b == null || !tenantId.equals(b.tenantId)) {
                throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
            }
            BigDecimal used = PurchasingSupport.nz(b.committedAmount).add(PurchasingSupport.nz(b.actualSpent));
            BigDecimal next = PurchasingSupport.money(req.newLimit());
            if (next.compareTo(used) < 0) {
                throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_BUDGET_BELOW_USED,
                        "Budget limit cannot be lower than committed + actual spent", Map.of());
            }
            BigDecimal delta = next.subtract(PurchasingSupport.nz(b.budgetLimit));
            audit.logDiff(tenantId, "BUDGET", b.id, "budget_limit", b.budgetLimit, next, reason, actorId, Boolean.TRUE.equals(b.isDemoData));
            b.budgetLimit = next;
            b.updatedBy = actorId;
            b.updatedAt = Instant.now();
            writeBudgetLedger(tenantId, b, BudgetEntryType.ADJUST.name(), delta, "BUDGET", b.id, b.periodKey, reason, actorId);
            return toBudgetDto(b);
        });
    }

    public PageResult<BudgetLedgerDto> listBudgetLedger(UUID budgetId, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        return tx.run(tenantId, () -> {
            List<BudgetLedgerDto> rows = budgetLedger.list("tenantId = ?1 and budgetId = ?2", tenantId, budgetId).stream()
                    .sorted(Comparator.comparing((PurBudgetLedger l) -> l.createdAt).reversed())
                    .map(l -> new BudgetLedgerDto(l.id, l.entryType, l.amountDelta, l.balanceAfter,
                            l.refDocType, l.refDocCode, l.reason, l.createdAt))
                    .toList();
            return PurchasingSupplierService.slice(rows, p, s);
        });
    }

    /** Pessimistically locks and commits budget for a PO/PR amount (DEC-S15-02; AC-04). */
    public void lockAndCommitBudget(UUID tenantId, UUID departmentId, String category,
                                    BigDecimal amount, String refType, UUID refId, String refCode,
                                    UUID actorId, boolean demo) {
        if (departmentId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return;
        String cat = category == null || category.isBlank() ? "GENERAL" : category;
        String period = currentPeriodKey();
        List<PurDepartmentBudgets> matches = em().createQuery(
                "SELECT b FROM PurDepartmentBudgets b WHERE b.tenantId = :t AND b.departmentId = :d "
                        + "AND b.expenseCategoryCode = :c AND b.periodKey = :p AND b.status = 'ACTIVE'",
                PurDepartmentBudgets.class)
                .setParameter("t", tenantId)
                .setParameter("d", departmentId)
                .setParameter("c", cat)
                .setParameter("p", period)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        if (matches.isEmpty()) return;
        PurDepartmentBudgets b = matches.get(0);
        BigDecimal remaining = remaining(b);
        if (amount.compareTo(remaining) > 0) {
            throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_BUDGET_EXCEEDED,
                    Map.of(PurchasingResponseKey.AMOUNT, amount, PurchasingResponseKey.REMAINING, remaining));
        }
        b.committedAmount = PurchasingSupport.money(PurchasingSupport.nz(b.committedAmount).add(amount));
        b.updatedAt = Instant.now();
        writeBudgetLedger(tenantId, b, BudgetEntryType.COMMIT.name(), amount.negate(), refType, refId, refCode, "Budget committed", actorId);
    }

    public void releaseBudgetCommit(UUID tenantId, UUID departmentId, String category,
                                    BigDecimal amount, String refType, UUID refId, String refCode,
                                    UUID actorId) {
        if (departmentId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return;
        String cat = category == null || category.isBlank() ? "GENERAL" : category;
        List<PurDepartmentBudgets> matches = em().createQuery(
                "SELECT b FROM PurDepartmentBudgets b WHERE b.tenantId = :t AND b.departmentId = :d AND b.expenseCategoryCode = :c AND b.status = 'ACTIVE'",
                PurDepartmentBudgets.class)
                .setParameter("t", tenantId)
                .setParameter("d", departmentId)
                .setParameter("c", cat)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        if (matches.isEmpty()) return;
        PurDepartmentBudgets b = matches.get(0);
        BigDecimal rel = amount.min(PurchasingSupport.nz(b.committedAmount));
        if (rel.compareTo(BigDecimal.ZERO) <= 0) return;
        b.committedAmount = PurchasingSupport.money(PurchasingSupport.nz(b.committedAmount).subtract(rel));
        b.updatedAt = Instant.now();
        writeBudgetLedger(tenantId, b, BudgetEntryType.RELEASE.name(), rel, refType, refId, refCode, "Budget released", actorId);
    }

    public void moveCommitToActual(UUID tenantId, UUID departmentId, String category,
                                   BigDecimal amount, String refType, UUID refId, String refCode, UUID actorId) {
        if (departmentId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return;
        String cat = category == null || category.isBlank() ? "GENERAL" : category;
        List<PurDepartmentBudgets> matches = em().createQuery(
                "SELECT b FROM PurDepartmentBudgets b WHERE b.tenantId = :t AND b.departmentId = :d AND b.expenseCategoryCode = :c AND b.status = 'ACTIVE'",
                PurDepartmentBudgets.class)
                .setParameter("t", tenantId)
                .setParameter("d", departmentId)
                .setParameter("c", cat)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        if (matches.isEmpty()) return;
        PurDepartmentBudgets b = matches.get(0);
        BigDecimal fromCommit = amount.min(PurchasingSupport.nz(b.committedAmount));
        b.committedAmount = PurchasingSupport.money(PurchasingSupport.nz(b.committedAmount).subtract(fromCommit));
        b.actualSpent = PurchasingSupport.money(PurchasingSupport.nz(b.actualSpent).add(amount));
        b.updatedAt = Instant.now();
        writeBudgetLedger(tenantId, b, BudgetEntryType.ACTUAL.name(), amount.negate(), refType, refId, refCode, "Bill posted actual", actorId);
    }

    // ---------------- PR ----------------

    public PageResult<PrDto> listPrs(String statusRaw, UUID departmentId, int page, Integer size) {
        UUID tenantId = ctx.tenantId();
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        PrStatus status = PurchasingSupport.parseEnum(PrStatus.class, statusRaw, "status");
        return tx.run(tenantId, () -> {
            List<PrDto> out = prs.list("tenantId", tenantId).stream()
                    .filter(r -> status == null || status.name().equals(r.status))
                    .filter(r -> departmentId == null || departmentId.equals(r.departmentId))
                    .sorted(Comparator.comparing((PurRequisitions r) -> r.createdAt == null ? Instant.EPOCH : r.createdAt).reversed())
                    .map(r -> toPrDto(tenantId, r))
                    .toList();
            return PurchasingSupplierService.slice(out, p, s);
        });
    }

    public PrDto createPr(PrReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.lines() == null || req.lines().isEmpty()) {
            throw PurchasingSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
        }
        PrSourceType src = req.sourceType() == null ? PrSourceType.DEPARTMENT_PR
                : PurchasingSupport.parseEnum(PrSourceType.class, req.sourceType(), "source_type");
        return tx.run(tenantId, () -> {
            PurRequisitions pr = new PurRequisitions();
            pr.id = UUID.randomUUID();
            pr.tenantId = tenantId;
            pr.prCode = PurchasingSupport.genCode("PR");
            pr.sourceType = src.name();
            pr.refType = PurchasingSupport.trimToNull(req.refType());
            pr.refId = req.refId();
            pr.refCode = PurchasingSupport.trimToNull(req.refCode());
            pr.branchId = req.branchId();
            pr.departmentId = req.departmentId();
            pr.requesterUserId = actorId;
            pr.requiredDate = req.requiredDate() == null ? LocalDate.now().plusDays(7) : req.requiredDate();
            pr.totalEstimated = BigDecimal.ZERO;
            pr.status = PrStatus.DRAFT.name();
            pr.budgetStatus = "OK";
            pr.note = PurchasingSupport.trimToNull(req.note());
            pr.isDemoData = false;
            pr.createdBy = actorId;
            pr.updatedBy = actorId;
            pr.createdAt = Instant.now();
            pr.updatedAt = Instant.now();
            BigDecimal total = BigDecimal.ZERO;
            prs.persist(pr);
            int idx = 1;
            for (PrLineDto l : req.lines()) {
                BigDecimal qty = PurchasingSupport.qty(l.qty());
                BigDecimal factor = PurchasingSupport.nz(l.uomFactor()).compareTo(BigDecimal.ZERO) > 0 ? l.uomFactor() : BigDecimal.ONE;
                BigDecimal est = PurchasingSupport.price(l.estimatedUnitPrice());
                PurRequisitionLines row = new PurRequisitionLines();
                row.id = UUID.randomUUID();
                row.tenantId = tenantId;
                row.prId = pr.id;
                row.lineNo = idx++;
                row.itemType = l.itemType() == null ? PurchaseItemType.STOCKABLE.name() : l.itemType();
                row.skuId = l.skuId();
                row.itemName = PurchasingSupport.requireText(l.itemName(), "item_name");
                row.uomCode = l.uomCode() == null ? "UNIT" : l.uomCode();
                row.baseUomCode = l.baseUomCode() == null ? row.uomCode : l.baseUomCode();
                row.uomFactor = factor;
                row.qty = qty;
                row.baseQty = qty.multiply(factor).setScale(6, RoundingMode.HALF_UP);
                row.orderedQty = BigDecimal.ZERO;
                row.estimatedUnitPrice = est;
                row.expenseCategoryCode = l.expenseCategoryCode() == null ? "GENERAL" : l.expenseCategoryCode();
                row.suggestedSupplierId = l.suggestedSupplierId();
                row.isDemoData = false;
                prLines.persist(row);
                total = total.add(qty.multiply(est));
            }
            pr.totalEstimated = PurchasingSupport.money(total);
            return toPrDto(tenantId, pr);
        });
    }

    public PrDto getPr(UUID id) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> toPrDto(tenantId, requirePr(tenantId, id)));
    }

    public PrDto submitPr(UUID id) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            PurRequisitions pr = requirePr(tenantId, id);
            if (!PrStatus.DRAFT.name().equals(pr.status) && !PrStatus.REJECTED.name().equals(pr.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            pr.status = PrStatus.PENDING_APPROVAL.name();
            pr.updatedBy = actorId;
            pr.updatedAt = Instant.now();
            audit.logApproval(tenantId, "PR", pr.id, 1, actorId, ctx.primaryRole(), "SUBMIT", "Submitted PR", "WEB", Boolean.TRUE.equals(pr.isDemoData));
            return toPrDto(tenantId, pr);
        });
    }

    public PrDto decidePr(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        DecisionAction action = PurchasingSupport.parseEnum(
                DecisionAction.class, req == null ? null : req.decision(), "decision");
        if (action == null) throw PurchasingSupport.validation("decision", "VALIDATION_REQUIRED", Map.of());
        return tx.run(tenantId, () -> {
            PurRequisitions pr = requirePr(tenantId, id);
            if (!PrStatus.PENDING_APPROVAL.name().equals(pr.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_INVALID_STATE, Map.of());
            }
            sod.requireDifferentUser(actorId, pr.requesterUserId, "PR_APPROVAL", true);
            if (action == DecisionAction.APPROVE) {
                if (pr.departmentId != null && PurchasingSupport.nz(pr.totalEstimated).compareTo(BigDecimal.ZERO) > 0) {
                    lockAndCommitBudget(tenantId, pr.departmentId, "GENERAL", pr.totalEstimated,
                            "PR", pr.id, pr.prCode, actorId, Boolean.TRUE.equals(pr.isDemoData));
                }
                pr.status = PrStatus.APPROVED.name();
                pr.budgetStatus = "OK";
            } else {
                pr.status = PrStatus.REJECTED.name();
            }
            pr.updatedBy = actorId;
            pr.updatedAt = Instant.now();
            audit.logApproval(tenantId, "PR", pr.id, 2, actorId, ctx.primaryRole(),
                    action.name(), req.comment(), "WEB", Boolean.TRUE.equals(pr.isDemoData));
            return toPrDto(tenantId, pr);
        });
    }

    public PrDto cancelPr(UUID id, String reason) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            PurRequisitions pr = requirePr(tenantId, id);
            if (PrStatus.ORDERED.name().equals(pr.status) || PrStatus.PARTIALLY_ORDERED.name().equals(pr.status)) {
                throw PurchasingSupport.conflict(PurchasingErrorCode.PUR_PR_ALREADY_ORDERED, Map.of());
            }
            if (PrStatus.APPROVED.name().equals(pr.status) && pr.departmentId != null) {
                releaseBudgetCommit(tenantId, pr.departmentId, "GENERAL", pr.totalEstimated, "PR", pr.id, pr.prCode, actorId);
            }
            pr.status = PrStatus.CANCELLED.name();
            pr.updatedBy = actorId;
            pr.updatedAt = Instant.now();
            audit.logApproval(tenantId, "PR", pr.id, 3, actorId, ctx.primaryRole(), "REJECT", reason, "WEB", Boolean.TRUE.equals(pr.isDemoData));
            return toPrDto(tenantId, pr);
        });
    }

    public ConsolidateResultDto consolidatePrs(ConsolidateReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req == null || req.prIds() == null || req.prIds().isEmpty()) {
            throw PurchasingSupport.validation("pr_ids", "VALIDATION_REQUIRED", Map.of());
        }
        String target = req.targetType() == null ? "RFQ" : req.targetType().trim().toUpperCase();
        return tx.run(tenantId, () -> {
            List<PurRequisitions> sourcePrs = new ArrayList<>();
            List<PurRequisitionLines> allLines = new ArrayList<>();
            for (UUID prId : req.prIds()) {
                PurRequisitions pr = requirePr(tenantId, prId);
                if (!PrStatus.APPROVED.name().equals(pr.status)) {
                    throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_PR_NOT_APPROVED,
                            "All PRs must be APPROVED before consolidation", Map.of());
                }
                sourcePrs.add(pr);
                allLines.addAll(prLines.list("tenantId = ?1 and prId = ?2", tenantId, prId));
            }
            if ("PO".equals(target)) {
                if (req.supplierId() == null) throw PurchasingSupport.validation("supplier_id", "VALIDATION_REQUIRED", Map.of());
                PurPurchaseOrders po = new PurPurchaseOrders();
                po.id = UUID.randomUUID();
                po.tenantId = tenantId;
                po.poCode = PurchasingSupport.genCode("PO");
                po.poType = PoType.STANDARD.name();
                po.supplierId = req.supplierId();
                po.buyerUserId = actorId;
                po.currencyCode = "VND";
                po.currentRevision = 1;
                po.status = PoStatus.DRAFT.name();
                po.expectedDate = LocalDate.now().plusDays(7);
                po.isDemoData = false;
                po.createdBy = actorId;
                po.updatedBy = actorId;
                po.createdAt = Instant.now();
                po.updatedAt = Instant.now();
                BigDecimal sub = BigDecimal.ZERO;
                pos.persist(po);
                int idx = 1;
                for (PurRequisitionLines l : allLines) {
                    BigDecimal lt = PurchasingSupport.money(l.qty.multiply(l.estimatedUnitPrice));
                    PurPoLines pl = new PurPoLines();
                    pl.id = UUID.randomUUID();
                    pl.tenantId = tenantId;
                    pl.poId = po.id;
                    pl.lineNo = idx++;
                    pl.itemType = l.itemType;
                    pl.skuId = l.skuId;
                    pl.itemName = l.itemName;
                    pl.uomCode = l.uomCode;
                    pl.baseUomCode = l.baseUomCode;
                    pl.uomFactor = l.uomFactor;
                    pl.orderedQty = l.qty;
                    pl.unitPrice = l.estimatedUnitPrice;
                    pl.lineTotal = lt;
                    pl.isDemoData = false;
                    poLines.persist(pl);
                    PurPoPrAllocations alloc = new PurPoPrAllocations();
                    alloc.id = UUID.randomUUID();
                    alloc.tenantId = tenantId;
                    alloc.poLineId = pl.id;
                    alloc.prId = l.prId;
                    alloc.prLineId = l.id;
                    alloc.allocatedQty = l.qty;
                    alloc.allocatedRatioPct = new BigDecimal("100.00");
                    alloc.allocatedAmount = lt;
                    alloc.isDemoData = false;
                    poPrAllocs.persist(alloc);
                    sub = sub.add(lt);
                }
                po.subtotal = PurchasingSupport.money(sub);
                po.taxTotal = BigDecimal.ZERO;
                po.grandTotal = po.subtotal;
                for (PurRequisitions pr : sourcePrs) {
                    pr.status = PrStatus.ORDERED.name();
                    audit.linkDocs(tenantId, "PR", pr.id, pr.prCode, "PO", po.id, po.poCode, "CONSOLIDATED_TO_PO", false);
                }
                return new ConsolidateResultDto("PO", po.id, po.poCode, sourcePrs.size());
            } else {
                PurRfqs rfq = new PurRfqs();
                rfq.id = UUID.randomUUID();
                rfq.tenantId = tenantId;
                rfq.rfqCode = PurchasingSupport.genCode("RFQ");
                rfq.title = req.title() == null || req.title().isBlank() ? "RFQ từ " + sourcePrs.size() + " đề nghị mua" : req.title();
                rfq.quoteRound = 1;
                rfq.quoteDeadline = LocalDate.now().plusDays(5);
                rfq.status = RfqStatus.DRAFT.name();
                rfq.isDemoData = false;
                rfq.createdBy = actorId;
                rfq.updatedBy = actorId;
                rfq.createdAt = Instant.now();
                rfq.updatedAt = Instant.now();
                rfqs.persist(rfq);
                int idx = 1;
                for (PurRequisitionLines l : allLines) {
                    PurRfqLines rl = new PurRfqLines();
                    rl.id = UUID.randomUUID();
                    rl.tenantId = tenantId;
                    rl.rfqId = rfq.id;
                    rl.lineNo = idx++;
                    rl.itemType = l.itemType;
                    rl.skuId = l.skuId;
                    rl.itemName = l.itemName;
                    rl.baseUomCode = l.baseUomCode;
                    rl.qty = l.baseQty;
                    rl.isDemoData = false;
                    rfqLines.persist(rl);
                }
                for (PurRequisitions pr : sourcePrs) {
                    audit.linkDocs(tenantId, "PR", pr.id, pr.prCode, "RFQ", rfq.id, rfq.rfqCode, "CONSOLIDATED_TO_RFQ", false);
                }
                return new ConsolidateResultDto("RFQ", rfq.id, rfq.rfqCode, sourcePrs.size());
            }
        });
    }

    public PageResult<InventoryPurchasingApi.BelowMinSkuItem> listReorderSuggestions(UUID warehouseId, int page, Integer size) {
        ctx.requireModuleActive("inventory");
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> inventoryApi.get().listBelowMinSkus(warehouseId, p, s));
    }

    public PageResult<CrmBackToBackDemandApi.PendingPurchaseDemand> listCrmDemands(int page, Integer size) {
        ctx.requireModuleActive("crm");
        int p = PurchasingSupport.page(page);
        int s = PurchasingSupport.size(size);
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> crmDemandApi.get().listPendingPurchaseDemands(p, s));
    }

    private PurRequisitions requirePr(UUID tenantId, UUID id) {
        PurRequisitions pr = prs.find("id = ?1 and tenantId = ?2", id, tenantId).firstResult();
        if (pr == null) throw PurchasingSupport.notFound(PurchasingErrorCode.PUR_NOT_FOUND, Map.of());
        return pr;
    }

    private PrDto toPrDto(UUID tenantId, PurRequisitions r) {
        List<PrLineDto> ls = prLines.list("tenantId = ?1 and prId = ?2", tenantId, r.id).stream()
                .sorted(Comparator.comparing(l -> l.lineNo))
                .map(l -> new PrLineDto(l.id, l.lineNo, l.itemType, l.skuId, l.itemName,
                        l.uomCode, l.baseUomCode, l.uomFactor, l.qty, l.baseQty, l.orderedQty,
                        l.estimatedUnitPrice, l.expenseCategoryCode, l.suggestedSupplierId))
                .toList();
        return new PrDto(r.id, r.prCode, r.sourceType, r.refCode, r.branchId, r.departmentId,
                r.requesterUserId, r.requiredDate, r.totalEstimated, r.budgetStatus, r.status,
                r.note, Boolean.TRUE.equals(r.isDemoData), ls, r.createdAt);
    }

    private BudgetDto toBudgetDto(PurDepartmentBudgets b) {
        BigDecimal rem = remaining(b);
        BigDecimal limit = PurchasingSupport.nz(b.budgetLimit);
        BigDecimal used = PurchasingSupport.nz(b.committedAmount).add(PurchasingSupport.nz(b.actualSpent));
        BigDecimal pct = limit.compareTo(BigDecimal.ZERO) > 0
                ? used.multiply(new BigDecimal("100")).divide(limit, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        return new BudgetDto(b.id, b.branchId, b.departmentId, b.costCenterCode,
                b.expenseCategoryCode, b.periodType, b.periodKey, b.budgetLimit,
                b.committedAmount, b.actualSpent, rem, pct, b.overBudgetPolicy, b.status,
                Boolean.TRUE.equals(b.isDemoData));
    }

    private BigDecimal remaining(PurDepartmentBudgets b) {
        return PurchasingSupport.money(PurchasingSupport.nz(b.budgetLimit)
                .subtract(PurchasingSupport.nz(b.committedAmount))
                .subtract(PurchasingSupport.nz(b.actualSpent)));
    }

    private void writeBudgetLedger(UUID tenantId, PurDepartmentBudgets b, String type, BigDecimal delta,
                                   String refType, UUID refId, String refCode, String reason, UUID actorId) {
        PurBudgetLedger l = new PurBudgetLedger();
        l.id = UUID.randomUUID();
        l.tenantId = tenantId;
        l.budgetId = b.id;
        l.entryType = type;
        l.amountDelta = PurchasingSupport.money(delta);
        l.balanceAfter = remaining(b);
        l.refDocType = refType;
        l.refDocId = refId;
        l.refDocCode = refCode;
        l.reason = reason;
        l.isDemoData = Boolean.TRUE.equals(b.isDemoData);
        l.createdBy = actorId;
        l.createdAt = Instant.now();
        budgetLedger.persist(l);
    }

    public static String currentPeriodKey() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
    }
}
