package com.vn9melody.openerp.plugins.accounting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.accounting.api.AccountingEnums;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingResponseKey;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.entity.*;
import com.vn9melody.openerp.plugins.accounting.repository.*;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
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

/** Backend services for FL04 (Bank Recon Split-View & FX) & FL05 (AR/AP, Aging, Offsets, Payment Runs). */
@ApplicationScoped
public class AccountingBankAndArApService {

    @Inject AccountingContextSupport ctx;
    @Inject AccountingTx tx;
    @Inject AccSodGuard sod;
    @Inject AccountingAuditService audit;
    @Inject AccountingSetupAndTreasuryService setupSvc;
    @Inject ObjectMapper mapper;

    @Inject @PersistenceUnit("pu-accounting") EntityManager em;
    @Inject @PersistenceUnit("pu-accounting") AccCashAccountsRepository cashAccounts;
    @Inject @PersistenceUnit("pu-accounting") AccBankStatementImportsRepository bankImports;
    @Inject @PersistenceUnit("pu-accounting") AccBankStatementLinesRepository bankLines;
    @Inject @PersistenceUnit("pu-accounting") AccFxRevaluationRunsRepository fxRevals;
    @Inject @PersistenceUnit("pu-accounting") AccOpenItemsRepository openItems;
    @Inject @PersistenceUnit("pu-accounting") AccArApAllocationsRepository allocations;
    @Inject @PersistenceUnit("pu-accounting") AccArApOffsetsRepository offsets;
    @Inject @PersistenceUnit("pu-accounting") AccArApOffsetLinesRepository offsetLines;
    @Inject @PersistenceUnit("pu-accounting") AccPaymentRunsRepository paymentRuns;
    @Inject @PersistenceUnit("pu-accounting") AccPaymentRunLinesRepository paymentRunLines;
    @Inject @PersistenceUnit("pu-accounting") AccCashVouchersRepository vouchers;
    @Inject @PersistenceUnit("pu-accounting") AccJournalEntriesRepository journalEntries;
    @Inject @PersistenceUnit("pu-accounting") AccJournalLinesRepository journalLines;

    // --- FL04: Bank Statement Import & Split-View ---
    public BankImportResultDto importStatements(BankImportReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        if (req.bankAccountId() == null) throw AccountingSupport.validation("bank_account_id", "VALIDATION_REQUIRED", Map.of());
        List<BankLineInput> rows = req.rows() == null ? List.of() : req.rows();
        return tx.run(tenantId, () -> {
            int inserted = 0;
            int dup = 0;
            AccBankStatementImports imp = new AccBankStatementImports();
            imp.id = UUID.randomUUID();
            imp.tenantId = tenantId;
            imp.bankAccountId = req.bankAccountId();
            imp.bankTemplateCode = req.bankTemplateCode() == null ? "GENERIC_CSV" : req.bankTemplateCode();
            imp.fileName = req.fileName() == null ? "statement.csv" : req.fileName();
            imp.totalRows = rows.size();
            imp.insertedRows = 0;
            imp.duplicateRows = 0;
            imp.importedBy = actorId;
            imp.isDemoData = false;
            imp.importedAt = Instant.now();
            bankImports.persist(imp);
            bankImports.flush();

            for (BankLineInput r : rows) {
                LocalDate dt = r.txDate() == null ? LocalDate.now() : r.txDate();
                BigDecimal amt = AccountingSupport.money(r.amount());
                String ref = r.bankRefNo() == null ? "" : r.bankRefNo().trim();
                String hash = AccountingSupport.sha256(req.bankAccountId() + "|" + dt + "|" + amt + "|" + ref);
                if (bankLines.count("tenantId = ?1 and bankAccountId = ?2 and txHash = ?3", tenantId, req.bankAccountId(), hash) > 0) {
                    dup++;
                    continue;
                }
                AccBankStatementLines line = new AccBankStatementLines();
                line.id = UUID.randomUUID();
                line.tenantId = tenantId;
                line.importId = imp.id;
                line.bankAccountId = req.bankAccountId();
                line.sourceType = "FILE";
                line.txDate = dt;
                line.amount = amt;
                line.description = r.description();
                line.bankRefNo = ref.isEmpty() ? null : ref;
                line.txHash = hash;
                line.matchStatus = "UNMATCHED";
                line.isDemoData = false;
                bankLines.persist(line);
                inserted++;
            }
            imp.insertedRows = inserted;
            imp.duplicateRows = dup;
            return new BankImportResultDto(imp.id, rows.size(), inserted, dup);
        });
    }

    public PageResult<BankLineDto> listBankLines(String status, int page, int size) {
        UUID tenantId = ctx.tenantId();
        AccountingEnums.StatementMatchStatus st = AccountingSupport.parseEnum(
                AccountingEnums.StatementMatchStatus.class, status, "status");
        return tx.run(tenantId, () -> {
            long total = st == null ? bankLines.count("tenantId = ?1", tenantId)
                    : bankLines.count("tenantId = ?1 and matchStatus = ?2", tenantId, st.name());
            List<AccBankStatementLines> rows = (st == null
                    ? bankLines.find("tenantId = ?1 order by txDate desc", tenantId)
                    : bankLines.find("tenantId = ?1 and matchStatus = ?2 order by txDate desc", tenantId, st.name()))
                    .page(page, size).list();
            return PageResult.of(rows.stream().map(this::toBankLineDto).toList(), page, size, total);
        });
    }

    public List<BankMatchCandidateDto> findCandidates(UUID lineId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            AccBankStatementLines line = bankLines.find("tenantId = ?1 and id = ?2", tenantId, lineId).firstResult();
            if (line == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, lineId));
            BigDecimal abs = line.amount.abs();
            return vouchers.list("tenantId = ?1 and status in ('APPROVED','EXECUTED')", tenantId).stream()
                    .map(v -> {
                        int score = v.amount.abs().compareTo(abs) == 0 ? 90 : 40;
                        if (line.description != null && v.voucherCode != null && line.description.contains(v.voucherCode)) {
                            score = 100;
                        }
                        return new BankMatchCandidateDto("VOUCHER", v.id, v.voucherCode, v.amount, score);
                    })
                    .sorted((a, b) -> Integer.compare(b.score(), a.score()))
                    .limit(10).toList();
        });
    }

    public BankLineDto matchLine(UUID lineId, BankMatchReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccBankStatementLines line = bankLines.find("tenantId = ?1 and id = ?2", tenantId, lineId).firstResult();
            if (line == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, lineId));
            if ("MATCHED".equals(line.matchStatus)) throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, line.matchStatus));
            line.matchStatus = "MATCHED";
            line.matchedRefs = mapper.valueToTree(req.refIds() == null ? List.of() : req.refIds());
            line.matchedBy = actorId;
            line.matchedAt = Instant.now();
            return toBankLineDto(line);
        });
    }

    public BankLineDto quickCreateRuleMatch(UUID lineId, BankQuickCreateReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccBankStatementLines line = em.find(AccBankStatementLines.class, lineId, LockModeType.PESSIMISTIC_WRITE);
            if (line == null || !tenantId.equals(line.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, lineId));
            }
            if ("MATCHED".equals(line.matchStatus)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, line.matchStatus));
            }
            setupSvc.assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(line.txDate));
            String glAcct = (req.targetGlAccount() == null || req.targetGlAccount().isBlank())
                    ? (line.amount.compareTo(BigDecimal.ZERO) < 0 ? "6425" : "515") : req.targetGlAccount();
            AccJournalEntries je = new AccJournalEntries();
            je.id = UUID.randomUUID(); je.tenantId = tenantId; je.entryCode = AccountingSupport.genCode("BNK");
            je.entryType = "AUTO"; je.periodKey = AccountingSupport.periodKeyOf(line.txDate);
            je.postingDate = line.txDate; je.currencyCode = "VND";
            BigDecimal abs = line.amount.abs();
            je.totalDebitBase = abs; je.totalCreditBase = abs;
            je.description = req.description() == null ? line.description : req.description();
            je.status = "POSTED"; je.makerUserId = actorId; je.postedAt = Instant.now();
            je.isDemoData = Boolean.TRUE.equals(line.isDemoData); je.createdAt = Instant.now();
            journalEntries.persist(je);
            boolean out = line.amount.compareTo(BigDecimal.ZERO) < 0;
            persistJl(tenantId, je.id, 1, out ? glAcct : "1121", abs, BigDecimal.ZERO, je.description, je.isDemoData);
            persistJl(tenantId, je.id, 2, out ? "1121" : glAcct, BigDecimal.ZERO, abs, je.description, je.isDemoData);
            line.matchStatus = "MATCHED";
            line.matchedRefs = mapper.valueToTree(List.of(je.id));
            line.matchedBy = actorId;
            line.matchedAt = Instant.now();
            return toBankLineDto(line);
        });
    }

    public FxRevalDto runFxRevaluation(FxRevalReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String pk = AccountingSupport.requireText(req.periodKey(), "period_key");
        BigDecimal rate = AccountingSupport.fx(req.usdRate());
        if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw AccountingSupport.validation("usd_rate", "VALIDATION_MIN_VALUE", Map.of("min", 0));
        }
        return tx.run(tenantId, () -> {
            setupSvc.assertPeriodOpen(tenantId, pk);
            if (fxRevals.count("tenantId = ?1 and periodKey = ?2 and status = 'POSTED'", tenantId, pk) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.PERIOD, pk));
            }
            BigDecimal usdBal = cashAccounts.list("tenantId = ?1 and currencyCode = 'USD'", tenantId).stream()
                    .map(a -> AccountingSupport.nz(a.physicalBalance)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal baseRate = new BigDecimal("25000.00000000");
            BigDecimal delta = usdBal.multiply(rate.subtract(baseRate));
            BigDecimal gain = delta.compareTo(BigDecimal.ZERO) > 0 ? AccountingSupport.money(delta) : BigDecimal.ZERO;
            BigDecimal loss = delta.compareTo(BigDecimal.ZERO) < 0 ? AccountingSupport.money(delta.abs()) : BigDecimal.ZERO;

            UUID jeId = null;
            BigDecimal mag = gain.compareTo(BigDecimal.ZERO) > 0 ? gain : loss;
            if (mag.compareTo(BigDecimal.ZERO) > 0) {
                AccJournalEntries je = new AccJournalEntries();
                je.id = UUID.randomUUID(); je.tenantId = tenantId; je.entryCode = AccountingSupport.genCode("FXR");
                je.entryType = "FX_REVAL"; je.periodKey = pk; je.postingDate = LocalDate.now();
                je.currencyCode = "VND"; je.totalDebitBase = mag; je.totalCreditBase = mag;
                je.description = "FX revaluation " + pk; je.status = "POSTED"; je.makerUserId = actorId;
                je.postedAt = Instant.now(); je.isDemoData = false; je.createdAt = Instant.now();
                journalEntries.persist(je);
                boolean isGain = gain.compareTo(BigDecimal.ZERO) > 0;
                persistJl(tenantId, je.id, 1, isGain ? "1122" : "4131", mag, BigDecimal.ZERO, je.description, false);
                persistJl(tenantId, je.id, 2, isGain ? "4131" : "1122", BigDecimal.ZERO, mag, je.description, false);
                jeId = je.id;
            }
            AccFxRevaluationRuns run = new AccFxRevaluationRuns();
            run.id = UUID.randomUUID(); run.tenantId = tenantId; run.periodKey = pk;
            run.ratesJson = mapper.valueToTree(Map.of("USD", rate));
            run.totalGain = gain; run.totalLoss = loss; run.journalEntryId = jeId; run.status = "POSTED";
            run.createdBy = actorId; run.isDemoData = false; run.createdAt = Instant.now();
            fxRevals.persist(run);
            return new FxRevalDto(run.id, run.periodKey, run.totalGain, run.totalLoss, run.status, run.journalEntryId);
        });
    }

    // --- FL05: AR/AP Open Items, Aging, Allocations, Offsets & Payment Runs ---
    public PageResult<OpenItemDto> listOpenItems(String type, int page, int size) {
        UUID tenantId = ctx.tenantId();
        AccountingEnums.OpenItemType t = AccountingSupport.parseEnum(AccountingEnums.OpenItemType.class, type, "type");
        return tx.run(tenantId, () -> {
            String q = t == null ? "tenantId = ?1" : "tenantId = ?1 and itemType = ?2";
            long total = t == null ? openItems.count(q, tenantId) : openItems.count(q, tenantId, t.name());
            List<AccOpenItems> rows = (t == null
                    ? openItems.find(q + " order by dueDate asc", tenantId)
                    : openItems.find(q + " order by dueDate asc", tenantId, t.name())).page(page, size).list();
            return PageResult.of(rows.stream().map(this::toOpenItemDto).toList(), page, size, total);
        });
    }

    public OpenItemDto createOpenItem(OpenItemReq req) {
        UUID tenantId = ctx.tenantId();
        AccountingEnums.OpenItemType t = AccountingSupport.parseEnum(AccountingEnums.OpenItemType.class, req.itemType(), "item_type");
        if (t == null) t = AccountingEnums.OpenItemType.AR;
        BigDecimal amt = AccountingSupport.money(req.originalAmount());
        final AccountingEnums.OpenItemType finalT = t;
        return tx.run(tenantId, () -> {
            AccOpenItems o = new AccOpenItems();
            o.id = UUID.randomUUID(); o.tenantId = tenantId; o.itemType = finalT.name();
            o.sourceModule = "accounting"; o.sourceDocCode = req.sourceDocCode() == null ? AccountingSupport.genCode("HD") : req.sourceDocCode();
            o.partnerName = AccountingSupport.requireText(req.partnerName(), "partner_name");
            o.partnerTaxCode = req.partnerTaxCode();
            o.isRelatedParty = false; o.isIntercompany = Boolean.TRUE.equals(req.isIntercompany());
            o.currencyCode = req.currencyCode() == null ? "VND" : req.currencyCode();
            o.fxRate = AccountingSupport.fx(req.fxRate());
            o.originalAmount = amt; o.openAmount = amt;
            o.issueDate = req.issueDate() == null ? LocalDate.now() : req.issueDate();
            o.dueDate = req.dueDate() == null ? LocalDate.now().plusDays(30) : req.dueDate();
            o.status = "OPEN"; o.isDemoData = false; o.createdAt = Instant.now();
            openItems.persist(o);
            return toOpenItemDto(o);
        });
    }

    public AgingSummaryDto getAging(String itemType) {
        UUID tenantId = ctx.tenantId();
        AccountingEnums.OpenItemType t = AccountingSupport.parseEnum(AccountingEnums.OpenItemType.class, itemType, "type");
        String target = t == null ? "AR" : t.name();
        return tx.run(tenantId, () -> {
            BigDecimal cur = BigDecimal.ZERO, d30 = BigDecimal.ZERO, d60 = BigDecimal.ZERO, d90 = BigDecimal.ZERO, over = BigDecimal.ZERO;
            for (AccOpenItems o : openItems.list("tenantId = ?1 and itemType = ?2 and status <> 'SETTLED'", tenantId, target)) {
                String b = bucketOf(o.dueDate);
                switch (b) {
                    case "CURRENT" -> cur = cur.add(o.openAmount);
                    case "DAYS_1_30" -> d30 = d30.add(o.openAmount);
                    case "DAYS_31_60" -> d60 = d60.add(o.openAmount);
                    case "DAYS_61_90" -> d90 = d90.add(o.openAmount);
                    default -> over = over.add(o.openAmount);
                }
            }
            BigDecimal total = cur.add(d30).add(d60).add(d90).add(over);
            return new AgingSummaryDto(target, cur, d30, d60, d90, over, total);
        });
    }

    public OpenItemDto allocate(AllocationReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        BigDecimal settled = AccountingSupport.money(req.settledAmount());
        BigDecimal discount = AccountingSupport.money(req.discountAmount());
        if (settled.compareTo(BigDecimal.ZERO) <= 0) {
            throw AccountingSupport.validation("settled_amount", "VALIDATION_MIN_VALUE", Map.of("min", 1));
        }
        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            throw AccountingSupport.validation("discount_amount", "VALIDATION_MIN_VALUE", Map.of("min", 0));
        }
        return tx.run(tenantId, () -> {
            AccOpenItems o = em.find(AccOpenItems.class, req.openItemId(), LockModeType.PESSIMISTIC_WRITE);
            if (o == null || !tenantId.equals(o.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, req.openItemId()));
            }
            BigDecimal totalApply = settled.add(discount);
            if (totalApply.compareTo(o.openAmount) > 0) {
                throw AccountingSupport.badRequest(AccountingErrorCode.ALLOC_EXCEEDS_OPEN,
                        "Allocated amount exceeds open amount", Map.of(AccountingResponseKey.AMOUNT, totalApply, AccountingResponseKey.AVAILABLE, o.openAmount));
            }
            BigDecimal fxDiff = BigDecimal.ZERO;
            if (req.fxRatePayment() != null && !"VND".equals(o.currencyCode)) {
                fxDiff = AccountingSupport.money(req.fxRatePayment().subtract(AccountingSupport.fx(o.fxRate)).multiply(settled));
            }
            AccArApAllocations al = new AccArApAllocations();
            al.id = UUID.randomUUID(); al.tenantId = tenantId; al.openItemId = o.id;
            al.voucherId = req.voucherId(); al.prepaymentItemId = req.prepaymentItemId();
            al.settledAmount = settled; al.discountAmount = discount; al.fxDiffAmount = fxDiff;
            al.allocatedBy = actorId; al.isDemoData = Boolean.TRUE.equals(o.isDemoData); al.allocatedAt = Instant.now();
            allocations.persist(al);
            o.openAmount = o.openAmount.subtract(totalApply);
            o.status = o.openAmount.compareTo(BigDecimal.ZERO) == 0 ? "SETTLED" : "PARTIAL";
            return toOpenItemDto(o);
        });
    }

    public List<OffsetDto> listOffsets() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> offsets.list("tenantId = ?1 order by createdAt desc", tenantId).stream()
                .map(o -> new OffsetDto(o.id, o.offsetCode, o.partnerName, o.totalOffsetAmount, o.offsetDate, o.status, o.journalEntryId)).toList());
    }

    public OffsetDto createOffset(OffsetReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        BigDecimal amt = AccountingSupport.money(req.amount());
        return tx.run(tenantId, () -> {
            if (req.arItemId() == null || req.apItemId() == null || req.arItemId().equals(req.apItemId())) {
                throw AccountingSupport.validation("ap_item_id", "VALIDATION_INVALID", Map.of());
            }
            AccOpenItems ar = openItems.find("tenantId = ?1 and id = ?2", tenantId, req.arItemId()).firstResult();
            AccOpenItems ap = openItems.find("tenantId = ?1 and id = ?2", tenantId, req.apItemId()).firstResult();
            if (ar == null || ap == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of());
            if (!"AR".equals(ar.itemType) || !"AP".equals(ap.itemType)) {
                throw AccountingSupport.validation("ar_item_id", "VALIDATION_INVALID", Map.of());
            }
            BigDecimal maxAllowed = ar.openAmount.min(ap.openAmount);
            if (amt.compareTo(BigDecimal.ZERO) <= 0 || amt.compareTo(maxAllowed) > 0) {
                throw AccountingSupport.badRequest(AccountingErrorCode.ALLOC_EXCEEDS_OPEN,
                        "Offset amount must be positive and <= min(AR, AP)",
                        Map.of(AccountingResponseKey.AMOUNT, amt, AccountingResponseKey.LIMIT, maxAllowed));
            }
            AccArApOffsets off = new AccArApOffsets();
            off.id = UUID.randomUUID(); off.tenantId = tenantId; off.offsetCode = AccountingSupport.genCode("BT");
            off.partnerName = req.partnerName() == null ? ar.partnerName : req.partnerName();
            off.partnerTaxCode = req.partnerTaxCode();
            off.offsetDate = req.offsetDate() == null ? LocalDate.now() : req.offsetDate();
            off.totalOffsetAmount = amt; off.fxDiffAmount = BigDecimal.ZERO;
            off.status = "PENDING_APPROVAL"; off.makerUserId = actorId; off.isDemoData = false;
            off.createdAt = Instant.now();
            offsets.persist(off);

            AccArApOffsetLines line = new AccArApOffsetLines();
            line.id = UUID.randomUUID(); line.tenantId = tenantId; line.offsetId = off.id;
            line.arItemId = ar.id; line.apItemId = ap.id; line.amount = amt; line.isDemoData = false;
            offsetLines.persist(line);
            return new OffsetDto(off.id, off.offsetCode, off.partnerName, off.totalOffsetAmount, off.offsetDate, off.status, off.journalEntryId);
        });
    }

    public OffsetDto decideOffset(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccArApOffsets off = em.find(AccArApOffsets.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (off == null || !tenantId.equals(off.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            }
            if (!"PENDING_APPROVAL".equals(off.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, off.status));
            }
            sod.requireDifferentUser(actorId, off.makerUserId, "APPROVE_AR_AP_OFFSET", true);
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            if (approve) {
                setupSvc.assertPeriodOpen(tenantId, AccountingSupport.periodKeyOf(off.offsetDate));
                BigDecimal totalOff = BigDecimal.ZERO;
                for (AccArApOffsetLines l : offsetLines.list("tenantId = ?1 and offsetId = ?2", tenantId, off.id)) {
                    UUID firstId = l.arItemId.compareTo(l.apItemId) < 0 ? l.arItemId : l.apItemId;
                    UUID secondId = firstId.equals(l.arItemId) ? l.apItemId : l.arItemId;
                    AccOpenItems o1 = em.find(AccOpenItems.class, firstId, LockModeType.PESSIMISTIC_WRITE);
                    AccOpenItems o2 = em.find(AccOpenItems.class, secondId, LockModeType.PESSIMISTIC_WRITE);
                    AccOpenItems ar = firstId.equals(l.arItemId) ? o1 : o2;
                    AccOpenItems ap = firstId.equals(l.apItemId) ? o1 : o2;
                    if (ar != null && tenantId.equals(ar.tenantId)) {
                        ar.openAmount = ar.openAmount.subtract(l.amount).max(BigDecimal.ZERO);
                        ar.status = ar.openAmount.compareTo(BigDecimal.ZERO) == 0 ? "SETTLED" : "PARTIAL";
                    }
                    if (ap != null && tenantId.equals(ap.tenantId)) {
                        ap.openAmount = ap.openAmount.subtract(l.amount).max(BigDecimal.ZERO);
                        ap.status = ap.openAmount.compareTo(BigDecimal.ZERO) == 0 ? "SETTLED" : "PARTIAL";
                    }
                    totalOff = totalOff.add(AccountingSupport.nz(l.amount));
                }
                if (totalOff.compareTo(BigDecimal.ZERO) > 0) {
                    AccJournalEntries je = new AccJournalEntries();
                    je.id = UUID.randomUUID(); je.tenantId = tenantId; je.entryCode = AccountingSupport.genCode("OFJ");
                    je.entryType = "OFFSET"; je.periodKey = AccountingSupport.periodKeyOf(off.offsetDate);
                    je.postingDate = off.offsetDate; je.currencyCode = "VND";
                    je.totalDebitBase = totalOff; je.totalCreditBase = totalOff;
                    je.description = "AR-AP offset " + off.offsetCode; je.status = "POSTED";
                    je.makerUserId = actorId; je.postedAt = Instant.now();
                    je.isDemoData = Boolean.TRUE.equals(off.isDemoData); je.createdAt = Instant.now();
                    journalEntries.persist(je);
                    persistJl(tenantId, je.id, 1, "331", totalOff, BigDecimal.ZERO, je.description, je.isDemoData);
                    persistJl(tenantId, je.id, 2, "131", BigDecimal.ZERO, totalOff, je.description, je.isDemoData);
                    off.journalEntryId = je.id;
                }
                off.status = "POSTED";
            } else {
                off.status = "REJECTED";
            }
            off.checkerUserId = actorId;
            return new OffsetDto(off.id, off.offsetCode, off.partnerName, off.totalOffsetAmount, off.offsetDate, off.status, off.journalEntryId);
        });
    }

    public List<PaymentRunDto> listPaymentRuns() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> paymentRuns.list("tenantId = ?1 order by createdAt desc", tenantId).stream()
                .map(r -> new PaymentRunDto(r.id, r.runCode, r.bankAccountId, r.scheduledDate, r.totalAmount,
                        r.bankExportTemplate, r.status, (int) paymentRunLines.count("runId", r.id))).toList());
    }

    public PaymentRunDto createPaymentRun(PaymentRunReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        List<UUID> ids = req.openItemIds() == null ? List.of() : req.openItemIds();
        if (ids.isEmpty()) throw AccountingSupport.validation("open_item_ids", "VALIDATION_REQUIRED", Map.of());
        return tx.run(tenantId, () -> {
            List<AccOpenItems> items = openItems.list("tenantId = ?1 and id in ?2", tenantId, ids);
            BigDecimal total = items.stream().map(i -> i.openAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            AccPaymentRuns run = new AccPaymentRuns();
            run.id = UUID.randomUUID(); run.tenantId = tenantId; run.runCode = AccountingSupport.genCode("PRN");
            run.bankAccountId = req.bankAccountId();
            run.scheduledDate = req.scheduledDate() == null ? LocalDate.now() : req.scheduledDate();
            run.totalAmount = AccountingSupport.money(total);
            run.bankExportTemplate = req.bankExportTemplate() == null ? "VIETCOMBANK_CSV" : req.bankExportTemplate();
            run.status = "PENDING_APPROVAL"; run.createdBy = actorId; run.isDemoData = false;
            run.createdAt = Instant.now();
            paymentRuns.persist(run);
            for (AccOpenItems item : items) {
                AccPaymentRunLines line = new AccPaymentRunLines();
                line.id = UUID.randomUUID(); line.tenantId = tenantId; line.runId = run.id;
                line.openItemId = item.id; line.supplierName = item.partnerName;
                line.payAmount = item.openAmount; line.isDemoData = false;
                paymentRunLines.persist(line);
            }
            return new PaymentRunDto(run.id, run.runCode, run.bankAccountId, run.scheduledDate,
                    run.totalAmount, run.bankExportTemplate, run.status, items.size());
        });
    }

    public BankExportDto exportPaymentRun(UUID id) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            AccPaymentRuns run = paymentRuns.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (run == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            if (!"APPROVED".equals(run.status) && !"EXPORTED".equals(run.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, run.status));
            }
            StringBuilder csv = new StringBuilder("Supplier,Amount,Reference\n");
            for (AccPaymentRunLines l : paymentRunLines.list("tenantId = ?1 and runId = ?2", tenantId, id)) {
                csv.append(csvSafe(l.supplierName))
                        .append(",").append(l.payAmount.toPlainString())
                        .append(",").append(csvSafe(run.runCode)).append("\n");
            }
            run.status = "EXPORTED";
            return new BankExportDto(run.runCode, run.bankExportTemplate, csv.toString(), run.totalAmount);
        });
    }

    private static String csvSafe(String raw) {
        String s = raw == null ? "" : raw;
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private void persistJl(UUID t, UUID entryId, int no, String acct, BigDecimal dr, BigDecimal cr, String memo, boolean demo) {
        AccJournalLines l = new AccJournalLines();
        l.id = UUID.randomUUID(); l.tenantId = t; l.entryId = entryId; l.lineNo = no;
        l.accountCode = acct; l.debitForeign = dr; l.creditForeign = cr; l.fxRate = BigDecimal.ONE;
        l.debitBase = dr; l.creditBase = cr; l.isRelatedParty = false; l.isIntercompany = false;
        l.memo = memo; l.isDemoData = demo;
        journalLines.persist(l);
    }

    private static String bucketOf(LocalDate due) {
        if (due == null) return "CURRENT";
        long days = ChronoUnit.DAYS.between(due, LocalDate.now());
        if (days <= 0) return "CURRENT";
        if (days <= 30) return "DAYS_1_30";
        if (days <= 60) return "DAYS_31_60";
        if (days <= 90) return "DAYS_61_90";
        return "OVER_90";
    }

    private BankLineDto toBankLineDto(AccBankStatementLines l) {
        return new BankLineDto(l.id, l.bankAccountId, l.sourceType, l.txDate, l.amount, l.description, l.bankRefNo, l.matchStatus);
    }

    private OpenItemDto toOpenItemDto(AccOpenItems o) {
        return new OpenItemDto(o.id, o.itemType, o.sourceModule, o.sourceDocCode, o.partnerName, o.partnerTaxCode,
                Boolean.TRUE.equals(o.isRelatedParty), Boolean.TRUE.equals(o.isIntercompany),
                o.currencyCode, o.fxRate, o.originalAmount, o.openAmount, o.issueDate, o.dueDate,
                bucketOf(o.dueDate), o.status);
    }
}
