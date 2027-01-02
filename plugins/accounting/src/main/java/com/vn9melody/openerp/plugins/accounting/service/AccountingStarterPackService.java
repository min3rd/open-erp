package com.vn9melody.openerp.plugins.accounting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.accounting.api.AccountingEnums;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingResponseKey;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.entity.*;
import com.vn9melody.openerp.plugins.accounting.repository.*;
import com.vn9melody.openerp.plugins.doctpl.api.AccountingTemplateBootstrapApi;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi;
import com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApi;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowAccountingBootstrapApi;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowAccountingDefinitions;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.jboss.logging.Logger;

/** Overview KPIs, Tenant Policies, Dual-Mode upgrade, SME Starter Pack (Layer A/B), Audit & Doc Output. */
@ApplicationScoped
public class AccountingStarterPackService {

    private static final Logger LOG = Logger.getLogger(AccountingStarterPackService.class);

    private static final List<String> FORM_ENTITY_TYPES = List.of(
            "ACC_PAYMENT_REQUEST", "ACC_CASH_RECEIPT", "ACC_CASH_PAYMENT", "ACC_BANK_ORDER",
            "ACC_EMPLOYEE_ADVANCE", "ACC_EXPENSE_CLAIM", "ACC_MANUAL_JOURNAL", "ACC_FIXED_ASSET");
    private static final Set<String> DOC_ENTITY_TYPES = Set.of(
            "VOUCHER", "PAYMENT_REQUEST", "ADVANCE", "CLAIM", "JOURNAL",
            "DEBT_CONFIRM", "FS_DOSSIER", "TT96_EXPLAIN", "IPO_PROCEEDS", "CASHBOOK");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    @Inject AccountingContextSupport ctx;
    @Inject AccountingTx tx;
    @Inject AccountingAuditService audit;
    @Inject ObjectMapper objectMapper;
    @Inject Instance<FormDefinitionQueryApi> formQueryApi;
    @Inject Instance<DocumentOutputApi> docOutputApi;
    @Inject Instance<DocumentEmailApi> docEmailApi;
    @Inject Instance<AccountingTemplateBootstrapApi> templateBootstrapApi;
    @Inject Instance<WorkflowAccountingBootstrapApi> workflowBootstrapApi;

    @Inject @PersistenceUnit("pu-accounting") EntityManager em;
    @Inject @PersistenceUnit("pu-accounting") AccTenantPoliciesRepository policies;
    @Inject @PersistenceUnit("pu-accounting") AccAccountsRepository accounts;
    @Inject @PersistenceUnit("pu-accounting") AccCashAccountsRepository cashAccounts;
    @Inject @PersistenceUnit("pu-accounting") AccCashflowCategoriesRepository categories;
    @Inject @PersistenceUnit("pu-accounting") AccPostingRulesRepository postingRules;
    @Inject @PersistenceUnit("pu-accounting") AccFiscalPeriodsRepository periods;
    @Inject @PersistenceUnit("pu-accounting") AccPaymentRequestsRepository paymentRequests;
    @Inject @PersistenceUnit("pu-accounting") AccPaymentRequestLinesRepository paymentRequestLines;
    @Inject @PersistenceUnit("pu-accounting") AccCashVouchersRepository vouchers;
    @Inject @PersistenceUnit("pu-accounting") AccFundTransfersRepository transfers;
    @Inject @PersistenceUnit("pu-accounting") AccEmployeeAdvancesRepository advances;
    @Inject @PersistenceUnit("pu-accounting") AccExpenseClaimsRepository claims;
    @Inject @PersistenceUnit("pu-accounting") AccBankStatementImportsRepository bankImports;
    @Inject @PersistenceUnit("pu-accounting") AccBankStatementLinesRepository bankLines;
    @Inject @PersistenceUnit("pu-accounting") AccBankReconRulesRepository reconRules;
    @Inject @PersistenceUnit("pu-accounting") AccOpenItemsRepository openItems;
    @Inject @PersistenceUnit("pu-accounting") AccArApOffsetsRepository offsets;
    @Inject @PersistenceUnit("pu-accounting") AccPaymentRunsRepository paymentRuns;
    @Inject @PersistenceUnit("pu-accounting") AccJournalEntriesRepository journalEntries;
    @Inject @PersistenceUnit("pu-accounting") AccJournalLinesRepository journalLines;
    @Inject @PersistenceUnit("pu-accounting") AccFixedAssetsRepository fixedAssets;
    @Inject @PersistenceUnit("pu-accounting") AccVatInvoicesRepository vatInvoices;
    @Inject @PersistenceUnit("pu-accounting") AccFsDossiersRepository fsDossiers;
    @Inject @PersistenceUnit("pu-accounting") AccFsNoteEntriesRepository fsNotes;
    @Inject @PersistenceUnit("pu-accounting") AccAuditAdjustmentsRepository auditAdjs;
    @Inject @PersistenceUnit("pu-accounting") AccEquityEventsRepository equityEvents;
    @Inject @PersistenceUnit("pu-accounting") AccEpsCalculationsRepository epsCalcs;
    @Inject @PersistenceUnit("pu-accounting") AccRelatedPartiesRepository relatedParties;
    @Inject @PersistenceUnit("pu-accounting") AccGroupEntitiesRepository groupEntities;
    @Inject @PersistenceUnit("pu-accounting") AccDisclosureFilingsRepository disclosures;
    @Inject @PersistenceUnit("pu-accounting") AccIpoProceedItemsRepository ipoItems;
    @Inject @PersistenceUnit("pu-accounting") AccIfrsAdjustmentsRepository ifrsAdjs;
    @Inject @PersistenceUnit("pu-accounting") AccApprovalLogsRepository approvalLogs;
    @Inject @PersistenceUnit("pu-accounting") AccFieldAuditDiffsRepository auditDiffs;
    @Inject @PersistenceUnit("pu-accounting") AccDocumentLineageRepository lineage;
    @Inject @PersistenceUnit("pu-accounting") AccInboxEventsRepository inboxEvents;

    public AccOverviewDto getOverview() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            AccTenantPolicies p = ensurePolicy(tenantId, ctx.actorId());
            List<AccCashAccounts> accts = cashAccounts.list("tenantId = ?1 and isActive = true", tenantId);
            BigDecimal physical = accts.stream().map(a -> AccountingSupport.nz(a.physicalBalance)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal pendingIn = accts.stream().map(a -> AccountingSupport.nz(a.pendingInflow)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal committedOut = accts.stream().map(a -> AccountingSupport.nz(a.committedOutflow)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avail = physical.subtract(committedOut);

            BigDecimal arOpen = openItems.list("tenantId = ?1 and itemType = 'AR' and status <> 'SETTLED'", tenantId).stream()
                    .map(i -> AccountingSupport.nz(i.openAmount)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal apOpen = openItems.list("tenantId = ?1 and itemType = 'AP' and status <> 'SETTLED'", tenantId).stream()
                    .map(i -> AccountingSupport.nz(i.openAmount)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal nwc = avail.add(arOpen).subtract(apOpen);

            long pendingReq = paymentRequests.count("tenantId = ?1 and status = 'PENDING_APPROVAL'", tenantId);
            long unmatchedBank = bankLines.count("tenantId = ?1 and matchStatus = 'UNMATCHED'", tenantId);
            long overdueAdv = advances.count("tenantId = ?1 and status in ('DISBURSED','PARTIALLY_SETTLED') and dueDate < ?2",
                    tenantId, LocalDate.now());
            long openFs = fsDossiers.count("tenantId = ?1 and status <> 'AUDITED_PUBLISHED'", tenantId);
            boolean hasDemo = cashAccounts.count("tenantId = ?1 and isDemoData = true", tenantId) > 0
                    || vouchers.count("tenantId = ?1 and isDemoData = true", tenantId) > 0;

            return new AccOverviewDto(
                    AccountingSupport.money(physical),
                    AccountingSupport.money(pendingIn),
                    AccountingSupport.money(committedOut),
                    AccountingSupport.money(avail),
                    AccountingSupport.money(nwc),
                    pendingReq, unmatchedBank, overdueAdv, openFs,
                    p.accountingMode, Boolean.TRUE.equals(p.isPublicListedCompany), hasDemo);
        });
    }

    public AccPolicyDto getPolicy() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> toPolicyDto(ensurePolicy(tenantId, ctx.actorId())));
    }

    public AccPolicyDto savePolicy(AccPolicyDto req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req.sodRelaxedSmallTeam()) {
            String reason = AccountingSupport.trimToNull(req.sodRelaxedReason());
            if (reason == null || reason.length() < 20) {
                throw AccountingSupport.badRequest(AccountingErrorCode.SOD_REASON_REQUIRED,
                        "Reason of at least 20 characters is required to relax small-team SoD",
                        Map.of(AccountingResponseKey.FIELD, "sod_relaxed_reason"));
            }
        }
        return tx.run(tenantId, () -> {
            AccTenantPolicies p = ensurePolicy(tenantId, actorId);
            boolean oldRelax = Boolean.TRUE.equals(p.sodRelaxedSmallTeam);
            boolean oldIpo = Boolean.TRUE.equals(p.isPublicListedCompany);
            if (req.accountingMode() != null) {
                AccountingEnums.AccountingMode target = AccountingSupport.parseEnum(
                        AccountingEnums.AccountingMode.class, req.accountingMode(), "accounting_mode");
                if (target != null && "CASHBOOK_ONLY".equals(target.name()) && !"CASHBOOK_ONLY".equals(p.accountingMode)) {
                    throw AccountingSupport.conflict(AccountingErrorCode.DOWNGRADE_FORBIDDEN,
                            Map.of("current", p.accountingMode, "target", target.name()));
                }
                if (target != null) p.accountingMode = target.name();
            }
            if (req.baseCurrency() != null) {
                String cur = req.baseCurrency().trim().toUpperCase(Locale.ROOT);
                if (!cur.matches("^[A-Z]{3}$")) {
                    throw AccountingSupport.validation("base_currency", "VALIDATION_INVALID", Map.of());
                }
                p.baseCurrency = cur;
            }
            if (req.cashLiquidityPolicy() != null) p.cashLiquidityPolicy = AccountingSupport.parseEnum(
                    AccountingEnums.LiquidityPolicy.class, req.cashLiquidityPolicy(), "cash_liquidity_policy").name();
            if (req.bankLiquidityPolicy() != null) p.bankLiquidityPolicy = AccountingSupport.parseEnum(
                    AccountingEnums.LiquidityPolicy.class, req.bankLiquidityPolicy(), "bank_liquidity_policy").name();
            if (req.maxAdvancePerEmployee() != null) {
                if (req.maxAdvancePerEmployee().signum() < 0) throw AccountingSupport.validation("max_advance_per_employee", "VALIDATION_MIN_VALUE", Map.of("min", 0));
                p.maxAdvancePerEmployee = AccountingSupport.money(req.maxAdvancePerEmployee());
            }
            if (req.advanceOverdueDaysAlert() != null) p.advanceOverdueDaysAlert = Math.max(1, req.advanceOverdueDaysAlert());
            p.blockNewAdvanceIfOverdue = req.blockNewAdvanceIfOverdue();
            if (req.fourEyesCashThreshold() != null) {
                if (req.fourEyesCashThreshold().signum() < 0) throw AccountingSupport.validation("four_eyes_cash_threshold", "VALIDATION_MIN_VALUE", Map.of("min", 0));
                p.fourEyesCashThreshold = AccountingSupport.money(req.fourEyesCashThreshold());
            }
            if (req.roundingDiffTolerance() != null) {
                if (req.roundingDiffTolerance().signum() < 0) throw AccountingSupport.validation("rounding_diff_tolerance", "VALIDATION_MIN_VALUE", Map.of("min", 0));
                p.roundingDiffTolerance = AccountingSupport.money(req.roundingDiffTolerance());
            }
            if (req.citRateDefault() != null) {
                if (req.citRateDefault().signum() < 0 || req.citRateDefault().compareTo(new BigDecimal("100")) > 0) {
                    throw AccountingSupport.validation("cit_rate_default", "VALIDATION_INVALID", Map.of("min", 0, "max", 100));
                }
                p.citRateDefault = req.citRateDefault();
            }
            p.isPublicListedCompany = req.isPublicListedCompany();
            p.sodRelaxedSmallTeam = req.sodRelaxedSmallTeam();
            p.sodRelaxedReason = AccountingSupport.trimToNull(req.sodRelaxedReason());
            p.updatedBy = actorId;
            p.updatedAt = Instant.now();

            if (oldRelax != req.sodRelaxedSmallTeam()) {
                audit.logDiff(tenantId, "POLICY", p.id, "CRITICAL",
                        Map.of("sod_relaxed_small_team", oldRelax),
                        Map.of("sod_relaxed_small_team", req.sodRelaxedSmallTeam()),
                        p.sodRelaxedReason == null ? "Policy updated" : p.sodRelaxedReason, actorId, false);
            } else if (oldIpo != req.isPublicListedCompany()) {
                audit.logDiff(tenantId, "POLICY", p.id, "HIGH",
                        Map.of("is_public_listed_company", oldIpo),
                        Map.of("is_public_listed_company", req.isPublicListedCompany()),
                        "Toggled public listed company mode", actorId, false);
            }
            return toPolicyDto(p);
        });
    }

    public RetroactiveJobDto upgradeMode(ModeUpgradeReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        AccountingEnums.AccountingMode target = AccountingSupport.parseEnum(
                AccountingEnums.AccountingMode.class, req.targetMode(), "target_mode");
        if (target == null) {
            throw AccountingSupport.validation("target_mode", "VALIDATION_REQUIRED", Map.of());
        }
        return tx.run(tenantId, () -> {
            AccTenantPolicies p = ensurePolicy(tenantId, actorId);
            String prev = p.accountingMode;
            if ("CASHBOOK_ONLY".equals(target.name()) && !"CASHBOOK_ONLY".equals(prev)) {
                throw AccountingSupport.conflict(AccountingErrorCode.DOWNGRADE_FORBIDDEN,
                        Map.of("current", prev, "target", target.name()));
            }
            p.accountingMode = target.name();
            p.updatedBy = actorId;
            p.updatedAt = Instant.now();
            int created = 0;
            if ("CASHBOOK_ONLY".equals(prev) && !"CASHBOOK_ONLY".equals(target.name())) {
                List<AccCashVouchers> unposted = vouchers.list(
                        "tenantId = ?1 and status = 'EXECUTED' and journalEntryId is null", tenantId);
                for (AccCashVouchers v : unposted) {
                    AccJournalEntries je = new AccJournalEntries();
                    je.id = UUID.randomUUID();
                    je.tenantId = tenantId;
                    je.entryCode = AccountingSupport.genCode("RETRO");
                    je.entryType = "AUTO";
                    je.periodKey = AccountingSupport.periodKeyOf(v.actualCashDate != null ? v.actualCashDate : v.voucherDate);
                    je.postingDate = v.actualCashDate != null ? v.actualCashDate : v.voucherDate;
                    je.currencyCode = v.currencyCode;
                    je.totalDebitBase = v.baseAmount;
                    je.totalCreditBase = v.baseAmount;
                    je.description = "Retroactive GL posting for " + v.voucherCode;
                    je.sourceModule = "accounting";
                    je.sourceDocId = v.id;
                    je.sourceDocCode = v.voucherCode;
                    je.status = "POSTED";
                    je.makerUserId = actorId;
                    je.postedAt = Instant.now();
                    je.isDemoData = Boolean.TRUE.equals(v.isDemoData);
                    je.createdAt = Instant.now();
                    journalEntries.persist(je);
                    AccCashAccounts cashAcct = cashAccounts.find("tenantId = ?1 and id = ?2", tenantId, v.cashAccountId).firstResult();
                    String glAcct = cashAcct == null ? "1111" : cashAcct.glAccountCode;
                    boolean isOut = !"RECEIPT_01TT".equals(v.voucherType);
                    String contra = isOut ? "331" : "131";
                    AccJournalLines l1 = new AccJournalLines();
                    l1.id = UUID.randomUUID(); l1.tenantId = tenantId; l1.entryId = je.id; l1.lineNo = 1;
                    l1.accountCode = isOut ? contra : glAcct;
                    l1.debitBase = AccountingSupport.money(v.baseAmount); l1.creditBase = BigDecimal.ZERO;
                    l1.isRelatedParty = false; l1.isIntercompany = false;
                    l1.memo = je.description; l1.isDemoData = je.isDemoData;
                    journalLines.persist(l1);
                    AccJournalLines l2 = new AccJournalLines();
                    l2.id = UUID.randomUUID(); l2.tenantId = tenantId; l2.entryId = je.id; l2.lineNo = 2;
                    l2.accountCode = isOut ? glAcct : contra;
                    l2.debitBase = BigDecimal.ZERO; l2.creditBase = AccountingSupport.money(v.baseAmount);
                    l2.isRelatedParty = false; l2.isIntercompany = false;
                    l2.memo = je.description; l2.isDemoData = je.isDemoData;
                    journalLines.persist(l2);
                    v.journalEntryId = je.id;
                    created++;
                }
            }
            audit.logDiff(tenantId, "POLICY", p.id, "HIGH",
                    Map.of("accounting_mode", prev), Map.of("accounting_mode", target.name()),
                    "Accounting mode upgrade", actorId, false);
            return new RetroactiveJobDto(prev, target.name(), created, "COMPLETED");
        });
    }

    public AccReadinessDto getReadiness() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            boolean polExists = policies.count("tenantId", tenantId) > 0;
            long coa = accounts.count("tenantId", tenantId);
            long rules = postingRules.count("tenantId", tenantId);
            long cats = categories.count("tenantId", tenantId);
            long demoCash = cashAccounts.count("tenantId = ?1 and isDemoData = true", tenantId);
            long demoV = vouchers.count("tenantId = ?1 and isDemoData = true", tenantId);
            return new AccReadinessDto(polExists, coa, rules, cats,
                    FORM_ENTITY_TYPES.size(), 10, WorkflowAccountingDefinitions.ALL_KEYS.size(),
                    demoCash > 0 || demoV > 0, demoCash, demoV);
        });
    }

    /** Layer A idempotent bootstrap — never inserts fake transactions, never overwrites customized config. */
    public BootstrapResultDto bootstrapDefaults() {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            boolean existed = policies.count("tenantId", tenantId) > 0;
            ensurePolicy(tenantId, actorId);
            int coaIns = seedDefaultCoa(tenantId);
            int ruleIns = seedDefaultPostingRules(tenantId);
            int catIns = seedDefaultCategories(tenantId);
            seedDefaultReconRules(tenantId);
            int templatesReady = 0;
            if (templateBootstrapApi != null && !templateBootstrapApi.isUnsatisfied() && ctx.isModuleActive("document-template")) {
                try { templateBootstrapApi.get().ensureAccountingTemplatesForCurrentTenant(); templatesReady = 10; } catch (RuntimeException ignored) {}
            }
            int workflowsReady = 0;
            if (workflowBootstrapApi != null && !workflowBootstrapApi.isUnsatisfied() && ctx.isModuleActive("workflow")) {
                try { workflowBootstrapApi.get().ensureForCurrentTenant(); workflowsReady = WorkflowAccountingDefinitions.ALL_KEYS.size(); } catch (RuntimeException ignored) {}
            }
            return new BootstrapResultDto(!existed, coaIns, ruleIns, catIns,
                    FORM_ENTITY_TYPES.size(), templatesReady, workflowsReady);
        });
    }

    /** Layer B opt-in demo dataset (Công ty TNHH TM & SX Minh An) — every row flagged is_demo_data = true. */
    public DemoDataResultDto seedDemoData() {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            ensurePolicy(tenantId, actorId);
            seedDefaultCoa(tenantId);
            seedDefaultPostingRules(tenantId);
            seedDefaultCategories(tenantId);
            seedDefaultReconRules(tenantId);

            long existing = cashAccounts.count("tenantId = ?1 and isDemoData = true", tenantId);
            // Always backfill demo inbox events & balanced demo journal lines even on existing demo tenants
            if (inboxEvents.count("tenantId = ?1 and eventId = 'DEMO-EVT-INV-001'", tenantId) == 0) {
                AccInboxEvents ev1 = new AccInboxEvents();
                ev1.eventId = "DEMO-EVT-INV-001"; ev1.tenantId = tenantId;
                ev1.eventType = "inventory.voucher.posted"; ev1.sourceModule = "inventory";
                ev1.payloadJson = objectMapper.valueToTree(Map.of("voucher_no", "DEMO-XK-001", "amount", 45000000));
                ev1.status = "PROCESSED"; ev1.isDemoData = true; ev1.processedAt = Instant.now();
                inboxEvents.persist(ev1);
            }
            if (inboxEvents.count("tenantId = ?1 and eventId = 'DEMO-EVT-CRM-001'", tenantId) == 0) {
                AccInboxEvents ev2 = new AccInboxEvents();
                ev2.eventId = "DEMO-EVT-CRM-001"; ev2.tenantId = tenantId;
                ev2.eventType = "crm.sales_order.confirmed"; ev2.sourceModule = "crm";
                ev2.payloadJson = objectMapper.valueToTree(Map.of("order_no", "DEMO-SO-001", "amount", 420000000));
                ev2.status = "PROCESSED"; ev2.isDemoData = true; ev2.processedAt = Instant.now();
                inboxEvents.persist(ev2);
            }
            AccJournalEntries existingDemoJe = journalEntries.find("tenantId = ?1 and entryCode = 'DEMO-BT-001'", tenantId).firstResult();
            if (existingDemoJe != null && journalLines.count("tenantId = ?1 and entryId = ?2", tenantId, existingDemoJe.id) == 0) {
                AccJournalLines jl1 = new AccJournalLines();
                jl1.id = UUID.randomUUID(); jl1.tenantId = tenantId; jl1.entryId = existingDemoJe.id; jl1.lineNo = 1;
                jl1.accountCode = "1121"; jl1.debitForeign = new BigDecimal("650000000"); jl1.creditForeign = BigDecimal.ZERO;
                jl1.fxRate = BigDecimal.ONE; jl1.debitBase = new BigDecimal("650000000"); jl1.creditBase = BigDecimal.ZERO;
                jl1.isRelatedParty = false; jl1.isIntercompany = false;
                jl1.memo = "Thu tiền bán hàng DEMO-PT-001"; jl1.isDemoData = true;
                journalLines.persist(jl1);
                AccJournalLines jl2 = new AccJournalLines();
                jl2.id = UUID.randomUUID(); jl2.tenantId = tenantId; jl2.entryId = existingDemoJe.id; jl2.lineNo = 2;
                jl2.accountCode = "511"; jl2.debitForeign = BigDecimal.ZERO; jl2.creditForeign = new BigDecimal("650000000");
                jl2.fxRate = BigDecimal.ONE; jl2.debitBase = BigDecimal.ZERO; jl2.creditBase = new BigDecimal("650000000");
                jl2.isRelatedParty = false; jl2.isIntercompany = false;
                jl2.memo = "Doanh thu bán hàng DEMO-PT-001"; jl2.isDemoData = true;
                journalLines.persist(jl2);
            }
            if (existing > 0) {
                return new DemoDataResultDto("ALREADY_PRESENT", existing,
                        vouchers.count("tenantId = ?1 and isDemoData = true", tenantId),
                        openItems.count("tenantId = ?1 and isDemoData = true", tenantId),
                        journalEntries.count("tenantId = ?1 and isDemoData = true", tenantId),
                        fsDossiers.count("tenantId = ?1 and isDemoData = true", tenantId));
            }

            String curPeriod = AccountingSupport.periodKeyOf(LocalDate.now());
            // Ensure current year periods exist
            int yr = LocalDate.now().getYear();
            for (int m = 1; m <= 12; m++) {
                String pk = String.format(Locale.ROOT, "%04d-%02d", yr, m);
                if (periods.count("tenantId = ?1 and periodKey = ?2", tenantId, pk) == 0) {
                    AccFiscalPeriods fp = new AccFiscalPeriods();
                    fp.id = UUID.randomUUID();
                    fp.tenantId = tenantId;
                    fp.fiscalYear = yr;
                    fp.periodNo = m;
                    fp.periodKey = pk;
                    fp.startDate = LocalDate.of(yr, m, 1);
                    fp.endDate = fp.startDate.withDayOfMonth(fp.startDate.lengthOfMonth());
                    fp.status = "OPEN";
                    fp.isDemoData = true;
                    fp.createdAt = Instant.now();
                    periods.persist(fp);
                }
            }

            // 4 demo cash/bank accounts
            AccCashAccounts cashVnd = makeDemoCash(tenantId, "DEMO-CASH-VND", "Quỹ tiền mặt VND (Minh An)", "CASH", "VND", "1111", null, null, null, new BigDecimal("500000000"));
            AccCashAccounts bankVcb = makeDemoCash(tenantId, "DEMO-BANK-VCB", "Vietcombank VND (Minh An)", "BANK", "VND", "1121", "Vietcombank", "970436", "0071001234567", new BigDecimal("2500000000"));
            makeDemoCash(tenantId, "DEMO-BANK-TCB", "Techcombank VND (Minh An)", "BANK", "VND", "1121", "Techcombank", "970407", "1903123456789", new BigDecimal("1200000000"));
            makeDemoCash(tenantId, "DEMO-BANK-USD", "Vietcombank USD (Minh An)", "BANK", "USD", "1122", "Vietcombank", "970436", "0071379988776", new BigDecimal("50000"));

            // Demo payment request
            AccPaymentRequests pr = new AccPaymentRequests();
            pr.id = UUID.randomUUID(); pr.tenantId = tenantId; pr.requestCode = "DEMO-DN-001";
            pr.direction = "PAYMENT"; pr.partnerType = "SUPPLIER"; pr.partnerName = "Công ty Nhựa Việt Tiến";
            pr.currencyCode = "VND"; pr.fxRate = BigDecimal.ONE; pr.totalAmount = new BigDecimal("85000000");
            pr.baseAmount = new BigDecimal("85000000"); pr.isRelatedParty = false; pr.status = "PENDING_APPROVAL"; pr.reason = "Thanh toán vật tư đóng gói T1";
            pr.requesterUserId = actorId; pr.isDemoData = true; pr.createdAt = Instant.now(); pr.updatedAt = Instant.now();
            paymentRequests.persist(pr);

            // Demo executed vouchers
            AccCashVouchers v1 = makeDemoVoucher(tenantId, "DEMO-PT-001", "RECEIPT_01TT", bankVcb.id, "Công ty TM Sao Mai", new BigDecimal("650000000"), "Thu tiền hàng HĐ-001", "EXECUTED", actorId);
            AccCashVouchers v2 = makeDemoVoucher(tenantId, "DEMO-PC-001", "PAYMENT_02TT", cashVnd.id, "Văn phòng phẩm Hồng Hà", new BigDecimal("12500000"), "Chi mua văn phòng phẩm", "EXECUTED", actorId);
            makeDemoVoucher(tenantId, "DEMO-UNC-001", "BANK_ORDER_UNC", bankVcb.id, "Điện lực TP.HCM", new BigDecimal("45000000"), "Thanh toán tiền điện nhà xưởng", "APPROVED", actorId);
            bankVcb.committedOutflow = new BigDecimal("45000000");

            // Demo employee advance
            AccEmployeeAdvances adv = new AccEmployeeAdvances();
            adv.id = UUID.randomUUID(); adv.tenantId = tenantId; adv.advanceCode = "DEMO-TU-001";
            adv.employeeName = "Nguyễn Văn Nam"; adv.requesterUserId = actorId;
            adv.requestedAmount = new BigDecimal("20000000"); adv.disbursedAmount = new BigDecimal("20000000");
            adv.settledAmount = BigDecimal.ZERO; adv.dueDate = LocalDate.now().minusDays(5);
            adv.reason = "Công tác triển khai khách hàng miền Trung"; adv.status = "DISBURSED";
            adv.isDemoData = true; adv.createdAt = Instant.now(); adv.updatedAt = Instant.now();
            advances.persist(adv);

            // Demo bank statement lines
            makeDemoBankLine(tenantId, bankVcb.id, new BigDecimal("650000000"), "CT Sao Mai thanh toan DEMO-PT-001", "REF-VCB-001");
            makeDemoBankLine(tenantId, bankVcb.id, new BigDecimal("-55000"), "PHI QUAN LY TAI KHOAN THANG", "REF-VCB-002");

            // Demo AR/AP open items
            makeDemoOpenItem(tenantId, "AR", "DEMO-HD-AR-01", "Công ty CP Bán lẻ Đông Á", "0301234567", new BigDecimal("420000000"), LocalDate.now().minusDays(15), LocalDate.now().plusDays(15));
            makeDemoOpenItem(tenantId, "AR", "DEMO-HD-AR-02", "Siêu thị Miền Nam", "0309988776", new BigDecimal("180000000"), LocalDate.now().minusDays(75), LocalDate.now().minusDays(45));
            makeDemoOpenItem(tenantId, "AP", "DEMO-HD-AP-01", "Công ty Nhựa Việt Tiến", "0311223344", new BigDecimal("210000000"), LocalDate.now().minusDays(20), LocalDate.now().plusDays(10));
            makeDemoOpenItem(tenantId, "AP", "DEMO-HD-AP-02", "Vận tải Toàn Cầu", "0315566778", new BigDecimal("95000000"), LocalDate.now().minusDays(50), LocalDate.now().minusDays(20));

            // Demo balanced journal entry
            AccJournalEntries je = new AccJournalEntries();
            je.id = UUID.randomUUID(); je.tenantId = tenantId; je.entryCode = "DEMO-BT-001";
            je.entryType = "AUTO"; je.periodKey = curPeriod; je.postingDate = LocalDate.now();
            je.currencyCode = "VND"; je.totalDebitBase = new BigDecimal("650000000"); je.totalCreditBase = new BigDecimal("650000000");
            je.description = "Hạch toán thu tiền bán hàng DEMO-PT-001"; je.status = "POSTED";
            je.makerUserId = actorId; je.postedAt = Instant.now(); je.isDemoData = true; je.createdAt = Instant.now();
            journalEntries.persist(je);
            v1.journalEntryId = je.id;
            AccJournalLines djl1 = new AccJournalLines();
            djl1.id = UUID.randomUUID(); djl1.tenantId = tenantId; djl1.entryId = je.id; djl1.lineNo = 1;
            djl1.accountCode = "1121"; djl1.debitForeign = new BigDecimal("650000000"); djl1.creditForeign = BigDecimal.ZERO;
            djl1.fxRate = BigDecimal.ONE; djl1.debitBase = new BigDecimal("650000000"); djl1.creditBase = BigDecimal.ZERO;
            djl1.isRelatedParty = false; djl1.isIntercompany = false;
            djl1.memo = "Thu tiền bán hàng DEMO-PT-001"; djl1.isDemoData = true;
            journalLines.persist(djl1);
            AccJournalLines djl2 = new AccJournalLines();
            djl2.id = UUID.randomUUID(); djl2.tenantId = tenantId; djl2.entryId = je.id; djl2.lineNo = 2;
            djl2.accountCode = "511"; djl2.debitForeign = BigDecimal.ZERO; djl2.creditForeign = new BigDecimal("650000000");
            djl2.fxRate = BigDecimal.ONE; djl2.debitBase = BigDecimal.ZERO; djl2.creditBase = new BigDecimal("650000000");
            djl2.isRelatedParty = false; djl2.isIntercompany = false;
            djl2.memo = "Doanh thu bán hàng DEMO-PT-001"; djl2.isDemoData = true;
            journalLines.persist(djl2);

            // Demo fixed asset
            AccFixedAssets fa = new AccFixedAssets();
            fa.id = UUID.randomUUID(); fa.tenantId = tenantId; fa.assetCode = "DEMO-TSCD-01";
            fa.name = "Máy đóng gói tự động Minh An"; fa.assetType = "FIXED_TANGIBLE";
            fa.originalCost = new BigDecimal("360000000"); fa.salvageValue = BigDecimal.ZERO;
            fa.accumulatedDepr = new BigDecimal("30000000"); fa.usefulLifeMonths = 36;
            fa.startDate = LocalDate.now().minusMonths(3); fa.costAccountCode = "6274"; fa.deprAccountCode = "2141";
            fa.status = "ACTIVE"; fa.isDemoData = true; fa.createdAt = Instant.now();
            fixedAssets.persist(fa);

            // Demo VAT invoices
            AccVatInvoices vi = new AccVatInvoices();
            vi.id = UUID.randomUUID(); vi.tenantId = tenantId; vi.direction = "INPUT";
            vi.partnerTaxCode = "0311223344"; vi.partnerName = "Công ty Nhựa Việt Tiến";
            vi.invoiceSeries = "1C27TMA"; vi.invoiceNumber = "0000123";
            vi.invoiceDate = LocalDate.now().minusDays(10); vi.taxCode = "VAT10";
            vi.amountBeforeTax = new BigDecimal("190909091"); vi.vatAmount = new BigDecimal("19090909");
            vi.periodKey = curPeriod; vi.isDemoData = true; vi.createdAt = Instant.now();
            vatInvoices.persist(vi);

            // Demo FS dossier
            AccFsDossiers fd = new AccFsDossiers();
            fd.id = UUID.randomUUID(); fd.tenantId = tenantId; fd.dossierCode = "DEMO-BCTC-" + curPeriod;
            fd.periodType = "ANNUAL"; fd.periodKey = String.valueOf(yr); fd.status = "SELF_PREPARED";
            fd.reclassifyShortLong = true; fd.balanceDiff = BigDecimal.ZERO; fd.cfDiff = BigDecimal.ZERO;
            fd.isDemoData = true; fd.createdAt = Instant.now(); fd.updatedAt = Instant.now();
            fsDossiers.persist(fd);

            // Demo IPO / RPT / Group Entities / Disclosure
            AccRelatedParties rp = new AccRelatedParties();
            rp.id = UUID.randomUUID(); rp.tenantId = tenantId; rp.partyCode = "DEMO-RPT-01";
            rp.partyName = "Công ty CP Đầu tư Minh An Holdings"; rp.relationshipType = "PARENT_SHAREHOLDER";
            rp.boardApprovalThreshold = new BigDecimal("500000000"); rp.remunerationAmount = new BigDecimal("1200000000");
            rp.isActive = true; rp.isDemoData = true;
            relatedParties.persist(rp);

            AccGroupEntities ge = new AccGroupEntities();
            ge.id = UUID.randomUUID(); ge.tenantId = tenantId; ge.entityCode = "DEMO-SUB-01";
            ge.name = "Công ty TNHH Phân phối Minh An Miền Bắc"; ge.entityRole = "SUBSIDIARY";
            ge.ownershipPct = new BigDecimal("80.00"); ge.votingPct = new BigDecimal("80.00");
            ge.nciPct = new BigDecimal("20.00"); ge.isActive = true; ge.isDemoData = true;
            groupEntities.persist(ge);

            AccIpoProceedItems ipo = new AccIpoProceedItems();
            ipo.id = UUID.randomUUID(); ipo.tenantId = tenantId; ipo.itemCode = "DEMO-IPO-01";
            ipo.name = "Mở rộng dây chuyền sản xuất số 2"; ipo.prospectusLimit = new BigDecimal("50000000000");
            ipo.disbursedAmount = new BigDecimal("18500000000"); ipo.status = "ACTIVE"; ipo.isDemoData = true;
            ipoItems.persist(ipo);

            AccDisclosureFilings df = new AccDisclosureFilings();
            df.id = UUID.randomUUID(); df.tenantId = tenantId; df.filingCode = "DEMO-TT96-01";
            df.periodKey = curPeriod; df.filingType = "PROFIT_EXPLANATION";
            df.dueDate = LocalDate.now().plusDays(15); df.varianceYoyPct = new BigDecimal("18.50");
            df.explanationText = "Lợi nhuận tăng 18.5% nhờ tối ưu giá vốn và doanh thu kênh phân phối mới.";
            df.status = "DRAFTING"; df.isDemoData = true; df.createdAt = Instant.now();
            disclosures.persist(df);

            audit.logApproval(tenantId, "VOUCHER", v1.id, 1, "EXECUTED", actorId, "ACC_CASHIER", "Demo seed", true);
            audit.logApproval(tenantId, "VOUCHER", v2.id, 1, "EXECUTED", actorId, "ACC_CASHIER", "Demo seed", true);
            audit.linkDocs(tenantId, "accounting", "VOUCHER", v1.id, v1.voucherCode, "JOURNAL", je.id, je.entryCode, "POSTED_TO", true);

            // Seed demo outbox inbox events demonstrating live cross-module flow
            if (inboxEvents.count("tenantId = ?1 and eventId = 'DEMO-EVT-INV-001'", tenantId) == 0) {
                AccInboxEvents ev1 = new AccInboxEvents();
                ev1.eventId = "DEMO-EVT-INV-001"; ev1.tenantId = tenantId;
                ev1.eventType = "inventory.voucher.posted"; ev1.sourceModule = "inventory";
                ev1.payloadJson = objectMapper.valueToTree(Map.of("voucher_no", "DEMO-XK-001", "amount", 45000000));
                ev1.status = "PROCESSED"; ev1.isDemoData = true; ev1.processedAt = Instant.now();
                inboxEvents.persist(ev1);
            }
            if (inboxEvents.count("tenantId = ?1 and eventId = 'DEMO-EVT-CRM-001'", tenantId) == 0) {
                AccInboxEvents ev2 = new AccInboxEvents();
                ev2.eventId = "DEMO-EVT-CRM-001"; ev2.tenantId = tenantId;
                ev2.eventType = "crm.sales_order.confirmed"; ev2.sourceModule = "crm";
                ev2.payloadJson = objectMapper.valueToTree(Map.of("order_no", "DEMO-SO-001", "amount", 420000000));
                ev2.status = "PROCESSED"; ev2.isDemoData = true; ev2.processedAt = Instant.now();
                inboxEvents.persist(ev2);
            }
            if (templateBootstrapApi != null && !templateBootstrapApi.isUnsatisfied() && ctx.isModuleActive("document-template")) {
                try { templateBootstrapApi.get().ensureAccountingTemplatesForCurrentTenant(); } catch (RuntimeException ignored) {}
            }
            if (workflowBootstrapApi != null && !workflowBootstrapApi.isUnsatisfied() && ctx.isModuleActive("workflow")) {
                try { workflowBootstrapApi.get().ensureForCurrentTenant(); } catch (RuntimeException ignored) {}
            }

            return new DemoDataResultDto("SEEDED", 4, 3, 4, 1, 1);
        });
    }

    /** Removes ONLY is_demo_data = true rows after explicit "XOA DEMO" confirmation. Preserves 100% real data. */
    public DemoDataResultDto resetDemoData(DemoResetReq req) {
        if (req == null || !"XOA DEMO".equals(AccountingSupport.trimToNull(req.confirm()))) {
            throw AccountingSupport.badRequest(AccountingErrorCode.DEMO_RESET_CONFIRM_INVALID,
                    "Confirmation text must be exactly 'XOA DEMO'",
                    Map.of(AccountingResponseKey.CONFIRM, "XOA DEMO"));
        }
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long cashCount = cashAccounts.count("tenantId = ?1 and isDemoData = true", tenantId);
            long vCount = vouchers.count("tenantId = ?1 and isDemoData = true", tenantId);
            long oiCount = openItems.count("tenantId = ?1 and isDemoData = true", tenantId);
            long jeCount = journalEntries.count("tenantId = ?1 and isDemoData = true", tenantId);
            long fsCount = fsDossiers.count("tenantId = ?1 and isDemoData = true", tenantId);

            // Clean append-only demo rows safely via SECURITY DEFINER function
            em.createNativeQuery("SELECT public.fn_acc_delete_demo_append_only(:t)")
                    .setParameter("t", tenantId)
                    .getSingleResult();

            ifrsAdjs.delete("tenantId = ?1 and isDemoData = true", tenantId);
            ipoItems.delete("tenantId = ?1 and isDemoData = true", tenantId);
            disclosures.delete("tenantId = ?1 and isDemoData = true", tenantId);
            groupEntities.delete("tenantId = ?1 and isDemoData = true", tenantId);
            relatedParties.delete("tenantId = ?1 and isDemoData = true", tenantId);
            epsCalcs.delete("tenantId = ?1 and isDemoData = true", tenantId);
            equityEvents.delete("tenantId = ?1 and isDemoData = true", tenantId);
            auditAdjs.delete("tenantId = ?1 and isDemoData = true", tenantId);
            fsNotes.delete("tenantId = ?1 and isDemoData = true", tenantId);
            fsDossiers.delete("tenantId = ?1 and isDemoData = true", tenantId);
            vatInvoices.delete("tenantId = ?1 and isDemoData = true", tenantId);
            fixedAssets.delete("tenantId = ?1 and isDemoData = true", tenantId);
            bankLines.delete("tenantId = ?1 and isDemoData = true", tenantId);
            bankImports.delete("tenantId = ?1 and isDemoData = true", tenantId);
            paymentRuns.delete("tenantId = ?1 and isDemoData = true", tenantId);
            offsets.delete("tenantId = ?1 and isDemoData = true", tenantId);
            openItems.delete("tenantId = ?1 and isDemoData = true", tenantId);
            claims.delete("tenantId = ?1 and isDemoData = true", tenantId);
            advances.delete("tenantId = ?1 and isDemoData = true", tenantId);
            transfers.delete("tenantId = ?1 and isDemoData = true", tenantId);
            vouchers.delete("tenantId = ?1 and isDemoData = true", tenantId);
            paymentRequestLines.delete("tenantId = ?1 and isDemoData = true", tenantId);
            paymentRequests.delete("tenantId = ?1 and isDemoData = true", tenantId);
            journalEntries.delete("tenantId = ?1 and isDemoData = true", tenantId);
            cashAccounts.delete("tenantId = ?1 and isDemoData = true", tenantId);
            periods.delete("tenantId = ?1 and isDemoData = true", tenantId);

            return new DemoDataResultDto("RESET", cashCount, vCount, oiCount, jeCount, fsCount);
        });
    }

    public AuditBundleDto getAudit(String entityType, UUID entityId) {
        UUID tenantId = ctx.tenantId();
        String normType = AccountingSupport.requireText(entityType, "entity_type").toUpperCase(Locale.ROOT);
        return tx.run(tenantId, () -> {
            List<AuditApprovalItem> aprs = approvalLogs.list(
                    "tenantId = ?1 and entityType = ?2 and entityId = ?3 order by createdAt asc",
                    tenantId, normType, entityId).stream()
                    .map(a -> new AuditApprovalItem(a.id, a.stepNo == null ? 1 : a.stepNo, a.action,
                            a.actorUserId, a.actorRole, a.comment, a.createdAt)).toList();
            List<AuditDiffItem> diffs = auditDiffs.list(
                    "tenantId = ?1 and entityType = ?2 and entityId = ?3 order by createdAt desc",
                    tenantId, normType, entityId).stream()
                    .map(d -> new AuditDiffItem(d.id, d.severity, d.reason, d.actorUserId,
                            d.beforeJson == null ? null : d.beforeJson.toString(),
                            d.afterJson == null ? null : d.afterJson.toString(), d.createdAt)).toList();
            List<AuditLineageItem> edges = lineage.list(
                    "tenantId = ?1 and ((sourceType = ?2 and sourceId = ?3) or (targetType = ?2 and targetId = ?3)) order by createdAt asc",
                    tenantId, normType, entityId).stream()
                    .map(l -> new AuditLineageItem(l.id, l.sourceModule, l.sourceType, l.sourceCode,
                            l.targetType, l.targetCode, l.relationType, l.createdAt)).toList();
            return new AuditBundleDto(normType, entityId, aprs, diffs, edges);
        });
    }

    public FormSchemaDto getFormSchema(String entityType, UUID branchId) {
        String norm = AccountingSupport.requireText(entityType, "entity_type").toUpperCase(Locale.ROOT);
        if (!FORM_ENTITY_TYPES.contains(norm)) {
            throw AccountingSupport.badRequest(AccountingErrorCode.INVALID_FILTER_ENUM,
                    "Unsupported accounting form entity type",
                    Map.of(AccountingResponseKey.ENTITY_TYPE, norm, AccountingResponseKey.ALLOWED, FORM_ENTITY_TYPES));
        }
        if (formQueryApi == null || formQueryApi.isUnsatisfied()) {
            return new FormSchemaDto(norm, null, null, "NONE", "{}", List.of());
        }
        return formQueryApi.get().resolveDefinition(norm, branchId)
                .map(s -> new FormSchemaDto(norm, s.formId(), s.formVersion(), s.scopeLevel(),
                        s.schemaJson(), s.systemLockedFields()))
                .orElse(new FormSchemaDto(norm, null, null, "NONE", "{}", List.of()));
    }

    public DocRenderDto renderDocument(String entityType, UUID entityId, String format) {
        return renderDocument(entityType, entityId, format, null);
    }

    public DocRenderDto renderDocument(String entityType, UUID entityId, String format, String templateCodeOverride) {
        String norm = AccountingSupport.requireText(entityType, "entity_type").toUpperCase(Locale.ROOT);
        if (!DOC_ENTITY_TYPES.contains(norm)) {
            throw AccountingSupport.badRequest(AccountingErrorCode.INVALID_FILTER_ENUM,
                    "Unsupported accounting document type",
                    Map.of(AccountingResponseKey.ENTITY_TYPE, norm, AccountingResponseKey.ALLOWED, DOC_ENTITY_TYPES));
        }
        UUID tenantId = ctx.tenantId();
        String fmt = (format == null || format.isBlank()) ? "PDF" : format.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PDF", "DOCX", "XLSX").contains(fmt)) {
            throw AccountingSupport.badRequest(AccountingErrorCode.INVALID_FILTER_ENUM,
                    "Unsupported document format", Map.of(AccountingResponseKey.ALLOWED, List.of("PDF", "DOCX", "XLSX")));
        }
        return tx.run(tenantId, () -> {
            String docCode = resolveExistingDocumentCode(tenantId, norm, entityId);
            if (docCode == null) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND,
                        Map.of(AccountingResponseKey.ENTITY_TYPE, norm, AccountingResponseKey.ID, entityId));
            }
            if (docOutputApi == null || docOutputApi.isUnsatisfied()) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND,
                        Map.of(AccountingResponseKey.ENTITY_TYPE, norm, "reason", "provider_unavailable"));
            }
            if (templateBootstrapApi != null && !templateBootstrapApi.isUnsatisfied()) {
                templateBootstrapApi.get().ensureAccountingTemplatesForCurrentTenant();
            }
            Map<String, Object> mergeData = buildRichMergeData(tenantId, norm, entityId, docCode);
            String tplCode = (templateCodeOverride == null || templateCodeOverride.isBlank())
                    ? "ACC_TPL_" + norm : templateCodeOverride.trim().toUpperCase(Locale.ROOT);
            var res = docOutputApi.get().render(new DocumentOutputApi.RenderRequest(
                    "ACC_" + norm, entityId, null, null, fmt, "EXPORT",
                    mergeData, Map.of(),
                    DocumentOutputApi.WatermarkMode.NONE,
                    "acc:" + norm + ":" + entityId + ":" + fmt + ":" + tplCode,
                    tplCode));
            if (res == null) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND,
                        Map.of(AccountingResponseKey.ENTITY_TYPE, norm, "reason", "template_not_rendered"));
            }
            String signedUrl = null;
            var urlRes = docOutputApi.get().downloadUrl(res.snapshotId(), "Accounting output download");
            if (urlRes != null) {
                signedUrl = urlRes.url();
            }
            String fileName = docCode.replaceAll("[^A-Za-z0-9._-]+", "-") + "." + fmt.toLowerCase(Locale.ROOT);
            if (lineage.count("tenantId = ?1 and sourceType = ?2 and sourceId = ?3 and targetId = ?4 and relationType = 'RENDERED_OUTPUT'",
                    tenantId, norm, entityId, res.snapshotId()) == 0) {
                audit.linkDocs(tenantId, "document-template", norm, entityId, docCode,
                        fmt, res.snapshotId(), fileName, "RENDERED_OUTPUT", false);
            }
            return new DocRenderDto(res.snapshotId(), docCode, fmt, res.watermarked(), signedUrl, fileName);
        });
    }

    public List<DocHistoryItemDto> getDocumentHistory(String entityType, UUID entityId) {
        String norm = AccountingSupport.requireText(entityType, "entity_type").toUpperCase(Locale.ROOT);
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            List<AccDocumentLineage> rows = lineage.list(
                    "tenantId = ?1 and sourceType = ?2 and sourceId = ?3 and relationType = 'RENDERED_OUTPUT' order by createdAt desc",
                    tenantId, norm, entityId);
            List<DocHistoryItemDto> out = new java.util.ArrayList<>();
            for (AccDocumentLineage row : rows) {
                String url = null;
                if (docOutputApi != null && !docOutputApi.isUnsatisfied() && row.targetId != null) {
                    try {
                        var signed = docOutputApi.get().downloadUrl(row.targetId, "History view");
                        if (signed != null) url = signed.url();
                    } catch (RuntimeException ex) {
                        LOG.warnf("Failed to sign history URL for snapshot %s: %s", row.targetId, ex.getMessage());
                    }
                }
                out.add(new DocHistoryItemDto(row.targetId, row.sourceCode, row.targetType,
                        row.targetCode, url, row.createdAt));
            }
            return out;
        });
    }

    private Map<String, Object> buildRichMergeData(UUID tenantId, String norm, UUID id, String docCode) {
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("document_code", docCode);
        m.put("doc_date", LocalDate.now().toString());
        m.put("period_key", AccountingSupport.periodKeyOf(LocalDate.now()));
        m.put("currency_code", "VND");
        m.put("partner_name", "-");
        m.put("amount_formatted", "0");
        m.put("description", "");
        m.put("status", "ISSUED");
        List<Map<String, String>> lines = new java.util.ArrayList<>();
        switch (norm) {
            case "VOUCHER", "CASHBOOK" -> {
                AccCashVouchers v = vouchers.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                if (v != null) {
                    m.put("doc_date", v.voucherDate == null ? LocalDate.now().toString() : v.voucherDate.toString());
                    m.put("partner_name", v.partnerName == null ? "-" : v.partnerName);
                    m.put("currency_code", v.currencyCode == null ? "VND" : v.currencyCode);
                    m.put("amount_formatted", formatPlainMoney(v.amount));
                    m.put("description", v.description == null ? "" : v.description);
                    m.put("status", v.status == null ? "DRAFT" : v.status);
                    lines.add(Map.of("label", v.description == null ? v.voucherType : v.description,
                            "code", v.voucherType == null ? "VOUCHER" : v.voucherType,
                            "value", formatPlainMoney(v.amount) + " " + m.get("currency_code")));
                }
            }
            case "PAYMENT_REQUEST" -> {
                AccPaymentRequests r = paymentRequests.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                if (r != null) {
                    m.put("partner_name", r.partnerName == null ? "-" : r.partnerName);
                    m.put("currency_code", r.currencyCode == null ? "VND" : r.currencyCode);
                    m.put("amount_formatted", AccountingSupport.money(r.totalAmount).toPlainString());
                    m.put("description", r.reason == null ? "" : r.reason);
                    m.put("status", r.status == null ? "DRAFT" : r.status);
                    for (AccPaymentRequestLines l : paymentRequestLines.list("tenantId = ?1 and requestId = ?2 order by lineNo asc", tenantId, id)) {
                        lines.add(Map.of("label", l.note == null ? l.cashflowCategoryCode : l.note,
                                "code", l.cashflowCategoryCode == null ? "-" : l.cashflowCategoryCode,
                                "value", AccountingSupport.money(l.amount).toPlainString()));
                    }
                }
            }
            case "ADVANCE" -> {
                AccEmployeeAdvances a = advances.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                if (a != null) {
                    m.put("partner_name", a.employeeName == null ? "-" : a.employeeName);
                    m.put("amount_formatted", AccountingSupport.money(a.requestedAmount).toPlainString());
                    m.put("description", a.reason == null ? "" : a.reason);
                    m.put("status", a.status == null ? "DRAFT" : a.status);
                    lines.add(Map.of("label", "Tạm ứng", "code", "141", "value", AccountingSupport.money(a.requestedAmount).toPlainString()));
                }
            }
            case "JOURNAL" -> {
                AccJournalEntries j = journalEntries.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                if (j != null) {
                    m.put("period_key", j.periodKey == null ? m.get("period_key") : j.periodKey);
                    m.put("currency_code", j.currencyCode == null ? "VND" : j.currencyCode);
                    m.put("amount_formatted", AccountingSupport.money(j.totalDebitBase).toPlainString());
                    m.put("description", j.description == null ? "" : j.description);
                    m.put("status", j.status == null ? "POSTED" : j.status);
                    for (AccJournalLines jl : journalLines.list("tenantId = ?1 and entryId = ?2 order by lineNo asc", tenantId, id)) {
                        String side = AccountingSupport.nz(jl.debitBase).compareTo(BigDecimal.ZERO) > 0
                                ? "Dr " + AccountingSupport.money(jl.debitBase).toPlainString()
                                : "Cr " + AccountingSupport.money(jl.creditBase).toPlainString();
                        lines.add(Map.of("label", jl.memo == null ? j.description : jl.memo,
                                "code", jl.accountCode == null ? "-" : jl.accountCode,
                                "value", side));
                    }
                }
            }
            case "FS_DOSSIER" -> {
                AccFsDossiers d = fsDossiers.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                if (d != null) {
                    m.put("period_key", d.periodKey == null ? m.get("period_key") : d.periodKey);
                    m.put("status", d.status == null ? "SELF_PREPARED" : d.status);
                    m.put("description", "Hồ sơ Báo cáo tài chính " + d.periodType + " kỳ " + d.periodKey);
                    for (AccFsNoteEntries n : fsNotes.list("tenantId = ?1 and dossierId = ?2 order by noteCode asc", tenantId, id)) {
                        lines.add(Map.of("label", n.title == null ? n.noteCode : n.title,
                                "code", n.noteCode, "value", n.narrativeText == null ? "-" : n.narrativeText));
                    }
                }
            }
            case "TT96_EXPLAIN" -> {
                AccDisclosureFilings f = disclosures.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                if (f != null) {
                    m.put("period_key", f.periodKey == null ? m.get("period_key") : f.periodKey);
                    m.put("status", f.status == null ? "DRAFTING" : f.status);
                    m.put("description", f.explanationText == null ? "" : f.explanationText);
                    lines.add(Map.of("label", "Biến động YoY (%)", "code", f.filingType == null ? "TT96" : f.filingType,
                            "value", f.varianceYoyPct == null ? "0%" : f.varianceYoyPct.toPlainString() + "%"));
                }
            }
            default -> lines.add(Map.of("label", docCode, "code", norm, "value", "ISSUED"));
        }
        if (lines.isEmpty()) {
            lines.add(Map.of("label", docCode, "code", norm, "value", String.valueOf(m.get("amount_formatted"))));
        }
        m.put("lines", lines);
        return m;
    }

    private static String formatPlainMoney(BigDecimal v) {
        if (v == null) return "0";
        return String.format(Locale.US, "%,.0f", AccountingSupport.money(v));
    }

    public DocEmailResultDto emailDocument(String entityType, UUID entityId, DocEmailReq req) {
        String norm = AccountingSupport.requireText(entityType, "entity_type").toUpperCase(Locale.ROOT);
        if (!DOC_ENTITY_TYPES.contains(norm)) {
            throw AccountingSupport.badRequest(AccountingErrorCode.INVALID_FILTER_ENUM,
                    "Unsupported accounting document type", Map.of(AccountingResponseKey.ENTITY_TYPE, norm));
        }
        String recipient = AccountingSupport.trimToNull(req == null ? null : req.recipient());
        if (recipient == null || !EMAIL_PATTERN.matcher(recipient).matches()) {
            throw AccountingSupport.validation("recipient", "VALIDATION_INVALID_EMAIL", Map.of());
        }
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            String docCode = resolveExistingDocumentCode(tenantId, norm, entityId);
            if (docCode == null) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND,
                        Map.of(AccountingResponseKey.ENTITY_TYPE, norm, AccountingResponseKey.ID, entityId));
            }
            if (docEmailApi == null || docEmailApi.isUnsatisfied()) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND,
                        Map.of(AccountingResponseKey.ENTITY_TYPE, norm, "reason", "provider_unavailable"));
            }
            String lang = (req.language() == null || req.language().isBlank()) ? "vi" : req.language().trim();
            var sent = docEmailApi.get().send(new DocumentEmailApi.SendEmailCommand(
                    "ACC_" + norm, entityId, null, null, lang,
                    List.of(recipient), List.of(), List.of(),
                    Map.of("document_code", docCode),
                    "acc-email:" + norm + ":" + entityId + ":" + recipient + ":" + lang,
                    "ACC_TPL_" + norm));
            boolean queued = sent != null && sent.status() != null && !"FAILED".equalsIgnoreCase(sent.status());
            return new DocEmailResultDto(queued, recipient, lang);
        });
    }

    private String resolveExistingDocumentCode(UUID tenantId, String norm, UUID id) {
        return switch (norm) {
            case "VOUCHER", "CASHBOOK" -> {
                AccCashVouchers v = vouchers.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield v == null ? null : v.voucherCode;
            }
            case "PAYMENT_REQUEST" -> {
                AccPaymentRequests r = paymentRequests.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield r == null ? null : r.requestCode;
            }
            case "ADVANCE" -> {
                AccEmployeeAdvances a = advances.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield a == null ? null : a.advanceCode;
            }
            case "CLAIM" -> {
                AccExpenseClaims c = claims.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield c == null ? null : c.claimCode;
            }
            case "JOURNAL" -> {
                AccJournalEntries j = journalEntries.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield j == null ? null : j.entryCode;
            }
            case "FS_DOSSIER" -> {
                AccFsDossiers d = fsDossiers.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield d == null ? null : d.dossierCode;
            }
            case "TT96_EXPLAIN" -> {
                AccDisclosureFilings f = disclosures.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield f == null ? null : f.filingCode;
            }
            case "DEBT_CONFIRM" -> {
                AccOpenItems o = openItems.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield o == null ? null : o.sourceDocCode;
            }
            case "IPO_PROCEEDS" -> {
                AccIpoProceedItems i = ipoItems.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
                yield i == null ? null : i.itemCode;
            }
            default -> null;
        };
    }

    public AccTenantPolicies ensurePolicy(UUID tenantId, UUID actorId) {
        AccTenantPolicies p = policies.find("tenantId", tenantId).firstResult();
        if (p != null) return p;
        p = new AccTenantPolicies();
        p.id = UUID.randomUUID();
        p.tenantId = tenantId;
        p.accountingMode = "VAS_TT133";
        p.baseCurrency = "VND";
        p.cashLiquidityPolicy = "STRICT_BLOCK";
        p.bankLiquidityPolicy = "WARN_WITH_APPROVAL";
        p.maxAdvancePerEmployee = new BigDecimal("50000000.0000");
        p.advanceOverdueDaysAlert = 15;
        p.blockNewAdvanceIfOverdue = false;
        p.fourEyesCashThreshold = new BigDecimal("5000000.0000");
        p.roundingDiffTolerance = new BigDecimal("1000.0000");
        p.citRateDefault = new BigDecimal("20.00");
        p.isPublicListedCompany = false;
        p.sodRelaxedSmallTeam = false;
        p.isDemoData = false;
        p.updatedBy = actorId;
        p.updatedAt = Instant.now();
        policies.persist(p);
        return p;
    }

    private int seedDefaultCoa(UUID tenantId) {
        String[][] coa = {
            {"111", "Tiền mặt", null, "DEBIT"},
            {"1111", "Tiền Việt Nam", "111", "DEBIT"},
            {"1112", "Ngoại tệ", "111", "DEBIT"},
            {"112", "Tiền gửi ngân hàng", null, "DEBIT"},
            {"1121", "Tiền Việt Nam tại NH", "112", "DEBIT"},
            {"1122", "Ngoại tệ tại NH", "112", "DEBIT"},
            {"113", "Tiền đang chuyển", null, "DEBIT"},
            {"131", "Phải thu của khách hàng", null, "BOTH"},
            {"1331", "Thuế GTGT được khấu trừ của HH/DV", null, "DEBIT"},
            {"141", "Tạm ứng", null, "DEBIT"},
            {"152", "Nguyên liệu, vật liệu", null, "DEBIT"},
            {"154", "Chi phí SXKD dở dang", null, "DEBIT"},
            {"155", "Thành phẩm", null, "DEBIT"},
            {"156", "Hàng hóa", null, "DEBIT"},
            {"211", "TSCĐ hữu hình", null, "DEBIT"},
            {"2141", "Hao mòn TSCĐ hữu hình", null, "CREDIT"},
            {"2293", "Dự phòng phải thu khó đòi", null, "CREDIT"},
            {"242", "Chi phí trả trước", null, "DEBIT"},
            {"243", "Tài sản thuế thu nhập hoãn lại", null, "DEBIT"},
            {"331", "Phải trả cho người bán", null, "BOTH"},
            {"3331", "Thuế GTGT phải nộp", null, "CREDIT"},
            {"3334", "Thuế TNDN phải nộp", null, "CREDIT"},
            {"334", "Phải trả người lao động", null, "CREDIT"},
            {"347", "Thuế thu nhập hoãn lại phải trả", null, "CREDIT"},
            {"352", "Dự phòng phải trả", null, "CREDIT"},
            {"4111", "Vốn góp của chủ sở hữu", null, "CREDIT"},
            {"4131", "Chênh lệch tỷ giá đánh giá lại cuối kỳ", null, "BOTH"},
            {"419", "Cổ phiếu quỹ", null, "DEBIT"},
            {"4212", "Lợi nhuận sau thuế chưa phân phối năm nay", null, "BOTH"},
            {"511", "Doanh thu bán hàng và CCDV", null, "CREDIT"},
            {"515", "Doanh thu hoạt động tài chính", null, "CREDIT"},
            {"621", "Chi phí nguyên liệu, vật liệu trực tiếp", null, "DEBIT"},
            {"622", "Chi phí nhân công trực tiếp", null, "DEBIT"},
            {"6274", "Chi phí khấu hao TSCĐ sản xuất", null, "DEBIT"},
            {"632", "Giá vốn hàng bán", null, "DEBIT"},
            {"635", "Chi phí tài chính", null, "DEBIT"},
            {"641", "Chi phí bán hàng", null, "DEBIT"},
            {"642", "Chi phí quản lý doanh nghiệp", null, "DEBIT"},
            {"6424", "Chi phí khấu hao TSCĐ QLDN", null, "DEBIT"},
            {"6425", "Thuế, phí và lệ phí", null, "DEBIT"},
            {"711", "Thu nhập khác", null, "CREDIT"},
            {"811", "Chi phí khác", null, "DEBIT"},
            {"8211", "Chi phí thuế TNDN hiện hành", null, "DEBIT"},
            {"8212", "Chi phí thuế TNDN hoãn lại", null, "DEBIT"},
            {"911", "Xác định kết quả kinh doanh", null, "BOTH"}
        };
        int n = 0;
        for (String[] row : coa) {
            if (accounts.count("tenantId = ?1 and accountCode = ?2", tenantId, row[0]) == 0) {
                AccAccounts a = new AccAccounts();
                a.id = UUID.randomUUID();
                a.tenantId = tenantId;
                a.accountCode = row[0];
                a.name = row[1];
                a.parentCode = row[2];
                a.normalSide = row[3];
                a.trackPartner = Set.of("131", "331", "141").contains(row[0]);
                a.trackCurrency = Set.of("1112", "1122").contains(row[0]);
                a.trackProject = Set.of("154", "621", "622").contains(row[0]);
                a.status = "ACTIVE";
                a.isActive = true;
                a.isDemoData = false;
                a.createdAt = Instant.now();
                a.updatedAt = Instant.now();
                accounts.persist(a);
                n++;
            }
        }
        return n;
    }

    private int seedDefaultPostingRules(UUID tenantId) {
        String[][] rules = {
            {"RULE_CASH_RECEIPT", "VAS_TT133", "CASH_RECEIPT", "SALE", "1111", "131", null},
            {"RULE_BANK_RECEIPT", "VAS_TT133", "BANK_RECEIPT", "SALE", "1121", "131", null},
            {"RULE_CASH_PAYMENT", "VAS_TT133", "CASH_PAYMENT", "SUPPLIER", "331", "1111", null},
            {"RULE_BANK_PAYMENT", "VAS_TT133", "BANK_PAYMENT", "SUPPLIER", "331", "1121", null},
            {"RULE_ADVANCE_DISB", "VAS_TT133", "ADVANCE_DISB", "ADVANCE", "141", "1111", null},
            {"RULE_EXPENSE_CLAIM", "VAS_TT133", "EXPENSE_CLAIM", "EXPENSE", "642", "141", "1331"},
            {"RULE_FUND_TRANSFER_IN", "VAS_TT133", "FUND_TRANSFER", "CASH_TO_BANK", "1121", "1111", null},
            {"RULE_BANK_FEE", "VAS_TT133", "BANK_FEE", "FEE", "6425", "1121", null},
            {"RULE_BANK_INTEREST", "VAS_TT133", "BANK_INTEREST", "INTEREST", "1121", "515", null},
            {"RULE_AR_AP_OFFSET", "VAS_TT133", "AR_AP_OFFSET", "OFFSET", "331", "131", null},
            {"RULE_CRM_INVOICE", "VAS_TT133", "CRM_INVOICE_POSTED", "SALE", "131", "511", "3331"},
            {"RULE_INV_COGS", "VAS_TT133", "INV_VOUCHER_POSTED", "COGS", "632", "156", null},
            {"RULE_PUR_BILL", "VAS_TT133", "PUR_BILL_POSTED", "PURCHASE", "156", "331", "1331"},
            {"RULE_PAYROLL_LOCK", "VAS_TT133", "PAYROLL_RUN_LOCKED", "PAYROLL", "642", "334", null},
            {"RULE_DEPRECIATION", "VAS_TT133", "DEPRECIATION", "ASSET", "6424", "2141", null},
            {"RULE_FX_GAIN", "VAS_TT133", "FX_REALIZED_GAIN", "FX", "1122", "515", null},
            {"RULE_FX_LOSS", "VAS_TT133", "FX_REALIZED_LOSS", "FX", "635", "1122", null},
            {"RULE_VAT_DEDUCT", "VAS_TT133", "VAT_DEDUCTION", "TAX", "3331", "1331", null}
        };
        int n = 0;
        for (String[] r : rules) {
            if (postingRules.count("tenantId = ?1 and ruleCode = ?2", tenantId, r[0]) == 0) {
                AccPostingRules pr = new AccPostingRules();
                pr.id = UUID.randomUUID();
                pr.tenantId = tenantId;
                pr.ruleCode = r[0];
                pr.accountingMode = r[1];
                pr.eventType = r[2];
                pr.categoryCode = r[3];
                pr.debitAccount = r[4];
                pr.creditAccount = r[5];
                pr.taxAccount = r[6];
                pr.priority = 10;
                pr.status = "ACTIVE";
                pr.isActive = true;
                pr.isDemoData = false;
                postingRules.persist(pr);
                n++;
            }
        }
        return n;
    }

    private int seedDefaultCategories(UUID tenantId) {
        String[][] cats = {
            {"SALE_RECEIPT", "Thu tiền bán hàng & cung cấp dịch vụ", "IN", "01", "511"},
            {"OTHER_IN", "Thu nhập khác", "IN", "06", "711"},
            {"BANK_INTEREST", "Lãi tiền gửi ngân hàng", "IN", "27", "515"},
            {"SUPPLIER_PAY", "Chi trả nhà cung cấp hàng hóa/NVL", "OUT", "02", "331"},
            {"SALARY_PAY", "Chi lương & phụ cấp người lao động", "OUT", "03", "334"},
            {"OPERATING_EXP", "Chi phí vận hành & văn phòng", "OUT", "07", "642"},
            {"BANK_FEE", "Phí dịch vụ ngân hàng", "OUT", "07", "6425"},
            {"TAX_PAY", "Chi nộp thuế & ngân sách nhà nước", "OUT", "05", "3334"}
        };
        int n = 0;
        for (String[] c : cats) {
            if (categories.count("tenantId = ?1 and code = ?2", tenantId, c[0]) == 0) {
                AccCashflowCategories row = new AccCashflowCategories();
                row.id = UUID.randomUUID();
                row.tenantId = tenantId;
                row.code = c[0];
                row.name = c[1];
                row.direction = c[2];
                row.b03Code = c[3];
                row.defaultGlAccount = c[4];
                row.isActive = true;
                row.isDemoData = false;
                categories.persist(row);
                n++;
            }
        }
        return n;
    }

    private void seedDefaultReconRules(UUID tenantId) {
        if (reconRules.count("tenantId", tenantId) > 0) return;
        AccBankReconRules fee = new AccBankReconRules();
        fee.id = UUID.randomUUID(); fee.tenantId = tenantId; fee.ruleName = "Phí ngân hàng";
        fee.keywordPattern = "PHI"; fee.direction = "OUT"; fee.targetGlAccount = "6425";
        fee.cashflowCategoryCode = "BANK_FEE"; fee.priority = 1; fee.isActive = true; fee.isDemoData = false;
        reconRules.persist(fee);

        AccBankReconRules interest = new AccBankReconRules();
        interest.id = UUID.randomUUID(); interest.tenantId = tenantId; interest.ruleName = "Lãi tiền gửi";
        interest.keywordPattern = "LAI"; interest.direction = "IN"; interest.targetGlAccount = "515";
        interest.cashflowCategoryCode = "BANK_INTEREST"; interest.priority = 2; interest.isActive = true; interest.isDemoData = false;
        reconRules.persist(interest);
    }

    private AccCashAccounts makeDemoCash(UUID t, String code, String name, String type, String cur,
                                         String gl, String bank, String bin, String acctNo, BigDecimal bal) {
        AccCashAccounts a = new AccCashAccounts();
        a.id = UUID.randomUUID(); a.tenantId = t; a.code = code; a.name = name;
        a.accountType = type; a.currencyCode = cur; a.glAccountCode = gl;
        a.bankName = bank; a.bankBin = bin; a.bankAccountNo = acctNo;
        a.openingBalance = bal; a.physicalBalance = bal; a.committedOutflow = BigDecimal.ZERO;
        a.pendingInflow = BigDecimal.ZERO; a.isIpoProceedAccount = false; a.isActive = true;
        a.isDemoData = true; a.createdAt = Instant.now(); a.updatedAt = Instant.now();
        cashAccounts.persist(a);
        return a;
    }

    private AccCashVouchers makeDemoVoucher(UUID t, String code, String type, UUID acctId, String partner,
                                            BigDecimal amt, String desc, String status, UUID actor) {
        AccCashVouchers v = new AccCashVouchers();
        v.id = UUID.randomUUID(); v.tenantId = t; v.voucherCode = code; v.voucherType = type;
        v.cashAccountId = acctId; v.partnerName = partner; v.currencyCode = "VND";
        v.fxRate = BigDecimal.ONE; v.amount = amt; v.baseAmount = amt;
        v.voucherDate = LocalDate.now(); v.actualCashDate = "EXECUTED".equals(status) ? LocalDate.now() : null;
        v.description = desc; v.status = status; v.preparerUserId = actor;
        v.cashierUserId = "EXECUTED".equals(status) ? UUID.randomUUID() : null;
        v.reprintCount = 0; v.isDemoData = true; v.createdAt = Instant.now(); v.updatedAt = Instant.now();
        vouchers.persist(v);
        return v;
    }

    private void makeDemoBankLine(UUID t, UUID acctId, BigDecimal amt, String desc, String ref) {
        AccBankStatementLines l = new AccBankStatementLines();
        l.id = UUID.randomUUID(); l.tenantId = t; l.bankAccountId = acctId; l.sourceType = "FILE";
        l.txDate = LocalDate.now(); l.amount = amt; l.description = desc; l.bankRefNo = ref;
        l.txHash = AccountingSupport.sha256(acctId + "|" + l.txDate + "|" + amt + "|" + ref);
        l.matchStatus = "UNMATCHED"; l.isDemoData = true;
        bankLines.persist(l);
    }

    private void makeDemoOpenItem(UUID t, String type, String code, String partner, String tax,
                                  BigDecimal amt, LocalDate issue, LocalDate due) {
        AccOpenItems o = new AccOpenItems();
        o.id = UUID.randomUUID(); o.tenantId = t; o.itemType = type; o.sourceModule = "accounting";
        o.sourceDocCode = code; o.partnerName = partner; o.partnerTaxCode = tax;
        o.isRelatedParty = false; o.isIntercompany = false; o.currencyCode = "VND";
        o.fxRate = BigDecimal.ONE; o.originalAmount = amt; o.openAmount = amt;
        o.issueDate = issue; o.dueDate = due; o.status = "OPEN"; o.isDemoData = true;
        o.createdAt = Instant.now();
        openItems.persist(o);
    }

    private static AccPolicyDto toPolicyDto(AccTenantPolicies p) {
        return new AccPolicyDto(p.accountingMode, p.baseCurrency, p.cashLiquidityPolicy, p.bankLiquidityPolicy,
                p.maxAdvancePerEmployee, p.advanceOverdueDaysAlert == null ? 15 : p.advanceOverdueDaysAlert,
                Boolean.TRUE.equals(p.blockNewAdvanceIfOverdue), p.fourEyesCashThreshold,
                p.roundingDiffTolerance, p.citRateDefault, Boolean.TRUE.equals(p.isPublicListedCompany),
                Boolean.TRUE.equals(p.sodRelaxedSmallTeam), p.sodRelaxedReason, p.updatedAt);
    }
}
