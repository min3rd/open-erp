package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugins.doctpl.data.PluginDataClient;
import com.vn9melody.openerp.plugins.doctpl.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Read-only four-layer audit lineage: approvals, diffs, snapshots and ledger. */
@ApplicationScoped
public class AuditService {

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    public PagedData<DocumentTemplateDtos.AuditLineageItemDto> lineage(String entityType, UUID recordId,
            UUID templateId, String tab, int page, int size) {
        List<DocumentTemplateDtos.AuditLineageItemDto> items = new ArrayList<>();
        String selected = tab == null || tab.isBlank() ? "all" : tab.toLowerCase();
        if (selected.equals("all") || selected.equals("approval")) {
            for (Map<String, Object> row : query("doctpl.approval.list", Map.of("size", 500)).rows()) {
                ObjectNode metadata = Json.MAPPER.createObjectNode();
                metadata.put("action", Rows.str(row, "action"));
                metadata.put("target_type", Rows.str(row, "target_type"));
                metadata.put("comment", Rows.str(row, "comment"));
                items.add(new DocumentTemplateDtos.AuditLineageItemDto("APPROVAL_" + Rows.str(row, "action"),
                        Rows.time(row, "created_at"), Rows.str(row, "maker_user_id"), null, null, metadata));
            }
        }
        if (selected.equals("all") || selected.equals("lineage")) {
            for (Map<String, Object> row : query("doctpl.output.list", Map.of("size", 500)).rows()) {
                if (recordId != null && !recordId.toString().equals(Rows.str(row, "source_record_id"))) continue;
                if (entityType != null && !entityType.isBlank()
                        && !entityType.equals(Rows.str(row, "source_entity_type"))) continue;
                if (templateId != null && !templateId.toString().equals(Rows.str(row, "template_id"))) continue;
                ObjectNode metadata = Json.MAPPER.createObjectNode();
                metadata.put("output_format", Rows.str(row, "output_format"));
                metadata.put("action_mode", Rows.str(row, "action_mode"));
                metadata.put("copy_number", Rows.integer(row, "copy_number", 0));
                metadata.set("provenance", Rows.json(row, "provenance_manifest"));
                items.add(new DocumentTemplateDtos.AuditLineageItemDto("OUTPUT_" + Rows.str(row, "action_mode"),
                        Rows.time(row, "created_at"), Rows.str(row, "created_by"),
                        Rows.uuid(row, "id"), Rows.str(row, "sha256_hash"), metadata));
            }
        }
        if (selected.equals("all") || selected.equals("print-log")) {
            for (Map<String, Object> row : query("doctpl.ledger.list", Map.of("size", 500)).rows()) {
                if (recordId != null && !recordId.toString().equals(Rows.str(row, "snapshot_id"))) continue;
                items.add(new DocumentTemplateDtos.AuditLineageItemDto(Rows.str(row, "event_type"),
                        Rows.time(row, "created_at"), Rows.str(row, "actor_id"),
                        Rows.uuid(row, "snapshot_id"), null, Rows.json(row, "metadata")));
            }
        }
        if (selected.equals("all") || selected.equals("diff")) {
            for (Map<String, Object> row : query("doctpl.diff.list", Map.of("size", 500)).rows()) {
                if (templateId != null && !templateId.toString().equals(Rows.str(row, "template_id"))) continue;
                items.add(new DocumentTemplateDtos.AuditLineageItemDto("TEMPLATE_DIFF",
                        Rows.time(row, "created_at"), Rows.str(row, "actor_id"), null,
                        Rows.str(row, "after_blob_sha256"), Rows.json(row, "changed_fields")));
            }
        }
        items.sort(Comparator.comparing(DocumentTemplateDtos.AuditLineageItemDto::occurredAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int from = Math.min(items.size(), safePage * safeSize);
        int to = Math.min(items.size(), from + safeSize);
        return PagedData.of(items.subList(from, to), safePage, safeSize, items.size());
    }

    private PluginQueryResult query(String queryId, Map<String, ?> params) {
        return client.query(queryId, DocumentTemplateTypedQueries.build(queryId, params, context), params);
    }
}
