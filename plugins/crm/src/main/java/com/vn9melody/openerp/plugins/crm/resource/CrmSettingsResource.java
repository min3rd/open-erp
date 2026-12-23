package com.vn9melody.openerp.plugins.crm.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmFormDtos.FormSchemaDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmFormDtos.FormSnapshotDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.CreateAssignmentRuleRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.CreateDuplicateRuleRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.CreateSlaPolicyRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.CrmTenantSettingsDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.DuplicateRuleDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.LeadAssignmentRuleDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.SlaPolicyDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.UpdateAssignmentRuleRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.UpdateDuplicateRuleRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.UpdateSettingsRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSettingsDtos.UpdateSlaPolicyRequest;
import com.vn9melody.openerp.plugins.crm.service.CrmContextSupport;
import com.vn9melody.openerp.plugins.crm.service.CrmFormService;
import com.vn9melody.openerp.plugins.crm.service.CrmSettingsService;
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
import java.util.UUID;

/** Group N — Settings (US-24), assignment/duplicate/SLA rules and forms (DES-API §5.14). */
@Blocking
@Path("/api/v1/crm")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CrmSettingsResource {

    @Inject CrmSettingsService settingsService;
    @Inject CrmFormService formService;
    @Inject CrmContextSupport ctx;

    // ------------------------------------------------------------------
    // Tenant settings
    // ------------------------------------------------------------------

    @GET
    @Path("/settings")
    @RequirePermission("crm:settings:read")
    public ApiResponse<CrmTenantSettingsDto> getSettings() {
        return ApiResponse.success(CrmErrorCode.CRM_SETTINGS_GET_SUCCESS,
            "Tenant settings retrieved.", settingsService.getSettings(ctx.tenantId()));
    }

    @PUT
    @Path("/settings")
    @RequirePermission("crm:settings:manage")
    public ApiResponse<CrmTenantSettingsDto> updateSettings(UpdateSettingsRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SETTINGS_UPDATED, "Tenant settings updated.",
            settingsService.updateSettings(ctx.tenantId(), ctx.actorId(), request));
    }

    // ------------------------------------------------------------------
    // Lead assignment rules
    // ------------------------------------------------------------------

    @GET
    @Path("/settings/lead-assignment-rules")
    @RequirePermission("crm:settings:read")
    public ApiResponse<ListData<LeadAssignmentRuleDto>> listAssignmentRules() {
        return ApiResponse.successList(CrmErrorCode.CRM_ASSIGNMENT_RULE_LIST_SUCCESS,
            "Lead assignment rules retrieved.", settingsService.listAssignmentRules(ctx.tenantId()));
    }

    @POST
    @Path("/settings/lead-assignment-rules")
    @RequirePermission("crm:settings:manage")
    public ApiResponse<LeadAssignmentRuleDto> createAssignmentRule(
            CreateAssignmentRuleRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ASSIGNMENT_RULE_CREATED,
            "Lead assignment rule created.",
            settingsService.createAssignmentRule(ctx.tenantId(), ctx.actorId(), request));
    }

    @PUT
    @Path("/settings/lead-assignment-rules/{id}")
    @RequirePermission("crm:settings:manage")
    public ApiResponse<LeadAssignmentRuleDto> updateAssignmentRule(
            @PathParam("id") UUID id, UpdateAssignmentRuleRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_ASSIGNMENT_RULE_UPDATED,
            "Lead assignment rule updated.",
            settingsService.updateAssignmentRule(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/settings/lead-assignment-rules/{id}")
    @RequirePermission("crm:settings:manage")
    public ApiResponse<DeletedDto> deleteAssignmentRule(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_ASSIGNMENT_RULE_DELETED,
            "Lead assignment rule deleted.",
            settingsService.deleteAssignmentRule(ctx.tenantId(), ctx.actorId(), id));
    }

    // ------------------------------------------------------------------
    // Duplicate rules
    // ------------------------------------------------------------------

    @GET
    @Path("/settings/duplicate-rules")
    @RequirePermission("crm:settings:read")
    public ApiResponse<ListData<DuplicateRuleDto>> listDuplicateRules() {
        return ApiResponse.successList(CrmErrorCode.CRM_DUPLICATE_RULE_LIST_SUCCESS,
            "Duplicate rules retrieved.", settingsService.listDuplicateRules(ctx.tenantId()));
    }

    @POST
    @Path("/settings/duplicate-rules")
    @RequirePermission("crm:settings:manage")
    public ApiResponse<DuplicateRuleDto> createDuplicateRule(CreateDuplicateRuleRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_DUPLICATE_RULE_CREATED,
            "Duplicate rule created.",
            settingsService.createDuplicateRule(ctx.tenantId(), ctx.actorId(), request));
    }

    @PUT
    @Path("/settings/duplicate-rules/{id}")
    @RequirePermission("crm:settings:manage")
    public ApiResponse<DuplicateRuleDto> updateDuplicateRule(@PathParam("id") UUID id,
                                                             UpdateDuplicateRuleRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_DUPLICATE_RULE_UPDATED,
            "Duplicate rule updated.",
            settingsService.updateDuplicateRule(ctx.tenantId(), ctx.actorId(), id, request));
    }

    // ------------------------------------------------------------------
    // SLA policies
    // ------------------------------------------------------------------

    @GET
    @Path("/settings/sla-policies")
    @RequirePermission("crm:sla:read")
    public ApiResponse<ListData<SlaPolicyDto>> listSlaPolicies() {
        return ApiResponse.successList(CrmErrorCode.CRM_SLA_POLICY_LIST_SUCCESS,
            "SLA policies retrieved.", settingsService.listSlaPolicies(ctx.tenantId()));
    }

    @POST
    @Path("/settings/sla-policies")
    @RequirePermission("crm:sla:manage")
    public ApiResponse<SlaPolicyDto> createSlaPolicy(CreateSlaPolicyRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SLA_POLICY_CREATED, "SLA policy created.",
            settingsService.createSlaPolicy(ctx.tenantId(), ctx.actorId(), request));
    }

    @PUT
    @Path("/settings/sla-policies/{id}")
    @RequirePermission("crm:sla:manage")
    public ApiResponse<SlaPolicyDto> updateSlaPolicy(@PathParam("id") UUID id,
                                                     UpdateSlaPolicyRequest request) {
        return ApiResponse.success(CrmErrorCode.CRM_SLA_POLICY_UPDATED, "SLA policy updated.",
            settingsService.updateSlaPolicy(ctx.tenantId(), ctx.actorId(), id, request));
    }

    @DELETE
    @Path("/settings/sla-policies/{id}")
    @RequirePermission("crm:sla:manage")
    public ApiResponse<DeletedDto> deleteSlaPolicy(@PathParam("id") UUID id) {
        return ApiResponse.success(CrmErrorCode.CRM_SLA_POLICY_DELETED, "SLA policy deleted.",
            settingsService.deleteSlaPolicy(ctx.tenantId(), ctx.actorId(), id));
    }

    // ------------------------------------------------------------------
    // Forms
    // ------------------------------------------------------------------

    @GET
    @Path("/forms/{entityType}/schema")
    @RequirePermission("crm:workspace:read")
    public ApiResponse<FormSchemaDto> formSchema(@PathParam("entityType") String entityType,
                                                 @QueryParam("branch_id") String branchId) {
        return ApiResponse.success(CrmErrorCode.CRM_FORM_SCHEMA_SUCCESS, "Form schema retrieved.",
            formService.schema(ctx.tenantId(), ctx.actorId(), entityType,
                CrmSupport.parseUuid(branchId, "branch_id")));
    }

    @GET
    @Path("/forms/snapshots")
    @RequirePermission("crm:workspace:read")
    public ApiResponse<PagedData<FormSnapshotDto>> formSnapshots(
            @QueryParam("entity_type") String entityType,
            @QueryParam("entity_id") String entityId,
            @QueryParam("page") int page,
            @QueryParam("size") Integer size) {
        var result = formService.snapshots(ctx.tenantId(), ctx.actorId(), entityType,
            CrmSupport.parseUuid(entityId, "entity_id"), page, size);
        return ApiResponse.successPaged(CrmErrorCode.CRM_FORM_SNAPSHOT_LIST_SUCCESS,
            "Form snapshots retrieved.", result.items(), result.page(), result.size(),
            result.totalItems());
    }
}
