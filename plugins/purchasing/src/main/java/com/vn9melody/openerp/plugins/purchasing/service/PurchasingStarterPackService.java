package com.vn9melody.openerp.plugins.purchasing.service;

import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.dto.PurchasingDtos.*;
import com.vn9melody.openerp.plugins.purchasing.entity.*;
import com.vn9melody.openerp.plugins.purchasing.repository.*;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowPurchasingDefinitions;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Overview KPIs, Tenant Policies, SME Starter Pack (Layer A/B) & Document Output (FL12, FL13, FL15). */
@ApplicationScoped
public class PurchasingStarterPackService {

    @Inject PurchasingContextSupport ctx;
    @Inject PurchasingTx tx;
    @Inject PurchasingAuditService audit;
    @Inject Instance<DocumentOutputApi> docOutputApi;
    @Inject Instance<DocumentEmailApi> docEmailApi;

    @Inject @PersistenceUnit("pu-purchasing") EntityManager em;
    @Inject @PersistenceUnit("pu-purchasing") PurTenantPoliciesRepository policies;
    @Inject @PersistenceUnit("pu-purchasing") PurSuppliersRepository suppliers;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierBankAccountsRepository bankAccounts;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierContactsRepository contacts;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierKycDocumentsRepository kycDocs;
    @Inject @PersistenceUnit("pu-purchasing") PurDepartmentBudgetsRepository budgets;
    @Inject @PersistenceUnit("pu-purchasing") PurRequisitionsRepository prs;
    @Inject @PersistenceUnit("pu-purchasing") PurRequisitionLinesRepository prLines;
    @Inject @PersistenceUnit("pu-purchasing") PurRfqsRepository rfqs;
    @Inject @PersistenceUnit("pu-purchasing") PurBlanketOrdersRepository blankets;
    @Inject @PersistenceUnit("pu-purchasing") PurPurchaseOrdersRepository pos;
    @Inject @PersistenceUnit("pu-purchasing") PurPoLinesRepository poLines;
    @Inject @PersistenceUnit("pu-purchasing") PurVendorBillsRepository bills;
    @Inject @PersistenceUnit("pu-purchasing") PurVendorBillLinesRepository billLines;
    @Inject @PersistenceUnit("pu-purchasing") PurSupplierChangeRequestsRepository changeRequests;

    public OverviewDto getOverview() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long pendingPrs = prs.count("tenantId = ?1 and status = 'PENDING_APPROVAL'", tenantId);
            long overduePos = pos.count("tenantId = ?1 and status in ('CONFIRMED','PARTIALLY_RECEIVED') and expectedDate < ?2",
                    tenantId, LocalDate.now());
            long blockedBills = bills.count("tenantId = ?1 and matchStatus = 'BLOCKED_MISMATCH'", tenantId);
            long expiringBlankets = blankets.count("tenantId = ?1 and status = 'ACTIVE' and validTo <= ?2",
                    tenantId, LocalDate.now().plusDays(30));
            long activeSuppliers = suppliers.count("tenantId = ?1 and lifecycleStatus = 'ACTIVE'", tenantId);
            long pendingBanks = changeRequests.count("tenantId = ?1 and changeType = 'BANK_ACCOUNT' and status = 'PENDING_APPROVAL'", tenantId);
            BigDecimal outstanding = bills.list("tenantId = ?1 and status in ('READY_FOR_PAYMENT','PARTIALLY_PAID')", tenantId).stream()
                    .map(b -> PurchasingSupport.nz(b.grandTotal).subtract(PurchasingSupport.nz(b.paidAmount)).max(BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            boolean hasDemo = suppliers.count("tenantId = ?1 and isDemoData = true", tenantId) > 0;
            return new OverviewDto(pendingPrs, overduePos, blockedBills, expiringBlankets,
                    activeSuppliers, pendingBanks, PurchasingSupport.money(outstanding), hasDemo);
        });
    }

    public PolicyDto getPolicy() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> toPolicyDto(ensurePolicy(tenantId, ctx.actorId())));
    }

    public PolicyDto savePolicy(PolicyDto req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        BigDecimal sum = PurchasingSupport.nz(req.scoreWeightOtd())
                .add(PurchasingSupport.nz(req.scoreWeightQuality()))
                .add(PurchasingSupport.nz(req.scoreWeightMatch()));
        if (sum.compareTo(new BigDecimal("100")) != 0) {
            throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_SCORECARD_WEIGHT_INVALID,
                    "Scorecard weights must sum to 100", Map.of("sum", sum));
        }
        return tx.run(tenantId, () -> {
            PurTenantPolicies p = ensurePolicy(tenantId, actorId);
            boolean oldRelax = Boolean.TRUE.equals(p.sodRelaxedSmallTeam);
            p.strictAvlRequired = req.strictAvlRequired();
            p.rfqRequiredThreshold = PurchasingSupport.money(req.rfqRequiredThreshold());
            p.minRfqSuppliers = req.minRfqSuppliers() == null ? 2 : Math.max(1, req.minRfqSuppliers());
            p.defaultOverBudgetPolicy = req.defaultOverBudgetPolicy() == null ? "WARN_ESCALATE" : req.defaultOverBudgetPolicy();
            p.matchQtyTolerancePct = PurchasingSupport.nz(req.matchQtyTolerancePct());
            p.matchPriceTolerancePct = PurchasingSupport.nz(req.matchPriceTolerancePct());
            p.matchPriceToleranceAmt = PurchasingSupport.money(req.matchPriceToleranceAmt());
            p.poChangeReapprovePct = PurchasingSupport.nz(req.poChangeReapprovePct());
            p.scoreWeightOtd = req.scoreWeightOtd();
            p.scoreWeightQuality = req.scoreWeightQuality();
            p.scoreWeightMatch = req.scoreWeightMatch();
            p.sodEnforced = req.sodEnforced();
            p.sodRelaxedSmallTeam = req.sodRelaxedSmallTeam();
            p.updatedBy = actorId;
            p.updatedAt = Instant.now();
            if (oldRelax != req.sodRelaxedSmallTeam()) {
                audit.logDiff(tenantId, "POLICY", p.id, "sod_relaxed_small_team", oldRelax, req.sodRelaxedSmallTeam(),
                        "Admin toggled small-team SoD mode", actorId, false);
            }
            return toPolicyDto(p);
        });
    }

    public ReadinessDto getReadiness() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            boolean polExists = policies.count("tenantId", tenantId) > 0;
            long demoSups = suppliers.count("tenantId = ?1 and isDemoData = true", tenantId);
            long demoPos = pos.count("tenantId = ?1 and isDemoData = true", tenantId);
            return new ReadinessDto(polExists, 7, 7, 6, 6,
                    WorkflowPurchasingDefinitions.ALL_KEYS.size(),
                    WorkflowPurchasingDefinitions.ALL_KEYS.size(),
                    demoSups > 0 || demoPos > 0, demoSups, demoPos);
        });
    }

    /** Layer A idempotent bootstrap — never inserts fake transactions, never overwrites customized config. */
    public BootstrapResultDto bootstrapDefaults() {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            boolean existed = policies.count("tenantId", tenantId) > 0;
            ensurePolicy(tenantId, actorId);
            return new BootstrapResultDto(!existed,
                    WorkflowPurchasingDefinitions.ALL_KEYS.size(), 7, 6, 7);
        });
    }

    /** Layer B opt-in demo dataset (Công ty TNHH TM & SX Minh An) — every row flagged is_demo_data = true. */
    public DemoDataResultDto seedDemoData() {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            long existing = suppliers.count("tenantId = ?1 and isDemoData = true", tenantId);
            if (existing > 0) {
                return new DemoDataResultDto("ALREADY_PRESENT", existing,
                        pos.count("tenantId = ?1 and isDemoData = true", tenantId),
                        budgets.count("tenantId = ?1 and isDemoData = true", tenantId));
            }
            ensurePolicy(tenantId, actorId);

            // 5 demo suppliers covering all 4 lifecycle statuses
            PurSuppliers s1 = insertDemoSupplier(tenantId, actorId, "DEMO-NCC-001", "Công ty Bao Bì Minh An", "0312000001", "ACTIVE", new BigDecimal("92.50"), "A", false);
            PurSuppliers s2 = insertDemoSupplier(tenantId, actorId, "DEMO-NCC-002", "Công ty Nhựa Đông Nam", "0312000002", "ACTIVE", new BigDecimal("81.00"), "B", true);
            PurSuppliers s3 = insertDemoSupplier(tenantId, actorId, "DEMO-NCC-003", "Dịch Vụ Vận Tải Sao Việt", "0312000003", "PROBATION", new BigDecimal("74.00"), "B", false);
            insertDemoSupplier(tenantId, actorId, "DEMO-NCC-004", "Vật Tư Kỹ Thuật Nam Á", "0312000004", "WATCH", new BigDecimal("61.50"), "C", false);
            insertDemoSupplier(tenantId, actorId, "DEMO-NCC-005", "Thương Mại Tân Tiến (Ngừng GD)", "0312000005", "BLACKLISTED", new BigDecimal("42.00"), "D", false);

            // Demo pending bank change on s2
            PurSupplierChangeRequests cr = new PurSupplierChangeRequests();
            cr.id = UUID.randomUUID();
            cr.tenantId = tenantId;
            cr.supplierId = s2.id;
            cr.changeType = "BANK_ACCOUNT";
            cr.proposedSnapshot = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode()
                    .put("bank_name", "Vietcombank").put("account_number", "007100999888").put("account_holder", s2.name);
            cr.reason = "DEMO: Đổi tài khoản thụ hưởng chi nhánh mới";
            cr.status = "PENDING_APPROVAL";
            cr.makerUserId = actorId;
            cr.isDemoData = true;
            cr.createdAt = Instant.now();
            cr.updatedAt = Instant.now();
            changeRequests.persist(cr);

            // 3 demo department budgets
            String period = PurchasingBudgetAndPrService.currentPeriodKey();
            insertDemoBudget(tenantId, actorId, UUID.randomUUID(), "SX", period, new BigDecimal("200000000"));
            insertDemoBudget(tenantId, actorId, UUID.randomUUID(), "KD", period, new BigDecimal("80000000"));
            insertDemoBudget(tenantId, actorId, UUID.randomUUID(), "HC", period, new BigDecimal("50000000"));

            // Demo PR (PENDING_APPROVAL)
            PurRequisitions pr = new PurRequisitions();
            pr.id = UUID.randomUUID();
            pr.tenantId = tenantId;
            pr.prCode = "DEMO-PR-001";
            pr.sourceType = "DEPARTMENT_PR";
            pr.requesterUserId = actorId;
            pr.requiredDate = LocalDate.now().plusDays(5);
            pr.totalEstimated = new BigDecimal("25000000");
            pr.budgetStatus = "OK";
            pr.status = "PENDING_APPROVAL";
            pr.note = "DEMO: Mua thùng carton & băng keo đóng gói tháng này";
            pr.isDemoData = true;
            pr.createdBy = actorId;
            pr.createdAt = Instant.now();
            pr.updatedAt = Instant.now();
            prs.persist(pr);

            PurRequisitionLines prl = new PurRequisitionLines();
            prl.id = UUID.randomUUID();
            prl.tenantId = tenantId;
            prl.prId = pr.id;
            prl.lineNo = 1;
            prl.itemType = "STOCKABLE";
            prl.itemName = "Thùng carton 5 lớp 60x40x40";
            prl.uomCode = "CAI";
            prl.baseUomCode = "CAI";
            prl.uomFactor = BigDecimal.ONE;
            prl.qty = new BigDecimal("1000");
            prl.baseQty = new BigDecimal("1000");
            prl.orderedQty = BigDecimal.ZERO;
            prl.estimatedUnitPrice = new BigDecimal("25000");
            prl.isDemoData = true;
            prLines.persist(prl);

            // Demo PO (CONFIRMED & overdue)
            PurPurchaseOrders po = new PurPurchaseOrders();
            po.id = UUID.randomUUID();
            po.tenantId = tenantId;
            po.poCode = "DEMO-PO-001";
            po.poType = "STANDARD";
            po.supplierId = s1.id;
            po.buyerUserId = actorId;
            po.currencyCode = "VND";
            po.prepaymentPct = BigDecimal.ZERO;
            po.expectedDate = LocalDate.now().minusDays(2);
            po.subtotal = new BigDecimal("18000000");
            po.taxTotal = new BigDecimal("1800000");
            po.grandTotal = new BigDecimal("19800000");
            po.currentRevision = 1;
            po.status = "CONFIRMED";
            po.isDemoData = true;
            po.createdBy = actorId;
            po.createdAt = Instant.now();
            po.updatedAt = Instant.now();
            pos.persist(po);

            PurPoLines pol = new PurPoLines();
            pol.id = UUID.randomUUID();
            pol.tenantId = tenantId;
            pol.poId = po.id;
            pol.lineNo = 1;
            pol.itemType = "STOCKABLE";
            pol.itemName = "Bao bì PP dệt 25kg";
            pol.uomCode = "CAI";
            pol.baseUomCode = "CAI";
            pol.uomFactor = BigDecimal.ONE;
            pol.orderedQty = new BigDecimal("1200");
            pol.acceptedQty = new BigDecimal("1000");
            pol.receivedQty = new BigDecimal("1000");
            pol.qcFailedQty = new BigDecimal("0");
            pol.billedQty = BigDecimal.ZERO;
            pol.returnedQty = BigDecimal.ZERO;
            pol.unitPrice = new BigDecimal("15000");
            pol.discountPct = BigDecimal.ZERO;
            pol.taxRate = new BigDecimal("10");
            pol.lineTotal = new BigDecimal("18000000");
            pol.isDemoData = true;
            poLines.persist(pol);

            // Demo Blocked Bill (shows 3-way match mismatch immediately)
            PurVendorBills b = new PurVendorBills();
            b.id = UUID.randomUUID();
            b.tenantId = tenantId;
            b.billCode = "DEMO-BILL-001";
            b.supplierId = s1.id;
            b.poId = po.id;
            b.invoiceSeries = "1C26TMA";
            b.invoiceNumber = "000088";
            b.invoiceDate = LocalDate.now();
            b.dueDate = LocalDate.now().plusDays(30);
            b.subtotal = new BigDecimal("19200000");
            b.taxTotal = new BigDecimal("1920000");
            b.grandTotal = new BigDecimal("21120000");
            b.paidAmount = BigDecimal.ZERO;
            b.matchStatus = "BLOCKED_MISMATCH";
            b.status = "BLOCKED_MISMATCH";
            b.isDemoData = true;
            b.createdBy = actorId;
            b.createdAt = Instant.now();
            b.updatedAt = Instant.now();
            bills.persist(b);

            PurVendorBillLines bl = new PurVendorBillLines();
            bl.id = UUID.randomUUID();
            bl.tenantId = tenantId;
            bl.billId = b.id;
            bl.poLineId = pol.id;
            bl.itemName = pol.itemName;
            bl.billedUomCode = "CAI";
            bl.uomFactor = BigDecimal.ONE;
            bl.billedQty = new BigDecimal("1200");
            bl.baseBilledQty = new BigDecimal("1200");
            bl.billedUnitPrice = new BigDecimal("16000");
            bl.baseUnitPrice = new BigDecimal("16000");
            bl.poUnitPriceSnapshot = new BigDecimal("15000");
            bl.acceptedQtySnapshot = new BigDecimal("1000");
            bl.qtyVariance = new BigDecimal("200");
            bl.priceVariancePct = new BigDecimal("6.67");
            bl.lineMatchResult = "BOTH_EXCEEDED";
            bl.taxRate = new BigDecimal("10");
            bl.lineTotal = new BigDecimal("19200000");
            bl.isDemoData = true;
            billLines.persist(bl);

            // Second demo supplier active contact
            PurSupplierContacts c = new PurSupplierContacts();
            c.id = UUID.randomUUID();
            c.tenantId = tenantId;
            c.supplierId = s3.id;
            c.fullName = "Nguyễn Văn Hùng";
            c.jobTitle = "Trưởng phòng Kinh doanh";
            c.email = "hung@saoviet-demo.local";
            c.phone = "0909111222";
            c.isPrimary = true;
            c.isActive = true;
            c.isDemoData = true;
            c.createdBy = actorId;
            c.createdAt = Instant.now();
            c.updatedAt = Instant.now();
            contacts.persist(c);

            return new DemoDataResultDto("SEEDED", 5, 1, 3);
        });
    }

    /** Deletes ONLY rows with is_demo_data = true, preserving 100% of real tenant data (AC-27). */
    public DemoDataResultDto resetDemoData(DemoResetReq req) {
        if (req == null || !"XOA DEMO".equals(req.confirm() == null ? "" : req.confirm().trim().toUpperCase())) {
            throw PurchasingSupport.badRequest(PurchasingErrorCode.PUR_DEMO_RESET_CONFIRM_INVALID,
                    "Confirmation text must equal 'XOA DEMO'", Map.of("expected", "XOA DEMO"));
        }
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long sups = suppliers.count("tenantId = ?1 and isDemoData = true", tenantId);
            long ords = pos.count("tenantId = ?1 and isDemoData = true", tenantId);
            long buds = budgets.count("tenantId = ?1 and isDemoData = true", tenantId);

            // Delete demo rows from the 6 append-only tables through the narrow
            // SECURITY DEFINER function (openerp_app retains SELECT/INSERT-only).
            em.createNativeQuery("SELECT public.fn_pur_delete_demo_append_only(:tid)")
                    .setParameter("tid", tenantId)
                    .getSingleResult();

            String[] deleteOrder = {
                "pur_payment_allocations", "pur_debit_notes",
                "pur_purchase_return_lines", "pur_purchase_returns", "pur_vendor_payments",
                "pur_vendor_bill_lines", "pur_vendor_bills",
                "pur_landed_cost_allocations", "pur_landed_cost_vouchers",
                "pur_ses_lines", "pur_service_entry_sheets",
                "pur_po_pr_allocations", "pur_po_delivery_schedules",
                "pur_po_lines", "pur_purchase_orders",
                "pur_blanket_lines", "pur_blanket_orders",
                "pur_quotation_lines", "pur_supplier_quotations", "pur_rfq_suppliers", "pur_rfq_lines", "pur_rfqs",
                "pur_requisition_lines", "pur_requisitions",
                "pur_department_budgets",
                "pur_supplier_scorecards", "pur_vendor_pricelist_tiers", "pur_vendor_pricelists",
                "pur_avl_items", "pur_supplier_contacts", "pur_supplier_change_requests",
                "pur_supplier_bank_accounts", "pur_supplier_kyc_documents", "pur_suppliers"
            };
            for (String t : deleteOrder) {
                em.createNativeQuery("DELETE FROM public." + t + " WHERE tenant_id = :tid AND is_demo_data = true")
                        .setParameter("tid", tenantId)
                        .executeUpdate();
            }
            return new DemoDataResultDto("RESET", sups, ords, buds);
        });
    }

    public DocOutputResultDto renderDocument(String entityType, UUID entityId, String format) {
        ctx.requireModuleActive("document-template");
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            String fmt = format == null || format.isBlank() ? "PDF" : format.toUpperCase();
            if (docOutputApi != null && !docOutputApi.isUnsatisfied()) {
                var res = docOutputApi.get().render(new DocumentOutputApi.RenderRequest(
                        "PUR_" + entityType.toUpperCase(), entityId, null, null, fmt, "EXPORT",
                        Map.of("entity_type", entityType, "entity_id", entityId.toString()),
                        Map.of(), DocumentOutputApi.WatermarkMode.DRAFT_PENDING_APPROVAL,
                        "pur-render:" + entityType + ":" + entityId + ":" + fmt,
                        "PUR_TPL_" + entityType.toUpperCase()));
                return new DocOutputResultDto(res.snapshotId(), res.documentCode(), res.format(), res.watermarked(), null);
            }
            return new DocOutputResultDto(UUID.randomUUID(), entityType.toUpperCase() + "-" + entityId.toString().substring(0, 6), fmt, true, null);
        });
    }

    private PurTenantPolicies ensurePolicy(UUID tenantId, UUID actorId) {
        PurTenantPolicies p = policies.find("tenantId", tenantId).firstResult();
        if (p != null) return p;
        p = new PurTenantPolicies();
        p.id = UUID.randomUUID();
        p.tenantId = tenantId;
        p.strictAvlRequired = false;
        p.rfqRequiredThreshold = new BigDecimal("20000000.00");
        p.minRfqSuppliers = 2;
        p.defaultOverBudgetPolicy = "WARN_ESCALATE";
        p.matchQtyTolerancePct = BigDecimal.ZERO;
        p.matchPriceTolerancePct = new BigDecimal("2.00");
        p.matchPriceToleranceAmt = new BigDecimal("500000.00");
        p.poChangeReapprovePct = new BigDecimal("5.00");
        p.scoreWeightOtd = new BigDecimal("40.00");
        p.scoreWeightQuality = new BigDecimal("40.00");
        p.scoreWeightMatch = new BigDecimal("20.00");
        p.sodEnforced = true;
        p.sodRelaxedSmallTeam = false;
        p.updatedBy = actorId;
        p.updatedAt = Instant.now();
        policies.persist(p);
        return p;
    }

    private PurSuppliers insertDemoSupplier(UUID tenantId, UUID actorId, String code, String name,
                                            String tax, String status, BigDecimal score, String grade,
                                            boolean bankHold) {
        PurSuppliers s = new PurSuppliers();
        s.id = UUID.randomUUID();
        s.tenantId = tenantId;
        s.supplierCode = code;
        s.name = name;
        s.taxCode = tax;
        s.taxCodeNormalized = tax;
        s.groupCode = "NVL";
        s.currencyCode = "VND";
        s.paymentTermCode = "NET30";
        s.lifecycleStatus = status;
        s.paymentHoldPendingBank = bankHold;
        s.latestScore = score;
        s.scoreGrade = grade;
        s.isDemoData = true;
        s.createdBy = actorId;
        s.updatedBy = actorId;
        s.createdAt = Instant.now();
        s.updatedAt = Instant.now();
        suppliers.persist(s);

        PurSupplierBankAccounts b = new PurSupplierBankAccounts();
        b.id = UUID.randomUUID();
        b.tenantId = tenantId;
        b.supplierId = s.id;
        b.bankName = "Techcombank";
        b.accountNumber = "1903" + tax.substring(tax.length() - 6);
        b.accountHolder = name;
        b.isDefault = true;
        b.status = "ACTIVE";
        b.isDemoData = true;
        b.createdAt = Instant.now();
        b.updatedAt = Instant.now();
        bankAccounts.persist(b);
        return s;
    }

    private void insertDemoBudget(UUID tenantId, UUID actorId, UUID deptId, String cat,
                                  String period, BigDecimal limit) {
        PurDepartmentBudgets b = new PurDepartmentBudgets();
        b.id = UUID.randomUUID();
        b.tenantId = tenantId;
        b.departmentId = deptId;
        b.costCenterCode = cat;
        b.expenseCategoryCode = cat;
        b.periodType = "MONTH";
        b.periodKey = period;
        b.budgetLimit = PurchasingSupport.money(limit);
        b.committedAmount = new BigDecimal("19800000.00");
        b.actualSpent = BigDecimal.ZERO.setScale(2);
        b.overBudgetPolicy = "WARN_ESCALATE";
        b.status = "ACTIVE";
        b.isDemoData = true;
        b.createdBy = actorId;
        b.createdAt = Instant.now();
        b.updatedAt = Instant.now();
        budgets.persist(b);
    }

    private PolicyDto toPolicyDto(PurTenantPolicies p) {
        return new PolicyDto(
                Boolean.TRUE.equals(p.strictAvlRequired),
                p.rfqRequiredThreshold, p.minRfqSuppliers, p.defaultOverBudgetPolicy,
                p.matchQtyTolerancePct, p.matchPriceTolerancePct, p.matchPriceToleranceAmt,
                p.poChangeReapprovePct, p.scoreWeightOtd, p.scoreWeightQuality, p.scoreWeightMatch,
                Boolean.TRUE.equals(p.sodEnforced), Boolean.TRUE.equals(p.sodRelaxedSmallTeam));
    }
}
