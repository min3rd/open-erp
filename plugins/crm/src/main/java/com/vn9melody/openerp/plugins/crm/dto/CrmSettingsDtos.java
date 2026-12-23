package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** CRM Tenant Settings (US-24) DTO records (DES-API §5.14). */
public final class CrmSettingsDtos {
    private CrmSettingsDtos() {}

    public record CrmTenantSettingsDto(
            @JsonProperty(CrmResponseKey.Json.SETTINGS_ID) UUID settingsId,
            @JsonProperty(CrmResponseKey.Json.LEAD_LAYER_ENABLED) Boolean leadLayerEnabled,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_APPROVAL_THRESHOLD_PCT) BigDecimal discountApprovalThresholdPct,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_APPROVAL_THRESHOLD_AMOUNT) BigDecimal discountApprovalThresholdAmount,
            @JsonProperty(CrmResponseKey.Json.PREORDER_BACKORDER_ENABLED) Boolean preorderBackorderEnabled,
            @JsonProperty(CrmResponseKey.Json.CSAT_ENABLED) Boolean csatEnabled,
            @JsonProperty(CrmResponseKey.Json.CREDIT_OVERRIDE_ENABLED) Boolean creditOverrideEnabled,
            @JsonProperty(CrmResponseKey.Json.LEAD_SLA_HOURS) Integer leadSlaHours,
            @JsonProperty(CrmResponseKey.Json.SLA_WORK_HOURS) JsonNode slaWorkHours,
            @JsonProperty(CrmResponseKey.Json.WORKFLOW_DEFINITION_MAP) JsonNode workflowDefinitionMap,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.TIMEZONE) String timezone,
            @JsonProperty(CrmResponseKey.Json.SETTINGS_VERSION) Integer settingsVersion,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record UpdateSettingsRequest(
            @JsonProperty(CrmResponseKey.Json.LEAD_LAYER_ENABLED) Boolean leadLayerEnabled,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_APPROVAL_THRESHOLD_PCT) BigDecimal discountApprovalThresholdPct,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_APPROVAL_THRESHOLD_AMOUNT) BigDecimal discountApprovalThresholdAmount,
            @JsonProperty(CrmResponseKey.Json.PREORDER_BACKORDER_ENABLED) Boolean preorderBackorderEnabled,
            @JsonProperty(CrmResponseKey.Json.CSAT_ENABLED) Boolean csatEnabled,
            @JsonProperty(CrmResponseKey.Json.CREDIT_OVERRIDE_ENABLED) Boolean creditOverrideEnabled,
            @JsonProperty(CrmResponseKey.Json.LEAD_SLA_HOURS) Integer leadSlaHours,
            @JsonProperty(CrmResponseKey.Json.SLA_WORK_HOURS) JsonNode slaWorkHours,
            @JsonProperty(CrmResponseKey.Json.WORKFLOW_DEFINITION_MAP) JsonNode workflowDefinitionMap,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.TIMEZONE) String timezone) {}

    public record CreateAssignmentRuleRequest(
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_CODE) String sourceCode,
            @JsonProperty(CrmResponseKey.Json.STRATEGY) String strategy,
            @JsonProperty(CrmResponseKey.Json.TARGET_EMPLOYEE_IDS) List<UUID> targetEmployeeIds,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) Integer priority,
            @JsonProperty(CrmResponseKey.Json.SLA_FIRST_CONTACT_HOURS) Integer slaFirstContactHours,
            @JsonProperty(CrmResponseKey.Json.AUTO_RECLAIM) Boolean autoReclaim,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record UpdateAssignmentRuleRequest(
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_CODE) String sourceCode,
            @JsonProperty(CrmResponseKey.Json.STRATEGY) String strategy,
            @JsonProperty(CrmResponseKey.Json.TARGET_EMPLOYEE_IDS) List<UUID> targetEmployeeIds,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) Integer priority,
            @JsonProperty(CrmResponseKey.Json.SLA_FIRST_CONTACT_HOURS) Integer slaFirstContactHours,
            @JsonProperty(CrmResponseKey.Json.AUTO_RECLAIM) Boolean autoReclaim,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record LeadAssignmentRuleDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_CODE) String sourceCode,
            @JsonProperty(CrmResponseKey.Json.STRATEGY) String strategy,
            @JsonProperty(CrmResponseKey.Json.TARGET_EMPLOYEE_IDS) List<UUID> targetEmployeeIds,
            @JsonProperty(CrmResponseKey.Json.NEXT_POINTER) Integer nextPointer,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) Integer priority,
            @JsonProperty(CrmResponseKey.Json.SLA_FIRST_CONTACT_HOURS) Integer slaFirstContactHours,
            @JsonProperty(CrmResponseKey.Json.AUTO_RECLAIM) Boolean autoReclaim,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record CreateDuplicateRuleRequest(
            @JsonProperty(CrmResponseKey.Json.FIELD_CODE) String fieldCode,
            @JsonProperty(CrmResponseKey.Json.MODE) String mode,
            @JsonProperty(CrmResponseKey.Json.APPLIES_TO) String appliesTo,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record UpdateDuplicateRuleRequest(
            @JsonProperty(CrmResponseKey.Json.MODE) String mode,
            @JsonProperty(CrmResponseKey.Json.APPLIES_TO) String appliesTo,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record DuplicateRuleDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.FIELD_CODE) String fieldCode,
            @JsonProperty(CrmResponseKey.Json.MODE) String mode,
            @JsonProperty(CrmResponseKey.Json.APPLIES_TO) String appliesTo,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record CreateSlaPolicyRequest(
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.FIRST_RESPONSE_HOURS) BigDecimal firstResponseHours,
            @JsonProperty(CrmResponseKey.Json.RESOLUTION_HOURS) BigDecimal resolutionHours,
            @JsonProperty(CrmResponseKey.Json.WORK_HOURS) JsonNode workHours,
            @JsonProperty(CrmResponseKey.Json.PAUSE_ON_WAITING_CUSTOMER) Boolean pauseOnWaitingCustomer,
            @JsonProperty(CrmResponseKey.Json.WARNING_PCT) Integer warningPct,
            @JsonProperty(CrmResponseKey.Json.ESCALATION_USER_IDS) List<UUID> escalationUserIds,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record UpdateSlaPolicyRequest(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.FIRST_RESPONSE_HOURS) BigDecimal firstResponseHours,
            @JsonProperty(CrmResponseKey.Json.RESOLUTION_HOURS) BigDecimal resolutionHours,
            @JsonProperty(CrmResponseKey.Json.WORK_HOURS) JsonNode workHours,
            @JsonProperty(CrmResponseKey.Json.PAUSE_ON_WAITING_CUSTOMER) Boolean pauseOnWaitingCustomer,
            @JsonProperty(CrmResponseKey.Json.WARNING_PCT) Integer warningPct,
            @JsonProperty(CrmResponseKey.Json.ESCALATION_USER_IDS) List<UUID> escalationUserIds,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record SlaPolicyDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.FIRST_RESPONSE_HOURS) BigDecimal firstResponseHours,
            @JsonProperty(CrmResponseKey.Json.RESOLUTION_HOURS) BigDecimal resolutionHours,
            @JsonProperty(CrmResponseKey.Json.WORK_HOURS) JsonNode workHours,
            @JsonProperty(CrmResponseKey.Json.PAUSE_ON_WAITING_CUSTOMER) Boolean pauseOnWaitingCustomer,
            @JsonProperty(CrmResponseKey.Json.WARNING_PCT) Integer warningPct,
            @JsonProperty(CrmResponseKey.Json.ESCALATION_USER_IDS) List<UUID> escalationUserIds,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}
}
