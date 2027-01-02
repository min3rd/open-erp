package com.vn9melody.openerp.plugins.accounting.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.accounting.entity.AccApprovalLogs;
import com.vn9melody.openerp.plugins.accounting.entity.AccDocumentLineage;
import com.vn9melody.openerp.plugins.accounting.entity.AccFieldAuditDiffs;
import com.vn9melody.openerp.plugins.accounting.repository.AccApprovalLogsRepository;
import com.vn9melody.openerp.plugins.accounting.repository.AccDocumentLineageRepository;
import com.vn9melody.openerp.plugins.accounting.repository.AccFieldAuditDiffsRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.UUID;

/** Append-only 4-layer audit trail writer for Accounting (DEC-S17-05; AC-20). */
@ApplicationScoped
public class AccountingAuditService {

    @Inject ObjectMapper mapper;
    @Inject @PersistenceUnit("pu-accounting") AccApprovalLogsRepository approvalLogs;
    @Inject @PersistenceUnit("pu-accounting") AccFieldAuditDiffsRepository fieldDiffs;
    @Inject @PersistenceUnit("pu-accounting") AccDocumentLineageRepository lineage;

    public void logApproval(UUID tenantId, String entityType, UUID entityId, int stepNo,
                            String action, UUID actorUserId, String actorRole,
                            String comment, boolean demo) {
        AccApprovalLogs row = new AccApprovalLogs();
        row.id = UUID.randomUUID();
        row.tenantId = tenantId;
        row.entityType = entityType;
        row.entityId = entityId;
        row.stepNo = stepNo;
        row.action = action;
        row.actorUserId = actorUserId;
        row.actorRole = actorRole;
        row.comment = comment;
        row.isDemoData = demo;
        row.createdAt = Instant.now();
        approvalLogs.persist(row);
    }

    public void logDiff(UUID tenantId, String entityType, UUID entityId, String severity,
                        Object beforeVal, Object afterVal, String reason, UUID actorUserId, boolean demo) {
        AccFieldAuditDiffs row = new AccFieldAuditDiffs();
        row.id = UUID.randomUUID();
        row.tenantId = tenantId;
        row.entityType = entityType;
        row.entityId = entityId;
        row.severity = severity == null ? "INFO" : severity;
        row.beforeJson = toJson(beforeVal);
        row.afterJson = toJson(afterVal);
        row.reason = reason;
        row.actorUserId = actorUserId;
        row.isDemoData = demo;
        row.createdAt = Instant.now();
        fieldDiffs.persist(row);
    }

    public void linkDocs(UUID tenantId, String sourceModule, String srcType, UUID srcId, String srcCode,
                         String tgtType, UUID tgtId, String tgtCode, String relationType, boolean demo) {
        long exists = lineage.count(
                "tenantId = ?1 and sourceType = ?2 and sourceId = ?3 and targetType = ?4 and targetId = ?5 and relationType = ?6",
                tenantId, srcType, srcId, tgtType, tgtId, relationType);
        if (exists > 0) return;
        AccDocumentLineage edge = new AccDocumentLineage();
        edge.id = UUID.randomUUID();
        edge.tenantId = tenantId;
        edge.sourceModule = sourceModule == null ? "accounting" : sourceModule;
        edge.sourceType = srcType;
        edge.sourceId = srcId;
        edge.sourceCode = srcCode;
        edge.targetType = tgtType;
        edge.targetId = tgtId;
        edge.targetCode = tgtCode;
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
