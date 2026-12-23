package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import com.vn9melody.openerp.plugins.crm.entity.CrmApprovalHistory;
import com.vn9melody.openerp.plugins.crm.entity.CrmFieldDiff;
import com.vn9melody.openerp.plugins.crm.entity.CrmLineageEdge;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import com.vn9melody.openerp.plugins.crm.repository.CrmApprovalHistoryRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLineageEdgeRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * CRM 4-layer audit writers: approval history, before/after field diffs,
 * lineage edges and idempotency inbox rows (all append-only tables).
 */
@ApplicationScoped
public class CrmAuditService {

    @Inject
    @PersistenceUnit("pu-crm")
    CrmFieldDiffRepository fieldDiffs;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmApprovalHistoryRepository approvalHistory;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLineageEdgeRepository lineageEdges;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;
    @Inject ObjectMapper objectMapper;

    public record Change(String field, Object oldValue, Object newValue) {}

    public void recordDiff(UUID tenantId, UUID actorId, String entityType, UUID entityId,
                           String fieldName, Object oldValue, Object newValue, String reason) {
        CrmFieldDiff diff = new CrmFieldDiff();
        diff.id = UUID.randomUUID();
        diff.tenantId = tenantId;
        diff.entityType = entityType;
        diff.entityId = entityId;
        diff.fieldName = fieldName;
        diff.oldValue = toNode(oldValue);
        diff.newValue = toNode(newValue);
        diff.reason = reason;
        diff.changedBy = actorId;
        diff.changedAt = Instant.now();
        fieldDiffs.persist(diff);
    }

    public void recordDiffIfChanged(UUID tenantId, UUID actorId, String entityType, UUID entityId,
                                    String fieldName, Object oldValue, Object newValue, String reason) {
        if (sameValue(oldValue, newValue)) {
            return;
        }
        recordDiff(tenantId, actorId, entityType, entityId, fieldName, oldValue, newValue, reason);
    }

    public void recordChanges(UUID tenantId, UUID actorId, String entityType, UUID entityId,
                              String reason, List<Change> changes) {
        for (Change change : changes) {
            if (change == null || sameValue(change.oldValue(), change.newValue())) {
                continue;
            }
            recordDiff(tenantId, actorId, entityType, entityId, change.field(),
                change.oldValue(), change.newValue(), reason);
        }
    }

    public CrmApprovalHistory recordApproval(UUID tenantId, String entityType, UUID entityId,
                                             UUID workflowInstanceId, Integer stepNo,
                                             ApprovalDecision decision, UUID actorId,
                                             String actorRole, String comment, Instant decidedAt) {
        CrmApprovalHistory row = new CrmApprovalHistory();
        row.id = UUID.randomUUID();
        row.tenantId = tenantId;
        row.entityType = entityType;
        row.entityId = entityId;
        row.workflowInstanceId = workflowInstanceId;
        row.stepNo = stepNo;
        row.decision = decision;
        row.actorId = actorId;
        row.actorRole = actorRole;
        row.comment = comment;
        row.decidedAt = decidedAt == null ? Instant.now() : decidedAt;
        row.createdAt = Instant.now();
        approvalHistory.persist(row);
        return row;
    }

    public void recordLineage(UUID tenantId, UUID actorId, String fromType, UUID fromId,
                              String toType, UUID toId, LineageRelation relation) {
        if (fromId == null || toId == null) {
            return;
        }
        long existing = lineageEdges.count(
            "tenantId = ?1 and fromType = ?2 and fromId = ?3 and toType = ?4 and toId = ?5 "
                + "and relation = ?6",
            tenantId, fromType, fromId, toType, toId, relation);
        if (existing > 0) {
            return;
        }
        CrmLineageEdge edge = new CrmLineageEdge();
        edge.id = UUID.randomUUID();
        edge.tenantId = tenantId;
        edge.fromType = fromType;
        edge.fromId = fromId;
        edge.toType = toType;
        edge.toId = toId;
        edge.relation = relation;
        edge.createdAt = Instant.now();
        edge.createdBy = actorId;
        lineageEdges.persist(edge);
    }

    public void recordProcessedEvent(UUID tenantId, UUID eventId, String eventType,
                                     String sourceModule, String aggregateId, String resultCode) {
        if (eventId == null) {
            return;
        }
        long existing = processedEvents.count("tenantId = ?1 and eventId = ?2", tenantId, eventId);
        if (existing > 0) {
            return;
        }
        CrmProcessedEvent row = new CrmProcessedEvent();
        row.id = UUID.randomUUID();
        row.tenantId = tenantId;
        row.eventId = eventId;
        row.eventType = eventType;
        row.sourceModule = sourceModule;
        row.aggregateId = aggregateId;
        row.processedAt = Instant.now();
        row.resultCode = resultCode;
        processedEvents.persist(row);
    }

    public JsonNode toNode(Object value) {
        if (value == null) {
            return NullNode.getInstance();
        }
        if (value instanceof JsonNode node) {
            return node;
        }
        return objectMapper.valueToTree(value);
    }

    public boolean sameValue(Object left, Object right) {
        JsonNode leftNode = toNode(left);
        JsonNode rightNode = toNode(right);
        return nodesEqual(leftNode, rightNode);
    }

    private static boolean nodesEqual(JsonNode left, JsonNode right) {
        boolean leftAbsent = absent(left);
        boolean rightAbsent = absent(right);
        if (leftAbsent && rightAbsent) {
            return true;
        }
        if (leftAbsent || rightAbsent) {
            return false;
        }
        return Objects.equals(left, right);
    }

    private static boolean absent(JsonNode node) {
        return node == null || node.isNull() || node.isMissingNode();
    }

    /** Builds a list of changes from a map of field -> [oldValue, newValue]. */
    public static List<Change> changes(Object... fieldOldNew) {
        List<Change> out = new ArrayList<>();
        for (int i = 0; i + 2 < fieldOldNew.length; i += 3) {
            out.add(new Change(String.valueOf(fieldOldNew[i]), fieldOldNew[i + 1], fieldOldNew[i + 2]));
        }
        return out;
    }
}
