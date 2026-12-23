package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.TaskDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Shared CRM request/response DTO records (DES-API-S14-001 1.1 §2). */
public final class CrmCommonDtos {
    private CrmCommonDtos() {}

    public record DeletedDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.DELETED) Boolean deleted) {}

    public record BranchOptionDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.IS_DEFAULT) Boolean isDefault) {}

    public record EmployeeOptionDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId) {}

    public record PipelineStageOptionDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.STAGE_TYPE) String stageType,
            @JsonProperty(CrmResponseKey.Json.WIN_PROBABILITY) BigDecimal winProbability,
            @JsonProperty(CrmResponseKey.Json.SORT_ORDER) Integer sortOrder,
            @JsonProperty(CrmResponseKey.Json.REQUIRED_FIELDS) JsonNode requiredFields) {}

    public record PipelineOptionDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.IS_DEFAULT) Boolean isDefault,
            @JsonProperty(CrmResponseKey.Json.STAGES) List<PipelineStageOptionDto> stages) {}

    public record LeadCountsDto(
            @JsonProperty(CrmResponseKey.Json.TOTAL) long total,
            @JsonProperty(CrmResponseKey.Json.NEW) long newCount,
            @JsonProperty(CrmResponseKey.Json.CONTACTED) long contacted,
            @JsonProperty(CrmResponseKey.Json.QUALIFIED) long qualified,
            @JsonProperty(CrmResponseKey.Json.UNQUALIFIED) long unqualified,
            @JsonProperty(CrmResponseKey.Json.CONVERTED) long converted,
            @JsonProperty(CrmResponseKey.Json.RECLAIMED) long reclaimed) {}

    public record OverviewDto(
            @JsonProperty(CrmResponseKey.Json.GENERATED_AT) Instant generatedAt,
            @JsonProperty(CrmResponseKey.Json.LEAD_COUNTS) LeadCountsDto leadCounts,
            @JsonProperty(CrmResponseKey.Json.OPEN_OPPORTUNITY_COUNT) long openOpportunityCount,
            @JsonProperty(CrmResponseKey.Json.WEIGHTED_PIPELINE_AMOUNT) BigDecimal weightedPipelineAmount,
            @JsonProperty(CrmResponseKey.Json.PENDING_ORDERS) long pendingOrders,
            @JsonProperty(CrmResponseKey.Json.AR_DUE_AMOUNT) BigDecimal arDueAmount,
            @JsonProperty(CrmResponseKey.Json.TICKETS_SLA) long ticketsSlaBreached,
            @JsonProperty(CrmResponseKey.Json.MY_TASKS) List<TaskDto> myTasks,
            @JsonProperty(CrmResponseKey.Json.COUNT) long myTaskCount) {}

    public record CrmContextDto(
            @JsonProperty(CrmResponseKey.Json.USER_ID) UUID userId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.DEFAULT_BRANCH_ID) UUID defaultBranchId,
            @JsonProperty(CrmResponseKey.Json.DEFAULT_PIPELINE_ID) UUID defaultPipelineId,
            @JsonProperty(CrmResponseKey.Json.DEFAULT_PRICE_LIST_ID) UUID defaultPriceListId,
            @JsonProperty(CrmResponseKey.Json.DATA_SCOPE) String dataScope,
            @JsonProperty(CrmResponseKey.Json.BRANCHES) List<BranchOptionDto> branches,
            @JsonProperty(CrmResponseKey.Json.PIPELINES) List<PipelineOptionDto> pipelines,
            @JsonProperty(CrmResponseKey.Json.PERMISSIONS) List<String> permissions,
            @JsonProperty(CrmResponseKey.Json.ROLES) List<String> roles,
            @JsonProperty(CrmResponseKey.Json.EMPLOYEES) List<EmployeeOptionDto> employees) {}

    public record DuplicateMatchDto(
            @JsonProperty(CrmResponseKey.Json.ENTITY_TYPE) String entityType,
            @JsonProperty(CrmResponseKey.Json.ENTITY_ID) UUID entityId,
            @JsonProperty(CrmResponseKey.Json.ENTITY_CODE) String entityCode,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.FIELD) String field,
            @JsonProperty(CrmResponseKey.Json.MATCHED_TYPE) String matchedType) {}

    public record DuplicateCheckResultDto(
            @JsonProperty(CrmResponseKey.Json.MATCHES) List<DuplicateMatchDto> matches,
            @JsonProperty(CrmResponseKey.Json.MODE) String mode,
            @JsonProperty(CrmResponseKey.Json.COUNT) int count) {}

    public record ExportResultDto(
            @JsonProperty(CrmResponseKey.Json.DOWNLOAD_URL) String downloadUrl,
            @JsonProperty(CrmResponseKey.Json.ROW_COUNT) long rowCount,
            @JsonProperty(CrmResponseKey.Json.FORMAT) String format,
            @JsonProperty(CrmResponseKey.Json.GENERATED_AT) Instant generatedAt) {}
}
