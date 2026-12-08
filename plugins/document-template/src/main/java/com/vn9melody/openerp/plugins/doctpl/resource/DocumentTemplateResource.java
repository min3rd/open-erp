package com.vn9melody.openerp.plugins.doctpl.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugin.sdk.api.ListData;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.service.AuditService;
import com.vn9melody.openerp.plugins.doctpl.service.BatchService;
import com.vn9melody.openerp.plugins.doctpl.service.DataSourceService;
import com.vn9melody.openerp.plugins.doctpl.service.EmailService;
import com.vn9melody.openerp.plugins.doctpl.service.MergeContextService;
import com.vn9melody.openerp.plugins.doctpl.service.OutputService;
import com.vn9melody.openerp.plugins.doctpl.service.SettingsService;
import com.vn9melody.openerp.plugins.doctpl.service.TemplateRegistryService;
import com.vn9melody.openerp.plugins.doctpl.service.TemplateExpressions;
import com.vn9melody.openerp.plugins.doctpl.service.Json;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.io.IOException;
import java.nio.file.Files;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

/** REST surface of the document-template plugin (behind the Core runtime gateway). */
@Blocking
@Path("/api/v1/doctpl")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class DocumentTemplateResource {

    @Inject
    TemplateRegistryService registry;

    @Inject
    DataSourceService dataSources;

    @Inject
    MergeContextService mergeContext;

    @Inject
    OutputService outputs;

    @Inject
    EmailService emails;

    @Inject
    BatchService batches;

    @Inject
    SettingsService settings;

    @Inject
    AuditService audit;

    // ---------------------------------------------------------------- templates

    @GET
    @Path("/templates")
    @RequirePermission("doctpl:template:read")
    public ApiResponse<PagedData<DocumentTemplateDtos.TemplateSummaryDto>> listTemplates(
            @QueryParam("module") String module, @QueryParam("entity_type") String entityType,
            @QueryParam("scope_level") String scopeLevel, @QueryParam("branch_id") String branchId,
            @QueryParam("lang") String lang, @QueryParam("status") String status,
            @QueryParam("q") String query, @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size) {
        UUID branch = parseUuid(branchId);
        PagedData<DocumentTemplateDtos.TemplateSummaryDto> data = registry.list(module, entityType,
                scopeLevel, branch, lang, status, query, page, size);
        return ApiResponse.successPaged(DocumentTemplateErrorCode.TEMPLATE_LIST_SUCCESS,
                "Templates retrieved.", data.getItems(), data.getPage(), data.getSize(), data.getTotalItems());
    }

    @GET
    @Path("/templates/resolve")
    @RequirePermission("doctpl:template:read")
    public ApiResponse<DocumentTemplateDtos.ResolvedTemplateDto> resolveTemplate(
            @QueryParam("entity_type") String entityType, @QueryParam("template_code") String templateCode,
            @QueryParam("branch_id") String branchId, @QueryParam("lang") String lang) {
        return ApiResponse.success(DocumentTemplateErrorCode.TEMPLATE_RESOLVED_SUCCESS,
                "Template resolved.", registry.resolve(entityType, templateCode, parseUuid(branchId), lang));
    }

    @GET
    @Path("/templates/{id}")
    @RequirePermission("doctpl:template:read")
    public ApiResponse<DocumentTemplateDtos.TemplateDetailDto> getTemplate(
            @PathParam("id") UUID id, @QueryParam("version_id") String versionId) {
        return ApiResponse.success(DocumentTemplateErrorCode.TEMPLATE_GET_SUCCESS,
                "Template retrieved.", registry.detail(id, parseUuid(versionId)));
    }

    @POST
    @Path("/templates")
    @RequirePermission("doctpl:template:manage")
    public Response createTemplate(DocumentTemplateDtos.CreateTemplateRequest request) {
        var detail = registry.create(request);
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.success(DocumentTemplateErrorCode.TEMPLATE_CREATED,
                        "Template created.", detail)).build();
    }

    @PUT
    @Path("/templates/{id}")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.TemplateDetailDto> updateTemplate(@PathParam("id") UUID id,
            DocumentTemplateDtos.UpdateTemplateRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.TEMPLATE_UPDATED,
                "Template updated.", registry.updateTemplate(id, request));
    }

    @POST
    @Path("/templates/{id}/clone-override")
    @RequirePermission("doctpl:template:manage")
    public Response cloneOverride(@PathParam("id") UUID id,
            DocumentTemplateDtos.CloneOverrideRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.success(DocumentTemplateErrorCode.TEMPLATE_CLONED,
                        "Template override cloned.", registry.cloneOverride(id, request))).build();
    }

    @POST
    @Path("/templates/{id}/archive")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.TemplateDetailDto> archiveTemplate(@PathParam("id") UUID id,
            DocumentTemplateDtos.ArchiveRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.TEMPLATE_ARCHIVED, "Template archived.",
                registry.archiveTemplate(id, request == null ? null : request.reason()));
    }

    @POST
    @Path("/templates/{id}/versions")
    @RequirePermission("doctpl:template:manage")
    public Response createVersion(@PathParam("id") UUID id, DocumentTemplateDtos.CreateVersionRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.success(DocumentTemplateErrorCode.VERSION_CREATED, "Version created.",
                        registry.createVersion(id, request))).build();
    }

    @PUT
    @Path("/templates/{id}/versions/{versionId}")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.TemplateVersionDto> updateVersion(@PathParam("id") UUID id,
            @PathParam("versionId") UUID versionId, DocumentTemplateDtos.UpdateVersionRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.VERSION_UPDATED, "Version updated.",
                registry.updateVersion(id, versionId, request));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/archive")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.TemplateVersionDto> archiveVersion(@PathParam("id") UUID id,
            @PathParam("versionId") UUID versionId, DocumentTemplateDtos.ArchiveRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.VERSION_ARCHIVED, "Version archived.",
                registry.archiveVersion(id, versionId, request == null ? null : request.reason()));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/upload-office")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.TemplateUploadResultDto> uploadOffice(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            @RestForm("file") FileUpload file, @RestForm("change_note") String changeNote) throws IOException {
        byte[] bytes = Files.readAllBytes(file.uploadedFile());
        return ApiResponse.success(DocumentTemplateErrorCode.OFFICE_TEMPLATE_UPLOADED,
                "Office template uploaded.",
                registry.uploadOffice(id, versionId, file.fileName(), bytes, changeNote));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/office-session")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.OfficeDelegationSessionDto> officeSession(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            DocumentTemplateDtos.OfficeSessionRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.OFFICE_SESSION_READY,
                "Office delegation session ready.",
                registry.officeSession(id, versionId, request == null ? null : request.officeDocId(),
                        request == null ? null : request.expectedVersion(),
                        request != null && Boolean.TRUE.equals(request.forceRecreate())));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/sync-from-office")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.TemplateUploadResultDto> syncFromOffice(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            DocumentTemplateDtos.SyncFromOfficeRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.OFFICE_TEMPLATE_SYNCED,
                "Office draft synced.",
                registry.syncFromOffice(id, versionId, request == null ? null : request.officeDocId(),
                        request == null ? null : request.expectedOfficeVersion()));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/validate")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.TemplateValidationDto> validateVersion(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId) {
        return ApiResponse.success(DocumentTemplateErrorCode.TEMPLATE_VALIDATED,
                "Template validated.", registry.validate(id, versionId));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/submit")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.ApprovalActionDto> submitVersion(@PathParam("id") UUID id,
            @PathParam("versionId") UUID versionId, DocumentTemplateDtos.ApprovalSubmitRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.APPROVAL_SUBMITTED,
                "Version submitted for approval.",
                registry.submit(id, versionId, request == null ? null : request.comment()));
    }

    @GET
    @Path("/templates/{id}/diff")
    @RequirePermission("doctpl:audit:read")
    public ApiResponse<DocumentTemplateDtos.TemplateDiffDto> diff(@PathParam("id") UUID id,
            @QueryParam("from_version_id") String from, @QueryParam("to_version_id") String to) {
        return ApiResponse.success(DocumentTemplateErrorCode.TEMPLATE_DIFF_SUCCESS,
                "Template diff retrieved.", registry.diff(id, parseUuid(from),
                        to == null || to.isBlank() ? registry.loadTemplate(id).get("active_version_id") == null
                                ? null : UUID.fromString(String.valueOf(registry.loadTemplate(id).get("active_version_id")))
                                : UUID.fromString(to)));
    }

    @GET
    @Path("/merge-fields")
    @RequirePermission("doctpl:template:read")
    public ApiResponse<DocumentTemplateDtos.MergeFieldTreeDto> mergeFields(
            @QueryParam("template_version_id") String versionId, @QueryParam("entity_type") String entityType,
            @QueryParam("form_id") String formId) {
        UUID version = parseUuid(versionId);
        if (version != null) {
            return ApiResponse.success(DocumentTemplateErrorCode.MERGE_FIELDS_SUCCESS,
                    "Merge fields retrieved.", mergeContext.mergeFields(mergeContext.loadSources(version)));
        }
        List<DocumentTemplateDtos.MergeFieldGroupDto> groups = new ArrayList<>();
        for (DocumentTemplateDtos.DataSourceCatalogItemDto item : dataSources.catalog(null, entityType, null, null)) {
            String sourceKey = (item.pluginKey() + "_" + item.entityType()).toLowerCase()
                    .replaceAll("[^a-z0-9_]", "_");
            groups.add(new DocumentTemplateDtos.MergeFieldGroupDto(sourceKey, item.sourceKind(),
                    item.pluginKey(), item.entityType(), item.namedQueryId(), item.queryVersion(),
                    item.schemaHash(), item.cardinalityHint(),
                    com.vn9melody.openerp.plugins.doctpl.enums.MergeDataSourceStatus.VALIDATED,
                    item.fields()));
        }
        return ApiResponse.success(DocumentTemplateErrorCode.MERGE_FIELDS_SUCCESS, "Merge fields retrieved.",
                new DocumentTemplateDtos.MergeFieldTreeDto(groups, List.of(), List.of()));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/preview")
    @Produces({"application/pdf", "text/html", MediaType.APPLICATION_JSON})
    @RequirePermission("doctpl:output:preview")
    public Response preview(@PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            DocumentTemplateDtos.PreviewRequest request) {
        byte[] bytes = outputs.previewBytes(id, versionId, request);
        String format = request == null || request.format() == null ? "PDF" : request.format();
        return Response.ok(bytes)
                .type("HTML".equalsIgnoreCase(format) ? MediaType.TEXT_HTML : "application/pdf")
                .header("Content-Disposition", "inline; filename=\"preview."
                        + ("HTML".equalsIgnoreCase(format) ? "html" : "pdf") + "\"")
                .build();
    }

    // -------------------------------------------------------------- data sources

    @GET
    @Path("/data-source-catalog")
    @RequirePermission("doctpl:template:read")
    public ApiResponse<PagedData<DocumentTemplateDtos.DataSourceCatalogItemDto>> dataSourceCatalog(
            @QueryParam("plugin_key") String pluginKey, @QueryParam("entity_type") String entityType,
            @QueryParam("source_kind") String sourceKind, @QueryParam("q") String query,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("100") int size) {
        List<DocumentTemplateDtos.DataSourceCatalogItemDto> items = dataSources.catalog(pluginKey, entityType, sourceKind, query);
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int from = Math.min(items.size(), safePage * safeSize);
        int to = Math.min(items.size(), from + safeSize);
        return ApiResponse.successPaged(DocumentTemplateErrorCode.DATA_SOURCE_CATALOG_SUCCESS,
                "Data source catalog retrieved.", items.subList(from, to), safePage, safeSize, items.size());
    }

    @GET
    @Path("/templates/{id}/versions/{versionId}/data-sources")
    @RequirePermission("doctpl:template:read")
    public ApiResponse<PagedData<DocumentTemplateDtos.MergeDataSourceDescriptorDto>> listDataSources(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("100") int size) {
        List<DocumentTemplateDtos.MergeDataSourceDescriptorDto> items = dataSources.list(id, versionId);
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int from = Math.min(items.size(), safePage * safeSize);
        int to = Math.min(items.size(), from + safeSize);
        return ApiResponse.successPaged(DocumentTemplateErrorCode.DATA_SOURCE_LIST_SUCCESS,
                "Data sources retrieved.", items.subList(from, to), safePage, safeSize, items.size());
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/data-sources")
    @RequirePermission("doctpl:template:manage")
    public Response createDataSource(@PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            DocumentTemplateDtos.DataSourceBindingDto request) {
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.success(DocumentTemplateErrorCode.DATA_SOURCE_CREATED,
                        "Data source created.", dataSources.create(id, versionId, request))).build();
    }

    @GET
    @Path("/templates/{id}/versions/{versionId}/data-sources/{sourceKey}")
    @RequirePermission("doctpl:template:read")
    public ApiResponse<DocumentTemplateDtos.MergeDataSourceDescriptorDto> getDataSource(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            @PathParam("sourceKey") String sourceKey) {
        return ApiResponse.success(DocumentTemplateErrorCode.DATA_SOURCE_GET_SUCCESS,
                "Data source retrieved.", dataSources.get(versionId, sourceKey));
    }

    @PUT
    @Path("/templates/{id}/versions/{versionId}/data-sources/{sourceKey}")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.MergeDataSourceDescriptorDto> updateDataSource(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            @PathParam("sourceKey") String sourceKey, DocumentTemplateDtos.DataSourceBindingDto request) {
        return ApiResponse.success(DocumentTemplateErrorCode.DATA_SOURCE_UPDATED,
                "Data source updated.", dataSources.update(versionId, sourceKey, request));
    }

    @DELETE
    @Path("/templates/{id}/versions/{versionId}/data-sources/{sourceKey}")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.DeletedDto> deleteDataSource(@PathParam("id") UUID id,
            @PathParam("versionId") UUID versionId, @PathParam("sourceKey") String sourceKey) {
        dataSources.delete(versionId, sourceKey);
        return ApiResponse.success(DocumentTemplateErrorCode.DATA_SOURCE_DELETED,
                "Data source deleted.", new DocumentTemplateDtos.DeletedDto(true));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/data-sources/validate")
    @RequirePermission("doctpl:template:manage")
    public ApiResponse<DocumentTemplateDtos.DataSourceExecutionPlanDto> validateDataSources(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId) {
        return ApiResponse.success(DocumentTemplateErrorCode.DATA_SOURCE_VALIDATED,
                "Data sources validated.", dataSources.validate(versionId));
    }

    @POST
    @Path("/templates/{id}/versions/{versionId}/data-sources/preview")
    @RequirePermission("doctpl:output:preview")
    public ApiResponse<DocumentTemplateDtos.DataSourcePreviewDto> previewDataSource(
            @PathParam("id") UUID id, @PathParam("versionId") UUID versionId,
            DocumentTemplateDtos.DataSourcePreviewRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.DATA_SOURCE_PREVIEW_READY,
                "Data source preview ready.", dataSources.preview(versionId, request));
    }

    // ------------------------------------------------------------------- outputs

    @POST
    @Path("/outputs/render")
    @RequirePermission("doctpl:output:export")
    public Response render(DocumentTemplateDtos.RenderDocumentRequest request) {
        var outcome = outputs.render(request, false);
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.success(DocumentTemplateErrorCode.OUTPUT_RENDERED,
                        "Document output generated.", outcome.snapshot())).build();
    }

    @GET
    @Path("/outputs")
    @RequirePermission("doctpl:output:preview")
    public ApiResponse<PagedData<DocumentTemplateDtos.OutputSnapshotDto>> listOutputs(
            @QueryParam("entity_type") String entityType, @QueryParam("record_id") String recordId,
            @QueryParam("format") String format, @QueryParam("action_mode") String actionMode,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        PagedData<DocumentTemplateDtos.OutputSnapshotDto> data = outputs.list(entityType,
                parseUuid(recordId), format, actionMode, page, size);
        return ApiResponse.successPaged(DocumentTemplateErrorCode.OUTPUT_LIST_SUCCESS,
                "Outputs retrieved.", data.getItems(), data.getPage(), data.getSize(), data.getTotalItems());
    }

    @GET
    @Path("/outputs/{snapshotId}")
    @RequirePermission("doctpl:output:preview")
    public ApiResponse<DocumentTemplateDtos.OutputSnapshotDto> getOutput(@PathParam("snapshotId") UUID id) {
        return ApiResponse.success(DocumentTemplateErrorCode.OUTPUT_GET_SUCCESS,
                "Output retrieved.", outputs.get(id));
    }

    @POST
    @Path("/outputs/{snapshotId}/download-url")
    @RequirePermission("doctpl:output:export")
    public ApiResponse<DocumentTemplateDtos.SignedUrlDto> downloadUrl(@PathParam("snapshotId") UUID id,
            DocumentTemplateDtos.DownloadUrlRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.SIGNED_URL_ISSUED,
                "Signed URL issued.", outputs.downloadUrl(id, request == null ? null : request.reason()));
    }

    @POST
    @Path("/outputs/{snapshotId}/revoke")
    @RequirePermission("doctpl:template:approve")
    public ApiResponse<DocumentTemplateDtos.OutputRevocationDto> revoke(@PathParam("snapshotId") UUID id,
            DocumentTemplateDtos.ArchiveRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.OUTPUT_REVOKED,
                "Output revoked.", outputs.revoke(id, request == null ? null : request.reason()));
    }

    @POST
    @Path("/outputs/reprint-override")
    @RequirePermission("doctpl:reprint:override")
    public ApiResponse<DocumentTemplateDtos.ReprintOverrideDto> requestReprint(
            DocumentTemplateDtos.ReprintOverrideRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.REPRINT_OVERRIDE_SUBMITTED,
                "Reprint override submitted.", outputs.requestReprint(request));
    }

    @GET
    @Path("/reprint-overrides")
    @RequirePermission("doctpl:reprint:override")
    public ApiResponse<PagedData<DocumentTemplateDtos.ReprintOverrideDto>> reprintOverrides(
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        PagedData<DocumentTemplateDtos.ReprintOverrideDto> data = outputs.reprintOverrides(page, size);
        return ApiResponse.successPaged(DocumentTemplateErrorCode.REPRINT_OVERRIDE_LIST_SUCCESS,
                "Reprint overrides retrieved.", data.getItems(), data.getPage(), data.getSize(),
                data.getTotalItems());
    }

    @GET
    @Path("/verify/{token}")
    @RequirePermission("doctpl:output:preview")
    public ApiResponse<DocumentTemplateDtos.QrVerifyResultDto> verify(@PathParam("token") String token) {
        return ApiResponse.success(DocumentTemplateErrorCode.QR_VERIFY_SUCCESS,
                "QR token verified.", outputs.verify(token));
    }

    // -------------------------------------------------------------------- email

    @POST
    @Path("/emails/preview")
    @RequirePermission("doctpl:email:send")
    public ApiResponse<DocumentTemplateDtos.EmailDraftPreviewDto> previewEmail(
            DocumentTemplateDtos.EmailPreviewRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.EMAIL_PREVIEW_READY,
                "Email preview ready.", emails.preview(request));
    }

    @POST
    @Path("/emails/send")
    @RequirePermission("doctpl:email:send")
    public Response sendEmail(DocumentTemplateDtos.SendEmailRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.success(DocumentTemplateErrorCode.EMAIL_QUEUED,
                        "Email queued.", emails.send(request))).build();
    }

    @GET
    @Path("/emails")
    @RequirePermission("doctpl:output:preview")
    public ApiResponse<PagedData<DocumentTemplateDtos.EmailLogDto>> listEmails(
            @QueryParam("status") String status, @QueryParam("trigger_mode") String triggerMode,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        PagedData<DocumentTemplateDtos.EmailLogDto> data = emails.list(status, triggerMode, page, size);
        return ApiResponse.successPaged(DocumentTemplateErrorCode.EMAIL_LIST_SUCCESS,
                "Emails retrieved.", data.getItems(), data.getPage(), data.getSize(), data.getTotalItems());
    }

    @POST
    @Path("/emails/{emailLogId}/resend")
    @RequirePermission("doctpl:email:resend")
    public ApiResponse<DocumentTemplateDtos.EmailLogDto> resend(@PathParam("emailLogId") UUID id,
            DocumentTemplateDtos.SendEmailRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.EMAIL_RESEND_QUEUED,
                "Email resend queued.", emails.resend(id, request));
    }

    // -------------------------------------------------------------------- batch

    @POST
    @Path("/batch-jobs")
    @RequirePermission("doctpl:batch:run")
    public Response createBatch(DocumentTemplateDtos.CreateBatchJobRequest request) {
        var job = batches.create(request);
        return Response.status(request != null && request.recordIds() != null
                        && request.recordIds().size() > 20 ? Response.Status.ACCEPTED : Response.Status.CREATED)
                .entity(ApiResponse.success(DocumentTemplateErrorCode.BATCH_COMPLETED,
                        "Batch job completed.", job)).build();
    }

    @GET
    @Path("/batch-jobs")
    @RequirePermission("doctpl:batch:run")
    public ApiResponse<PagedData<DocumentTemplateDtos.BatchJobDto>> listBatches(
            @QueryParam("status") String status, @QueryParam("job_type") String jobType,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        PagedData<DocumentTemplateDtos.BatchJobDto> data = batches.list(status, jobType, page, size);
        return ApiResponse.successPaged(DocumentTemplateErrorCode.BATCH_LIST_SUCCESS,
                "Batch jobs retrieved.", data.getItems(), data.getPage(), data.getSize(), data.getTotalItems());
    }

    @GET
    @Path("/batch-jobs/{jobId}")
    @RequirePermission("doctpl:batch:run")
    public ApiResponse<DocumentTemplateDtos.BatchJobDto> getBatch(@PathParam("jobId") UUID id) {
        return ApiResponse.success(DocumentTemplateErrorCode.BATCH_GET_SUCCESS,
                "Batch job retrieved.", batches.get(id));
    }

    @POST
    @Path("/batch-jobs/{jobId}/retry")
    @RequirePermission("doctpl:batch:run")
    public ApiResponse<DocumentTemplateDtos.BatchJobDto> retryBatch(@PathParam("jobId") UUID id) {
        return ApiResponse.success(DocumentTemplateErrorCode.BATCH_COMPLETED,
                "Batch job retried.", batches.retryFailed(id));
    }

    // ----------------------------------------------------------------- approvals

    @POST
    @Path("/approvals/template-version/{id}/decide")
    @RequirePermission("doctpl:template:approve")
    public ApiResponse<DocumentTemplateDtos.ApprovalActionDto> decideVersion(@PathParam("id") UUID id,
            DocumentTemplateDtos.ApprovalDecisionRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.APPROVAL_DECIDED,
                "Approval decision recorded.", registry.decideVersion(id,
                        request == null ? null : request.decision(), request == null ? null : request.comment()));
    }

    @POST
    @Path("/approvals/reprint-override/{id}/decide")
    @RequirePermission("doctpl:reprint:override")
    public ApiResponse<DocumentTemplateDtos.ApprovalActionDto> decideReprint(@PathParam("id") UUID id,
            DocumentTemplateDtos.ApprovalDecisionRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.APPROVAL_DECIDED,
                "Reprint decision recorded.", outputs.decideReprint(id,
                        request == null ? null : request.decision(),
                        request == null ? null : request.comment()));
    }

    // --------------------------------------------------------------------- audit

    @GET
    @Path("/audit/lineage")
    @RequirePermission("doctpl:audit:read")
    public ApiResponse<PagedData<DocumentTemplateDtos.AuditLineageItemDto>> lineage(
            @QueryParam("entity_type") String entityType, @QueryParam("record_id") String recordId,
            @QueryParam("template_id") String templateId, @QueryParam("tab") String tab,
            @QueryParam("page") @DefaultValue("0") int page, @QueryParam("size") @DefaultValue("20") int size) {
        PagedData<DocumentTemplateDtos.AuditLineageItemDto> data = audit.lineage(entityType,
                parseUuid(recordId), parseUuid(templateId), tab, page, size);
        return ApiResponse.successPaged(DocumentTemplateErrorCode.AUDIT_LINEAGE_SUCCESS,
                "Audit lineage retrieved.", data.getItems(), data.getPage(), data.getSize(), data.getTotalItems());
    }

    // ------------------------------------------------------------------ settings

    @GET
    @Path("/mail-channels")
    @RequirePermission("doctpl:settings:manage")
    public ApiResponse<ListData<DocumentTemplateDtos.MailChannelDto>> mailChannels() {
        return ApiResponse.successList(DocumentTemplateErrorCode.MAIL_CHANNEL_LIST_SUCCESS,
                "Mail channels retrieved.", settings.mailChannels());
    }

    @POST
    @Path("/mail-channels")
    @RequirePermission("doctpl:settings:manage")
    public ApiResponse<DocumentTemplateDtos.MailChannelDto> saveMailChannel(
            DocumentTemplateDtos.MailChannelRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.MAIL_CHANNEL_SAVED,
                "Mail channel saved.", settings.saveMailChannel(null, request));
    }

    @PUT
    @Path("/mail-channels/{id}")
    @RequirePermission("doctpl:settings:manage")
    public ApiResponse<DocumentTemplateDtos.MailChannelDto> updateMailChannel(@PathParam("id") UUID id,
            DocumentTemplateDtos.MailChannelRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.MAIL_CHANNEL_SAVED,
                "Mail channel saved.", settings.saveMailChannel(id, request));
    }

    @GET
    @Path("/settings/policy")
    @RequirePermission("doctpl:settings:manage")
    public ApiResponse<DocumentTemplateDtos.TenantPolicyDto> policy() {
        return ApiResponse.success(DocumentTemplateErrorCode.POLICY_GET_SUCCESS,
                "Tenant policy retrieved.", settings.policy());
    }

    @PUT
    @Path("/settings/policy/sod")
    @RequirePermission("doctpl:sod:configure")
    public ApiResponse<DocumentTemplateDtos.TenantPolicyDto> updateSodPolicy(
            DocumentTemplateDtos.UpdateTenantPolicyRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.POLICY_SOD_UPDATED,
                "Tenant SoD policy updated.", settings.updatePolicy(request));
    }

    @GET
    @Path("/brand-assets")
    @RequirePermission("doctpl:settings:manage")
    public ApiResponse<ListData<DocumentTemplateDtos.BrandAssetDto>> brandAssets() {
        return ApiResponse.successList(DocumentTemplateErrorCode.BRAND_ASSET_LIST_SUCCESS,
                "Brand assets retrieved.", settings.brandAssets());
    }

    @POST
    @Path("/brand-assets")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @RequirePermission("doctpl:settings:manage")
    public ApiResponse<DocumentTemplateDtos.BrandAssetDto> uploadBrandAsset(
            @RestForm("file") FileUpload file, @RestForm("asset_type") String assetType,
            @RestForm("scope_level") String scopeLevel, @RestForm("branch_id") String branchId,
            @RestForm("name") String name) throws IOException {
        byte[] bytes = Files.readAllBytes(file.uploadedFile());
        return ApiResponse.success(DocumentTemplateErrorCode.BRAND_ASSET_UPLOADED,
                "Brand asset uploaded.", settings.uploadBrandAsset(assetType, scopeLevel,
                        parseUuid(branchId), name, file.contentType(), bytes));
    }

    @GET
    @Path("/runtime-param-bindings")
    @RequirePermission("doctpl:settings:manage")
    public ApiResponse<ListData<DocumentTemplateDtos.RuntimeParamBindingDto>> paramBindings() {
        return ApiResponse.successList(DocumentTemplateErrorCode.PARAM_BINDING_LIST_SUCCESS,
                "Runtime parameter bindings retrieved.", settings.paramBindings());
    }

    @PUT
    @Path("/runtime-param-bindings")
    @RequirePermission("doctpl:settings:manage")
    public ApiResponse<DocumentTemplateDtos.RuntimeParamBindingDto> saveParamBinding(
            DocumentTemplateDtos.RuntimeParamBindingRequest request) {
        return ApiResponse.success(DocumentTemplateErrorCode.PARAM_BINDING_SAVED,
                "Runtime parameter binding saved.", settings.saveParamBinding(request));
    }

    private UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
