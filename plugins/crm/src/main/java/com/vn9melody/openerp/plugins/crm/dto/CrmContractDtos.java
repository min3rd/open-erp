package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderListItemDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** CRM Contract & Payment Milestone DTO records (DES-API-S14-001 §5.8, TASK-809). */
public final class CrmContractDtos {
    private CrmContractDtos() {}

    public record CreateContractRequest(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.SIGNED_DATE) LocalDate signedDate,
            @JsonProperty(CrmResponseKey.Json.START_DATE) LocalDate startDate,
            @JsonProperty(CrmResponseKey.Json.END_DATE) LocalDate endDate,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_VALUE) BigDecimal contractValue,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.RENEWAL_NOTICE_DAYS) Integer renewalNoticeDays,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record UpdateContractRequest(
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.SIGNED_DATE) LocalDate signedDate,
            @JsonProperty(CrmResponseKey.Json.START_DATE) LocalDate startDate,
            @JsonProperty(CrmResponseKey.Json.END_DATE) LocalDate endDate,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_VALUE) BigDecimal contractValue,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.RENEWAL_NOTICE_DAYS) Integer renewalNoticeDays,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record SubmitContractRequest(
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record TerminateContractRequest(
            @JsonProperty(CrmResponseKey.Json.REASON) String reason) {}

    public record LinkContractOrdersRequest(
            @JsonProperty(CrmResponseKey.Json.SALES_ORDER_IDS) List<UUID> salesOrderIds) {}

    public record CreateMilestoneRequest(
            @JsonProperty(CrmResponseKey.Json.MILESTONE_NO) Integer milestoneNo,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.DUE_DATE) LocalDate dueDate,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount) {}

    public record UpdateMilestoneRequest(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.DUE_DATE) LocalDate dueDate,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount) {}

    public record PaymentMilestoneDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_ID) UUID contractId,
            @JsonProperty(CrmResponseKey.Json.SALES_ORDER_ID) UUID salesOrderId,
            @JsonProperty(CrmResponseKey.Json.MILESTONE_NO) Integer milestoneNo,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.DUE_DATE) LocalDate dueDate,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.PAID_AMOUNT) BigDecimal paidAmount,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record ContractListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_NO) String contractNo,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.START_DATE) LocalDate startDate,
            @JsonProperty(CrmResponseKey.Json.END_DATE) LocalDate endDate,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_VALUE) BigDecimal contractValue,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record ContractDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_NO) String contractNo,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.SIGNED_DATE) LocalDate signedDate,
            @JsonProperty(CrmResponseKey.Json.START_DATE) LocalDate startDate,
            @JsonProperty(CrmResponseKey.Json.END_DATE) LocalDate endDate,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_VALUE) BigDecimal contractValue,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.RENEWAL_NOTICE_DAYS) Integer renewalNoticeDays,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.ARCHIVED_AT) Instant archivedAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt,
            @JsonProperty(CrmResponseKey.Json.ORDERS) List<SalesOrderListItemDto> orders,
            @JsonProperty(CrmResponseKey.Json.MILESTONES) List<PaymentMilestoneDto> milestones,
            @JsonProperty(CrmResponseKey.Json.APPROVAL_TASK_ID) UUID approvalTaskId) {}
}
