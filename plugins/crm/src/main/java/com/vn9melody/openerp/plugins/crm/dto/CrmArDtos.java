package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** CRM Payment Receipt, Receivable Ledger & AR Aging DTO records (DES-API §5.9, TASK-809). */
public final class CrmArDtos {
    private CrmArDtos() {}

    public record AllocationInput(
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.MILESTONE_ID) UUID milestoneId,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.ALLOCATION_TYPE) String allocationType) {}

    public record CreatePaymentReceiptRequest(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.RECEIPT_DATE) LocalDate receiptDate,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.PAYMENT_METHOD) String paymentMethod,
            @JsonProperty(CrmResponseKey.Json.BANK_REFERENCE) String bankReference,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.ALLOCATIONS) List<AllocationInput> allocations,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record CreateAllocationRequest(
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.MILESTONE_ID) UUID milestoneId,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.ALLOCATION_TYPE) String allocationType) {}

    public record ReverseReceiptRequest(
            @JsonProperty(CrmResponseKey.Json.REASON) String reason,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record PaymentAllocationDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.RECEIPT_ID) UUID receiptId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.MILESTONE_ID) UUID milestoneId,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.ALLOCATION_TYPE) String allocationType,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record PaymentReceiptDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.RECEIPT_NO) String receiptNo,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.RECEIPT_DATE) LocalDate receiptDate,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.PAYMENT_METHOD) String paymentMethod,
            @JsonProperty(CrmResponseKey.Json.BANK_REFERENCE) String bankReference,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.POSTED_BY) UUID postedBy,
            @JsonProperty(CrmResponseKey.Json.POSTED_AT) Instant postedAt,
            @JsonProperty(CrmResponseKey.Json.REVERSED_BY) UUID reversedBy,
            @JsonProperty(CrmResponseKey.Json.REVERSED_AT) Instant reversedAt,
            @JsonProperty(CrmResponseKey.Json.REVERSAL_RECEIPT_ID) UUID reversalReceiptId,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt,
            @JsonProperty(CrmResponseKey.Json.ALLOCATIONS) List<PaymentAllocationDto> allocations) {}

    public record AgingBucketSummaryDto(
            @JsonProperty(CrmResponseKey.Json.BUCKET) String bucket,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.COUNT) long count) {}

    public record AgingSummaryDto(
            @JsonProperty(CrmResponseKey.Json.AS_OF) LocalDate asOf,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.TOTAL_OUTSTANDING) BigDecimal totalOutstanding,
            @JsonProperty(CrmResponseKey.Json.TOTAL_OVERDUE) BigDecimal totalOverdue,
            @JsonProperty(CrmResponseKey.Json.TOTAL_CUSTOMERS) long totalCustomers,
            @JsonProperty(CrmResponseKey.Json.BUCKETS) List<AgingBucketSummaryDto> buckets) {}

    public record CustomerAgingRowDto(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_CODE) String accountCode,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_NAME) String accountName,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.CURRENT) BigDecimal current,
            @JsonProperty(CrmResponseKey.Json.DAYS_1_30) BigDecimal days1To30,
            @JsonProperty(CrmResponseKey.Json.DAYS_31_60) BigDecimal days31To60,
            @JsonProperty(CrmResponseKey.Json.DAYS_61_90) BigDecimal days61To90,
            @JsonProperty(CrmResponseKey.Json.OVER_90) BigDecimal over90,
            @JsonProperty(CrmResponseKey.Json.TOTAL_OUTSTANDING) BigDecimal totalOutstanding,
            @JsonProperty(CrmResponseKey.Json.OVERDUE_AMOUNT) BigDecimal overdueAmount) {}

    public record ExportAgingRequest(
            @JsonProperty(CrmResponseKey.Json.AS_OF) LocalDate asOf,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.AGING_BUCKET) String agingBucket,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.FORMAT) String format) {}
}
