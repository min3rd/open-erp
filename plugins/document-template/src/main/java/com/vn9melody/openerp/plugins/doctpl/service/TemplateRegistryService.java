package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugins.doctpl.data.PluginDataClient;
import com.vn9melody.openerp.plugins.doctpl.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeCardinality;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeDataSourceStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.PaperSizePreset;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateDesignerMode;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateScopeLevel;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateVersionStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.jboss.logging.Logger;

/** Template registry, three-tier resolution, versions and office template files. */
@ApplicationScoped
public class TemplateRegistryService {

    private static final Logger LOG = Logger.getLogger(TemplateRegistryService.class);
    private static final Set<String> BUILTIN_ROOTS = Set.of("doc", "org", "params", "page", "pages", "form_answers", "computed");

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    MergeContextService mergeContext;

    @Inject
    BlobStore blobStore;

    // ------------------------------------------------------------------ reads

    public PagedData<DocumentTemplateDtos.TemplateSummaryDto> list(String module, String entityType,
            String scopeLevel, UUID branchId, String lang, String status, String search,
            int page, int size) {
        List<Map<String, Object>> rows = query("doctpl.template.list",
                Map.of("size", 500)).rows();
        String term = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        List<Map<String, Object>> filtered = rows.stream()
                .filter(row -> module == null || module.isBlank() || module.equals(Rows.str(row, "module_code")))
                .filter(row -> entityType == null || entityType.isBlank() || entityType.equals(Rows.str(row, "entity_type")))
                .filter(row -> scopeLevel == null || scopeLevel.isBlank()
                        || scopeLevel.equalsIgnoreCase(Rows.str(row, "scope_level")))
                .filter(row -> branchId == null || branchId.toString().equals(Rows.str(row, "branch_id")))
                .filter(row -> lang == null || lang.isBlank() || lang.equals(Rows.str(row, "lang")))
                .filter(row -> status == null || status.isBlank() || status.equals(Rows.str(row, "status")))
                .filter(row -> term.isBlank()
                        || String.valueOf(Rows.str(row, "template_code")).toLowerCase(Locale.ROOT).contains(term)
                        || String.valueOf(Rows.str(row, "name")).toLowerCase(Locale.ROOT).contains(term))
                .toList();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int from = Math.min(filtered.size(), safePage * safeSize);
        int to = Math.min(filtered.size(), from + safeSize);
        List<DocumentTemplateDtos.TemplateSummaryDto> items = filtered.subList(from, to).stream()
                .map(this::summary).toList();
        return PagedData.of(items, safePage, safeSize, filtered.size());
    }

    public DocumentTemplateDtos.TemplateDetailDto detail(UUID templateId, UUID versionId) {
        Map<String, Object> template = loadTemplate(templateId);
        List<Map<String, Object>> versions = query("doctpl.version.list",
                Map.of("template_id", templateId, "size", 200)).rows();
        List<DocumentTemplateDtos.TemplateVersionDto> dtos = versions.stream().map(this::versionDto).toList();
        List<DocumentTemplateDtos.TemplateVersionDto> overrides = List.of();
        String parentId = Rows.str(template, "parent_template_id");
        if (parentId != null) {
            try {
                Map<String, Object> parent = loadTemplate(UUID.fromString(parentId));
                overrides = query("doctpl.version.list",
                        Map.of("template_id", parent.get("id"), "size", 200)).rows().stream()
                        .map(this::versionDto).toList();
            } catch (ApiException ignored) {
                // Parent may be a SYSTEM row hidden by policy; the detail still opens.
            }
        }
        return new DocumentTemplateDtos.TemplateDetailDto(summary(template), dtos, overrides,
                Rows.str(template, "scope_level"), capabilities());
    }

    public DocumentTemplateDtos.ResolvedTemplateDto resolve(String entityType, String templateCode,
            UUID branchId, String lang) {
        List<Map<String, Object>> rows = query("doctpl.template.list", Map.of("size", 500)).rows();
        List<Map<String, Object>> candidates = rows.stream()
                .filter(row -> "ACTIVE".equalsIgnoreCase(Rows.str(row, "status")))
                .filter(row -> entityType == null || entityType.isBlank() || entityType.equals(Rows.str(row, "entity_type")))
                .filter(row -> templateCode == null || templateCode.isBlank() || templateCode.equals(Rows.str(row, "template_code")))
                .filter(row -> lang == null || lang.isBlank() || lang.equals(Rows.str(row, "lang")))
                .toList();
        List<Map<String, Object>> ordered = new ArrayList<>();
        if (branchId != null) {
            candidates.stream().filter(row -> "BRANCH".equalsIgnoreCase(Rows.str(row, "scope_level"))
                    && branchId.toString().equals(Rows.str(row, "branch_id"))).forEach(ordered::add);
        }
        candidates.stream().filter(row -> "TENANT".equalsIgnoreCase(Rows.str(row, "scope_level"))).forEach(ordered::add);
        candidates.stream().filter(row -> "SYSTEM".equalsIgnoreCase(Rows.str(row, "scope_level"))).forEach(ordered::add);
        if (ordered.isEmpty()) {
            throw new ApiException(404, DocumentTemplateErrorCode.TEMPLATE_NOT_FOUND,
                    "No template resolved for the requested entity");
        }
        Map<String, Object> template = ordered.get(0);
        Map<String, Object> version = activeVersion(template, true);
        List<String> fallback = ordered.stream().map(row -> Rows.str(row, "scope_level")).toList();
        return new DocumentTemplateDtos.ResolvedTemplateDto(
                Rows.uuid(template, "id"), Rows.str(template, "template_code"),
                TemplateScopeLevel.valueOf(Rows.str(template, "scope_level")),
                Rows.uuid(version, "id"), Rows.integer(version, "version_number", 1),
                Rows.str(template, "lang"), Rows.json(version, "paper_config"),
                Rows.json(version, "visual_layout"), Rows.str(version, "source_format"), fallback);
    }

    public Map<String, Object> loadTemplate(UUID templateId) {
        var rows = query("doctpl.template.get", Map.of("id", templateId)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, DocumentTemplateErrorCode.TEMPLATE_NOT_FOUND, "Template was not found");
        }
        return rows.get(0);
    }

    public Map<String, Object> loadVersion(UUID versionId) {
        var rows = query("doctpl.version.get", Map.of("id", versionId)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, DocumentTemplateErrorCode.VERSION_NOT_FOUND, "Template version was not found");
        }
        return rows.get(0);
    }

    public Map<String, Object> activeVersion(Map<String, Object> template, boolean requirePublished) {
        String versionId = Rows.str(template, "active_version_id");
        List<Map<String, Object>> versions = query("doctpl.version.list",
                Map.of("template_id", template.get("id"), "size", 200)).rows();
        Map<String, Object> version = null;
        if (versionId != null) {
            version = versions.stream().filter(row -> versionId.equals(Rows.str(row, "id")))
                    .findFirst().orElse(null);
        }
        if (version == null) {
            version = versions.stream()
                    .max(Comparator.comparingInt(row -> Rows.integer(row, "version_number", 0))).orElse(null);
        }
        if (version == null) {
            throw new ApiException(404, DocumentTemplateErrorCode.VERSION_NOT_FOUND, "Template has no version");
        }
        if (requirePublished && !"PUBLISHED".equalsIgnoreCase(Rows.str(version, "version_status"))) {
            throw new ApiException(409, DocumentTemplateErrorCode.TEMPLATE_NOT_PUBLISHED,
                    "Template version is not published");
        }
        return version;
    }

    /** Loads one explicit template version by its 1-based version number. */
    public Map<String, Object> versionByNumber(UUID templateId, int versionNumber) {
        if (templateId == null) {
            throw new ApiException(404, DocumentTemplateErrorCode.TEMPLATE_NOT_FOUND, "Template was not found");
        }
        List<Map<String, Object>> versions = query("doctpl.version.list",
                Map.of("template_id", templateId, "size", 200)).rows();
        return versions.stream()
                .filter(row -> Rows.integer(row, "version_number", 0) == versionNumber)
                .findFirst()
                .orElseThrow(() -> new ApiException(404, DocumentTemplateErrorCode.VERSION_NOT_FOUND,
                        "Template version was not found"));
    }

    // ----------------------------------------------------------------- writes

    public DocumentTemplateDtos.TemplateDetailDto create(DocumentTemplateDtos.CreateTemplateRequest request) {
        require(request != null && request.templateCode() != null && request.name() != null,
                "template_code and name are required");
        String code = request.templateCode().trim().toUpperCase(Locale.ROOT);
        require(code.matches("^[A-Z0-9_]{3,80}$"), "template_code must match [A-Z0-9_]{3,80}");
        TemplateScopeLevel scope = request.scopeLevel() == null ? TemplateScopeLevel.TENANT : request.scopeLevel();
        if (scope == TemplateScopeLevel.SYSTEM) {
            throw new ApiException(403, DocumentTemplateErrorCode.SYSTEM_SCOPE_FORBIDDEN,
                    "Tenants cannot create SYSTEM templates");
        }
        if (scope == TemplateScopeLevel.BRANCH && request.branchId() == null) {
            throw new ApiException(400, DocumentTemplateErrorCode.BRANCH_REQUIRED,
                    "branch_id is required for BRANCH templates");
        }
        requireUnique(code, scope, request.branchId(), request.lang() == null ? "vi" : request.lang());
        TemplateDesignerMode mode = request.designerMode() == null
                ? TemplateDesignerMode.VISUAL_PRINT : request.designerMode();
        PaperSizePreset paper = request.paperPreset() == null ? PaperSizePreset.A4 : request.paperPreset();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("template_code", code);
        params.put("name", request.name().trim());
        params.put("module_code", request.moduleCode() == null ? "custom" : request.moduleCode());
        params.put("entity_type", request.entityType() == null ? "custom_record" : request.entityType());
        params.put("form_id", request.formId());
        params.put("scope_level", scope.name());
        params.put("branch_id", request.branchId());
        params.put("lang", request.lang() == null || request.lang().isBlank() ? "vi" : request.lang());
        params.put("designer_mode", mode.name());
        params.put("paper_preset", paper.name());
        params.put("is_system_readonly", false);
        params.put("parent_template_id", null);
        params.put("active_version_id", null);
        params.put("status", "ACTIVE");
        params.put("created_by", context.userId());
        params.put("updated_at", OffsetDateTime.now());
        var created = write("doctpl.template.insert", params).first();
        UUID templateId = UUID.fromString(String.valueOf(created.get("id")));
        Map<String, Object> version = insertVersion(templateId, 1, defaultLayout(paper, request.name()),
                defaultPaperConfig(paper), defaultWatermarkPolicy(), null, "Khởi tạo mẫu");
        updateActiveVersion(templateId, UUID.fromString(String.valueOf(version.get("id"))));
        return detail(templateId, null);
    }

    public DocumentTemplateDtos.TemplateDetailDto updateTemplate(UUID templateId,
            DocumentTemplateDtos.UpdateTemplateRequest request) {
        Map<String, Object> template = loadTemplate(templateId);
        requireSystemMutable(template);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", templateId);
        params.put("name", request.name() != null ? request.name() : Rows.str(template, "name"));
        params.put("lang", request.lang() != null ? request.lang() : Rows.str(template, "lang"));
        params.put("designer_mode", request.designerMode() != null ? request.designerMode().name()
                : Rows.str(template, "designer_mode"));
        params.put("paper_preset", request.paperPreset() != null ? request.paperPreset().name()
                : Rows.str(template, "paper_preset"));
        params.put("form_id", request.formId());
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.template.update", params);
        return detail(templateId, null);
    }

    public DocumentTemplateDtos.TemplateDetailDto cloneOverride(UUID sourceId,
            DocumentTemplateDtos.CloneOverrideRequest request) {
        Map<String, Object> source = loadTemplate(sourceId);
        TemplateScopeLevel target = request == null || request.targetScope() == null
                ? TemplateScopeLevel.TENANT : request.targetScope();
        if (target == TemplateScopeLevel.SYSTEM) {
            throw new ApiException(403, DocumentTemplateErrorCode.SYSTEM_SCOPE_FORBIDDEN,
                    "Cannot clone into SYSTEM scope");
        }
        if (target == TemplateScopeLevel.BRANCH && (request == null || request.branchId() == null)) {
            throw new ApiException(400, DocumentTemplateErrorCode.BRANCH_REQUIRED,
                    "branch_id is required for BRANCH overrides");
        }
        String lang = request != null && request.lang() != null ? request.lang() : Rows.str(source, "lang");
        requireUnique(Rows.str(source, "template_code"), target,
                request == null ? null : request.branchId(), lang);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("template_code", Rows.str(source, "template_code"));
        params.put("name", request != null && request.name() != null ? request.name()
                : Rows.str(source, "name") + " (Override)");
        params.put("module_code", Rows.str(source, "module_code"));
        params.put("entity_type", Rows.str(source, "entity_type"));
        params.put("form_id", Rows.uuid(source, "form_id"));
        params.put("scope_level", target.name());
        params.put("branch_id", request == null ? null : request.branchId());
        params.put("lang", lang);
        params.put("designer_mode", Rows.str(source, "designer_mode"));
        params.put("paper_preset", Rows.str(source, "paper_preset"));
        params.put("is_system_readonly", false);
        params.put("parent_template_id", sourceId);
        params.put("active_version_id", null);
        params.put("status", "ACTIVE");
        params.put("created_by", context.userId());
        params.put("updated_at", OffsetDateTime.now());
        var created = write("doctpl.template.insert", params).first();
        UUID targetId = UUID.fromString(String.valueOf(created.get("id")));
        Map<String, Object> sourceVersion = activeVersion(source, false);
        Map<String, Object> cloned = insertVersion(targetId, 1,
                Rows.json(sourceVersion, "visual_layout"), Rows.json(sourceVersion, "paper_config"),
                Rows.json(sourceVersion, "watermark_policy"),
                Json.writeOrNull(Rows.json(sourceVersion, "email_template_config")),
                "Sao chép từ " + Rows.str(source, "template_code"));
        UUID targetVersionId = UUID.fromString(String.valueOf(cloned.get("id")));
        List<MergedContextSource> sources = loadSourceRows(
                Rows.uuid(sourceVersion, "id"), sourceId);
        for (MergedContextSource item : sources) {
            Map<String, Object> row = item.row();
            Map<String, Object> copy = new LinkedHashMap<>(row);
            copy.remove("id");
            copy.put("template_id", targetId);
            copy.put("template_version_id", targetVersionId);
            copy.put("is_system_readonly", false);
            copy.put("row_version", 0);
            copy.put("status", "VALIDATED");
            copy.put("created_by", context.userId());
            copy.put("updated_at", OffsetDateTime.now());
            write("doctpl.datasource.insert", copy);
        }
        updateActiveVersion(targetId, targetVersionId);
        return detail(targetId, null);
    }

    public DocumentTemplateDtos.TemplateVersionDto createVersion(UUID templateId,
            DocumentTemplateDtos.CreateVersionRequest request) {
        Map<String, Object> template = loadTemplate(templateId);
        requireSystemMutable(template);
        List<Map<String, Object>> versions = query("doctpl.version.list",
                Map.of("template_id", templateId, "size", 200)).rows();
        int next = versions.stream().mapToInt(row -> Rows.integer(row, "version_number", 0)).max().orElse(0) + 1;
        Map<String, Object> base = null;
        if (request != null && request.basedOnVersionId() != null) {
            base = loadVersion(request.basedOnVersionId());
        } else if (!versions.isEmpty()) {
            base = versions.get(0);
        }
        JsonNode layout = base == null ? defaultLayout(
                PaperSizePreset.valueOf(Rows.str(template, "paper_preset")), Rows.str(template, "name"))
                : Rows.json(base, "visual_layout");
        JsonNode paper = base == null ? defaultPaperConfig(PaperSizePreset.valueOf(Rows.str(template, "paper_preset")))
                : Rows.json(base, "paper_config");
        JsonNode watermark = base == null ? defaultWatermarkPolicy() : Rows.json(base, "watermark_policy");
        String emailConfig = base == null ? null
                : Json.writeOrNull(Rows.json(base, "email_template_config"));
        Map<String, Object> version = insertVersion(templateId, next, layout, paper, watermark,
                emailConfig, request == null ? null : request.changeNote());
        UUID versionId = UUID.fromString(String.valueOf(version.get("id")));
        if (base != null) {
            String baseId = Rows.str(base, "id");
            List<Map<String, Object>> sources = query("doctpl.datasource.list",
                    Map.of("template_version_id", UUID.fromString(baseId), "size", 200)).rows();
            for (Map<String, Object> row : sources) {
                Map<String, Object> copy = new LinkedHashMap<>(row);
                copy.remove("id");
                copy.put("template_id", templateId);
                copy.put("template_version_id", versionId);
                copy.put("is_system_readonly", false);
                copy.put("row_version", 0);
                copy.put("status", "VALIDATED");
                copy.put("created_by", context.userId());
                copy.put("updated_at", OffsetDateTime.now());
                write("doctpl.datasource.insert", copy);
            }
        }
        return versionDto(loadVersion(versionId));
    }

    public DocumentTemplateDtos.TemplateVersionDto updateVersion(UUID templateId, UUID versionId,
            DocumentTemplateDtos.UpdateVersionRequest request) {
        Map<String, Object> version = loadVersion(versionId);
        requireVersionEditable(version);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", versionId);
        if (request.visualLayout() != null) params.put("visual_layout", request.visualLayout().toString());
        if (request.paperConfig() != null) params.put("paper_config", request.paperConfig().toString());
        if (request.signatureConfig() != null) params.put("signature_config", request.signatureConfig().toString());
        if (request.watermarkPolicy() != null) params.put("watermark_policy", request.watermarkPolicy().toString());
        if (request.emailTemplateConfig() != null) params.put("email_template_config", request.emailTemplateConfig().toString());
        if (request.validationErrors() != null) params.put("validation_errors", request.validationErrors().toString());
        if (request.changeNote() != null) params.put("change_note", request.changeNote());
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.version.update", params);
        return versionDto(loadVersion(versionId));
    }

    public DocumentTemplateDtos.TemplateUploadResultDto uploadOffice(UUID templateId, UUID versionId,
            String fileName, byte[] bytes, String changeNote) {
        Map<String, Object> template = loadTemplate(templateId);
        Map<String, Object> version = loadVersion(versionId);
        requireVersionEditable(version);
        if (bytes == null || bytes.length == 0) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_OFFICE_FILE, "File is empty");
        }
        if (bytes.length > 15 * 1024 * 1024) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_OFFICE_FILE,
                    "Template file exceeds 15 MB");
        }
        if (bytes.length < 4 || bytes[0] != 'P' || bytes[1] != 'K') {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_OFFICE_FILE,
                    "Office template must be a DOCX or XLSX package");
        }
        guardZipBomb(bytes);
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        String format = lower.endsWith(".xlsx") ? "XLSX" : lower.endsWith(".docx") ? "DOCX" : null;
        if (format == null) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_OFFICE_FILE,
                    "Only .docx and .xlsx templates are supported");
        }
        String text = extractText(bytes, format);
        List<DocumentTemplateDtos.DiagnosticDto> diagnostics = validateTags(text,
                mergeContext.loadSources(versionId));
        BlobStore.StoredBlob blob = blobStore.store(bytes, format.toLowerCase(Locale.ROOT));
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", versionId);
        params.put("source_format", format);
        params.put("source_storage_key", blob.storageKey());
        params.put("source_sha256", blob.sha256());
        params.put("validation_errors", Json.write(diagnostics));
        params.put("merge_fields_used", Json.write(usedTags(text)));
        params.put("change_note", changeNote);
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.version.update", params);
        recordDiff(template, version, "Office template uploaded: " + blob.sha256());
        return new DocumentTemplateDtos.TemplateUploadResultDto(true, blob.sha256(), diagnostics,
                null, null, format);
    }

    public DocumentTemplateDtos.OfficeDelegationSessionDto officeSession(UUID templateId, UUID versionId,
            UUID officeDocId, Integer expectedVersion, boolean forceRecreate) {
        Map<String, Object> version = loadVersion(versionId);
        String linked = Rows.str(version, "linked_office_doc_id");
        if (!forceRecreate && linked != null && officeDocId != null && linked.equals(officeDocId.toString())) {
            return new DocumentTemplateDtos.OfficeDelegationSessionDto(UUID.fromString(linked),
                    Rows.integer(version, "linked_office_doc_version", 0),
                    "/apps/office?docId=" + linked, "PROXY", "AVAILABLE", List.of());
        }
        // The Core Internal Office Delegation proxy is the only allowed path to
        // Sprint 12. When it is not deployed the UI switches to direct upload.
        throw new ApiException(503, DocumentTemplateErrorCode.OFFICE_DELEGATION_UNAVAILABLE,
                "Office delegation proxy is not available in this environment",
                Map.of("retry_after", 60, "fallback", "DIRECT_UPLOAD_ONLY"));
    }

    public DocumentTemplateDtos.TemplateUploadResultDto syncFromOffice(UUID templateId, UUID versionId,
            UUID officeDocId, Integer expectedVersion) {
        throw new ApiException(503, DocumentTemplateErrorCode.OFFICE_DELEGATION_UNAVAILABLE,
                "Office delegation proxy is not available in this environment",
                Map.of("fallback", "DIRECT_UPLOAD_ONLY"));
    }

    public DocumentTemplateDtos.TemplateValidationDto validate(UUID templateId, UUID versionId) {
        Map<String, Object> version = loadVersion(versionId);
        List<MergeContextService.LoadedSource> sources = mergeContext.loadSources(versionId);
        List<String> unresolved = new ArrayList<>();
        Set<String> used = new LinkedHashSet<>();
        JsonNode layout = Rows.json(version, "visual_layout");
        for (String text : TemplateExpressions.collectLayoutStrings(layout)) {
            used.addAll(TemplateExpressions.usedTags(text));
        }
        String sourceFormat = Rows.str(version, "source_format");
        String storageKey = Rows.str(version, "source_storage_key");
        if (storageKey != null && sourceFormat != null) {
            try {
                used.addAll(usedTags(extractText(blobStore.read(storageKey), sourceFormat)));
            } catch (Exception e) {
                LOG.debugf("Cannot read office template for validation: %s", e.getMessage());
            }
        }
        for (String tag : used) {
            if (tag.startsWith("this.") || "this".equals(tag) || tag.startsWith("@")) {
                continue;
            }
            String root = tag.contains(".") ? tag.substring(0, tag.indexOf('.')) : tag;
            if (BUILTIN_ROOTS.contains(root)) {
                continue;
            }
            boolean known = sources.stream().anyMatch(source ->
                    root.equals(Rows.str(source.row(), "source_key")));
            if (!known) {
                unresolved.add(tag);
            }
        }
        DocumentTemplateDtos.DataSourceExecutionPlanDto plan = mergeContext.validate(versionId, sources,
                OffsetDateTime.now());
        boolean valid = unresolved.isEmpty();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", versionId);
        params.put("merge_fields_used", Json.write(used));
        params.put("validation_errors", Json.write(plan.diagnostics()));
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.version.update", params);
        return new DocumentTemplateDtos.TemplateValidationDto(valid, unresolved, List.of(),
                plan.diagnostics(), OffsetDateTime.now(), plan.planHash());
    }

    public DocumentTemplateDtos.ApprovalActionDto submit(UUID templateId, UUID versionId, String comment) {
        Map<String, Object> version = loadVersion(versionId);
        requireVersionEditable(version);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", versionId);
        params.put("version_status", TemplateVersionStatus.PENDING_APPROVAL.name());
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.version.update", params);
        UUID logId = insertApprovalLog("TEMPLATE_VERSION", versionId, "SUBMIT",
                context.userId(), null, comment);
        return new DocumentTemplateDtos.ApprovalActionDto(
                com.vn9melody.openerp.plugins.doctpl.enums.ApprovalTargetType.TEMPLATE_VERSION,
                versionId, "SUBMIT", context.userId(), null, null, OffsetDateTime.now());
    }

    public DocumentTemplateDtos.ApprovalActionDto decideVersion(UUID versionId, String decision, String comment) {
        Map<String, Object> version = loadVersion(versionId);
        UUID maker = Rows.uuid(version, "created_by");
        boolean approve = "APPROVE".equalsIgnoreCase(decision);
        if (!approve && (comment == null || comment.isBlank())) {
            throw new ApiException(400, DocumentTemplateErrorCode.APPROVAL_COMMENT_REQUIRED,
                    "A rejection comment is required");
        }
        boolean relaxed = tenantPolicyRelaxed();
        if (!relaxed && maker != null && maker.equals(context.userId())) {
            throw new ApiException(403, DocumentTemplateErrorCode.SOD_VIOLATION,
                    "Maker cannot approve their own template version");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", versionId);
        params.put("version_status", approve ? "PUBLISHED" : "REJECTED");
        params.put("approved_by", context.userId());
        params.put("published_at", approve ? OffsetDateTime.now() : null);
        params.put("is_locked_immutable", approve);
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.version.update", params);
        if (approve) {
            updateActiveVersion(Rows.uuid(version, "template_id"), versionId);
        }
        insertApprovalLog("TEMPLATE_VERSION", versionId, approve ? "APPROVE" : "REJECT",
                maker, context.userId(), comment);
        UUID templateId = Rows.uuid(version, "template_id");
        if (templateId != null) {
            Map<String, Object> template = loadTemplate(templateId);
            recordDiff(template, version, approve ? "Published version " + Rows.integer(version, "version_number", 0)
                    : "Rejected version " + Rows.integer(version, "version_number", 0));
        }
        return new DocumentTemplateDtos.ApprovalActionDto(
                com.vn9melody.openerp.plugins.doctpl.enums.ApprovalTargetType.TEMPLATE_VERSION,
                versionId, approve ? "APPROVE" : "REJECT", maker, context.userId(), null,
                OffsetDateTime.now());
    }

    public DocumentTemplateDtos.TemplateVersionDto archiveVersion(UUID templateId, UUID versionId, String reason) {
        Map<String, Object> version = loadVersion(versionId);
        requireVersionEditable(version);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", versionId);
        params.put("version_status", "ARCHIVED");
        params.put("change_note", reason);
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.version.update", params);
        insertApprovalLog("TEMPLATE_VERSION", versionId, "ARCHIVE", context.userId(), null, reason);
        return versionDto(loadVersion(versionId));
    }

    public DocumentTemplateDtos.TemplateDetailDto archiveTemplate(UUID templateId, String reason) {
        Map<String, Object> template = loadTemplate(templateId);
        requireSystemMutable(template);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", templateId);
        params.put("name", Rows.str(template, "name"));
        params.put("scope_level", Rows.str(template, "scope_level"));
        params.put("branch_id", Rows.uuid(template, "branch_id"));
        params.put("lang", Rows.str(template, "lang"));
        params.put("designer_mode", Rows.str(template, "designer_mode"));
        params.put("paper_preset", Rows.str(template, "paper_preset"));
        params.put("active_version_id", Rows.uuid(template, "active_version_id"));
        params.put("status", "ARCHIVED");
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.template.update", params);
        return detail(templateId, null);
    }

    public DocumentTemplateDtos.TemplateDiffDto diff(UUID templateId, UUID fromVersionId, UUID toVersionId) {
        Map<String, Object> to = loadVersion(toVersionId);
        Map<String, Object> from = fromVersionId == null ? null : loadVersion(fromVersionId);
        List<String> changed = new ArrayList<>();
        compare(changed, "source_format", from == null ? null : Rows.str(from, "source_format"),
                Rows.str(to, "source_format"));
        compare(changed, "version_status", from == null ? null : Rows.str(from, "version_status"),
                Rows.str(to, "version_status"));
        compare(changed, "source_sha256", from == null ? null : Rows.str(from, "source_sha256"),
                Rows.str(to, "source_sha256"));
        if (from == null || !Json.canonical(Rows.json(from, "visual_layout"))
                .equals(Json.canonical(Rows.json(to, "visual_layout")))) {
            changed.add("visual_layout");
        }
        return new DocumentTemplateDtos.TemplateDiffDto(
                from == null ? 0 : Rows.integer(from, "version_number", 0),
                Rows.integer(to, "version_number", 0), changed,
                from == null ? null : Rows.str(from, "source_sha256"), Rows.str(to, "source_sha256"),
                from == null ? null : Rows.json(from, "visual_layout"), Rows.json(to, "visual_layout"));
    }

    // ---------------------------------------------------------------- helpers

    public DocumentTemplateDtos.TemplateSummaryDto summary(Map<String, Object> template) {
        Map<String, Object> version = null;
        try {
            if (Rows.str(template, "active_version_id") != null) {
                version = loadVersion(UUID.fromString(Rows.str(template, "active_version_id")));
            }
        } catch (Exception ignored) {
            // list remains usable while a version is being repaired
        }
        return new DocumentTemplateDtos.TemplateSummaryDto(
                Rows.uuid(template, "id"), Rows.str(template, "template_code"), Rows.str(template, "name"),
                Rows.str(template, "module_code"), Rows.str(template, "entity_type"),
                Rows.uuid(template, "form_id"), TemplateScopeLevel.valueOf(Rows.str(template, "scope_level")),
                Rows.uuid(template, "branch_id"), null, Rows.str(template, "lang"),
                TemplateDesignerMode.valueOf(Rows.str(template, "designer_mode")),
                PaperSizePreset.valueOf(Rows.str(template, "paper_preset")),
                Rows.uuid(template, "active_version_id"),
                version == null ? null : Rows.integer(version, "version_number", 0),
                version == null ? null : TemplateVersionStatus.valueOf(Rows.str(version, "version_status")),
                version == null ? null : Rows.str(version, "source_format"),
                Rows.bool(template, "is_system_readonly", false), Rows.str(template, "status"),
                Rows.time(template, "updated_at"));
    }

    public DocumentTemplateDtos.TemplateVersionDto versionDto(Map<String, Object> version) {
        return new DocumentTemplateDtos.TemplateVersionDto(
                Rows.uuid(version, "id"), Rows.uuid(version, "template_id"),
                Rows.integer(version, "version_number", 1),
                TemplateVersionStatus.valueOf(Rows.str(version, "version_status")),
                Rows.str(version, "source_format"), Rows.str(version, "source_sha256"),
                Rows.uuid(version, "linked_office_doc_id"),
                Rows.integer(version, "linked_office_doc_version", 0) == 0 ? null
                        : Rows.integer(version, "linked_office_doc_version", 0),
                Rows.json(version, "visual_layout"), Rows.json(version, "paper_config"),
                Rows.json(version, "signature_config"), Rows.json(version, "watermark_policy"),
                Rows.json(version, "email_template_config"), Rows.json(version, "merge_fields_used"),
                Rows.json(version, "validation_errors"), Rows.time(version, "published_at"),
                Rows.time(version, "updated_at"));
    }

    private Map<String, Object> insertVersion(UUID templateId, int number, JsonNode layout,
            JsonNode paper, JsonNode watermark, String emailConfig, String changeNote) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("template_id", templateId);
        params.put("version_number", number);
        params.put("version_status", "DRAFT");
        params.put("source_format", null);
        params.put("source_storage_key", null);
        params.put("source_sha256", null);
        params.put("linked_office_doc_id", null);
        params.put("linked_office_doc_version", null);
        params.put("visual_layout", layout == null ? null : layout.toString());
        params.put("paper_config", paper == null ? defaultPaperConfig(PaperSizePreset.A4).toString() : paper.toString());
        params.put("signature_config", null);
        params.put("watermark_policy", watermark == null ? defaultWatermarkPolicy().toString() : watermark.toString());
        params.put("email_template_config", emailConfig);
        params.put("merge_fields_used", "[]");
        params.put("validation_errors", "[]");
        params.put("block_editable_export_on_draft", true);
        params.put("track_reprint_copy", true);
        params.put("enable_qr_verification", true);
        params.put("change_note", changeNote);
        params.put("is_locked_immutable", false);
        params.put("is_system_readonly", false);
        params.put("created_by", context.userId());
        params.put("updated_at", OffsetDateTime.now());
        return write("doctpl.version.insert", params).first();
    }

    private void updateActiveVersion(UUID templateId, UUID versionId) {
        Map<String, Object> template = loadTemplate(templateId);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", templateId);
        params.put("name", Rows.str(template, "name"));
        params.put("scope_level", Rows.str(template, "scope_level"));
        params.put("branch_id", Rows.uuid(template, "branch_id"));
        params.put("lang", Rows.str(template, "lang"));
        params.put("designer_mode", Rows.str(template, "designer_mode"));
        params.put("paper_preset", Rows.str(template, "paper_preset"));
        params.put("active_version_id", versionId);
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.template.update", params);
    }

    private UUID insertApprovalLog(String targetType, UUID targetId, String action, UUID maker,
                                   UUID checker, String comment) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("target_type", targetType);
        params.put("target_id", targetId);
        params.put("workflow_instance_id", null);
        params.put("action", action);
        params.put("maker_user_id", maker == null ? UUID.fromString("00000000-0000-0000-0000-000000000000") : maker);
        params.put("checker_user_id", checker);
        params.put("comment", comment);
        return Rows.uuid(write("doctpl.approval.insert", params).first(), "id");
    }

    private void recordDiff(Map<String, Object> template, Map<String, Object> version, String note) {
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("template_id", Rows.uuid(template, "id"));
            params.put("from_version_id", null);
            params.put("to_version_id", Rows.uuid(version, "id"));
            params.put("changed_fields", Json.write(List.of(note)));
            params.put("before_json", null);
            params.put("after_json", Rows.json(version, "visual_layout").toString());
            params.put("before_blob_sha256", null);
            params.put("after_blob_sha256", Rows.str(version, "source_sha256"));
            params.put("actor_id", context.userId());
            write("doctpl.diff.insert", params);
        } catch (Exception e) {
            LOG.debugf("Cannot record template diff: %s", e.getMessage());
        }
    }

    private void requireUnique(String code, TemplateScopeLevel scope, UUID branchId, String lang) {
        List<Map<String, Object>> rows = query("doctpl.template.list", Map.of("size", 500)).rows();
        boolean exists = rows.stream().anyMatch(row ->
                "ACTIVE".equalsIgnoreCase(Rows.str(row, "status"))
                        && code.equals(Rows.str(row, "template_code"))
                        && scope.name().equalsIgnoreCase(Rows.str(row, "scope_level"))
                        && java.util.Objects.equals(branchId == null ? null : branchId.toString(),
                                Rows.str(row, "branch_id"))
                        && lang.equalsIgnoreCase(Rows.str(row, "lang")));
        if (exists) {
            throw new ApiException(409, DocumentTemplateErrorCode.TEMPLATE_CODE_CONFLICT,
                    "An active template with the same scope/code/lang already exists");
        }
    }

    private void requireVersionEditable(Map<String, Object> version) {
        if (Rows.bool(version, "is_system_readonly", false)) {
            throw new ApiException(403, DocumentTemplateErrorCode.SYSTEM_TEMPLATE_IMMUTABLE,
                    "System template versions are read-only; clone an override first");
        }
        String status = Rows.str(version, "version_status");
        if ("PUBLISHED".equalsIgnoreCase(status) || "ARCHIVED".equalsIgnoreCase(status)) {
            throw new ApiException(409, DocumentTemplateErrorCode.VERSION_IMMUTABLE,
                    "Published or archived versions are immutable");
        }
    }

    private void requireSystemMutable(Map<String, Object> template) {
        if (Rows.bool(template, "is_system_readonly", false)) {
            throw new ApiException(403, DocumentTemplateErrorCode.SYSTEM_TEMPLATE_IMMUTABLE,
                    "System templates are read-only; clone an override first");
        }
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST, message);
        }
    }

    private boolean tenantPolicyRelaxed() {
        try {
            var rows = query("doctpl.policy.list", Map.of("size", 1)).rows();
            return !rows.isEmpty()
                    && "RELAXED_SINGLE_APPROVER".equalsIgnoreCase(Rows.str(rows.get(0), "sod_mode"));
        } catch (Exception e) {
            return false;
        }
    }

    public List<String> usedTags(String text) {
        return new ArrayList<>(TemplateExpressions.usedTags(text));
    }

    public List<DocumentTemplateDtos.DiagnosticDto> validateTags(String text,
            List<MergeContextService.LoadedSource> sources) {
        List<DocumentTemplateDtos.DiagnosticDto> diagnostics = new ArrayList<>();
        for (String tag : usedTags(text)) {
            if (tag.startsWith("this.") || "this".equals(tag) || tag.startsWith("@")) continue;
            String root = tag.contains(".") ? tag.substring(0, tag.indexOf('.')) : tag;
            if (BUILTIN_ROOTS.contains(root)) continue;
            boolean known = sources.stream().anyMatch(source ->
                    root.equals(Rows.str(source.row(), "source_key")));
            if (!known) {
                diagnostics.add(new DocumentTemplateDtos.DiagnosticDto(
                        DocumentTemplateErrorCode.TEMPLATE_SYNTAX_ERROR, root, tag, "FAIL", null));
            }
        }
        return diagnostics;
    }

    private void guardZipBomb(byte[] bytes) {
        long uncompressed = 0;
        int entries = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                entries++;
                int read;
                while ((read = zip.read(buffer)) > 0) {
                    uncompressed += read;
                    if (uncompressed > 200L * 1024 * 1024 || entries > 5000) {
                        throw new ApiException(400, DocumentTemplateErrorCode.ZIP_BOMB_DETECTED,
                                "Office template expands beyond the safety limit");
                    }
                }
            }
        } catch (IOException e) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_OFFICE_FILE,
                    "Office template package is unreadable");
        }
    }

    public String extractText(byte[] bytes, String format) {
        try {
            if ("DOCX".equalsIgnoreCase(format)) {
                StringBuilder text = new StringBuilder();
                try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
                    document.getParagraphs().forEach(paragraph -> text.append(paragraph.getText()).append('\n'));
                    for (XWPFTable table : document.getTables()) {
                        table.getRows().forEach(row -> {
                            row.getTableCells().forEach(cell -> text.append(cell.getText()).append('\t'));
                            text.append('\n');
                        });
                    }
                }
                return text.toString();
            }
            if ("XLSX".equalsIgnoreCase(format)) {
                StringBuilder text = new StringBuilder();
                try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
                    for (Sheet sheet : workbook) {
                        for (Row row : sheet) {
                            for (Cell cell : row) {
                                text.append(cell.toString()).append('\t');
                            }
                            text.append('\n');
                        }
                    }
                }
                return text.toString();
            }
        } catch (Exception e) {
            LOG.debugf("Cannot extract office text: %s", e.getMessage());
        }
        return "";
    }

    public static JsonNode defaultPaperConfig(PaperSizePreset preset) {
        ObjectNode node = Json.MAPPER.createObjectNode();
        double width = 210;
        double height = 297;
        switch (preset) {
            case A5 -> { width = 148; height = 210; }
            case K80 -> { width = 80; height = 200; }
            case K58 -> { width = 58; height = 200; }
            case LABEL_MM -> { width = 100; height = 80; }
            default -> { }
        }
        node.put("preset", preset.name());
        node.put("widthMm", width);
        node.put("heightMm", height);
        node.put("orientation", width > height ? "landscape" : "portrait");
        ObjectNode margin = Json.MAPPER.createObjectNode();
        margin.put("top", preset == PaperSizePreset.A4 || preset == PaperSizePreset.A5 ? 14 : 4);
        margin.put("right", 14);
        margin.put("bottom", 14);
        margin.put("left", 14);
        node.set("marginMm", margin);
        return node;
    }

    public static JsonNode defaultWatermarkPolicy() {
        ObjectNode node = Json.MAPPER.createObjectNode();
        node.put("draft", true);
        node.put("pending", true);
        node.put("cancelled", true);
        node.put("copyNumber", true);
        return node;
    }

    public JsonNode defaultLayout(PaperSizePreset preset, String title) {
        JsonNode paper = defaultPaperConfig(preset);
        ObjectNode layout = Json.MAPPER.createObjectNode();
        layout.put("version", 1);
        layout.set("page", paper);
        ArrayNode bands = Json.MAPPER.createArrayNode();
        ObjectNode header = Json.MAPPER.createObjectNode();
        header.put("id", "header");
        header.put("type", "HEADER");
        header.put("heightMm", 26);
        header.put("repeatOnEveryPage", true);
        ArrayNode headerElements = Json.MAPPER.createArrayNode();
        headerElements.add(element("h-org", "TEXT", 0, 0, 182, 8,
                "{{org.name}}", 13, true, "left"));
        headerElements.add(element("h-code", "TEXT", 0, 9, 182, 6,
                "Số: {{doc.code}}", 9, false, "right"));
        headerElements.add(line("h-line", 0, 20, 182));
        header.set("elements", headerElements);
        bands.add(header);

        ObjectNode body = Json.MAPPER.createObjectNode();
        body.put("id", "body");
        body.put("type", "BODY");
        body.put("heightMm", 0);
        body.put("repeatOnEveryPage", false);
        ArrayNode bodyElements = Json.MAPPER.createArrayNode();
        bodyElements.add(element("b-title", "TEXT", 0, 0, 182, 12,
                title == null ? "MẪU TÀI LIỆU" : title.toUpperCase(Locale.ROOT), 18, true, "center"));
        bodyElements.add(element("b-intro", "TEXT", 0, 18, 182, 18,
                "Kính gửi: {{org.name}}\nNgày lập: {{doc.issued_date | formatDate}}", 10, false, "left"));
        ObjectNode sign = Json.MAPPER.createObjectNode();
        sign.put("id", "b-sign");
        sign.put("type", "SIGNATURE");
        sign.put("xMm", 0);
        sign.put("yMm", 0);
        sign.put("widthMm", 182);
        sign.put("heightMm", 34);
        sign.put("keepTogether", true);
        ArrayNode columns = Json.MAPPER.createArrayNode();
        columns.add(signColumn("NGƯỜI LẬP", "Ký, ghi rõ họ tên"));
        columns.add(signColumn("NGƯỜI DUYỆT", "Ký, ghi rõ họ tên"));
        sign.set("columns", columns);
        bodyElements.add(sign);
        body.set("elements", bodyElements);
        bands.add(body);

        ObjectNode footer = Json.MAPPER.createObjectNode();
        footer.put("id", "footer");
        footer.put("type", "FOOTER");
        footer.put("heightMm", 10);
        footer.put("repeatOnEveryPage", true);
        ArrayNode footerElements = Json.MAPPER.createArrayNode();
        footerElements.add(element("f-page", "PAGE_NUMBER", 0, 0, 182, 6,
                "Trang {{page}} / {{pages}}", 8, false, "center"));
        footer.set("elements", footerElements);
        bands.add(footer);
        layout.set("bands", bands);
        return layout;
    }

    private ObjectNode element(String id, String type, double x, double y, double width, double height,
                               String text, double fontSize, boolean bold, String align) {
        ObjectNode node = Json.MAPPER.createObjectNode();
        node.put("id", id);
        node.put("type", type);
        node.put("xMm", x);
        node.put("yMm", y);
        node.put("widthMm", width);
        node.put("heightMm", height);
        node.put("text", text);
        node.put("fontSizePt", fontSize);
        node.put("bold", bold);
        node.put("align", align);
        return node;
    }

    private ObjectNode line(String id, double x, double y, double width) {
        ObjectNode node = Json.MAPPER.createObjectNode();
        node.put("id", id);
        node.put("type", "LINE");
        node.put("xMm", x);
        node.put("yMm", y);
        node.put("widthMm", width);
        node.put("heightMm", 0.4);
        return node;
    }

    private ObjectNode signColumn(String title, String subtitle) {
        ObjectNode node = Json.MAPPER.createObjectNode();
        node.put("title", title);
        node.put("subtitle", subtitle);
        return node;
    }

    private void compare(List<String> changed, String field, String before, String after) {
        if (!java.util.Objects.equals(before, after)) {
            changed.add(field);
        }
    }

    private List<MergedContextSource> loadSourceRows(UUID versionId, UUID templateId) {
        List<MergedContextSource> result = new ArrayList<>();
        for (Map<String, Object> row : query("doctpl.datasource.list",
                Map.of("template_version_id", versionId, "size", 200)).rows()) {
            result.add(new MergedContextSource(row));
        }
        return result;
    }

    private record MergedContextSource(Map<String, Object> row) {}

    public List<String> capabilities() {
        return List.of("TEMPLATE_MANAGE", "VISUAL_STUDIO", "DATA_SOURCE_DESIGNER", "LIVE_PREVIEW",
                "PDF_EXPORT", "DOCX_EXPORT", "XLSX_EXPORT", "EMAIL_MERGE", "PRINT_COUNTER",
                "QR_VERIFY", "AUDIT_LINEAGE");
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    private PluginQueryResult write(String queryId, Map<String, ?> params) {
        return client.write(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }
}
