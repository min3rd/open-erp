package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountAddressDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountMergeResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.AccountOrderListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ContactDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreateAccountRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreateAddressRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreateContactRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreditLimitChangeRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreditLimitChangeResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.CreditSnapshotDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.Customer360OverviewDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.MergeAccountRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReassignAccountRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReceivableLedgerEntryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReceivableSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.TicketListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.UpdateAccountRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.UpdateAddressRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.UpdateContactRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CreateActivityRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.service.CrmAccountService;
import com.vn9melody.openerp.plugins.crm.service.CrmAccountService.AccountFilter;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;
import java.util.UUID;

/** Group C — Accounts, Contacts, Addresses and Customer 360 (DES-API §5.3). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmAccountResource {

    @Inject CrmAccountService service;
    @Inject CrmContextSupport ctx;

    // ------------------------------------------------------------------
    // Accounts
    // ------------------------------------------------------------------

    @GET
    @Path("/accounts")
    @RequirePermission("crm:account:read")
    public ApiResponse<PagedData<AccountListItemDto>> list(
            @QueryParam("customer_type") String customerType,
            @QueryParam("status") String status,
            @QueryParam("owner_employee_id") String ownerEmployeeId,
            @QueryParam("branch_id") String branchId,
            @QueryParam("tier") String tier,
            @QueryParam("referrer_type") String referrerType,
            @QueryParam("referrer_employee_id") String referrerEmployeeId,
            @QueryParam("referrer_account_id") String referrerAccountId,
            @QueryParam("created_from") String createdFrom,
            @QueryParam("created_to") String createdTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        AccountFilter filter = new AccountFilter(customerType, status,
            CrmSupport.parseUuid(ownerEmployeeId, "owner_employee_id"),
            CrmSupport.parseUuid(branchId, "branch_id"), tier, referrerType,
            CrmSupport.parseUuid(referrerEmployeeId, "referrer_employee_id"),
            CrmSupport.parseUuid(referrerAccountId, "referrer_account_id"),
            CrmSupport.parseDate(createdFrom, "created_from"),
            CrmSupport.parseDate(createdTo, "created_to"), q, page, size, sort, direction);
        var result = service.list(ctx.tenantId(), filter);
        return ApiResponse.successPaged(CrmErrorCode.CRM_ACCOUNT_LIST_SUCCESS,
            "Accounts retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/accounts")
    @RequirePermission("crm:account:manage")
    public ApiResponse<AccountDetailDto> create(CreateAccountRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_CREATED, "Account created.",
            service.create(ctx.tenantId(), ctx.actorId(), request));
    }

    @GET
    @Path("/accounts/{id}")
    @RequirePermission("crm:account:read")
    public ApiResponse<AccountDetailDto> get(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_GET_SUCCESS, "Account retrieved.",
            service.get(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/accounts/{id}")
    @RequirePermission("crm:account:manage")
    public ApiResponse<AccountDetailDto> update(@PathParam("id") UUID id,
                                                UpdateAccountRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_UPDATED, "Account updated.",
            service.update(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/accounts/{id}")
    @RequirePermission("crm:account:manage")
    public ApiResponse<DeletedDto> archive(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_ARCHIVED, "Account archived.",
            service.archive(ctx.tenantId(), ctx.actorId(), id));
    }

    @GET
    @Path("/accounts/{id}/overview")
    @RequirePermission("crm:account:read")
    public ApiResponse<Customer360OverviewDto> overview(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_OVERVIEW_SUCCESS,
            "Customer 360 overview retrieved.",
            service.overview(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/accounts/{id}/merge")
    @RequirePermission("crm:account:merge")
    public ApiResponse<AccountMergeResultDto> merge(@PathParam("id") UUID id,
                                                    MergeAccountRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_MERGED, "Account merge processed.",
            service.merge(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/accounts/{id}/reassign")
    @RequirePermission("crm:account:reassign")
    public ApiResponse<AccountDetailDto> reassign(@PathParam("id") UUID id,
                                                  ReassignAccountRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_REASSIGNED, "Account reassigned.",
            service.reassign(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @POST
    @Path("/accounts/{id}/credit-limit-requests")
    @RequirePermission("crm:credit-limit:manage")
    public ApiResponse<CreditLimitChangeResultDto> creditLimitRequest(
            @PathParam("id") UUID id, CreditLimitChangeRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CREDIT_LIMIT_REQUESTED,
            "Credit limit change requested.",
            service.requestCreditLimitChange(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/accounts/{id}/credit")
    @RequirePermission("crm:credit-limit:read")
    public ApiResponse<CreditSnapshotDto> credit(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_CREDIT_SUCCESS,
            "Credit snapshot retrieved.",
            service.creditSnapshot(ctx.tenantId(), ctx.actorId(), id));
    }

    // ------------------------------------------------------------------
    // Addresses
    // ------------------------------------------------------------------

    @GET
    @Path("/accounts/{id}/addresses")
    @RequirePermission("crm:account:read")
    public ApiResponse<ListData<AccountAddressDto>> addresses(@PathParam("id") UUID id) {
        return ApiResponse.successList(CrmErrorCode.CRM_ACCOUNT_ADDRESS_LIST_SUCCESS,
            "Addresses retrieved.",
            service.listAddresses(ctx.tenantId(), ctx.actorId(), id));
    }

    @POST
    @Path("/accounts/{id}/addresses")
    @RequirePermission("crm:account:manage")
    public ApiResponse<AccountAddressDto> createAddress(@PathParam("id") UUID id,
                                                        CreateAddressRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_ADDRESS_CREATED, "Address created.",
            service.createAddress(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @PUT
    @Path("/accounts/{id}/addresses/{addressId}")
    @RequirePermission("crm:account:manage")
    public ApiResponse<AccountAddressDto> updateAddress(@PathParam("id") UUID id,
                                                        @PathParam("addressId") UUID addressId,
                                                        UpdateAddressRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_ADDRESS_UPDATED, "Address updated.",
            service.updateAddress(ctx.tenantId(), ctx.actorId(), id, addressId, request));
    }

    @DELETE
    @Path("/accounts/{id}/addresses/{addressId}")
    @RequirePermission("crm:account:manage")
    public ApiResponse<DeletedDto> deleteAddress(@PathParam("id") UUID id,
                                                 @PathParam("addressId") UUID addressId) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_ADDRESS_DELETED, "Address deleted.",
            service.deleteAddress(ctx.tenantId(), ctx.actorId(), id, addressId));
    }

    // ------------------------------------------------------------------
    // Contacts
    // ------------------------------------------------------------------

    @GET
    @Path("/accounts/{id}/contacts")
    @RequirePermission("crm:contact:read")
    public ApiResponse<PagedData<ContactDto>> contactsByAccount(
            @PathParam("id") UUID id,
            @QueryParam("q") String q,
            @QueryParam("role") String role,
            @QueryParam("is_active") Boolean isActive,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.listContactsByAccount(ctx.tenantId(), id, page, size, sort, direction,
            q, role, isActive);
        return ApiResponse.successPaged(CrmErrorCode.CRM_CONTACT_LIST_SUCCESS,
            "Contacts retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/accounts/{id}/contacts")
    @RequirePermission("crm:contact:manage")
    public ApiResponse<ContactDto> createContact(@PathParam("id") UUID id,
                                                 CreateContactRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTACT_CREATED, "Contact created.",
            service.createContact(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @GET
    @Path("/contacts")
    @RequirePermission("crm:contact:read")
    public ApiResponse<PagedData<ContactDto>> contacts(
            @QueryParam("account_id") String accountId,
            @QueryParam("role") String role,
            @QueryParam("is_active") Boolean isActive,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.listContacts(ctx.tenantId(),
            CrmSupport.parseUuid(accountId, "account_id"), role, isActive, q, page, size, sort,
            direction);
        return ApiResponse.successPaged(CrmErrorCode.CRM_CONTACT_LIST_SUCCESS,
            "Contacts retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/contacts/{id}")
    @RequirePermission("crm:contact:read")
    public ApiResponse<ContactDto> getContact(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTACT_GET_SUCCESS, "Contact retrieved.",
            service.getContact(ctx.tenantId(), ctx.actorId(), id));
    }

    @PUT
    @Path("/contacts/{id}")
    @RequirePermission("crm:contact:manage")
    public ApiResponse<ContactDto> updateContact(@PathParam("id") UUID id,
                                                 UpdateContactRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTACT_UPDATED, "Contact updated.",
            service.updateContact(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/contacts/{id}")
    @RequirePermission("crm:contact:manage")
    public ApiResponse<DeletedDto> archiveContact(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_CONTACT_ARCHIVED, "Contact archived.",
            service.archiveContact(ctx.tenantId(), ctx.actorId(), id));
    }

    // ------------------------------------------------------------------
    // Customer 360 subresources
    // ------------------------------------------------------------------

    @GET
    @Path("/accounts/{id}/orders")
    @RequirePermission("crm:sales-order:read")
    public ApiResponse<PagedData<AccountOrderListItemDto>> orders(
            @PathParam("id") UUID id,
            @QueryParam("status") String status,
            @QueryParam("created_from") String createdFrom,
            @QueryParam("created_to") String createdTo,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.orders(ctx.tenantId(), id, status,
            CrmSupport.parseDate(createdFrom, "created_from"),
            CrmSupport.parseDate(createdTo, "created_to"), page, size, sort, direction);
        return ApiResponse.successPaged(CrmErrorCode.CRM_ACCOUNT_ORDERS_SUCCESS,
            "Account orders retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/accounts/{id}/receivable-summary")
    @RequirePermission("crm:receivable:read")
    public ApiResponse<ReceivableSummaryDto> receivableSummary(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_RECEIVABLE_SUMMARY_SUCCESS,
            "Receivable summary retrieved.",
            service.receivableSummary(ctx.tenantId(), ctx.actorId(), id));
    }

    @GET
    @Path("/accounts/{id}/receivable-ledger")
    @RequirePermission("crm:receivable:read")
    public ApiResponse<PagedData<ReceivableLedgerEntryDto>> receivableLedger(
            @PathParam("id") UUID id,
            @QueryParam("entry_type") String entryType,
            @QueryParam("entry_date_from") String dateFrom,
            @QueryParam("entry_date_to") String dateTo,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.receivableLedger(ctx.tenantId(), id, entryType,
            CrmSupport.parseDate(dateFrom, "entry_date_from"),
            CrmSupport.parseDate(dateTo, "entry_date_to"), page, size, sort, direction);
        return ApiResponse.successPaged(CrmErrorCode.CRM_RECEIVABLE_LEDGER_SUCCESS,
            "Receivable ledger retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/accounts/{id}/tickets")
    @RequirePermission("crm:ticket:read")
    public ApiResponse<PagedData<TicketListItemDto>> tickets(
            @PathParam("id") UUID id,
            @QueryParam("status") String status,
            @QueryParam("priority") String priority,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.tickets(ctx.tenantId(), id, status, priority, page, size, sort,
            direction);
        return ApiResponse.successPaged(CrmErrorCode.CRM_ACCOUNT_TICKETS_SUCCESS,
            "Account tickets retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @GET
    @Path("/accounts/{id}/activities")
    @RequirePermission("crm:activity:read")
    public ApiResponse<PagedData<ActivityDto>> activities(
            @PathParam("id") UUID id,
            @QueryParam("activity_type") String activityType,
            @QueryParam("happened_from") String happenedFrom,
            @QueryParam("happened_to") String happenedTo,
            @QueryParam("q") String q,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size,
            @QueryParam("sort") String sort,
            @QueryParam("direction") String direction) {
        var result = service.activities(ctx.tenantId(), id, page, size, sort, direction,
            activityType, CrmSupport.parseDate(happenedFrom, "happened_from"),
            CrmSupport.parseDate(happenedTo, "happened_to"), q);
        return ApiResponse.successPaged(CrmErrorCode.CRM_ACCOUNT_ACTIVITY_LIST_SUCCESS,
            "Account activities retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }

    @POST
    @Path("/accounts/{id}/activities")
    @RequirePermission("crm:activity:manage")
    public ApiResponse<ActivityDto> createActivity(@PathParam("id") UUID id,
                                                   CreateActivityRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ACCOUNT_ACTIVITY_CREATED, "Activity created.",
            service.createActivity(ctx.tenantId(), ctx.actorId(), id, request));
    }
}
