package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DuplicateMatchDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** CRM Lead request/response DTO records (DES-API-S14-001 1.1 §2, §5.2). */
public final class CrmLeadDtos {
    private CrmLeadDtos() {}

    public record CreateLeadRequest(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.COMPANY_NAME) String companyName,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.SOURCE_CODE) String sourceCode,
            @JsonProperty(CrmResponseKey.Json.INDUSTRY_CODE) String industryCode,
            @JsonProperty(CrmResponseKey.Json.REFERRER_TYPE) String referrerType,
            @JsonProperty(CrmResponseKey.Json.REFERRER_EMPLOYEE_ID) UUID referrerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACCOUNT_ID) UUID referrerAccountId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NAME) String referrerName,
            @JsonProperty(CrmResponseKey.Json.REFERRER_PHONE) String referrerPhone,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NOTE) String referrerNote,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record UpdateLeadRequest(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.COMPANY_NAME) String companyName,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.SOURCE_CODE) String sourceCode,
            @JsonProperty(CrmResponseKey.Json.INDUSTRY_CODE) String industryCode,
            @JsonProperty(CrmResponseKey.Json.REFERRER_TYPE) String referrerType,
            @JsonProperty(CrmResponseKey.Json.REFERRER_EMPLOYEE_ID) UUID referrerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACCOUNT_ID) UUID referrerAccountId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NAME) String referrerName,
            @JsonProperty(CrmResponseKey.Json.REFERRER_PHONE) String referrerPhone,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NOTE) String referrerNote,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record AssignLeadRequest(
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.REASON) String reason) {}

    public record ContactInput(
            @JsonProperty(CrmResponseKey.Json.FULL_NAME) String fullName,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.ROLE) String role,
            @JsonProperty(CrmResponseKey.Json.IS_PRIMARY) Boolean isPrimary) {}

    public record OpportunityInput(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.PIPELINE_ID) UUID pipelineId,
            @JsonProperty(CrmResponseKey.Json.STAGE_ID) UUID stageId,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_AMOUNT) BigDecimal expectedAmount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.PROBABILITY) BigDecimal probability,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_CLOSE_DATE) LocalDate expectedCloseDate,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId) {}

    public record ConvertLeadRequest(
            @JsonProperty(CrmResponseKey.Json.MODE) String mode,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.CREATE_OPPORTUNITY) Boolean createOpportunity,
            @JsonProperty(CrmResponseKey.Json.CONTACT) ContactInput contact,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY) OpportunityInput opportunity,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record LeadConversionResultDto(
            @JsonProperty(CrmResponseKey.Json.LEAD_ID) UUID leadId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY_ID) UUID opportunityId,
            @JsonProperty(CrmResponseKey.Json.MODE) String mode,
            @JsonProperty(CrmResponseKey.Json.CONVERTED_AT) Instant convertedAt) {}

    public record DisqualifyLeadRequest(
            @JsonProperty(CrmResponseKey.Json.LOST_REASON_CODE) String lostReasonCode,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note) {}

    public record DuplicateCheckRequest(
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.SCOPE) String scope) {}

    public record ImportLeadsRequest(
            @JsonProperty(CrmResponseKey.Json.ROWS) List<CreateLeadRequest> rows,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record ImportRowErrorDto(
            @JsonProperty(CrmResponseKey.Json.ROW) int row,
            @JsonProperty(CrmResponseKey.Json.FIELD) String field,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.PARAMS) Map<String, Object> params) {}

    public record LeadImportResultDto(
            @JsonProperty(CrmResponseKey.Json.CREATED) int created,
            @JsonProperty(CrmResponseKey.Json.SKIPPED) int skipped,
            @JsonProperty(CrmResponseKey.Json.ERRORS) List<ImportRowErrorDto> errors) {}

    public record LeadListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.LEAD_CODE) String leadCode,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.COMPANY_NAME) String companyName,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.SOURCE_CODE) String sourceCode,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_NAME) String branchDisplay,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.SLA_DEADLINE_AT) Instant slaDeadlineAt,
            @JsonProperty(CrmResponseKey.Json.SLA_STATE) String slaState,
            @JsonProperty(CrmResponseKey.Json.REFERRER_TYPE) String referrerType,
            @JsonProperty(CrmResponseKey.Json.REFERRER_EMPLOYEE_ID) UUID referrerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACCOUNT_ID) UUID referrerAccountId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NAME) String referrerName,
            @JsonProperty(CrmResponseKey.Json.REFERRER_PHONE) String referrerPhone,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NOTE) String referrerNote,
            @JsonProperty(CrmResponseKey.Json.REFERRER_DISPLAY) String referrerDisplay,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACTIVE) Boolean referrerActive,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record LeadDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.LEAD_CODE) String leadCode,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.COMPANY_NAME) String companyName,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.PHONE_NORMALIZED) String phoneNormalized,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.EMAIL_NORMALIZED) String emailNormalized,
            @JsonProperty(CrmResponseKey.Json.SOURCE_CODE) String sourceCode,
            @JsonProperty(CrmResponseKey.Json.INDUSTRY_CODE) String industryCode,
            @JsonProperty(CrmResponseKey.Json.REFERRER_TYPE) String referrerType,
            @JsonProperty(CrmResponseKey.Json.REFERRER_EMPLOYEE_ID) UUID referrerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACCOUNT_ID) UUID referrerAccountId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NAME) String referrerName,
            @JsonProperty(CrmResponseKey.Json.REFERRER_PHONE) String referrerPhone,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NOTE) String referrerNote,
            @JsonProperty(CrmResponseKey.Json.REFERRER_DISPLAY) String referrerDisplay,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACTIVE) Boolean referrerActive,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_NAME) String branchDisplay,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.FIRST_CONTACT_AT) Instant firstContactAt,
            @JsonProperty(CrmResponseKey.Json.SLA_DEADLINE_AT) Instant slaDeadlineAt,
            @JsonProperty(CrmResponseKey.Json.SLA_STATE) String slaState,
            @JsonProperty(CrmResponseKey.Json.RECLAIM_AT) Instant reclaimAt,
            @JsonProperty(CrmResponseKey.Json.LOST_REASON_CODE) String lostReasonCode,
            @JsonProperty(CrmResponseKey.Json.CONVERTED_ACCOUNT_ID) UUID convertedAccountId,
            @JsonProperty(CrmResponseKey.Json.CONVERTED_CONTACT_ID) UUID convertedContactId,
            @JsonProperty(CrmResponseKey.Json.CONVERTED_OPPORTUNITY_ID) UUID convertedOpportunityId,
            @JsonProperty(CrmResponseKey.Json.CONVERTED_AT) Instant convertedAt,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.ARCHIVED_AT) Instant archivedAt,
            @JsonProperty(CrmResponseKey.Json.DUPLICATE_WARNINGS) List<DuplicateMatchDto> duplicateWarnings,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}
}
