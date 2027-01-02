package com.vn9melody.openerp.plugins.accounting.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingSupport;
import com.vn9melody.openerp.plugins.accounting.dto.AccountingDtos.*;
import com.vn9melody.openerp.plugins.accounting.service.AccountingFsAndIpoService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

@Blocking
@Path("/api/v1/accounting")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountingFsIpoResource {

    @Inject AccountingFsAndIpoService svc;

    @GET @Path("/fs-dossiers") @RequirePermission("accounting:fs:read")
    public ApiResponse<PageResult<FsDossierDto>> listDossiers(
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") Integer size) {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "FS dossiers listed.",
                svc.listDossiers(AccountingSupport.page(page), AccountingSupport.size(size)));
    }

    @POST @Path("/fs-dossiers") @RequirePermission("accounting:fs:manage")
    public ApiResponse<FsDossierDto> createDossier(FsDossierCreateReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "FS dossier created.", svc.createDossier(req));
    }

    @GET @Path("/fs-dossiers/{id}") @RequirePermission("accounting:fs:read")
    public ApiResponse<FsDossierDto> getDossier(@PathParam("id") UUID id) {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "FS dossier retrieved.", svc.getDossier(id));
    }

    @PUT @Path("/fs-dossiers/{id}/notes/{noteCode}") @RequirePermission("accounting:fs:manage")
    public ApiResponse<FsNoteDto> updateNote(@PathParam("id") UUID id, @PathParam("noteCode") String noteCode, FsNoteUpdateReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "FS note updated.", svc.updateNote(id, noteCode, req));
    }

    @POST @Path("/fs-dossiers/{id}/approve") @RequirePermission("accounting:fs:approve")
    public ApiResponse<FsDossierDto> approveDossier(@PathParam("id") UUID id) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "FS dossier approved.", svc.approveDossier(id));
    }

    @POST @Path("/fs-dossiers/{id}/adjustments") @RequirePermission("accounting:audit-adj:create")
    public ApiResponse<AuditAdjDto> createAdj(@PathParam("id") UUID id, AuditAdjReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Audit adjustment created.", svc.createAuditAdj(id, req));
    }

    @POST @Path("/fs-dossiers/{id}/adjustments/{adjId}/decide") @RequirePermission("accounting:audit-adj:approve")
    public ApiResponse<AuditAdjDto> decideAdj(@PathParam("id") UUID id, @PathParam("adjId") UUID adjId, DecisionReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_DECIDED, "Audit adjustment decided.", svc.decideAuditAdj(id, adjId, req));
    }

    @GET @Path("/fs-dossiers/{id}/compare-audit") @RequirePermission("accounting:fs:read")
    public ApiResponse<AuditCompareDto> compareAudit(@PathParam("id") UUID id) {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "Audit comparison retrieved.", svc.compareAudit(id));
    }

    @GET @Path("/equity/events") @RequirePermission("accounting:ipo:read")
    public ApiResponse<ListResult<EquityEventDto>> listEquity() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Equity events listed.", new ListResult<>(svc.listEquityEvents()));
    }

    @POST @Path("/equity/events") @RequirePermission("accounting:ipo:manage")
    public ApiResponse<EquityEventDto> createEquity(EquityEventReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Equity event recorded.", svc.createEquityEvent(req));
    }

    @POST @Path("/equity/eps/calculate") @RequirePermission("accounting:ipo:manage")
    public ApiResponse<EpsDto> calcEps(EpsReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_CALCULATED, "EPS calculated.", svc.calculateEps(req));
    }

    @GET @Path("/equity/eps") @RequirePermission("accounting:ipo:read")
    public ApiResponse<ListResult<EpsDto>> listEps() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "EPS history listed.", new ListResult<>(svc.listEps()));
    }

    @GET @Path("/rpt/parties") @RequirePermission("accounting:rpt:read")
    public ApiResponse<ListResult<RelatedPartyDto>> listRpt() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Related parties listed.", new ListResult<>(svc.listRelatedParties()));
    }

    @POST @Path("/rpt/parties") @RequirePermission("accounting:rpt:manage")
    public ApiResponse<RelatedPartyDto> createRpt(RelatedPartyReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Related party created.", svc.createRelatedParty(req));
    }

    @GET @Path("/rpt/summary") @RequirePermission("accounting:rpt:read")
    public ApiResponse<RptSummaryDto> rptSummary() {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "RPT summary retrieved.", svc.getRptSummary());
    }

    @GET @Path("/consolidation/entities") @RequirePermission("accounting:consolidation:read")
    public ApiResponse<ListResult<GroupEntityDto>> listGroupEntities() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Group entities listed.", new ListResult<>(svc.listGroupEntities()));
    }

    @POST @Path("/consolidation/entities") @RequirePermission("accounting:consolidation:manage")
    public ApiResponse<GroupEntityDto> createGroupEntity(GroupEntityReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "Group entity created.", svc.createGroupEntity(req));
    }

    @POST @Path("/consolidation/run") @RequirePermission("accounting:consolidation:manage")
    public ApiResponse<ConsolidationRunDto> runConsol(PeriodKeyReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_POSTED, "Consolidation executed.", svc.runConsolidation(req));
    }

    @GET @Path("/reports/segments") @RequirePermission("accounting:consolidation:read")
    public ApiResponse<ListResult<SegmentReportRowDto>> segments() {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "Segment report retrieved.", new ListResult<>(svc.getSegmentReport()));
    }

    @GET @Path("/disclosures") @RequirePermission("accounting:ipo:read")
    public ApiResponse<ListResult<DisclosureDto>> listDisclosures() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "Disclosures listed.", new ListResult<>(svc.listDisclosures()));
    }

    @POST @Path("/disclosures/check-tt96") @RequirePermission("accounting:ipo:manage")
    public ApiResponse<DisclosureDto> checkTt96(Tt96CheckReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_CALCULATED, "TT96 disclosure checked.", svc.checkAndGenerateTt96(req));
    }

    @GET @Path("/ipo-proceeds") @RequirePermission("accounting:ipo:read")
    public ApiResponse<ListResult<IpoProceedItemDto>> listIpoProceeds() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "IPO proceeds listed.", new ListResult<>(svc.listIpoProceeds()));
    }

    @POST @Path("/ipo-proceeds") @RequirePermission("accounting:ipo:manage")
    public ApiResponse<IpoProceedItemDto> createIpoProceed(IpoProceedItemReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "IPO proceed item created.", svc.createIpoProceed(req));
    }

    @GET @Path("/ifrs-adjustments") @RequirePermission("accounting:ifrs:read")
    public ApiResponse<ListResult<IfrsAdjDto>> listIfrs() {
        return ApiResponse.success(AccountingErrorCode.OK_LIST, "IFRS adjustments listed.", new ListResult<>(svc.listIfrsAdjs()));
    }

    @POST @Path("/ifrs-adjustments") @RequirePermission("accounting:ifrs:manage")
    public ApiResponse<IfrsAdjDto> createIfrs(IfrsAdjReq req) {
        return ApiResponse.success(AccountingErrorCode.OK_SAVED, "IFRS adjustment created.", svc.createIfrsAdj(req));
    }

    @GET @Path("/ifrs-adjustments/reconciliation") @RequirePermission("accounting:ifrs:read")
    public ApiResponse<IfrsReconciliationDto> ifrsRecon(@QueryParam("period_key") String periodKey) {
        return ApiResponse.success(AccountingErrorCode.OK_GET, "IFRS reconciliation retrieved.", svc.getIfrsReconciliation(periodKey));
    }
}
