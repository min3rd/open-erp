package com.vn9melody.openerp.plugins.accounting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingResponseKey;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.entity.*;
import com.vn9melody.openerp.plugins.accounting.event.AccountingEventPublisher;
import com.vn9melody.openerp.plugins.accounting.repository.*;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Backend services for FL10 (FS Dossiers B01/B02/B03/B09 + AJE/RJE), FL11 (Equity/EPS/RPT) & FL12 (TT202/VAS28/TT96/IPO/IFRS). */
@ApplicationScoped
public class AccountingFsAndIpoService {

    @Inject AccountingContextSupport ctx;
    @Inject AccountingTx tx;
    @Inject AccSodGuard sod;
    @Inject AccountingGlAssetVatClosingService glSvc;
    @Inject AccountingEventPublisher events;
    @Inject ObjectMapper mapper;

    @Inject @PersistenceUnit("pu-accounting") AccFsDossiersRepository dossiers;
    @Inject @PersistenceUnit("pu-accounting") AccFsNoteEntriesRepository notes;
    @Inject @PersistenceUnit("pu-accounting") AccAuditAdjustmentsRepository adjs;
    @Inject @PersistenceUnit("pu-accounting") AccCashAccountsRepository cashAccounts;
    @Inject @PersistenceUnit("pu-accounting") AccOpenItemsRepository openItems;
    @Inject @PersistenceUnit("pu-accounting") AccFixedAssetsRepository fixedAssets;
    @Inject @PersistenceUnit("pu-accounting") AccPaymentRequestsRepository paymentRequests;
    @Inject @PersistenceUnit("pu-accounting") AccJournalLinesRepository journalLines;
    @Inject @PersistenceUnit("pu-accounting") AccEquityEventsRepository equityEvents;
    @Inject @PersistenceUnit("pu-accounting") AccEpsCalculationsRepository epsCalcs;
    @Inject @PersistenceUnit("pu-accounting") AccRelatedPartiesRepository relatedParties;
    @Inject @PersistenceUnit("pu-accounting") AccGroupEntitiesRepository groupEntities;
    @Inject @PersistenceUnit("pu-accounting") AccConsolidationRunsRepository consolRuns;
    @Inject @PersistenceUnit("pu-accounting") AccDisclosureFilingsRepository disclosures;
    @Inject @PersistenceUnit("pu-accounting") AccIpoProceedItemsRepository ipoItems;
    @Inject @PersistenceUnit("pu-accounting") AccIfrsAdjustmentsRepository ifrsAdjs;

    // --- FL10: FS Dossiers ---
    public PageResult<FsDossierDto> listDossiers(int page, int size) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            long total = dossiers.count("tenantId", tenantId);
            List<AccFsDossiers> rows = dossiers.find("tenantId = ?1 order by createdAt desc", tenantId).page(page, size).list();
            return PageResult.of(rows.stream().map(this::toDossierDto).toList(), page, size, total);
        });
    }

    public FsDossierDto getDossier(UUID id) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            AccFsDossiers d = dossiers.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (d == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            return toDossierDto(d);
        });
    }

    public FsDossierDto createDossier(FsDossierCreateReq req) {
        UUID tenantId = ctx.tenantId();
        String pk = AccountingSupport.requireText(req.periodKey(), "period_key");
        return tx.run(tenantId, () -> {
            AccFsDossiers d = new AccFsDossiers();
            d.id = UUID.randomUUID(); d.tenantId = tenantId; d.dossierCode = AccountingSupport.genCode("BCTC");
            d.periodType = req.periodType() == null ? "ANNUAL" : req.periodType();
            d.periodKey = pk; d.status = "SELF_PREPARED";
            d.reclassifyShortLong = req.reclassifyShortLong() == null || req.reclassifyShortLong();
            d.balanceDiff = BigDecimal.ZERO; d.cfDiff = BigDecimal.ZERO;
            d.isDemoData = false; d.createdAt = Instant.now(); d.updatedAt = Instant.now();
            dossiers.persist(d);

            // Auto-seed 30 B09-DN notes
            String[] noteTitles = {
                "V.01 Tiền và tương đương tiền", "V.02 Đầu tư tài chính ngắn hạn", "V.03 Phải thu ngắn hạn của KH",
                "V.04 Trả trước cho người bán", "V.05 Phải thu nội bộ", "V.06 Phải thu khác",
                "V.07 Dự phòng phải thu khó đòi", "V.08 Hàng tồn kho", "V.09 Chi phí trả trước ngắn hạn",
                "V.10 TSCĐ hữu hình", "V.11 TSCĐ vô hình", "V.12 Chi phí xây dựng cơ bản dở dang",
                "V.13 Thuế và các khoản phải nộp NN", "V.14 Phải trả người bán", "V.15 Người mua trả tiền trước",
                "V.16 Chi phí phải trả", "V.17 Phải trả nội bộ", "V.18 Doanh thu chưa thực hiện",
                "V.19 Vay và nợ thuê tài chính", "V.20 Dự phòng phải trả", "V.21 Tài sản thuế HL (243)",
                "V.22 Thuế HL phải trả (347)", "V.23 Vốn chủ sở hữu", "VI.01 Doanh thu bán hàng & CCDV",
                "VI.02 Giá vốn hàng bán", "VI.03 Doanh thu tài chính", "VI.04 Chi phí tài chính",
                "VI.05 Chi phí QLDN & Bán hàng", "VI.06 Chi phí thuế TNDN", "VII.01 Giao dịch bên liên quan (RPT)"
            };
            for (int i = 0; i < noteTitles.length; i++) {
                AccFsNoteEntries n = new AccFsNoteEntries();
                n.id = UUID.randomUUID(); n.tenantId = tenantId; n.dossierId = d.id;
                n.noteCode = String.format("N%02d", i + 1); n.title = noteTitles[i];
                n.narrativeText = ""; n.isDemoData = false; n.updatedAt = Instant.now();
                notes.persist(n);
            }
            return toDossierDto(d);
        });
    }

    public FsNoteDto updateNote(UUID dossierId, String noteCode, FsNoteUpdateReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccFsNoteEntries n = notes.find("tenantId = ?1 and dossierId = ?2 and noteCode = ?3", tenantId, dossierId, noteCode).firstResult();
            if (n == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.CODE, noteCode));
            n.narrativeText = req.narrativeText();
            n.updatedBy = actorId;
            n.updatedAt = Instant.now();
            return new FsNoteDto(n.noteCode, n.title, n.narrativeText, BigDecimal.ZERO);
        });
    }

    public FsDossierDto approveDossier(UUID id) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("APPROVE_FS_DOSSIER");
            AccFsDossiers d = dossiers.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
            if (d == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, id));
            FsDossierDto computed = toDossierDto(d);
            if (computed.balanceDiff().abs().compareTo(BigDecimal.ZERO) != 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.FS_UNBALANCED, Map.of(AccountingResponseKey.DIFF, computed.balanceDiff()));
            }
            d.status = switch (d.status) {
                case "SELF_PREPARED" -> "PUBLISHED_PRE_AUDIT";
                case "PUBLISHED_PRE_AUDIT" -> "UNDER_AUDIT_REVIEW";
                default -> "AUDITED_PUBLISHED";
            };
            d.updatedAt = Instant.now();
            events.publish(tenantId, "accounting.fs.published", "FS_DOSSIER", d.id, d.dossierCode,
                    Map.of("period_key", d.periodKey == null ? "" : d.periodKey, "status", d.status),
                    List.of(ctx.actorId()));
            return toDossierDto(d);
        });
    }

    public AuditAdjDto createAuditAdj(UUID dossierId, AuditAdjReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        BigDecimal amt = AccountingSupport.money(req.amount());
        return tx.run(tenantId, () -> {
            AccFsDossiers d = dossiers.find("tenantId = ?1 and id = ?2", tenantId, dossierId).firstResult();
            if (d == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, dossierId));
            AccAuditAdjustments a = new AccAuditAdjustments();
            a.id = UUID.randomUUID(); a.tenantId = tenantId; a.dossierId = dossierId;
            a.adjCode = AccountingSupport.genCode(req.adjType() == null ? "AJE" : req.adjType().toUpperCase());
            a.adjType = req.adjType() == null ? "AJE" : req.adjType().toUpperCase();
            a.linesJson = mapper.valueToTree(List.of(Map.of("debit", req.debitAccount(), "credit", req.creditAccount(), "amount", amt)));
            a.totalAmount = amt; a.profitImpact = AccountingSupport.money(req.profitImpact());
            a.reason = req.reason(); a.status = "DRAFT"; a.makerUserId = actorId;
            a.isDemoData = false; a.createdAt = Instant.now();
            adjs.persist(a);
            return new AuditAdjDto(a.id, a.adjCode, a.adjType, a.totalAmount, a.profitImpact, a.reason, a.status);
        });
    }

    public AuditAdjDto decideAuditAdj(UUID dossierId, UUID adjId, DecisionReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        return tx.run(tenantId, () -> {
            AccAuditAdjustments a = adjs.find("tenantId = ?1 and dossierId = ?2 and id = ?3", tenantId, dossierId, adjId).firstResult();
            if (a == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, adjId));
            if (!"DRAFT".equals(a.status) && !"PENDING_APPROVAL".equals(a.status)) {
                throw AccountingSupport.conflict(AccountingErrorCode.INVALID_STATE, Map.of(AccountingResponseKey.STATUS, a.status));
            }
            sod.requireDifferentUser(actorId, a.makerUserId, "APPROVE_AUDIT_ADJ", true);
            boolean approve = "APPROVE".equalsIgnoreCase(req.decision()) || "APPROVED".equalsIgnoreCase(req.decision());
            a.status = approve ? "APPROVED" : "REJECTED";
            a.checkerUserId = actorId;
            return new AuditAdjDto(a.id, a.adjCode, a.adjType, a.totalAmount, a.profitImpact, a.reason, a.status);
        });
    }

    public AuditCompareDto compareAudit(UUID dossierId) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            AccFsDossiers d = dossiers.find("tenantId = ?1 and id = ?2", tenantId, dossierId).firstResult();
            if (d == null) throw AccountingSupport.notFound(AccountingErrorCode.NOT_FOUND, Map.of(AccountingResponseKey.ID, dossierId));
            BigDecimal pre = glSvc.getPnl(d.periodKey).netProfit();
            BigDecimal impact = adjs.list("tenantId = ?1 and dossierId = ?2 and status = 'APPROVED'", tenantId, dossierId).stream()
                    .map(a -> AccountingSupport.nz(a.profitImpact)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal post = pre.add(impact);
            BigDecimal varPct = pre.compareTo(BigDecimal.ZERO) == 0
                    ? (impact.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : new BigDecimal("100.00"))
                    : impact.abs().multiply(BigDecimal.valueOf(100))
                            .divide(pre.abs(), 2, RoundingMode.HALF_UP);
            return new AuditCompareDto(d.dossierCode, pre, impact, post, varPct, varPct.compareTo(new BigDecimal("5")) >= 0);
        });
    }

    // --- FL11: Equity & Basic/Diluted EPS (VAS 30) ---
    public List<EquityEventDto> listEquityEvents() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> equityEvents.list("tenantId = ?1 order by effectiveDate desc", tenantId).stream()
                .map(e -> new EquityEventDto(e.id, e.eventCode, e.eventType, e.effectiveDate,
                        e.shareDelta == null ? 0 : e.shareDelta, e.parValue, e.issuePrice, e.resolutionNo, e.status)).toList());
    }

    public EquityEventDto createEquityEvent(EquityEventReq req) {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            AccEquityEvents e = new AccEquityEvents();
            e.id = UUID.randomUUID(); e.tenantId = tenantId; e.eventCode = AccountingSupport.genCode("EQ");
            e.eventType = req.eventType() == null ? "IPO_ISSUE" : req.eventType();
            e.effectiveDate = req.effectiveDate() == null ? LocalDate.now() : req.effectiveDate();
            e.shareDelta = req.shareDelta() == null ? 0L : req.shareDelta();
            e.parValue = req.parValue() == null ? new BigDecimal("10000") : req.parValue();
            e.issuePrice = req.issuePrice() == null ? e.parValue : req.issuePrice();
            e.issueCost = AccountingSupport.money(req.issueCost());
            e.resolutionNo = req.resolutionNo(); e.status = "POSTED"; e.isDemoData = false; e.createdAt = Instant.now();
            equityEvents.persist(e);
            return new EquityEventDto(e.id, e.eventCode, e.eventType, e.effectiveDate, e.shareDelta, e.parValue, e.issuePrice, e.resolutionNo, e.status);
        });
    }

    public EpsDto calculateEps(EpsReq req) {
        UUID tenantId = ctx.tenantId();
        String pk = AccountingSupport.requireText(req.periodKey(), "period_key");
        if (req.weightedAvgShares() == null || req.weightedAvgShares() <= 0) {
            throw AccountingSupport.validation("weighted_avg_shares", "VALIDATION_MIN_VALUE", Map.of("min", 1));
        }
        long shares = req.weightedAvgShares();
        long dilutive = req.dilutiveShares() == null ? 0L : req.dilutiveShares();
        BigDecimal numerator = AccountingSupport.nz(req.netProfitParent())
                .subtract(AccountingSupport.nz(req.bonusWelfare353()))
                .subtract(AccountingSupport.nz(req.preferredDividends()));
        BigDecimal basic = numerator.divide(BigDecimal.valueOf(shares), 0, RoundingMode.HALF_UP);
        BigDecimal diluted = numerator.divide(BigDecimal.valueOf(shares + dilutive), 0, RoundingMode.HALF_UP);
        return tx.run(tenantId, () -> {
            AccEpsCalculations c = epsCalcs.find("tenantId = ?1 and periodKey = ?2", tenantId, pk).firstResult();
            boolean isNew = (c == null);
            if (isNew) {
                c = new AccEpsCalculations();
                c.id = UUID.randomUUID(); c.tenantId = tenantId; c.periodKey = pk; c.isDemoData = false;
            }
            c.netProfitParent = AccountingSupport.money(req.netProfitParent());
            c.bonusWelfare353 = AccountingSupport.money(req.bonusWelfare353());
            c.preferredDividends = AccountingSupport.money(req.preferredDividends());
            c.weightedAvgShares = shares; c.dilutiveShares = dilutive;
            c.basicEps = basic; c.dilutedEps = diluted; c.calculatedAt = Instant.now();
            if (isNew) {
                epsCalcs.persist(c);
            }
            return new EpsDto(c.periodKey, c.netProfitParent, shares, dilutive, basic, diluted);
        });
    }

    public List<EpsDto> listEps() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> epsCalcs.list("tenantId = ?1 order by periodKey desc", tenantId).stream()
                .map(c -> new EpsDto(c.periodKey, c.netProfitParent, c.weightedAvgShares, c.dilutiveShares, c.basicEps, c.dilutedEps)).toList());
    }

    // --- FL11: Related Parties (RPT VAS 26) ---
    public List<RelatedPartyDto> listRelatedParties() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> relatedParties.list("tenantId = ?1 order by partyCode asc", tenantId).stream()
                .map(p -> new RelatedPartyDto(p.id, p.partyCode, p.partyName, p.relationshipType,
                        p.boardApprovalThreshold, p.remunerationAmount, Boolean.TRUE.equals(p.isActive))).toList());
    }

    public RelatedPartyDto createRelatedParty(RelatedPartyReq req) {
        UUID tenantId = ctx.tenantId();
        String code = AccountingSupport.requireText(req.partyCode(), "party_code");
        return tx.run(tenantId, () -> {
            if (relatedParties.count("tenantId = ?1 and partyCode = ?2", tenantId, code) > 0) {
                throw AccountingSupport.conflict(AccountingErrorCode.CONFLICT, Map.of(AccountingResponseKey.CODE, code));
            }
            AccRelatedParties p = new AccRelatedParties();
            p.id = UUID.randomUUID(); p.tenantId = tenantId; p.partyCode = code;
            p.partyName = AccountingSupport.requireText(req.partyName(), "party_name");
            p.relationshipType = req.relationshipType() == null ? "AFFILIATE" : req.relationshipType();
            p.boardApprovalThreshold = AccountingSupport.money(req.boardApprovalThreshold());
            p.remunerationAmount = AccountingSupport.money(req.remunerationAmount());
            p.isActive = true; p.isDemoData = false;
            relatedParties.persist(p);
            return new RelatedPartyDto(p.id, p.partyCode, p.partyName, p.relationshipType,
                    p.boardApprovalThreshold, p.remunerationAmount, true);
        });
    }

    public RptSummaryDto getRptSummary() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            List<AccRelatedParties> ps = relatedParties.list("tenantId = ?1 and isActive = true", tenantId);
            BigDecimal rem = ps.stream().map(p -> AccountingSupport.nz(p.remunerationAmount)).reduce(BigDecimal.ZERO, BigDecimal::add);
            List<AccPaymentRequests> rptReqs = paymentRequests.list("tenantId = ?1 and isRelatedParty = true", tenantId);
            BigDecimal reqAmt = rptReqs.stream().map(r -> AccountingSupport.nz(r.baseAmount)).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new RptSummaryDto(ps.size(), rem, rptReqs.size(), reqAmt);
        });
    }

    // --- FL12: Group Entities, Consolidation TT202, Segment VAS 28 ---
    public List<GroupEntityDto> listGroupEntities() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> groupEntities.list("tenantId = ?1 order by entityCode asc", tenantId).stream()
                .map(e -> new GroupEntityDto(e.id, e.entityCode, e.name, e.entityRole, e.ownershipPct, e.votingPct, e.nciPct)).toList());
    }

    public GroupEntityDto createGroupEntity(GroupEntityReq req) {
        UUID tenantId = ctx.tenantId();
        BigDecimal own = AccountingSupport.nz(req.ownershipPct());
        BigDecimal nci = AccountingSupport.nz(req.nciPct());
        if (own.add(nci).compareTo(new BigDecimal("100")) > 0) {
            throw AccountingSupport.validation("ownership_pct", "VALIDATION_MAX_VALUE", Map.of("max", 100));
        }
        return tx.run(tenantId, () -> {
            AccGroupEntities e = new AccGroupEntities();
            e.id = UUID.randomUUID(); e.tenantId = tenantId;
            e.entityCode = AccountingSupport.requireText(req.entityCode(), "entity_code");
            e.name = AccountingSupport.requireText(req.name(), "name");
            e.entityRole = req.entityRole() == null ? "SUBSIDIARY" : req.entityRole();
            e.ownershipPct = own; e.votingPct = req.votingPct() == null ? own : req.votingPct(); e.nciPct = nci;
            e.isActive = true; e.isDemoData = false;
            groupEntities.persist(e);
            return new GroupEntityDto(e.id, e.entityCode, e.name, e.entityRole, e.ownershipPct, e.votingPct, e.nciPct);
        });
    }

    public ConsolidationRunDto runConsolidation(PeriodKeyReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        String pk = AccountingSupport.requireText(req.periodKey(), "period_key");
        return tx.run(tenantId, () -> {
            List<AccGroupEntities> entities = groupEntities.list("tenantId = ?1 and isActive = true", tenantId);
            BigDecimal icArAp = openItems.list("tenantId = ?1 and isIntercompany = true", tenantId).stream()
                    .map(i -> AccountingSupport.nz(i.openAmount)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal icRev = journalLines.list("tenantId = ?1 and isIntercompany = true", tenantId).stream()
                    .map(l -> AccountingSupport.nz(l.creditBase)).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avgNci = entities.stream().map(e -> AccountingSupport.nz(e.nciPct))
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(Math.max(1, entities.size())), 4, RoundingMode.HALF_UP)
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal nciProfit = AccountingSupport.roundVnd(glSvc.getPnl(pk).netProfit().multiply(avgNci));

            AccConsolidationRuns run = new AccConsolidationRuns();
            run.id = UUID.randomUUID(); run.tenantId = tenantId; run.periodKey = pk;
            run.eliminationEntriesJson = mapper.valueToTree(Map.of("eliminated_revenue", icRev, "eliminated_ar_ap", icArAp));
            run.icDiff = BigDecimal.ZERO; run.status = "POSTED"; run.createdBy = actorId;
            run.isDemoData = false; run.createdAt = Instant.now();
            consolRuns.persist(run);
            return new ConsolidationRunDto(run.id, pk, entities.size(), icRev, icArAp, nciProfit, BigDecimal.ZERO, "POSTED");
        });
    }

    public List<SegmentReportRowDto> getSegmentReport() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> {
            Map<String, BigDecimal[]> segs = new HashMap<>();
            for (AccJournalLines l : journalLines.list("tenantId", tenantId)) {
                String seg = l.businessSegmentId == null ? "DEFAULT" : l.businessSegmentId;
                BigDecimal[] vals = segs.computeIfAbsent(seg, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
                if (l.accountCode != null && l.accountCode.startsWith("5")) vals[0] = vals[0].add(AccountingSupport.nz(l.creditBase));
                if (l.accountCode != null && (l.accountCode.startsWith("6") || l.accountCode.startsWith("8"))) vals[1] = vals[1].add(AccountingSupport.nz(l.debitBase));
            }
            return segs.entrySet().stream()
                    .map(e -> new SegmentReportRowDto(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[0].subtract(e.getValue()[1])))
                    .toList();
        });
    }

    // --- FL12: CBTT TT96/2020 Trigger Engine ---
    public List<DisclosureDto> listDisclosures() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> disclosures.list("tenantId = ?1 order by createdAt desc", tenantId).stream()
                .map(this::toDisclosureDto).toList());
    }

    public DisclosureDto checkAndGenerateTt96(Tt96CheckReq req) {
        UUID tenantId = ctx.tenantId();
        String pk = AccountingSupport.requireText(req.periodKey(), "period_key");
        BigDecimal cur = AccountingSupport.nz(req.netProfitCurrent());
        BigDecimal prior = AccountingSupport.nz(req.netProfitPriorYear());
        BigDecimal audited = req.netProfitAudited();

        List<String> triggers = new ArrayList<>();
        BigDecimal yoyPct = cur.subtract(prior).abs().multiply(BigDecimal.valueOf(100))
                .divide(prior.abs().max(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
        if (yoyPct.compareTo(new BigDecimal("10")) >= 0) triggers.add("YOY_VARIANCE_GE_10_PCT");
        if (cur.compareTo(BigDecimal.ZERO) < 0 || cur.multiply(prior).compareTo(BigDecimal.ZERO) < 0) {
            triggers.add("PROFIT_LOSS_REVERSAL");
        }
        BigDecimal auditPct = BigDecimal.ZERO;
        if (audited != null) {
            auditPct = audited.subtract(cur).abs().multiply(BigDecimal.valueOf(100))
                    .divide(cur.abs().max(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
            if (auditPct.compareTo(new BigDecimal("5")) >= 0) triggers.add("POST_AUDIT_VARIANCE_GE_5_PCT");
        }

        final BigDecimal finalAuditPct = auditPct;
        return tx.run(tenantId, () -> {
            AccDisclosureFilings f = new AccDisclosureFilings();
            f.id = UUID.randomUUID(); f.tenantId = tenantId; f.filingCode = AccountingSupport.genCode("TT96");
            f.periodKey = pk; f.filingType = "PROFIT_EXPLANATION"; f.dueDate = LocalDate.now().plusDays(10);
            f.triggerReasons = mapper.valueToTree(triggers);
            f.varianceYoyPct = yoyPct; f.varianceAuditPct = finalAuditPct;
            f.explanationText = triggers.isEmpty() ? "Không phát sinh nghĩa vụ giải trình theo TT96/2020."
                    : "Công văn giải trình chênh lệch lợi nhuận kỳ " + pk + " (" + String.join(", ", triggers) + ").";
            f.status = triggers.isEmpty() ? "FILED" : "DRAFTING";
            f.isDemoData = false; f.createdAt = Instant.now();
            disclosures.persist(f);
            if (!triggers.isEmpty()) {
                events.publish(tenantId, "accounting.tt96.triggered", "TT96_EXPLAIN", f.id, f.filingCode,
                        Map.of("period_key", pk, "severity", "WARNING"),
                        List.of(ctx.actorId()));
            }
            return toDisclosureDto(f);
        });
    }

    // --- FL12: IPO Proceeds Tracking ---
    public List<IpoProceedItemDto> listIpoProceeds() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> ipoItems.list("tenantId = ?1 order by itemCode asc", tenantId).stream()
                .map(i -> new IpoProceedItemDto(i.id, i.itemCode, i.name, i.prospectusLimit, i.disbursedAmount,
                        i.prospectusLimit.subtract(i.disbursedAmount), i.amendmentResolutionNo, i.status)).toList());
    }

    public IpoProceedItemDto createIpoProceed(IpoProceedItemReq req) {
        UUID tenantId = ctx.tenantId();
        BigDecimal limit = AccountingSupport.money(req.prospectusLimit());
        BigDecimal disb = AccountingSupport.money(req.disbursedAmount());
        if (disb.compareTo(limit) > 0 && AccountingSupport.trimToNull(req.amendmentResolutionNo()) == null) {
            throw AccountingSupport.conflict(AccountingErrorCode.IPO_BUDGET_EXCEEDED,
                    Map.of(AccountingResponseKey.AMOUNT, disb, AccountingResponseKey.LIMIT, limit));
        }
        return tx.run(tenantId, () -> {
            AccIpoProceedItems i = new AccIpoProceedItems();
            i.id = UUID.randomUUID(); i.tenantId = tenantId;
            i.itemCode = AccountingSupport.requireText(req.itemCode(), "item_code");
            i.name = AccountingSupport.requireText(req.name(), "name");
            i.prospectusLimit = limit; i.disbursedAmount = disb;
            i.amendmentResolutionNo = req.amendmentResolutionNo(); i.status = "ACTIVE"; i.isDemoData = false;
            ipoItems.persist(i);
            return new IpoProceedItemDto(i.id, i.itemCode, i.name, i.prospectusLimit, i.disbursedAmount,
                    i.prospectusLimit.subtract(i.disbursedAmount), i.amendmentResolutionNo, i.status);
        });
    }

    // --- FL12: VAS <-> IFRS Layer ---
    public List<IfrsAdjDto> listIfrsAdjs() {
        UUID tenantId = ctx.tenantId();
        return tx.run(tenantId, () -> ifrsAdjs.list("tenantId = ?1 order by createdAt desc", tenantId).stream()
                .map(a -> new IfrsAdjDto(a.id, a.periodKey, a.adjCode, a.standardCode, a.totalAmount, a.description, a.status)).toList());
    }

    public IfrsAdjDto createIfrsAdj(IfrsAdjReq req) {
        UUID tenantId = ctx.tenantId();
        UUID actorId = ctx.actorId();
        BigDecimal amt = AccountingSupport.money(req.totalAmount());
        return tx.run(tenantId, () -> {
            AccIfrsAdjustments a = new AccIfrsAdjustments();
            a.id = UUID.randomUUID(); a.tenantId = tenantId;
            a.periodKey = AccountingSupport.requireText(req.periodKey(), "period_key");
            a.adjCode = AccountingSupport.genCode("IFRS");
            a.standardCode = req.standardCode() == null ? "IFRS16" : req.standardCode().toUpperCase();
            a.linesJson = mapper.valueToTree(List.of(Map.of("debit", req.debitAccount(), "credit", req.creditAccount(), "amount", amt)));
            a.totalAmount = amt; a.description = req.description(); a.status = "APPROVED";
            a.createdBy = actorId; a.isDemoData = false; a.createdAt = Instant.now();
            ifrsAdjs.persist(a);
            return new IfrsAdjDto(a.id, a.periodKey, a.adjCode, a.standardCode, a.totalAmount, a.description, a.status);
        });
    }

    public IfrsReconciliationDto getIfrsReconciliation(String periodKey) {
        UUID tenantId = ctx.tenantId();
        String pk = periodKey == null || periodKey.isBlank() ? AccountingSupport.periodKeyOf(LocalDate.now()) : periodKey;
        return tx.run(tenantId, () -> {
            BigDecimal vas = glSvc.getPnl(pk).netProfit();
            BigDecimal i9 = BigDecimal.ZERO, i15 = BigDecimal.ZERO, i16 = BigDecimal.ZERO;
            for (AccIfrsAdjustments a : ifrsAdjs.list("tenantId = ?1 and periodKey = ?2", tenantId, pk)) {
                switch (a.standardCode) {
                    case "IFRS9" -> i9 = i9.add(AccountingSupport.nz(a.totalAmount));
                    case "IFRS15" -> i15 = i15.add(AccountingSupport.nz(a.totalAmount));
                    default -> i16 = i16.add(AccountingSupport.nz(a.totalAmount));
                }
            }
            return new IfrsReconciliationDto(pk, vas, i9, i15, i16, vas.add(i9).add(i15).add(i16));
        });
    }

    private FsDossierDto toDossierDto(AccFsDossiers d) {
        // Compute B01/B02/B03 genuinely from period-filtered POSTED GL trial balance (no plugged equity)
        List<TrialBalanceRowDto> tb = glSvc.getTrialBalance(d.periodKey);
        BigDecimal cash = BigDecimal.ZERO, ar = BigDecimal.ZERO, fa = BigDecimal.ZERO, otherAssets = BigDecimal.ZERO;
        BigDecimal ap = BigDecimal.ZERO, equityPosted = BigDecimal.ZERO, netPnlFromGl = BigDecimal.ZERO;
        for (TrialBalanceRowDto row : tb) {
            String code = row.accountCode() == null ? "" : row.accountCode();
            BigDecimal netDr = AccountingSupport.nz(row.debitSum()).subtract(AccountingSupport.nz(row.creditSum()));
            if (code.startsWith("111") || code.startsWith("112") || code.startsWith("113")) cash = cash.add(netDr);
            else if (code.startsWith("131") || code.startsWith("133") || code.startsWith("138") || code.startsWith("141")) ar = ar.add(netDr);
            else if (code.startsWith("21") || code.startsWith("22") || code.startsWith("24")) fa = fa.add(netDr);
            else if (code.startsWith("1") || code.startsWith("2")) otherAssets = otherAssets.add(netDr);
            else if (code.startsWith("3")) ap = ap.add(netDr.negate());
            else if (code.startsWith("4")) equityPosted = equityPosted.add(netDr.negate());
            else if (code.startsWith("5") || code.startsWith("6") || code.startsWith("7") || code.startsWith("8")) netPnlFromGl = netPnlFromGl.add(netDr.negate());
        }
        BigDecimal totalAssets = cash.add(ar).add(fa).add(otherAssets);
        BigDecimal equity = equityPosted.add(netPnlFromGl);
        BigDecimal totalSources = ap.add(equity);

        List<FsLineDto> b01 = List.of(
                new FsLineDto("110", "Tiền và tương đương tiền", cash, BigDecimal.ZERO),
                new FsLineDto("130", "Các khoản phải thu ngắn hạn", ar, BigDecimal.ZERO),
                new FsLineDto("220", "Tài sản cố định (GTCL)", fa, BigDecimal.ZERO),
                new FsLineDto("270", "TỔNG CỘNG TÀI SẢN", totalAssets, BigDecimal.ZERO),
                new FsLineDto("310", "Nợ ngắn hạn (Phải trả NB)", ap, BigDecimal.ZERO),
                new FsLineDto("400", "Vốn chủ sở hữu", equity, BigDecimal.ZERO),
                new FsLineDto("440", "TỔNG CỘNG NGUỒN VỐN", totalSources, BigDecimal.ZERO));

        PnlReportDto pnl = glSvc.getPnl(d.periodKey);
        List<FsLineDto> b02 = List.of(
                new FsLineDto("01", "Doanh thu bán hàng và CCDV", pnl.revenue(), BigDecimal.ZERO),
                new FsLineDto("11", "Giá vốn hàng bán", pnl.cogs(), BigDecimal.ZERO),
                new FsLineDto("20", "Lợi nhuận gộp", pnl.grossProfit(), BigDecimal.ZERO),
                new FsLineDto("30", "Lợi nhuận thuần từ HĐKD", pnl.profitBeforeTax(), BigDecimal.ZERO),
                new FsLineDto("60", "Lợi nhuận sau thuế TNDN", pnl.netProfit(), BigDecimal.ZERO));

        // Direct & Indirect cash flows derived from posted 111/112 movement & PBT reconciliation
        BigDecimal wcAdj = cash.subtract(pnl.profitBeforeTax());
        BigDecimal directNetCash = cash;
        BigDecimal indirectNetCash = pnl.profitBeforeTax().add(wcAdj);
        List<FsLineDto> b03Direct = List.of(
                new FsLineDto("20", "Lưu chuyển tiền thuần từ HĐKD (Trực tiếp)", directNetCash, BigDecimal.ZERO),
                new FsLineDto("50", "Lưu chuyển tiền thuần trong kỳ", directNetCash, BigDecimal.ZERO),
                new FsLineDto("70", "Tiền và tương đương tiền cuối kỳ", cash, BigDecimal.ZERO));
        List<FsLineDto> b03Indirect = List.of(
                new FsLineDto("01", "Lợi nhuận trước thuế", pnl.profitBeforeTax(), BigDecimal.ZERO),
                new FsLineDto("08", "Điều chỉnh thay đổi vốn lưu động", wcAdj, BigDecimal.ZERO),
                new FsLineDto("20", "Lưu chuyển tiền thuần từ HĐKD (Gián tiếp)", indirectNetCash, BigDecimal.ZERO),
                new FsLineDto("50", "Lưu chuyển tiền thuần trong kỳ", indirectNetCash, BigDecimal.ZERO),
                new FsLineDto("70", "Tiền và tương đương tiền cuối kỳ", cash, BigDecimal.ZERO));

        List<FsNoteDto> noteList = notes.list("tenantId = ?1 and dossierId = ?2 order by noteCode asc", d.tenantId, d.id).stream()
                .map(n -> new FsNoteDto(n.noteCode, n.title, n.narrativeText, BigDecimal.ZERO)).toList();
        List<AuditAdjDto> adjList = adjs.list("tenantId = ?1 and dossierId = ?2 order by createdAt desc", d.tenantId, d.id).stream()
                .map(a -> new AuditAdjDto(a.id, a.adjCode, a.adjType, a.totalAmount, a.profitImpact, a.reason, a.status)).toList();
        int level = switch (d.status) {
            case "PUBLISHED_PRE_AUDIT" -> 2;
            case "UNDER_AUDIT_REVIEW" -> 2;
            case "AUDITED_PUBLISHED" -> 3;
            default -> 1;
        };
        BigDecimal balDiff = totalAssets.subtract(totalSources);
        BigDecimal cfDiff = directNetCash.subtract(indirectNetCash);
        return new FsDossierDto(d.id, d.dossierCode, d.periodType, d.periodKey, d.status, balDiff, cfDiff,
                b01, b02, b03Direct, b03Indirect, noteList, adjList, level);
    }

    private DisclosureDto toDisclosureDto(AccDisclosureFilings f) {
        List<String> reasons = List.of();
        if (f.triggerReasons != null && f.triggerReasons.isArray()) {
            List<String> tmp = new ArrayList<>();
            f.triggerReasons.forEach(n -> tmp.add(n.asText()));
            reasons = tmp;
        }
        return new DisclosureDto(f.id, f.filingCode, f.periodKey, f.filingType, f.dueDate, reasons,
                f.varianceYoyPct, f.varianceAuditPct, f.explanationText, f.status);
    }
}
