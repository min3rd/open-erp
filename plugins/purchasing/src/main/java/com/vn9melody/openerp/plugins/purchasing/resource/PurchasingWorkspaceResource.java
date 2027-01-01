package com.vn9melody.openerp.plugins.purchasing.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingSupport;
import com.vn9melody.openerp.plugins.purchasing.dto.PurchasingDtos.*;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingExecutionAndApService;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingStarterPackService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Blocking
@Path("/api/v1/purchasing")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PurchasingWorkspaceResource {

    @Inject PurchasingStarterPackService starter;
    @Inject PurchasingExecutionAndApService execAp;

    @GET @Path("/overview") @RequirePermission("purchasing:workspace:read")
    public ApiResponse<OverviewDto> overview() {
        return ApiResponse.success(PurchasingErrorCode.OK_OVERVIEW,
                "Purchasing overview retrieved.", starter.getOverview());
    }

    @GET @Path("/audit/{entityType}/{entityId}") @RequirePermission("purchasing:audit:read")
    public ApiResponse<AuditFourLayerDto> audit(
            @PathParam("entityType") String entityType, @PathParam("entityId") UUID entityId) {
        return ApiResponse.success(PurchasingErrorCode.OK_AUDIT_SUCCESS,
                "Audit trail retrieved.", execAp.getAudit(entityType, entityId));
    }

    @GET @Path("/settings/policy") @RequirePermission("purchasing:settings:manage")
    public ApiResponse<PolicyDto> getPolicy() {
        return ApiResponse.success(PurchasingErrorCode.OK_POLICY_SUCCESS,
                "Policy retrieved.", starter.getPolicy());
    }

    @PUT @Path("/settings/policy") @RequirePermission("purchasing:settings:manage")
    public ApiResponse<PolicyDto> savePolicy(PolicyDto req) {
        return ApiResponse.success(PurchasingErrorCode.OK_POLICY_SUCCESS,
                "Policy updated.", starter.savePolicy(req));
    }

    @GET @Path("/settings/readiness") @RequirePermission("purchasing:settings:manage")
    public ApiResponse<ReadinessDto> readiness() {
        return ApiResponse.success(PurchasingErrorCode.OK_READINESS_SUCCESS,
                "SME readiness retrieved.", starter.getReadiness());
    }

    @POST @Path("/settings/bootstrap-defaults") @RequirePermission("purchasing:settings:manage")
    public ApiResponse<BootstrapResultDto> bootstrapDefaults() {
        return ApiResponse.success(PurchasingErrorCode.OK_DEFAULTS_BOOTSTRAPPED,
                "Defaults bootstrapped.", starter.bootstrapDefaults());
    }

    @POST @Path("/settings/demo-data/seed") @RequirePermission("purchasing:settings:manage")
    public ApiResponse<DemoDataResultDto> seedDemo() {
        return ApiResponse.success(PurchasingErrorCode.OK_DEMO_SEEDED,
                "Demo data seeded.", starter.seedDemoData());
    }

    @POST @Path("/settings/demo-data/reset") @RequirePermission("purchasing:settings:manage")
    public ApiResponse<DemoDataResultDto> resetDemo(DemoResetReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_DEMO_RESET,
                "Demo data reset.", starter.resetDemoData(req));
    }

    @POST @Path("/documents/{entityType}/{entityId}/render") @RequirePermission("purchasing:doc:output")
    public ApiResponse<DocOutputResultDto> renderDoc(
            @PathParam("entityType") String entityType, @PathParam("entityId") UUID entityId,
            @QueryParam("format") String format) {
        return ApiResponse.success(PurchasingErrorCode.OK_DOC_OUTPUT,
                "Document rendered.", starter.renderDocument(entityType, entityId, format));
    }

    @GET @Path("/forms/{entityType}/schema") @RequirePermission("purchasing:workspace:read")
    public ApiResponse<FormSchemaDto> getFormSchema(
            @PathParam("entityType") String entityType,
            @QueryParam("branch_id") String branchId) {
        return ApiResponse.success(PurchasingErrorCode.OK_OVERVIEW,
                "Form schema retrieved.",
                starter.getFormSchema(entityType, PurchasingSupport.parseUuid(branchId, "branch_id")));
    }

    @POST @Path("/documents/{entityType}/{entityId}/email") @RequirePermission("purchasing:doc:output")
    public ApiResponse<DocEmailResultDto> sendDocEmail(
            @PathParam("entityType") String entityType, @PathParam("entityId") UUID entityId,
            DocEmailReq req) {
        return ApiResponse.success(PurchasingErrorCode.OK_DOC_OUTPUT,
                "Document email queued.", starter.sendDocumentEmail(entityType, entityId, req));
    }

    @GET @Path("/documents/{snapshotId}/download-url") @RequirePermission("purchasing:doc:output")
    public ApiResponse<DocDownloadUrlDto> downloadUrl(@PathParam("snapshotId") UUID snapshotId) {
        return ApiResponse.success(PurchasingErrorCode.OK_DOC_OUTPUT,
                "Signed download URL issued.", starter.getDocumentDownloadUrl(snapshotId));
    }
}
