package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** CRM Report DTO records (DES-API-S14-001 §5.13, TASK-809). */
public final class CrmReportDtos {
    private CrmReportDtos() {}

    public record NamedAmountDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.COUNT) long count,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount) {}

    public record LeadFunnelReportDto(
            @JsonProperty(CrmResponseKey.Json.DATE_FROM) LocalDate dateFrom,
            @JsonProperty(CrmResponseKey.Json.DATE_TO) LocalDate dateTo,
            @JsonProperty(CrmResponseKey.Json.TOTAL_LEADS) long totalLeads,
            @JsonProperty(CrmResponseKey.Json.NEW) long newCount,
            @JsonProperty(CrmResponseKey.Json.CONTACTED) long contacted,
            @JsonProperty(CrmResponseKey.Json.QUALIFIED) long qualified,
            @JsonProperty(CrmResponseKey.Json.UNQUALIFIED) long unqualified,
            @JsonProperty(CrmResponseKey.Json.CONVERTED) long converted,
            @JsonProperty(CrmResponseKey.Json.RECLAIMED) long reclaimed,
            @JsonProperty(CrmResponseKey.Json.CONVERSION_RATE) BigDecimal conversionRate,
            @JsonProperty(CrmResponseKey.Json.BY_STATUS) List<NamedAmountDto> byStatus) {}

    public record ForecastReportDto(
            @JsonProperty(CrmResponseKey.Json.DATE_FROM) LocalDate dateFrom,
            @JsonProperty(CrmResponseKey.Json.DATE_TO) LocalDate dateTo,
            @JsonProperty(CrmResponseKey.Json.TOTAL_EXPECTED) BigDecimal totalExpected,
            @JsonProperty(CrmResponseKey.Json.TOTAL_WEIGHTED) BigDecimal totalWeighted,
            @JsonProperty(CrmResponseKey.Json.OPEN_COUNT) long openCount,
            @JsonProperty(CrmResponseKey.Json.BY_STAGE) List<NamedAmountDto> byStage,
            @JsonProperty(CrmResponseKey.Json.BY_OWNER) List<NamedAmountDto> byOwner,
            @JsonProperty(CrmResponseKey.Json.BY_BRANCH) List<NamedAmountDto> byBranch) {}

    public record WinLossReportDto(
            @JsonProperty(CrmResponseKey.Json.DATE_FROM) LocalDate dateFrom,
            @JsonProperty(CrmResponseKey.Json.DATE_TO) LocalDate dateTo,
            @JsonProperty(CrmResponseKey.Json.WON_COUNT) long wonCount,
            @JsonProperty(CrmResponseKey.Json.LOST_COUNT) long lostCount,
            @JsonProperty(CrmResponseKey.Json.WIN_RATE) BigDecimal winRate,
            @JsonProperty(CrmResponseKey.Json.TOTAL_DEAL_VALUE) BigDecimal totalDealValue,
            @JsonProperty(CrmResponseKey.Json.BY_REASON) List<NamedAmountDto> byReason) {}

    public record SalesPerformanceReportDto(
            @JsonProperty(CrmResponseKey.Json.DATE_FROM) LocalDate dateFrom,
            @JsonProperty(CrmResponseKey.Json.DATE_TO) LocalDate dateTo,
            @JsonProperty(CrmResponseKey.Json.TOTAL_ORDERS) long totalOrders,
            @JsonProperty(CrmResponseKey.Json.TOTAL_DELIVERED_AMOUNT) BigDecimal totalDeliveredAmount,
            @JsonProperty(CrmResponseKey.Json.TOTAL_REVENUE) BigDecimal totalRevenue,
            @JsonProperty(CrmResponseKey.Json.BY_EMPLOYEE) List<NamedAmountDto> byEmployee,
            @JsonProperty(CrmResponseKey.Json.BY_BRANCH) List<NamedAmountDto> byBranch) {}

    public record AgingReportDto(
            @JsonProperty(CrmResponseKey.Json.AS_OF) LocalDate asOf,
            @JsonProperty(CrmResponseKey.Json.TOTAL_OUTSTANDING) BigDecimal totalOutstanding,
            @JsonProperty(CrmResponseKey.Json.TOTAL_OVERDUE) BigDecimal totalOverdue,
            @JsonProperty(CrmResponseKey.Json.TOTAL_CUSTOMERS) long totalCustomers,
            @JsonProperty(CrmResponseKey.Json.BUCKETS) List<CrmArDtos.AgingBucketSummaryDto> buckets) {}

    public record CsatReportDto(
            @JsonProperty(CrmResponseKey.Json.DATE_FROM) LocalDate dateFrom,
            @JsonProperty(CrmResponseKey.Json.DATE_TO) LocalDate dateTo,
            @JsonProperty(CrmResponseKey.Json.CSAT_ENABLED) Boolean csatEnabled,
            @JsonProperty(CrmResponseKey.Json.RESPONSES_COUNT) long responsesCount,
            @JsonProperty(CrmResponseKey.Json.RESPONDED_COUNT) long respondedCount,
            @JsonProperty(CrmResponseKey.Json.AVERAGE_SCORE) BigDecimal averageScore,
            @JsonProperty(CrmResponseKey.Json.RESPONSE_RATE) BigDecimal responseRate,
            @JsonProperty(CrmResponseKey.Json.DISTRIBUTION) List<NamedAmountDto> distribution,
            @JsonProperty(CrmResponseKey.Json.BY_EMPLOYEE) List<NamedAmountDto> byEmployee,
            @JsonProperty(CrmResponseKey.Json.BY_BRANCH) List<NamedAmountDto> byBranch) {}

    public record TicketSlaReportDto(
            @JsonProperty(CrmResponseKey.Json.DATE_FROM) LocalDate dateFrom,
            @JsonProperty(CrmResponseKey.Json.DATE_TO) LocalDate dateTo,
            @JsonProperty(CrmResponseKey.Json.TOTAL_TICKETS) long totalTickets,
            @JsonProperty(CrmResponseKey.Json.FIRST_RESPONSE_BREACHED) long firstResponseBreached,
            @JsonProperty(CrmResponseKey.Json.RESOLUTION_BREACHED) long resolutionBreached,
            @JsonProperty(CrmResponseKey.Json.AVG_FIRST_RESPONSE_SECONDS) BigDecimal avgFirstResponseSeconds,
            @JsonProperty(CrmResponseKey.Json.AVG_RESOLUTION_SECONDS) BigDecimal avgResolutionSeconds,
            @JsonProperty(CrmResponseKey.Json.TOTAL_PAUSED_SECONDS) long totalPausedSeconds,
            @JsonProperty(CrmResponseKey.Json.BY_PRIORITY) List<NamedAmountDto> byPriority) {}

    public record ExportReportRequest(
            @JsonProperty(CrmResponseKey.Json.REPORT_CODE) String reportCode,
            @JsonProperty(CrmResponseKey.Json.DATE_FROM) LocalDate dateFrom,
            @JsonProperty(CrmResponseKey.Json.DATE_TO) LocalDate dateTo,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.PIPELINE_ID) UUID pipelineId,
            @JsonProperty(CrmResponseKey.Json.AS_OF) LocalDate asOf,
            @JsonProperty(CrmResponseKey.Json.FORMAT) String format) {}
}
