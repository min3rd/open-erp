package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReceivableLedgerEntryDto;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** CRM Audit 4-layer / Lineage / Export DTO records (DES-API §5.15). */
public final class CrmAuditDtos {
    private CrmAuditDtos() {}

    public record ApprovalHistoryDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.WORKFLOW_INSTANCE_ID) UUID workflowInstanceId,
            @JsonProperty(CrmResponseKey.Json.STEP_NO) Integer stepNo,
            @JsonProperty(CrmResponseKey.Json.DECISION) String decision,
            @JsonProperty(CrmResponseKey.Json.ACTOR_ID) UUID actorId,
            @JsonProperty(CrmResponseKey.Json.ACTOR_ROLE) String actorRole,
            @JsonProperty(CrmResponseKey.Json.COMMENT) String comment,
            @JsonProperty(CrmResponseKey.Json.DECIDED_AT) Instant decidedAt,
            @JsonProperty(CrmResponseKey.Json.SOURCE_EVENT_ID) UUID sourceEventId) {}

    public record FieldDiffDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.FIELD_NAME) String fieldName,
            @JsonProperty(CrmResponseKey.Json.OLD_VALUE) JsonNode oldValue,
            @JsonProperty(CrmResponseKey.Json.NEW_VALUE) JsonNode newValue,
            @JsonProperty(CrmResponseKey.Json.REASON) String reason,
            @JsonProperty(CrmResponseKey.Json.CHANGED_BY) UUID changedBy,
            @JsonProperty(CrmResponseKey.Json.CHANGED_AT) Instant changedAt,
            @JsonProperty(CrmResponseKey.Json.WORKFLOW_INSTANCE_ID) UUID workflowInstanceId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_EVENT_ID) UUID sourceEventId) {}

    public record LineageNodeDto(
            @JsonProperty(CrmResponseKey.Json.TYPE) String type,
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name) {}

    public record LineageEdgeDto(
            @JsonProperty(CrmResponseKey.Json.FROM_TYPE) String fromType,
            @JsonProperty(CrmResponseKey.Json.FROM_ID) UUID fromId,
            @JsonProperty(CrmResponseKey.Json.TO_TYPE) String toType,
            @JsonProperty(CrmResponseKey.Json.TO_ID) UUID toId,
            @JsonProperty(CrmResponseKey.Json.RELATION) String relation,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record LineageGraphDto(
            @JsonProperty(CrmResponseKey.Json.NODES) List<LineageNodeDto> nodes,
            @JsonProperty(CrmResponseKey.Json.EDGES) List<LineageEdgeDto> edges) {}

    public record AuditBundleDto(
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.APPROVAL_HISTORY) List<ApprovalHistoryDto> approvalHistory,
            @JsonProperty(CrmResponseKey.Json.FIELD_DIFFS) List<FieldDiffDto> fieldDiffs,
            @JsonProperty(CrmResponseKey.Json.LINEAGE) LineageGraphDto lineage,
            @JsonProperty(CrmResponseKey.Json.LEDGER_REFS) List<ReceivableLedgerEntryDto> ledgerRefs) {}

    public record ExportAuditRequest(
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.FROM) LocalDate dateFrom,
            @JsonProperty(CrmResponseKey.Json.TO) LocalDate dateTo,
            @JsonProperty(CrmResponseKey.Json.FORMAT) String format) {}
}
