package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmAccountDtos.ReceivableLedgerEntryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.AgingBucketSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.AgingSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.AllocationInput;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.CreateAllocationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.CreatePaymentReceiptRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.CustomerAgingRowDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.ExportAgingRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.PaymentAllocationDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.PaymentReceiptDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmArDtos.ReverseReceiptRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.ExportResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ApprovalActionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmReportDtos.AgingReportDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmContract;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentAllocation;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentMilestone;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentReceipt;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmReceivableLedger;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import com.vn9melody.openerp.plugins.crm.enums.AgingBucket;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.PaymentAllocationType;
import com.vn9melody.openerp.plugins.crm.enums.PaymentMethod;
import com.vn9melody.openerp.plugins.crm.enums.PaymentReceiptStatus;
import com.vn9melody.openerp.plugins.crm.enums.ReceivableEntryType;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentAllocationRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentMilestoneRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentReceiptRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Group I — Payment receipts, receivable ledger (append-only) and AR aging
 * (DES-API §5.9; AC-14, AC-15, AC-16). Every credit/debit is an INSERT into
 * {@code crm_receivable_ledger} with a deterministic idempotency key; credit
 * snapshots are refreshed under the account/snapshot row lock.
 */
@ApplicationScoped
public class CrmReceivableService {

    private static final Logger LOG = Logger.getLogger(CrmReceivableService.class);
    private static final List<String> RECEIPT_SORT_FIELDS = List.of("receipt_date", "receipt_no",
        "amount", "created_at");
    private static final List<String> LEDGER_SORT_FIELDS = List.of("entry_date", "created_at");
    private static final List<String> AGING_SORT_FIELDS = List.of("account_code",
        "total_outstanding", "overdue_amount");
    private static final String AGING_EXPORT_KEY_PREFIX = "crm:aging:export:";
    private static final long EXPORT_TTL_SECONDS = 900L;

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject CrmSettingsService settingsService;
    @Inject CrmWorkflowSupport workflows;
    @Inject CrmCreditSupport credit;
    @Inject CrmContractService contractService;
    @Inject CrmSlaService sla;
    @Inject RedisDataSource redis;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentReceiptRepository receipts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentAllocationRepository allocations;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentMilestoneRepository milestones;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmReceivableLedgerRepository ledger;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository salesOrders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContractRepository contracts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    @ConfigProperty(name = "crm.export.max-rows", defaultValue = "20000")
    int exportMaxRows;

    public record ReceiptFilter(String status, UUID accountId, LocalDate receiptDateFrom,
                                LocalDate receiptDateTo, String q, int page, Integer size,
                                String sort, String direction) {}

    public record LedgerFilter(UUID accountId, UUID orderId, String entryType,
                               LocalDate entryDateFrom, LocalDate entryDateTo, String q, int page,
                               Integer size, String sort, String direction) {}

    public record AgingFilter(LocalDate asOf, UUID accountId, UUID branchId, String agingBucket,
                              String q, int page, Integer size, String sort, String direction) {}

    public record ExportDownload(String filename, String content) {}

    private record AccountAging(CrmAccount account, Map<AgingBucket, BigDecimal> buckets,
                                Map<AgingBucket, Long> counts, BigDecimal totalOutstanding,
                                BigDecimal overdueAmount, String worstBucket) {}

    // ------------------------------------------------------------------
    // Payment receipts
    // ------------------------------------------------------------------

    public PageResult<PaymentReceiptDto> listReceipts(UUID tenantId, ReceiptFilter filter) {
        ReceiptFilter f = filter == null ? new ReceiptFilter(null, null, null, null, null, 0, null,
            null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "receipt_date", RECEIPT_SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        PaymentReceiptStatus status = CrmSupport.parseEnum(PaymentReceiptStatus.class, f.status(),
            "status", null);
        CrmSupport.validateDateRange(f.receiptDateFrom(), f.receiptDateTo(), "receipt_date");
        return tx.run(tenantId, () -> {
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmPaymentReceipt> rows = new ArrayList<>();
            for (CrmPaymentReceipt receipt : receipts.find("tenantId = ?1", tenantId).list()) {
                CrmAccount account = accountOf(tenantId, receipt.accountId);
                if (account == null || !inScope(account)) continue;
                if (status != null && receipt.status != status) continue;
                if (f.accountId() != null && !f.accountId().equals(receipt.accountId)) continue;
                if (f.receiptDateFrom() != null && (receipt.receiptDate == null
                    || receipt.receiptDate.isBefore(f.receiptDateFrom()))) continue;
                if (f.receiptDateTo() != null && (receipt.receiptDate == null
                    || receipt.receiptDate.isAfter(f.receiptDateTo()))) continue;
                if (q != null && (receipt.receiptNo == null
                    || !receipt.receiptNo.toLowerCase(Locale.ROOT).contains(q))) continue;
                rows.add(receipt);
            }
            Comparator<CrmPaymentReceipt> cmp = switch (sort) {
                case "receipt_no" -> Comparator.comparing(r -> r.receiptNo,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "amount" -> Comparator.comparing(r -> r.amount,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "created_at" -> Comparator.comparing(r -> r.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(r -> r.receiptDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<PaymentReceiptDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(r -> toReceiptDto(tenantId, r, false)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public PaymentReceiptDto createReceipt(UUID tenantId, UUID actorId,
                                           CreatePaymentReceiptRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PAYMENT_RECORD");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null) {
                CrmProcessedEvent event = processedEvent(tenantId, "crm-payment-receipt", idem);
                if (event != null && event.aggregateId != null) {
                    CrmPaymentReceipt existing = receipts.find("tenantId = ?1 and id = ?2", tenantId,
                        UUID.fromString(event.aggregateId)).firstResult();
                    if (existing != null) {
                        if (!existing.accountId.equals(req.accountId())
                            || CrmSupport.nz(existing.amount).compareTo(
                                CrmSupport.nz(req.amount())) != 0) {
                            throw CrmSupport.conflict(CrmErrorCode.CRM_IDEMPOTENCY_CONFLICT, Map.of());
                        }
                        return toReceiptDto(tenantId, existing, true);
                    }
                }
            }
            if (req.accountId() == null) {
                throw CrmSupport.validation("account_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = accountOf(tenantId, req.accountId());
            if (account == null || !inScope(account)) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, req.accountId().toString()));
            }
            if (req.amount() == null || req.amount().signum() <= 0) {
                throw CrmSupport.validation("amount", "VALIDATION_MIN_VALUE", Map.of("min", 0));
            }
            BigDecimal amount = CrmSupport.money(req.amount());
            PaymentMethod method = CrmSupport.requireEnum(PaymentMethod.class,
                CrmSupport.parseEnum(PaymentMethod.class, req.paymentMethod(), "payment_method",
                    null), "payment_method");
            LocalDate receiptDate = req.receiptDate() == null ? LocalDate.now()
                : req.receiptDate();
            List<AllocationInput> allocationInputs = req.allocations() == null ? List.of()
                : req.allocations();
            BigDecimal allocatedTotal = BigDecimal.ZERO;
            List<ValidatedAllocation> validated = new ArrayList<>();
            for (AllocationInput input : allocationInputs) {
                ValidatedAllocation v = validateAllocation(tenantId, account, input);
                allocatedTotal = allocatedTotal.add(v.amount());
                validated.add(v);
            }
            if (allocatedTotal.compareTo(amount) > 0) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put("allocated", allocatedTotal);
                params.put(CrmResponseKey.Json.REMAINING, amount);
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_ALLOCATION_EXCEEDS_RECEIPT, params);
            }
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String currency = account.currencyCode != null ? account.currencyCode
                : (settings.currencyCode == null ? "VND" : settings.currencyCode);
            Instant now = Instant.now();
            CrmPaymentReceipt receipt = new CrmPaymentReceipt();
            receipt.id = UUID.randomUUID();
            receipt.tenantId = tenantId;
            receipt.receiptNo = nextReceiptNo(tenantId);
            receipt.accountId = account.id;
            receipt.receiptDate = receiptDate;
            receipt.amount = amount;
            receipt.currencyCode = currency;
            receipt.paymentMethod = method;
            receipt.bankReference = CrmSupport.maxLength(CrmSupport.trimToNull(req.bankReference()),
                64, "bank_reference");
            receipt.status = PaymentReceiptStatus.POSTED;
            receipt.note = CrmSupport.maxLength(CrmSupport.trimToNull(req.note()), 500, "note");
            receipt.idempotencyKey = idem;
            receipt.createdBy = actorId;
            receipt.createdAt = now;
            receipt.updatedBy = actorId;
            receipt.updatedAt = now;
            receipt.postedBy = actorId;
            receipt.postedAt = now;
            receipts.persist(receipt);
            for (ValidatedAllocation v : validated) {
                CrmPaymentAllocation allocation = new CrmPaymentAllocation();
                allocation.id = UUID.randomUUID();
                allocation.tenantId = tenantId;
                allocation.receiptId = receipt.id;
                allocation.accountId = account.id;
                allocation.orderId = v.orderId();
                allocation.milestoneId = v.milestoneId();
                allocation.amount = v.amount();
                allocation.allocationType = v.type();
                allocation.createdBy = actorId;
                allocation.createdAt = now;
                allocations.persist(allocation);
                applyAllocationEffects(tenantId, actorId, receipt, allocation, false);
            }
            BigDecimal remainder = amount.subtract(allocatedTotal);
            if (remainder.signum() > 0) {
                postLedger(tenantId, actorId, account.id, null, null, receipt.id,
                    ReceivableEntryType.PAYMENT, receiptDate, null, BigDecimal.ZERO, remainder,
                    currency, "PAYMENT_RECEIPT", receipt.id, null, "Unallocated receipt "
                        + receipt.receiptNo, null, "payment-receipt:" + receipt.id);
            }
            refreshCredit(tenantId, actorId, account.id);
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put(CrmResponseKey.Json.RECEIPT_NO, receipt.receiptNo);
            summary.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
            summary.put(CrmResponseKey.Json.AMOUNT, amount);
            summary.put(CrmResponseKey.Json.PAYMENT_METHOD, method.name());
            audit.recordDiff(tenantId, actorId, "PAYMENT_RECEIPT", receipt.id, "payment_receipt",
                null, summary, "CREATE");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.RECEIPT_ID, receipt.id.toString());
            payload.put(CrmResponseKey.Json.RECEIPT_NO, receipt.receiptNo);
            payload.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
            payload.put(CrmResponseKey.Json.AMOUNT, amount);
            payload.put(CrmResponseKey.Json.CURRENCY_CODE, currency);
            events.publish(tenantId, "crm.payment.recorded", "payment_receipt",
                receipt.id.toString(), payload, "crm-payment-recorded:" + receipt.id);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-payment-receipt", idem), "crm.payment.recorded", "crm",
                    receipt.id.toString(), "POSTED");
            }
            return toReceiptDto(tenantId, receipt, true);
        });
    }

    public PaymentReceiptDto getReceipt(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toReceiptDto(tenantId, requireReceipt(tenantId, id), true));
    }

    public PaymentAllocationDto addAllocation(UUID tenantId, UUID actorId, UUID receiptId,
                                              CreateAllocationRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PAYMENT_ALLOCATE");
            CrmPaymentReceipt receipt = requireReceipt(tenantId, receiptId);
            if (receipt.status != PaymentReceiptStatus.POSTED) {
                throw receiptStateInvalid(receipt.status);
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = accountOf(tenantId, receipt.accountId);
            if (account == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, String.valueOf(receipt.accountId)));
            }
            AllocationInput input = new AllocationInput(req.orderId(), req.milestoneId(),
                req.amount(), req.allocationType());
            ValidatedAllocation v = validateAllocation(tenantId, account, input);
            BigDecimal allocatedSoFar = allocatedTotal(tenantId, receipt.id);
            BigDecimal remaining = CrmSupport.money(CrmSupport.nz(receipt.amount)
                .subtract(allocatedSoFar));
            if (v.amount().compareTo(remaining) > 0) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put("allocated", v.amount());
                params.put(CrmResponseKey.Json.REMAINING, remaining);
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_ALLOCATION_EXCEEDS_RECEIPT, params);
            }
            Instant now = Instant.now();
            CrmPaymentAllocation allocation = new CrmPaymentAllocation();
            allocation.id = UUID.randomUUID();
            allocation.tenantId = tenantId;
            allocation.receiptId = receipt.id;
            allocation.accountId = account.id;
            allocation.orderId = v.orderId();
            allocation.milestoneId = v.milestoneId();
            allocation.amount = v.amount();
            allocation.allocationType = v.type();
            allocation.createdBy = actorId;
            allocation.createdAt = now;
            allocations.persist(allocation);
            applyAllocationEffects(tenantId, actorId, receipt, allocation, true);
            receipt.updatedBy = actorId;
            receipt.updatedAt = now;
            audit.recordDiff(tenantId, actorId, "PAYMENT_RECEIPT", receipt.id, "allocation", null,
                Map.of(CrmResponseKey.Json.ALLOCATION_ID, allocation.id.toString(),
                    CrmResponseKey.Json.AMOUNT, allocation.amount,
                    CrmResponseKey.Json.ALLOCATION_TYPE, allocation.allocationType.name()),
                "ALLOCATE");
            return toAllocationDto(allocation);
        });
    }

    public List<PaymentAllocationDto> allocationsOfReceipt(UUID tenantId, UUID actorId,
                                                           UUID receiptId) {
        return tx.run(tenantId, () -> {
            requireReceipt(tenantId, receiptId);
            return allocations.find("tenantId = ?1 and receiptId = ?2 order by createdAt asc",
                tenantId, receiptId).list().stream().map(CrmReceivableService::toAllocationDto)
                .toList();
        });
    }

    public PaymentReceiptDto requestReversal(UUID tenantId, UUID actorId, UUID receiptId,
                                             ReverseReceiptRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PAYMENT_REVERSE");
            ReverseReceiptRequest r = req == null ? new ReverseReceiptRequest(null, null) : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            CrmPaymentReceipt receipt = requireReceipt(tenantId, receiptId);
            if (idem != null) {
                CrmProcessedEvent event = processedEvent(tenantId, "crm-payment-reverse", idem);
                if (event != null) {
                    if (!receipt.id.toString().equals(event.aggregateId)) {
                        throw CrmSupport.conflict(CrmErrorCode.CRM_IDEMPOTENCY_CONFLICT, Map.of());
                    }
                    return toReceiptDto(tenantId, receipt, true);
                }
            }
            if (receipt.status == PaymentReceiptStatus.REVERSED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_RECEIPT_ALREADY_REVERSED,
                    Map.of(CrmResponseKey.Json.RECEIPT_ID, receipt.id.toString()));
            }
            if (receipt.status == PaymentReceiptStatus.REVERSAL_PENDING) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_RECEIPT_REVERSAL_PENDING,
                    Map.of(CrmResponseKey.Json.RECEIPT_ID, receipt.id.toString()));
            }
            if (receipt.status != PaymentReceiptStatus.POSTED) {
                throw receiptStateInvalid(receipt.status);
            }
            String reason = CrmSupport.requireText(r.reason(), "reason");
            sod.requireActorNotMaker(actorId, receipt.createdBy, "PAYMENT_REVERSE");
            sod.requireActorNotMaker(actorId, receipt.postedBy, "PAYMENT_REVERSE");
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String definitionKey = workflows.resolveDefinitionKey(settings.workflowDefinitionMap,
                "PAYMENT_REVERSAL", CrmWorkflowSupport.PAYMENT_REVERSAL);
            CrmWorkflowSupport.OpenResult opened = workflows.open(tenantId, actorId, definitionKey,
                "PAYMENT_REVERSAL", "PAYMENT_RECEIPT", receipt.id, receipt.receiptNo,
                "crm-wf:payment-reversal:" + receipt.id + ":" + receipt.updatedAt, null);
            PaymentReceiptStatus oldStatus = receipt.status;
            receipt.status = PaymentReceiptStatus.REVERSAL_PENDING;
            receipt.updatedBy = actorId;
            receipt.updatedAt = Instant.now();
            audit.recordApproval(tenantId, "PAYMENT_RECEIPT", receipt.id, opened.instanceId(), 1,
                ApprovalDecision.SUBMIT, actorId, ctx.primaryRole(), reason, Instant.now());
            audit.recordDiff(tenantId, actorId, "PAYMENT_RECEIPT", receipt.id, "status",
                oldStatus.name(), PaymentReceiptStatus.REVERSAL_PENDING.name(), "REVERSE_REQUEST");
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-payment-reverse", idem), "crm.payment.reversal_requested", "crm",
                    receipt.id.toString(), "REVERSAL_PENDING");
            }
            return toReceiptDto(tenantId, receipt, true);
        });
    }

    public PaymentReceiptDto reversalAction(UUID tenantId, UUID actorId, UUID receiptId,
                                            ApprovalActionRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PAYMENT_REVERSE_APPROVE");
            if (req == null || req.taskId() == null) {
                throw CrmSupport.validation("task_id", "VALIDATION_REQUIRED", Map.of());
            }
            String action = CrmSupport.requireText(req.action(), "action").toUpperCase(Locale.ROOT);
            if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
                throw CrmSupport.invalidEnum("action", List.of("APPROVE", "REJECT"));
            }
            CrmPaymentReceipt receipt = requireReceipt(tenantId, receiptId);
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-payment-reversal-action",
                idem)) {
                return toReceiptDto(tenantId, receipt, true);
            }
            if (receipt.status != PaymentReceiptStatus.REVERSAL_PENDING) {
                throw receiptStateInvalid(receipt.status);
            }
            CrmWorkflowLink link = workflows.findOpenLink(tenantId, "PAYMENT_RECEIPT",
                receipt.id);
            if (link == null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_WORKFLOW_LINK_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.RECEIPT_ID, receipt.id.toString()));
            }
            workflows.requireOpenLinkTask(link, req.taskId());
            sod.requireActorNotMaker(actorId, receipt.createdBy, "PAYMENT_REVERSE_APPROVE");
            sod.requireActorNotMaker(actorId, receipt.postedBy, "PAYMENT_REVERSE_APPROVE");
            sod.requireActorNotMaker(actorId, link.requestedBy, "PAYMENT_REVERSE_APPROVE");
            String comment = CrmSupport.trimToNull(req.comment());
            if ("REJECT".equals(action) && comment == null) {
                throw CrmSupport.validation("comment", "VALIDATION_REQUIRED", Map.of());
            }
            workflows.act(req.taskId(), actorId, action, comment);
            Instant now = Instant.now();
            if ("APPROVE".equals(action)) {
                workflows.completeLink(link, WorkflowLinkStatus.APPROVED);
                performReversal(tenantId, actorId, receipt, comment);
                audit.recordApproval(tenantId, "PAYMENT_RECEIPT", receipt.id,
                    link.workflowInstanceId, 1, ApprovalDecision.APPROVE, actorId,
                    ctx.primaryRole(), comment, now);
            } else {
                workflows.completeLink(link, WorkflowLinkStatus.REJECTED);
                PaymentReceiptStatus oldStatus = receipt.status;
                receipt.status = PaymentReceiptStatus.POSTED;
                receipt.updatedBy = actorId;
                receipt.updatedAt = now;
                audit.recordApproval(tenantId, "PAYMENT_RECEIPT", receipt.id,
                    link.workflowInstanceId, 1, ApprovalDecision.REJECT, actorId,
                    ctx.primaryRole(), comment, now);
                audit.recordDiff(tenantId, actorId, "PAYMENT_RECEIPT", receipt.id, "status",
                    oldStatus.name(), PaymentReceiptStatus.POSTED.name(), "REVERSAL_REJECTED");
            }
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-payment-reversal-action", idem), "crm.payment.reversal_action", "crm",
                    receipt.id.toString(), receipt.status.name());
            }
            return toReceiptDto(tenantId, receipt, true);
        });
    }

    /** Workflow callback: applies an approved {@code crm.payment_reversal}. */
    public void applyReversalApproved(UUID tenantId, UUID actorId, UUID receiptId) {
        tx.run(tenantId, () -> {
            CrmPaymentReceipt receipt = receipts.find("tenantId = ?1 and id = ?2", tenantId,
                receiptId).firstResult();
            if (receipt == null || receipt.status != PaymentReceiptStatus.REVERSAL_PENDING) {
                return null;
            }
            performReversal(tenantId, actorId, receipt, "WORKFLOW_APPROVED");
            return null;
        });
    }

    /** Workflow callback: applies a rejected {@code crm.payment_reversal}. */
    public void applyReversalRejected(UUID tenantId, UUID actorId, UUID receiptId) {
        tx.run(tenantId, () -> {
            CrmPaymentReceipt receipt = receipts.find("tenantId = ?1 and id = ?2", tenantId,
                receiptId).firstResult();
            if (receipt == null || receipt.status != PaymentReceiptStatus.REVERSAL_PENDING) {
                return null;
            }
            PaymentReceiptStatus oldStatus = receipt.status;
            receipt.status = PaymentReceiptStatus.POSTED;
            receipt.updatedBy = actorId;
            receipt.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "PAYMENT_RECEIPT", receipt.id, "status",
                oldStatus.name(), PaymentReceiptStatus.POSTED.name(), "WORKFLOW_REJECTED");
            return null;
        });
    }

    private void performReversal(UUID tenantId, UUID actorId, CrmPaymentReceipt receipt,
                                 String comment) {
        List<CrmPaymentAllocation> allocationRows = allocations.find(
            "tenantId = ?1 and receiptId = ?2 order by createdAt asc", tenantId, receipt.id)
            .list();
        Instant now = Instant.now();
        LocalDate entryDate = LocalDate.now();
        CrmReceivableLedger original = ledger.find(
                "tenantId = ?1 and receiptId = ?2 and entryType = ?3 order by createdAt asc",
                tenantId, receipt.id, ReceivableEntryType.PAYMENT).stream().findFirst()
            .orElse(null);
        UUID reversesId = original == null ? null : original.id;
        BigDecimal allocatedTotal = BigDecimal.ZERO;
        for (CrmPaymentAllocation allocation : allocationRows) {
            allocatedTotal = allocatedTotal.add(CrmSupport.nz(allocation.amount));
            UUID orderId = allocation.allocationType == PaymentAllocationType.ORDER
                ? allocation.orderId : null;
            postLedger(tenantId, actorId, receipt.accountId, orderId, null, receipt.id,
                ReceivableEntryType.REVERSAL, entryDate, null, CrmSupport.nz(allocation.amount),
                BigDecimal.ZERO, receipt.currencyCode, "PAYMENT_RECEIPT_REVERSAL", receipt.id,
                allocation.id, "Reversal of receipt " + receipt.receiptNo, reversesId,
                "payment-reversal-alloc:" + allocation.id);
            if (allocation.allocationType == PaymentAllocationType.MILESTONE
                && allocation.milestoneId != null) {
                contractService.applyMilestonePayment(tenantId, actorId, allocation.milestoneId,
                    CrmSupport.nz(allocation.amount).negate());
            }
        }
        BigDecimal remainder = CrmSupport.money(CrmSupport.nz(receipt.amount)
            .subtract(allocatedTotal));
        if (remainder.signum() > 0) {
            postLedger(tenantId, actorId, receipt.accountId, null, null, receipt.id,
                ReceivableEntryType.REVERSAL, entryDate, null, remainder, BigDecimal.ZERO,
                receipt.currencyCode, "PAYMENT_RECEIPT_REVERSAL", receipt.id, null,
                "Reversal of receipt " + receipt.receiptNo, reversesId,
                "payment-reversal:" + receipt.id);
        }
        PaymentReceiptStatus oldStatus = receipt.status;
        receipt.status = PaymentReceiptStatus.REVERSED;
        receipt.reversedBy = actorId;
        receipt.reversedAt = now;
        receipt.updatedBy = actorId;
        receipt.updatedAt = now;
        refreshCredit(tenantId, actorId, receipt.accountId);
        audit.recordDiff(tenantId, actorId, "PAYMENT_RECEIPT", receipt.id, "status",
            oldStatus.name(), PaymentReceiptStatus.REVERSED.name(), "REVERSED");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(CrmResponseKey.Json.RECEIPT_ID, receipt.id.toString());
        payload.put(CrmResponseKey.Json.RECEIPT_NO, receipt.receiptNo);
        payload.put(CrmResponseKey.Json.ACCOUNT_ID, String.valueOf(receipt.accountId));
        payload.put(CrmResponseKey.Json.AMOUNT, receipt.amount);
        payload.put(CrmResponseKey.Json.CURRENCY_CODE, receipt.currencyCode);
        events.publish(tenantId, "crm.payment.reversed", "payment_receipt", receipt.id.toString(),
            payload, "crm-payment-reversed:" + receipt.id);
    }

    // ------------------------------------------------------------------
    // Ledger
    // ------------------------------------------------------------------

    public PageResult<ReceivableLedgerEntryDto> listLedger(UUID tenantId, LedgerFilter filter) {
        LedgerFilter f = filter == null ? new LedgerFilter(null, null, null, null, null, null, 0,
            null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "entry_date", LEDGER_SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        ReceivableEntryType entryType = CrmSupport.parseEnum(ReceivableEntryType.class,
            f.entryType(), "entry_type", null);
        CrmSupport.validateDateRange(f.entryDateFrom(), f.entryDateTo(), "entry_date");
        return tx.run(tenantId, () -> {
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            Map<UUID, CrmAccount> accountCache = new LinkedHashMap<>();
            List<CrmReceivableLedger> rows = new ArrayList<>();
            for (CrmReceivableLedger entry : ledger.find("tenantId = ?1", tenantId).list()) {
                CrmAccount account = accountCache.computeIfAbsent(entry.accountId,
                    aid -> accountOf(tenantId, aid));
                if (account == null || !inScope(account)) continue;
                if (f.accountId() != null && !f.accountId().equals(entry.accountId)) continue;
                if (f.orderId() != null && !f.orderId().equals(entry.orderId)) continue;
                if (entryType != null && entry.entryType != entryType) continue;
                if (f.entryDateFrom() != null && (entry.entryDate == null
                    || entry.entryDate.isBefore(f.entryDateFrom()))) continue;
                if (f.entryDateTo() != null && (entry.entryDate == null
                    || entry.entryDate.isAfter(f.entryDateTo()))) continue;
                if (q != null && (entry.description == null
                    || !entry.description.toLowerCase(Locale.ROOT).contains(q))
                    && (entry.sourceType == null
                        || !entry.sourceType.toLowerCase(Locale.ROOT).contains(q))) continue;
                rows.add(entry);
            }
            Comparator<CrmReceivableLedger> cmp = "created_at".equals(sort)
                ? Comparator.comparing((CrmReceivableLedger e) -> e.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()))
                : Comparator.comparing((CrmReceivableLedger e) -> e.entryDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<ReceivableLedgerEntryDto> items = rows.subList(from,
                Math.min(from + size, rows.size())).stream().map(CrmReceivableService::toLedgerDto)
                .toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    // ------------------------------------------------------------------
    // AR aging
    // ------------------------------------------------------------------

    public AgingSummaryDto agingSummary(UUID tenantId, UUID actorId, LocalDate asOf,
                                        UUID branchId) {
        LocalDate effectiveAsOf = asOf == null ? LocalDate.now() : asOf;
        return tx.run(tenantId, () -> {
            sla.evaluateReceivables(tenantId, actorId);
            List<AccountAging> rows = computeAging(tenantId, effectiveAsOf, branchId, null, null);
            return toAgingSummary(tenantId, effectiveAsOf, rows);
        });
    }

    public PageResult<CustomerAgingRowDto> agingCustomers(UUID tenantId, UUID actorId,
                                                          AgingFilter filter) {
        AgingFilter f = filter == null ? new AgingFilter(null, null, null, null, null, 0, null,
            null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "account_code", AGING_SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "asc");
        AgingBucket bucket = CrmSupport.parseEnum(AgingBucket.class, f.agingBucket(),
            "aging_bucket", null);
        LocalDate asOf = f.asOf() == null ? LocalDate.now() : f.asOf();
        return tx.run(tenantId, () -> {
            sla.evaluateReceivables(tenantId, ctx.actorId());
            List<AccountAging> rows = computeAging(tenantId, asOf, f.branchId(), bucket, f.q());
            Comparator<AccountAging> cmp = switch (sort) {
                case "total_outstanding" -> Comparator.comparing(AccountAging::totalOutstanding);
                case "overdue_amount" -> Comparator.comparing(AccountAging::overdueAmount);
                default -> Comparator.comparing(a -> a.account().accountCode == null ? ""
                    : a.account().accountCode);
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<CustomerAgingRowDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(CrmReceivableService::toAgingRow).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public AgingReportDto agingReport(UUID tenantId, UUID actorId, LocalDate asOf, UUID branchId) {
        LocalDate effectiveAsOf = asOf == null ? LocalDate.now() : asOf;
        return tx.run(tenantId, () -> {
            List<AccountAging> rows = computeAging(tenantId, effectiveAsOf, branchId, null, null);
            AgingSummaryDto summary = toAgingSummary(tenantId, effectiveAsOf, rows);
            return new AgingReportDto(summary.asOf(), summary.totalOutstanding(),
                summary.totalOverdue(), summary.totalCustomers(), summary.buckets());
        });
    }

    public ExportResultDto exportAging(UUID tenantId, UUID actorId, ExportAgingRequest req) {
        ExportAgingRequest r = req == null ? new ExportAgingRequest(null, null, null, null, null)
            : req;
        String format = r.format() == null || r.format().isBlank() ? "CSV"
            : r.format().trim().toUpperCase(Locale.ROOT);
        if (!"CSV".equals(format)) {
            throw CrmSupport.invalidEnum("format", List.of("CSV"));
        }
        AgingBucket bucket = CrmSupport.parseEnum(AgingBucket.class, r.agingBucket(), "aging_bucket",
            null);
        LocalDate asOf = r.asOf() == null ? LocalDate.now() : r.asOf();
        return tx.run(tenantId, () -> {
            List<AccountAging> rows = computeAging(tenantId, asOf, r.branchId(), bucket, null);
            if (r.accountId() != null) {
                rows.removeIf(a -> !r.accountId().equals(a.account().id));
            }
            rows.sort(Comparator.comparing(a -> a.account().accountCode == null ? ""
                : a.account().accountCode));
            long rowCount = rows.size();
            if (rowCount > exportMaxRows) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(CrmResponseKey.Json.MAX_ROWS, exportMaxRows);
                params.put(CrmResponseKey.Json.REQUESTED_ROWS, rowCount);
                throw new ApiException(422, CrmErrorCode.CRM_EXPORT_TOO_LARGE,
                    "The aging export exceeds the configured row limit", params);
            }
            List<String> csvRows = new ArrayList<>();
            csvRows.add("account_code,account_name,currency_code,current,days_1_30,days_31_60,"
                + "days_61_90,over_90,total_outstanding,overdue_amount");
            for (AccountAging row : rows) {
                CrmAccount account = row.account();
                csvRows.add(String.join(",",
                    csv(account.accountCode), csv(account.name), csv(account.currencyCode),
                    row.buckets().get(AgingBucket.CURRENT).toPlainString(),
                    row.buckets().get(AgingBucket.DAYS_1_30).toPlainString(),
                    row.buckets().get(AgingBucket.DAYS_31_60).toPlainString(),
                    row.buckets().get(AgingBucket.DAYS_61_90).toPlainString(),
                    row.buckets().get(AgingBucket.OVER_90).toPlainString(),
                    row.totalOutstanding().toPlainString(),
                    row.overdueAmount().toPlainString()));
            }
            String token = UUID.randomUUID().toString();
            try {
                redis.value(String.class).setex(AGING_EXPORT_KEY_PREFIX + tenantId + ":" + token,
                    EXPORT_TTL_SECONDS, String.join("\n", csvRows) + "\n");
            } catch (RuntimeException e) {
                LOG.warnf("CRM aging export cache write failed (%s)", e.getClass().getSimpleName());
                throw new ApiException(503, CrmErrorCode.CRM_EXPORT_NOT_FOUND,
                    "Aging export storage is unavailable", Map.of());
            }
            return new ExportResultDto("/api/v1/crm/receivables/aging/export/" + token, rowCount,
                format, Instant.now());
        });
    }

    public ExportDownload downloadAgingExport(UUID tenantId, UUID actorId, String token) {
        String content;
        try {
            content = redis.value(String.class).get(AGING_EXPORT_KEY_PREFIX + tenantId + ":" + token);
        } catch (RuntimeException e) {
            content = null;
        }
        if (content == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_EXPORT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.TOKEN, String.valueOf(token)));
        }
        return new ExportDownload("crm-ar-aging-" + token + ".csv", content);
    }

    // ------------------------------------------------------------------
    // Ledger posting / allocation helpers
    // ------------------------------------------------------------------

    private record ValidatedAllocation(PaymentAllocationType type, UUID orderId, UUID milestoneId,
                                       BigDecimal amount) {}

    private ValidatedAllocation validateAllocation(UUID tenantId, CrmAccount account,
                                                   AllocationInput input) {
        if (input == null) {
            throw CrmSupport.validation("allocations", "VALIDATION_REQUIRED", Map.of());
        }
        if (input.amount() == null || input.amount().signum() <= 0) {
            throw CrmSupport.validation("allocations.amount", "VALIDATION_MIN_VALUE",
                Map.of("min", 0));
        }
        BigDecimal amount = CrmSupport.money(input.amount());
        PaymentAllocationType type;
        if (input.allocationType() != null && !input.allocationType().isBlank()) {
            type = CrmSupport.requireEnum(PaymentAllocationType.class,
                CrmSupport.parseEnum(PaymentAllocationType.class, input.allocationType(),
                    "allocation_type", null), "allocation_type");
        } else if (input.orderId() != null) {
            type = PaymentAllocationType.ORDER;
        } else if (input.milestoneId() != null) {
            type = PaymentAllocationType.MILESTONE;
        } else {
            type = PaymentAllocationType.ON_ACCOUNT;
        }
        switch (type) {
            case ORDER -> {
                if (input.orderId() == null) {
                    throw CrmSupport.validation("order_id", "VALIDATION_REQUIRED", Map.of());
                }
                CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                    input.orderId()).firstResult();
                if (order == null || !account.id.equals(order.accountId)) {
                    throw CrmSupport.validation("order_id", "VALIDATION_NOT_FOUND", Map.of());
                }
                if (!inScope(account)) {
                    throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                        Map.of(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString()));
                }
                BigDecimal orderOpen = orderOpenReceivable(tenantId, order.id);
                if (amount.compareTo(orderOpen) > 0) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put("allocated", amount);
                    params.put(CrmResponseKey.Json.REMAINING, orderOpen);
                    throw CrmSupport.unprocessable(CrmErrorCode.CRM_ALLOCATION_EXCEEDS_RECEIVABLE,
                        params);
                }
                return new ValidatedAllocation(type, order.id, null, amount);
            }
            case MILESTONE -> {
                if (input.milestoneId() == null) {
                    throw CrmSupport.validation("milestone_id", "VALIDATION_REQUIRED", Map.of());
                }
                CrmPaymentMilestone milestone = milestones.find("tenantId = ?1 and id = ?2",
                    tenantId, input.milestoneId()).firstResult();
                if (milestone == null || !milestoneBelongsToAccount(tenantId, milestone,
                    account.id)) {
                    throw CrmSupport.validation("milestone_id", "VALIDATION_NOT_FOUND", Map.of());
                }
                BigDecimal remaining = CrmSupport.nz(milestone.amount)
                    .subtract(CrmSupport.nz(milestone.paidAmount));
                if (amount.compareTo(remaining) > 0) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put("allocated", amount);
                    params.put(CrmResponseKey.Json.REMAINING, remaining);
                    throw CrmSupport.unprocessable(CrmErrorCode.CRM_ALLOCATION_EXCEEDS_RECEIVABLE,
                        params);
                }
                return new ValidatedAllocation(type, milestone.salesOrderId, milestone.id, amount);
            }
            default -> {
                return new ValidatedAllocation(PaymentAllocationType.ON_ACCOUNT, null, null,
                    amount);
            }
        }
    }

    private boolean milestoneBelongsToAccount(UUID tenantId, CrmPaymentMilestone milestone,
                                              UUID accountId) {
        if (milestone.contractId != null) {
            CrmContract contract = contracts.find("tenantId = ?1 and id = ?2", tenantId,
                milestone.contractId).firstResult();
            if (contract != null && accountId.equals(contract.accountId)) {
                return true;
            }
        }
        if (milestone.salesOrderId != null) {
            CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                milestone.salesOrderId).firstResult();
            return order != null && accountId.equals(order.accountId);
        }
        return false;
    }

    private void applyAllocationEffects(UUID tenantId, UUID actorId, CrmPaymentReceipt receipt,
                                        CrmPaymentAllocation allocation, boolean reallocation) {
        LocalDate entryDate = receipt.receiptDate == null ? LocalDate.now()
            : receipt.receiptDate;
        if (allocation.allocationType == PaymentAllocationType.ORDER) {
            if (reallocation) {
                postLedger(tenantId, actorId, receipt.accountId, null, null, receipt.id,
                    ReceivableEntryType.ADJUSTMENT, entryDate, null, allocation.amount,
                    BigDecimal.ZERO, receipt.currencyCode, "PAYMENT_RECEIPT", receipt.id,
                    allocation.id, "Reclassify unallocated receipt " + receipt.receiptNo, null,
                    "payment-realloc-debit:" + allocation.id);
            }
            postLedger(tenantId, actorId, receipt.accountId, allocation.orderId, null,
                receipt.id, ReceivableEntryType.PAYMENT, entryDate, null, BigDecimal.ZERO,
                allocation.amount, receipt.currencyCode, "PAYMENT_RECEIPT", receipt.id,
                allocation.id, "Allocation to order " + receipt.receiptNo, null,
                "payment-alloc:" + allocation.id);
        } else if (allocation.allocationType == PaymentAllocationType.MILESTONE) {
            if (reallocation) {
                postLedger(tenantId, actorId, receipt.accountId, null, null, receipt.id,
                    ReceivableEntryType.ADJUSTMENT, entryDate, null, allocation.amount,
                    BigDecimal.ZERO, receipt.currencyCode, "PAYMENT_RECEIPT", receipt.id,
                    allocation.id, "Reclassify unallocated receipt " + receipt.receiptNo, null,
                    "payment-realloc-debit:" + allocation.id);
                postLedger(tenantId, actorId, receipt.accountId, null, null, receipt.id,
                    ReceivableEntryType.PAYMENT, entryDate, null, BigDecimal.ZERO,
                    allocation.amount, receipt.currencyCode, "PAYMENT_RECEIPT", receipt.id,
                    allocation.id, "Allocation to milestone " + receipt.receiptNo, null,
                    "payment-alloc:" + allocation.id);
            }
            contractService.applyMilestonePayment(tenantId, actorId, allocation.milestoneId,
                allocation.amount);
        } else if (reallocation) {
            // ON_ACCOUNT: the credit already exists as an unallocated receipt entry.
            postLedger(tenantId, actorId, receipt.accountId, null, null, receipt.id,
                ReceivableEntryType.PAYMENT, entryDate, null, BigDecimal.ZERO, allocation.amount,
                receipt.currencyCode, "PAYMENT_RECEIPT", receipt.id, allocation.id,
                "Unallocated receipt " + receipt.receiptNo, null,
                "payment-onaccount:" + allocation.id);
        } else {
            postLedger(tenantId, actorId, receipt.accountId, null, null, receipt.id,
                ReceivableEntryType.PAYMENT, entryDate, null, BigDecimal.ZERO, allocation.amount,
                receipt.currencyCode, "PAYMENT_RECEIPT", receipt.id, allocation.id,
                "Unallocated receipt " + receipt.receiptNo, null,
                "payment-alloc:" + allocation.id);
        }
    }

    private CrmReceivableLedger postLedger(UUID tenantId, UUID actorId, UUID accountId,
                                           UUID orderId, UUID rmaId, UUID receiptId,
                                           ReceivableEntryType type, LocalDate entryDate,
                                           LocalDate dueDate, BigDecimal debit, BigDecimal credit,
                                           String currency, String sourceType, UUID sourceId,
                                           UUID sourceLineId, String description,
                                           UUID reversesEntryId, String idempotencyKey) {
        BigDecimal d = CrmSupport.money(CrmSupport.nz(debit));
        BigDecimal c = CrmSupport.money(CrmSupport.nz(credit));
        if (d.signum() <= 0 && c.signum() <= 0) {
            return null;
        }
        CrmReceivableLedger existing = ledger.find("tenantId = ?1 and idempotencyKey = ?2",
            tenantId, idempotencyKey).firstResult();
        if (existing != null) {
            return existing;
        }
        CrmReceivableLedger entry = new CrmReceivableLedger();
        entry.id = UUID.randomUUID();
        entry.tenantId = tenantId;
        entry.accountId = accountId;
        entry.orderId = orderId;
        entry.rmaId = rmaId;
        entry.receiptId = receiptId;
        entry.entryType = type;
        entry.entryDate = entryDate == null ? LocalDate.now() : entryDate;
        entry.dueDate = dueDate;
        entry.debitAmount = d;
        entry.creditAmount = c;
        entry.currencyCode = currency;
        entry.sourceType = sourceType;
        entry.sourceId = sourceId;
        entry.sourceLineId = sourceLineId;
        entry.description = description;
        entry.reversesEntryId = reversesEntryId;
        entry.idempotencyKey = idempotencyKey;
        entry.createdBy = actorId;
        entry.createdAt = Instant.now();
        ledger.persist(entry);
        return entry;
    }

    private BigDecimal orderOpenReceivable(UUID tenantId, UUID orderId) {
        BigDecimal total = BigDecimal.ZERO;
        for (CrmReceivableLedger entry : ledger.find("tenantId = ?1 and orderId = ?2", tenantId,
                orderId).list()) {
            total = total.add(CrmSupport.nz(entry.debitAmount))
                .subtract(CrmSupport.nz(entry.creditAmount));
        }
        return CrmSupport.money(total);
    }

    private BigDecimal allocatedTotal(UUID tenantId, UUID receiptId) {
        BigDecimal total = BigDecimal.ZERO;
        for (CrmPaymentAllocation allocation : allocations.find(
                "tenantId = ?1 and receiptId = ?2", tenantId, receiptId).list()) {
            total = total.add(CrmSupport.nz(allocation.amount));
        }
        return CrmSupport.money(total);
    }

    private void refreshCredit(UUID tenantId, UUID actorId, UUID accountId) {
        var snapshot = credit.lockForAccount(tenantId, actorId, accountId);
        if (snapshot != null) {
            credit.recompute(snapshot, actorId);
        }
    }

    // ------------------------------------------------------------------
    // Aging computation
    // ------------------------------------------------------------------

    private List<AccountAging> computeAging(UUID tenantId, LocalDate asOf, UUID branchId,
                                            AgingBucket bucketFilter, String q) {
        String needle = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
        Map<UUID, List<CrmReceivableLedger>> entriesByAccount = new LinkedHashMap<>();
        for (CrmReceivableLedger entry : ledger.find("tenantId = ?1", tenantId).list()) {
            entriesByAccount.computeIfAbsent(entry.accountId, k -> new ArrayList<>()).add(entry);
        }
        List<AccountAging> out = new ArrayList<>();
        for (Map.Entry<UUID, List<CrmReceivableLedger>> group : entriesByAccount.entrySet()) {
            CrmAccount account = accountOf(tenantId, group.getKey());
            if (account == null || !inScope(account)) continue;
            if (branchId != null && !branchId.equals(account.branchId)) continue;
            if (needle != null && !(account.accountCode != null
                && account.accountCode.toLowerCase(Locale.ROOT).contains(needle))
                && !(account.name != null
                    && account.name.toLowerCase(Locale.ROOT).contains(needle))) continue;
            Map<AgingBucket, BigDecimal> buckets = new LinkedHashMap<>();
            Map<AgingBucket, Long> counts = new LinkedHashMap<>();
            for (AgingBucket b : AgingBucket.values()) {
                buckets.put(b, BigDecimal.ZERO);
                counts.put(b, 0L);
            }
            BigDecimal totalCredit = BigDecimal.ZERO;
            List<CrmReceivableLedger> debits = new ArrayList<>();
            for (CrmReceivableLedger entry : group.getValue()) {
                totalCredit = totalCredit.add(CrmSupport.nz(entry.creditAmount));
                if (CrmSupport.nz(entry.debitAmount).signum() > 0) {
                    debits.add(entry);
                }
            }
            debits.sort(Comparator.comparing((CrmReceivableLedger e) -> e.dueDate,
                Comparator.nullsLast(Comparator.naturalOrder())));
            BigDecimal remainingCredit = totalCredit;
            BigDecimal total = BigDecimal.ZERO;
            BigDecimal overdue = BigDecimal.ZERO;
            AgingBucket worst = null;
            for (CrmReceivableLedger debit : debits) {
                BigDecimal amount = CrmSupport.nz(debit.debitAmount);
                BigDecimal applied = remainingCredit.min(amount);
                remainingCredit = remainingCredit.subtract(applied);
                BigDecimal outstanding = amount.subtract(applied);
                if (outstanding.signum() <= 0) continue;
                AgingBucket bucket = agingBucket(debit.dueDate, asOf);
                buckets.merge(bucket, outstanding, BigDecimal::add);
                counts.merge(bucket, 1L, Long::sum);
                total = total.add(outstanding);
                if (bucket != AgingBucket.CURRENT) {
                    overdue = overdue.add(outstanding);
                    if (worst == null || bucket.ordinal() > worst.ordinal()) {
                        worst = bucket;
                    }
                }
            }
            if (total.signum() <= 0) continue;
            if (bucketFilter != null && buckets.get(bucketFilter).signum() <= 0) continue;
            out.add(new AccountAging(account, buckets, counts, CrmSupport.money(total),
                CrmSupport.money(overdue), worst == null ? null : worst.name()));
        }
        return out;
    }

    private AgingSummaryDto toAgingSummary(UUID tenantId, LocalDate asOf,
                                           List<AccountAging> rows) {
        Map<AgingBucket, BigDecimal> amounts = new LinkedHashMap<>();
        Map<AgingBucket, Long> counts = new LinkedHashMap<>();
        for (AgingBucket b : AgingBucket.values()) {
            amounts.put(b, BigDecimal.ZERO);
            counts.put(b, 0L);
        }
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        BigDecimal totalOverdue = BigDecimal.ZERO;
        for (AccountAging row : rows) {
            totalOutstanding = totalOutstanding.add(row.totalOutstanding());
            totalOverdue = totalOverdue.add(row.overdueAmount());
            for (AgingBucket b : AgingBucket.values()) {
                amounts.merge(b, row.buckets().get(b), BigDecimal::add);
                counts.merge(b, row.counts().get(b), Long::sum);
            }
        }
        List<AgingBucketSummaryDto> buckets = new ArrayList<>();
        for (AgingBucket b : AgingBucket.values()) {
            buckets.add(new AgingBucketSummaryDto(b.name(), CrmSupport.money(amounts.get(b)),
                counts.get(b)));
        }
        CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
            settingsService.findOrNull(tenantId));
        String currency = settings.currencyCode == null ? "VND" : settings.currencyCode;
        return new AgingSummaryDto(asOf, currency, CrmSupport.money(totalOutstanding),
            CrmSupport.money(totalOverdue), rows.size(), buckets);
    }

    private static CustomerAgingRowDto toAgingRow(AccountAging row) {
        CrmAccount account = row.account();
        return new CustomerAgingRowDto(account.id, account.accountCode, account.name,
            account.branchId, account.currencyCode, CrmSupport.money(row.buckets().get(
                AgingBucket.CURRENT)),
            CrmSupport.money(row.buckets().get(AgingBucket.DAYS_1_30)),
            CrmSupport.money(row.buckets().get(AgingBucket.DAYS_31_60)),
            CrmSupport.money(row.buckets().get(AgingBucket.DAYS_61_90)),
            CrmSupport.money(row.buckets().get(AgingBucket.OVER_90)),
            row.totalOutstanding(), row.overdueAmount());
    }

    public static AgingBucket agingBucket(LocalDate dueDate, LocalDate asOf) {
        if (dueDate == null || !dueDate.isBefore(asOf)) {
            return AgingBucket.CURRENT;
        }
        long days = ChronoUnit.DAYS.between(dueDate, asOf);
        if (days <= 30) return AgingBucket.DAYS_1_30;
        if (days <= 60) return AgingBucket.DAYS_31_60;
        if (days <= 90) return AgingBucket.DAYS_61_90;
        return AgingBucket.OVER_90;
    }

    // ------------------------------------------------------------------
    // Mapping / helpers
    // ------------------------------------------------------------------

    public CrmPaymentReceipt requireReceipt(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_PAYMENT_RECEIPT_NOT_FOUND, Map.of());
        }
        CrmPaymentReceipt receipt = receipts.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (receipt == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_PAYMENT_RECEIPT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.RECEIPT_ID, id.toString()));
        }
        CrmAccount account = accountOf(tenantId, receipt.accountId);
        if (account == null || !inScope(account)) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_PAYMENT_RECEIPT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.RECEIPT_ID, id.toString()));
        }
        return receipt;
    }

    private PaymentReceiptDto toReceiptDto(UUID tenantId, CrmPaymentReceipt r, boolean withAllocations) {
        List<PaymentAllocationDto> allocationDtos = withAllocations
            ? allocations.find("tenantId = ?1 and receiptId = ?2 order by createdAt asc", tenantId,
                r.id).list().stream().map(CrmReceivableService::toAllocationDto).toList()
            : List.of();
        return new PaymentReceiptDto(r.id, r.receiptNo, r.accountId,
            accountDisplay(tenantId, r.accountId), r.receiptDate, r.amount, r.currencyCode,
            r.paymentMethod == null ? null : r.paymentMethod.name(), r.bankReference,
            r.status == null ? null : r.status.name(), r.note, r.postedBy, r.postedAt,
            r.reversedBy, r.reversedAt, r.reversalReceiptId, r.createdAt, r.updatedAt,
            allocationDtos);
    }

    private static PaymentAllocationDto toAllocationDto(CrmPaymentAllocation a) {
        return new PaymentAllocationDto(a.id, a.receiptId, a.accountId, a.orderId, a.milestoneId,
            a.amount, a.allocationType == null ? null : a.allocationType.name(), a.createdAt);
    }

    private static ReceivableLedgerEntryDto toLedgerDto(CrmReceivableLedger e) {
        return new ReceivableLedgerEntryDto(e.id, e.accountId, e.orderId, e.rmaId, e.receiptId,
            e.entryType == null ? null : e.entryType.name(), e.entryDate, e.dueDate, e.debitAmount,
            e.creditAmount, e.currencyCode, e.sourceType, e.sourceId, e.description, e.createdAt);
    }

    private CrmAccount accountOf(UUID tenantId, UUID accountId) {
        if (accountId == null) {
            return null;
        }
        return accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId).firstResult();
    }

    private boolean inScope(CrmAccount account) {
        return dataScope.inScope(account.ownerEmployeeId, account.branchId, account.teamId,
            account.createdBy);
    }

    private String accountDisplay(UUID tenantId, UUID accountId) {
        CrmAccount account = accountOf(tenantId, accountId);
        if (account == null) {
            return null;
        }
        return account.accountCode == null ? account.name
            : account.name + " (" + account.accountCode + ")";
    }

    private static ApiException receiptStateInvalid(PaymentReceiptStatus status) {
        return CrmSupport.conflict(CrmErrorCode.CRM_RECEIPT_INVALID_STATE,
            Map.of(CrmResponseKey.Json.CURRENT_STATUS, status == null ? "" : status.name()));
    }

    private CrmProcessedEvent processedEvent(UUID tenantId, String prefix, String key) {
        return processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            CrmLeadService.idempotencyEventId(prefix, key)).firstResult();
    }

    private boolean processedEventExists(UUID tenantId, String prefix, String key) {
        return processedEvent(tenantId, prefix, key) != null;
    }

    private String nextReceiptNo(UUID tenantId) {
        long n = receipts.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String no = String.format("RCPT-%05d", n);
            if (receipts.count("tenantId = ?1 and receiptNo = ?2", tenantId, no) == 0) {
                return no;
            }
        }
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")
            || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
