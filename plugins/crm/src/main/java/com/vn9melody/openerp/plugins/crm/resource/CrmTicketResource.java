package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.AssignTicketRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.ChangeTicketStatusRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.CloseTicketRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.CreateTicketRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.CsatResponseDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.SendCsatRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.SubmitCsatRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.TicketDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.TicketListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.TicketSlaEventDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmTicketDtos.UpdateTicketRequest;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmTicketService;
import com.vn9melody.openerp.plugins.crm.service.CrmTicketService.CsatFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmTicketService.TicketFilter;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

/** Group K — Support Tickets, SLA & CSAT (DES-API §5.11). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmTicketResource {

    @Inject CrmTicketService service;
    @Inject CrmContextSupport ctx;

    @GET
    @Path("/tickets")
    @RequirePermission("crm:ticket:read")
    public ApiResponse<PagedData<TicketListItemDto>> list(
            @QueryParam("status") String status,
            @QueryParam("priority") String priority,
            @QueryParam("sla_state") String slaState,
            @QueryParam("assignee_employee_id") String assigneeEmployeeId,
            @QueryParam("account_id") String accountId,
            @QueryParam("branch_id") String branchId,
            @QueryParam("created_at_from") String createdFrom,
            @QueryParam("created_at_to") String createdTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        TicketFilter filter = new TicketFilter(status, priority, slaState,
            CrmSupport.parseUuid(assigneeEmployeeId, "assignee_employee_id"),
            CrmSupport.parseUuid(accountId, "account_id"),
            CrmSupport.parseUuid(branchId, "branch_id"),
            CrmSupport.parseDate(createdFrom, "created_at_from"),
            CrmSupport.parseDate(createdTo, "created_at_to"), q, page, size, sort, direction);
        var result = service.list(ctx.tenantId(), ctx.actorId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_TICKET_LIST_SUCCESS,
            "Tickets retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/tickets")
    @RequirePermission("crm:ticket:manage")
    public ApiResponse<TicketDetailDto> create(CreateTicketRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_TICKET_CREATED, "Ticket created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/tickets/{id}")
    @RequirePermission("crm:ticket:read")
    public ApiResponse<TicketDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_TICKET_GET_SUCCESS, "Ticket retrieved.",
            service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/tickets/{id}")
    @RequirePermission("crm:ticket:manage")
    public ApiResponse<TicketDetailDto> update(@PathParam("id") UUID id,
                                               UpdateTicketRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_TICKET_UPDATED, "Ticket updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/tickets/{id}/assign")
    @RequirePermission("crm:ticket:assign")
    public ApiResponse<TicketDetailDto> assign(@PathParam("id") UUID id,
                                               AssignTicketRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_TICKET_ASSIGNED, "Ticket assigned.",
            service.assign(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/tickets/{id}/status")
    @RequirePermission("crm:ticket:manage")
    public ApiResponse<TicketDetailDto> changeStatus(@PathParam("id") UUID id,
                                                     ChangeTicketStatusRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_TICKET_STATUS_UPDATED,
            "Ticket status updated.",
            service.changeStatus(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/tickets/{id}/close")
    @RequirePermission("crm:ticket:close")
    public ApiResponse<TicketDetailDto> close(@PathParam("id") UUID id,
                                              CloseTicketRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_TICKET_CLOSED, "Ticket closed.",
            service.close(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/tickets/{id}/sla-events")
    @RequirePermission("crm:ticket:read")
    public ApiResponse<PagedData<TicketSlaEventDto>> slaEvents(@PathParam("id") UUID id,
                                                               @QueryParam("page") int page,
                                                               @QueryParam("size") Integer size) {
        var result = service.slaEventPage(ctx.tenantId(), id, page, size);
        return ApiResponse.successPaged(CrmErrorCode.CRM_TICKET_SLA_EVENT_LIST_SUCCESS,
            "Ticket SLA events retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/tickets/{id}/csat")
    @RequirePermission("crm:csat:read")
    public ApiResponse<ListData<CsatResponseDto>> csat(@PathParam("id") UUID id) {
        return ApiResponse.successList(CrmErrorCode.CRM_TICKET_CSAT_LIST_SUCCESS,
            "Ticket CSAT responses retrieved.", service.csatOfTicket(ctx.tenantId(), id));
    }

    @POST
    @Path("/tickets/{id}/csat/send")
    @RequirePermission("crm:csat:manage")
    public ApiResponse<CsatResponseDto> sendCsat(@PathParam("id") UUID id,
                                                 SendCsatRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CSAT_SENT, "CSAT survey sent.",
            service.sendCsat(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/csat/{id}/responses")
    @RequirePermission("crm:csat:manage")
    public ApiResponse<CsatResponseDto> submitCsat(@PathParam("id") UUID id,
                                                   SubmitCsatRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CSAT_RESPONSE_SUBMITTED,
            "CSAT response recorded.", service.submitCsat(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/csat/responses")
    @RequirePermission("crm:csat:read")
    public ApiResponse<PagedData<CsatResponseDto>> listCsat(
            @QueryParam("status") String status,
            @QueryParam("account_id") String accountId,
            @QueryParam("ticket_id") String ticketId,
            @QueryParam("date_from") String dateFrom,
            @QueryParam("date_to") String dateTo,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        CsatFilter filter = new CsatFilter(status, CrmSupport.parseUuid(accountId, "account_id"),
            CrmSupport.parseUuid(ticketId, "ticket_id"), CrmSupport.parseDate(dateFrom, "date_from"),
            CrmSupport.parseDate(dateTo, "date_to"), page, size, sort, direction);
        var result = service.listCsat(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_CSAT_LIST_SUCCESS,
            "CSAT responses retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }
}
