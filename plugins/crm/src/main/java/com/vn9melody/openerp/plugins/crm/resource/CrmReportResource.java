package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.ExportResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.AgingReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.CsatReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.ExportReportRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.ForecastReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.LeadFunnelReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.SalesPerformanceReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.TicketSlaReportDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.WinLossReportDto;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmReportService;
import com.vn9melody.openerp.plugins.crm.service.CrmReportService.ReportFilter;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Group M — Reports and export (DES-API §5.13). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmReportResource {

    @Inject CrmReportService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/reports/lead-funnel")
    @RequirePermission("crm:report:read")
    public ApiResponse<LeadFunnelReportDto> leadFunnel(
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("branch_id") String branchId,
            @QueryParam("owner_employee_id") String ownerEmployeeId) {
        ReportFilter filter = filter(dateFrom, dateTo, branchId, ownerEmployeeId, null, null);
        return ApiResponse.success(CrmErrorCode.CRM_REPORT_LEAD_FUNNEL_SUCCESS,
            "Lead funnel report retrieved.",
            service.leadFunnel(ctx.tenantId(), ctx.actorId(), filter));
    }

    @GET
    @Path("/reports/forecast")
    @RequirePermission("crm:report:read")
    public ApiResponse<ForecastReportDto> forecast(
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("branch_id") String branchId,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("pipeline_id") String pipelineId) {
        ReportFilter filter = filter(dateFrom, dateTo, branchId, ownerEmployeeId, pipelineId, null);
        return ApiResponse.success(CrmErrorCode.CRM_REPORT_FORECAST_SUCCESS,
            "Forecast report retrieved.",
            service.forecast(ctx.tenantId(), ctx.actorId(), filter));
    }

    @GET
    @Path("/reports/win-loss")
    @RequirePermission("crm:report:read")
    public ApiResponse<WinLossReportDto> winLoss(
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("branch_id") String branchId,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("pipeline_id") String pipelineId) {
        ReportFilter filter = filter(dateFrom, dateTo, branchId, ownerEmployeeId, pipelineId, null);
        return ApiResponse.success(CrmErrorCode.CRM_REPORT_WIN_LOSS_SUCCESS,
            "Win-loss report retrieved.",
            service.winLoss(ctx.tenantId(), ctx.actorId(), filter));
    }

    @GET
    @Path("/reports/sales-performance")
    @RequirePermission("crm:report:read")
    public ApiResponse<SalesPerformanceReportDto> salesPerformance(
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("branch_id") String branchId,
            @QueryParam("owner_employee_id") String ownerEmployeeId) {
        ReportFilter filter = filter(dateFrom, dateTo, branchId, ownerEmployeeId, null, null);
        return ApiResponse.success(CrmErrorCode.CRM_REPORT_SALES_PERFORMANCE_SUCCESS,
            "Sales performance report retrieved.",
            service.salesPerformance(ctx.tenantId(), ctx.actorId(), filter));
    }

    @GET
    @Path("/reports/receivables-aging")
    @RequirePermission("crm:report:read")
    public ApiResponse<AgingReportDto> receivablesAging(
            @QueryParam("as_of") String asOf,
            @QueryParam("branch_id") String branchId) {
        ReportFilter filter = new ReportFilter(null, null, CrmSupport.parseUuid(branchId,
            "branch_id"), null, null, CrmSupport.parseDate(asOf, "as_of"));
        return ApiResponse.success(CrmErrorCode.CRM_REPORT_RECEIVABLES_AGING_SUCCESS,
            "Receivables aging report retrieved.",
            service.receivablesAging(ctx.tenantId(), ctx.actorId(), filter));
    }

    @GET
    @Path("/reports/csat")
    @RequirePermission("crm:report:read")
    public ApiResponse<CsatReportDto> csat(
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("branch_id") String branchId,
            @QueryParam("owner_employee_id") String ownerEmployeeId) {
        ReportFilter filter = filter(dateFrom, dateTo, branchId, ownerEmployeeId, null, null);
        return ApiResponse.success(CrmErrorCode.CRM_REPORT_CSAT_SUCCESS,
            "CSAT report retrieved.", service.csat(ctx.tenantId(), ctx.actorId(), filter));
    }

    @GET
    @Path("/reports/tickets-sla")
    @RequirePermission("crm:report:read")
    public ApiResponse<TicketSlaReportDto> ticketsSla(
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("branch_id") String branchId,
            @QueryParam("owner_employee_id") String ownerEmployeeId) {
        ReportFilter filter = filter(dateFrom, dateTo, branchId, ownerEmployeeId, null, null);
        return ApiResponse.success(CrmErrorCode.CRM_REPORT_TICKETS_SLA_SUCCESS,
            "Ticket SLA report retrieved.",
            service.ticketsSla(ctx.tenantId(), ctx.actorId(), filter));
    }

    @POST
    @Path("/reports/export")
    @RequirePermission("crm:report:export")
    public ApiResponse<ExportResultDto> export(ExportReportRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_REPORT_EXPORT_SUCCESS,
            "Report export ready.", service.export(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/reports/export/{token}")
    @RequirePermission("crm:report:export")
    @Produces("text/csv")
    public Response download(@PathParam("token") String token) {
        CrmReportService.ReportExportDownload download = service.downloadExport(ctx.tenantId(),
            ctx.actorId(), token);
        return Response.ok(download.content(), "text/csv")
            .header("Content-Disposition", "attachment; filename=\"" + download.filename() + "\"")
            .header("Cache-Control", "no-store")
            .build();
    }

    private static ReportFilter filter(String dateFrom, String dateTo, String branchId,
                                       String ownerEmployeeId, String pipelineId, String asOf) {
        return new ReportFilter(CrmSupport.parseDate(dateFrom, "date_from"),
            CrmSupport.parseDate(dateTo, "date_to"), CrmSupport.parseUuid(branchId, "branch_id"),
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseUuid(pipelineId, "pipeline_id"), CrmSupport.parseDate(asOf, "as_of"));
    }
}
