package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DuplicateMatchDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.OpportunityListItemDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** CRM Account / Contact / Address / Customer 360 DTO records (DES-API §5.3). */
public final class CrmAccountDtos {
    private CrmAccountDtos() {}

    public record CreateAccountRequest(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_CODE) String accountCode,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.CUSTOMER_TYPE) String customerType,
            @JsonProperty(CrmResponseKey.Json.PARENT_ACCOUNT_ID) UUID parentAccountId,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.TIER) String tier,
            @JsonProperty(CrmResponseKey.Json.PAYMENT_TERM_CODE) String paymentTermCode,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT) BigDecimal creditLimit,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT_UNLIMITED) Boolean creditLimitUnlimited,
            @JsonProperty(CrmResponseKey.Json.REFERRER_TYPE) String referrerType,
            @JsonProperty(CrmResponseKey.Json.REFERRER_EMPLOYEE_ID) UUID referrerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACCOUNT_ID) UUID referrerAccountId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NAME) String referrerName,
            @JsonProperty(CrmResponseKey.Json.REFERRER_PHONE) String referrerPhone,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NOTE) String referrerNote,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record UpdateAccountRequest(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.CUSTOMER_TYPE) String customerType,
            @JsonProperty(CrmResponseKey.Json.PARENT_ACCOUNT_ID) UUID parentAccountId,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.TIER) String tier,
            @JsonProperty(CrmResponseKey.Json.PAYMENT_TERM_CODE) String paymentTermCode,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT) BigDecimal creditLimit,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT_UNLIMITED) Boolean creditLimitUnlimited,
            @JsonProperty(CrmResponseKey.Json.REFERRER_TYPE) String referrerType,
            @JsonProperty(CrmResponseKey.Json.REFERRER_EMPLOYEE_ID) UUID referrerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACCOUNT_ID) UUID referrerAccountId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NAME) String referrerName,
            @JsonProperty(CrmResponseKey.Json.REFERRER_PHONE) String referrerPhone,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NOTE) String referrerNote,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.BLACKLIST_REASON) String blacklistReason,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record ReassignAccountRequest(
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.REASON) String reason) {}

    public record MergeAccountRequest(
            @JsonProperty(CrmResponseKey.Json.SOURCE_ACCOUNT_ID) UUID sourceAccountId,
            @JsonProperty(CrmResponseKey.Json.FIELDS) List<String> fields,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record AccountMergeResultDto(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_ACCOUNT_ID) UUID sourceAccountId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.WORKFLOW_INSTANCE_ID) UUID workflowInstanceId) {}

    public record CreditLimitChangeRequest(
            @JsonProperty(CrmResponseKey.Json.NEW_LIMIT) BigDecimal newLimit,
            @JsonProperty(CrmResponseKey.Json.UNLIMITED) Boolean unlimited,
            @JsonProperty(CrmResponseKey.Json.PAYMENT_TERM_CODE) String paymentTermCode,
            @JsonProperty(CrmResponseKey.Json.REASON) String reason) {}

    public record CreditLimitChangeResultDto(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.REQUEST_ID) UUID requestId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.WORKFLOW_INSTANCE_ID) UUID workflowInstanceId,
            @JsonProperty(CrmResponseKey.Json.NEW_LIMIT) BigDecimal newLimit,
            @JsonProperty(CrmResponseKey.Json.UNLIMITED) Boolean unlimited,
            @JsonProperty(CrmResponseKey.Json.PAYMENT_TERM_CODE) String paymentTermCode) {}

    public record CreditSnapshotDto(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT) BigDecimal creditLimit,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT_UNLIMITED) Boolean creditLimitUnlimited,
            @JsonProperty(CrmResponseKey.Json.OPEN_RECEIVABLE) BigDecimal openReceivable,
            @JsonProperty(CrmResponseKey.Json.PENDING_EXPOSURE) BigDecimal pendingExposure,
            @JsonProperty(CrmResponseKey.Json.REMAINING_CREDIT) BigDecimal remainingCredit,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.AS_OF) Instant asOf) {}

    public record AccountListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_CODE) String accountCode,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.CUSTOMER_TYPE) String customerType,
            @JsonProperty(CrmResponseKey.Json.PARENT_ACCOUNT_ID) UUID parentAccountId,
            @JsonProperty(CrmResponseKey.Json.PARENT_DISPLAY) String parentDisplay,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.TIER) String tier,
            @JsonProperty(CrmResponseKey.Json.PAYMENT_TERM_CODE) String paymentTermCode,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT) BigDecimal creditLimit,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT_UNLIMITED) Boolean creditLimitUnlimited,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_NAME) String branchDisplay,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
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

    public record AccountDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_CODE) String accountCode,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.CUSTOMER_TYPE) String customerType,
            @JsonProperty(CrmResponseKey.Json.PARENT_ACCOUNT_ID) UUID parentAccountId,
            @JsonProperty(CrmResponseKey.Json.PARENT_DISPLAY) String parentDisplay,
            @JsonProperty(CrmResponseKey.Json.TAX_CODE) String taxCode,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.TIER) String tier,
            @JsonProperty(CrmResponseKey.Json.PAYMENT_TERM_CODE) String paymentTermCode,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT) BigDecimal creditLimit,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT_UNLIMITED) Boolean creditLimitUnlimited,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT_PENDING) BigDecimal creditLimitPending,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_NAME) String branchDisplay,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.BLACKLIST_REASON) String blacklistReason,
            @JsonProperty(CrmResponseKey.Json.MERGED_INTO_ACCOUNT_ID) UUID mergedIntoAccountId,
            @JsonProperty(CrmResponseKey.Json.MERGED_INTO_DISPLAY) String mergedIntoDisplay,
            @JsonProperty(CrmResponseKey.Json.REFERRER_TYPE) String referrerType,
            @JsonProperty(CrmResponseKey.Json.REFERRER_EMPLOYEE_ID) UUID referrerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACCOUNT_ID) UUID referrerAccountId,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NAME) String referrerName,
            @JsonProperty(CrmResponseKey.Json.REFERRER_PHONE) String referrerPhone,
            @JsonProperty(CrmResponseKey.Json.REFERRER_NOTE) String referrerNote,
            @JsonProperty(CrmResponseKey.Json.REFERRER_DISPLAY) String referrerDisplay,
            @JsonProperty(CrmResponseKey.Json.REFERRER_ACTIVE) Boolean referrerActive,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.ARCHIVED_AT) Instant archivedAt,
            @JsonProperty(CrmResponseKey.Json.DUPLICATE_WARNINGS) List<DuplicateMatchDto> duplicateWarnings,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record CreateAddressRequest(
            @JsonProperty(CrmResponseKey.Json.ADDRESS_TYPE) String addressType,
            @JsonProperty(CrmResponseKey.Json.LABEL) String label,
            @JsonProperty(CrmResponseKey.Json.RECIPIENT_NAME) String recipientName,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.ADDRESS_LINE1) String addressLine1,
            @JsonProperty(CrmResponseKey.Json.ADDRESS_LINE2) String addressLine2,
            @JsonProperty(CrmResponseKey.Json.WARD) String ward,
            @JsonProperty(CrmResponseKey.Json.DISTRICT) String district,
            @JsonProperty(CrmResponseKey.Json.PROVINCE) String province,
            @JsonProperty(CrmResponseKey.Json.COUNTRY) String country,
            @JsonProperty(CrmResponseKey.Json.IS_DEFAULT) Boolean isDefault) {}

    public record UpdateAddressRequest(
            @JsonProperty(CrmResponseKey.Json.ADDRESS_TYPE) String addressType,
            @JsonProperty(CrmResponseKey.Json.LABEL) String label,
            @JsonProperty(CrmResponseKey.Json.RECIPIENT_NAME) String recipientName,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.ADDRESS_LINE1) String addressLine1,
            @JsonProperty(CrmResponseKey.Json.ADDRESS_LINE2) String addressLine2,
            @JsonProperty(CrmResponseKey.Json.WARD) String ward,
            @JsonProperty(CrmResponseKey.Json.DISTRICT) String district,
            @JsonProperty(CrmResponseKey.Json.PROVINCE) String province,
            @JsonProperty(CrmResponseKey.Json.COUNTRY) String country,
            @JsonProperty(CrmResponseKey.Json.IS_DEFAULT) Boolean isDefault) {}

    public record AccountAddressDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ADDRESS_TYPE) String addressType,
            @JsonProperty(CrmResponseKey.Json.LABEL) String label,
            @JsonProperty(CrmResponseKey.Json.RECIPIENT_NAME) String recipientName,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.ADDRESS_LINE1) String addressLine1,
            @JsonProperty(CrmResponseKey.Json.ADDRESS_LINE2) String addressLine2,
            @JsonProperty(CrmResponseKey.Json.WARD) String ward,
            @JsonProperty(CrmResponseKey.Json.DISTRICT) String district,
            @JsonProperty(CrmResponseKey.Json.PROVINCE) String province,
            @JsonProperty(CrmResponseKey.Json.COUNTRY) String country,
            @JsonProperty(CrmResponseKey.Json.IS_DEFAULT) Boolean isDefault,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record CreateContactRequest(
            @JsonProperty(CrmResponseKey.Json.FULL_NAME) String fullName,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.ROLE) String role,
            @JsonProperty(CrmResponseKey.Json.IS_PRIMARY) Boolean isPrimary,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record UpdateContactRequest(
            @JsonProperty(CrmResponseKey.Json.FULL_NAME) String fullName,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.ROLE) String role,
            @JsonProperty(CrmResponseKey.Json.IS_PRIMARY) Boolean isPrimary,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record ContactDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.FULL_NAME) String fullName,
            @JsonProperty(CrmResponseKey.Json.TITLE) String title,
            @JsonProperty(CrmResponseKey.Json.EMAIL) String email,
            @JsonProperty(CrmResponseKey.Json.PHONE) String phone,
            @JsonProperty(CrmResponseKey.Json.ROLE) String role,
            @JsonProperty(CrmResponseKey.Json.IS_PRIMARY) Boolean isPrimary,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.DUPLICATE_WARNINGS) List<DuplicateMatchDto> duplicateWarnings,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record AgingBucketAmountDto(
            @JsonProperty(CrmResponseKey.Json.BUCKETS) String bucket,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.COUNT) long count) {}

    public record ReceivableSummaryDto(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.OPEN_AMOUNT) BigDecimal openAmount,
            @JsonProperty(CrmResponseKey.Json.OVERDUE_AMOUNT) BigDecimal overdueAmount,
            @JsonProperty(CrmResponseKey.Json.OVERDUE_COUNT) long overdueCount,
            @JsonProperty(CrmResponseKey.Json.TOTAL_DEBIT) BigDecimal totalDebit,
            @JsonProperty(CrmResponseKey.Json.TOTAL_CREDIT) BigDecimal totalCredit,
            @JsonProperty(CrmResponseKey.Json.BALANCE) BigDecimal balance,
            @JsonProperty(CrmResponseKey.Json.AGING_BUCKETS) List<AgingBucketAmountDto> agingBuckets) {}

    public record ReceivableLedgerEntryDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.RMA_ID) UUID rmaId,
            @JsonProperty(CrmResponseKey.Json.RECEIPT_ID) UUID receiptId,
            @JsonProperty(CrmResponseKey.Json.ENTRY_TYPE) String entryType,
            @JsonProperty(CrmResponseKey.Json.ENTRY_DATE) LocalDate entryDate,
            @JsonProperty(CrmResponseKey.Json.DUE_DATE) LocalDate dueDate,
            @JsonProperty(CrmResponseKey.Json.DEBIT_AMOUNT) BigDecimal debitAmount,
            @JsonProperty(CrmResponseKey.Json.CREDIT_AMOUNT) BigDecimal creditAmount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.SOURCE_TYPE) String sourceType,
            @JsonProperty(CrmResponseKey.Json.SOURCE_ID) UUID sourceId,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record AccountOrderListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ORDER_NO) String orderNo,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.GRAND_TOTAL) BigDecimal grandTotal,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_DELIVERY_DATE) LocalDate expectedDeliveryDate,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record TicketListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.TICKET_CODE) String ticketCode,
            @JsonProperty(CrmResponseKey.Json.SUBJECT) String subject,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) String priority,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.SLA_STATE) String slaState,
            @JsonProperty(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID) UUID assigneeEmployeeId,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record OrdersSummaryDto(
            @JsonProperty(CrmResponseKey.Json.TOTAL_ORDERS) long totalOrders,
            @JsonProperty(CrmResponseKey.Json.TOTAL_AMOUNT) BigDecimal totalAmount,
            @JsonProperty(CrmResponseKey.Json.PENDING_COUNT) long pendingCount) {}

    public record TicketsSummaryDto(
            @JsonProperty(CrmResponseKey.Json.TOTAL_TICKETS) long totalTickets,
            @JsonProperty(CrmResponseKey.Json.OPEN_TICKETS) long openTickets) {}

    public record Customer360OverviewDto(
            @JsonProperty(CrmResponseKey.Json.PROFILE) AccountDetailDto profile,
            @JsonProperty(CrmResponseKey.Json.CONTACTS) List<ContactDto> contacts,
            @JsonProperty(CrmResponseKey.Json.OPEN_OPPORTUNITIES) List<OpportunityListItemDto> openOpportunities,
            @JsonProperty(CrmResponseKey.Json.ORDERS_SUMMARY) OrdersSummaryDto ordersSummary,
            @JsonProperty(CrmResponseKey.Json.AR_SUMMARY) ReceivableSummaryDto arSummary,
            @JsonProperty(CrmResponseKey.Json.TICKETS_SUMMARY) TicketsSummaryDto ticketsSummary,
            @JsonProperty(CrmResponseKey.Json.RECENT_ACTIVITIES) List<ActivityDto> recentActivities) {}
}
