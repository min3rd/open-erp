package com.vn9melody.openerp.plugins.purchasing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.purchasing.entity.PurApprovalLogs;
import com.vn9melody.openerp.plugins.purchasing.entity.PurDocumentLineage;
import com.vn9melody.openerp.plugins.purchasing.entity.PurFieldAuditDiffs;
import com.vn9melody.openerp.plugins.purchasing.repository.PurApprovalLogsRepository;
import com.vn9melody.openerp.plugins.purchasing.repository.PurDocumentLineageRepository;
import com.vn9melody.openerp.plugins.purchasing.repository.PurFieldAuditDiffsRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.UUID;

/** Append-only 4-layer audit trail writer (DEC-S15-05; AC-21). */
@ApplicationScoped
public class PurchasingAuditService {

    @Inject ObjectMapper mapper;
    @Inject @PersistenceUnit("pu-purchasing") PurApprovalLogsRepository approvalLogs;
    @Inject @PersistenceUnit("pu-purchasing") PurFieldAuditDiffsRepository fieldDiffs;
    @Inject @PersistenceUnit("pu-purchasing") PurDocumentLineageRepository lineage;

    public void logApproval(UUID tenantId, String entityType, UUID entityId, int stepNo,
                            UUID actorUserId, String actorRole, String decision,
                            String comment, String channel, boolean demo) {
        PurApprovalLogs row = new PurApprovalLogs();
        row.id = UUID.randomUUID();
        row.tenantId = tenantId;
        row.entityType = entityType;
        row.entityId = entityId;
        row.stepNo = stepNo;
        row.actorUserId = actorUserId;
        row.actorRole = actorRole;
        row.decision = decision;
        row.comment = comment;
        row.deviceChannel = channel == null ? "WEB" : channel;
        row.isDemoData = demo;
        row.decidedAt = Instant.now();
        approvalLogs.persist(row);
    }

    public void logDiff(UUID tenantId, String entityType, UUID entityId, String fieldName,
                        Object oldVal, Object newVal, String reason, UUID actorUserId, boolean demo) {
        PurFieldAuditDiffs row = new PurFieldAuditDiffs();
        row.id = UUID.randomUUID();
        row.tenantId = tenantId;
        row.entityType = entityType;
        row.entityId = entityId;
        row.fieldName = fieldName;
        row.oldValueJson = toJson(oldVal);
        row.newValueJson = toJson(newVal);
        row.reason = reason;
        row.isDemoData = demo;
        row.changedBy = actorUserId;
        row.changedAt = Instant.now();
        fieldDiffs.persist(row);
    }

    public void linkDocs(UUID tenantId, String fromType, UUID fromId, String fromCode,
                         String toType, UUID toId, String toCode, String relationType, boolean demo) {
        long exists = lineage.count(
                "tenantId = ?1 and fromDocType = ?2 and fromDocId = ?3 and toDocType = ?4 and toDocId = ?5 and relationType = ?6",
                tenantId, fromType, fromId, toType, toId, relationType);
        if (exists > 0) return;
        PurDocumentLineage edge = new PurDocumentLineage();
        edge.id = UUID.randomUUID();
        edge.tenantId = tenantId;
        edge.fromDocType = fromType;
        edge.fromDocId = fromId;
        edge.fromDocCode = fromCode;
        edge.toDocType = toType;
        edge.toDocId = toId;
        edge.toDocCode = toCode;
        edge.relationType = relationType;
        edge.isDemoData = demo;
        edge.createdAt = Instant.now();
        lineage.persist(edge);
    }

    private JsonNode toJson(Object value) {
        if (value == null) return null;
        if (value instanceof JsonNode jn) return jn;
        return mapper.valueToTree(value);
    }
}
