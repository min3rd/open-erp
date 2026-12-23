package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.AgingBucketSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.ExportResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.AgingReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.CsatReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.ExportReportRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.ForecastReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.LeadFunnelReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.NamedAmountDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.SalesPerformanceReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.TicketSlaReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.WinLossReportDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmCsatResponse;
import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipelineStage;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSupportTicket;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.enums.CsatStatus;
import com.vn9melody.openerp.plugins.crm.enums.LeadStatus;
import com.vn9melody.openerp.plugins.crm.enums.OpportunityStatus;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import com.vn9melody.openerp.plugins.crm.enums.TicketPriority;
import com.vn9melody.openerp.plugins.crm.repository.CrmCsatResponseRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineStageRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Group M — CRM reports and export (DES-API §5.13; AC-27, AC-28). All reports
 * honour the caller's data scope and RLS; export is CSV through a short-lived
 * Redis token and fails loudly when the row limit is exceeded
 * ({@code CRM_EXPORT_TOO_LARGE}).
 */
@ApplicationScoped
public class CrmReportService {

    private static final Logger LOG = Logger.getLogger(CrmReportService.class);
    private static final String EXPORT_KEY_PREFIX = "crm:report:export:";
    private static final long EXPORT_TTL_SECONDS = 900L;
    private static final List<String> REPORT_CODES = List.of("LEAD_FUNNEL", "FORECAST",
        "WIN_LOSS", "SALES_PERFORMANCE", "RECEIVABLES_AGING", "CSAT", "TICKETS_SLA");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSettingsService settingsService;
    @Inject CrmSlaService sla;
    @Inject CrmReceivableService receivableService;
    @Inject RedisDataSource redis;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLeadRepository leads;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmOpportunityRepository opportunities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineStageRepository stages;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository salesOrders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmCsatResponseRepository csatResponses;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSupportTicketRepository tickets;

    @ConfigProperty(name = "crm.export.max-rows", defaultValue = "20000")
    int exportMaxRows;

    public record ReportFilter(LocalDate dateFrom, LocalDate dateTo, UUID branchId,
                               UUID ownerEmployeeId, UUID pipelineId, LocalDate asOf) {}

    public record ReportExportDownload(String filename, String content) {}

    // ------------------------------------------------------------------
    // Reports
    // ------------------------------------------------------------------

    public LeadFunnelReportDto leadFunnel(UUID tenantId, UUID actorId, ReportFilter filter) {
        ReportFilter f = safe(filter);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            Map<LeadStatus, Long> counts = new LinkedHashMap<>();
            for (LeadStatus s : LeadStatus.values()) {
                counts.put(s, 0L);
            }
            long total = 0;
            for (CrmLead lead : leads.find("tenantId = ?1 and archivedAt is null", tenantId)
                    .list()) {
                if (!dataScope.inScope(lead.ownerEmployeeId, lead.branchId, lead.teamId,
                    lead.createdBy)) continue;
                if (f.branchId() != null && !f.branchId().equals(lead.branchId)) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(lead.ownerEmployeeId)) continue;
                if (!inDateRange(lead.createdAt, f.dateFrom(), f.dateTo())) continue;
                if (lead.status != null) {
                    counts.merge(lead.status, 1L, Long::sum);
                }
                total++;
            }
            List<NamedAmountDto> byStatus = new ArrayList<>();
            for (LeadStatus s : LeadStatus.values()) {
                byStatus.add(new NamedAmountDto(null, s.name(), s.name(), counts.get(s), null));
            }
            long converted = counts.get(LeadStatus.CONVERTED);
            return new LeadFunnelReportDto(f.dateFrom(), f.dateTo(), total,
                counts.get(LeadStatus.NEW), counts.get(LeadStatus.CONTACTED),
                counts.get(LeadStatus.QUALIFIED), counts.get(LeadStatus.UNQUALIFIED), converted,
                counts.get(LeadStatus.RECLAIMED), CrmSlaService.percentage(converted, total),
                byStatus);
        });
    }

    public ForecastReportDto forecast(UUID tenantId, UUID actorId, ReportFilter filter) {
        ReportFilter f = safe(filter);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            Map<UUID, CrmPipelineStage> stageById = new LinkedHashMap<>();
            for (CrmPipelineStage stage : stages.find("tenantId = ?1", tenantId).list()) {
                stageById.put(stage.id, stage);
            }
            Map<UUID, long[]> stageCounts = new LinkedHashMap<>();
            Map<UUID, BigDecimal> stageAmounts = new LinkedHashMap<>();
            Map<UUID, long[]> ownerCounts = new LinkedHashMap<>();
            Map<UUID, BigDecimal> ownerAmounts = new LinkedHashMap<>();
            Map<UUID, long[]> branchCounts = new LinkedHashMap<>();
            Map<UUID, BigDecimal> branchAmounts = new LinkedHashMap<>();
            BigDecimal totalExpected = BigDecimal.ZERO;
            BigDecimal totalWeighted = BigDecimal.ZERO;
            long openCount = 0;
            for (CrmOpportunity opp : opportunities.find(
                    "tenantId = ?1 and archivedAt is null", tenantId).list()) {
                if (opp.status != OpportunityStatus.OPEN) continue;
                if (!dataScope.inScope(opp.ownerEmployeeId, opp.branchId, opp.teamId,
                    opp.createdBy)) continue;
                if (f.branchId() != null && !f.branchId().equals(opp.branchId)) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(opp.ownerEmployeeId)) continue;
                if (f.pipelineId() != null && !f.pipelineId().equals(opp.pipelineId)) continue;
                if (!inDateRange(opp.expectedCloseDate, f.dateFrom(), f.dateTo())) continue;
                BigDecimal expected = CrmSupport.nz(opp.expectedAmount);
                BigDecimal weighted = weighted(opp, stageById.get(opp.stageId));
                totalExpected = totalExpected.add(expected);
                totalWeighted = totalWeighted.add(weighted);
                openCount++;
                if (opp.stageId != null) {
                    stageCounts.computeIfAbsent(opp.stageId, k -> new long[1])[0]++;
                    stageAmounts.merge(opp.stageId, expected, BigDecimal::add);
                }
                if (opp.ownerEmployeeId != null) {
                    ownerCounts.computeIfAbsent(opp.ownerEmployeeId, k -> new long[1])[0]++;
                    ownerAmounts.merge(opp.ownerEmployeeId, expected, BigDecimal::add);
                }
                if (opp.branchId != null) {
                    branchCounts.computeIfAbsent(opp.branchId, k -> new long[1])[0]++;
                    branchAmounts.merge(opp.branchId, expected, BigDecimal::add);
                }
            }
            List<NamedAmountDto> byStage = new ArrayList<>();
            List<UUID> stageIds = new ArrayList<>(stageCounts.keySet());
            stageIds.sort(Comparator.comparing(id -> {
                CrmPipelineStage s = stageById.get(id);
                return s == null || s.sortOrder == null ? Integer.MAX_VALUE : s.sortOrder;
            }));
            for (UUID id : stageIds) {
                CrmPipelineStage s = stageById.get(id);
                byStage.add(new NamedAmountDto(id, s == null ? null : s.code,
                    s == null ? null : s.name, stageCounts.get(id)[0],
                    CrmSupport.money(stageAmounts.get(id))));
            }
            List<NamedAmountDto> byOwner = new ArrayList<>();
            for (UUID id : ownerCounts.keySet()) {
                byOwner.add(new NamedAmountDto(id, null, ctx.employeeDisplay(id),
                    ownerCounts.get(id)[0], CrmSupport.money(ownerAmounts.get(id))));
            }
            List<NamedAmountDto> byBranch = new ArrayList<>();
            for (UUID id : branchCounts.keySet()) {
                byBranch.add(new NamedAmountDto(id, null, ctx.branchDisplay(id),
                    branchCounts.get(id)[0], CrmSupport.money(branchAmounts.get(id))));
            }
            return new ForecastReportDto(f.dateFrom(), f.dateTo(), CrmSupport.money(totalExpected),
                CrmSupport.money(totalWeighted), openCount, byStage, byOwner, byBranch);
        });
    }

    public WinLossReportDto winLoss(UUID tenantId, UUID actorId, ReportFilter filter) {
        ReportFilter f = safe(filter);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            long won = 0;
            long lost = 0;
            BigDecimal wonValue = BigDecimal.ZERO;
            Map<String, long[]> reasonCounts = new LinkedHashMap<>();
            Map<String, BigDecimal> reasonAmounts = new LinkedHashMap<>();
            for (CrmOpportunity opp : opportunities.find(
                    "tenantId = ?1 and archivedAt is null", tenantId).list()) {
                if (opp.status != OpportunityStatus.WON && opp.status != OpportunityStatus.LOST) {
                    continue;
                }
                if (!dataScope.inScope(opp.ownerEmployeeId, opp.branchId, opp.teamId,
                    opp.createdBy)) continue;
                if (f.branchId() != null && !f.branchId().equals(opp.branchId)) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(opp.ownerEmployeeId)) continue;
                if (f.pipelineId() != null && !f.pipelineId().equals(opp.pipelineId)) continue;
                if (!inDateRange(opp.updatedAt, f.dateFrom(), f.dateTo())) continue;
                BigDecimal amount = CrmSupport.nz(opp.expectedAmount);
                if (opp.status == OpportunityStatus.WON) {
                    won++;
                    wonValue = wonValue.add(amount);
                } else {
                    lost++;
                    String reason = opp.lostReasonCode == null || opp.lostReasonCode.isBlank()
                        ? "UNSPECIFIED" : opp.lostReasonCode;
                    reasonCounts.computeIfAbsent(reason, k -> new long[1])[0]++;
                    reasonAmounts.merge(reason, amount, BigDecimal::add);
                }
            }
            List<NamedAmountDto> byReason = new ArrayList<>();
            for (String reason : reasonCounts.keySet()) {
                byReason.add(new NamedAmountDto(null, reason, reason, reasonCounts.get(reason)[0],
                    CrmSupport.money(reasonAmounts.get(reason))));
            }
            return new WinLossReportDto(f.dateFrom(), f.dateTo(), won, lost,
                CrmSlaService.percentage(won, won + lost), CrmSupport.money(wonValue), byReason);
        });
    }

    public SalesPerformanceReportDto salesPerformance(UUID tenantId, UUID actorId,
                                                     ReportFilter filter) {
        ReportFilter f = safe(filter);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            long totalOrders = 0;
            BigDecimal totalDelivered = BigDecimal.ZERO;
            BigDecimal totalRevenue = BigDecimal.ZERO;
            Map<UUID, long[]> employeeCounts = new LinkedHashMap<>();
            Map<UUID, BigDecimal> employeeAmounts = new LinkedHashMap<>();
            Map<UUID, long[]> branchCounts = new LinkedHashMap<>();
            Map<UUID, BigDecimal> branchAmounts = new LinkedHashMap<>();
            for (CrmSalesOrder order : salesOrders.find("tenantId = ?1 and archivedAt is null",
                    tenantId).list()) {
                if (order.status == null || order.status == SalesOrderStatus.DRAFT
                    || order.status == SalesOrderStatus.CANCELLED
                    || order.status == SalesOrderStatus.PENDING_APPROVAL) {
                    continue;
                }
                if (!dataScope.inScope(order.ownerEmployeeId, order.branchId, order.teamId,
                    order.createdBy)) continue;
                if (f.branchId() != null && !f.branchId().equals(order.branchId)) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(order.ownerEmployeeId)) continue;
                if (!inDateRange(order.createdAt, f.dateFrom(), f.dateTo())) continue;
                BigDecimal delivered = CrmSupport.nz(order.deliveredAmount);
                totalOrders++;
                totalDelivered = totalDelivered.add(delivered);
                if (order.status == SalesOrderStatus.DELIVERED
                    || order.status == SalesOrderStatus.CLOSED) {
                    totalRevenue = totalRevenue.add(CrmSupport.nz(order.grandTotal));
                } else {
                    totalRevenue = totalRevenue.add(delivered);
                }
                if (order.ownerEmployeeId != null) {
                    employeeCounts.computeIfAbsent(order.ownerEmployeeId, k -> new long[1])[0]++;
                    employeeAmounts.merge(order.ownerEmployeeId, delivered, BigDecimal::add);
                }
                if (order.branchId != null) {
                    branchCounts.computeIfAbsent(order.branchId, k -> new long[1])[0]++;
                    branchAmounts.merge(order.branchId, delivered, BigDecimal::add);
                }
            }
            List<NamedAmountDto> byEmployee = new ArrayList<>();
            for (UUID id : employeeCounts.keySet()) {
                byEmployee.add(new NamedAmountDto(id, null, ctx.employeeDisplay(id),
                    employeeCounts.get(id)[0], CrmSupport.money(employeeAmounts.get(id))));
            }
            List<NamedAmountDto> byBranch = new ArrayList<>();
            for (UUID id : branchCounts.keySet()) {
                byBranch.add(new NamedAmountDto(id, null, ctx.branchDisplay(id),
                    branchCounts.get(id)[0], CrmSupport.money(branchAmounts.get(id))));
            }
            return new SalesPerformanceReportDto(f.dateFrom(), f.dateTo(), totalOrders,
                CrmSupport.money(totalDelivered), CrmSupport.money(totalRevenue), byEmployee,
                byBranch);
        });
    }

    public AgingReportDto receivablesAging(UUID tenantId, UUID actorId, ReportFilter filter) {
        ReportFilter f = safe(filter);
        return receivableService.agingReport(tenantId, actorId, f.asOf(), f.branchId());
    }

    public CsatReportDto csat(UUID tenantId, UUID actorId, ReportFilter filter) {
        ReportFilter f = safe(filter);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            boolean enabled = !Boolean.FALSE.equals(settings.csatEnabled);
            long total = 0;
            long responded = 0;
            long scoreSum = 0;
            long scoreCount = 0;
            Map<Integer, Long> distribution = new LinkedHashMap<>();
            for (int i = 1; i <= 5; i++) {
                distribution.put(i, 0L);
            }
            Map<UUID, long[]> employeeCounts = new LinkedHashMap<>();
            Map<UUID, BigDecimal> employeeScores = new LinkedHashMap<>();
            Map<UUID, long[]> branchCounts = new LinkedHashMap<>();
            Map<UUID, BigDecimal> branchScores = new LinkedHashMap<>();
            Map<UUID, CrmSupportTicket> ticketCache = new LinkedHashMap<>();
            for (CrmCsatResponse c : csatResponses.find("tenantId = ?1", tenantId).list()) {
                if (!inDateRange(c.createdAt, f.dateFrom(), f.dateTo())) continue;
                CrmSupportTicket ticket = ticketCache.computeIfAbsent(c.ticketId,
                    id -> tickets.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult());
                if (ticket == null || !dataScope.inScope(ticket.assigneeEmployeeId,
                    ticket.branchId, ticket.teamId, ticket.createdBy)) continue;
                if (f.branchId() != null && !f.branchId().equals(ticket.branchId)) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(ticket.assigneeEmployeeId)) continue;
                total++;
                if (c.status == CsatStatus.RESPONDED && c.score != null) {
                    responded++;
                    scoreSum += c.score;
                    scoreCount++;
                    distribution.merge(c.score, 1L, Long::sum);
                    if (ticket.assigneeEmployeeId != null) {
                        employeeCounts.computeIfAbsent(ticket.assigneeEmployeeId,
                            k -> new long[1])[0]++;
                        employeeScores.merge(ticket.assigneeEmployeeId,
                            BigDecimal.valueOf(c.score), BigDecimal::add);
                    }
                    if (ticket.branchId != null) {
                        branchCounts.computeIfAbsent(ticket.branchId, k -> new long[1])[0]++;
                        branchScores.merge(ticket.branchId, BigDecimal.valueOf(c.score),
                            BigDecimal::add);
                    }
                }
            }
            BigDecimal avg = scoreCount == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(scoreSum).divide(BigDecimal.valueOf(scoreCount), 2,
                    RoundingMode.HALF_UP);
            List<NamedAmountDto> dist = new ArrayList<>();
            for (Map.Entry<Integer, Long> entry : distribution.entrySet()) {
                if (entry.getValue() > 0) {
                    dist.add(new NamedAmountDto(null, String.valueOf(entry.getKey()),
                        String.valueOf(entry.getKey()), entry.getValue(), null));
                }
            }
            List<NamedAmountDto> byEmployee = new ArrayList<>();
            for (UUID id : employeeCounts.keySet()) {
                long n = employeeCounts.get(id)[0];
                BigDecimal mean = n == 0 ? BigDecimal.ZERO
                    : employeeScores.get(id).divide(BigDecimal.valueOf(n), 2,
                        RoundingMode.HALF_UP);
                byEmployee.add(new NamedAmountDto(id, null, ctx.employeeDisplay(id), n, mean));
            }
            List<NamedAmountDto> byBranch = new ArrayList<>();
            for (UUID id : branchCounts.keySet()) {
                long n = branchCounts.get(id)[0];
                BigDecimal mean = n == 0 ? BigDecimal.ZERO
                    : branchScores.get(id).divide(BigDecimal.valueOf(n), 2,
                        RoundingMode.HALF_UP);
                byBranch.add(new NamedAmountDto(id, null, ctx.branchDisplay(id), n, mean));
            }
            return new CsatReportDto(f.dateFrom(), f.dateTo(), enabled, total, responded, avg,
                CrmSlaService.percentage(responded, total), dist, byEmployee, byBranch);
        });
    }

    public TicketSlaReportDto ticketsSla(UUID tenantId, UUID actorId, ReportFilter filter) {
        ReportFilter f = safe(filter);
        CrmSupport.validateDateRange(f.dateFrom(), f.dateTo(), "date");
        return tx.run(tenantId, () -> {
            sla.evaluateTickets(tenantId, actorId);
            Instant now = Instant.now();
            long total = 0;
            long firstBreached = 0;
            long resolutionBreached = 0;
            long firstSum = 0;
            long firstCount = 0;
            long resolutionSum = 0;
            long resolutionCount = 0;
            long totalPaused = 0;
            Map<TicketPriority, long[]> priorityCounts = new LinkedHashMap<>();
            for (CrmSupportTicket t : tickets.find("tenantId = ?1 and archivedAt is null", tenantId)
                    .list()) {
                if (!dataScope.inScope(t.assigneeEmployeeId, t.branchId, t.teamId, t.createdBy)) {
                    continue;
                }
                if (f.branchId() != null && !f.branchId().equals(t.branchId)) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(t.assigneeEmployeeId)) continue;
                if (!inDateRange(t.createdAt, f.dateFrom(), f.dateTo())) continue;
                total++;
                if (t.firstResponseDueAt != null) {
                    if (t.firstRespondedAt != null) {
                        if (t.firstRespondedAt.isAfter(t.firstResponseDueAt)) {
                            firstBreached++;
                        }
                        if (t.createdAt != null) {
                            firstSum += Math.max(0, Duration.between(t.createdAt,
                                t.firstRespondedAt).getSeconds());
                            firstCount++;
                        }
                    } else if (now.isAfter(t.firstResponseDueAt)) {
                        firstBreached++;
                    }
                }
                if (t.resolutionDueAt != null) {
                    if (t.closedAt != null) {
                        if (t.closedAt.isAfter(t.resolutionDueAt)) {
                            resolutionBreached++;
                        }
                        if (t.createdAt != null) {
                            resolutionSum += Math.max(0, Duration.between(t.createdAt,
                                t.closedAt).getSeconds());
                            resolutionCount++;
                        }
                    } else if (t.status != com.vn9melody.openerp.plugins.crm.enums.TicketStatus.RESOLVED
                        && now.isAfter(t.resolutionDueAt)) {
                        resolutionBreached++;
                    }
                }
                totalPaused += t.pausedTotalSeconds == null ? 0L : t.pausedTotalSeconds;
                if (t.priority != null) {
                    priorityCounts.computeIfAbsent(t.priority, k -> new long[1])[0]++;
                }
            }
            BigDecimal avgFirst = firstCount == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(firstSum).divide(BigDecimal.valueOf(firstCount), 2,
                    RoundingMode.HALF_UP);
            BigDecimal avgResolution = resolutionCount == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(resolutionSum).divide(BigDecimal.valueOf(resolutionCount), 2,
                    RoundingMode.HALF_UP);
            List<NamedAmountDto> byPriority = new ArrayList<>();
            for (TicketPriority p : TicketPriority.values()) {
                long[] n = priorityCounts.get(p);
                byPriority.add(new NamedAmountDto(null, p.name(), p.name(), n == null ? 0 : n[0],
                    null));
            }
            return new TicketSlaReportDto(f.dateFrom(), f.dateTo(), total, firstBreached,
                resolutionBreached, avgFirst, avgResolution, totalPaused, byPriority);
        });
    }

    // ------------------------------------------------------------------
    // Export
    // ------------------------------------------------------------------

    public ExportResultDto export(UUID tenantId, UUID actorId, ExportReportRequest req) {
        if (req == null) {
            throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
        }
        String reportCode = req.reportCode() == null ? null
            : req.reportCode().trim().toUpperCase(Locale.ROOT);
        if (reportCode == null || !REPORT_CODES.contains(reportCode)) {
            throw CrmSupport.invalidEnum("report_code", REPORT_CODES);
        }
        String format = req.format() == null || req.format().isBlank() ? "CSV"
            : req.format().trim().toUpperCase(Locale.ROOT);
        if (!"CSV".equals(format)) {
            throw CrmSupport.invalidEnum("format", List.of("CSV"));
        }
        ReportFilter filter = new ReportFilter(req.dateFrom(), req.dateTo(), req.branchId(),
            req.ownerEmployeeId(), req.pipelineId(), req.asOf());
        List<String> lines = switch (reportCode) {
            case "LEAD_FUNNEL" -> leadFunnelCsv(tenantId, actorId, filter);
            case "FORECAST" -> forecastCsv(tenantId, actorId, filter);
            case "WIN_LOSS" -> winLossCsv(tenantId, actorId, filter);
            case "SALES_PERFORMANCE" -> salesPerformanceCsv(tenantId, actorId, filter);
            case "RECEIVABLES_AGING" -> receivablesAgingCsv(tenantId, actorId, filter);
            case "CSAT" -> csatCsv(tenantId, actorId, filter);
            default -> ticketsSlaCsv(tenantId, actorId, filter);
        };
        long rowCount = Math.max(0, lines.size() - 1);
        if (rowCount > exportMaxRows) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.MAX_ROWS, exportMaxRows);
            params.put(CrmResponseKey.Json.REQUESTED_ROWS, rowCount);
            throw new ApiException(422, CrmErrorCode.CRM_EXPORT_TOO_LARGE,
                "The report export exceeds the configured row limit", params);
        }
        String token = UUID.randomUUID().toString();
        try {
            redis.value(String.class).setex(EXPORT_KEY_PREFIX + tenantId + ":" + token,
                EXPORT_TTL_SECONDS, String.join("\n", lines) + "\n");
        } catch (RuntimeException e) {
            LOG.warnf("CRM report export cache write failed (%s)", e.getClass().getSimpleName());
            throw new ApiException(503, CrmErrorCode.CRM_EXPORT_NOT_FOUND,
                "Report export storage is unavailable", Map.of());
        }
        return new ExportResultDto("/api/v1/crm/reports/export/" + token, rowCount, format,
            Instant.now());
    }

    public ReportExportDownload downloadExport(UUID tenantId, UUID actorId, String token) {
        String content;
        try {
            content = redis.value(String.class).get(EXPORT_KEY_PREFIX + tenantId + ":" + token);
        } catch (RuntimeException e) {
            content = null;
        }
        if (content == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_EXPORT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.TOKEN, String.valueOf(token)));
        }
        return new ReportExportDownload("crm-report-" + token + ".csv", content);
    }

    private List<String> leadFunnelCsv(UUID tenantId, UUID actorId, ReportFilter filter) {
        LeadFunnelReportDto report = leadFunnel(tenantId, actorId, filter);
        List<String> lines = new ArrayList<>();
        lines.add("status,count");
        for (NamedAmountDto row : report.byStatus()) {
            if (row.count() > 0) {
                lines.add(csv(row.code()) + "," + row.count());
            }
        }
        return lines;
    }

    private List<String> forecastCsv(UUID tenantId, UUID actorId, ReportFilter filter) {
        ForecastReportDto report = forecast(tenantId, actorId, filter);
        List<String> lines = new ArrayList<>();
        lines.add("group,code,name,count,amount");
        for (NamedAmountDto row : report.byStage()) {
            lines.add("STAGE," + csv(row.code()) + "," + csv(row.name()) + "," + row.count() + ","
                + plain(row.amount()));
        }
        for (NamedAmountDto row : report.byOwner()) {
            lines.add("OWNER,," + csv(row.name()) + "," + row.count() + "," + plain(row.amount()));
        }
        for (NamedAmountDto row : report.byBranch()) {
            lines.add("BRANCH,," + csv(row.name()) + "," + row.count() + "," + plain(row.amount()));
        }
        return lines;
    }

    private List<String> winLossCsv(UUID tenantId, UUID actorId, ReportFilter filter) {
        WinLossReportDto report = winLoss(tenantId, actorId, filter);
        List<String> lines = new ArrayList<>();
        lines.add("lost_reason_code,count,amount");
        for (NamedAmountDto row : report.byReason()) {
            lines.add(csv(row.code()) + "," + row.count() + "," + plain(row.amount()));
        }
        return lines;
    }

    private List<String> salesPerformanceCsv(UUID tenantId, UUID actorId, ReportFilter filter) {
        SalesPerformanceReportDto report = salesPerformance(tenantId, actorId, filter);
        List<String> lines = new ArrayList<>();
        lines.add("group,code,name,count,amount");
        for (NamedAmountDto row : report.byEmployee()) {
            lines.add("EMPLOYEE,," + csv(row.name()) + "," + row.count() + ","
                + plain(row.amount()));
        }
        for (NamedAmountDto row : report.byBranch()) {
            lines.add("BRANCH,," + csv(row.name()) + "," + row.count() + "," + plain(row.amount()));
        }
        return lines;
    }

    private List<String> receivablesAgingCsv(UUID tenantId, UUID actorId, ReportFilter filter) {
        AgingReportDto report = receivablesAging(tenantId, actorId, filter);
        List<String> lines = new ArrayList<>();
        lines.add("bucket,amount,count");
        for (AgingBucketSummaryDto bucket : report.buckets()) {
            lines.add(csv(bucket.bucket()) + "," + plain(bucket.amount()) + "," + bucket.count());
        }
        return lines;
    }

    private List<String> csatCsv(UUID tenantId, UUID actorId, ReportFilter filter) {
        CsatReportDto report = csat(tenantId, actorId, filter);
        List<String> lines = new ArrayList<>();
        lines.add("group,code,name,count,amount");
        for (NamedAmountDto row : report.distribution()) {
            lines.add("SCORE," + csv(row.code()) + ",," + row.count() + ",");
        }
        for (NamedAmountDto row : report.byEmployee()) {
            lines.add("EMPLOYEE,," + csv(row.name()) + "," + row.count() + ","
                + plain(row.amount()));
        }
        for (NamedAmountDto row : report.byBranch()) {
            lines.add("BRANCH,," + csv(row.name()) + "," + row.count() + "," + plain(row.amount()));
        }
        return lines;
    }

    private List<String> ticketsSlaCsv(UUID tenantId, UUID actorId, ReportFilter filter) {
        TicketSlaReportDto report = ticketsSla(tenantId, actorId, filter);
        List<String> lines = new ArrayList<>();
        lines.add("priority,count");
        for (NamedAmountDto row : report.byPriority()) {
            if (row.count() > 0) {
                lines.add(csv(row.code()) + "," + row.count());
            }
        }
        return lines;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static ReportFilter safe(ReportFilter filter) {
        return filter == null ? new ReportFilter(null, null, null, null, null, null) : filter;
    }

    private static BigDecimal weighted(CrmOpportunity opp, CrmPipelineStage stage) {
        if (opp.weightedAmount != null) {
            return CrmSupport.nz(opp.weightedAmount);
        }
        BigDecimal amount = CrmSupport.nz(opp.expectedAmount);
        BigDecimal pct = opp.probability != null ? opp.probability
            : (stage == null || stage.winProbability == null ? BigDecimal.ZERO
                : stage.winProbability);
        return amount.multiply(pct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    private static boolean inDateRange(Instant value, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (value == null) {
            return false;
        }
        return inDateRange(value.atZone(ZoneOffset.UTC).toLocalDate(), from, to);
    }

    private static boolean inDateRange(LocalDate date, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (date == null) {
            return false;
        }
        if (from != null && date.isBefore(from)) {
            return false;
        }
        return to == null || !date.isAfter(to);
    }

    private static String plain(BigDecimal value) {
        return value == null ? "0" : value.toPlainString();
    }

    private static String csv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
