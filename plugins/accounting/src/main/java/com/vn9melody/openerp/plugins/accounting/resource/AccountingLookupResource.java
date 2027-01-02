package com.vn9melody.openerp.plugins.accounting.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.service.AccountingLookupService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

@Blocking
@Path("/api/v1/accounting")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountingLookupResource {

    @Inject AccountingLookupService lookups;

    @GET @Path("/lookups/module-links") @RequirePermission("accounting:workspace:read")
    public ApiResponse<ListResult<ModuleLinkDto>> moduleLinks() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Module links listed.",
                new ListResult<>(lookups.listModuleLinks()));
    }

    @GET @Path("/lookups/partners") @RequirePermission("accounting:workspace:read")
    public ApiResponse<ListResult<PartnerLookupDto>> partners(
            @QueryParam("type") String type, @QueryParam("q") String q) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Partners listed.",
                new ListResult<>(lookups.listPartners(type, q)));
    }

    @GET @Path("/lookups/employees") @RequirePermission("accounting:workspace:read")
    public ApiResponse<ListResult<EmployeeLookupDto>> employees(@QueryParam("q") String q) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Employees listed.",
                new ListResult<>(lookups.listEmployees(q)));
    }

    @GET @Path("/lookups/branches") @RequirePermission("accounting:workspace:read")
    public ApiResponse<ListResult<OrgOptionDto>> branches() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Branches listed.",
                new ListResult<>(lookups.listBranches()));
    }

    @GET @Path("/lookups/departments") @RequirePermission("accounting:workspace:read")
    public ApiResponse<ListResult<OrgOptionDto>> departments() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Departments listed.",
                new ListResult<>(lookups.listDepartments()));
    }

    @GET @Path("/lookups/catalog/{typeCode}") @RequirePermission("accounting:workspace:read")
    public ApiResponse<ListResult<CatalogOptionDto>> catalogOptions(
            @PathParam("typeCode") String typeCode, @QueryParam("q") String q) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Catalog options listed.",
                new ListResult<>(lookups.listCatalogOptions(typeCode, q)));
    }

    @POST @Path("/ar-ap/sync-sources") @RequirePermission("accounting:arap:manage")
    public ApiResponse<ArApSyncResultDto> syncSources() {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "Open items synced from CRM and Purchasing.",
                lookups.syncOpenItemsFromSources());
    }
}
