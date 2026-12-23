package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.FormResponseQueryPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowInstanceQueryPort;
import com.vn9melody.openerp.plugins.doctpl.data.PluginDataClient;
import com.vn9melody.openerp.plugins.doctpl.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeCardinality;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeDataSourceStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeFieldType;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeJoinType;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeMissingPolicy;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeSensitivityLevel;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeSourceKind;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.math.BigDecimal;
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
import java.util.function.BiFunction;
import org.jboss.logging.Logger;

/**
 * Data Source Designer backend: catalog, field registry, validation and the
 * Unified Merge Context (sample + real reads). Cross-module sources are read
 * in-process through module ports (Sprint 22 / ADR-S22-002 §2.5.2 X1–X4, X6);
 * only own-module {@code doctpl.*} queries use the local typed data layer.
 */
@ApplicationScoped
public class MergeContextService {

    private static final Logger LOG = Logger.getLogger(MergeContextService.class);
    private static final String MANIFEST_VERSION = "2026-12-05.1";
    private static final int CROSS_PLUGIN_PAGE_SIZE = 200;
    private static final int MAX_PAGES = 250;

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    FormatterService formatters;

    @Inject
    Instance<OrganizationDirectoryPort> organizationDirectory;

    @Inject
    Instance<EmployeeDirectoryPort> employeeDirectory;

    @Inject
    Instance<FormResponseQueryPort> formResponses;

    @Inject
    Instance<WorkflowInstanceQueryPort> workflowInstances;

    // ------------------------------------------------------------------ model

    public record CatalogSource(
            String pluginKey, String entityType, String displayName, String namedQueryId,
            int queryVersion, MergeCardinality cardinality, MergeSourceKind sourceKind,
            List<String> requiredPermissions, boolean available, String unavailableReason,
            List<DocumentTemplateDtos.MergeFieldDescriptorDto> fields) {}

    public record LoadedSource(Map<String, Object> row, CatalogSource catalog) {}

    public record MergeContext(ObjectNode context, ArrayNode provenance,
                               List<DocumentTemplateDtos.DiagnosticDto> diagnostics) {}

    // --------------------------------------------------------------- catalog

    public List<CatalogSource> catalog() {
        List<CatalogSource> items = new ArrayList<>();
        items.add(new CatalogSource("employee", "Employee", "Nhân viên", "employee.get", 1,
                MergeCardinality.ONE, MergeSourceKind.ENTITY, List.of("employee:read"), true, null,
                fields("employee", List.of(
                        f("full_name", "STRING", "PII"), f("employee_code", "STRING", "INTERNAL"),
                        f("job_title", "STRING", "INTERNAL"), f("department_name", "STRING", "INTERNAL"),
                        f("hire_date", "DATE", "INTERNAL"), f("work_email", "STRING", "PII"),
                        f("phone", "STRING", "PII"), f("date_of_birth", "DATE", "PII"),
                        f("national_id", "STRING", "PII"), f("current_address", "STRING", "PII")))));
        items.add(new CatalogSource("employee", "EmployeeAssignment", "Quá trình công tác", "employee.assignment.list", 1,
                MergeCardinality.MANY, MergeSourceKind.ENTITY, List.of("employee:read"), true, null,
                fields("employee_assignments", List.of(
                        f("job_title", "STRING", "INTERNAL"), f("valid_from", "DATE", "INTERNAL"),
                        f("valid_to", "DATE", "INTERNAL"), f("branch_id", "STRING", "INTERNAL")))));
        items.add(new CatalogSource("org-structure", "Branch", "Chi nhánh", "org-structure.branch.list", 1,
                MergeCardinality.MANY, MergeSourceKind.ENTITY, List.of("org:branch:read"), true, null,
                fields("branch", List.of(
                        f("name", "STRING", "INTERNAL"), f("code", "STRING", "INTERNAL"),
                        f("phone", "STRING", "INTERNAL"), f("address", "STRING", "INTERNAL"),
                        f("logo_url", "IMAGE", "INTERNAL")))));
        items.add(new CatalogSource("form", "FormResponse", "Phản hồi biểu mẫu", "form.response.get", 1,
                MergeCardinality.ONE, MergeSourceKind.FORM, List.of("form:response:read"), true, null,
                fields("form_response", List.of(
                        f("id", "STRING", "INTERNAL"), f("form_version", "NUMBER", "INTERNAL"),
                        f("responder_email", "STRING", "PII"), f("submitted_at", "DATETIME", "INTERNAL"),
                        f("status", "STRING", "INTERNAL"), f("answers", "GRID", "INTERNAL")))));
        items.add(new CatalogSource("form", "FormFile", "Tệp đính kèm biểu mẫu", "form.file.get", 1,
                MergeCardinality.MANY, MergeSourceKind.FORM, List.of("form:response:read"), true, null,
                fields("form_files", List.of(
                        f("original_name", "STRING", "INTERNAL"), f("content_type", "STRING", "INTERNAL"),
                        f("size_bytes", "NUMBER", "INTERNAL"), f("scan_status", "STRING", "INTERNAL")))));
        items.add(new CatalogSource("workflow", "WorkflowInstance", "Lịch sử duyệt", "instance.list", 1,
                MergeCardinality.MANY, MergeSourceKind.WORKFLOW, List.of("workflow:instance:read"),
                false, "DOCTPL_DATA_SOURCE_QUERY_NOT_ALLOWED",
                fields("approval", List.of(
                        f("status", "STRING", "INTERNAL"), f("completed_at", "DATETIME", "INTERNAL"),
                        f("step_name", "STRING", "INTERNAL")))));
        items.add(new CatalogSource("document-template", "RuntimeParam", "Tham số in", "doctpl.param.list", 1,
                MergeCardinality.MANY, MergeSourceKind.PARAM, List.of("doctpl:template:read"), true, null,
                fields("params", List.of(
                        f("key", "STRING", "INTERNAL"), f("value", "STRING", "INTERNAL")))));
        items.add(new CatalogSource("document-template", "Computed", "Trường tính toán", "doctpl.computed", 1,
                MergeCardinality.ONE, MergeSourceKind.COMPUTED, List.of("doctpl:template:read"), true, null,
                fields("computed", List.of(
                        f("today", "DATE", "PUBLIC"), f("now", "DATETIME", "PUBLIC")))));
        return items;
    }

    public CatalogSource findCatalog(String namedQueryId, String pluginKey) {
        return catalog().stream()
                .filter(item -> item.namedQueryId().equals(namedQueryId)
                        && (pluginKey == null || item.pluginKey().equals(pluginKey)))
                .findFirst().orElse(null);
    }

    public List<DocumentTemplateDtos.DataSourceCatalogItemDto> catalogDtos(String pluginKey,
                                                                           String entityType, String sourceKind,
                                                                           String query) {
        String search = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return catalog().stream()
                .filter(item -> pluginKey == null || pluginKey.isBlank() || item.pluginKey().equals(pluginKey))
                .filter(item -> entityType == null || entityType.isBlank() || item.entityType().equalsIgnoreCase(entityType))
                .filter(item -> sourceKind == null || sourceKind.isBlank() || item.sourceKind().name().equalsIgnoreCase(sourceKind))
                .filter(item -> search.isBlank() || item.displayName().toLowerCase(Locale.ROOT).contains(search)
                        || item.namedQueryId().toLowerCase(Locale.ROOT).contains(search))
                .map(item -> new DocumentTemplateDtos.DataSourceCatalogItemDto(
                        item.pluginKey(), item.entityType(), item.displayName(), item.namedQueryId(),
                        item.queryVersion(), schemaHash(item.fields()), item.cardinality(),
                        item.sourceKind(), item.requiredPermissions(), item.available(),
                        item.unavailableReason(), item.fields()))
                .toList();
    }

    private DocumentTemplateDtos.MergeFieldDescriptorDto f(String path, String type, String sensitivity) {
        return new DocumentTemplateDtos.MergeFieldDescriptorDto(
                null, null, path, path, MergeFieldType.valueOf(type), MergeCardinality.ONE, true,
                MergeSensitivityLevel.valueOf(sensitivity), "doctpl:template:read", null, null, false);
    }

    private List<DocumentTemplateDtos.MergeFieldDescriptorDto> fields(String sourceKey,
            List<DocumentTemplateDtos.MergeFieldDescriptorDto> base) {
        List<DocumentTemplateDtos.MergeFieldDescriptorDto> result = new ArrayList<>();
        for (DocumentTemplateDtos.MergeFieldDescriptorDto field : base) {
            result.add(new DocumentTemplateDtos.MergeFieldDescriptorDto(
                    sourceKey + "." + field.fieldPath(), sourceKey, field.fieldPath(), field.fieldPath(),
                    field.fieldType(), field.cardinality(), field.nullable(), field.sensitivity(),
                    field.permission(), field.formatter(), field.formatterParamsSchema(), field.deprecated()));
        }
        return result;
    }

    private String schemaHash(List<DocumentTemplateDtos.MergeFieldDescriptorDto> fields) {
        return Json.sha256(Json.canonical(fields));
    }

    // ------------------------------------------------------------ validation

    public List<LoadedSource> loadSources(UUID templateVersionId) {
        var rows = query("doctpl.datasource.list",
                Map.of("template_version_id", templateVersionId, "size", 500)).rows();
        List<LoadedSource> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            result.add(new LoadedSource(row, findCatalog(Rows.str(row, "named_query_id"),
                    Rows.str(row, "plugin_key"))));
        }
        return result;
    }

    public DocumentTemplateDtos.DataSourceExecutionPlanDto validate(UUID templateVersionId,
            List<LoadedSource> sources, OffsetDateTime asOf) {
        List<DocumentTemplateDtos.DiagnosticDto> diagnostics = new ArrayList<>();
        Set<String> aliases = new LinkedHashSet<>();
        Set<String> sourceKeys = new LinkedHashSet<>();
        for (LoadedSource loaded : sources) {
            sourceKeys.add(Rows.str(loaded.row(), "source_key"));
        }
        int budget = 0;
        List<DocumentTemplateDtos.DataSourcePlanStepDto> planSteps = new ArrayList<>();
        for (LoadedSource loaded : sources) {
            Map<String, Object> row = loaded.row();
            String sourceKey = Rows.str(row, "source_key");
            if (loaded.catalog() == null) {
                diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_QUERY_NOT_ALLOWED, sourceKey, null,
                        "FAIL", Map.of("named_query_id", String.valueOf(Rows.str(row, "named_query_id")))));
                continue;
            }
            if (!loaded.catalog().available()) {
                diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_QUERY_NOT_ALLOWED, sourceKey, null,
                        "WARN", Map.of("reason", String.valueOf(loaded.catalog().unavailableReason()))));
            }
            String expectedHash = schemaHash(loaded.catalog().fields());
            String actualHash = Rows.str(row, "schema_hash");
            if (actualHash == null || !actualHash.equals(expectedHash)) {
                diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_SCHEMA_MISMATCH, sourceKey, null,
                        "FAIL", Map.of("expected", expectedHash, "actual", String.valueOf(actualHash))));
            }
            MergeCardinality cardinality = parseCardinality(Rows.str(row, "cardinality"));
            JsonNode sort = Rows.json(row, "default_sort");
            if (cardinality == MergeCardinality.MANY) {
                if (!sort.isArray() || sort.isEmpty()) {
                    diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_SORT_REQUIRED, sourceKey, null,
                            "FAIL", null));
                }
                int maxRows = Rows.integer(row, "max_rows", 1000);
                if (maxRows < 1 || maxRows > 50000) {
                    diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_ROW_LIMIT_EXCEEDED, sourceKey, null,
                            "FAIL", Map.of("max_rows", maxRows)));
                }
                budget += maxRows;
            } else {
                budget += 1;
            }
            JsonNode joinPath = Rows.json(row, "join_path");
            if (cardinality == MergeCardinality.MANY) {
                if (!joinPath.isArray() || joinPath.isEmpty() || joinPath.size() > 3) {
                    diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_JOIN_INVALID, sourceKey, null,
                            "FAIL", null));
                } else {
                    for (JsonNode step : joinPath) {
                        String from = step.path("from").asText("");
                        String target = from.contains(".") ? from.substring(0, from.indexOf('.')) : from;
                        if (!target.isBlank() && !"doc".equals(target) && !sourceKeys.contains(target)) {
                            diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_JOIN_INVALID, sourceKey,
                                    from, "FAIL", null));
                        }
                    }
                }
            }
            JsonNode fields = Rows.json(row, "field_schema");
            JsonNode aliasesNode = Rows.json(row, "field_aliases");
            if (fields.isArray()) {
                for (JsonNode field : fields) {
                    String alias = field.path("alias").asText(field.path("fieldPath").asText(""));
                    String aliasKey = sourceKey + "." + alias;
                    if (!aliases.add(aliasKey)) {
                        diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_ALIAS_CONFLICT, sourceKey,
                                alias, "FAIL", null));
                    }
                    if (aliasesNode.isObject() && aliasesNode.has(alias)) {
                        String mapped = aliasesNode.path(alias).asText();
                        if (!mapped.isBlank() && !mapped.equals(field.path("fieldPath").asText())) {
                            sourceKeys.add(sourceKey);
                        }
                    }
                }
            }
            planSteps.add(new DocumentTemplateDtos.DataSourcePlanStepDto(
                    sourceKey, parseKind(Rows.str(row, "source_kind")), Rows.str(row, "plugin_key"),
                    Rows.str(row, "named_query_id"), Rows.integer(row, "query_version", 1),
                    Rows.str(row, "schema_hash"), cardinality,
                    parseJoin(Rows.str(row, "join_type")),
                    jsonList(joinPath, DocumentTemplateDtos.JoinPathStepDto.class),
                    jsonList(sort, DocumentTemplateDtos.SortSpecDto.class),
                    Rows.integer(row, "max_rows", 1000), Rows.integer(row, "timeout_ms", 5000),
                    parseMissing(Rows.str(row, "on_missing")), Map.of()));
        }
        boolean requiredFailure = diagnostics.stream()
                .anyMatch(item -> "FAIL".equals(item.severity())
                        && sources.stream().anyMatch(source -> Rows.str(source.row(), "source_key").equals(item.sourceKey())
                        && Rows.bool(source.row(), "is_required", false)));
        String planHash = "sha256:" + Json.sha256(Json.canonical(Map.of(
                "template_version_id", templateVersionId.toString(),
                "manifest", MANIFEST_VERSION,
                "sources", planSteps)));
        boolean valid = !requiredFailure;
        return new DocumentTemplateDtos.DataSourceExecutionPlanDto(UUID.randomUUID(), templateVersionId,
                asOf, MANIFEST_VERSION, planSteps, budget, planHash, diagnostics, valid);
    }

    private <T> List<T> jsonList(JsonNode node, Class<T> type) {
        if (node == null || !node.isArray()) {
            return List.of();
        }
        List<T> result = new ArrayList<>();
        node.forEach(item -> result.add(Json.MAPPER.convertValue(item, type)));
        return result;
    }

    // -------------------------------------------------------------- field tree

    public DocumentTemplateDtos.MergeFieldTreeDto mergeFields(List<LoadedSource> sources) {
        List<DocumentTemplateDtos.MergeFieldGroupDto> groups = new ArrayList<>();
        List<DocumentTemplateDtos.DiagnosticDto> diagnostics = new ArrayList<>();
        for (LoadedSource loaded : sources) {
            Map<String, Object> row = loaded.row();
            groups.add(new DocumentTemplateDtos.MergeFieldGroupDto(
                    Rows.str(row, "source_key"), parseKind(Rows.str(row, "source_kind")),
                    Rows.str(row, "plugin_key"), Rows.str(row, "entity_type"),
                    Rows.str(row, "named_query_id"), Rows.integer(row, "query_version", 1),
                    Rows.str(row, "schema_hash"), parseCardinality(Rows.str(row, "cardinality")),
                    parseStatus(Rows.str(row, "status")),
                    fieldDescriptors(Rows.str(row, "source_key"), Rows.json(row, "field_schema"))));
            if (loaded.catalog() != null && !loaded.catalog().available()) {
                diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_QUERY_NOT_ALLOWED,
                        Rows.str(row, "source_key"), null, "WARN",
                        Map.of("reason", String.valueOf(loaded.catalog().unavailableReason()))));
            }
        }
        List<DocumentTemplateDtos.FormatterDto> formatters = List.of(
                new DocumentTemplateDtos.FormatterDto("num2words_vi", "doctpl.formatter.num2words_vi", null),
                new DocumentTemplateDtos.FormatterDto("num2words_en", "doctpl.formatter.num2words_en", null),
                new DocumentTemplateDtos.FormatterDto("formatCurrency", "doctpl.formatter.currency", null),
                new DocumentTemplateDtos.FormatterDto("formatDate", "doctpl.formatter.date", null),
                new DocumentTemplateDtos.FormatterDto("formatDateTime", "doctpl.formatter.datetime", null),
                new DocumentTemplateDtos.FormatterDto("vietQr", "doctpl.formatter.vietqr", null),
                new DocumentTemplateDtos.FormatterDto("formatBytes", "doctpl.formatter.bytes", null));
        return new DocumentTemplateDtos.MergeFieldTreeDto(groups, formatters,
                diagnostics.stream().filter(java.util.Objects::nonNull).toList());
    }

    public List<DocumentTemplateDtos.MergeFieldDescriptorDto> fieldDescriptors(String sourceKey, JsonNode schema) {
        List<DocumentTemplateDtos.MergeFieldDescriptorDto> fields = new ArrayList<>();
        if (schema == null || !schema.isArray()) {
            return fields;
        }
        for (JsonNode field : schema) {
            fields.add(new DocumentTemplateDtos.MergeFieldDescriptorDto(
                    field.path("fieldId").asText(sourceKey + "." + field.path("fieldPath").asText("")),
                    sourceKey, field.path("alias").asText(field.path("fieldPath").asText("")),
                    field.path("fieldPath").asText(""), parseFieldType(field.path("fieldType").asText("STRING")),
                    parseCardinality(field.path("cardinality").asText("ONE")),
                    field.path("nullable").asBoolean(true),
                    parseSensitivity(field.path("sensitivity").asText("INTERNAL")),
                    field.path("permission").asText("doctpl:template:read"),
                    field.path("formatter").asText(null), field.path("formatterParamsSchema"),
                    field.path("deprecated").asBoolean(false)));
        }
        return fields;
    }

    // ---------------------------------------------------------------- preview

    public DocumentTemplateDtos.DataSourcePreviewDto preview(LoadedSource loaded, UUID recordId,
                                                              JsonNode sampleOverride, JsonNode runtimeParams,
                                                              UUID branchId) {
        Map<String, Object> row = loaded.row();
        String sourceKey = Rows.str(row, "source_key");
        List<DocumentTemplateDtos.DiagnosticDto> diagnostics = new ArrayList<>();
        List<JsonNode> rows = new ArrayList<>();
        JsonNode sample = sampleOverride != null && sampleOverride.has(sourceKey)
                ? sampleOverride.get(sourceKey) : null;
        if (sample != null) {
            if (sample.isArray()) {
                for (JsonNode item : sample) {
                    rows.add(item);
                }
            } else {
                rows.add(sample);
            }
        } else {
            List<Map<String, Object>> fetched = fetchSource(loaded, recordId, branchId, runtimeParams, diagnostics);
            if (fetched == null || fetched.isEmpty()) {
                List<Map<String, Object>> samples = sampleRows(sourceKey, recordId);
                for (Map<String, Object> item : samples) {
                    rows.add(Json.MAPPER.valueToTree(item));
                }
            } else {
                for (Map<String, Object> item : fetched) {
                    rows.add(Json.MAPPER.valueToTree(item));
                }
            }
        }
        int limit = Math.min(Rows.integer(row, "max_rows", 1000), 50000);
        if (rows.size() > limit) {
            diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_ROW_LIMIT_EXCEEDED, sourceKey, null,
                    "FAIL", Map.of("max_rows", limit, "row_count", rows.size())));
            rows = rows.subList(0, limit);
        }
        ObjectNode provenance = Json.MAPPER.createObjectNode();
        provenance.put("source_key", sourceKey);
        provenance.put("row_count", rows.size());
        provenance.put("query_version", Rows.integer(row, "query_version", 1));
        provenance.put("schema_hash", Rows.str(row, "schema_hash"));
        provenance.put("as_of", OffsetDateTime.now().toString());
        return new DocumentTemplateDtos.DataSourcePreviewDto(sourceKey,
                fieldDescriptors(sourceKey, Rows.json(row, "field_schema")), rows.size(), rows,
                provenance, diagnostics);
    }

    private List<Map<String, Object>> fetchSource(LoadedSource loaded, UUID recordId, UUID branchId,
                                                  JsonNode runtimeParams,
                                                  List<DocumentTemplateDtos.DiagnosticDto> diagnostics) {
        Map<String, Object> row = loaded.row();
        String sourceKey = Rows.str(row, "source_key");
        String queryId = Rows.str(row, "named_query_id");
        String pluginKey = Rows.str(row, "plugin_key");
        if (loaded.catalog() == null || !loaded.catalog().available()) {
            diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_QUERY_NOT_ALLOWED, sourceKey, null,
                    "WARN", Map.of("named_query_id", String.valueOf(queryId))));
            return List.of();
        }
        Map<String, Object> params = new LinkedHashMap<>();
        try {
            boolean pagedCrossPlugin = false;
            switch (queryId) {
                case "employee.get", "form.response.get", "form.file.get" -> {
                    if (recordId != null) params.put("id", recordId);
                }
                case "employee.assignment.list" -> {
                    if (recordId != null) params.put("employee_id", recordId);
                    pagedCrossPlugin = true;
                }
                case "org-structure.branch.list", "instance.list", "workflow.instance.list", "doctpl.param.list" -> {
                    pagedCrossPlugin = true;
                }
                default -> {
                    // unknown named query -> no fetch
                }
            }
            if ("employee.get".equals(queryId) && recordId == null) {
                return List.of();
            }
            List<Map<String, Object>> rows;
            if (isCrossQuery(queryId)) {
                rows = fetchCrossQuery(queryId, params);
            } else {
                rows = pagedCrossPlugin
                        ? pageThrough(queryId, params)
                        : new ArrayList<>(query(queryId, params).rows());
            }
            if ("org-structure.branch.list".equals(queryId) && branchId != null) {
                rows.removeIf(item -> !branchId.toString().equals(Rows.str(item, "id")));
            }
            return rows;
        } catch (ApiException e) {
            diagnostics.add(diag(e.getCode(), sourceKey, null,
                    Rows.bool(row, "is_required", false) ? "FAIL" : "WARN",
                    Map.of("query_id", String.valueOf(queryId))));
            return List.of();
        } catch (Exception e) {
            LOG.debugf("Data source fetch failed source=%s query=%s: %s", sourceKey, queryId, e.getMessage());
            diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_FETCH_TIMEOUT, sourceKey, null,
                    Rows.bool(row, "is_required", false) ? "FAIL" : "WARN", null));
            return List.of();
        }
    }

    // ----------------------------------------------------------- merge context

    public MergeContext buildContext(Map<String, Object> template, Map<String, Object> version,
                                     List<LoadedSource> sources, UUID recordId, UUID branchId,
                                     JsonNode runtimeParams, boolean sampleFallback) {
        return buildContext(template, version, sources, recordId, branchId, runtimeParams,
                sampleFallback, null);
    }

    /**
     * Builds the merge context with optional caller-supplied merge data
     * (ADR-S14-002 §3): when {@code mergeData} is non-empty the caller has
     * already read its own data, so no cross-module source is fetched.
     */
    public MergeContext buildContext(Map<String, Object> template, Map<String, Object> version,
                                     List<LoadedSource> sources, UUID recordId, UUID branchId,
                                     JsonNode runtimeParams, boolean sampleFallback,
                                     Map<String, Object> mergeData) {
        ObjectNode context = Json.MAPPER.createObjectNode();
        ArrayNode provenance = Json.MAPPER.createArrayNode();
        List<DocumentTemplateDtos.DiagnosticDto> diagnostics = new ArrayList<>();
        ObjectNode paramsNode = runtimeParams == null || !runtimeParams.isObject()
                ? Json.MAPPER.createObjectNode() : (ObjectNode) runtimeParams;
        context.set("params", paramsNode);

        JsonNode branch = null;
        JsonNode response = null;
        for (LoadedSource loaded : sources) {
            Map<String, Object> row = loaded.row();
            String sourceKey = Rows.str(row, "source_key");
            String queryId = Rows.str(row, "named_query_id");
            List<Map<String, Object>> fetched = fetchSource(loaded, recordId, branchId, runtimeParams, diagnostics);
            if (fetched == null || fetched.isEmpty()) {
                if (!sampleFallback) {
                    if (Rows.bool(row, "is_required", false)
                            && !MergeMissingPolicy.EMPTY.name().equalsIgnoreCase(Rows.str(row, "on_missing"))) {
                        diagnostics.add(diag(DocumentTemplateErrorCode.DATA_SOURCE_NOT_FOUND, sourceKey, null,
                                "FAIL", null));
                    }
                    continue;
                }
                fetched = sampleRows(sourceKey, recordId);
            }
            applyAliases(fetched, Rows.json(row, "field_aliases"));
            if ("ONE".equalsIgnoreCase(Rows.str(row, "cardinality"))) {
                JsonNode value = fetched.isEmpty() ? Json.MAPPER.createObjectNode()
                        : Json.MAPPER.valueToTree(fetched.get(0));
                context.set(sourceKey, value);
                if (queryId.startsWith("org-structure.branch")) branch = value;
                if (queryId.startsWith("form.response")) response = value;
            } else {
                int maxRows = Rows.integer(row, "max_rows", 1000);
                List<Map<String, Object>> limited = fetched.size() > maxRows
                        ? fetched.subList(0, maxRows) : fetched;
                ArrayNode array = Json.MAPPER.createArrayNode();
                limited.forEach(item -> array.add(Json.MAPPER.valueToTree(item)));
                context.set(sourceKey, array);
            }
            ObjectNode sourceProvenance = Json.MAPPER.createObjectNode();
            sourceProvenance.put("source_key", sourceKey);
            sourceProvenance.put("query_version", Rows.integer(row, "query_version", 1));
            sourceProvenance.put("schema_hash", Rows.str(row, "schema_hash"));
            sourceProvenance.put("row_count", fetched.size());
            sourceProvenance.put("status", "OK");
            provenance.add(sourceProvenance);
        }

        ObjectNode doc = Json.MAPPER.createObjectNode();
        doc.put("code", Rows.str(template, "template_code") + "-"
                + (recordId == null ? "SAMPLE" : recordId.toString().substring(0, 8).toUpperCase(Locale.ROOT)));
        doc.put("template_name", Rows.str(template, "name"));
        doc.put("entity_type", Rows.str(template, "entity_type"));
        doc.put("record_id", recordId == null ? "" : recordId.toString());
        doc.put("issued_date", OffsetDateTime.now().toLocalDate().toString());
        doc.put("template_version", Rows.integer(version, "version_number", 1));
        doc.put("salary", paramsNode.path("salary").asDouble(25000000));
        doc.put("verify_code", "DTV-" + (recordId == null ? "SAMPLE" : recordId.toString().substring(0, 8)));
        doc.put("verify_url", "");
        context.set("doc", doc);

        ObjectNode org = Json.MAPPER.createObjectNode();
        if (branch != null && branch.isObject()) {
            branch.fields().forEachRemaining(entry -> org.set(entry.getKey(), entry.getValue()));
        }
        if (!org.has("name")) {
            org.put("name", paramsNode.path("org_name").asText("Công ty CP Open-ERP"));
        }
        if (!org.has("address")) {
            org.put("address", paramsNode.path("org_address").asText("12 Lý Thường Kiệt, Hà Nội"));
        }
        if (!org.has("phone")) {
            org.put("phone", paramsNode.path("org_phone").asText("024 7300 1234"));
        }
        if (!org.has("code")) {
            org.put("code", paramsNode.path("org_code").asText("OPENERP"));
        }
        if (!org.has("logo_url")) {
            org.put("logo_url", paramsNode.path("logo_url").asText(""));
        }
        context.set("org", org);

        // FORM seed convenience: expose a table-shaped view of answers.
        if (response != null && response.isObject()) {
            ArrayNode answers = Json.MAPPER.createArrayNode();
            JsonNode answersNode = response.path("answers");
            if (answersNode.isObject()) {
                answersNode.fields().forEachRemaining(entry -> {
                    ObjectNode rowNode = Json.MAPPER.createObjectNode();
                    rowNode.put("key", entry.getKey());
                    rowNode.put("label", readableLabel(entry.getKey()));
                    rowNode.put("value", entry.getValue().isTextual()
                            ? entry.getValue().asText() : entry.getValue().toString());
                    answers.add(rowNode);
                });
            }
            context.set("form_answers", answers);
        } else {
            ArrayNode answers = Json.MAPPER.createArrayNode();
            String[][] sampleAnswers = {
                {"purpose", "Mục đích đề xuất", "Mua sắm thiết bị văn phòng"},
                {"amount", "Số tiền dự kiến", "18.500.000 VNĐ"},
                {"deadline", "Thời hạn xử lý", "30/12/2026"},
                {"note", "Ghi chú", "Trình duyệt trước ngày 20/12/2026"},
            };
            for (String[] sampleAnswer : sampleAnswers) {
                ObjectNode rowNode = Json.MAPPER.createObjectNode();
                rowNode.put("key", sampleAnswer[0]);
                rowNode.put("label", sampleAnswer[1]);
                rowNode.put("value", sampleAnswer[2]);
                answers.add(rowNode);
            }
            context.set("form_answers", answers);
        }
        applyMergeData(context, mergeData);
        return new MergeContext(context, provenance, diagnostics);
    }

    /**
     * Merges caller-supplied merge data into the render context. Object roots
     * already built by this service ({@code doc}, {@code org}) are merged
     * field-by-field so template defaults stay available; other keys are set
     * as-is. Values are never logged.
     */
    private void applyMergeData(ObjectNode context, Map<String, Object> mergeData) {
        if (mergeData == null || mergeData.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Object> entry : mergeData.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isBlank() || entry.getValue() == null) {
                continue;
            }
            JsonNode value = Json.MAPPER.valueToTree(entry.getValue());
            JsonNode existing = context.get(key);
            if (("doc".equals(key) || "org".equals(key))
                    && existing != null && existing.isObject() && value.isObject()) {
                ((ObjectNode) existing).setAll((ObjectNode) value);
            } else {
                context.set(key, value);
            }
        }
    }

    private void applyAliases(List<Map<String, Object>> rows, JsonNode aliases) {
        if (aliases == null || !aliases.isObject() || aliases.isEmpty()) {
            return;
        }
        for (Map<String, Object> row : rows) {
            aliases.fields().forEachRemaining(entry -> {
                String alias = entry.getKey();
                String path = entry.getValue().asText("");
                if (!path.isBlank() && row.containsKey(path) && !row.containsKey(alias)) {
                    row.put(alias, row.get(path));
                }
            });
        }
    }

    public List<Map<String, Object>> sampleRows(String sourceKey, UUID recordId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        switch (sourceKey) {
            case "employee" -> rows.add(new LinkedHashMap<>(Map.of(
                    "full_name", "Nguyễn Văn An", "employee_code", "EMP-0001",
                    "job_title", "Chuyên viên Nhân sự", "department_name", "Phòng Nhân sự",
                    "hire_date", "2023-03-01", "work_email", "an.nguyen@example.com",
                    "phone", "0901 234 567", "date_of_birth", "1995-08-20",
                    "national_id", "001095012345", "current_address", "Quận Cầu Giấy, Hà Nội")));
            case "branch" -> rows.add(new LinkedHashMap<>(Map.of(
                    "name", "Công ty CP Open-ERP", "code", "CN-HN", "phone", "024 7300 1234",
                    "address", "Tòa nhà Sunrise, 12 Lý Thường Kiệt, Hà Nội", "logo_url", "")));
            case "employee_assignments" -> {
                rows.add(new LinkedHashMap<>(Map.of("job_title", "Chuyên viên Nhân sự",
                        "valid_from", "2023-03-01", "valid_to", "2024-12-31", "branch_id", "CN-HN")));
                rows.add(new LinkedHashMap<>(Map.of("job_title", "Chuyên viên Nhân sự cấp cao",
                        "valid_from", "2025-01-01", "valid_to", "", "branch_id", "CN-HN")));
            }
            case "form_response" -> rows.add(new LinkedHashMap<>(Map.of(
                    "id", recordId == null ? "SAMPLE-RESPONSE" : recordId.toString(),
                    "form_version", 1, "responder_email", "an.nguyen@example.com",
                    "submitted_at", OffsetDateTime.now().toString(), "status", "SUBMITTED",
                    "answers", Map.of("purpose", "Mua sắm thiết bị văn phòng",
                            "amount", 18500000, "deadline", "2026-12-30"))));
            case "form_files" -> {
                rows.add(new LinkedHashMap<>(Map.of("original_name", "bao-gia-thiet-bi.pdf",
                        "content_type", "application/pdf", "size_bytes", 482133, "scan_status", "CLEAN")));
                rows.add(new LinkedHashMap<>(Map.of("original_name", "danh-sach-nhan-su.xlsx",
                        "content_type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "size_bytes", 18422, "scan_status", "CLEAN")));
            }
            case "approval" -> {
                rows.add(new LinkedHashMap<>(Map.of("status", "APPROVED",
                        "completed_at", "2026-12-02T09:15:00Z", "step_name", "Trưởng phòng")));
                rows.add(new LinkedHashMap<>(Map.of("status", "APPROVED",
                        "completed_at", "2026-12-03T14:40:00Z", "step_name", "Giám đốc")));
            }
            default -> rows.add(new LinkedHashMap<>(Map.of("value", "Giá trị mẫu")));
        }
        return rows;
    }

    private String readableLabel(String key) {
        return switch (key) {
            case "purpose" -> "Mục đích đề xuất";
            case "amount" -> "Số tiền dự kiến";
            case "deadline" -> "Thời hạn xử lý";
            case "note" -> "Ghi chú";
            default -> key;
        };
    }

    // --------------------------------------------------------------- helpers

    private DocumentTemplateDtos.DiagnosticDto diag(String code, String sourceKey, String fieldPath,
                                                    String severity, Map<String, Object> params) {
        return new DocumentTemplateDtos.DiagnosticDto(code, sourceKey, fieldPath, severity,
                params == null ? null : Json.MAPPER.valueToTree(params));
    }

    private static MergeCardinality parseCardinality(String value) {
        try {
            return MergeCardinality.valueOf(value == null ? "ONE" : value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return MergeCardinality.ONE;
        }
    }

    private static MergeJoinType parseJoin(String value) {
        if (value == null) return null;
        try {
            return MergeJoinType.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return null;
        }
    }

    private static MergeMissingPolicy parseMissing(String value) {
        try {
            return MergeMissingPolicy.valueOf(value == null ? "FAIL" : value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return MergeMissingPolicy.FAIL;
        }
    }

    private static MergeSourceKind parseKind(String value) {
        try {
            return MergeSourceKind.valueOf(value == null ? "ENTITY" : value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return MergeSourceKind.ENTITY;
        }
    }

    private static MergeDataSourceStatus parseStatus(String value) {
        try {
            return MergeDataSourceStatus.valueOf(value == null ? "DRAFT" : value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return MergeDataSourceStatus.DRAFT;
        }
    }

    private static MergeFieldType parseFieldType(String value) {
        try {
            return MergeFieldType.valueOf(value == null ? "STRING" : value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return MergeFieldType.STRING;
        }
    }

    private static MergeSensitivityLevel parseSensitivity(String value) {
        try {
            return MergeSensitivityLevel.valueOf(value == null ? "INTERNAL" : value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return MergeSensitivityLevel.INTERNAL;
        }
    }

    private static boolean isCrossQuery(String queryId) {
        return switch (queryId) {
            case "employee.get", "employee.list", "employee.assignment.list",
                    "form.response.get", "form.response.list", "form.file.get", "form.file.list",
                    "instance.list", "workflow.instance.list", "org-structure.branch.list" -> true;
            default -> false;
        };
    }

    /**
     * Resolves a cross-module named query through in-process module ports
     * (ADR-S22-002 §2.5.2 X1–X4, X6). Paginated sources are drained through
     * every page ({@link #pageThroughPort}) so the merge context never stops at
     * a fixed page size.
     */
    private List<Map<String, Object>> fetchCrossQuery(String queryId, Map<String, Object> params) {
        return switch (queryId) {
            case "employee.get" -> {
                UUID id = uuid(params.get("id"));
                if (id == null) {
                    throw new IllegalArgumentException("Missing required parameter: id");
                }
                yield requirePort(employeeDirectory, "employee").findProfile(id)
                        .map(view -> List.<Map<String, Object>>of(view.toRow()))
                        .orElseGet(List::of);
            }
            case "employee.list" -> pageThroughPort((page, size) -> requirePort(employeeDirectory, "employee")
                    .listProfiles(str(params.get("status")), page, size));
            case "employee.assignment.list" -> pageThroughPort((page, size) -> requirePort(employeeDirectory, "employee")
                    .listAssignments(uuid(params.get("employee_id")), page, size));
            case "form.response.get" -> {
                UUID id = uuid(params.get("id"));
                if (id == null) {
                    throw new IllegalArgumentException("Missing required parameter: id");
                }
                yield requirePort(formResponses, "form").findResponse(id)
                        .map(view -> List.<Map<String, Object>>of(view.toRow()))
                        .orElseGet(List::of);
            }
            case "form.response.list" -> pageThroughPort((page, size) -> requirePort(formResponses, "form")
                    .listResponses(uuid(params.get("form_id")), page, size));
            case "form.file.get" -> {
                UUID id = uuid(params.get("id"));
                if (id != null) {
                    yield requirePort(formResponses, "form").findFile(id)
                            .map(view -> List.<Map<String, Object>>of(view.toRow()))
                            .orElseGet(List::of);
                }
                yield requirePort(formResponses, "form")
                        .listFiles(uuid(params.get("response_id")), null, 0, CROSS_PLUGIN_PAGE_SIZE)
                        .items().stream().map(view -> view.toRow()).toList();
            }
            case "form.file.list" -> pageThroughPort((page, size) -> requirePort(formResponses, "form")
                    .listFiles(uuid(params.get("response_id")), uuid(params.get("form_id")), page, size));
            case "instance.list", "workflow.instance.list" ->
                    pageThroughPort((page, size) -> requirePort(workflowInstances, "workflow")
                            .listInstances(uuid(params.get("id")), uuid(params.get("definition_id")),
                                    str(params.get("source_ref")), str(params.get("status")), page, size));
            case "org-structure.branch.list" ->
                    pageThroughPort((page, size) -> requirePort(organizationDirectory, "org-structure")
                            .listBranches(str(params.get("status")), page, size));
            default -> throw new IllegalArgumentException("Unsupported document-template queryId: " + queryId);
        };
    }

    private static <P> P requirePort(Instance<P> port, String moduleKey) {
        if (port == null || port.isUnsatisfied()) {
            throw new ApiException(403, "MODULE_DISABLED_FOR_TENANT",
                    "Module port is not available.",
                    Map.of(com.vn9melody.openerp.plugin.sdk.api.ResponseKey.MODULE.getKey(), moduleKey));
        }
        return port.get();
    }

    private static <T> List<Map<String, Object>> pageThroughPort(
            BiFunction<Integer, Integer, PageResult<T>> fetch) {
        List<Map<String, Object>> all = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            PageResult<T> result = fetch.apply(page, CROSS_PLUGIN_PAGE_SIZE);
            List<T> items = result.items();
            if (items.isEmpty()) {
                break;
            }
            for (T item : items) {
                all.add(toRow(item));
            }
            if (items.size() < CROSS_PLUGIN_PAGE_SIZE || !result.hasNext()) {
                break;
            }
            if (result.totalItems() > 0 && all.size() >= result.totalItems()) {
                break;
            }
        }
        return all;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> toRow(Object view) {
        if (view instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        try {
            return (Map<String, Object>) view.getClass().getMethod("toRow").invoke(view);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Port view does not expose toRow(): " + view.getClass().getName(), e);
        }
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static UUID uuid(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof UUID uuid) {
            return uuid;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid UUID: " + text);
        }
    }

    private List<Map<String, Object>> pageThrough(String queryId, Map<String, Object> baseParams) {
        List<Map<String, Object>> all = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            Map<String, Object> pageParams = new LinkedHashMap<>(baseParams);
            pageParams.put("page", page);
            pageParams.put("size", CROSS_PLUGIN_PAGE_SIZE);
            PluginQueryResult res = query(queryId, pageParams);
            List<Map<String, Object>> rows = res.rows();
            if (rows.isEmpty()) {
                break;
            }
            all.addAll(rows);
            if (rows.size() < CROSS_PLUGIN_PAGE_SIZE) {
                break;
            }
            if (res.totalRows() > 0 && all.size() >= res.totalRows()) {
                break;
            }
        }
        return all;
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    public static double number(JsonNode value) {
        if (value == null || !value.isNumber()) return 0;
        return BigDecimal.valueOf(value.asDouble()).doubleValue();
    }
}
