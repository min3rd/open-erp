package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ApprovalActionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.CancelSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.CreateSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.ReturnSettlementDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SalesReturnDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SalesReturnLineDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SalesReturnLineInput;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SalesReturnListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SettleSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.SubmitSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmRmaDtos.UpdateSalesReturnRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderLineInput;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmFieldDiff;
import com.vn9melody.openerp.plugins.crm.entity.CrmPaymentReceipt;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmReceivableLedger;
import com.vn9melody.openerp.plugins.crm.entity.CrmReturnSettlement;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrderLine;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesReturn;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesReturnLine;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import com.vn9melody.openerp.plugins.crm.enums.PaymentMethod;
import com.vn9melody.openerp.plugins.crm.enums.PaymentReceiptStatus;
import com.vn9melody.openerp.plugins.crm.enums.ReceivableEntryType;
import com.vn9melody.openerp.plugins.crm.enums.ReturnCondition;
import com.vn9melody.openerp.plugins.crm.enums.ReturnSettlementStatus;
import com.vn9melody.openerp.plugins.crm.enums.RmaMethod;
import com.vn9melody.openerp.plugins.crm.enums.RmaStatus;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPaymentReceiptRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReturnSettlementRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesReturnLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesReturnRepository;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi.CreateReturnInRequest;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi.ReturnInLine;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi.ReturnInResult;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Group J — Sales Returns (RMA) with return caps, three settlement methods and
 * inventory {@code RETURN_IN} integration (DES-API §5.10; AC-17; ADR-S14-002
 * §2.3). The return-in DRAFT voucher is created in the same JTA transaction as
 * approval; settlement (credit note / refund / exchange order) only happens
 * after the {@code inventory.voucher.posted} {@code RETURN_IN} event moves the
 * RMA to {@code STOCK_RECEIVED}.
 */
@ApplicationScoped
public class CrmRmaService {

    private static final List<String> SORT_FIELDS = List.of("created_at", "rma_no", "status");
    private static final UUID SYSTEM = CrmContextSupport.SYSTEM_ACTOR_ID;

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject CrmFormSupport forms;
    @Inject CrmSettingsService settingsService;
    @Inject CrmWorkflowSupport workflows;
    @Inject CrmInventorySupport inventory;
    @Inject CrmSalesOrderService salesOrderService;
    @Inject CrmCreditSupport credit;
    @Inject ObjectMapper objectMapper;
    @Inject Instance<InventoryVoucherApi> voucherApi;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesReturnRepository returns;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesReturnLineRepository returnLines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmReturnSettlementRepository settlements;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository salesOrders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderLineRepository salesOrderLines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmReceivableLedgerRepository ledger;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPaymentReceiptRepository receipts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFieldDiffRepository fieldDiffs;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;

    public record RmaFilter(String status, UUID orderId, UUID accountId, String method,
                            LocalDate createdFrom, LocalDate createdTo, String q, int page,
                            Integer size, String sort, String direction) {}

    // ------------------------------------------------------------------
    // List / get / create / update
    // ------------------------------------------------------------------

    public PageResult<SalesReturnListItemDto> list(UUID tenantId, RmaFilter filter) {
        RmaFilter f = filter == null ? new RmaFilter(null, null, null, null, null, null, null, 0,
            null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        RmaStatus status = CrmSupport.parseEnum(RmaStatus.class, f.status(), "status", null);
        RmaMethod method = CrmSupport.parseEnum(RmaMethod.class, f.method(), "method", null);
        CrmSupport.validateDateRange(f.createdFrom(), f.createdTo(), "created_at");
        return tx.run(tenantId, () -> {
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmSalesReturn> rows = new ArrayList<>();
            for (CrmSalesReturn rma : returns.find("tenantId = ?1 and archivedAt is null", tenantId)
                    .list()) {
                CrmAccount account = accountOf(tenantId, rma.accountId);
                if (account == null || !inScope(account)) continue;
                if (status != null && rma.status != status) continue;
                if (method != null && rma.method != method) continue;
                if (f.orderId() != null && !f.orderId().equals(rma.orderId)) continue;
                if (f.accountId() != null && !f.accountId().equals(rma.accountId)) continue;
                if (!inDateRange(rma.createdAt, f.createdFrom(), f.createdTo())) continue;
                if (q != null && (rma.rmaNo == null
                    || !rma.rmaNo.toLowerCase(Locale.ROOT).contains(q))) continue;
                rows.add(rma);
            }
            Comparator<CrmSalesReturn> cmp = switch (sort) {
                case "rma_no" -> Comparator.comparing(r -> r.rmaNo,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "status" -> Comparator.comparing(r -> r.status == null ? "" : r.status.name());
                default -> Comparator.comparing(r -> r.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<SalesReturnListItemDto> items = rows.subList(from,
                Math.min(from + size, rows.size())).stream().map(r -> toListItem(tenantId, r))
                .toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public SalesReturnDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toDetail(tenantId, requireRma(tenantId, id)));
    }

    public SalesReturnDetailDto create(UUID tenantId, UUID actorId, CreateSalesReturnRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("RMA_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null) {
                CrmSalesReturn replay = findIdempotentRma(tenantId, "crm-rma-create", idem);
                if (replay != null) {
                    return toDetail(tenantId, replay);
                }
            }
            if (req.orderId() == null) {
                throw CrmSupport.validation("order_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                req.orderId()).firstResult();
            if (order == null || !dataScope.inScope(order.ownerEmployeeId, order.branchId,
                order.teamId, order.createdBy)) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_SALES_ORDER_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.SALES_ORDER_ID, req.orderId().toString()));
            }
            if (order.status != SalesOrderStatus.PARTIAL_DELIVERED
                && order.status != SalesOrderStatus.DELIVERED) {
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_RMA_INVALID_STATE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS,
                        order.status == null ? "" : order.status.name()));
            }
            RmaMethod method = CrmSupport.requireEnum(RmaMethod.class,
                CrmSupport.parseEnum(RmaMethod.class, req.method(), "method", null), "method");
            String reasonCode = CrmSupport.maxLength(CrmSupport.requireText(req.reasonCode(),
                "reason_code"), 64, "reason_code");
            String reasonNote = CrmSupport.maxLength(CrmSupport.trimToNull(req.reasonNote()), 500,
                "reason_note");
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            if (req.lines() == null || req.lines().isEmpty()) {
                throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
            }
            Map<UUID, CrmSalesOrderLine> orderLines = new HashMap<>();
            for (CrmSalesOrderLine line : salesOrderLines.find(
                    "tenantId = ?1 and orderId = ?2", tenantId, order.id).list()) {
                orderLines.put(line.id, line);
            }
            List<CrmSalesReturnLine> built = buildLines(tenantId, order, orderLines, req.lines(),
                null);
            BigDecimal sumAccepted = sumAccepted(built);
            BigDecimal fee = req.restockingFee() == null ? sumLineFees(built)
                : CrmSupport.money(req.restockingFee());
            if (fee == null || fee.signum() < 0) {
                throw CrmSupport.validation("restocking_fee", "VALIDATION_MIN_VALUE",
                    Map.of("min", 0));
            }
            if (fee.compareTo(sumAccepted) > 0) {
                throw CrmSupport.validation("restocking_fee", "VALIDATION_MAX_VALUE",
                    Map.of("max", sumAccepted));
            }
            Instant now = Instant.now();
            CrmSalesReturn rma = new CrmSalesReturn();
            rma.id = UUID.randomUUID();
            rma.tenantId = tenantId;
            rma.rmaNo = nextRmaNo(tenantId);
            rma.orderId = order.id;
            rma.accountId = order.accountId;
            rma.status = RmaStatus.DRAFT;
            rma.method = method;
            rma.reasonCode = reasonCode;
            rma.reasonNote = reasonNote;
            rma.requestedBy = actorId;
            rma.restockingFee = fee;
            rma.acceptedReturnAmount = CrmSupport.money(sumAccepted.subtract(fee));
            rma.currencyCode = order.currencyCode;
            rma.customFieldsData = req.customFieldsData() == null || req.customFieldsData().isNull()
                ? null : req.customFieldsData();
            rma.formVersion = CrmSupport.trimToNull(req.formVersion());
            rma.idempotencyKey = idem;
            rma.createdBy = actorId;
            rma.createdAt = now;
            rma.updatedBy = actorId;
            rma.updatedAt = now;
            returns.persist(rma);
            persistLines(tenantId, actorId, rma.id, built, now);
            if (req.warehouseId() != null) {
                recordWarehouse(tenantId, actorId, rma, built, req.warehouseId());
            }
            audit.recordDiff(tenantId, actorId, "RMA", rma.id, "sales_return", null,
                rmaSummary(rma), "CREATE");
            forms.captureSnapshot(tenantId, actorId, "CRM_RMA", rma.id, order.branchId,
                rma.customFieldsData, rma.formVersion);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-rma-create", idem), "crm.rma.created", "crm", rma.id.toString(),
                    "CREATED");
            }
            return toDetail(tenantId, rma);
        });
    }

    public SalesReturnDetailDto update(UUID tenantId, UUID actorId, UUID id,
                                       UpdateSalesReturnRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("RMA_UPDATE");
            CrmSalesReturn rma = requireRma(tenantId, id);
            if (rma.status != RmaStatus.DRAFT) {
                throw rmaStateInvalid(rma.status);
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                rma.orderId).firstResult();
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.method() != null) {
                RmaMethod method = CrmSupport.requireEnum(RmaMethod.class,
                    CrmSupport.parseEnum(RmaMethod.class, req.method(), "method", null), "method");
                changes.add(new CrmAuditService.Change("method",
                    rma.method == null ? null : rma.method.name(), method.name()));
                rma.method = method;
            }
            if (req.reasonCode() != null) {
                String reasonCode = CrmSupport.maxLength(CrmSupport.requireText(req.reasonCode(),
                    "reason_code"), 64, "reason_code");
                changes.add(new CrmAuditService.Change("reason_code", rma.reasonCode, reasonCode));
                rma.reasonCode = reasonCode;
            }
            if (req.reasonNote() != null) {
                String note = CrmSupport.maxLength(CrmSupport.trimToNull(req.reasonNote()), 500,
                    "reason_note");
                changes.add(new CrmAuditService.Change("reason_note", rma.reasonNote, note));
                rma.reasonNote = note;
            }
            if (req.lines() != null) {
                if (req.lines().isEmpty()) {
                    throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
                }
                Map<UUID, CrmSalesOrderLine> orderLines = new HashMap<>();
                for (CrmSalesOrderLine line : salesOrderLines.find(
                        "tenantId = ?1 and orderId = ?2", tenantId, rma.orderId).list()) {
                    orderLines.put(line.id, line);
                }
                List<CrmSalesReturnLine> built = buildLines(tenantId, order, orderLines,
                    req.lines(), rma.id);
                for (CrmSalesReturnLine old : returnLines.find(
                        "tenantId = ?1 and rmaId = ?2", tenantId, rma.id).list()) {
                    returnLines.delete(old);
                }
                returnLines.flush();
                persistLines(tenantId, actorId, rma.id, built, Instant.now());
                changes.add(new CrmAuditService.Change("lines", "previous", "replaced"));
            }
            List<CrmSalesReturnLine> current = linesOf(tenantId, rma.id);
            BigDecimal sumAccepted = sumAccepted(current);
            BigDecimal fee = req.restockingFee() == null ? CrmSupport.nz(rma.restockingFee)
                : CrmSupport.money(req.restockingFee());
            if (fee.signum() < 0) {
                throw CrmSupport.validation("restocking_fee", "VALIDATION_MIN_VALUE",
                    Map.of("min", 0));
            }
            if (fee.compareTo(sumAccepted) > 0) {
                throw CrmSupport.validation("restocking_fee", "VALIDATION_MAX_VALUE",
                    Map.of("max", sumAccepted));
            }
            changes.add(new CrmAuditService.Change("restocking_fee", rma.restockingFee, fee));
            changes.add(new CrmAuditService.Change("accepted_return_amount",
                rma.acceptedReturnAmount, CrmSupport.money(sumAccepted.subtract(fee))));
            rma.restockingFee = fee;
            rma.acceptedReturnAmount = CrmSupport.money(sumAccepted.subtract(fee));
            rma.updatedBy = actorId;
            rma.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "RMA", rma.id, "UPDATE", changes);
            return toDetail(tenantId, rma);
        });
    }

    // ------------------------------------------------------------------
    // Submit / approval / cancel
    // ------------------------------------------------------------------

    public SalesReturnDetailDto submit(UUID tenantId, UUID actorId, UUID id,
                                       SubmitSalesReturnRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("RMA_SUBMIT");
            CrmSalesReturn rma = requireRma(tenantId, id);
            SubmitSalesReturnRequest r = req == null ? new SubmitSalesReturnRequest(null, null)
                : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-rma-submit", idem)) {
                return toDetail(tenantId, rma);
            }
            if (rma.status == RmaStatus.PENDING_APPROVAL) {
                return toDetail(tenantId, rma);
            }
            if (rma.status != RmaStatus.DRAFT) {
                throw rmaStateInvalid(rma.status);
            }
            if (linesOf(tenantId, rma.id).isEmpty()) {
                throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
            }
            CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                rma.orderId).firstResult();
            UUID ownerEmployeeId = order == null ? null : order.ownerEmployeeId;
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String definitionKey = workflows.resolveDefinitionKey(settings.workflowDefinitionMap,
                "RMA_APPROVAL", CrmWorkflowSupport.RMA_APPROVAL);
            CrmWorkflowSupport.OpenResult opened = workflows.open(tenantId, actorId,
                definitionKey, "RMA_APPROVAL", "RMA", rma.id, rma.rmaNo,
                "crm-wf:rma-approval:" + rma.id + ":" + rma.updatedAt, ownerEmployeeId);
            RmaStatus oldStatus = rma.status;
            rma.status = RmaStatus.PENDING_APPROVAL;
            rma.updatedBy = actorId;
            rma.updatedAt = Instant.now();
            audit.recordApproval(tenantId, "RMA", rma.id, opened.instanceId(), 1,
                ApprovalDecision.SUBMIT, actorId, ctx.primaryRole(),
                CrmSupport.trimToNull(r.note()), Instant.now());
            audit.recordDiff(tenantId, actorId, "RMA", rma.id, "status",
                oldStatus == null ? null : oldStatus.name(), RmaStatus.PENDING_APPROVAL.name(),
                "SUBMIT");
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-rma-submit", idem), "crm.rma.submitted", "crm", rma.id.toString(),
                    "PENDING_APPROVAL");
            }
            return toDetail(tenantId, rma);
        });
    }

    public SalesReturnDetailDto approvalAction(UUID tenantId, UUID actorId, UUID id,
                                               ApprovalActionRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("RMA_APPROVE");
            if (req == null || req.taskId() == null) {
                throw CrmSupport.validation("task_id", "VALIDATION_REQUIRED", Map.of());
            }
            String action = CrmSupport.requireText(req.action(), "action").toUpperCase(Locale.ROOT);
            if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
                throw CrmSupport.invalidEnum("action", List.of("APPROVE", "REJECT"));
            }
            CrmSalesReturn rma = requireRma(tenantId, id);
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-rma-approval", idem)) {
                return toDetail(tenantId, rma);
            }
            if (rma.status != RmaStatus.PENDING_APPROVAL) {
                throw rmaStateInvalid(rma.status);
            }
            CrmWorkflowLink link = workflows.findOpenLink(tenantId, "RMA", rma.id);
            if (link == null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_WORKFLOW_LINK_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.RMA_ID, rma.id.toString()));
            }
            workflows.requireOpenLinkTask(link, req.taskId());
            sod.requireActorNotMaker(actorId, rma.requestedBy, "RMA_APPROVE");
            sod.requireActorNotMaker(actorId, rma.createdBy, "RMA_APPROVE");
            sod.requireActorNotMaker(actorId, link.requestedBy, "RMA_APPROVE");
            String comment = CrmSupport.trimToNull(req.comment());
            if ("REJECT".equals(action) && comment == null) {
                throw CrmSupport.validation("comment", "VALIDATION_REQUIRED", Map.of());
            }
            workflows.act(req.taskId(), actorId, action, comment);
            Instant now = Instant.now();
            if ("APPROVE".equals(action)) {
                workflows.completeLink(link, WorkflowLinkStatus.APPROVED);
                approveInternal(tenantId, actorId, rma, link, comment, now);
                audit.recordApproval(tenantId, "RMA", rma.id, link.workflowInstanceId, 1,
                    ApprovalDecision.APPROVE, actorId, ctx.primaryRole(), comment, now);
            } else {
                workflows.completeLink(link, WorkflowLinkStatus.REJECTED);
                RmaStatus oldStatus = rma.status;
                rma.status = RmaStatus.REJECTED;
                rma.updatedBy = actorId;
                rma.updatedAt = now;
                audit.recordApproval(tenantId, "RMA", rma.id, link.workflowInstanceId, 1,
                    ApprovalDecision.REJECT, actorId, ctx.primaryRole(), comment, now);
                audit.recordDiff(tenantId, actorId, "RMA", rma.id, "status",
                    oldStatus.name(), RmaStatus.REJECTED.name(), "APPROVAL");
            }
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-rma-approval", idem), "crm.rma.approval_action", "crm",
                    rma.id.toString(), rma.status.name());
            }
            return toDetail(tenantId, rma);
        });
    }

    public SalesReturnDetailDto cancel(UUID tenantId, UUID actorId, UUID id,
                                       CancelSalesReturnRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("RMA_CANCEL");
            CrmSalesReturn rma = requireRma(tenantId, id);
            if (rma.status == RmaStatus.CANCELLED) {
                return toDetail(tenantId, rma);
            }
            if (rma.status != RmaStatus.DRAFT && rma.status != RmaStatus.PENDING_APPROVAL) {
                throw rmaStateInvalid(rma.status);
            }
            if (rma.status == RmaStatus.PENDING_APPROVAL) {
                CrmWorkflowLink link = workflows.findOpenLink(tenantId, "RMA", rma.id);
                if (link != null) {
                    workflows.completeLink(link, WorkflowLinkStatus.CANCELLED);
                }
            }
            RmaStatus oldStatus = rma.status;
            rma.status = RmaStatus.CANCELLED;
            rma.updatedBy = actorId;
            rma.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "RMA", rma.id, "status",
                oldStatus == null ? null : oldStatus.name(), RmaStatus.CANCELLED.name(), "CANCEL");
            String reason = CrmSupport.trimToNull(req == null ? null : req.reason());
            if (reason != null) {
                audit.recordDiff(tenantId, actorId, "RMA", rma.id, "cancel_reason", null, reason,
                    "CANCEL");
            }
            return toDetail(tenantId, rma);
        });
    }

    // ------------------------------------------------------------------
    // Subresources / settlement endpoint
    // ------------------------------------------------------------------

    public PageResult<SalesReturnLineDto> linePage(UUID tenantId, UUID id, int page, Integer size) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        return tx.run(tenantId, () -> {
            requireRma(tenantId, id);
            List<CrmSalesReturnLine> rows = linesOf(tenantId, id);
            long total = rows.size();
            int from = Math.min(safePage * safeSize, rows.size());
            List<SalesReturnLineDto> items = rows.subList(from,
                Math.min(from + safeSize, rows.size())).stream()
                .map(CrmRmaService::toLineDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public List<ReturnSettlementDto> settlementsOf(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> {
            requireRma(tenantId, id);
            return settlements.find("tenantId = ?1 and rmaId = ?2", tenantId, id).list().stream()
                .map(CrmRmaService::toSettlementDto).toList();
        });
    }

    public ReturnSettlementDto settle(UUID tenantId, UUID actorId, UUID id,
                                      SettleSalesReturnRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("RMA_SETTLE");
            CrmSalesReturn rma = requireRma(tenantId, id);
            CrmReturnSettlement existing = settlements.find("tenantId = ?1 and rmaId = ?2",
                tenantId, rma.id).firstResult();
            if (existing != null) {
                return toSettlementDto(existing);
            }
            if (rma.status != RmaStatus.STOCK_RECEIVED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_RMA_NOT_STOCK_RECEIVED,
                    Map.of(CrmResponseKey.Json.RMA_ID, rma.id.toString()));
            }
            return toSettlementDto(settleInternal(tenantId, actorId, rma));
        });
    }

    // ------------------------------------------------------------------
    // Workflow / inventory callbacks
    // ------------------------------------------------------------------

    public void applyApprovalApproved(UUID tenantId, UUID actorId, UUID rmaId) {
        tx.run(tenantId, () -> {
            CrmSalesReturn rma = returns.find("tenantId = ?1 and id = ?2", tenantId, rmaId)
                .firstResult();
            if (rma == null || rma.status != RmaStatus.PENDING_APPROVAL) {
                return null;
            }
            CrmWorkflowLink link = workflows.findOpenLink(tenantId, "RMA", rma.id);
            Instant now = Instant.now();
            approveInternal(tenantId, actorId, rma, link, "WORKFLOW_APPROVED", now);
            return null;
        });
    }

    public void applyApprovalRejected(UUID tenantId, UUID actorId, UUID rmaId) {
        tx.run(tenantId, () -> {
            CrmSalesReturn rma = returns.find("tenantId = ?1 and id = ?2", tenantId, rmaId)
                .firstResult();
            if (rma == null || rma.status != RmaStatus.PENDING_APPROVAL) {
                return null;
            }
            RmaStatus oldStatus = rma.status;
            rma.status = RmaStatus.REJECTED;
            rma.updatedBy = actorId;
            rma.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "RMA", rma.id, "status", oldStatus.name(),
                RmaStatus.REJECTED.name(), "WORKFLOW_REJECTED");
            return null;
        });
    }

    /**
     * Handles the posted {@code RETURN_IN} inventory event: moves the RMA from
     * {@code APPROVED_WAIT_INVENTORY} to {@code STOCK_RECEIVED} and settles it.
     * Runs in the event handler's transaction. Returns the outcome code.
     */
    public String handleStockReceived(UUID tenantId, UUID actorId, UUID rmaId, Instant postedAt,
                                      UUID voucherId, String voucherNo) {
        return tx.run(tenantId, () -> {
            CrmSalesReturn rma = returns.find("tenantId = ?1 and id = ?2", tenantId, rmaId)
                .firstResult();
            if (rma == null) {
                return "NOT_FOUND";
            }
            if (rma.status == RmaStatus.COMPLETED) {
                return "ALREADY";
            }
            Instant now = Instant.now();
            if (rma.status == RmaStatus.APPROVED_WAIT_INVENTORY) {
                RmaStatus oldStatus = rma.status;
                rma.status = RmaStatus.STOCK_RECEIVED;
                rma.stockReceivedAt = postedAt == null ? now : postedAt;
                if (voucherId != null) {
                    rma.inventoryVoucherId = voucherId;
                }
                if (voucherNo != null && rma.inventoryVoucherNo == null) {
                    rma.inventoryVoucherNo = voucherNo;
                }
                rma.updatedBy = actorId;
                rma.updatedAt = now;
                audit.recordDiff(tenantId, actorId, "RMA", rma.id, "status",
                    oldStatus.name(), RmaStatus.STOCK_RECEIVED.name(), "RETURN_IN_POSTED");
                audit.recordDiff(tenantId, actorId, "RMA", rma.id, "stock_received_at", null,
                    rma.stockReceivedAt, "RETURN_IN_POSTED");
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put(CrmResponseKey.Json.RMA_ID, rma.id.toString());
                payload.put(CrmResponseKey.Json.RMA_NO, rma.rmaNo);
                payload.put(CrmResponseKey.Json.STATUS, RmaStatus.STOCK_RECEIVED.name());
                payload.put(CrmResponseKey.Json.VOUCHER_ID,
                    voucherId == null ? null : voucherId.toString());
                payload.put(CrmResponseKey.Json.VOUCHER_NO, voucherNo);
                events.publish(tenantId, "crm.rma.stock_received", "rma", rma.id.toString(),
                    payload, "crm-rma-stock-received:" + rma.id);
            }
            if (rma.status == RmaStatus.STOCK_RECEIVED) {
                settleInternal(tenantId, actorId, rma);
                return "SETTLED";
            }
            return "SKIPPED";
        });
    }

    /**
     * Handles {@code inventory.voucher.reversed} for the return-in voucher:
     * reverses the settlement with an append-only {@code ADJUSTMENT} debit
     * (never deletes the original credit), marks the settlement
     * {@code REVERSED} and refreshes the credit snapshot. Exchange orders are
     * not cancelled automatically (documented limit). Runs in the event
     * handler's transaction.
     */
    public String handleReturnReversed(UUID tenantId, UUID actorId, UUID rmaId,
                                       UUID reversalVoucherId, UUID reversalOfId,
                                       Instant reversedAt) {
        return tx.run(tenantId, () -> {
            CrmSalesReturn rma = rmaId == null ? null
                : returns.find("tenantId = ?1 and id = ?2", tenantId, rmaId).firstResult();
            if (rma == null) {
                return "NOT_FOUND";
            }
            CrmReturnSettlement settlement = settlements.find("tenantId = ?1 and rmaId = ?2",
                tenantId, rma.id).firstResult();
            if (settlement == null) {
                return "NO_SETTLEMENT";
            }
            if (settlement.status == ReturnSettlementStatus.REVERSED) {
                return "ALREADY";
            }
            Instant now = reversedAt == null ? Instant.now() : reversedAt;
            BigDecimal amount = CrmSupport.nz(settlement.amount);
            boolean ledgerChanged = false;
            if (settlement.ledgerEntryId != null && amount.signum() > 0) {
                String key = "rma-credit-reversal:" + rma.id;
                if (ledger.find("tenantId = ?1 and idempotencyKey = ?2", tenantId, key)
                        .firstResult() == null) {
                    CrmReceivableLedger entry = new CrmReceivableLedger();
                    entry.id = UUID.randomUUID();
                    entry.tenantId = tenantId;
                    entry.accountId = rma.accountId;
                    entry.rmaId = rma.id;
                    entry.entryType = ReceivableEntryType.ADJUSTMENT;
                    entry.entryDate = now.atZone(ZoneOffset.UTC).toLocalDate();
                    entry.dueDate = null;
                    entry.debitAmount = CrmSupport.money(amount);
                    entry.creditAmount = CrmSupport.money(BigDecimal.ZERO);
                    entry.currencyCode = rma.currencyCode;
                    entry.sourceType = "RMA";
                    entry.sourceId = rma.id;
                    entry.description = "Reversal of return credit " + rma.rmaNo
                        + (reversalVoucherId == null ? "" : " (" + reversalVoucherId + ")");
                    entry.idempotencyKey = key;
                    entry.createdBy = actorId;
                    entry.createdAt = now;
                    ledger.persist(entry);
                }
                ledgerChanged = true;
            }
            if (settlement.refundReceiptId != null) {
                CrmPaymentReceipt refund = receipts.find("tenantId = ?1 and id = ?2", tenantId,
                    settlement.refundReceiptId).firstResult();
                if (refund != null && refund.status != PaymentReceiptStatus.REVERSED) {
                    PaymentReceiptStatus oldStatus = refund.status;
                    refund.status = PaymentReceiptStatus.REVERSED;
                    refund.updatedBy = actorId;
                    refund.updatedAt = now;
                    audit.recordDiff(tenantId, actorId, "PAYMENT_RECEIPT", refund.id, "status",
                        oldStatus == null ? null : oldStatus.name(),
                        PaymentReceiptStatus.REVERSED.name(), "RMA_RETURN_REVERSED");
                }
            }
            ReturnSettlementStatus oldStatus = settlement.status;
            settlement.status = ReturnSettlementStatus.REVERSED;
            audit.recordDiff(tenantId, actorId, "RMA", rma.id, "settlement_status",
                oldStatus == null ? null : oldStatus.name(),
                ReturnSettlementStatus.REVERSED.name(), "RETURN_REVERSED");
            if (reversalVoucherId != null) {
                audit.recordDiff(tenantId, actorId, "RMA", rma.id, "reversal_voucher_id", null,
                    reversalVoucherId.toString(), "RETURN_REVERSED");
            }
            if (ledgerChanged) {
                var snapshot = credit.lockForAccount(tenantId, actorId, rma.accountId);
                if (snapshot != null) {
                    credit.recompute(snapshot, actorId);
                }
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.RMA_ID, rma.id.toString());
            payload.put(CrmResponseKey.Json.RMA_NO, rma.rmaNo);
            payload.put(CrmResponseKey.Json.SETTLEMENT_ID, settlement.id.toString());
            payload.put(CrmResponseKey.Json.STATUS, ReturnSettlementStatus.REVERSED.name());
            payload.put(CrmResponseKey.Json.REVERSAL_OF_ID,
                reversalOfId == null ? null : reversalOfId.toString());
            events.publish(tenantId, "crm.rma.settlement_reversed", "rma", rma.id.toString(),
                payload, "crm-rma-settlement-reversed:" + rma.id);
            return "REVERSED";
        });
    }

    // ------------------------------------------------------------------
    // Internal approval / settlement
    // ------------------------------------------------------------------

    private void approveInternal(UUID tenantId, UUID actorId, CrmSalesReturn rma,
                                 CrmWorkflowLink link, String comment, Instant now) {
        List<CrmSalesReturnLine> lineRows = linesOf(tenantId, rma.id);
        if (lineRows.isEmpty()) {
            throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
        }
        UUID warehouseId = resolveReturnWarehouse(tenantId, rma, lineRows);
        List<ReturnInLine> returnLines = new ArrayList<>();
        for (CrmSalesReturnLine line : lineRows) {
            returnLines.add(new ReturnInLine(line.skuId, line.qty, line.uomCode, line.lotId,
                serialNosOf(line.serialNos), line.condition == null ? null : line.condition.name()));
        }
        if (voucherApi == null || voucherApi.isUnsatisfied()) {
            throw new ApiException(503, CrmErrorCode.CRM_INVENTORY_UNAVAILABLE,
                "Inventory voucher API is unavailable",
                Map.of(CrmResponseKey.Json.MODULE, "inventory"));
        }
        ReturnInResult result;
        try {
            result = voucherApi.get().createReturnIn(new CreateReturnInRequest("SALES_RETURN",
                rma.id, rma.rmaNo, warehouseId, "rma-return-in:" + rma.id, returnLines));
        } catch (ApiException e) {
            throw e;
        }
        if (result == null || result.voucherId() == null) {
            throw new ApiException(503, CrmErrorCode.CRM_INVENTORY_UNAVAILABLE,
                "Inventory voucher API returned no voucher",
                Map.of(CrmResponseKey.Json.MODULE, "inventory"));
        }
        RmaStatus oldStatus = rma.status;
        rma.status = RmaStatus.APPROVED_WAIT_INVENTORY;
        rma.approvedBy = actorId;
        rma.approvedAt = now;
        rma.inventoryVoucherId = result.voucherId();
        rma.inventoryVoucherNo = result.voucherNo();
        rma.updatedBy = actorId;
        rma.updatedAt = now;
        audit.recordDiff(tenantId, actorId, "RMA", rma.id, "status",
            oldStatus == null ? null : oldStatus.name(),
            RmaStatus.APPROVED_WAIT_INVENTORY.name(), "APPROVE");
        audit.recordDiff(tenantId, actorId, "RMA", rma.id, "inventory_voucher_id", null,
            result.voucherId(), "APPROVE");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(CrmResponseKey.Json.RMA_ID, rma.id.toString());
        payload.put(CrmResponseKey.Json.RMA_NO, rma.rmaNo);
        payload.put(CrmResponseKey.Json.STATUS, RmaStatus.APPROVED_WAIT_INVENTORY.name());
        payload.put(CrmResponseKey.Json.INVENTORY_VOUCHER_ID, result.voucherId().toString());
        payload.put(CrmResponseKey.Json.INVENTORY_VOUCHER_NO, result.voucherNo());
        events.publish(tenantId, "crm.rma.approved", "rma", rma.id.toString(), payload,
            "crm-rma-approved:" + rma.id);
    }

    private UUID resolveReturnWarehouse(UUID tenantId, CrmSalesReturn rma,
                                        List<CrmSalesReturnLine> lineRows) {
        CrmFieldDiff diff = fieldDiffs.find(
            "tenantId = ?1 and entityType = 'RMA' and entityId = ?2 and fieldName = 'warehouse_id' "
                + "order by changedAt desc, id desc", tenantId, rma.id).firstResult();
        if (diff != null && diff.newValue != null && !diff.newValue.isNull()) {
            try {
                return UUID.fromString(diff.newValue.asText());
            } catch (IllegalArgumentException ignored) {
                // fall back to availability-derived warehouse
            }
        }
        List<UUID> skuIds = new ArrayList<>();
        for (CrmSalesReturnLine line : lineRows) {
            if (line.skuId != null && !skuIds.contains(line.skuId)) {
                skuIds.add(line.skuId);
            }
        }
        Map<UUID, List<CrmInventorySupport.WarehouseAvailability>> availability =
            inventory.availabilityBySku(tenantId, skuIds);
        List<CrmInventorySupport.WarehouseAvailability> candidates = new ArrayList<>();
        for (List<CrmInventorySupport.WarehouseAvailability> list : availability.values()) {
            candidates.addAll(list);
        }
        candidates.sort(Comparator.comparing(w -> w.warehouseCode() == null ? ""
            : w.warehouseCode()));
        if (candidates.isEmpty()) {
            throw CrmSupport.validation("warehouse_id", "VALIDATION_NOT_FOUND", Map.of());
        }
        return candidates.get(0).warehouseId();
    }

    private CrmReturnSettlement settleInternal(UUID tenantId, UUID actorId, CrmSalesReturn rma) {
        CrmReturnSettlement existing = settlements.find("tenantId = ?1 and rmaId = ?2", tenantId,
            rma.id).firstResult();
        if (existing != null) {
            return existing;
        }
        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        BigDecimal amount = CrmSupport.money(CrmSupport.nz(rma.acceptedReturnAmount));
        CrmReturnSettlement settlement = new CrmReturnSettlement();
        settlement.id = UUID.randomUUID();
        settlement.tenantId = tenantId;
        settlement.rmaId = rma.id;
        settlement.method = rma.method;
        settlement.amount = amount;
        settlement.status = ReturnSettlementStatus.POSTED;
        settlement.idempotencyKey = "rma-settle:" + rma.id;
        settlement.createdBy = actorId;
        settlement.createdAt = now;
        RmaMethod method = rma.method == null ? RmaMethod.CREDIT_NOTE : rma.method;
        boolean ledgerChanged = false;
        switch (method) {
            case CREDIT_NOTE, REFUND -> {
                if (amount.signum() > 0) {
                    CrmReceivableLedger entry = postReturnCredit(tenantId, actorId, rma, amount,
                        today, now);
                    settlement.ledgerEntryId = entry.id;
                    ledgerChanged = true;
                }
                if (method == RmaMethod.REFUND) {
                    CrmPaymentReceipt refund = new CrmPaymentReceipt();
                    refund.id = UUID.randomUUID();
                    refund.tenantId = tenantId;
                    refund.receiptNo = nextRefundNo(tenantId);
                    refund.accountId = rma.accountId;
                    refund.receiptDate = today;
                    refund.amount = amount.signum() > 0 ? amount : CrmSupport.money(BigDecimal.ZERO);
                    refund.currencyCode = rma.currencyCode;
                    refund.paymentMethod = PaymentMethod.OTHER;
                    refund.status = PaymentReceiptStatus.POSTED;
                    refund.note = "RMA_REFUND:" + rma.rmaNo;
                    refund.idempotencyKey = "rma-refund:" + rma.id;
                    refund.createdBy = actorId;
                    refund.createdAt = now;
                    refund.updatedBy = actorId;
                    refund.updatedAt = now;
                    refund.postedBy = actorId;
                    refund.postedAt = now;
                    receipts.persist(refund);
                    settlement.refundReceiptId = refund.id;
                }
            }
            case EXCHANGE -> {
                CrmSalesOrder order = salesOrders.find("tenantId = ?1 and id = ?2", tenantId,
                    rma.orderId).firstResult();
                List<SalesOrderLineInput> exchangeLines = new ArrayList<>();
                for (CrmSalesReturnLine line : linesOf(tenantId, rma.id)) {
                    exchangeLines.add(new SalesOrderLineInput(line.skuId, null, null, line.uomCode,
                        line.qty, line.unitPrice, BigDecimal.ZERO, BigDecimal.ZERO, null, null));
                }
                CrmSalesOrder exchange = salesOrderService.createReplacementOrder(tenantId, actorId,
                    rma.id, rma.accountId, rma.currencyCode,
                    order == null ? null : order.ownerEmployeeId,
                    order == null ? null : order.branchId, order == null ? null : order.teamId,
                    order == null ? null : order.contractId, exchangeLines);
                settlement.exchangeOrderId = exchange.id;
                rma.exchangeOrderId = exchange.id;
                audit.recordLineage(tenantId, actorId, "RMA", rma.id, "SALES_ORDER", exchange.id,
                    LineageRelation.SETTLED_BY);
            }
            default -> { }
        }
        settlements.persist(settlement);
        RmaStatus oldStatus = rma.status;
        rma.status = RmaStatus.COMPLETED;
        rma.updatedBy = actorId;
        rma.updatedAt = now;
        audit.recordDiff(tenantId, actorId, "RMA", rma.id, "status",
            oldStatus == null ? null : oldStatus.name(), RmaStatus.COMPLETED.name(), "SETTLE");
        if (ledgerChanged) {
            var snapshot = credit.lockForAccount(tenantId, actorId, rma.accountId);
            if (snapshot != null) {
                credit.recompute(snapshot, actorId);
            }
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(CrmResponseKey.Json.RMA_ID, rma.id.toString());
        payload.put(CrmResponseKey.Json.RMA_NO, rma.rmaNo);
        payload.put(CrmResponseKey.Json.METHOD, method.name());
        payload.put(CrmResponseKey.Json.AMOUNT, amount);
        payload.put(CrmResponseKey.Json.SETTLEMENT_ID, settlement.id.toString());
        payload.put(CrmResponseKey.Json.LEDGER_ENTRY_ID,
            settlement.ledgerEntryId == null ? null : settlement.ledgerEntryId.toString());
        payload.put(CrmResponseKey.Json.REFUND_RECEIPT_ID,
            settlement.refundReceiptId == null ? null : settlement.refundReceiptId.toString());
        payload.put(CrmResponseKey.Json.EXCHANGE_ORDER_ID,
            settlement.exchangeOrderId == null ? null : settlement.exchangeOrderId.toString());
        events.publish(tenantId, "crm.rma.settled", "rma", rma.id.toString(), payload,
            "crm-rma-settled:" + rma.id);
        audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId("rma-settle",
            rma.id.toString()), "crm.rma.settled", "crm", rma.id.toString(), "SETTLED");
        return settlement;
    }

    private CrmReceivableLedger postReturnCredit(UUID tenantId, UUID actorId, CrmSalesReturn rma,
                                                 BigDecimal amount, LocalDate entryDate,
                                                 Instant now) {
        String key = "rma-credit:" + rma.id;
        CrmReceivableLedger existing = ledger.find("tenantId = ?1 and idempotencyKey = ?2",
            tenantId, key).firstResult();
        if (existing != null) {
            return existing;
        }
        CrmReceivableLedger entry = new CrmReceivableLedger();
        entry.id = UUID.randomUUID();
        entry.tenantId = tenantId;
        entry.accountId = rma.accountId;
        entry.rmaId = rma.id;
        entry.entryType = ReceivableEntryType.RETURN_CREDIT;
        entry.entryDate = entryDate;
        entry.dueDate = null;
        entry.debitAmount = CrmSupport.money(BigDecimal.ZERO);
        entry.creditAmount = CrmSupport.money(amount);
        entry.currencyCode = rma.currencyCode;
        entry.sourceType = "RMA";
        entry.sourceId = rma.id;
        entry.description = "Return credit " + rma.rmaNo;
        entry.idempotencyKey = key;
        entry.createdBy = actorId;
        entry.createdAt = now;
        ledger.persist(entry);
        return entry;
    }

    // ------------------------------------------------------------------
    // Line building / validation
    // ------------------------------------------------------------------

    private List<CrmSalesReturnLine> buildLines(UUID tenantId, CrmSalesOrder order,
                                                Map<UUID, CrmSalesOrderLine> orderLines,
                                                List<SalesReturnLineInput> inputs,
                                                UUID excludeRmaId) {
        List<CrmSalesReturnLine> built = new ArrayList<>();
        Map<UUID, BigDecimal> requestedByLine = new LinkedHashMap<>();
        int lineNo = 0;
        for (SalesReturnLineInput input : inputs) {
            lineNo++;
            if (input == null || input.orderLineId() == null) {
                throw CrmSupport.validation("lines.order_line_id", "VALIDATION_REQUIRED",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo));
            }
            CrmSalesOrderLine orderLine = orderLines.get(input.orderLineId());
            if (orderLine == null) {
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_RMA_LINE_INVALID,
                    Map.of(CrmResponseKey.Json.ORDER_LINE_ID, input.orderLineId().toString()));
            }
            if (input.qty() == null || input.qty().signum() <= 0) {
                throw CrmSupport.validation("lines.qty", "VALIDATION_MIN_VALUE",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo, "min", 0));
            }
            BigDecimal qty = CrmSupport.qty(input.qty());
            ReturnCondition condition = CrmSupport.parseEnum(ReturnCondition.class,
                input.condition(), "condition", ReturnCondition.GOOD);
            BigDecimal fee = input.restockingFee() == null ? CrmSupport.money(BigDecimal.ZERO)
                : CrmSupport.money(input.restockingFee());
            if (fee.signum() < 0) {
                throw CrmSupport.validation("lines.restocking_fee", "VALIDATION_MIN_VALUE",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo, "min", 0));
            }
            ArrayNode serials = null;
            if (input.serialNos() != null && !input.serialNos().isEmpty()) {
                serials = objectMapper.createArrayNode();
                for (String serial : input.serialNos()) {
                    if (serial != null && !serial.isBlank()) {
                        serials.add(serial.trim());
                    }
                }
            }
            CrmSalesReturnLine line = new CrmSalesReturnLine();
            line.lineNo = lineNo;
            line.orderLineId = orderLine.id;
            line.skuId = orderLine.skuId;
            line.uomCode = orderLine.uomCode;
            line.qty = qty;
            line.unitPrice = orderLine.unitPrice;
            line.acceptedAmount = CrmSupport.money(qty.multiply(CrmSupport.nz(orderLine.unitPrice)));
            line.restockingFee = fee;
            line.lotId = input.lotId();
            line.serialNos = serials;
            line.condition = condition;
            built.add(line);
            requestedByLine.merge(orderLine.id, qty, BigDecimal::add);
        }
        for (Map.Entry<UUID, BigDecimal> entry : requestedByLine.entrySet()) {
            CrmSalesOrderLine orderLine = orderLines.get(entry.getKey());
            BigDecimal alreadyReturned = returnedQtyForOrderLine(tenantId, orderLine.id,
                excludeRmaId);
            BigDecimal maxReturnable = CrmSupport.nz(orderLine.deliveredQty)
                .subtract(alreadyReturned).max(BigDecimal.ZERO);
            if (entry.getValue().compareTo(maxReturnable) > 0) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put("line_id", orderLine.id.toString());
                params.put("max_returnable", maxReturnable);
                params.put("requested", entry.getValue());
                throw CrmSupport.unprocessable(CrmErrorCode.CRM_RMA_CAP_EXCEEDED, params);
            }
        }
        return built;
    }

    private BigDecimal returnedQtyForOrderLine(UUID tenantId, UUID orderLineId, UUID excludeRmaId) {
        BigDecimal total = BigDecimal.ZERO;
        for (CrmSalesReturnLine line : returnLines.find(
                "tenantId = ?1 and orderLineId = ?2", tenantId, orderLineId).list()) {
            if (excludeRmaId != null && excludeRmaId.equals(line.rmaId)) {
                continue;
            }
            CrmSalesReturn rma = returns.find("tenantId = ?1 and id = ?2", tenantId, line.rmaId)
                .firstResult();
            if (rma == null || rma.status == RmaStatus.CANCELLED || rma.status == RmaStatus.REJECTED) {
                continue;
            }
            total = total.add(CrmSupport.nz(line.qty));
        }
        return total;
    }

    private void recordWarehouse(UUID tenantId, UUID actorId, CrmSalesReturn rma,
                                 List<CrmSalesReturnLine> lines, UUID warehouseId) {
        List<UUID> skuIds = new ArrayList<>();
        for (CrmSalesReturnLine line : lines) {
            if (line.skuId != null && !skuIds.contains(line.skuId)) {
                skuIds.add(line.skuId);
            }
        }
        Map<UUID, List<CrmInventorySupport.WarehouseAvailability>> availability =
            inventory.availabilityBySku(tenantId, skuIds);
        boolean found = false;
        for (List<CrmInventorySupport.WarehouseAvailability> list : availability.values()) {
            for (CrmInventorySupport.WarehouseAvailability w : list) {
                if (warehouseId.equals(w.warehouseId())) {
                    found = true;
                    break;
                }
            }
        }
        if (!found) {
            throw CrmSupport.validation("warehouse_id", "VALIDATION_NOT_FOUND",
                Map.of(CrmResponseKey.Json.WAREHOUSE_ID, warehouseId.toString()));
        }
        audit.recordDiff(tenantId, actorId, "RMA", rma.id, "warehouse_id", null,
            warehouseId.toString(), "RMA_WAREHOUSE");
    }

    private void persistLines(UUID tenantId, UUID actorId, UUID rmaId,
                              List<CrmSalesReturnLine> built, Instant now) {
        for (CrmSalesReturnLine line : built) {
            line.id = UUID.randomUUID();
            line.tenantId = tenantId;
            line.rmaId = rmaId;
            line.createdBy = actorId;
            line.createdAt = now;
            line.updatedBy = actorId;
            line.updatedAt = now;
            returnLines.persist(line);
        }
    }

    // ------------------------------------------------------------------
    // Mapping / helpers
    // ------------------------------------------------------------------

    public CrmSalesReturn requireRma(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_RMA_NOT_FOUND, Map.of());
        }
        CrmSalesReturn rma = returns.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
        if (rma == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_RMA_NOT_FOUND,
                Map.of(CrmResponseKey.Json.RMA_ID, id.toString()));
        }
        CrmAccount account = accountOf(tenantId, rma.accountId);
        if (account == null || !inScope(account)) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_RMA_NOT_FOUND,
                Map.of(CrmResponseKey.Json.RMA_ID, id.toString()));
        }
        return rma;
    }

    private SalesReturnDetailDto toDetail(UUID tenantId, CrmSalesReturn r) {
        List<SalesReturnLineDto> lineDtos = linesOf(tenantId, r.id).stream()
            .map(CrmRmaService::toLineDto).toList();
        UUID approvalTaskId = r.status == RmaStatus.PENDING_APPROVAL
            ? workflows.pendingTaskId(tenantId, "RMA", r.id) : null;
        return new SalesReturnDetailDto(r.id, r.rmaNo, r.orderId, r.accountId,
            accountDisplay(tenantId, r.accountId), r.status == null ? null : r.status.name(),
            r.method == null ? null : r.method.name(), r.reasonCode, r.reasonNote, r.restockingFee,
            r.acceptedReturnAmount, r.currencyCode, r.inventoryVoucherId, r.inventoryVoucherNo,
            r.stockReceivedAt, r.exchangeOrderId, r.requestedBy, r.approvedBy, r.approvedAt,
            r.customFieldsData, r.formVersion, r.createdAt, r.updatedAt, lineDtos, approvalTaskId);
    }

    private SalesReturnListItemDto toListItem(UUID tenantId, CrmSalesReturn r) {
        return new SalesReturnListItemDto(r.id, r.rmaNo, r.orderId, r.accountId,
            accountDisplay(tenantId, r.accountId), r.status == null ? null : r.status.name(),
            r.method == null ? null : r.method.name(), r.reasonCode, r.restockingFee,
            r.acceptedReturnAmount, r.currencyCode, r.createdAt, r.updatedAt);
    }

    private static SalesReturnLineDto toLineDto(CrmSalesReturnLine l) {
        return new SalesReturnLineDto(l.id, l.rmaId, l.orderLineId, l.lineNo, l.skuId, l.uomCode,
            l.qty, l.unitPrice, l.acceptedAmount, l.restockingFee,
            l.condition == null ? null : l.condition.name(), l.lotId, l.serialNos);
    }

    private static ReturnSettlementDto toSettlementDto(CrmReturnSettlement s) {
        return new ReturnSettlementDto(s.id, s.rmaId, s.method == null ? null : s.method.name(),
            s.ledgerEntryId, s.refundReceiptId, s.exchangeOrderId, s.amount,
            s.status == null ? null : s.status.name(), s.createdAt);
    }

    private List<CrmSalesReturnLine> linesOf(UUID tenantId, UUID rmaId) {
        List<CrmSalesReturnLine> rows = new ArrayList<>(returnLines.find(
            "tenantId = ?1 and rmaId = ?2 order by lineNo asc", tenantId, rmaId).list());
        rows.sort(Comparator.comparing(l -> l.lineNo == null ? 0 : l.lineNo));
        return rows;
    }

    private static BigDecimal sumAccepted(List<CrmSalesReturnLine> lines) {
        BigDecimal total = BigDecimal.ZERO;
        for (CrmSalesReturnLine line : lines) {
            total = total.add(CrmSupport.nz(line.acceptedAmount));
        }
        return CrmSupport.money(total);
    }

    private static BigDecimal sumLineFees(List<CrmSalesReturnLine> lines) {
        BigDecimal total = BigDecimal.ZERO;
        for (CrmSalesReturnLine line : lines) {
            total = total.add(CrmSupport.nz(line.restockingFee));
        }
        return CrmSupport.money(total);
    }

    private static List<String> serialNosOf(JsonNode node) {
        if (node == null || !node.isArray()) {
            return null;
        }
        List<String> out = new ArrayList<>();
        for (JsonNode item : node) {
            if (item != null && !item.isNull()) {
                out.add(item.asText());
            }
        }
        return out;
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

    private static ApiException rmaStateInvalid(RmaStatus status) {
        return CrmSupport.conflict(CrmErrorCode.CRM_RMA_INVALID_STATE,
            Map.of(CrmResponseKey.Json.CURRENT_STATUS, status == null ? "" : status.name()));
    }

    private boolean processedEventExists(UUID tenantId, String prefix, String key) {
        return processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            CrmLeadService.idempotencyEventId(prefix, key)).firstResult() != null;
    }

    private CrmSalesReturn findIdempotentRma(UUID tenantId, String prefix, String key) {
        CrmProcessedEvent event = processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            CrmLeadService.idempotencyEventId(prefix, key)).firstResult();
        if (event == null || event.aggregateId == null) {
            return null;
        }
        try {
            return returns.find("tenantId = ?1 and id = ?2", tenantId,
                UUID.fromString(event.aggregateId)).firstResult();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String nextRmaNo(UUID tenantId) {
        long n = returns.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String no = String.format("RMA-%05d", n);
            if (returns.count("tenantId = ?1 and rmaNo = ?2", tenantId, no) == 0) {
                return no;
            }
        }
    }

    private String nextRefundNo(UUID tenantId) {
        long n = receipts.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String no = String.format("RFD-%05d", n);
            if (receipts.count("tenantId = ?1 and receiptNo = ?2", tenantId, no) == 0) {
                return no;
            }
        }
    }

    private static boolean inDateRange(Instant value, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (value == null) {
            return false;
        }
        LocalDate date = value.atZone(ZoneOffset.UTC).toLocalDate();
        if (from != null && date.isBefore(from)) {
            return false;
        }
        return to == null || !date.isAfter(to);
    }

    private static Map<String, Object> rmaSummary(CrmSalesReturn r) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.RMA_NO, r.rmaNo);
        map.put(CrmResponseKey.Json.STATUS, r.status == null ? null : r.status.name());
        map.put(CrmResponseKey.Json.METHOD, r.method == null ? null : r.method.name());
        map.put(CrmResponseKey.Json.ACCEPTED_RETURN_AMOUNT, r.acceptedReturnAmount);
        return map;
    }
}
