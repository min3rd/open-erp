package com.vn9melody.openerp.plugins.accounting.service;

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
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Backend services for FL06 (Matrix/Inbox/GL/Cost 154), FL07 (Fixed Assets/242), FL08 (VAT) & FL09 (Closing 8 Steps/Provisions/CIT/911). */
@ApplicationScoped
public class AccountingGlAssetVatClosingService {

    @Inject AccountingContextSupport ctx;
    @Inject AccountingTx tx;
    @Inject AccSodGuard sod;
    @Inject AccountingAuditService audit;
    @Inject AccountingSetupAndTreasuryService setupSvc;
    @Inject AccountingStarterPackService starter;

    @Inject @PersistenceUnit("pu-accounting") EntityManager em;
    @Inject @PersistenceUnit("pu-accounting") AccPostingRulesRepository rules;
    @Inject @PersistenceUnit("pu-accounting") AccInboxEventsRepository inbox;
    @Inject @PersistenceUnit("pu-accounting") AccJournalEntriesRepository journals;
    @Inject @PersistenceUnit("pu-accounting") AccJournalLinesRepository journalLines;
    @Inject @PersistenceUnit("pu-accounting") AccAccountsRepository accounts;
    @Inject @PersistenceUnit("pu-accounting") AccCostAllocationRunsRepository costRuns;
    @Inject @PersistenceUnit("pu-accounting") AccFixedAssetsRepository assets;
    @Inject @PersistenceUnit("pu-accounting") AccAssetEventsRepository assetEvents;
    @Inject @PersistenceUnit("pu-accounting") AccDepreciationRunsRepository deprRuns;
    @Inject @PersistenceUnit("pu-accounting") AccVatInvoicesRepository vatInvoices;
    @Inject @PersistenceUnit("pu-accounting") AccVatDeductionRunsRepository vatDeductions;
    @Inject @PersistenceUnit("pu-accounting") AccBankStatementLinesRepository bankLines;
    @Inject @PersistenceUnit("pu-accounting") AccCashVouchersRepository vouchers;
    @Inject @PersistenceUnit("pu-accounting") AccOpenItemsRepository openItems;
    @Inject @PersistenceUnit("pu-accounting") AccProvisionRunsRepository provisions;
    @Inject @PersistenceUnit("pu-accounting") AccCitTaxRunsRepository citRuns;
    @Inject @PersistenceUnit("pu-accounting") AccClosingRunsRepository closingRuns;

    // --- FL06: Auto-Posting Matrix & Inbox ---
    public List<PostingRuleDto> listPostingRules() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> rules.list("tenantId = ?1 order by ruleCode asc", tenantId).stream()
                .map(r -> new PostingRuleDto(r.id, r.ruleCode, r.accountingMode, r.eventType, r.categoryCode,
                        r.debitAccount, r.creditAccount, r.taxAccount, r.status, Boolean.TRUE.equals(r.isActive))).toList());
    }

    public PostingRuleDto updatePostingRule(UUID id, PostingRuleUpdateReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccPostingRules r = rules.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (r == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            r.debitAccount = AccountingSupport.requireText(req.debitAccount(), "debit_account");
            r.creditAccount = AccountingSupport.requireText(req.creditAccount(), "credit_account");
            r.taxAccount = AccountingSupport.trimToNull(req.taxAccount());
            r.makerUserId = actorId;
            r.status = "PENDING_APPROVAL";
            return new PostingRuleDto(r.id, r.ruleCode, r.accountingMode, r.eventType, r.categoryCode,
                    r.debitAccount, r.creditAccount, r.taxAccount, r.status, Boolean.TRUE.equals(r.isActive));
        });
    }

    public PostingRuleDto decidePostingRule(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccPostingRules r = rules.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (r == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            if (!"PENDING_APPROVAL".equals(r.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, r.status));
            }
            sod.requireDifferentUserStrict(actorId, r.makerUserId, "APPROVE_POSTING_RULE");
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            r.checkerUserId = actorId;
            r.status = approve ? "ACTIVE" : "INACTIVE";
            r.isActive = approve;
            return new PostingRuleDto(r.id, r.ruleCode, r.accountingMode, r.eventType, r.categoryCode,
                    r.debitAccount, r.creditAccount, r.taxAccount, r.status, Boolean.TRUE.equals(r.isActive));
        });
    }

    public List<InboxEventDto> listInboxEvents() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> inbox.list("tenantId = ?1 order by processedAt desc", tenantId).stream()
                .map(e -> new InboxEventDto(e.eventId, e.eventType, e.sourceModule, e.status, e.errorCode, e.processedAt)).toList());
    }

    // --- FL06: Manual Journals, Storno, GL, Trial Balance, P&L, Cost 154 ---
    public PageResult<JournalEntryDto> listJournals(int page, int size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long total = journals.count("tenantId", tenantId);
            List<AccJournalEntries> rows = journals.find("tenantId = ?1 order by postingDate desc, createdAt desc", tenantId)
                    .page(page, size).list();
            return PageResult.of(rows.stream().map(this::toJournalDto).toList(), page, size, total);
        });
    }

    public JournalEntryDto createJournal(JournalEntryReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        List<JournalLineDto> lines = req.lines() == null ? List.of() : req.lines();
        if (lines.size() < 2) throw AccountingSupport.validation("lines", "VALIDATION_MIN_ITEMS", Map.of("min", 2));
        BigDecimal debit = lines.stream().map(l -> AccountingSupport.nz(l.debitBase())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credit = lines.stream().map(l -> AccountingSupport.nz(l.creditBase())).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (debit.compareTo(credit) != 0 || debit.compareTo(BigDecimal.ZERO) <= 0) {
            throw AccountingSupport.badRequest(AccountingErrorCode.UNBALANCED_ENTRY,
                    "Total debit must equal total credit and be positive",
                    Map.of(AccountingResponseKey.DIFF, debit.subtract(credit)));
        }
        return tx.run(tenantId, () -> {
            LocalDate pd = req.postingDate() == null ? LocalDate.now() : req.postingDate();
            String pk = AccountingSupport.periodKeyOf(pd);
            setupSvc.assertPeriodOpen(tenantId, pk);
            AccJournalEntries je = new AccJournalEntries();
            je.id = UUID.randomUUID(); je.tenantId = tenantId; je.entryCode = AccountingSupport.genCode("BT");
            je.entryType = "MANUAL"; je.periodKey = pk; je.postingDate = pd;
            je.currencyCode = req.currencyCode() == null ? "VND" : req.currencyCode();
            je.totalDebitBase = AccountingSupport.money(debit); je.totalCreditBase = AccountingSupport.money(credit);
            je.description = req.description(); je.status = "PENDING_APPROVAL";
            je.makerUserId = actorId; je.isDemoData = false; je.createdAt = Instant.now();
            journals.persist(je);
            int no = 1;
            for (JournalLineDto l : lines) {
                AccJournalLines row = new AccJournalLines();
                row.id = UUID.randomUUID(); row.tenantId = tenantId; row.entryId = je.id; row.lineNo = no++;
                row.accountCode = l.accountCode();
                row.debitForeign = AccountingSupport.money(l.debitBase());
                row.creditForeign = AccountingSupport.money(l.creditBase());
                row.fxRate = BigDecimal.ONE;
                row.debitBase = AccountingSupport.money(l.debitBase());
                row.creditBase = AccountingSupport.money(l.creditBase());
                row.cashflowB03Code = l.cashflowB03Code();
                row.businessSegmentId = l.businessSegmentId();
                row.isRelatedParty = l.isRelatedParty();
                row.isIntercompany = l.isIntercompany();
                row.memo = l.memo(); row.isDemoData = false;
                journalLines.persist(row);
            }
            audit.logApproval(tenantId, "JOURNAL", je.id, 1, "CREATED", actorId, ctx.primaryRole(), je.description, false);
            return toJournalDto(je);
        });
    }

    public JournalEntryDto decideJournal(UUID id, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccJournalEntries je = journals.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (je == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            if (!"PENDING_APPROVAL".equals(je.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, je.status));
            }
            sod.requireDifferentUser(actorId, je.makerUserId, "APPROVE_MANUAL_JOURNAL", true);
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            if (approve) {
                setupSvc.assertPeriodOpen(tenantId, je.periodKey);
                je.status = "POSTED";
                je.postedAt = Instant.now();
            } else {
                je.status = "REJECTED";
            }
            je.checkerUserId = actorId;
            audit.logApproval(tenantId, "JOURNAL", je.id, 2, je.status, actorId, ctx.primaryRole(), req.comment(), false);
            return toJournalDto(je);
        });
    }

    public JournalEntryDto reverseJournal(UUID id, ReasonReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String reason = AccountingSupport.requireText(req == null ? null : req.reason(), "reason");
        return tx.run(tenantId, () -> {
            AccJournalEntries orig = em.find(AccJournalEntries.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (orig == null || !tenantId.equals(orig.tenantId)) {
                throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            }
            sod.requireDifferentUser(actorId, orig.makerUserId, "REVERSE_JOURNAL", true);
            if (!"POSTED".equals(orig.status)) throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, orig.status));
            String pk = AccountingSupport.periodKeyOf(LocalDate.now());
            setupSvc.assertPeriodOpen(tenantId, pk);
            orig.status = "REVERSED";
            AccJournalEntries rev = new AccJournalEntries();
            rev.id = UUID.randomUUID(); rev.tenantId = tenantId; rev.entryCode = AccountingSupport.genCode("REV");
            rev.entryType = "REVERSAL"; rev.periodKey = pk; rev.postingDate = LocalDate.now();
            rev.currencyCode = orig.currencyCode; rev.totalDebitBase = orig.totalCreditBase;
            rev.totalCreditBase = orig.totalDebitBase; rev.description = "Storno " + orig.entryCode + ": " + reason;
            rev.reversedEntryId = orig.id; rev.status = "POSTED"; rev.makerUserId = actorId;
            rev.postedAt = Instant.now(); rev.isDemoData = Boolean.TRUE.equals(orig.isDemoData);
            rev.createdAt = Instant.now();
            journals.persist(rev);
            int no = 1;
            for (AccJournalLines l : journalLines.list("tenantId = ?1 and entryId = ?2 order by lineNo asc", tenantId, orig.id)) {
                AccJournalLines r = new AccJournalLines();
                r.id = UUID.randomUUID(); r.tenantId = tenantId; r.entryId = rev.id; r.lineNo = no++;
                r.accountCode = l.accountCode; r.debitForeign = l.creditForeign; r.creditForeign = l.debitForeign;
                r.fxRate = l.fxRate; r.debitBase = l.creditBase; r.creditBase = l.debitBase;
                r.isRelatedParty = l.isRelatedParty; r.isIntercompany = l.isIntercompany;
                r.memo = "Storno " + (l.memo == null ? "" : l.memo); r.isDemoData = rev.isDemoData;
                journalLines.persist(r);
            }
            audit.linkDocs(tenantId, "accounting", "JOURNAL", orig.id, orig.entryCode, "JOURNAL", rev.id, rev.entryCode, "REVERSED_BY", rev.isDemoData);
            return toJournalDto(rev);
        });
    }

    private List<AccJournalLines> postedLines(UUID tenantId, String periodKey) {
        String pk = (periodKey == null || periodKey.isBlank()) ? null : periodKey.trim();
        Set<UUID> validIds = new HashSet<>();
        for (AccJournalEntries je : journals.list("tenantId = ?1 and status in ('POSTED','REVERSED')", tenantId)) {
            if (pk == null || (je.periodKey != null && (je.periodKey.equals(pk) || je.periodKey.startsWith(pk + "-")))) {
                validIds.add(je.id);
            }
        }
        if (validIds.isEmpty()) return List.of();
        return journalLines.list("tenantId = ?1 and entryId in ?2", tenantId, validIds);
    }

    private UUID postSimpleGl(UUID tenantId, UUID actorId, String entryType, String pk,
                              String drAcct, String crAcct, BigDecimal amount, String desc, boolean demo) {
        BigDecimal amt = AccountingSupport.money(amount);
        if (amt.compareTo(BigDecimal.ZERO) <= 0) return null;
        AccJournalEntries je = new AccJournalEntries();
        je.id = UUID.randomUUID(); je.tenantId = tenantId; je.entryCode = AccountingSupport.genCode(entryType);
        je.entryType = entryType; je.periodKey = pk; je.postingDate = LocalDate.now();
        je.currencyCode = "VND"; je.totalDebitBase = amt; je.totalCreditBase = amt;
        je.description = desc; je.status = "POSTED"; je.makerUserId = actorId;
        je.postedAt = Instant.now(); je.isDemoData = demo; je.createdAt = Instant.now();
        journals.persist(je);
        AccJournalLines l1 = new AccJournalLines();
        l1.id = UUID.randomUUID(); l1.tenantId = tenantId; l1.entryId = je.id; l1.lineNo = 1;
        l1.accountCode = drAcct; l1.debitForeign = amt; l1.creditForeign = BigDecimal.ZERO; l1.fxRate = BigDecimal.ONE;
        l1.debitBase = amt; l1.creditBase = BigDecimal.ZERO; l1.isRelatedParty = false; l1.isIntercompany = false;
        l1.memo = desc; l1.isDemoData = demo; journalLines.persist(l1);
        AccJournalLines l2 = new AccJournalLines();
        l2.id = UUID.randomUUID(); l2.tenantId = tenantId; l2.entryId = je.id; l2.lineNo = 2;
        l2.accountCode = crAcct; l2.debitForeign = BigDecimal.ZERO; l2.creditForeign = amt; l2.fxRate = BigDecimal.ONE;
        l2.debitBase = BigDecimal.ZERO; l2.creditBase = amt; l2.isRelatedParty = false; l2.isIntercompany = false;
        l2.memo = desc; l2.isDemoData = demo; journalLines.persist(l2);
        return je.id;
    }

    public List<TrialBalanceRowDto> getTrialBalance(String periodKey) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            Map<String, String> names = new HashMap<>();
            accounts.list("tenantId", tenantId).forEach(a -> names.put(a.accountCode, a.name));
            Map<String, BigDecimal[]> agg = new HashMap<>();
            for (AccJournalLines l : postedLines(tenantId, periodKey)) {
                BigDecimal[] vals = agg.computeIfAbsent(l.accountCode, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
                vals[0] = vals[0].add(AccountingSupport.nz(l.debitBase));
                vals[1] = vals[1].add(AccountingSupport.nz(l.creditBase));
            }
            return agg.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(e -> {
                BigDecimal dr = e.getValue()[0];
                BigDecimal cr = e.getValue()[1];
                BigDecimal net = dr.subtract(cr);
                return new TrialBalanceRowDto(e.getKey(), names.getOrDefault(e.getKey(), e.getKey()),
                        dr, cr, net.compareTo(BigDecimal.ZERO) > 0 ? net : BigDecimal.ZERO,
                        net.compareTo(BigDecimal.ZERO) < 0 ? net.abs() : BigDecimal.ZERO);
            }).toList();
        });
    }

    public PnlReportDto getPnl(String periodKey) {
        UUID tenantId = ctx.tenantId();
        String pk = periodKey == null || periodKey.isBlank() ? AccountingSupport.periodKeyOf(LocalDate.now()) : periodKey;
        return tx.run(tenantId, () -> {
            BigDecimal rev = BigDecimal.ZERO, cogs = BigDecimal.ZERO, opex = BigDecimal.ZERO, finNet = BigDecimal.ZERO, cit = BigDecimal.ZERO;
            for (AccJournalLines l : postedLines(tenantId, pk)) {
                if (l.accountCode == null) continue;
                BigDecimal netDr = AccountingSupport.nz(l.debitBase).subtract(AccountingSupport.nz(l.creditBase));
                if (l.accountCode.startsWith("511")) rev = rev.add(netDr.negate());
                else if (l.accountCode.startsWith("632")) cogs = cogs.add(netDr);
                else if (l.accountCode.startsWith("641") || l.accountCode.startsWith("642")) opex = opex.add(netDr);
                else if (l.accountCode.startsWith("515")) finNet = finNet.add(netDr.negate());
                else if (l.accountCode.startsWith("635")) finNet = finNet.subtract(netDr);
                else if (l.accountCode.startsWith("821")) cit = cit.add(netDr);
            }
            BigDecimal gross = rev.subtract(cogs);
            BigDecimal pbt = gross.subtract(opex).add(finNet);
            return new PnlReportDto(pk, rev, cogs, gross, opex, finNet, pbt, cit, pbt.subtract(cit));
        });
    }

    public CostAllocDto postCostAllocation154(CostAllocReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String pk = AccountingSupport.requireText(req.periodKey(), "period_key");
        return tx.run(tenantId, () -> {
            setupSvc.assertPeriodOpen(tenantId, pk);
            if (costRuns.count("tenantId = ?1 and periodKey = ?2 and status = 'POSTED'", tenantId, pk) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.PERIOD, pk));
            }
            BigDecimal total627 = postedLines(tenantId, pk).stream()
                    .filter(l -> l.accountCode != null && l.accountCode.startsWith("627"))
                    .map(l -> AccountingSupport.nz(l.debitBase).subtract(AccountingSupport.nz(l.creditBase)))
                    .reduce(BigDecimal.ZERO, BigDecimal::add).max(BigDecimal.ZERO);
            UUID jeId = postSimpleGl(tenantId, actorId, "CST", pk, "154", "627", total627, "Cost allocation 154 " + pk, false);
            AccCostAllocationRuns run = new AccCostAllocationRuns();
            run.id = UUID.randomUUID(); run.tenantId = tenantId; run.periodKey = pk;
            run.allocationBasis = req.allocationBasis() == null ? "MATERIAL" : req.allocationBasis();
            run.total627Allocated = AccountingSupport.money(total627);
            run.journalEntryId = jeId;
            run.status = "POSTED"; run.createdBy = actorId; run.isDemoData = false; run.createdAt = Instant.now();
            costRuns.persist(run);
            return new CostAllocDto(run.id, run.periodKey, run.allocationBasis, run.total627Allocated, run.status, run.journalEntryId);
        });
    }

    // --- FL07: Fixed Assets, Events & Depreciation ---
    public PageResult<FixedAssetDto> listAssets(int page, int size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long total = assets.count("tenantId", tenantId);
            List<AccFixedAssets> rows = assets.find("tenantId = ?1 order by assetCode asc", tenantId).page(page, size).list();
            return PageResult.of(rows.stream().map(this::toAssetDto).toList(), page, size, total);
        });
    }

    public FixedAssetDto createAsset(FixedAssetReq req) {
        UUID tenantId = ctx.tenantId();
        String code = AccountingSupport.requireText(req.assetCode(), "asset_code");
        String name = AccountingSupport.requireText(req.name(), "name");
        BigDecimal cost = AccountingSupport.money(req.originalCost());
        int months = req.usefulLifeMonths() == null || req.usefulLifeMonths() <= 0 ? 36 : req.usefulLifeMonths();
        return tx.run(tenantId, () -> {
            if (assets.count("tenantId = ?1 and assetCode = ?2", tenantId, code) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.CODE, code));
            }
            AccFixedAssets a = new AccFixedAssets();
            a.id = UUID.randomUUID(); a.tenantId = tenantId; a.assetCode = code; a.name = name;
            a.assetType = req.assetType() == null ? "FIXED_TANGIBLE" : req.assetType();
            a.originalCost = cost; a.salvageValue = AccountingSupport.money(req.salvageValue());
            a.accumulatedDepr = BigDecimal.ZERO; a.usefulLifeMonths = months;
            a.startDate = req.startDate() == null ? LocalDate.now() : req.startDate();
            a.costAccountCode = req.costAccountCode() == null ? "6424" : req.costAccountCode();
            a.deprAccountCode = req.deprAccountCode() == null ? "2141" : req.deprAccountCode();
            a.status = "ACTIVE"; a.isDemoData = false; a.createdAt = Instant.now();
            assets.persist(a);
            return toAssetDto(a);
        });
    }

    public FixedAssetDto recordAssetEvent(UUID id, AssetEventReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccFixedAssets a = assets.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (a == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            String ev = AccountingSupport.requireText(req.eventType(), "event_type").toUpperCase();
            if ("TRANSFER".equals(ev) && req.newCostAccountCode() != null) a.costAccountCode = req.newCostAccountCode();
            if ("UPGRADE".equals(ev) && req.upgradeAmount() != null) a.originalCost = a.originalCost.add(AccountingSupport.money(req.upgradeAmount()));
            if ("DISPOSE".equals(ev)) a.status = "DISPOSED";
            AccAssetEvents row = new AccAssetEvents();
            row.id = UUID.randomUUID(); row.tenantId = tenantId; row.assetId = a.id; row.eventType = ev;
            row.effectiveDate = req.effectiveDate() == null ? LocalDate.now() : req.effectiveDate();
            row.reason = req.reason(); row.createdBy = actorId; row.isDemoData = false; row.createdAt = Instant.now();
            assetEvents.persist(row);
            return toAssetDto(a);
        });
    }

    public DepreciationRunDto postDepreciation(PeriodKeyReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String pk = AccountingSupport.requireText(req.periodKey(), "period_key");
        return tx.run(tenantId, () -> {
            setupSvc.assertPeriodOpen(tenantId, pk);
            if (deprRuns.count("tenantId = ?1 and periodKey = ?2 and status = 'POSTED'", tenantId, pk) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.DEPRECIATION_DUPLICATE, Map.of(AccountingResponseKey.PERIOD, pk));
            }
            List<AccFixedAssets> active = assets.list("tenantId = ?1 and status = 'ACTIVE'", tenantId);
            BigDecimal total = BigDecimal.ZERO;
            for (AccFixedAssets a : active) {
                BigDecimal nbv = a.originalCost.subtract(AccountingSupport.nz(a.salvageValue)).subtract(AccountingSupport.nz(a.accumulatedDepr));
                if (nbv.compareTo(BigDecimal.ZERO) <= 0) continue;
                BigDecimal depreciable = a.originalCost.subtract(AccountingSupport.nz(a.salvageValue)).max(BigDecimal.ZERO);
                BigDecimal monthly = depreciable.divide(BigDecimal.valueOf(Math.max(1, a.usefulLifeMonths)), 0, RoundingMode.HALF_UP);
                BigDecimal take = monthly.min(nbv);
                a.accumulatedDepr = AccountingSupport.nz(a.accumulatedDepr).add(take);
                if (a.accumulatedDepr.compareTo(depreciable) >= 0) {
                    a.status = "FULLY_DEPRECIATED";
                }
                total = total.add(take);
            }
            UUID jeId = postSimpleGl(tenantId, actorId, "DPR", pk, "6424", "2141", total, "Monthly depreciation " + pk, false);
            AccDepreciationRuns run = new AccDepreciationRuns();
            run.id = UUID.randomUUID(); run.tenantId = tenantId; run.periodKey = pk;
            run.assetCount = active.size(); run.totalAmount = AccountingSupport.money(total);
            run.journalEntryId = jeId;
            run.status = "POSTED"; run.createdBy = actorId; run.isDemoData = false; run.createdAt = Instant.now();
            deprRuns.persist(run);
            return new DepreciationRunDto(run.id, run.periodKey, run.assetCount, run.totalAmount, run.status, run.journalEntryId);
        });
    }

    // --- FL08: VAT Invoices & Deduction ---
    public PageResult<VatInvoiceDto> listVatInvoices(int page, int size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long total = vatInvoices.count("tenantId", tenantId);
            List<AccVatInvoices> rows = vatInvoices.find("tenantId = ?1 order by invoiceDate desc", tenantId).page(page, size).list();
            return PageResult.of(rows.stream().map(this::toVatDto).toList(), page, size, total);
        });
    }

    public VatInvoiceDto createVatInvoice(VatInvoiceReq req) {
        UUID tenantId = ctx.tenantId();
        String dir = req.direction() == null ? "INPUT" : req.direction().toUpperCase();
        String tax = AccountingSupport.requireText(req.partnerTaxCode(), "partner_tax_code");
        String ser = AccountingSupport.requireText(req.invoiceSeries(), "invoice_series");
        String num = AccountingSupport.requireText(req.invoiceNumber(), "invoice_number");
        return tx.run(tenantId, () -> {
            if ("INPUT".equals(dir) && vatInvoices.count(
                    "tenantId = ?1 and direction = 'INPUT' and partnerTaxCode = ?2 and invoiceSeries = ?3 and invoiceNumber = ?4 and adjustmentType is null",
                    tenantId, tax, ser, num) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.DUPLICATE_VAT_INVOICE,
                        Map.of(AccountingResponseKey.CODE, ser + "-" + num));
            }
            LocalDate dt = req.invoiceDate() == null ? LocalDate.now() : req.invoiceDate();
            AccVatInvoices v = new AccVatInvoices();
            v.id = UUID.randomUUID(); v.tenantId = tenantId; v.direction = dir;
            v.partnerTaxCode = tax; v.partnerName = req.partnerName();
            v.invoiceSeries = ser; v.invoiceNumber = num; v.invoiceDate = dt;
            v.taxCode = req.taxCode() == null ? "VAT10" : req.taxCode();
            v.amountBeforeTax = AccountingSupport.money(req.amountBeforeTax());
            v.vatAmount = AccountingSupport.money(req.vatAmount());
            v.periodKey = AccountingSupport.periodKeyOf(dt); v.isDemoData = false; v.createdAt = Instant.now();
            vatInvoices.persist(v);
            return toVatDto(v);
        });
    }

    public VatDeductionDto postVatDeduction(PeriodKeyReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String pk = AccountingSupport.requireText(req.periodKey(), "period_key");
        return tx.run(tenantId, () -> {
            setupSvc.assertPeriodOpen(tenantId, pk);
            if (vatDeductions.count("tenantId = ?1 and periodKey = ?2 and status = 'POSTED'", tenantId, pk) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.PERIOD, pk));
            }
            BigDecimal inVat = vatInvoices.list("tenantId = ?1 and periodKey = ?2 and direction = 'INPUT'", tenantId, pk).stream()
                    .map(v -> AccountingSupport.nz(v.vatAmount)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal outVat = vatInvoices.list("tenantId = ?1 and periodKey = ?2 and direction = 'OUTPUT'", tenantId, pk).stream()
                    .map(v -> AccountingSupport.nz(v.vatAmount)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal deducted = inVat.min(outVat);
            postSimpleGl(tenantId, actorId, "VAT", pk, "3331", "1331", deducted, "VAT deduction " + pk, false);
            AccVatDeductionRuns run = new AccVatDeductionRuns();
            run.id = UUID.randomUUID(); run.tenantId = tenantId; run.periodKey = pk;
            run.inputVat = inVat; run.outputVat = outVat; run.deductedAmount = deducted;
            run.carryForwardInput = inVat.subtract(deducted); run.payableAmount = outVat.subtract(deducted);
            run.status = "POSTED"; run.createdBy = actorId; run.isDemoData = false; run.createdAt = Instant.now();
            vatDeductions.persist(run);
            return new VatDeductionDto(run.id, run.periodKey, run.inputVat, run.outputVat, run.deductedAmount,
                    run.carryForwardInput, run.payableAmount, run.status);
        });
    }

    // --- FL09: 8-Step Closing Checklist, Provisions 229/352, CIT & Deferred Tax 243/347, 911 ---
    public ClosingChecklistDto getClosingChecklist(String periodKey) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long draftV = vouchers.count("tenantId = ?1 and status in ('DRAFT','PENDING_APPROVAL')", tenantId);
            long unmatched = bankLines.count("tenantId = ?1 and matchStatus = 'UNMATCHED'", tenantId);
            long draftJe = journals.count("tenantId = ?1 and periodKey = ?2 and status in ('DRAFT','PENDING_APPROVAL')", tenantId, periodKey);
            long deprDone = deprRuns.count("tenantId = ?1 and periodKey = ?2 and status = 'POSTED'", tenantId, periodKey);
            long vatDone = vatDeductions.count("tenantId = ?1 and periodKey = ?2 and status = 'POSTED'", tenantId, periodKey);
            long provDone = provisions.count("tenantId = ?1 and periodKey = ?2", tenantId, periodKey);
            long citDone = citRuns.count("tenantId = ?1 and periodKey = ?2 and status = 'POSTED'", tenantId, periodKey);
            long closed = closingRuns.count("tenantId = ?1 and periodKey = ?2 and status = 'CLOSED'", tenantId, periodKey);

            List<ClosingCheckItem> items = List.of(
                    new ClosingCheckItem(1, "DRAFT_VOUCHERS", draftV == 0, draftV),
                    new ClosingCheckItem(2, "BANK_UNMATCHED", unmatched == 0, unmatched),
                    new ClosingCheckItem(3, "DRAFT_JOURNALS", draftJe == 0, draftJe),
                    new ClosingCheckItem(4, "DEPRECIATION_POSTED", deprDone > 0, deprDone == 0 ? 1 : 0),
                    new ClosingCheckItem(5, "VAT_DEDUCTED", vatDone > 0, vatDone == 0 ? 1 : 0),
                    new ClosingCheckItem(6, "PROVISIONS_POSTED", provDone > 0, provDone == 0 ? 1 : 0),
                    new ClosingCheckItem(7, "CIT_TAX_POSTED", citDone > 0, citDone == 0 ? 1 : 0),
                    new ClosingCheckItem(8, "CLOSING_911_POSTED", closed > 0, closed == 0 ? 1 : 0));
            int passed = (int) items.stream().filter(ClosingCheckItem::passed).count();
            return new ClosingChecklistDto(periodKey, passed, 8, closed > 0 ? "CLOSED" : "IN_PROGRESS", items);
        });
    }

    public ProvisionDto postProvision(String periodKey, ProvisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String pType = req.provisionType() == null ? "AR_2293" : req.provisionType().toUpperCase();
        return tx.run(tenantId, () -> {
            setupSvc.assertPeriodOpen(tenantId, periodKey);
            // TT48/2019 rates for overdue AR: 6-12m 30%, 12-24m 50%, 24-36m 70%, >=36m 100%
            BigDecimal required = BigDecimal.ZERO;
            if ("AR_2293".equals(pType)) {
                for (AccOpenItems o : openItems.list("tenantId = ?1 and itemType = 'AR' and status <> 'SETTLED'", tenantId)) {
                    long months = o.dueDate == null ? 0 : ChronoUnit.MONTHS.between(o.dueDate, LocalDate.now());
                    BigDecimal rate = months >= 36 ? BigDecimal.ONE
                            : months >= 24 ? new BigDecimal("0.70")
                            : months >= 12 ? new BigDecimal("0.50")
                            : months >= 6 ? new BigDecimal("0.30") : BigDecimal.ZERO;
                    required = required.add(AccountingSupport.roundVnd(o.openAmount.multiply(rate)));
                }
            }
            postSimpleGl(tenantId, actorId, "PRV", periodKey, "6426", "2293", required, "Provision " + pType + " " + periodKey, false);
            AccProvisionRuns run = new AccProvisionRuns();
            run.id = UUID.randomUUID(); run.tenantId = tenantId; run.periodKey = periodKey;
            run.provisionType = pType; run.adjustmentAmount = required; run.status = "POSTED";
            run.createdBy = actorId; run.isDemoData = false; run.createdAt = Instant.now();
            provisions.persist(run);
            return new ProvisionDto(run.id, run.periodKey, run.provisionType, run.adjustmentAmount, run.status);
        });
    }

    public CitDto postCitTax(String periodKey, CitReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            setupSvc.assertPeriodOpen(tenantId, periodKey);
            if (citRuns.count("tenantId = ?1 and periodKey = ?2 and status = 'POSTED'", tenantId, periodKey) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.PERIOD, periodKey));
            }
            AccTenantPolicies p = starter.ensurePolicy(tenantId, actorId);
            BigDecimal rate = (req.citRate() == null ? p.citRateDefault : req.citRate())
                    .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
            BigDecimal pbt = getPnl(periodKey).profitBeforeTax();
            BigDecimal perm = AccountingSupport.nz(req.permAdj());
            BigDecimal temp = AccountingSupport.nz(req.tempDiff());
            BigDecimal taxable = pbt.add(perm).add(temp).max(BigDecimal.ZERO);
            BigDecimal curCit = AccountingSupport.roundVnd(taxable.multiply(rate));
            BigDecimal def243 = temp.compareTo(BigDecimal.ZERO) > 0 ? AccountingSupport.roundVnd(temp.multiply(rate)) : BigDecimal.ZERO;
            BigDecimal def347 = temp.compareTo(BigDecimal.ZERO) < 0 ? AccountingSupport.roundVnd(temp.abs().multiply(rate)) : BigDecimal.ZERO;

            postSimpleGl(tenantId, actorId, "CIT", periodKey, "8211", "3334", curCit, "CIT tax " + periodKey, false);
            AccCitTaxRuns run = new AccCitTaxRuns();
            run.id = UUID.randomUUID(); run.tenantId = tenantId; run.periodKey = periodKey;
            run.accountingProfit = pbt; run.permAdj = perm; run.tempDiff = temp;
            run.citRate = rate.multiply(BigDecimal.valueOf(100)); run.currentCit = curCit;
            run.deferredTaxAsset243 = def243; run.deferredTaxLiab347 = def347;
            run.status = "POSTED"; run.createdBy = actorId; run.isDemoData = false; run.createdAt = Instant.now();
            citRuns.persist(run);
            return new CitDto(run.id, run.periodKey, run.accountingProfit, run.currentCit,
                    run.deferredTaxAsset243, run.deferredTaxLiab347, run.status);
        });
    }

    public ClosingChecklistDto closePeriod911(String periodKey) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            setupSvc.assertPeriodOpen(tenantId, periodKey);
            ClosingChecklistDto check = getClosingChecklist(periodKey);
            boolean prereqsOk = check.items().stream()
                    .filter(i -> i.stepNo() < 8)
                    .allMatch(ClosingCheckItem::passed);
            if (!prereqsOk) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE,
                        Map.of(AccountingResponseKey.PERIOD, periodKey, "passed", check.passedCount()));
            }
            BigDecimal net = getPnl(periodKey).netProfit();
            if (net.compareTo(BigDecimal.ZERO) > 0) {
                postSimpleGl(tenantId, actorId, "CLS", periodKey, "911", "4212", net, "Close 911 profit " + periodKey, false);
            } else if (net.compareTo(BigDecimal.ZERO) < 0) {
                postSimpleGl(tenantId, actorId, "CLS", periodKey, "4212", "911", net.abs(), "Close 911 loss " + periodKey, false);
            }
            AccClosingRuns cr = closingRuns.find("tenantId = ?1 and periodKey = ?2", tenantId, periodKey).firstResult();
            boolean isNew = (cr == null);
            if (isNew) {
                cr = new AccClosingRuns();
                cr.id = UUID.randomUUID(); cr.tenantId = tenantId; cr.periodKey = periodKey; cr.isDemoData = false;
            }
            cr.status = "CLOSED";
            cr.passedCount = 8;
            cr.updatedBy = actorId;
            cr.updatedAt = Instant.now();
            if (isNew) {
                closingRuns.persist(cr);
            }
            return getClosingChecklist(periodKey);
        });
    }

    private JournalEntryDto toJournalDto(AccJournalEntries je) {
        List<JournalLineDto> lines = journalLines.list("tenantId = ?1 and entryId = ?2 order by lineNo asc", je.tenantId, je.id)
                .stream().map(l -> new JournalLineDto(l.lineNo, l.accountCode, l.debitBase, l.creditBase,
                        l.cashflowB03Code, l.businessSegmentId, Boolean.TRUE.equals(l.isRelatedParty),
                        Boolean.TRUE.equals(l.isIntercompany), l.memo)).toList();
        return new JournalEntryDto(je.id, je.entryCode, je.entryType, je.periodKey, je.postingDate, je.currencyCode,
                je.totalDebitBase, je.totalCreditBase, je.description, je.status, je.reversedEntryId, je.makerUserId, lines);
    }

    private FixedAssetDto toAssetDto(AccFixedAssets a) {
        BigDecimal nbv = a.originalCost.subtract(AccountingSupport.nz(a.accumulatedDepr)).max(BigDecimal.ZERO);
        BigDecimal monthly = a.originalCost.divide(BigDecimal.valueOf(a.usefulLifeMonths), 0, RoundingMode.HALF_UP);
        return new FixedAssetDto(a.id, a.assetCode, a.name, a.assetType, a.originalCost, a.salvageValue,
                a.accumulatedDepr, nbv, a.usefulLifeMonths, monthly, a.startDate,
                a.costAccountCode, a.deprAccountCode, a.status);
    }

    private VatInvoiceDto toVatDto(AccVatInvoices v) {
        return new VatInvoiceDto(v.id, v.direction, v.partnerTaxCode, v.partnerName, v.invoiceSeries,
                v.invoiceNumber, v.invoiceDate, v.taxCode, v.amountBeforeTax, v.vatAmount, v.periodKey, v.adjustmentType);
    }
}
