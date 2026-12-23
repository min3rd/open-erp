package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** CRM Pipeline / Opportunity / Kanban / Forecast DTO records (DES-API §5.4). */
public final class CrmOpportunityDtos {
    private CrmOpportunityDtos() {}

    public record CreateStageRequest(
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.SORT_ORDER) Integer sortOrder,
            @JsonProperty(CrmResponseKey.Json.WIN_PROBABILITY) BigDecimal winProbability,
            @JsonProperty(CrmResponseKey.Json.STAGE_TYPE) String stageType,
            @JsonProperty(CrmResponseKey.Json.GUARDRAILS) JsonNode guardrails,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record UpdateStageRequest(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.SORT_ORDER) Integer sortOrder,
            @JsonProperty(CrmResponseKey.Json.WIN_PROBABILITY) BigDecimal winProbability,
            @JsonProperty(CrmResponseKey.Json.STAGE_TYPE) String stageType,
            @JsonProperty(CrmResponseKey.Json.GUARDRAILS) JsonNode guardrails,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record CreatePipelineRequest(
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.IS_DEFAULT) Boolean isDefault,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.SORT_ORDER) Integer sortOrder,
            @JsonProperty(CrmResponseKey.Json.STAGES) List<CreateStageRequest> stages) {}

    public record UpdatePipelineRequest(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.IS_DEFAULT) Boolean isDefault,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.SORT_ORDER) Integer sortOrder) {}

    public record PipelineStageDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.PIPELINE_ID) UUID pipelineId,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.SORT_ORDER) Integer sortOrder,
            @JsonProperty(CrmResponseKey.Json.WIN_PROBABILITY) BigDecimal winProbability,
            @JsonProperty(CrmResponseKey.Json.STAGE_TYPE) String stageType,
            @JsonProperty(CrmResponseKey.Json.GUARDRAILS) JsonNode guardrails,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record PipelineDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.IS_DEFAULT) Boolean isDefault,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.SORT_ORDER) Integer sortOrder,
            @JsonProperty(CrmResponseKey.Json.STAGES) List<PipelineStageDto> stages,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record CreateOpportunityRequest(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.PIPELINE_ID) UUID pipelineId,
            @JsonProperty(CrmResponseKey.Json.STAGE_ID) UUID stageId,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_AMOUNT) BigDecimal expectedAmount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.PROBABILITY) BigDecimal probability,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_CLOSE_DATE) LocalDate expectedCloseDate,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_LEAD_ID) UUID sourceLeadId,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record UpdateOpportunityRequest(
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.STAGE_ID) UUID stageId,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_AMOUNT) BigDecimal expectedAmount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.PROBABILITY) BigDecimal probability,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_CLOSE_DATE) LocalDate expectedCloseDate,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record MoveStageRequest(
            @JsonProperty(CrmResponseKey.Json.STAGE_ID) UUID stageId,
            @JsonProperty(CrmResponseKey.Json.LOST_REASON_CODE) String lostReasonCode,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record CloseOpportunityRequest(
            @JsonProperty(CrmResponseKey.Json.OUTCOME) String outcome,
            @JsonProperty(CrmResponseKey.Json.LOST_REASON_CODE) String lostReasonCode,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record OpportunityListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY_CODE) String opportunityCode,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.PIPELINE_ID) UUID pipelineId,
            @JsonProperty(CrmResponseKey.Json.STAGE_ID) UUID stageId,
            @JsonProperty(CrmResponseKey.Json.STAGE_NAME) String stageName,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_AMOUNT) BigDecimal expectedAmount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.PROBABILITY) BigDecimal probability,
            @JsonProperty(CrmResponseKey.Json.WEIGHTED_AMOUNT) BigDecimal weightedAmount,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_CLOSE_DATE) LocalDate expectedCloseDate,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.LOST_REASON_CODE) String lostReasonCode,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record OpportunityDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY_CODE) String opportunityCode,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.PIPELINE_ID) UUID pipelineId,
            @JsonProperty(CrmResponseKey.Json.STAGE_ID) UUID stageId,
            @JsonProperty(CrmResponseKey.Json.STAGE_NAME) String stageName,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_AMOUNT) BigDecimal expectedAmount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.PROBABILITY) BigDecimal probability,
            @JsonProperty(CrmResponseKey.Json.WEIGHTED_AMOUNT) BigDecimal weightedAmount,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_CLOSE_DATE) LocalDate expectedCloseDate,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.LOST_REASON_CODE) String lostReasonCode,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_LEAD_ID) UUID sourceLeadId,
            @JsonProperty(CrmResponseKey.Json.STAGE_ENTERED_AT) Instant stageEnteredAt,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.ARCHIVED_AT) Instant archivedAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record OpportunityBoardColumnDto(
            @JsonProperty(CrmResponseKey.Json.STAGE_ID) UUID stageId,
            @JsonProperty(CrmResponseKey.Json.STAGE_CODE) String stageCode,
            @JsonProperty(CrmResponseKey.Json.STAGE_NAME) String stageName,
            @JsonProperty(CrmResponseKey.Json.STAGE_TYPE) String stageType,
            @JsonProperty(CrmResponseKey.Json.SORT_ORDER) Integer sortOrder,
            @JsonProperty(CrmResponseKey.Json.WIN_PROBABILITY) BigDecimal winProbability,
            @JsonProperty(CrmResponseKey.Json.ITEMS) List<OpportunityListItemDto> items,
            @JsonProperty(CrmResponseKey.Json.TOTAL_ITEMS) long totalItems,
            @JsonProperty(CrmResponseKey.Json.HAS_MORE) boolean hasMore,
            @JsonProperty(CrmResponseKey.Json.TOTAL_EXPECTED_AMOUNT) BigDecimal totalExpectedAmount,
            @JsonProperty(CrmResponseKey.Json.TOTAL_WEIGHTED_AMOUNT) BigDecimal totalWeightedAmount) {}

    public record OpportunityBoardDto(
            @JsonProperty(CrmResponseKey.Json.PIPELINE_ID) UUID pipelineId,
            @JsonProperty(CrmResponseKey.Json.PIPELINE_CODE) String pipelineCode,
            @JsonProperty(CrmResponseKey.Json.PIPELINE_NAME) String pipelineName,
            @JsonProperty(CrmResponseKey.Json.STAGES) List<OpportunityBoardColumnDto> stages) {}
}
