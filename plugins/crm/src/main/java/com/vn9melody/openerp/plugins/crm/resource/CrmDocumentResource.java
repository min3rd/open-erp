package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.DocumentLinkDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.DocumentRenderResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.EmailLogDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.EmailSendResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.RenderCrmDocumentRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.ResendEmailRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.SendCrmEmailRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmDocumentDtos.SignedUrlDto;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmDocumentService;
import com.vn9melody.openerp.plugins.crm.service.CrmDocumentService.DocumentFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmDocumentService.EmailFilter;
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
import java.util.UUID;

/** Group P — Document Output & Email (DES-API §5.16). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmDocumentResource {

    @Inject CrmDocumentService service;
    @Inject CrmContextSupport ctx;

    @POST
    @Path("/documents/render")
    @RequirePermission("crm:document:output")
    public ApiResponse<DocumentRenderResultDto> render(RenderCrmDocumentRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_DOCUMENT_RENDER_SUCCESS,
            "Document rendered.", service.render(ctx.tenantId(), ctx.actorId(), request));
    }

    @POST
    @Path("/documents/email")
    @RequirePermission("crm:document:output")
    public ApiResponse<EmailSendResultDto> sendEmail(SendCrmEmailRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_DOCUMENT_EMAIL_SUCCESS,
            "Document email queued.", service.sendEmail(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/documents")
    @RequirePermission("crm:document:read")
    public ApiResponse<PagedData<DocumentLinkDto>> listDocuments(
            @QueryParam("entity_type") String entityType,
            @QueryParam("entity_id") String entityId,
            @QueryParam("document_type") String documentType,
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        DocumentFilter filter = new DocumentFilter(entityType,
            CrmSupport.parseUuid(entityId, "entity_id"), documentType,
            CrmSupport.parseDate(dateFrom, "date_from"), CrmSupport.parseDate(dateTo, "date_to"), q,
            page, size, sort, direction);
        var result = service.listDocuments(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_DOCUMENT_LIST_SUCCESS,
            "Documents retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/documents/{id}")
    @RequirePermission("crm:document:read")
    public ApiResponse<DocumentLinkDto> getDocument(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_DOCUMENT_GET_SUCCESS, "Document retrieved.",
            service.getDocument(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/documents/{id}/download-url")
    @RequirePermission("crm:document:read")
    public ApiResponse<SignedUrlDto> downloadUrl(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_DOCUMENT_DOWNLOAD_URL_SUCCESS,
            "Signed document URL issued.", service.downloadUrl(ctx.tenantId(), ctx.actorId(), id));
    }

    @GET
    @Path("/emails")
    @RequirePermission("crm:document:read")
    public ApiResponse<PagedData<EmailLogDto>> listEmails(
            @QueryParam("entity_type") String entityType,
            @QueryParam("entity_id") String entityId,
            @QueryParam("status") String status,
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        EmailFilter filter = new EmailFilter(entityType, CrmSupport.parseUuid(entityId, "entity_id"),
            status, CrmSupport.parseDate(dateFrom, "date_from"),
            CrmSupport.parseDate(dateTo, "date_to"), page, size, sort, direction);
        var result = service.listEmails(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_EMAIL_LIST_SUCCESS,
            "Emails retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/emails/{id}")
    @RequirePermission("crm:document:read")
    public ApiResponse<EmailLogDto> getEmail(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_EMAIL_GET_SUCCESS, "Email retrieved.",
            service.getEmail(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/emails/{id}/resend")
    @RequirePermission("crm:document:output")
    public ApiResponse<EmailSendResultDto> resendEmail(@PathParam("id") UUID id,
                                                       ResendEmailRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_EMAIL_RESEND_SUCCESS, "Email re-queued.",
            service.resendEmail(ctx.tenantId(), ctx.actorId(), id, request));
    }
}
