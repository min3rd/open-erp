package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.doctpl.data.PluginDataClient;
import com.vn9melody.openerp.plugins.doctpl.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeCardinality;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeDataSourceStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeJoinType;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeMissingPolicy;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeSourceKind;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** CRUD, validation and preview for per-version merge data sources. */
@ApplicationScoped
public class DataSourceService {

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    MergeContextService mergeContext;

    @Inject
    TemplateRegistryService registry;

    public List<DocumentTemplateDtos.DataSourceCatalogItemDto> catalog(String pluginKey, String entityType,
            String sourceKind, String query) {
        return mergeContext.catalogDtos(pluginKey, entityType, sourceKind, query);
    }

    public List<DocumentTemplateDtos.MergeDataSourceDescriptorDto> list(UUID templateId, UUID versionId) {
        registry.loadVersion(versionId);
        return mergeContext.loadSources(versionId).stream()
                .map(loaded -> descriptor(loaded.row())).toList();
    }

    public DocumentTemplateDtos.MergeDataSourceDescriptorDto get(UUID versionId, String sourceKey) {
        return descriptor(find(versionId, sourceKey));
    }

    public DocumentTemplateDtos.MergeDataSourceDescriptorDto create(UUID templateId, UUID versionId,
            DocumentTemplateDtos.DataSourceBindingDto request) {
        registry.loadVersion(versionId);
        if (request == null || request.sourceKey() == null
                || !request.sourceKey().matches("^[a-z][a-z0-9_]{1,63}$")) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST,
                    "source_key must match [a-z][a-z0-9_]{1,63}");
        }
        if (mergeContext.loadSources(versionId).stream()
                .anyMatch(source -> request.sourceKey().equals(Rows.str(source.row(), "source_key")))) {
            throw new ApiException(409, DocumentTemplateErrorCode.DATA_SOURCE_ALIAS_CONFLICT,
                    "source_key already exists in this template version");
        }
        MergeContextService.CatalogSource catalog = mergeContext.findCatalog(request.namedQueryId(), request.pluginKey());
        if (catalog == null) {
            throw new ApiException(422, DocumentTemplateErrorCode.DATA_SOURCE_QUERY_NOT_ALLOWED,
                    "The named query is not in the data source allowlist");
        }
        List<DocumentTemplateDtos.MergeFieldDescriptorDto> fields = request.fieldSchema() != null
                && !request.fieldSchema().isEmpty() ? request.fieldSchema()
                : rebindFields(catalog.fields(), request.sourceKey());
        String schemaHash = Json.sha256(Json.canonical(fields));
        MergeCardinality cardinality = request.cardinality() == null
                ? catalog.cardinality() : request.cardinality();
        List<DocumentTemplateDtos.JoinPathStepDto> joinPath = request.joinPath();
        MergeJoinType joinType = request.joinType();
        if (cardinality == MergeCardinality.MANY) {
            if (joinPath == null || joinPath.isEmpty()) {
                joinPath = List.of(new DocumentTemplateDtos.JoinPathStepDto(
                        request.sourceKey() + ".source_ref", "doc.record_id"));
            }
            if (joinType == null) joinType = MergeJoinType.LEFT;
        } else {
            joinPath = List.of();
            joinType = null;
        }
        List<DocumentTemplateDtos.SortSpecDto> sort = request.defaultSort();
        if (cardinality == MergeCardinality.MANY && (sort == null || sort.isEmpty())) {
            String firstField = fields.isEmpty() ? "id" : fields.get(0).fieldPath();
            sort = List.of(new DocumentTemplateDtos.SortSpecDto(firstField, "ASC"));
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("template_id", templateId);
        params.put("template_version_id", versionId);
        params.put("source_key", request.sourceKey());
        params.put("source_kind", (request.sourceKind() == null ? catalog.sourceKind() : request.sourceKind()).name());
        params.put("plugin_key", request.pluginKey() == null ? catalog.pluginKey() : request.pluginKey());
        params.put("entity_type", request.entityType() == null ? catalog.entityType() : request.entityType());
        params.put("named_query_id", request.namedQueryId());
        params.put("query_version", request.queryVersion() <= 0 ? catalog.queryVersion() : request.queryVersion());
        params.put("schema_hash", schemaHash);
        params.put("cardinality", cardinality.name());
        params.put("join_type", joinType == null ? null : joinType.name());
        params.put("join_path", Json.write(joinPath));
        params.put("field_aliases", Json.write(request.fieldAliases() == null ? Map.of() : request.fieldAliases()));
        params.put("field_schema", Json.write(fields));
        params.put("default_sort", Json.write(sort == null ? List.of() : sort));
        params.put("max_rows", request.maxRows() <= 0 ? 1000 : request.maxRows());
        params.put("timeout_ms", request.timeoutMs() <= 0 ? 5000 : request.timeoutMs());
        params.put("is_required", request.required());
        params.put("on_missing", (request.onMissing() == null
                ? MergeMissingPolicy.EMPTY : request.onMissing()).name());
        params.put("status", MergeDataSourceStatus.DRAFT.name());
        params.put("validation_errors", "[]");
        params.put("provenance_policy", Json.write(request.provenancePolicy() == null
                ? new DocumentTemplateDtos.ProvenancePolicyDto(true, true, List.of())
                : request.provenancePolicy()));
        params.put("is_system_readonly", false);
        params.put("row_version", 0);
        params.put("created_by", context.userId());
        params.put("updated_at", OffsetDateTime.now());
        var row = write("doctpl.datasource.insert", params).first();
        return descriptor(find(versionId, request.sourceKey()));
    }

    public DocumentTemplateDtos.MergeDataSourceDescriptorDto update(UUID versionId, String sourceKey,
            DocumentTemplateDtos.DataSourceBindingDto request) {
        Map<String, Object> existing = find(versionId, sourceKey);
        int currentRowVersion = Rows.integer(existing, "row_version", 0);
        if (request != null && request.rowVersion() >= 0 && request.rowVersion() != currentRowVersion) {
            throw new ApiException(409, DocumentTemplateErrorCode.DATA_SOURCE_VERSION_CONFLICT,
                    "Data source binding is stale", Map.of("row_version", request.rowVersion(),
                            "current_row_version", currentRowVersion));
        }
        MergeContextService.CatalogSource catalog = mergeContext.findCatalog(
                request != null && request.namedQueryId() != null ? request.namedQueryId()
                        : Rows.str(existing, "named_query_id"),
                request != null && request.pluginKey() != null ? request.pluginKey()
                        : Rows.str(existing, "plugin_key"));
        if (catalog == null) {
            throw new ApiException(422, DocumentTemplateErrorCode.DATA_SOURCE_QUERY_NOT_ALLOWED,
                    "The named query is not in the data source allowlist");
        }
        List<DocumentTemplateDtos.MergeFieldDescriptorDto> fields = request != null && request.fieldSchema() != null
                && !request.fieldSchema().isEmpty() ? request.fieldSchema()
                : rebindFields(catalog.fields(), sourceKey);
        MergeCardinality cardinality = request != null && request.cardinality() != null
                ? request.cardinality() : parseCardinality(Rows.str(existing, "cardinality"));
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", Rows.uuid(existing, "id"));
        params.put("source_kind", (request != null && request.sourceKind() != null
                ? request.sourceKind() : catalog.sourceKind()).name());
        params.put("plugin_key", request != null && request.pluginKey() != null
                ? request.pluginKey() : catalog.pluginKey());
        params.put("entity_type", request != null && request.entityType() != null
                ? request.entityType() : catalog.entityType());
        params.put("named_query_id", request != null && request.namedQueryId() != null
                ? request.namedQueryId() : Rows.str(existing, "named_query_id"));
        params.put("query_version", request != null && request.queryVersion() > 0
                ? request.queryVersion() : Rows.integer(existing, "query_version", 1));
        params.put("schema_hash", Json.sha256(Json.canonical(fields)));
        params.put("cardinality", cardinality.name());
        params.put("join_type", cardinality == MergeCardinality.MANY
                ? (request != null && request.joinType() != null ? request.joinType().name()
                : Rows.str(existing, "join_type")) : null);
        params.put("join_path", Json.write(request != null && request.joinPath() != null
                ? request.joinPath() : Rows.json(existing, "join_path")));
        params.put("field_aliases", Json.write(request != null && request.fieldAliases() != null
                ? request.fieldAliases() : Map.of()));
        params.put("field_schema", Json.write(fields));
        params.put("default_sort", Json.write(request != null && request.defaultSort() != null
                ? request.defaultSort() : Rows.json(existing, "default_sort")));
        params.put("max_rows", request != null && request.maxRows() > 0
                ? request.maxRows() : Rows.integer(existing, "max_rows", 1000));
        params.put("timeout_ms", request != null && request.timeoutMs() > 0
                ? request.timeoutMs() : Rows.integer(existing, "timeout_ms", 5000));
        params.put("is_required", request != null ? request.required()
                : Rows.bool(existing, "is_required", false));
        params.put("on_missing", request != null && request.onMissing() != null
                ? request.onMissing().name() : Rows.str(existing, "on_missing"));
        params.put("status", MergeDataSourceStatus.DRAFT.name());
        params.put("validation_errors", "[]");
        params.put("provenance_policy", Json.write(request != null && request.provenancePolicy() != null
                ? request.provenancePolicy() : Rows.json(existing, "provenance_policy")));
        params.put("row_version", currentRowVersion + 1);
        params.put("updated_at", OffsetDateTime.now());
        write("doctpl.datasource.update", params);
        return descriptor(find(versionId, sourceKey));
    }

    public void delete(UUID versionId, String sourceKey) {
        Map<String, Object> existing = find(versionId, sourceKey);
        Map<String, Object> version = registry.loadVersion(versionId);
        List<String> inUse = new ArrayList<>();
        for (String text : TemplateExpressions.collectLayoutStrings(Rows.json(version, "visual_layout"))) {
            for (String tag : TemplateExpressions.usedTags(text)) {
                if (tag.equals(sourceKey) || tag.startsWith(sourceKey + ".")) {
                    inUse.add(tag);
                }
            }
        }
        if (!inUse.isEmpty()) {
            throw new ApiException(409, DocumentTemplateErrorCode.DATA_SOURCE_IN_USE,
                    "Data source fields are still used by the template",
                    Map.of("fields", inUse));
        }
        write("doctpl.datasource.delete", Map.of("id", Rows.uuid(existing, "id")));
    }

    public DocumentTemplateDtos.DataSourceExecutionPlanDto validate(UUID versionId) {
        List<MergeContextService.LoadedSource> sources = mergeContext.loadSources(versionId);
        var plan = mergeContext.validate(versionId, sources, OffsetDateTime.now());
        for (MergeContextService.LoadedSource source : sources) {
            String sourceKey = Rows.str(source.row(), "source_key");
            List<DocumentTemplateDtos.DiagnosticDto> errors = plan.diagnostics().stream()
                    .filter(item -> sourceKey.equals(item.sourceKey())).toList();
            boolean fail = errors.stream().anyMatch(item -> "FAIL".equals(item.severity()));
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("id", Rows.uuid(source.row(), "id"));
            params.put("status", fail ? MergeDataSourceStatus.DRAFT.name()
                    : MergeDataSourceStatus.VALIDATED.name());
            params.put("validation_errors", Json.write(errors));
            params.put("updated_at", OffsetDateTime.now());
            write("doctpl.datasource.update", params);
        }
        return plan;
    }

    public DocumentTemplateDtos.DataSourcePreviewDto preview(UUID versionId,
            DocumentTemplateDtos.DataSourcePreviewRequest request) {
        Map<String, Object> row = find(versionId,
                request == null || request.sourceKey() == null ? firstSourceKey(versionId) : request.sourceKey());
        MergeContextService.CatalogSource catalog = mergeContext.findCatalog(
                Rows.str(row, "named_query_id"), Rows.str(row, "plugin_key"));
        return mergeContext.preview(new MergeContextService.LoadedSource(row, catalog),
                request == null ? null : request.recordId(),
                request == null ? null : request.sampleOverride(),
                request == null ? null : request.runtimeParams(), null);
    }

    private String firstSourceKey(UUID versionId) {
        List<MergeContextService.LoadedSource> sources = mergeContext.loadSources(versionId);
        return sources.isEmpty() ? "" : Rows.str(sources.get(0).row(), "source_key");
    }

    private Map<String, Object> find(UUID versionId, String sourceKey) {
        var sources = mergeContext.loadSources(versionId);
        return sources.stream().filter(source -> sourceKey.equals(Rows.str(source.row(), "source_key")))
                .map(MergeContextService.LoadedSource::row)
                .findFirst()
                .orElseThrow(() -> new ApiException(404, DocumentTemplateErrorCode.DATA_SOURCE_NOT_FOUND,
                        "Data source was not found"));
    }

    private List<DocumentTemplateDtos.MergeFieldDescriptorDto> rebindFields(
            List<DocumentTemplateDtos.MergeFieldDescriptorDto> fields, String sourceKey) {
        List<DocumentTemplateDtos.MergeFieldDescriptorDto> result = new ArrayList<>();
        for (DocumentTemplateDtos.MergeFieldDescriptorDto field : fields) {
            result.add(new DocumentTemplateDtos.MergeFieldDescriptorDto(
                    sourceKey + "." + field.fieldPath(), sourceKey, field.alias(), field.fieldPath(),
                    field.fieldType(), field.cardinality(), field.nullable(), field.sensitivity(),
                    field.permission(), field.formatter(), field.formatterParamsSchema(), field.deprecated()));
        }
        return result;
    }

    public DocumentTemplateDtos.MergeDataSourceDescriptorDto descriptor(Map<String, Object> row) {
        List<DocumentTemplateDtos.JoinPathStepDto> joinPath = new ArrayList<>();
        JsonNode joinNode = Rows.json(row, "join_path");
        if (joinNode.isArray()) {
            joinNode.forEach(item -> joinPath.add(new DocumentTemplateDtos.JoinPathStepDto(
                    item.path("from").asText(""), item.path("to").asText(""))));
        }
        List<DocumentTemplateDtos.SortSpecDto> sort = new ArrayList<>();
        JsonNode sortNode = Rows.json(row, "default_sort");
        if (sortNode.isArray()) {
            sortNode.forEach(item -> sort.add(new DocumentTemplateDtos.SortSpecDto(
                    item.path("field").asText(""), item.path("direction").asText("ASC"))));
        }
        List<DocumentTemplateDtos.DiagnosticDto> errors = new ArrayList<>();
        JsonNode errorNode = Rows.json(row, "validation_errors");
        if (errorNode.isArray()) {
            errorNode.forEach(item -> errors.add(new DocumentTemplateDtos.DiagnosticDto(
                    item.path("code").asText(""), item.path("sourceKey").asText(null),
                    item.path("fieldPath").asText(null), item.path("severity").asText("FAIL"),
                    item.path("params"))));
        }
        Map<String, String> aliases = new LinkedHashMap<>();
        JsonNode aliasNode = Rows.json(row, "field_aliases");
        if (aliasNode.isObject()) {
            aliasNode.fields().forEachRemaining(entry -> aliases.put(entry.getKey(), entry.getValue().asText()));
        }
        JsonNode provenance = Rows.json(row, "provenance_policy");
        DocumentTemplateDtos.ProvenancePolicyDto policy = new DocumentTemplateDtos.ProvenancePolicyDto(
                provenance.path("includeRecordIds").asBoolean(true),
                provenance.path("includeRowCounts").asBoolean(true),
                Json.stringList(provenance.path("fingerprintFields")));
        return new DocumentTemplateDtos.MergeDataSourceDescriptorDto(Rows.uuid(row, "id"),
                Rows.uuid(row, "template_version_id"), Rows.str(row, "source_key"),
                MergeSourceKind.valueOf(Rows.str(row, "source_kind")), Rows.str(row, "plugin_key"),
                Rows.str(row, "entity_type"), Rows.str(row, "named_query_id"),
                Rows.integer(row, "query_version", 1), Rows.str(row, "schema_hash"),
                parseCardinality(Rows.str(row, "cardinality")),
                Rows.str(row, "join_type") == null ? null : MergeJoinType.valueOf(Rows.str(row, "join_type")),
                joinPath, aliases,
                mergeContext.fieldDescriptors(Rows.str(row, "source_key"), Rows.json(row, "field_schema")),
                sort, Rows.integer(row, "max_rows", 1000), Rows.integer(row, "timeout_ms", 5000),
                Rows.bool(row, "is_required", false),
                MergeMissingPolicy.valueOf(Rows.str(row, "on_missing")),
                MergeDataSourceStatus.valueOf(Rows.str(row, "status")), errors, policy,
                Rows.integer(row, "row_version", 0), Rows.time(row, "updated_at"));
    }

    private PluginQueryResult write(String queryId, Map<String, ?> params) {
        return client.write(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }

    private MergeCardinality parseCardinality(String value) {
        try {
            return MergeCardinality.valueOf(value == null ? "ONE" : value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return MergeCardinality.ONE;
        }
    }
}
