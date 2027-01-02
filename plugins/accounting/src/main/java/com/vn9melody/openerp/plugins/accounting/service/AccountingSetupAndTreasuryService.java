package com.vn9melody.openerp.plugins.accounting.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.accounting.api.AccountingEnums;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingResponseKey;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.entity.*;
import com.vn9melody.openerp.plugins.accounting.repository.*;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowCommandPort;
import com.vn9melody.openerp.plugins.accounting.event.AccountingEventPublisher;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowAccountingBootstrapApi;
import com.vn9melody.openerp.plugins.workflow.api.WorkflowAccountingDefinitions;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.jboss.logging.Logger;

/** Backend services for FL01 (Setup/COA/CashAccounts/Periods/Opening), FL02 (Requests/Vouchers/Transfers/Storno) & FL03 (Advances/Claims). */
@ApplicationScoped
public class AccountingSetupAndTreasuryService {

    private static final Logger LOG = Logger.getLogger(AccountingSetupAndTreasuryService.class);

    @Inject AccountingContextSupport ctx;
    @Inject AccountingTx tx;
    @Inject AccSodGuard sod;
    @Inject AccountingAuditService audit;
    @Inject AccountingStarterPackService starter;
    @Inject AccountingEventPublisher events;
    @Inject Instance<WorkflowAccountingBootstrapApi> workflowBootstrap;
    @Inject Instance<WorkflowCommandPort> workflowCommand;
    @Inject ObjectMapper mapper;

    @Inject @PersistenceUnit("pu-accounting") EntityManager em;
    @Inject @PersistenceUnit("pu-accounting") AccAccountsRepository accounts;
    @Inject @PersistenceUnit("pu-accounting") AccCashAccountsRepository cashAccounts;
    @Inject @PersistenceUnit("pu-accounting") AccFiscalPeriodsRepository periods;
    @Inject @PersistenceUnit("pu-accounting") AccCashflowCategoriesRepository categories;
    @Inject @PersistenceUnit("pu-accounting") AccOpeningBalanceBatchesRepository openings;
    @Inject @PersistenceUnit("pu-accounting") AccPaymentRequestsRepository requests;
    @Inject @PersistenceUnit("pu-accounting") AccPaymentRequestLinesRepository requestLines;
    @Inject @PersistenceUnit("pu-accounting") AccCashVouchersRepository vouchers;
    @Inject @PersistenceUnit("pu-accounting") AccFundTransfersRepository transfers;
    @Inject @PersistenceUnit("pu-accounting") AccEmployeeAdvancesRepository advances;
    @Inject @PersistenceUnit("pu-accounting") AccExpenseClaimsRepository claims;
    @Inject @PersistenceUnit("pu-accounting") AccExpenseClaimLinesRepository claimLines;
    @Inject @PersistenceUnit("pu-accounting") AccJournalEntriesRepository journalEntries;
    @Inject @PersistenceUnit("pu-accounting") AccJournalLinesRepository journalLines;
    @Inject @PersistenceUnit("pu-accounting") AccRelatedPartiesRepository relatedParties;
    @Inject @PersistenceUnit("pu-accounting") AccVatInvoicesRepository vatInvoices;

    // --- FL01: COA ---
    public List<AccountDto> listAccounts(String q) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            List<AccAccounts> rows = (q == null || q.isBlank())
                    ? accounts.list("tenantId = ?1 order by accountCode asc", tenantId)
                    : accounts.list("tenantId = ?1 and (lower(accountCode) like ?2 or lower(name) like ?2) order by accountCode asc",
                            tenantId, "%" + q.trim().toLowerCase(Locale.ROOT) + "%");
            return rows.stream().map(this::toAccountDto).toList();
        });
    }

    public AccountDto createAccount(AccountReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String code = AccountingSupport.requireText(req.accountCode(), "account_code");
        String name = AccountingSupport.requireText(req.name(), "name");
        return tx.run(tenantId, () -> {
            if (accounts.count("tenantId = ?1 and accountCode = ?2", tenantId, code) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.CODE, code));
            }
            AccAccounts a = new AccAccounts();
            a.id = UUID.randomUUID();
            a.tenantId = tenantId;
            a.accountCode = code;
            a.name = name;
            a.parentCode = AccountingSupport.trimToNull(req.parentCode());
            a.normalSide = req.normalSide() == null ? "DEBIT" : req.normalSide().toUpperCase(Locale.ROOT);
            a.trackPartner = Boolean.TRUE.equals(req.trackPartner());
            a.trackCurrency = Boolean.TRUE.equals(req.trackCurrency());
            a.trackProject = Boolean.TRUE.equals(req.trackProject());
            a.status = "PENDING_APPROVAL";
            a.makerUserId = actorId;
            a.isActive = false;
            a.isDemoData = false;
            a.createdAt = Instant.now();
            a.updatedAt = Instant.now();
            accounts.persist(a);
            audit.logApproval(tenantId, "ACCOUNT", a.id, 1, "CREATED", actorId, ctx.primaryRole(), null, false);
            return toAccountDto(a);
        });
    }

    public AccountDto decideAccount(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccAccounts a = accounts.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (a == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            if (!"PENDING_APPROVAL".equals(a.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, a.status));
            }
            sod.requireDifferentUserStrict(actorId, a.makerUserId, "APPROVE_ACCOUNT");
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            a.checkerUserId = actorId;
            a.status = approve ? "ACTIVE" : "INACTIVE";
            a.isActive = approve;
            a.updatedAt = Instant.now();
            audit.logApproval(tenantId, "ACCOUNT", a.id, 2, a.status, actorId, ctx.primaryRole(), req.comment(), false);
            return toAccountDto(a);
        });
    }

    public List<CashflowCategoryDto> listCategories() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> categories.list("tenantId = ?1 and isActive = true order by code asc", tenantId).stream()
                .map(c -> new CashflowCategoryDto(c.code, c.name, c.direction, c.b03Code, c.defaultGlAccount)).toList());
    }

    // --- FL01: Cash / Bank Accounts ---
    public PageResult<CashAccountDto> listCashAccounts(String type, int page, int size) {
        UUID tenantId = ctx.tenantId();
        AccountingEnums.CashAccountType t = AccountingSupport.parseEnum(AccountingEnums.CashAccountType.class, type, "type");
        return tx.run(tenantId, () -> {
            String jpql = t == null ? "tenantId = ?1" : "tenantId = ?1 and accountType = ?2";
            long total = t == null ? cashAccounts.count(jpql, tenantId) : cashAccounts.count(jpql, tenantId, t.name());
            List<AccCashAccounts> rows = (t == null
                    ? cashAccounts.find(jpql + " order by code asc", tenantId)
                    : cashAccounts.find(jpql + " order by code asc", tenantId, t.name()))
                    .page(page, size).list();
            return PageResult.of(rows.stream().map(this::toCashDto).toList(), page, size, total);
        });
    }

    public CashAccountDto createCashAccount(CashAccountReq req) {
        UUID tenantId = ctx.tenantId();
        String code = AccountingSupport.requireText(req.code(), "code");
        String name = AccountingSupport.requireText(req.name(), "name");
        AccountingEnums.CashAccountType type = AccountingSupport.parseEnum(
                AccountingEnums.CashAccountType.class, req.accountType(), "account_type");
        if (type == null) type = AccountingEnums.CashAccountType.CASH;
        final AccountingEnums.CashAccountType finalType = type;
        return tx.run(tenantId, () -> {
            if (cashAccounts.count("tenantId = ?1 and code = ?2", tenantId, code) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.CODE, code));
            }
            AccCashAccounts a = new AccCashAccounts();
            a.id = UUID.randomUUID();
            a.tenantId = tenantId;
            a.code = code;
            a.name = name;
            a.accountType = finalType.name();
            a.currencyCode = req.currencyCode() == null ? "VND" : req.currencyCode().toUpperCase(Locale.ROOT);
            a.glAccountCode = req.glAccountCode() == null ? (finalType == AccountingEnums.CashAccountType.CASH ? "1111" : "1121") : req.glAccountCode();
            a.bankName = AccountingSupport.trimToNull(req.bankName());
            a.bankBin = AccountingSupport.trimToNull(req.bankBin());
            a.bankAccountNo = AccountingSupport.trimToNull(req.bankAccountNo());
            BigDecimal open = AccountingSupport.money(req.openingBalance());
            a.openingBalance = open;
            a.physicalBalance = open;
            a.committedOutflow = BigDecimal.ZERO;
            a.pendingInflow = BigDecimal.ZERO;
            a.isIpoProceedAccount = Boolean.TRUE.equals(req.isIpoProceedAccount());
            a.isActive = true;
            a.isDemoData = false;
            a.createdAt = Instant.now();
            a.updatedAt = Instant.now();
            cashAccounts.persist(a);
            return toCashDto(a);
        });
    }

    // --- FL01: Fiscal Periods ---
    public List<FiscalPeriodDto> listPeriods() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> periods.list("tenantId = ?1 order by periodKey desc", tenantId).stream()
                .map(this::toPeriodDto).toList());
    }

    public List<FiscalPeriodDto> initFiscalYear(InitYearReq req) {
        UUID tenantId = ctx.tenantId();
        int year = (req == null || req.fiscalYear() == null) ? LocalDate.now().getYear() : req.fiscalYear();
        return tx.run(tenantId, () -> {
            for (int m = 1; m <= 12; m++) {
                String pk = String.format(Locale.ROOT, "%04d-%02d", year, m);
                if (periods.count("tenantId = ?1 and periodKey = ?2", tenantId, pk) == 0) {
                    AccFiscalPeriods fp = new AccFiscalPeriods();
                    fp.id = UUID.randomUUID();
                    fp.tenantId = tenantId;
                    fp.fiscalYear = year;
                    fp.periodNo = m;
                    fp.periodKey = pk;
                    fp.startDate = LocalDate.of(year, m, 1);
                    fp.endDate = fp.startDate.withDayOfMonth(fp.startDate.lengthOfMonth());
                    fp.status = "OPEN";
                    fp.isDemoData = false;
                    fp.createdAt = Instant.now();
                    periods.persist(fp);
                }
            }
            return periods.list("tenantId = ?1 and fiscalYear = ?2 order by periodNo asc", tenantId, year)
                    .stream().map(this::toPeriodDto).toList();
        });
    }

    public FiscalPeriodDto lockPeriod(UUID id, LockPeriodReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        AccountingEnums.FiscalPeriodStatus target = AccountingSupport.parseEnum(
                AccountingEnums.FiscalPeriodStatus.class, req.targetStatus(), "target_status");
        if (target == null) target = AccountingEnums.FiscalPeriodStatus.SOFT_LOCKED;
        final AccountingEnums.FiscalPeriodStatus finalTarget = target;
        return tx.run(tenantId, () -> {
            AccFiscalPeriods fp = em.find(AccFiscalPeriods.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (fp == null || !tenantId.equals(fp.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            }
            if ("HARD_LOCKED".equals(fp.status) && finalTarget != AccountingEnums.FiscalPeriodStatus.HARD_LOCKED) {
                throw AccountingSupport.conflict(AccountingErrorCode.PERIOD_LOCKED, Map.of(AccountingResponseKey.PERIOD, fp.periodKey));
            }
            fp.status = finalTarget.name();
            fp.lockedBy = actorId;
            fp.lockedAt = Instant.now();
            audit.logApproval(tenantId, "PERIOD", fp.id, 1, "LOCK_" + finalTarget.name(), actorId, ctx.primaryRole(), null, false);
            return toPeriodDto(fp);
        });
    }

    public FiscalPeriodDto requestUnlock(UUID id, ReasonReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String reason = AccountingSupport.requireText(req == null ? null : req.reason(), "reason");
        if (reason.length() < 10) {
            throw AccountingSupport.validation("reason", "VALIDATION_MIN_LENGTH", Map.of("min", 10));
        }
        return tx.run(tenantId, () -> {
            AccFiscalPeriods fp = periods.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (fp == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            fp.unlockReason = reason;
            fp.unlockMakerUserId = actorId;
            audit.logApproval(tenantId, "PERIOD", fp.id, 1, "UNLOCK_REQUESTED", actorId, ctx.primaryRole(), reason, false);
            return toPeriodDto(fp);
        });
    }

    public FiscalPeriodDto decideUnlock(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccFiscalPeriods fp = periods.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (fp == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            if (fp.unlockMakerUserId == null || fp.unlockReason == null) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, fp.status));
            }
            sod.requireDifferentUserStrict(actorId, fp.unlockMakerUserId, "APPROVE_PERIOD_UNLOCK");
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            if (approve) {
                fp.status = "SOFT_LOCKED";
                fp.unlockCheckerUserId = actorId;
                fp.tempUnlockUntil = Instant.now().plus(24, ChronoUnit.HOURS);
            }
            fp.unlockMakerUserId = null;
            fp.unlockReason = null;
            audit.logApproval(tenantId, "PERIOD", fp.id, 2, approve ? "UNLOCK_APPROVED" : "UNLOCK_REJECTED",
                    actorId, ctx.primaryRole(), req.comment(), false);
            return toPeriodDto(fp);
        });
    }

    public void assertPeriodOpen(UUID tenantId, String periodKey) {
        AccFiscalPeriods fp = periods.find("tenantId = ?1 and periodKey = ?2", tenantId, periodKey).firstResult();
        if (fp != null && "HARD_LOCKED".equals(fp.status)) {
            throw AccountingSupport.conflict(AccountingErrorCode.PERIOD_LOCKED, Map.of(AccountingResponseKey.PERIOD, periodKey));
        }
    }

    // --- FL01: Opening Balances ---
    public OpeningBalanceDto getOpeningBalance() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            AccOpeningBalanceBatches b = openings.find("tenantId = ?1 order by createdAt desc", tenantId).firstResult();
            if (b == null) {
                return new OpeningBalanceDto(null, null, LocalDate.now().withDayOfYear(1),
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "DRAFT", List.of());
            }
            return toOpeningDto(b);
        });
    }

    public OpeningBalanceDto saveOpeningBalance(OpeningBalanceReq req) {
        UUID tenantId = ctx.tenantId();
        List<OpeningLineDto> lines = req.lines() == null ? List.of() : req.lines();
        BigDecimal debit = lines.stream().map(l -> AccountingSupport.nz(l.debit())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credit = lines.stream().map(l -> AccountingSupport.nz(l.credit())).reduce(BigDecimal.ZERO, BigDecimal::add);
        return tx.run(tenantId, () -> {
            AccOpeningBalanceBatches b = openings.find("tenantId = ?1 and status = 'DRAFT' order by createdAt desc", tenantId).firstResult();
            boolean isNew = (b == null);
            if (isNew) {
                b = new AccOpeningBalanceBatches();
                b.id = UUID.randomUUID();
                b.tenantId = tenantId;
                b.batchCode = AccountingSupport.genCode("OPB");
                b.status = "DRAFT";
                b.isDemoData = false;
                b.createdAt = Instant.now();
            }
            b.asOfDate = req.asOfDate() == null ? LocalDate.now().withDayOfYear(1) : req.asOfDate();
            b.totalDebit = AccountingSupport.money(debit);
            b.totalCredit = AccountingSupport.money(credit);
            b.linesJson = mapper.valueToTree(lines);
            if (isNew) {
                openings.persist(b);
            }
            return toOpeningDto(b);
        });
    }

    public OpeningBalanceDto postOpeningBalance() {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            if (openings.count("tenantId = ?1 and status = 'POSTED'", tenantId) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.STATUS, "POSTED"));
            }
            AccOpeningBalanceBatches b = openings.find("tenantId = ?1 and status = 'DRAFT' order by createdAt desc", tenantId).firstResult();
            if (b == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of());
            assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(b.asOfDate));
            BigDecimal diff = b.totalDebit.subtract(b.totalCredit);
            if (diff.compareTo(BigDecimal.ZERO) != 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.UNBALANCED_ENTRY,
                        Map.of(AccountingResponseKey.DIFF, diff));
            }
            AccJournalEntries je = new AccJournalEntries();
            je.id = UUID.randomUUID();
            je.tenantId = tenantId;
            je.entryCode = AccountingSupport.genCode("OPJ");
            je.entryType = "OPENING";
            je.periodKey = AccountingSupport.periodKeyOf(b.asOfDate);
            je.postingDate = b.asOfDate;
            je.currencyCode = "VND";
            je.totalDebitBase = b.totalDebit;
            je.totalCreditBase = b.totalCredit;
            je.description = "Opening balance " + b.batchCode;
            je.status = "POSTED";
            je.makerUserId = actorId;
            je.postedAt = Instant.now();
            je.isDemoData = false;
            je.createdAt = Instant.now();
            journalEntries.persist(je);
            List<OpeningLineDto> lines = b.linesJson == null ? List.of()
                    : mapper.convertValue(b.linesJson, new TypeReference<List<OpeningLineDto>>() {});
            int ln = 1;
            for (OpeningLineDto l : lines) {
                persistJl(tenantId, je.id, ln++, l.accountCode(),
                        AccountingSupport.money(l.debit()), AccountingSupport.money(l.credit()),
                        l.note() == null ? je.description : l.note(), false);
            }
            b.journalEntryId = je.id;
            b.status = "POSTED";
            b.postedBy = actorId;
            b.postedAt = Instant.now();
            return toOpeningDto(b);
        });
    }

    // --- FL02: Payment Requests ---
    public PageResult<PaymentRequestDto> listPaymentRequests(String status, String q, int page, int size) {
        UUID tenantId = ctx.tenantId();
        AccountingEnums.VoucherStatus st = AccountingSupport.parseEnum(AccountingEnums.VoucherStatus.class, status, "status");
        String kw = (q == null || q.isBlank()) ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        return tx.run(tenantId, () -> {
            long total;
            List<AccPaymentRequests> rows;
            if (st != null && kw != null) {
                String jpql = "tenantId = ?1 and status = ?2 and (lower(requestCode) like ?3 or lower(partnerName) like ?3)";
                total = requests.count(jpql, tenantId, st.name(), kw);
                rows = requests.find(jpql + " order by createdAt desc", tenantId, st.name(), kw).page(page, size).list();
            } else if (st != null) {
                String jpql = "tenantId = ?1 and status = ?2";
                total = requests.count(jpql, tenantId, st.name());
                rows = requests.find(jpql + " order by createdAt desc", tenantId, st.name()).page(page, size).list();
            } else if (kw != null) {
                String jpql = "tenantId = ?1 and (lower(requestCode) like ?2 or lower(partnerName) like ?2)";
                total = requests.count(jpql, tenantId, kw);
                rows = requests.find(jpql + " order by createdAt desc", tenantId, kw).page(page, size).list();
            } else {
                total = requests.count("tenantId = ?1", tenantId);
                rows = requests.find("tenantId = ?1 order by createdAt desc", tenantId).page(page, size).list();
            }
            return PageResult.of(rows.stream().map(this::toPayReqDto).toList(), page, size, total);
        });
    }

    public PaymentRequestDto createPaymentRequest(PaymentRequestReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        AccountingEnums.VoucherDirection dir = AccountingSupport.parseEnum(
                AccountingEnums.VoucherDirection.class, req.direction(), "direction");
        if (dir == null) dir = AccountingEnums.VoucherDirection.PAYMENT;
        List<PaymentRequestLineDto> lines = req.lines() == null ? List.of() : req.lines();
        if (lines.isEmpty()) throw AccountingSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
        BigDecimal total = lines.stream().map(l -> AccountingSupport.nz(l.amount())).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(BigDecimal.ZERO) <= 0) throw AccountingSupport.validation("amount", "VALIDATION_MIN_VALUE", Map.of("min", 1));
        final AccountingEnums.VoucherDirection finalDir = dir;
        return tx.run(tenantId, () -> {
            boolean isRpt = Boolean.TRUE.equals(req.isRelatedParty());
            if (isRpt) {
                AccRelatedParties rp = req.partnerId() != null
                        ? relatedParties.find("tenantId = ?1 and isActive = true and id = ?2", tenantId, req.partnerId()).firstResult()
                        : null;
                if (rp == null && req.partnerName() != null && !req.partnerName().isBlank()) {
                    rp = relatedParties.find("tenantId = ?1 and isActive = true and lower(name) = ?2",
                            tenantId, req.partnerName().trim().toLowerCase(Locale.ROOT)).firstResult();
                }
                BigDecimal threshold = rp == null ? BigDecimal.ZERO : AccountingSupport.nz(rp.boardApprovalThreshold);
                if (total.compareTo(threshold) >= 0 && AccountingSupport.trimToNull(req.rptResolutionNo()) == null) {
                    throw AccountingSupport.conflict(AccountingErrorCode.RPT_RESOLUTION_REQUIRED,
                            Map.of(AccountingResponseKey.AMOUNT, total, AccountingResponseKey.LIMIT, threshold));
                }
            }
            BigDecimal fx = AccountingSupport.fx(req.fxRate());
            AccPaymentRequests pr = new AccPaymentRequests();
            pr.id = UUID.randomUUID();
            pr.tenantId = tenantId;
            pr.requestCode = AccountingSupport.genCode("DN");
            pr.direction = finalDir.name();
            pr.partnerType = req.partnerType();
            pr.partnerId = req.partnerId();
            pr.partnerName = AccountingSupport.trimToNull(req.partnerName());
            pr.currencyCode = req.currencyCode() == null ? "VND" : req.currencyCode().toUpperCase(Locale.ROOT);
            pr.fxRate = fx;
            pr.totalAmount = AccountingSupport.money(total);
            pr.baseAmount = AccountingSupport.money(total.multiply(fx));
            pr.isRelatedParty = isRpt;
            pr.rptResolutionNo = AccountingSupport.trimToNull(req.rptResolutionNo());
            pr.status = "DRAFT";
            pr.reason = AccountingSupport.trimToNull(req.reason());
            pr.requesterUserId = actorId;
            pr.formId = req.formId();
            pr.formVersion = req.formVersion();
            pr.customFieldsData = req.customFieldsData();
            pr.isDemoData = false;
            pr.createdAt = Instant.now();
            pr.updatedAt = Instant.now();
            requests.persist(pr);

            int no = 1;
            for (PaymentRequestLineDto l : lines) {
                AccPaymentRequestLines line = new AccPaymentRequestLines();
                line.id = UUID.randomUUID();
                line.tenantId = tenantId;
                line.requestId = pr.id;
                line.lineNo = no++;
                line.cashflowCategoryCode = l.cashflowCategoryCode();
                line.amount = AccountingSupport.money(l.amount());
                line.allocationPct = l.allocationPct() == null ? new BigDecimal("100.00") : l.allocationPct();
                line.ipoProceedItemId = l.ipoProceedItemId();
                line.note = l.note();
                line.isDemoData = false;
                requestLines.persist(line);
            }
            audit.logApproval(tenantId, "PAYMENT_REQUEST", pr.id, 1, "CREATED", actorId, ctx.primaryRole(), pr.reason, false);
            return toPayReqDto(pr);
        });
    }

    public PaymentRequestDto submitPaymentRequest(UUID id) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccPaymentRequests pr = requests.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (pr == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            if (!"DRAFT".equals(pr.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, pr.status));
            }
            pr.status = "PENDING_APPROVAL";
            pr.updatedAt = Instant.now();
            if (workflowCommand != null && !workflowCommand.isUnsatisfied() && ctx.isModuleActive("workflow")) {
                try {
                    if (workflowBootstrap != null && !workflowBootstrap.isUnsatisfied()) {
                        workflowBootstrap.get().ensureForCurrentTenant();
                    }
                    UUID wfId = workflowCommand.get().openInstance(
                            WorkflowAccountingDefinitions.PAYMENT_REQUEST,
                            Map.of("doc_code", pr.requestCode, "amount", pr.totalAmount.toPlainString(),
                                    "partner_name", pr.partnerName == null ? "" : pr.partnerName),
                            "acc-pr:" + pr.id, actorId);
                    pr.workflowInstanceId = wfId;
                } catch (RuntimeException ex) {
                    LOG.warnf("Workflow openInstance failed for payment request %s: %s", pr.requestCode, ex.getMessage());
                }
            }
            audit.logApproval(tenantId, "PAYMENT_REQUEST", pr.id, 1, "SUBMITTED", actorId, ctx.primaryRole(), null, false);
            events.publish(tenantId, "accounting.payment_request.submitted", "PAYMENT_REQUEST", pr.id, pr.requestCode,
                    Map.of("partner_name", pr.partnerName == null ? "" : pr.partnerName,
                            "amount", pr.totalAmount.toPlainString(),
                            "currency_code", pr.currencyCode == null ? "VND" : pr.currencyCode),
                    List.of(actorId));
            return toPayReqDto(pr);
        });
    }

    public PaymentRequestDto decidePaymentRequest(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccPaymentRequests pr = requests.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (pr == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            if (!"PENDING_APPROVAL".equals(pr.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, pr.status));
            }
            sod.requireDifferentUser(actorId, pr.requesterUserId, "APPROVE_PAYMENT_REQUEST", true);
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            pr.status = approve ? "APPROVED" : "REJECTED";
            pr.approverUserId = actorId;
            pr.rejectReason = approve ? null : req.comment();
            pr.updatedAt = Instant.now();
            audit.logApproval(tenantId, "PAYMENT_REQUEST", pr.id, 2, pr.status, actorId, ctx.primaryRole(), req.comment(), false);
            if (approve) {
                events.publish(tenantId, "accounting.payment_request.approved", "PAYMENT_REQUEST", pr.id, pr.requestCode,
                        Map.of("amount", pr.totalAmount.toPlainString(),
                                "currency_code", pr.currencyCode == null ? "VND" : pr.currencyCode),
                        List.of(pr.requesterUserId == null ? actorId : pr.requesterUserId));
            }
            return toPayReqDto(pr);
        });
    }

    public PaymentRequestDto updateRptResolution(UUID id, RptResolutionReq req) {
        UUID tenantId = ctx.tenantId();
        String resNo = AccountingSupport.requireText(req.rptResolutionNo(), "rpt_resolution_no");
        return tx.run(tenantId, () -> {
            AccPaymentRequests pr = requests.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (pr == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            pr.rptResolutionNo = resNo;
            pr.isRelatedParty = true;
            pr.updatedAt = Instant.now();
            return toPayReqDto(pr);
        });
    }

    // --- FL02: Cash Vouchers 2-step (APPROVED -> Committed Outflow, EXECUTED -> Physical Balance) & Storno ---
    public PageResult<CashVoucherDto> listVouchers(String status, int page, int size) {
        UUID tenantId = ctx.tenantId();
        AccountingEnums.VoucherStatus st = AccountingSupport.parseEnum(AccountingEnums.VoucherStatus.class, status, "status");
        return tx.run(tenantId, () -> {
            long total = st == null ? vouchers.count("tenantId = ?1", tenantId)
                    : vouchers.count("tenantId = ?1 and status = ?2", tenantId, st.name());
            List<AccCashVouchers> rows = (st == null
                    ? vouchers.find("tenantId = ?1 order by createdAt desc", tenantId)
                    : vouchers.find("tenantId = ?1 and status = ?2 order by createdAt desc", tenantId, st.name()))
                    .page(page, size).list();
            return PageResult.of(rows.stream().map(this::toVoucherDto).toList(), page, size, total);
        });
    }

    public CashVoucherDto createVoucher(CashVoucherReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        AccountingEnums.CashVoucherType vt = AccountingSupport.parseEnum(
                AccountingEnums.CashVoucherType.class, req.voucherType(), "voucher_type");
        if (vt == null) vt = AccountingEnums.CashVoucherType.PAYMENT_02TT;
        if (req.cashAccountId() == null) throw AccountingSupport.validation("cash_account_id", "VALIDATION_REQUIRED", Map.of());
        BigDecimal amt = AccountingSupport.money(req.amount());
        if (amt.compareTo(BigDecimal.ZERO) <= 0) throw AccountingSupport.validation("amount", "VALIDATION_MIN_VALUE", Map.of("min", 1));
        final AccountingEnums.CashVoucherType finalVt = vt;
        return tx.run(tenantId, () -> {
            LocalDate vd = req.voucherDate() == null ? LocalDate.now() : req.voucherDate();
            assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(vd));
            AccCashAccounts acct = cashAccounts.find("tenantId = ?1 and id = ?2", tenantId, req.cashAccountId()).firstResult();
            if (acct == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, req.cashAccountId()));
            BigDecimal fx = AccountingSupport.fx(req.fxRate());
            AccCashVouchers v = new AccCashVouchers();
            v.id = UUID.randomUUID();
            v.tenantId = tenantId;
            v.voucherCode = AccountingSupport.genCode(finalVt == AccountingEnums.CashVoucherType.RECEIPT_01TT ? "PT" : "PC");
            v.voucherType = finalVt.name();
            v.requestId = req.requestId();
            v.cashAccountId = acct.id;
            v.partnerType = req.partnerType();
            v.partnerName = AccountingSupport.trimToNull(req.partnerName());
            v.currencyCode = req.currencyCode() == null ? acct.currencyCode : req.currencyCode().toUpperCase(Locale.ROOT);
            v.fxRate = fx;
            v.amount = amt;
            v.baseAmount = AccountingSupport.money(amt.multiply(fx));
            v.voucherDate = vd;
            v.description = AccountingSupport.trimToNull(req.description());
            v.status = "DRAFT";
            v.preparerUserId = actorId;
            v.formId = req.formId();
            v.formVersion = req.formVersion();
            v.customFieldsData = req.customFieldsData();
            v.reprintCount = 0;
            v.isDemoData = false;
            v.createdAt = Instant.now();
            v.updatedAt = Instant.now();
            vouchers.persist(v);
            if (req.requestId() != null) {
                AccPaymentRequests pr = requests.find("tenantId = ?1 and id = ?2", tenantId, req.requestId()).firstResult();
                if (pr != null) {
                    pr.status = "CONVERTED";
                    audit.linkDocs(tenantId, "accounting", "PAYMENT_REQUEST", pr.id, pr.requestCode,
                            "VOUCHER", v.id, v.voucherCode, "CONVERTED_TO", false);
                }
            }
            audit.logApproval(tenantId, "VOUCHER", v.id, 1, "CREATED", actorId, ctx.primaryRole(), v.description, false);
            return toVoucherDto(v);
        });
    }

    public CashVoucherDto decideVoucher(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccCashVouchers v = em.find(AccCashVouchers.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (v == null || !tenantId.equals(v.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            }
            if (!"DRAFT".equals(v.status) && !"PENDING_APPROVAL".equals(v.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, v.status));
            }
            sod.requireDifferentUser(actorId, v.preparerUserId, "APPROVE_VOUCHER", true);
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            if (approve) {
                AccCashAccounts acct = em.find(AccCashAccounts.class, v.cashAccountId, LockModeType.PESSIMISTIC_WRITE);
                boolean isOut = !"RECEIPT_01TT".equals(v.voucherType);
                if (isOut) {
                    BigDecimal avail = AccountingSupport.nz(acct.physicalBalance).subtract(AccountingSupport.nz(acct.committedOutflow));
                    AccTenantPolicies p = starter.ensurePolicy(tenantId, actorId);
                    boolean strict = "CASH".equals(acct.accountType)
                            ? "STRICT_BLOCK".equals(p.cashLiquidityPolicy)
                            : "STRICT_BLOCK".equals(p.bankLiquidityPolicy);
                    if (strict && v.amount.compareTo(avail) > 0) {
                        throw AccountingSupport.conflict(AccountingErrorCode.INSUFFICIENT_LIQUIDITY,
                                Map.of(AccountingResponseKey.AMOUNT, v.amount, AccountingResponseKey.AVAILABLE, avail));
                    }
                    acct.committedOutflow = AccountingSupport.nz(acct.committedOutflow).add(v.amount);
                } else {
                    acct.pendingInflow = AccountingSupport.nz(acct.pendingInflow).add(v.amount);
                }
                v.status = "APPROVED";
            } else {
                v.status = "REJECTED";
            }
            v.approverUserId = actorId;
            v.updatedAt = Instant.now();
            audit.logApproval(tenantId, "VOUCHER", v.id, 2, v.status, actorId, ctx.primaryRole(), req.comment(), false);
            return toVoucherDto(v);
        });
    }

    public CashVoucherDto executeVoucher(UUID id, ExecuteVoucherReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccCashVouchers v = em.find(AccCashVouchers.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (v == null || !tenantId.equals(v.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            }
            if (!"APPROVED".equals(v.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, v.status));
            }
            AccTenantPolicies p = starter.ensurePolicy(tenantId, actorId);
            if (v.baseAmount.compareTo(AccountingSupport.nz(p.fourEyesCashThreshold)) >= 0) {
                sod.requireDifferentUser(actorId, v.preparerUserId, "EXECUTE_VOUCHER", true);
            }
            LocalDate actualDate = (req == null || req.actualCashDate() == null) ? LocalDate.now() : req.actualCashDate();
            assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(actualDate));

            AccCashAccounts acct = em.find(AccCashAccounts.class, v.cashAccountId, LockModeType.PESSIMISTIC_WRITE);
            boolean isOut = !"RECEIPT_01TT".equals(v.voucherType);
            if (isOut) {
                if ("CASH".equals(acct.accountType) && "STRICT_BLOCK".equals(p.cashLiquidityPolicy)
                        && v.amount.compareTo(AccountingSupport.nz(acct.physicalBalance)) > 0) {
                    throw AccountingSupport.conflict(AccountingErrorCode.INSUFFICIENT_LIQUIDITY,
                            Map.of(AccountingResponseKey.AMOUNT, v.amount, AccountingResponseKey.AVAILABLE, acct.physicalBalance));
                }
                acct.committedOutflow = AccountingSupport.nz(acct.committedOutflow).subtract(v.amount).max(BigDecimal.ZERO);
                acct.physicalBalance = AccountingSupport.nz(acct.physicalBalance).subtract(v.amount);
            } else {
                acct.pendingInflow = AccountingSupport.nz(acct.pendingInflow).subtract(v.amount).max(BigDecimal.ZERO);
                acct.physicalBalance = AccountingSupport.nz(acct.physicalBalance).add(v.amount);
            }
            v.actualCashDate = actualDate;
            v.cashierUserId = actorId;
            if (req != null) {
                if (req.proofPhotoData() != null) v.proofPhotoData = req.proofPhotoData();
                if (req.signatureData() != null) v.signatureData = req.signatureData();
            }
            v.status = "EXECUTED";
            v.updatedAt = Instant.now();

            // Auto-post GL entry when not in CASHBOOK_ONLY mode
            if (!"CASHBOOK_ONLY".equals(p.accountingMode)) {
                AccJournalEntries je = new AccJournalEntries();
                je.id = UUID.randomUUID();
                je.tenantId = tenantId;
                je.entryCode = AccountingSupport.genCode("GLV");
                je.entryType = "AUTO";
                je.periodKey = AccountingSupport.periodKeyOf(actualDate);
                je.postingDate = actualDate;
                je.currencyCode = v.currencyCode;
                je.totalDebitBase = v.baseAmount;
                je.totalCreditBase = v.baseAmount;
                je.description = "Auto-post " + v.voucherCode;
                je.sourceModule = "accounting";
                je.sourceDocId = v.id;
                je.sourceDocCode = v.voucherCode;
                je.status = "POSTED";
                je.makerUserId = actorId;
                je.postedAt = Instant.now();
                je.isDemoData = Boolean.TRUE.equals(v.isDemoData);
                je.createdAt = Instant.now();
                journalEntries.persist(je);
                v.journalEntryId = je.id;

                String contra = isOut ? "331" : "131";
                persistJl(tenantId, je.id, 1, isOut ? contra : acct.glAccountCode, v.baseAmount, BigDecimal.ZERO, v.description, je.isDemoData);
                persistJl(tenantId, je.id, 2, isOut ? acct.glAccountCode : contra, BigDecimal.ZERO, v.baseAmount, v.description, je.isDemoData);
                audit.linkDocs(tenantId, "accounting", "VOUCHER", v.id, v.voucherCode, "JOURNAL", je.id, je.entryCode, "POSTED_TO", je.isDemoData);
            }
            audit.logApproval(tenantId, "VOUCHER", v.id, 3, "EXECUTED", actorId, ctx.primaryRole(), null, Boolean.TRUE.equals(v.isDemoData));
            events.publish(tenantId, "accounting.voucher.executed", "VOUCHER", v.id, v.voucherCode,
                    Map.of("partner_name", v.partnerName == null ? "" : v.partnerName,
                            "amount", v.amount.toPlainString(),
                            "currency_code", v.currencyCode == null ? "VND" : v.currencyCode),
                    List.of(v.preparerUserId == null ? actorId : v.preparerUserId));
            return toVoucherDto(v);
        });
    }

    public CashVoucherDto reverseVoucher(UUID id, ReasonReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String reason = AccountingSupport.requireText(req == null ? null : req.reason(), "reason");
        return tx.run(tenantId, () -> {
            AccCashVouchers orig = em.find(AccCashVouchers.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (orig == null || !tenantId.equals(orig.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            }
            sod.requireDifferentUser(actorId, orig.preparerUserId, "REVERSE_VOUCHER", true);
            if (!"EXECUTED".equals(orig.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, orig.status));
            }
            assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(LocalDate.now()));
            AccCashAccounts acct = em.find(AccCashAccounts.class, orig.cashAccountId, LockModeType.PESSIMISTIC_WRITE);
            boolean origOut = !"RECEIPT_01TT".equals(orig.voucherType);
            if (origOut) acct.physicalBalance = AccountingSupport.nz(acct.physicalBalance).add(orig.amount);
            else acct.physicalBalance = AccountingSupport.nz(acct.physicalBalance).subtract(orig.amount);

            orig.status = "REVERSED";
            orig.reversalReason = reason;
            orig.updatedAt = Instant.now();

            AccCashVouchers rev = new AccCashVouchers();
            rev.id = UUID.randomUUID();
            rev.tenantId = tenantId;
            rev.voucherCode = AccountingSupport.genCode("STR");
            rev.voucherType = "REVERSAL";
            rev.cashAccountId = orig.cashAccountId;
            rev.partnerName = orig.partnerName;
            rev.currencyCode = orig.currencyCode;
            rev.fxRate = orig.fxRate;
            rev.amount = orig.amount.negate();
            rev.baseAmount = orig.baseAmount.negate();
            rev.voucherDate = LocalDate.now();
            rev.actualCashDate = LocalDate.now();
            rev.description = "Storno " + orig.voucherCode + ": " + reason;
            rev.status = "EXECUTED";
            rev.preparerUserId = actorId;
            rev.cashierUserId = actorId;
            rev.reversedVoucherId = orig.id;
            rev.reprintCount = 0;
            rev.isDemoData = Boolean.TRUE.equals(orig.isDemoData);
            rev.createdAt = Instant.now();
            rev.updatedAt = Instant.now();
            if (orig.journalEntryId != null) {
                AccJournalEntries origJe = em.find(AccJournalEntries.class, orig.journalEntryId, LockModeType.PESSIMISTIC_WRITE);
                if (origJe != null && tenantId.equals(origJe.tenantId)) {
                    AccJournalEntries revJe = new AccJournalEntries();
                    revJe.id = UUID.randomUUID();
                    revJe.tenantId = tenantId;
                    revJe.entryCode = AccountingSupport.genCode("STJ");
                    revJe.entryType = "REVERSAL";
                    revJe.periodKey = AccountingSupport.periodKeyOf(rev.voucherDate);
                    revJe.postingDate = rev.voucherDate;
                    revJe.currencyCode = origJe.currencyCode;
                    revJe.totalDebitBase = origJe.totalCreditBase;
                    revJe.totalCreditBase = origJe.totalDebitBase;
                    revJe.description = "Storno GL " + origJe.entryCode + ": " + reason;
                    revJe.sourceModule = "accounting";
                    revJe.sourceDocId = rev.id;
                    revJe.sourceDocCode = rev.voucherCode;
                    revJe.reversedEntryId = origJe.id;
                    revJe.status = "POSTED";
                    revJe.makerUserId = actorId;
                    revJe.postedAt = Instant.now();
                    revJe.isDemoData = rev.isDemoData;
                    revJe.createdAt = Instant.now();
                    journalEntries.persist(revJe);
                    int ln = 1;
                    for (AccJournalLines ol : journalLines.list("tenantId = ?1 and entryId = ?2 order by lineNo asc", tenantId, origJe.id)) {
                        persistJl(tenantId, revJe.id, ln++, ol.accountCode,
                                AccountingSupport.nz(ol.creditBase), AccountingSupport.nz(ol.debitBase),
                                "Storno: " + (ol.memo == null ? origJe.entryCode : ol.memo), rev.isDemoData);
                    }
                    origJe.status = "REVERSED";
                    rev.journalEntryId = revJe.id;
                }
            }
            vouchers.persist(rev);

            audit.linkDocs(tenantId, "accounting", "VOUCHER", orig.id, orig.voucherCode, "VOUCHER", rev.id, rev.voucherCode, "REVERSED_BY", rev.isDemoData);
            audit.logApproval(tenantId, "VOUCHER", orig.id, 4, "REVERSED", actorId, ctx.primaryRole(), reason, rev.isDemoData);
            return toVoucherDto(rev);
        });
    }

    // --- FL02: Internal Fund Transfers ---
    public List<FundTransferDto> listTransfers() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> transfers.list("tenantId = ?1 order by createdAt desc", tenantId).stream()
                .map(t -> new FundTransferDto(t.id, t.transferCode, t.sourceAccountId, t.targetAccountId,
                        t.amount, t.currencyCode, t.transferDate, t.description, t.status, Boolean.TRUE.equals(t.isDemoData))).toList());
    }

    public FundTransferDto createTransfer(FundTransferReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req.sourceAccountId() == null || req.targetAccountId() == null || req.sourceAccountId().equals(req.targetAccountId())) {
            throw AccountingSupport.validation("target_account_id", "VALIDATION_INVALID", Map.of());
        }
        BigDecimal amt = AccountingSupport.money(req.amount());
        if (amt.compareTo(BigDecimal.ZERO) <= 0) throw AccountingSupport.validation("amount", "VALIDATION_MIN_VALUE", Map.of("min", 1));
        return tx.run(tenantId, () -> {
            LocalDate td = req.transferDate() == null ? LocalDate.now() : req.transferDate();
            assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(td));
            UUID firstId = req.sourceAccountId().compareTo(req.targetAccountId()) < 0 ? req.sourceAccountId() : req.targetAccountId();
            UUID secondId = firstId.equals(req.sourceAccountId()) ? req.targetAccountId() : req.sourceAccountId();
            AccCashAccounts a1 = em.find(AccCashAccounts.class, firstId, LockModeType.PESSIMISTIC_WRITE);
            AccCashAccounts a2 = em.find(AccCashAccounts.class, secondId, LockModeType.PESSIMISTIC_WRITE);
            AccCashAccounts src = firstId.equals(req.sourceAccountId()) ? a1 : a2;
            AccCashAccounts tgt = firstId.equals(req.targetAccountId()) ? a1 : a2;
            if (src == null || tgt == null || !tenantId.equals(src.tenantId) || !tenantId.equals(tgt.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of());
            }
            if ("CASH".equals(src.accountType) && amt.compareTo(AccountingSupport.nz(src.physicalBalance)) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.INSUFFICIENT_LIQUIDITY,
                        Map.of(AccountingResponseKey.AMOUNT, amt, AccountingResponseKey.AVAILABLE, src.physicalBalance));
            }
            src.physicalBalance = AccountingSupport.nz(src.physicalBalance).subtract(amt);
            tgt.physicalBalance = AccountingSupport.nz(tgt.physicalBalance).add(amt);
            AccFundTransfers ft = new AccFundTransfers();
            ft.id = UUID.randomUUID(); ft.tenantId = tenantId; ft.transferCode = AccountingSupport.genCode("CQ");
            ft.sourceAccountId = src.id; ft.targetAccountId = tgt.id; ft.amount = amt;
            ft.currencyCode = req.currencyCode() == null ? "VND" : req.currencyCode();
            ft.transferDate = td;
            ft.description = req.description(); ft.status = "EXECUTED"; ft.makerUserId = actorId;
            ft.isDemoData = false; ft.createdAt = Instant.now();
            transfers.persist(ft);
            return new FundTransferDto(ft.id, ft.transferCode, ft.sourceAccountId, ft.targetAccountId,
                    ft.amount, ft.currencyCode, ft.transferDate, ft.description, ft.status, false);
        });
    }

    // --- FL03: Employee Advances (141) & Expense Claims (GRID 3 branches) ---
    public PageResult<EmployeeAdvanceDto> listAdvances(int page, int size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long total = advances.count("tenantId", tenantId);
            List<AccEmployeeAdvances> rows = advances.find("tenantId = ?1 order by createdAt desc", tenantId).page(page, size).list();
            return PageResult.of(rows.stream().map(this::toAdvanceDto).toList(), page, size, total);
        });
    }

    public EmployeeAdvanceDto createAdvance(EmployeeAdvanceReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        BigDecimal amt = AccountingSupport.money(req.requestedAmount());
        if (amt.compareTo(BigDecimal.ZERO) <= 0) throw AccountingSupport.validation("requested_amount", "VALIDATION_MIN_VALUE", Map.of("min", 1));
        return tx.run(tenantId, () -> {
            AccTenantPolicies p = starter.ensurePolicy(tenantId, actorId);
            if (amt.compareTo(AccountingSupport.nz(p.maxAdvancePerEmployee)) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.ADVANCE_LIMIT_EXCEEDED,
                        Map.of(AccountingResponseKey.AMOUNT, amt, AccountingResponseKey.LIMIT, p.maxAdvancePerEmployee));
            }
            AccEmployeeAdvances a = new AccEmployeeAdvances();
            a.id = UUID.randomUUID(); a.tenantId = tenantId; a.advanceCode = AccountingSupport.genCode("TU");
            a.employeeId = req.employeeId(); a.employeeName = AccountingSupport.trimToNull(req.employeeName());
            a.requesterUserId = actorId; a.requestedAmount = amt; a.disbursedAmount = BigDecimal.ZERO;
            a.settledAmount = BigDecimal.ZERO; a.dueDate = req.dueDate() == null ? LocalDate.now().plusDays(15) : req.dueDate();
            a.reason = req.reason(); a.status = "PENDING_APPROVAL"; a.isDemoData = false;
            a.createdAt = Instant.now(); a.updatedAt = Instant.now();
            advances.persist(a);
            return toAdvanceDto(a);
        });
    }

    public EmployeeAdvanceDto decideAdvance(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccEmployeeAdvances a = advances.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (a == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            if (!"PENDING_APPROVAL".equals(a.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, a.status));
            }
            sod.requireDifferentUser(actorId, a.requesterUserId, "APPROVE_ADVANCE", true);
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            a.status = approve ? "APPROVED" : "REJECTED";
            a.approverUserId = actorId;
            a.updatedAt = Instant.now();
            return toAdvanceDto(a);
        });
    }

    public EmployeeAdvanceDto disburseAdvance(UUID id, DisburseAdvanceReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccEmployeeAdvances a = em.find(AccEmployeeAdvances.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (a == null || !tenantId.equals(a.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            }
            if (!"APPROVED".equals(a.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, a.status));
            }
            assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(LocalDate.now()));
            if (req != null && req.cashAccountId() != null) {
                AccCashAccounts acct = em.find(AccCashAccounts.class, req.cashAccountId(), LockModeType.PESSIMISTIC_WRITE);
                if (acct == null || !tenantId.equals(acct.tenantId)) {
                    throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, req.cashAccountId()));
                }
                AccTenantPolicies p = starter.ensurePolicy(tenantId, actorId);
                if ("CASH".equals(acct.accountType) && "STRICT_BLOCK".equals(p.cashLiquidityPolicy)
                        && a.requestedAmount.compareTo(AccountingSupport.nz(acct.physicalBalance)) > 0) {
                    throw AccountingSupport.conflict(AccountingErrorCode.INSUFFICIENT_LIQUIDITY,
                            Map.of(AccountingResponseKey.AMOUNT, a.requestedAmount, AccountingResponseKey.AVAILABLE, acct.physicalBalance));
                }
                acct.physicalBalance = AccountingSupport.nz(acct.physicalBalance).subtract(a.requestedAmount);
            }
            a.disbursedAmount = a.requestedAmount;
            a.status = "DISBURSED";
            a.updatedAt = Instant.now();
            return toAdvanceDto(a);
        });
    }

    public PageResult<ExpenseClaimDto> listClaims(int page, int size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long total = claims.count("tenantId", tenantId);
            List<AccExpenseClaims> rows = claims.find("tenantId = ?1 order by createdAt desc", tenantId).page(page, size).list();
            return PageResult.of(rows.stream().map(this::toClaimDto).toList(), page, size, total);
        });
    }

    public ExpenseClaimDto createClaim(ExpenseClaimReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        List<ExpenseClaimLineDto> lines = req.lines() == null ? List.of() : req.lines();
        if (lines.isEmpty()) throw AccountingSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
        return tx.run(tenantId, () -> {
            BigDecimal total = BigDecimal.ZERO;
            for (ExpenseClaimLineDto l : lines) {
                if (l.supplierTaxCode() != null && l.invoiceSeries() != null && l.invoiceNo() != null) {
                    long dup = vatInvoices.count(
                            "tenantId = ?1 and direction = 'INPUT' and partnerTaxCode = ?2 and invoiceSeries = ?3 and invoiceNumber = ?4 and adjustmentType is null",
                            tenantId, l.supplierTaxCode(), l.invoiceSeries(), l.invoiceNo());
                    if (dup > 0) throw AccountingSupport.conflict(AccountingErrorCode.DUPLICATE_VAT_INVOICE, Map.of(AccountingResponseKey.CODE, l.invoiceNo()));
                }
                total = total.add(AccountingSupport.nz(l.amountBeforeTax())).add(AccountingSupport.nz(l.vatAmount()));
            }
            BigDecimal advanceAmt = BigDecimal.ZERO;
            if (req.advanceId() != null) {
                AccEmployeeAdvances adv = advances.find("tenantId = ?1 and id = ?2", tenantId, req.advanceId()).firstResult();
                if (adv != null) advanceAmt = AccountingSupport.nz(adv.disbursedAmount).subtract(AccountingSupport.nz(adv.settledAmount));
            }
            BigDecimal diff = advanceAmt.subtract(total); // >0: refund/payroll deduct; <0: extra payment
            AccExpenseClaims c = new AccExpenseClaims();
            c.id = UUID.randomUUID(); c.tenantId = tenantId; c.claimCode = AccountingSupport.genCode("HU");
            c.employeeId = req.employeeId(); c.employeeName = req.employeeName();
            c.requesterUserId = actorId; c.advanceId = req.advanceId();
            c.totalClaimed = AccountingSupport.money(total); c.totalApproved = AccountingSupport.money(total);
            c.diffAmount = AccountingSupport.money(diff);
            c.settlementMode = diff.compareTo(BigDecimal.ZERO) > 0 ? "CASH_REFUND"
                    : (diff.compareTo(BigDecimal.ZERO) < 0 ? "EXTRA_PAYMENT" : "NONE");
            c.status = "PENDING_APPROVAL"; c.proofPhotoData = req.proofPhotoData(); c.signatureData = req.signatureData();
            c.isDemoData = false; c.createdAt = Instant.now(); c.updatedAt = Instant.now();
            claims.persist(c);
            int no = 1;
            for (ExpenseClaimLineDto l : lines) {
                AccExpenseClaimLines row = new AccExpenseClaimLines();
                row.id = UUID.randomUUID(); row.tenantId = tenantId; row.claimId = c.id; row.lineNo = no++;
                row.expenseGroupCode = l.expenseGroupCode(); row.amountBeforeTax = AccountingSupport.money(l.amountBeforeTax());
                row.vatRate = AccountingSupport.nz(l.vatRate()); row.vatAmount = AccountingSupport.money(l.vatAmount());
                row.invoiceNo = l.invoiceNo(); row.invoiceSeries = l.invoiceSeries(); row.supplierTaxCode = l.supplierTaxCode();
                row.description = l.description(); row.isDemoData = false;
                claimLines.persist(row);
            }
            return toClaimDto(c);
        });
    }

    public ExpenseClaimDto settleClaim(UUID id, SettleClaimReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccExpenseClaims c = em.find(AccExpenseClaims.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (c == null || !tenantId.equals(c.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            }
            if (!"DRAFT".equals(c.status) && !"PENDING_APPROVAL".equals(c.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, c.status));
            }
            assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(LocalDate.now()));
            sod.requireDifferentUser(actorId, c.requesterUserId, "SETTLE_EXPENSE_CLAIM", true);
            if (req != null && req.settlementMode() != null) {
                AccountingEnums.ClaimSettlementMode mode = AccountingSupport.parseEnum(
                        AccountingEnums.ClaimSettlementMode.class, req.settlementMode(), "settlement_mode");
                if (mode != null) c.settlementMode = mode.name();
            }
            if (c.advanceId != null) {
                AccEmployeeAdvances adv = em.find(AccEmployeeAdvances.class, c.advanceId, LockModeType.PESSIMISTIC_WRITE);
                if (adv != null && tenantId.equals(adv.tenantId)) {
                    BigDecimal newSettled = AccountingSupport.nz(adv.settledAmount).add(AccountingSupport.nz(c.totalClaimed))
                            .min(AccountingSupport.nz(adv.disbursedAmount));
                    adv.settledAmount = newSettled;
                    if (newSettled.compareTo(AccountingSupport.nz(adv.disbursedAmount)) >= 0) {
                        adv.status = "SETTLED";
                    }
                    adv.updatedAt = Instant.now();
                }
            }
            c.approverUserId = actorId;
            c.status = "SETTLED";
            c.updatedAt = Instant.now();
            return toClaimDto(c);
        });
    }

    private void persistJl(UUID t, UUID entryId, int no, String acct, BigDecimal dr, BigDecimal cr, String memo, boolean demo) {
        AccJournalLines l = new AccJournalLines();
        l.id = UUID.randomUUID(); l.tenantId = t; l.entryId = entryId; l.lineNo = no;
        l.accountCode = acct; l.debitForeign = dr; l.creditForeign = cr; l.fxRate = BigDecimal.ONE;
        l.debitBase = dr; l.creditBase = cr; l.isRelatedParty = false; l.isIntercompany = false;
        l.memo = memo; l.isDemoData = demo;
        journalLines.persist(l);
    }

    private AccountDto toAccountDto(AccAccounts a) {
        return new AccountDto(a.id, a.accountCode, a.name, a.parentCode, a.normalSide,
                Boolean.TRUE.equals(a.trackPartner), Boolean.TRUE.equals(a.trackCurrency),
                Boolean.TRUE.equals(a.trackProject), a.status, Boolean.TRUE.equals(a.isActive),
                Boolean.TRUE.equals(a.isDemoData));
    }

    private CashAccountDto toCashDto(AccCashAccounts a) {
        BigDecimal avail = AccountingSupport.nz(a.physicalBalance).subtract(AccountingSupport.nz(a.committedOutflow));
        String vietQr = ("BANK".equals(a.accountType) && a.bankBin != null && a.bankAccountNo != null)
                ? "VIETQR|" + a.bankBin + "|" + a.bankAccountNo : null;
        return new CashAccountDto(a.id, a.code, a.name, a.accountType, a.currencyCode, a.glAccountCode,
                a.bankName, a.bankBin, a.bankAccountNo, a.openingBalance, a.physicalBalance,
                a.committedOutflow, a.pendingInflow, avail, vietQr,
                Boolean.TRUE.equals(a.isIpoProceedAccount), Boolean.TRUE.equals(a.isActive),
                Boolean.TRUE.equals(a.isDemoData));
    }

    private FiscalPeriodDto toPeriodDto(AccFiscalPeriods p) {
        return new FiscalPeriodDto(p.id, p.fiscalYear, p.periodNo, p.periodKey,
                p.startDate, p.endDate, p.status, p.unlockReason, p.tempUnlockUntil, p.lockedAt);
    }

    private OpeningBalanceDto toOpeningDto(AccOpeningBalanceBatches b) {
        List<OpeningLineDto> lines = b.linesJson == null ? List.of()
                : mapper.convertValue(b.linesJson, new TypeReference<List<OpeningLineDto>>() {});
        return new OpeningBalanceDto(b.id, b.batchCode, b.asOfDate, b.totalDebit, b.totalCredit,
                b.totalDebit.subtract(b.totalCredit), b.status, lines);
    }

    private PaymentRequestDto toPayReqDto(AccPaymentRequests r) {
        List<PaymentRequestLineDto> lines = requestLines.list("tenantId = ?1 and requestId = ?2 order by lineNo asc", r.tenantId, r.id)
                .stream().map(l -> new PaymentRequestLineDto(l.lineNo, l.cashflowCategoryCode, l.amount,
                        l.allocationPct, l.ipoProceedItemId, l.note)).toList();
        return new PaymentRequestDto(r.id, r.requestCode, r.direction, r.partnerType, r.partnerId, r.partnerName,
                r.currencyCode, r.fxRate, r.totalAmount, r.baseAmount, Boolean.TRUE.equals(r.isRelatedParty),
                r.rptResolutionNo, r.status, r.reason, r.requesterUserId, r.approverUserId, r.workflowInstanceId, r.createdAt, lines);
    }

    private CashVoucherDto toVoucherDto(AccCashVouchers v) {
        AccCashAccounts a = cashAccounts.findById(v.cashAccountId);
        return new CashVoucherDto(v.id, v.voucherCode, v.voucherType, v.requestId, v.cashAccountId,
                a == null ? null : a.name, v.partnerName, v.currencyCode, v.fxRate, v.amount, v.baseAmount,
                v.voucherDate, v.actualCashDate, v.description, v.status, v.preparerUserId, v.cashierUserId,
                v.reversedVoucherId, v.journalEntryId,
                v.proofPhotoData != null || v.signatureData != null, Boolean.TRUE.equals(v.isDemoData), v.createdAt);
    }

    private EmployeeAdvanceDto toAdvanceDto(AccEmployeeAdvances a) {
        BigDecimal open = AccountingSupport.nz(a.disbursedAmount).subtract(AccountingSupport.nz(a.settledAmount)).max(BigDecimal.ZERO);
        long overdue = (open.compareTo(BigDecimal.ZERO) > 0 && a.dueDate != null && a.dueDate.isBefore(LocalDate.now()))
                ? ChronoUnit.DAYS.between(a.dueDate, LocalDate.now()) : 0;
        return new EmployeeAdvanceDto(a.id, a.advanceCode, a.employeeId, a.employeeName,
                a.requestedAmount, a.disbursedAmount, a.settledAmount, open, a.dueDate, overdue,
                a.reason, a.status, Boolean.TRUE.equals(a.isDemoData));
    }

    private ExpenseClaimDto toClaimDto(AccExpenseClaims c) {
        List<ExpenseClaimLineDto> lines = claimLines.list("tenantId = ?1 and claimId = ?2 order by lineNo asc", c.tenantId, c.id)
                .stream().map(l -> new ExpenseClaimLineDto(l.lineNo, l.expenseGroupCode, l.amountBeforeTax,
                        l.vatRate, l.vatAmount, l.invoiceNo, l.invoiceSeries, l.supplierTaxCode, l.description)).toList();
        return new ExpenseClaimDto(c.id, c.claimCode, c.employeeName, c.advanceId,
                c.totalClaimed, c.totalApproved, c.diffAmount, c.settlementMode, c.status, lines);
    }
}
