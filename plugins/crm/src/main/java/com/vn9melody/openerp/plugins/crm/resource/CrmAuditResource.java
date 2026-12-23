package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.ApprovalHistoryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.AuditBundleDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.ExportAuditRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.FieldDiffDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAuditDtos.LineageGraphDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.ExportResultDto;
import com.vn9melody.openerp.plugins.crm.service.CrmAuditQueryService;
import com.vn9melody.openerp.plugins.crm.service.CrmAuditQueryService.ApprovalFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmAuditQueryService.FieldDiffFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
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
import java.util.UUID;

/** Group O — Audit 4-layer queries, lineage, entity bundle and CSV export (DES-API §5.15). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmAuditResource {

    @Inject CrmAuditQueryService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/audit/approvals")
    @RequirePermission("crm:audit:read")
    public ApiResponse<PagedData<ApprovalHistoryDto>> approvals(
            @QueryParam("entity_type") String entityType,
            @QueryParam("entity_id") String entityId,
            @QueryParam("decision") String decision,
            @QueryParam("changed_by") String changedBy,
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        ApprovalFilter filter = new ApprovalFilter(entityType,
            CrmSupport.parseUuid(entityId, "entity_id"), decision,
            CrmSupport.parseUuid(changedBy, "changed_by"),
            CrmSupport.parseDate(dateFrom, "date_from"), CrmSupport.parseDate(dateTo, "date_to"),
            q, page, size, sort, direction);
        var result = service.approvalHistory(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_AUDIT_APPROVAL_LIST_SUCCESS,
            "Approval history retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/audit/field-diffs")
    @RequirePermission("crm:audit:read")
    public ApiResponse<PagedData<FieldDiffDto>> fieldDiffs(
            @QueryParam("entity_type") String entityType,
            @QueryParam("entity_id") String entityId,
            @QueryParam("field_name") String fieldName,
            @QueryParam("changed_by") String changedBy,
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        FieldDiffFilter filter = new FieldDiffFilter(entityType,
            CrmSupport.parseUuid(entityId, "entity_id"), fieldName,
            CrmSupport.parseUuid(changedBy, "changed_by"),
            CrmSupport.parseDate(dateFrom, "date_from"), CrmSupport.parseDate(dateTo, "date_to"),
            q, page, size, sort, direction);
        var result = service.fieldDiffs(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_AUDIT_FIELD_DIFF_LIST_SUCCESS,
            "Field diffs retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/audit/lineage")
    @RequirePermission("crm:audit:read")
    public ApiResponse<LineageGraphDto> lineage(@QueryParam("entity_type") String entityType,
                                                @QueryParam("entity_id") String entityId) {
        LineageGraphDto graph = service.lineage(ctx.tenantId(), entityType,
            CrmSupport.requireUuidText(entityId, "entity_id"));
        return ApiResponse.success(CrmErrorCode.CRM_AUDIT_LINEAGE_SUCCESS,
            "Lineage graph retrieved.", graph);
    }

    @GET
    @Path("/audit/entities/{entityType}/{entityId}")
    @RequirePermission("crm:audit:read")
    public ApiResponse<AuditBundleDto> entityBundle(@PathParam("entityType") String entityType,
                                                    @PathParam("entityId") UUID entityId) {
        return ApiResponse.success(CrmErrorCode.CRM_AUDIT_ENTITY_SUCCESS,
            "Entity audit bundle retrieved.",
            service.entityBundle(ctx.tenantId(), entityType, entityId));
    }

    @POST
    @Path("/audit/export")
    @RequirePermission("crm:audit:read")
    public ApiResponse<ExportResultDto> export(ExportAuditRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_AUDIT_EXPORT_SUCCESS, "Audit export ready.",
            service.export(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/audit/export/{token}")
    @RequirePermission("crm:audit:read")
    @Produces("text/csv")
    public Response download(@PathParam("token") String token) {
        CrmAuditQueryService.ExportDownload download = service.download(ctx.tenantId(),
            ctx.actorId(), token);
        return Response.ok(download.content(), "text/csv")
            .header("Content-Disposition", "attachment; filename=\"" + download.filename() + "\"")
            .header("Cache-Control", "no-store")
            .build();
    }
}
