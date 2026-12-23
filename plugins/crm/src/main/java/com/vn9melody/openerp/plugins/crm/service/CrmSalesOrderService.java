package com.vn9melody.openerp.plugins.crm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.CancelSalesOrderRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.CloseRemainingRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.ConfirmSalesOrderRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.CreateSalesOrderRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.CreditCheckResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.DeliveryProgressDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.ReservationLineDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.ReservationRefDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.ReserveBackorderRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderConfirmResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderLineDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderLineInput;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.UpdateSalesOrderRequest;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmActivity;
import com.vn9melody.openerp.plugins.crm.entity.CrmContract;
import com.vn9melody.openerp.plugins.crm.entity.CrmCreditSnapshot;
import com.vn9melody.openerp.plugins.crm.entity.CrmFieldDiff;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotation;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotationLine;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotationVersion;
import com.vn9melody.openerp.plugins.crm.entity.CrmReceivableLedger;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrderLine;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import com.vn9melody.openerp.plugins.crm.enums.ActivityType;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.ConfirmationMode;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import com.vn9melody.openerp.plugins.crm.enums.QuotationSourceType;
import com.vn9melody.openerp.plugins.crm.enums.ReceivableEntryType;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContractRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmFieldDiffRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmReceivableLedgerRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReleaseRequest;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReserveLine;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReserveRequest;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReservationResult;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Group G — Sales Orders, credit concurrency, in-process stock reservation and
 * delivery/backorder handling (DES-API §5.7; AC-09, AC-10, AC-11, AC-12,
 * AC-13, AC-20, AC-21; ADR-S14-002 §2.1–§2.2).
 *
 * <p>Confirm runs in one JTA transaction: locks the account + credit snapshot
 * rows ({@code SELECT ... FOR UPDATE}), decides credit (workflow
 * {@code crm.credit_override} or 422), calls
 * {@link InventoryReservationApi#reserve} with {@code MANDATORY} transaction
 * propagation (any insufficient-stock error rolls the whole transaction back)
 * and only then persists {@code CONFIRMED} + pending exposure. Pre-order /
 * backorder mode reserves nothing and adds no pending exposure.</p>
 */
@ApplicationScoped
public class CrmSalesOrderService {

    private static final List<String> SORT_FIELDS = List.of("created_at", "order_no", "grand_total",
        "expected_delivery_date");
    private static final List<String> LINE_SORT_FIELDS = List.of("line_no", "qty", "delivered_qty");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmEventPublisher events;
    @Inject CrmFormSupport forms;
    @Inject CrmSettingsService settingsService;
    @Inject CrmPriceResolver priceResolver;
    @Inject CrmWorkflowSupport workflows;
    @Inject CrmInventorySupport inventory;
    @Inject CrmCreditSupport credit;
    @Inject ObjectMapper objectMapper;
    @Inject Instance<InventoryReservationApi> reservationApi;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository orders;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderLineRepository lines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmOpportunityRepository opportunities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationRepository quotations;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationLineRepository quotationLines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContractRepository contracts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmReceivableLedgerRepository ledger;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmFieldDiffRepository fieldDiffs;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmActivityRepository activities;

    public record SalesOrderFilter(String status, UUID accountId, UUID ownerEmployeeId,
                                   UUID branchId, String confirmationMode, LocalDate createdFrom,
                                   LocalDate createdTo, String q, int page, Integer size,
                                   String sort, String direction) {}

    private record Totals(BigDecimal subtotal, BigDecimal discountTotal, BigDecimal taxTotal,
                          BigDecimal grandTotal) {}

    /** One inventory delivery line read from the {@code inventory.voucher.posted} payload. */
    public record DeliveryLine(UUID skuId, BigDecimal qty) {}

    private record WarehouseChoice(UUID warehouseId, String warehouseCode, BigDecimal available) {}

    private record Insufficient(UUID skuId, BigDecimal available, BigDecimal requested,
                                List<Map<String, Object>> alternatives) {}

    // ------------------------------------------------------------------
    // List / get
    // ------------------------------------------------------------------

    public PageResult<SalesOrderListItemDto> list(UUID tenantId, SalesOrderFilter filter) {
        SalesOrderFilter f = filter == null ? new SalesOrderFilter(null, null, null, null, null,
            null, null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        SalesOrderStatus status = CrmSupport.parseEnum(SalesOrderStatus.class, f.status(), "status",
            null);
        ConfirmationMode mode = CrmSupport.parseEnum(ConfirmationMode.class, f.confirmationMode(),
            "confirmation_mode", null);
        CrmSupport.validateDateRange(f.createdFrom(), f.createdTo(), "created_at");
        return tx.run(tenantId, () -> {
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmSalesOrder> rows = new ArrayList<>();
            for (CrmSalesOrder order : orders.find("tenantId = ?1 and archivedAt is null", tenantId)
                    .list()) {
                if (!dataScope.inScope(order.ownerEmployeeId, order.branchId, order.teamId,
                    order.createdBy)) continue;
                if (status != null && order.status != status) continue;
                if (mode != null && order.confirmationMode != mode) continue;
                if (f.accountId() != null && !f.accountId().equals(order.accountId)) continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(order.ownerEmployeeId)) continue;
                if (f.branchId() != null && !f.branchId().equals(order.branchId)) continue;
                if (!inDateRange(order.createdAt, f.createdFrom(), f.createdTo())) continue;
                if (q != null && !matchesQuery(tenantId, order, q)) continue;
                rows.add(order);
            }
            Comparator<CrmSalesOrder> cmp = switch (sort) {
                case "order_no" -> Comparator.comparing(o -> o.orderNo,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "grand_total" -> Comparator.comparing(o -> o.grandTotal,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "expected_delivery_date" -> Comparator.comparing(o -> o.expectedDeliveryDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(o -> o.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<SalesOrderListItemDto> items = rows.subList(from,
                Math.min(from + size, rows.size())).stream()
                .map(o -> toListItem(tenantId, o)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public SalesOrderDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toDetail(tenantId, requireOrder(tenantId, id)));
    }

    // ------------------------------------------------------------------
    // Create / update
    // ------------------------------------------------------------------

    public SalesOrderDetailDto create(UUID tenantId, UUID actorId, CreateSalesOrderRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SALES_ORDER_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null) {
                CrmSalesOrder replay = findIdempotentOrder(tenantId, "crm-so-create", idem);
                if (replay != null) {
                    return toDetail(tenantId, replay);
                }
            }
            if (req.accountId() == null) {
                throw CrmSupport.validation("account_id", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                req.accountId()).firstResult();
            if (account == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, req.accountId().toString()));
            }
            dataScope.requireInScope(dataScope.inScope(account.ownerEmployeeId, account.branchId,
                    account.teamId, account.createdBy), CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                CrmResponseKey.Json.ACCOUNT_ID, account.id);
            if (account.archivedAt != null || account.mergedIntoAccountId != null) {
                throw CrmSupport.validation("account_id", "VALIDATION_INVALID", Map.of());
            }
            CrmOpportunity opportunity = null;
            if (req.opportunityId() != null) {
                opportunity = opportunities.find("tenantId = ?1 and id = ?2", tenantId,
                    req.opportunityId()).firstResult();
                if (opportunity == null || !account.id.equals(opportunity.accountId)) {
                    throw CrmSupport.validation("opportunity_id", "VALIDATION_INVALID", Map.of());
                }
            }
            CrmQuotation quotation = null;
            if (req.quotationId() != null) {
                quotation = quotations.find("tenantId = ?1 and id = ?2", tenantId,
                    req.quotationId()).firstResult();
                if (quotation == null || !account.id.equals(quotation.accountId)) {
                    throw CrmSupport.validation("quotation_id", "VALIDATION_INVALID", Map.of());
                }
            }
            CrmContract contract = null;
            if (req.contractId() != null) {
                contract = contracts.find("tenantId = ?1 and id = ?2", tenantId,
                    req.contractId()).firstResult();
                if (contract == null || !account.id.equals(contract.accountId)) {
                    throw CrmSupport.validation("contract_id", "VALIDATION_INVALID", Map.of());
                }
            }
            UUID priceListId = req.priceListId();
            if (priceListId == null && quotation != null) {
                priceListId = quotation.priceListId;
            }
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String currency = req.currencyCode() == null || req.currencyCode().isBlank()
                ? (quotation != null && quotation.currencyCode != null ? quotation.currencyCode
                    : (account.currencyCode != null ? account.currencyCode
                        : (settings.currencyCode == null ? "VND" : settings.currencyCode)))
                : req.currencyCode().trim().toUpperCase(Locale.ROOT);
            UUID owner = req.ownerEmployeeId() != null ? req.ownerEmployeeId()
                : (quotation != null && quotation.ownerEmployeeId != null
                    ? quotation.ownerEmployeeId
                    : (account.ownerEmployeeId != null ? account.ownerEmployeeId
                        : dataScope.callerEmployeeId()));
            if (req.ownerEmployeeId() != null) {
                requireActiveEmployee(req.ownerEmployeeId(), "owner_employee_id");
                dataScope.requireEmployeeInScope(req.ownerEmployeeId());
            }
            UUID branchId = req.branchId() != null ? req.branchId()
                : (quotation != null && quotation.branchId != null ? quotation.branchId
                    : account.branchId);
            if (req.branchId() != null) {
                validateBranch(req.branchId());
            }
            UUID teamId = req.teamId() != null ? req.teamId()
                : (quotation != null && quotation.teamId != null ? quotation.teamId
                    : account.teamId);
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            List<SalesOrderLineInput> inputs = req.lines();
            if ((inputs == null || inputs.isEmpty()) && quotation != null) {
                inputs = linesFromQuotation(tenantId, quotation);
            }
            if (inputs == null || inputs.isEmpty()) {
                throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmSalesOrderLine> builtLines = buildLines(tenantId, account, priceListId, inputs);
            Totals totals = totals(builtLines);
            Instant now = Instant.now();
            QuotationSourceType sourceType = resolveSourceType(req.sourceType(), quotation,
                opportunity);
            UUID sourceRefId = req.sourceRefId() != null ? req.sourceRefId()
                : (quotation != null ? quotation.id : (opportunity != null ? opportunity.id
                    : account.id));
            CrmSalesOrder order = new CrmSalesOrder();
            order.id = UUID.randomUUID();
            order.tenantId = tenantId;
            order.orderNo = nextOrderNo(tenantId);
            order.accountId = account.id;
            order.opportunityId = opportunity != null ? opportunity.id
                : (quotation != null ? quotation.opportunityId : null);
            order.quotationId = quotation != null ? quotation.id : null;
            order.quotationVersionId = quotation != null ? quotation.currentVersionId : null;
            order.contractId = contract != null ? contract.id : null;
            order.priceListId = priceListId;
            order.status = SalesOrderStatus.DRAFT;
            order.confirmationMode = null;
            order.currencyCode = currency;
            order.subtotal = totals.subtotal();
            order.discountTotal = totals.discountTotal();
            order.taxTotal = totals.taxTotal();
            order.grandTotal = totals.grandTotal();
            order.deliveredAmount = CrmSupport.money(BigDecimal.ZERO);
            order.ownerEmployeeId = owner;
            order.branchId = branchId;
            order.teamId = teamId;
            order.sourceType = sourceType;
            order.sourceRefId = sourceRefId;
            order.expectedDeliveryDate = req.expectedDeliveryDate();
            order.customFieldsData = req.customFieldsData() == null || req.customFieldsData().isNull()
                ? null : req.customFieldsData();
            order.formVersion = CrmSupport.trimToNull(req.formVersion());
            order.createdBy = actorId;
            order.createdAt = now;
            order.updatedBy = actorId;
            order.updatedAt = now;
            orders.persist(order);
            persistLines(tenantId, actorId, order.id, builtLines, now);
            if (quotation != null && quotation.currentVersionId != null) {
                audit.recordLineage(tenantId, actorId, "SALES_ORDER", order.id, "QUOTATION_VERSION",
                    quotation.currentVersionId, LineageRelation.ORDERED_FROM);
            }
            audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "sales_order", null,
                orderSummary(order), "CREATE");
            if (quotation == null && opportunity == null) {
                recordDirectSales(tenantId, actorId, account, order, owner, branchId, now);
            }
            forms.captureSnapshot(tenantId, actorId, "CRM_SALES_ORDER", order.id, order.branchId,
                order.customFieldsData, order.formVersion);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-so-create", idem), "crm.sales_order.created", "crm",
                    order.id.toString(), "CREATED");
            }
            return toDetail(tenantId, order);
        });
    }

    /**
     * Creates a replacement DRAFT sales order (RMA {@code EXCHANGE}) reusing the
     * same order-number sequence and persistence rules. Runs in the caller's
     * transaction.
     */
    public CrmSalesOrder createReplacementOrder(UUID tenantId, UUID actorId, UUID rmaId,
                                                UUID accountId, String currencyCode, UUID ownerId,
                                                UUID branchId, UUID teamId, UUID contractId,
                                                List<SalesOrderLineInput> lineInputs) {
        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId)
            .firstResult();
        List<CrmSalesOrderLine> built = buildLines(tenantId, account, null, lineInputs);
        Totals totals = totals(built);
        Instant now = Instant.now();
        CrmSalesOrder order = new CrmSalesOrder();
        order.id = UUID.randomUUID();
        order.tenantId = tenantId;
        order.orderNo = nextOrderNo(tenantId);
        order.accountId = accountId;
        order.contractId = contractId;
        order.status = SalesOrderStatus.DRAFT;
        order.currencyCode = currencyCode;
        order.subtotal = totals.subtotal();
        order.discountTotal = totals.discountTotal();
        order.taxTotal = totals.taxTotal();
        order.grandTotal = totals.grandTotal();
        order.deliveredAmount = CrmSupport.money(BigDecimal.ZERO);
        order.ownerEmployeeId = ownerId;
        order.branchId = branchId;
        order.teamId = teamId;
        order.sourceType = QuotationSourceType.CUSTOMER;
        order.sourceRefId = rmaId;
        order.createdBy = actorId;
        order.createdAt = now;
        order.updatedBy = actorId;
        order.updatedAt = now;
        orders.persist(order);
        persistLines(tenantId, actorId, order.id, built, now);
        audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "sales_order", null,
            orderSummary(order), "RMA_EXCHANGE");
        return order;
    }

    /**
     * Creates a DRAFT sales order from an accepted/approved quotation version in
     * the caller's transaction (quotation {@code convert-to-order}).
     */
    public CrmSalesOrder createFromQuotation(UUID tenantId, UUID actorId, CrmQuotation quotation,
                                             List<CrmQuotationLine> quotationLines,
                                             LocalDate expectedDeliveryDate, String note) {
        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
            quotation.accountId).firstResult();
        if (account == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                Map.of(CrmResponseKey.Json.ACCOUNT_ID, String.valueOf(quotation.accountId)));
        }
        Instant now = Instant.now();
        CrmSalesOrder order = new CrmSalesOrder();
        order.id = UUID.randomUUID();
        order.tenantId = tenantId;
        order.orderNo = nextOrderNo(tenantId);
        order.accountId = quotation.accountId;
        order.opportunityId = quotation.opportunityId;
        order.quotationId = quotation.id;
        order.quotationVersionId = quotation.currentVersionId;
        order.priceListId = quotation.priceListId;
        order.status = SalesOrderStatus.DRAFT;
        order.currencyCode = quotation.currencyCode;
        order.subtotal = quotation.subtotal;
        order.discountTotal = quotation.discountTotal;
        order.taxTotal = quotation.taxTotal;
        order.grandTotal = quotation.grandTotal;
        order.deliveredAmount = CrmSupport.money(BigDecimal.ZERO);
        order.ownerEmployeeId = quotation.ownerEmployeeId;
        order.branchId = quotation.branchId;
        order.teamId = quotation.teamId;
        order.sourceType = quotation.opportunityId != null
            ? QuotationSourceType.OPPORTUNITY : QuotationSourceType.CUSTOMER;
        order.sourceRefId = quotation.id;
        order.expectedDeliveryDate = expectedDeliveryDate;
        order.createdBy = actorId;
        order.createdAt = now;
        order.updatedBy = actorId;
        order.updatedAt = now;
        orders.persist(order);
        int lineNo = 0;
        for (CrmQuotationLine source : quotationLines) {
            lineNo++;
            CrmSalesOrderLine line = new CrmSalesOrderLine();
            line.id = UUID.randomUUID();
            line.tenantId = tenantId;
            line.orderId = order.id;
            line.lineNo = lineNo;
            line.skuId = source.skuId;
            line.skuCode = source.skuCode;
            line.description = source.description;
            line.uomCode = source.uomCode;
            line.qty = source.qty;
            line.deliveredQty = CrmSupport.qty(BigDecimal.ZERO);
            line.closedRemainingQty = CrmSupport.qty(BigDecimal.ZERO);
            line.reservedQty = CrmSupport.qty(BigDecimal.ZERO);
            line.unitPrice = source.unitPrice;
            line.discountPct = source.discountPct;
            line.discountAmount = source.discountAmount;
            line.taxRate = source.taxRate;
            line.lineSubtotal = source.lineSubtotal;
            line.lineTotal = source.lineTotal;
            line.customFieldsData = source.customFieldsData;
            line.formVersion = source.formVersion;
            line.createdBy = actorId;
            line.createdAt = now;
            line.updatedBy = actorId;
            line.updatedAt = now;
            lines.persist(line);
        }
        if (note != null && !note.isBlank()) {
            audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "convert_note", null,
                note.trim(), "CONVERT_FROM_QUOTATION");
        }
        audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "sales_order", null,
            orderSummary(order), "CONVERT_FROM_QUOTATION");
        return order;
    }

    public SalesOrderDetailDto update(UUID tenantId, UUID actorId, UUID id,
                                      UpdateSalesOrderRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SALES_ORDER_UPDATE");
            CrmSalesOrder order = requireOrder(tenantId, id);
            if (order.status != SalesOrderStatus.DRAFT) {
                throw orderStatusInvalid(order.status);
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.expectedDeliveryDate() != null) {
                changes.add(new CrmAuditService.Change("expected_delivery_date",
                    order.expectedDeliveryDate, req.expectedDeliveryDate()));
                order.expectedDeliveryDate = req.expectedDeliveryDate();
            }
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()) {
                if (!req.customFieldsData().isObject()) {
                    throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
                }
                changes.add(new CrmAuditService.Change("custom_fields_data",
                    order.customFieldsData, req.customFieldsData()));
                order.customFieldsData = req.customFieldsData();
            }
            if (req.formVersion() != null) {
                String version = CrmSupport.trimToNull(req.formVersion());
                changes.add(new CrmAuditService.Change("form_version", order.formVersion, version));
                order.formVersion = version;
            }
            if (req.lines() != null) {
                if (req.lines().isEmpty()) {
                    throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
                }
                CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                    order.accountId).firstResult();
                List<CrmSalesOrderLine> built = buildLines(tenantId, account, order.priceListId,
                    req.lines());
                Totals totals = totals(built);
                for (CrmSalesOrderLine old : lines.find("tenantId = ?1 and orderId = ?2", tenantId,
                        order.id).list()) {
                    lines.delete(old);
                }
                lines.flush();
                persistLines(tenantId, actorId, order.id, built, Instant.now());
                changes.add(new CrmAuditService.Change("lines", "previous", "replaced"));
                changes.add(new CrmAuditService.Change("grand_total", order.grandTotal,
                    totals.grandTotal()));
                order.subtotal = totals.subtotal();
                order.discountTotal = totals.discountTotal();
                order.taxTotal = totals.taxTotal();
                order.grandTotal = totals.grandTotal();
            }
            order.updatedBy = actorId;
            order.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "SALES_ORDER", order.id, "UPDATE", changes);
            forms.captureSnapshot(tenantId, actorId, "CRM_SALES_ORDER", order.id, order.branchId,
                order.customFieldsData, order.formVersion);
            return toDetail(tenantId, order);
        });
    }

    // ------------------------------------------------------------------
    // Credit check / confirm / reserve / cancel / close-remaining
    // ------------------------------------------------------------------

    public CreditCheckResultDto creditCheck(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            CrmSalesOrder order = requireOrder(tenantId, id);
            CrmAccount account = credit.accountOrNull(tenantId, order.accountId);
            BigDecimal open = credit.openReceivable(tenantId, order.accountId);
            CrmCreditSnapshot snapshot = credit.findOrNull(tenantId, order.accountId);
            BigDecimal pending = snapshot == null ? BigDecimal.ZERO
                : CrmSupport.nz(snapshot.pendingExposure);
            boolean unlimited = account != null && Boolean.TRUE.equals(account.creditLimitUnlimited);
            BigDecimal limit = account != null && account.creditLimit != null ? account.creditLimit
                : (snapshot != null && snapshot.creditLimit != null ? snapshot.creditLimit
                    : CrmSupport.money(BigDecimal.ZERO));
            BigDecimal remaining = unlimited ? null
                : CrmSupport.money(limit.subtract(open).subtract(pending));
            BigDecimal required = CrmSupport.money(CrmSupport.nz(order.grandTotal));
            boolean allowed = unlimited || remaining.compareTo(required) >= 0;
            return new CreditCheckResultDto(order.accountId, order.currencyCode,
                CrmSupport.money(limit), unlimited, CrmSupport.money(open), CrmSupport.money(pending),
                remaining, required, allowed, !allowed);
        });
    }

    public SalesOrderConfirmResultDto confirm(UUID tenantId, UUID actorId, UUID id,
                                              ConfirmSalesOrderRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SALES_ORDER_CONFIRM");
            ConfirmSalesOrderRequest r = req == null
                ? new ConfirmSalesOrderRequest(null, null) : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            if (idem == null) {
                throw CrmSupport.validation("idempotency_key", "VALIDATION_REQUIRED", Map.of());
            }
            CrmSalesOrder order = requireOrder(tenantId, id);
            CrmProcessedEvent replay = processedEvent(tenantId, "crm-so-confirm", idem);
            if (replay != null) {
                if (!order.id.toString().equals(replay.aggregateId)) {
                    throw CrmSupport.conflict(CrmErrorCode.CRM_IDEMPOTENCY_CONFLICT, Map.of());
                }
                return currentConfirmResult(tenantId, order);
            }
            if (order.status == SalesOrderStatus.PENDING_APPROVAL) {
                return currentConfirmResult(tenantId, order);
            }
            if (order.status != SalesOrderStatus.DRAFT) {
                throw orderStatusInvalid(order.status);
            }
            CrmAccount account = credit.accountOrNull(tenantId, order.accountId);
            if (account == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, String.valueOf(order.accountId)));
            }
            CrmCreditSnapshot snapshot = credit.lockForAccount(tenantId, actorId, order.accountId);
            credit.recompute(snapshot, actorId);
            BigDecimal required = CrmSupport.money(CrmSupport.nz(order.grandTotal));
            if (!Boolean.TRUE.equals(snapshot.creditLimitUnlimited)
                && credit.remainingCredit(snapshot).compareTo(required) < 0) {
                return requestCreditOverride(tenantId, actorId, order, snapshot, required, idem,
                    r.note());
            }
            return confirmWithStock(tenantId, actorId, order, snapshot, required, idem,
                "crm-so-confirm", true);
        });
    }

    public SalesOrderConfirmResultDto reserve(UUID tenantId, UUID actorId, UUID id,
                                              ReserveBackorderRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SALES_ORDER_RESERVE");
            ReserveBackorderRequest r = req == null
                ? new ReserveBackorderRequest(null, null, null) : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            CrmSalesOrder order = requireOrder(tenantId, id);
            if (idem != null) {
                CrmProcessedEvent replay = processedEvent(tenantId, "crm-so-reserve", idem);
                if (replay != null) {
                    if (!order.id.toString().equals(replay.aggregateId)) {
                        throw CrmSupport.conflict(CrmErrorCode.CRM_IDEMPOTENCY_CONFLICT, Map.of());
                    }
                    return currentConfirmResult(tenantId, order);
                }
            }
            if (order.status == SalesOrderStatus.PENDING_APPROVAL) {
                return currentConfirmResult(tenantId, order);
            }
            if (order.status != SalesOrderStatus.CONFIRMED_BACKORDER) {
                throw orderStatusInvalid(order.status);
            }
            CrmCreditSnapshot snapshot = credit.lockForAccount(tenantId, actorId, order.accountId);
            if (snapshot == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, String.valueOf(order.accountId)));
            }
            credit.recompute(snapshot, actorId);
            BigDecimal required = CrmSupport.money(CrmSupport.nz(order.grandTotal));
            if (!Boolean.TRUE.equals(snapshot.creditLimitUnlimited)
                && credit.remainingCredit(snapshot).compareTo(required) < 0) {
                return requestCreditOverride(tenantId, actorId, order, snapshot, required, idem,
                    null);
            }
            // Explicit /reserve on a backorder must really reserve stock: never fall
            // back to another backorder (DES-API §5.7: insufficient stock -> 422).
            return confirmWithStock(tenantId, actorId, order, snapshot, required, idem,
                "crm-so-reserve", false);
        });
    }

    public SalesOrderDetailDto cancel(UUID tenantId, UUID actorId, UUID id,
                                      CancelSalesOrderRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SALES_ORDER_CANCEL");
            CancelSalesOrderRequest r = req == null ? new CancelSalesOrderRequest(null, null) : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            CrmSalesOrder order = requireOrder(tenantId, id);
            if (idem != null) {
                CrmProcessedEvent replay = processedEvent(tenantId, "crm-so-cancel", idem);
                if (replay != null) {
                    if (!order.id.toString().equals(replay.aggregateId)) {
                        throw CrmSupport.conflict(CrmErrorCode.CRM_IDEMPOTENCY_CONFLICT, Map.of());
                    }
                    return toDetail(tenantId, order);
                }
            }
            if (order.status == SalesOrderStatus.CANCELLED) {
                return toDetail(tenantId, order);
            }
            List<CrmSalesOrderLine> lineRows = linesOf(tenantId, order.id);
            boolean anyDelivered = lineRows.stream()
                .anyMatch(l -> CrmSupport.nz(l.deliveredQty).signum() > 0);
            if (anyDelivered) {
                // DES-API §5.7: cancel is only allowed while delivered_qty == 0.
                throw CrmSupport.conflict(CrmErrorCode.CRM_ORDER_PARTIALLY_DELIVERED,
                    Map.of(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString()));
            }
            if (order.status == SalesOrderStatus.DELIVERED
                || order.status == SalesOrderStatus.CLOSED
                || order.status == SalesOrderStatus.CLOSED_REMAINING
                || order.status == SalesOrderStatus.PARTIAL_DELIVERED) {
                throw orderStatusInvalid(order.status);
            }
            boolean hadReservation = lineRows.stream()
                    .anyMatch(l -> CrmSupport.nz(l.reservedQty).signum() > 0)
                || (order.confirmationMode == ConfirmationMode.STOCK_RESERVED
                    && order.status == SalesOrderStatus.CONFIRMED);
            if (hadReservation) {
                releaseReservations(tenantId, order, "so-release:" + order.id);
            }
            if (order.confirmationMode == ConfirmationMode.STOCK_RESERVED
                && order.status == SalesOrderStatus.CONFIRMED) {
                reducePendingExposure(tenantId, actorId, order,
                    CrmSupport.money(CrmSupport.nz(order.grandTotal)
                        .subtract(CrmSupport.nz(order.deliveredAmount))));
            }
            if (order.status == SalesOrderStatus.PENDING_APPROVAL) {
                CrmWorkflowLink link = workflows.findOpenLink(tenantId, "SALES_ORDER", order.id);
                if (link != null) {
                    workflows.completeLink(link, WorkflowLinkStatus.CANCELLED);
                }
            }
            for (CrmSalesOrderLine line : lineRows) {
                line.reservedQty = CrmSupport.qty(BigDecimal.ZERO);
                line.stockReservationIds = markReservationsReleased(line.stockReservationIds);
                line.updatedBy = actorId;
                line.updatedAt = Instant.now();
            }
            SalesOrderStatus oldStatus = order.status;
            order.status = SalesOrderStatus.CANCELLED;
            order.cancelledAt = Instant.now();
            order.cancelledBy = actorId;
            order.updatedBy = actorId;
            order.updatedAt = Instant.now();
            String reason = CrmSupport.trimToNull(r.reason());
            audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "status",
                oldStatus == null ? null : oldStatus.name(), SalesOrderStatus.CANCELLED.name(),
                "CANCEL");
            if (reason != null) {
                audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "cancel_reason", null,
                    reason, "CANCEL");
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
            payload.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
            payload.put(CrmResponseKey.Json.STATUS, SalesOrderStatus.CANCELLED.name());
            if (reason != null) {
                payload.put(CrmResponseKey.Json.REASON, reason);
            }
            events.publish(tenantId, "crm.sales_order.cancelled", "sales_order",
                order.id.toString(), payload, "crm-sales-order-cancelled:" + order.id);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-so-cancel", idem), "crm.sales_order.cancelled", "crm",
                    order.id.toString(), "CANCELLED");
            }
            return toDetail(tenantId, order);
        });
    }

    public SalesOrderDetailDto closeRemaining(UUID tenantId, UUID actorId, UUID id,
                                              CloseRemainingRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("SALES_ORDER_CLOSE_REMAINING");
            CloseRemainingRequest r = req == null ? new CloseRemainingRequest(null) : req;
            CrmSalesOrder order = requireOrder(tenantId, id);
            if (order.status == SalesOrderStatus.CLOSED_REMAINING
                || order.status == SalesOrderStatus.CLOSED) {
                return toDetail(tenantId, order);
            }
            if (order.status != SalesOrderStatus.PARTIAL_DELIVERED) {
                throw orderStatusInvalid(order.status);
            }
            List<CrmSalesOrderLine> lineRows = linesOf(tenantId, order.id);
            boolean anyClosed = false;
            for (CrmSalesOrderLine line : lineRows) {
                BigDecimal remaining = CrmSupport.nz(line.qty)
                    .subtract(CrmSupport.nz(line.deliveredQty))
                    .subtract(CrmSupport.nz(line.closedRemainingQty));
                if (remaining.signum() > 0) {
                    line.closedRemainingQty = CrmSupport.qty(
                        CrmSupport.nz(line.closedRemainingQty).add(remaining));
                    anyClosed = true;
                }
                line.reservedQty = CrmSupport.qty(BigDecimal.ZERO);
                line.stockReservationIds = markReservationsReleased(line.stockReservationIds);
                line.updatedBy = actorId;
                line.updatedAt = Instant.now();
            }
            if (!anyClosed) {
                throw orderStatusInvalid(order.status);
            }
            releaseReservations(tenantId, order, "so-release:" + order.id);
            reducePendingExposure(tenantId, actorId, order,
                CrmSupport.money(CrmSupport.nz(order.grandTotal)
                    .subtract(CrmSupport.nz(order.deliveredAmount))));
            SalesOrderStatus oldStatus = order.status;
            order.status = SalesOrderStatus.CLOSED_REMAINING;
            order.closeRemainingReason = CrmSupport.trimToNull(r.reason());
            order.updatedBy = actorId;
            order.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "status",
                oldStatus == null ? null : oldStatus.name(),
                SalesOrderStatus.CLOSED_REMAINING.name(), "CLOSE_REMAINING");
            if (order.closeRemainingReason != null) {
                audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id,
                    "close_remaining_reason", null, order.closeRemainingReason,
                    "CLOSE_REMAINING");
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
            payload.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
            payload.put(CrmResponseKey.Json.STATUS, SalesOrderStatus.CLOSED_REMAINING.name());
            events.publish(tenantId, "crm.sales_order.closed_remaining", "sales_order",
                order.id.toString(), payload, "crm-sales-order-closed:" + order.id);
            return toDetail(tenantId, order);
        });
    }

    // ------------------------------------------------------------------
    // Subresources
    // ------------------------------------------------------------------

    public PageResult<SalesOrderLineDto> linePage(UUID tenantId, UUID id, int page, Integer size,
                                                  String sort, String direction) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        String safeSort = CrmSupport.sortField(sort, "line_no", LINE_SORT_FIELDS);
        String safeDirection = CrmSupport.direction(direction, "asc");
        return tx.run(tenantId, () -> {
            requireOrder(tenantId, id);
            List<CrmSalesOrderLine> rows = linesOf(tenantId, id);
            Comparator<CrmSalesOrderLine> cmp = switch (safeSort) {
                case "qty" -> Comparator.comparing(l -> CrmSupport.nz(l.qty));
                case "delivered_qty" -> Comparator.comparing(l -> CrmSupport.nz(l.deliveredQty));
                default -> Comparator.comparing(l -> l.lineNo == null ? 0 : l.lineNo);
            };
            if ("desc".equals(safeDirection)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(safePage * safeSize, rows.size());
            List<SalesOrderLineDto> items = rows.subList(from,
                Math.min(from + safeSize, rows.size())).stream().map(CrmSalesOrderService::toLineDto)
                .toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public PageResult<DeliveryProgressDto> deliveries(UUID tenantId, UUID id, int page,
                                                      Integer size) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        return tx.run(tenantId, () -> {
            requireOrder(tenantId, id);
            List<CrmFieldDiff> rows = fieldDiffs.find(
                    "tenantId = ?1 and entityType = 'SALES_ORDER' and entityId = ?2 "
                        + "and fieldName = 'delivery' and reason = 'DELIVERY_OUT' "
                        + "order by changedAt desc", tenantId, id).list();
            long total = rows.size();
            int from = Math.min(safePage * safeSize, rows.size());
            List<DeliveryProgressDto> items = rows.subList(from,
                Math.min(from + safeSize, rows.size())).stream()
                .map(this::toDeliveryDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    public PageResult<ReservationRefDto> reservations(UUID tenantId, UUID id, int page,
                                                      Integer size) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        return tx.run(tenantId, () -> {
            requireOrder(tenantId, id);
            List<ReservationRefDto> all = new ArrayList<>();
            for (CrmSalesOrderLine line : linesOf(tenantId, id)) {
                all.addAll(reservationRefs(line));
            }
            long total = all.size();
            int from = Math.min(safePage * safeSize, all.size());
            List<ReservationRefDto> items = all.subList(from, Math.min(from + safeSize, all.size()));
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(items, safePage, safeSize, total, totalPages);
        });
    }

    // ------------------------------------------------------------------
    // Workflow callbacks (credit override)
    // ------------------------------------------------------------------

    /** Applies an approved {@code crm.credit_override}: confirms with credit bypassed. */
    public void applyCreditOverrideApproved(UUID tenantId, UUID actorId, UUID orderId) {
        tx.run(tenantId, () -> {
            CrmSalesOrder order = orders.find("tenantId = ?1 and id = ?2", tenantId, orderId)
                .firstResult();
            if (order == null || order.status != SalesOrderStatus.PENDING_APPROVAL) {
                return null;
            }
            CrmCreditSnapshot snapshot = credit.lockForAccount(tenantId, actorId,
                order.accountId);
            if (snapshot == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_ACCOUNT_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ACCOUNT_ID, String.valueOf(order.accountId)));
            }
            credit.recompute(snapshot, actorId);
            BigDecimal required = CrmSupport.money(CrmSupport.nz(order.grandTotal));
            confirmWithStock(tenantId, actorId, order, snapshot, required, null, null, false);
            return null;
        });
    }

    /** Applies a rejected {@code crm.credit_override}: reverts the order state. */
    public void applyCreditOverrideRejected(UUID tenantId, UUID actorId, UUID orderId) {
        tx.run(tenantId, () -> {
            CrmSalesOrder order = orders.find("tenantId = ?1 and id = ?2", tenantId, orderId)
                .firstResult();
            if (order == null || order.status != SalesOrderStatus.PENDING_APPROVAL) {
                return null;
            }
            SalesOrderStatus oldStatus = order.status;
            if (order.confirmationMode == ConfirmationMode.BACKORDER) {
                order.status = SalesOrderStatus.CONFIRMED_BACKORDER;
            } else {
                order.status = SalesOrderStatus.DRAFT;
                order.confirmationMode = null;
                order.confirmedAt = null;
                order.confirmedBy = null;
            }
            order.updatedBy = actorId;
            order.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "status",
                oldStatus.name(), order.status.name(), "CREDIT_OVERRIDE_REJECTED");
            return null;
        });
    }

    // ------------------------------------------------------------------
    // Inventory outbox callbacks (delivery / reversal)
    // ------------------------------------------------------------------

    /**
     * Applies a posted {@code DELIVERY_OUT} voucher: FIFO allocation per SKU to
     * the order lines, delivered amount/status update, receivable ledger
     * {@code ORDER_DELIVERED} debit, pending-exposure release and delivery audit
     * row. Runs in the event handler's transaction.
     */
    public boolean handleDeliveryPosted(UUID tenantId, UUID orderId, UUID voucherId,
                                        String voucherNo, Instant postedAt,
                                        List<DeliveryLine> deliveryLines) {
        return Boolean.TRUE.equals(tx.run(tenantId, () -> {
            CrmSalesOrder order = orders.find("tenantId = ?1 and id = ?2", tenantId, orderId)
                .firstResult();
            if (order == null) {
                return false;
            }
            List<CrmSalesOrderLine> lineRows = linesOf(tenantId, order.id);
            lineRows.sort(Comparator.comparing(l -> l.lineNo == null ? 0 : l.lineNo));
            BigDecimal allocatedValue = BigDecimal.ZERO;
            BigDecimal allocatedQtyTotal = BigDecimal.ZERO;
            Instant now = Instant.now();
            Instant when = postedAt == null ? now : postedAt;
            for (DeliveryLine delivery : deliveryLines) {
                if (delivery == null || delivery.skuId() == null
                    || delivery.qty() == null || delivery.qty().signum() <= 0) {
                    continue;
                }
                BigDecimal remaining = delivery.qty();
                for (CrmSalesOrderLine line : lineRows) {
                    if (remaining.signum() <= 0) {
                        break;
                    }
                    if (!delivery.skuId().equals(line.skuId)) {
                        continue;
                    }
                    BigDecimal open = CrmSupport.nz(line.qty)
                        .subtract(CrmSupport.nz(line.deliveredQty))
                        .subtract(CrmSupport.nz(line.closedRemainingQty));
                    if (open.signum() <= 0) {
                        continue;
                    }
                    BigDecimal take = open.min(remaining);
                    line.deliveredQty = CrmSupport.qty(CrmSupport.nz(line.deliveredQty).add(take));
                    line.reservedQty = CrmSupport.qty(CrmSupport.nz(line.reservedQty)
                        .subtract(take).max(BigDecimal.ZERO));
                    BigDecimal qty = CrmSupport.nz(line.qty);
                    if (qty.signum() > 0 && line.lineTotal != null) {
                        allocatedValue = allocatedValue.add(line.lineTotal.multiply(take)
                            .divide(qty, 2, RoundingMode.HALF_UP));
                    }
                    line.updatedBy = CrmContextSupport.SYSTEM_ACTOR_ID;
                    line.updatedAt = now;
                    allocatedQtyTotal = allocatedQtyTotal.add(take);
                    remaining = remaining.subtract(take);
                }
            }
            if (allocatedQtyTotal.signum() <= 0) {
                return false;
            }
            SalesOrderStatus oldStatus = order.status;
            BigDecimal grand = CrmSupport.nz(order.grandTotal);
            BigDecimal newDelivered = CrmSupport.money(CrmSupport.nz(order.deliveredAmount)
                .add(allocatedValue));
            if (newDelivered.compareTo(grand) > 0) {
                newDelivered = CrmSupport.money(grand);
            }
            order.deliveredAmount = newDelivered;
            boolean fullyDelivered = !lineRows.isEmpty() && lineRows.stream()
                .allMatch(l -> CrmSupport.nz(l.deliveredQty)
                    .compareTo(CrmSupport.nz(l.qty)) >= 0);
            order.status = fullyDelivered ? SalesOrderStatus.DELIVERED
                : SalesOrderStatus.PARTIAL_DELIVERED;
            order.updatedBy = CrmContextSupport.SYSTEM_ACTOR_ID;
            order.updatedAt = now;
            BigDecimal ledgerAmount = CrmSupport.money(allocatedValue);
            if (ledgerAmount.signum() > 0) {
                String ledgerKey = "delivery-ledger:" + order.id + ":" + voucherId;
                boolean exists = ledger.find("tenantId = ?1 and idempotencyKey = ?2", tenantId,
                    ledgerKey).firstResult() != null;
                if (!exists) {
                    LocalDate entryDate = when.atZone(ZoneOffset.UTC).toLocalDate();
                    CrmReceivableLedger entry = new CrmReceivableLedger();
                    entry.id = UUID.randomUUID();
                    entry.tenantId = tenantId;
                    entry.accountId = order.accountId;
                    entry.orderId = order.id;
                    entry.entryType = ReceivableEntryType.ORDER_DELIVERED;
                    entry.entryDate = entryDate;
                    entry.dueDate = order.expectedDeliveryDate != null
                        ? order.expectedDeliveryDate : entryDate;
                    entry.debitAmount = ledgerAmount;
                    entry.creditAmount = CrmSupport.money(BigDecimal.ZERO);
                    entry.currencyCode = order.currencyCode;
                    entry.sourceType = "INVENTORY_VOUCHER";
                    entry.sourceId = voucherId;
                    entry.description = "Delivery " + (voucherNo == null ? "" : voucherNo);
                    entry.idempotencyKey = ledgerKey;
                    entry.createdBy = CrmContextSupport.SYSTEM_ACTOR_ID;
                    entry.createdAt = now;
                    ledger.persist(entry);
                }
                CrmCreditSnapshot snapshot = credit.lockForAccount(tenantId,
                    CrmContextSupport.SYSTEM_ACTOR_ID, order.accountId);
                if (snapshot != null) {
                    if (order.confirmationMode == ConfirmationMode.STOCK_RESERVED) {
                        snapshot.pendingExposure = CrmSupport.money(CrmSupport.nz(
                            snapshot.pendingExposure).subtract(ledgerAmount).max(BigDecimal.ZERO));
                    }
                    credit.recompute(snapshot, CrmContextSupport.SYSTEM_ACTOR_ID);
                }
            }
            audit.recordDiffIfChanged(tenantId, CrmContextSupport.SYSTEM_ACTOR_ID, "SALES_ORDER",
                order.id, "status", oldStatus == null ? null : oldStatus.name(),
                order.status.name(), "DELIVERY_OUT");
            Map<String, Object> delivery = new LinkedHashMap<>();
            delivery.put(CrmResponseKey.Json.VOUCHER_ID, voucherId.toString());
            delivery.put(CrmResponseKey.Json.VOUCHER_NO, voucherNo);
            delivery.put(CrmResponseKey.Json.POSTED_AT, when.toString());
            delivery.put(CrmResponseKey.Json.QUANTITY, allocatedQtyTotal);
            delivery.put(CrmResponseKey.Json.AMOUNT, ledgerAmount);
            audit.recordDiff(tenantId, CrmContextSupport.SYSTEM_ACTOR_ID, "SALES_ORDER", order.id,
                "delivery", null, delivery, "DELIVERY_OUT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
            payload.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
            payload.put(CrmResponseKey.Json.STATUS, order.status.name());
            payload.put(CrmResponseKey.Json.DELIVERED_AMOUNT, order.deliveredAmount);
            payload.put(CrmResponseKey.Json.VOUCHER_ID, voucherId.toString());
            payload.put(CrmResponseKey.Json.VOUCHER_NO, voucherNo);
            events.publish(tenantId, "crm.sales_order.delivery_updated", "sales_order",
                order.id.toString(), payload, "crm-so-delivery:" + order.id + ":" + voucherId);
            return true;
        }));
    }

    /**
     * Applies an {@code inventory.voucher.reversed} event for a delivery voucher:
     * appends {@code ADJUSTMENT} credit entries reversing the original
     * {@code ORDER_DELIVERED} debits and lowers {@code delivered_amount}. Line
     * quantities/status are left for manual reconciliation (documented limit).
     */
    public boolean handleDeliveryReversed(UUID tenantId, UUID orderId, UUID reversalVoucherId,
                                          UUID reversalOfId, Instant reversedAt) {
        return Boolean.TRUE.equals(tx.run(tenantId, () -> {
            CrmSalesOrder order = orders.find("tenantId = ?1 and id = ?2", tenantId, orderId)
                .firstResult();
            if (order == null || reversalOfId == null) {
                return false;
            }
            List<CrmReceivableLedger> originals = ledger.find(
                "tenantId = ?1 and orderId = ?2 and sourceType = 'INVENTORY_VOUCHER' "
                    + "and sourceId = ?3 and entryType = ?4", tenantId, orderId, reversalOfId,
                ReceivableEntryType.ORDER_DELIVERED).list();
            if (originals.isEmpty()) {
                return false;
            }
            Instant now = Instant.now();
            Instant when = reversedAt == null ? now : reversedAt;
            BigDecimal reversedTotal = BigDecimal.ZERO;
            for (CrmReceivableLedger original : originals) {
                String key = "delivery-reversal:" + reversalVoucherId + ":" + original.id;
                if (ledger.find("tenantId = ?1 and idempotencyKey = ?2", tenantId, key)
                        .firstResult() != null) {
                    continue;
                }
                CrmReceivableLedger entry = new CrmReceivableLedger();
                entry.id = UUID.randomUUID();
                entry.tenantId = tenantId;
                entry.accountId = original.accountId;
                entry.orderId = orderId;
                entry.entryType = ReceivableEntryType.ADJUSTMENT;
                entry.entryDate = when.atZone(ZoneOffset.UTC).toLocalDate();
                entry.dueDate = original.dueDate;
                entry.debitAmount = CrmSupport.money(BigDecimal.ZERO);
                entry.creditAmount = CrmSupport.money(CrmSupport.nz(original.debitAmount));
                entry.currencyCode = original.currencyCode;
                entry.sourceType = "INVENTORY_VOUCHER";
                entry.sourceId = reversalVoucherId;
                entry.description = "Reversal of delivery voucher";
                entry.reversesEntryId = original.id;
                entry.idempotencyKey = key;
                entry.createdBy = CrmContextSupport.SYSTEM_ACTOR_ID;
                entry.createdAt = now;
                ledger.persist(entry);
                reversedTotal = reversedTotal.add(CrmSupport.nz(original.debitAmount));
            }
            if (reversedTotal.signum() <= 0) {
                return false;
            }
            BigDecimal before = CrmSupport.nz(order.deliveredAmount);
            order.deliveredAmount = CrmSupport.money(before.subtract(reversedTotal)
                .max(BigDecimal.ZERO));
            order.updatedBy = CrmContextSupport.SYSTEM_ACTOR_ID;
            order.updatedAt = now;
            CrmCreditSnapshot snapshot = credit.lockForAccount(tenantId,
                CrmContextSupport.SYSTEM_ACTOR_ID, order.accountId);
            if (snapshot != null) {
                credit.recompute(snapshot, CrmContextSupport.SYSTEM_ACTOR_ID);
            }
            audit.recordDiff(tenantId, CrmContextSupport.SYSTEM_ACTOR_ID, "SALES_ORDER", order.id,
                "delivered_amount", before, order.deliveredAmount, "DELIVERY_REVERSED");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
            payload.put(CrmResponseKey.Json.VOUCHER_ID, reversalVoucherId.toString());
            payload.put(CrmResponseKey.Json.REVERSAL_OF_ID, reversalOfId.toString());
            events.publish(tenantId, "crm.sales_order.delivery_reversed", "sales_order",
                order.id.toString(), payload, "crm-so-delivery-reversed:" + reversalVoucherId);
            return true;
        }));
    }

    // ------------------------------------------------------------------
    // Internal confirm / reserve implementation
    // ------------------------------------------------------------------

    private SalesOrderConfirmResultDto requestCreditOverride(UUID tenantId, UUID actorId,
                                                             CrmSalesOrder order,
                                                             CrmCreditSnapshot snapshot,
                                                             BigDecimal required, String idem,
                                                             String note) {
        CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
            settingsService.findOrNull(tenantId));
        if (Boolean.FALSE.equals(settings.creditOverrideEnabled)) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.REMAINING_CREDIT, credit.remainingCredit(snapshot));
            params.put(CrmResponseKey.Json.REQUIRED_AMOUNT, required);
            throw CrmSupport.unprocessable(CrmErrorCode.CRM_CREDIT_LIMIT_EXCEEDED, params);
        }
        String definitionKey = workflows.resolveDefinitionKey(settings.workflowDefinitionMap,
            "CREDIT_OVERRIDE", CrmWorkflowSupport.CREDIT_OVERRIDE);
        String wfKey = "crm-wf:credit-override:" + order.id + ":"
            + (idem == null ? UUID.randomUUID() : idem);
        CrmWorkflowSupport.OpenResult opened = workflows.open(tenantId, actorId, definitionKey,
            "CREDIT_OVERRIDE", "SALES_ORDER", order.id, order.orderNo, wfKey,
            order.ownerEmployeeId);
        SalesOrderStatus oldStatus = order.status;
        order.status = SalesOrderStatus.PENDING_APPROVAL;
        order.updatedBy = actorId;
        order.updatedAt = Instant.now();
        audit.recordApproval(tenantId, "SALES_ORDER", order.id, opened.instanceId(), 1,
            ApprovalDecision.SUBMIT, actorId, ctx.primaryRole(), note, Instant.now());
        audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "status",
            oldStatus == null ? null : oldStatus.name(), SalesOrderStatus.PENDING_APPROVAL.name(),
            "CREDIT_OVERRIDE_REQUEST");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
        payload.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
        payload.put(CrmResponseKey.Json.STATUS, SalesOrderStatus.PENDING_APPROVAL.name());
        payload.put(CrmResponseKey.Json.REQUIRED_AMOUNT, required);
        events.publish(tenantId, "crm.sales_order.credit_override_requested", "sales_order",
            order.id.toString(), payload,
            "crm-so-credit-override:" + order.id + ":" + opened.instanceId());
        if (idem != null) {
            audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                    "crm-so-confirm", idem), "crm.sales_order.credit_override_requested", "crm",
                order.id.toString(), "PENDING_APPROVAL");
        }
        return new SalesOrderConfirmResultDto(order.id, order.orderNo, order.status.name(),
            order.confirmationMode == null ? null : order.confirmationMode.name(), List.of(),
            snapshot.pendingExposure, required, true, opened.instanceId());
    }

    private SalesOrderConfirmResultDto confirmWithStock(UUID tenantId, UUID actorId,
                                                        CrmSalesOrder order,
                                                        CrmCreditSnapshot snapshot,
                                                        BigDecimal required, String idem,
                                                        String processedPrefix,
                                                        boolean allowBackorder) {
        List<CrmSalesOrderLine> lineRows = linesOf(tenantId, order.id);
        lineRows.sort(Comparator.comparing(l -> l.lineNo == null ? 0 : l.lineNo));
        List<CrmSalesOrderLine> openLines = new ArrayList<>();
        List<UUID> skuIds = new ArrayList<>();
        for (CrmSalesOrderLine line : lineRows) {
            BigDecimal remaining = CrmSupport.nz(line.qty)
                .subtract(CrmSupport.nz(line.deliveredQty))
                .subtract(CrmSupport.nz(line.closedRemainingQty));
            if (remaining.signum() > 0) {
                openLines.add(line);
                if (line.skuId != null && !skuIds.contains(line.skuId)) {
                    skuIds.add(line.skuId);
                }
            }
        }
        if (openLines.isEmpty()) {
            throw orderStatusInvalid(order.status);
        }
        Map<UUID, List<CrmInventorySupport.WarehouseAvailability>> availability =
            inventory.availabilityBySku(tenantId, skuIds);
        List<ReserveLine> reserveLines = new ArrayList<>();
        Insufficient insufficient = null;
        for (CrmSalesOrderLine line : openLines) {
            BigDecimal requested = CrmSupport.nz(line.qty)
                .subtract(CrmSupport.nz(line.deliveredQty))
                .subtract(CrmSupport.nz(line.closedRemainingQty));
            List<CrmInventorySupport.WarehouseAvailability> warehouses = new ArrayList<>(
                availability.getOrDefault(line.skuId, List.of()));
            warehouses.sort(Comparator.comparing(
                w -> w.warehouseCode() == null ? "" : w.warehouseCode()));
            WarehouseChoice chosen = null;
            BigDecimal totalAvailable = BigDecimal.ZERO;
            List<Map<String, Object>> alternatives = new ArrayList<>();
            for (CrmInventorySupport.WarehouseAvailability w : warehouses) {
                totalAvailable = totalAvailable.add(CrmSupport.nz(w.availableQty()));
                Map<String, Object> alt = new LinkedHashMap<>();
                alt.put(CrmResponseKey.Json.WAREHOUSE_ID, w.warehouseId().toString());
                alt.put(CrmResponseKey.Json.WAREHOUSE_CODE, w.warehouseCode());
                alt.put(CrmResponseKey.Json.AVAILABLE, CrmSupport.nz(w.availableQty()));
                alternatives.add(alt);
                if (chosen == null && CrmSupport.nz(w.availableQty()).compareTo(requested) >= 0) {
                    chosen = new WarehouseChoice(w.warehouseId(), w.warehouseCode(),
                        CrmSupport.nz(w.availableQty()));
                }
            }
            if (chosen == null) {
                insufficient = new Insufficient(line.skuId, totalAvailable, requested, alternatives);
                break;
            }
            reserveLines.add(new ReserveLine(line.skuId, chosen.warehouseId(), requested,
                line.uomCode, null));
        }
        if (insufficient != null) {
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            if (allowBackorder && Boolean.TRUE.equals(settings.preorderBackorderEnabled)) {
                SalesOrderStatus oldStatus = order.status;
                order.status = SalesOrderStatus.CONFIRMED_BACKORDER;
                order.confirmationMode = ConfirmationMode.BACKORDER;
                order.confirmedAt = Instant.now();
                order.confirmedBy = actorId;
                order.updatedBy = actorId;
                order.updatedAt = Instant.now();
                audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "status",
                    oldStatus == null ? null : oldStatus.name(),
                    SalesOrderStatus.CONFIRMED_BACKORDER.name(), "CONFIRM_BACKORDER");
                audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "confirmation_mode",
                    null, ConfirmationMode.BACKORDER.name(), "CONFIRM_BACKORDER");
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
                payload.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
                payload.put(CrmResponseKey.Json.ACCOUNT_ID, String.valueOf(order.accountId));
                payload.put(CrmResponseKey.Json.STATUS, SalesOrderStatus.CONFIRMED_BACKORDER.name());
                payload.put(CrmResponseKey.Json.CONFIRMATION_MODE,
                    ConfirmationMode.BACKORDER.name());
                payload.put(CrmResponseKey.Json.GRAND_TOTAL, order.grandTotal);
                payload.put(CrmResponseKey.Json.CURRENCY_CODE, order.currencyCode);
                events.publish(tenantId, "crm.sales_order.confirmed", "sales_order",
                    order.id.toString(), payload,
                    "crm-sales-order-confirmed:" + order.id + ":backorder");
                if (idem != null && processedPrefix != null) {
                    audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                            processedPrefix, idem), "crm.sales_order.confirmed", "crm",
                        order.id.toString(), "CONFIRMED_BACKORDER");
                }
                return new SalesOrderConfirmResultDto(order.id, order.orderNo, order.status.name(),
                    order.confirmationMode.name(), List.of(), snapshot.pendingExposure, required,
                    false, null);
            }
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.SKU_ID, insufficient.skuId() == null ? ""
                : insufficient.skuId().toString());
            params.put(CrmResponseKey.Json.WAREHOUSE_ID, "");
            params.put(CrmResponseKey.Json.AVAILABLE, insufficient.available());
            params.put(CrmResponseKey.Json.REQUESTED, insufficient.requested());
            params.put("alternatives", insufficient.alternatives());
            throw CrmSupport.unprocessable(CrmErrorCode.CRM_ORDER_INSUFFICIENT_STOCK, params);
        }
        ReservationResult result;
        try {
            result = reservationApi.get().reserve(new ReserveRequest("SALES_ORDER", order.id,
                order.orderNo, "so-reserve:" + order.id, null, reserveLines));
        } catch (ApiException e) {
            throw mapInventoryError(e);
        }
        List<ReservationLineDto> reservationDtos = new ArrayList<>();
        if (result != null && result.lines() != null) {
            for (int i = 0; i < openLines.size() && i < result.lines().size(); i++) {
                CrmSalesOrderLine line = openLines.get(i);
                InventoryReservationApi.ReservedLine reserved = result.lines().get(i);
                ArrayNode refs = objectMapper.createArrayNode();
                ObjectNode ref = objectMapper.createObjectNode();
                ref.put(CrmResponseKey.Json.RESERVATION_ID, reserved.reservationId().toString());
                ref.put(CrmResponseKey.Json.SKU_ID, reserved.skuId().toString());
                ref.put(CrmResponseKey.Json.WAREHOUSE_ID, reserved.warehouseId().toString());
                ref.put(CrmResponseKey.Json.QTY, reserved.qty());
                ref.put(CrmResponseKey.Json.UOM_CODE, reserved.uomCode());
                ref.put(CrmResponseKey.Json.STATUS, reserved.status());
                refs.add(ref);
                line.reservedQty = CrmSupport.qty(reserved.qty());
                line.stockReservationIds = refs;
                line.updatedBy = actorId;
                line.updatedAt = Instant.now();
                reservationDtos.add(new ReservationLineDto(reserved.reservationId(),
                    reserved.skuId(), reserved.warehouseId(), reserved.qty(), reserved.uomCode(),
                    reserved.status()));
            }
        }
        snapshot.pendingExposure = CrmSupport.money(CrmSupport.nz(snapshot.pendingExposure)
            .add(required));
        credit.recompute(snapshot, actorId);
        SalesOrderStatus oldStatus = order.status;
        ConfirmationMode oldMode = order.confirmationMode;
        order.status = SalesOrderStatus.CONFIRMED;
        order.confirmationMode = ConfirmationMode.STOCK_RESERVED;
        order.confirmedAt = Instant.now();
        order.confirmedBy = actorId;
        order.updatedBy = actorId;
        order.updatedAt = Instant.now();
        audit.recordDiff(tenantId, actorId, "SALES_ORDER", order.id, "status",
            oldStatus == null ? null : oldStatus.name(), SalesOrderStatus.CONFIRMED.name(),
            "CONFIRM");
        audit.recordDiffIfChanged(tenantId, actorId, "SALES_ORDER", order.id, "confirmation_mode",
            oldMode == null ? null : oldMode.name(), ConfirmationMode.STOCK_RESERVED.name(),
            "CONFIRM");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
        payload.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
        payload.put(CrmResponseKey.Json.ACCOUNT_ID, String.valueOf(order.accountId));
        payload.put(CrmResponseKey.Json.STATUS, SalesOrderStatus.CONFIRMED.name());
        payload.put(CrmResponseKey.Json.CONFIRMATION_MODE, ConfirmationMode.STOCK_RESERVED.name());
        payload.put(CrmResponseKey.Json.GRAND_TOTAL, order.grandTotal);
        payload.put(CrmResponseKey.Json.CURRENCY_CODE, order.currencyCode);
        events.publish(tenantId, "crm.sales_order.confirmed", "sales_order", order.id.toString(),
            payload, "crm-sales-order-confirmed:" + order.id + ":stock");
        if (idem != null && processedPrefix != null) {
            audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(processedPrefix,
                idem), "crm.sales_order.confirmed", "crm", order.id.toString(), "CONFIRMED");
        }
        return new SalesOrderConfirmResultDto(order.id, order.orderNo, order.status.name(),
            order.confirmationMode.name(), reservationDtos, snapshot.pendingExposure, required,
            false, null);
    }

    private static ApiException mapInventoryError(ApiException e) {
        if ("ERR_INSUFFICIENT_AVAILABLE_STOCK".equals(e.getCode())) {
            Map<String, Object> params = new LinkedHashMap<>();
            if (e.getParams() != null) {
                params.putAll(e.getParams());
            }
            return new ApiException(422, CrmErrorCode.CRM_ORDER_INSUFFICIENT_STOCK,
                "Insufficient available stock for the order", params);
        }
        if ("INV_IDEMPOTENCY_CONFLICT".equals(e.getCode())) {
            return CrmSupport.conflict(CrmErrorCode.CRM_IDEMPOTENCY_CONFLICT, Map.of());
        }
        return e;
    }

    private SalesOrderConfirmResultDto currentConfirmResult(UUID tenantId, CrmSalesOrder order) {
        List<ReservationLineDto> reservationDtos = new ArrayList<>();
        for (CrmSalesOrderLine line : linesOf(tenantId, order.id)) {
            for (ReservationRefDto ref : reservationRefs(line)) {
                reservationDtos.add(new ReservationLineDto(ref.reservationId(), ref.skuId(),
                    ref.warehouseId(), ref.qty(), ref.uomCode(), ref.status()));
            }
        }
        CrmCreditSnapshot snapshot = credit.findOrNull(tenantId, order.accountId);
        UUID workflowInstanceId = null;
        boolean overrideNeeded = false;
        if (order.status == SalesOrderStatus.PENDING_APPROVAL) {
            overrideNeeded = true;
            CrmWorkflowLink link = workflows.findOpenLink(tenantId, "SALES_ORDER", order.id);
            workflowInstanceId = link == null ? null : link.workflowInstanceId;
        }
        return new SalesOrderConfirmResultDto(order.id, order.orderNo,
            order.status == null ? null : order.status.name(),
            order.confirmationMode == null ? null : order.confirmationMode.name(),
            reservationDtos, snapshot == null ? null : snapshot.pendingExposure,
            CrmSupport.money(CrmSupport.nz(order.grandTotal)), overrideNeeded, workflowInstanceId);
    }

    private void releaseReservations(UUID tenantId, CrmSalesOrder order, String idempotencyKey) {
        if (reservationApi == null || reservationApi.isUnsatisfied()) {
            throw new ApiException(503, CrmErrorCode.CRM_INVENTORY_UNAVAILABLE,
                "Inventory reservation is unavailable", Map.of(CrmResponseKey.Json.MODULE,
                    "inventory"));
        }
        try {
            reservationApi.get().release(new ReleaseRequest(null, "SALES_ORDER", order.id,
                idempotencyKey));
        } catch (ApiException e) {
            if ("INV_RESERVATION_NOT_FOUND".equals(e.getCode())
                || "INV_RESERVATION_ALREADY_CONSUMED".equals(e.getCode())) {
                return;
            }
            throw e;
        }
    }

    private void reducePendingExposure(UUID tenantId, UUID actorId, CrmSalesOrder order,
                                       BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return;
        }
        CrmCreditSnapshot snapshot = credit.lockForAccount(tenantId, actorId, order.accountId);
        if (snapshot == null) {
            return;
        }
        snapshot.pendingExposure = CrmSupport.money(CrmSupport.nz(snapshot.pendingExposure)
            .subtract(amount).max(BigDecimal.ZERO));
        credit.recompute(snapshot, actorId);
    }

    // ------------------------------------------------------------------
    // Mapping / helpers
    // ------------------------------------------------------------------

    public CrmSalesOrder requireOrder(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_SALES_ORDER_NOT_FOUND, Map.of());
        }
        CrmSalesOrder order = orders.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (order == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_SALES_ORDER_NOT_FOUND,
                Map.of(CrmResponseKey.Json.SALES_ORDER_ID, id.toString()));
        }
        dataScope.requireInScope(dataScope.inScope(order.ownerEmployeeId, order.branchId,
                order.teamId, order.createdBy), CrmErrorCode.CRM_SALES_ORDER_NOT_FOUND,
            CrmResponseKey.Json.SALES_ORDER_ID, id);
        return order;
    }

    public List<CrmSalesOrderLine> linesOf(UUID tenantId, UUID orderId) {
        List<CrmSalesOrderLine> rows = new ArrayList<>(lines.find(
            "tenantId = ?1 and orderId = ?2 order by lineNo asc", tenantId, orderId).list());
        rows.sort(Comparator.comparing(l -> l.lineNo == null ? 0 : l.lineNo));
        return rows;
    }

    public SalesOrderDetailDto toDetail(UUID tenantId, CrmSalesOrder order) {
        List<SalesOrderLineDto> lineDtos = linesOf(tenantId, order.id).stream()
            .map(CrmSalesOrderService::toLineDto).toList();
        UUID approvalTaskId = order.status == SalesOrderStatus.PENDING_APPROVAL
            ? workflows.pendingTaskId(tenantId, "SALES_ORDER", order.id) : null;
        return new SalesOrderDetailDto(order.id, order.orderNo, order.accountId,
            accountDisplay(tenantId, order.accountId), order.opportunityId, order.quotationId,
            order.quotationVersionId, order.contractId, order.priceListId,
            order.status == null ? null : order.status.name(),
            order.confirmationMode == null ? null : order.confirmationMode.name(),
            order.currencyCode, order.subtotal, order.discountTotal, order.taxTotal,
            order.grandTotal, order.deliveredAmount, order.ownerEmployeeId,
            ctx.employeeDisplay(order.ownerEmployeeId), order.branchId, order.teamId,
            order.sourceType == null ? null : order.sourceType.name(), order.sourceRefId,
            order.expectedDeliveryDate, order.confirmedAt, order.confirmedBy, order.cancelledAt,
            order.cancelledBy, order.customFieldsData, order.formVersion, order.archivedAt,
            order.createdAt, order.updatedAt, lineDtos, approvalTaskId);
    }

    public SalesOrderListItemDto toListItem(UUID tenantId, CrmSalesOrder order) {
        return new SalesOrderListItemDto(order.id, order.orderNo, order.accountId,
            accountDisplay(tenantId, order.accountId), order.quotationId, order.contractId,
            order.status == null ? null : order.status.name(),
            order.confirmationMode == null ? null : order.confirmationMode.name(),
            order.currencyCode, order.grandTotal, order.deliveredAmount,
            order.expectedDeliveryDate, order.ownerEmployeeId,
            ctx.employeeDisplay(order.ownerEmployeeId), order.branchId, order.createdAt,
            order.updatedAt);
    }

    private static SalesOrderLineDto toLineDto(CrmSalesOrderLine l) {
        return new SalesOrderLineDto(l.id, l.lineNo, l.skuId, l.skuCode, l.description, l.uomCode,
            l.qty, l.deliveredQty, l.closedRemainingQty, l.reservedQty, l.unitPrice, l.discountPct,
            l.discountAmount, l.taxRate, l.lineSubtotal, l.lineTotal, l.customFieldsData,
            l.formVersion);
    }

    private DeliveryProgressDto toDeliveryDto(CrmFieldDiff diff) {
        JsonNode value = diff.newValue;
        UUID voucherId = parseUuidNode(value, CrmResponseKey.Json.VOUCHER_ID);
        String voucherNo = value == null || value.isNull() ? null
            : text(value, CrmResponseKey.Json.VOUCHER_NO);
        Instant postedAt = null;
        String rawPosted = value == null || value.isNull() ? null
            : text(value, CrmResponseKey.Json.POSTED_AT);
        if (rawPosted != null) {
            try {
                postedAt = Instant.parse(rawPosted);
            } catch (RuntimeException ignored) {
                postedAt = diff.changedAt;
            }
        } else {
            postedAt = diff.changedAt;
        }
        BigDecimal quantity = value == null || value.isNull() ? null
            : value.path(CrmResponseKey.Json.QUANTITY).isMissingNode() ? null
                : value.path(CrmResponseKey.Json.QUANTITY).decimalValue();
        return new DeliveryProgressDto(voucherId, voucherNo, postedAt, quantity, "POSTED");
    }

    private List<ReservationRefDto> reservationRefs(CrmSalesOrderLine line) {
        List<ReservationRefDto> out = new ArrayList<>();
        JsonNode refs = line.stockReservationIds;
        if (refs == null || !refs.isArray()) {
            return out;
        }
        for (JsonNode ref : refs) {
            if (ref == null || !ref.isObject()) {
                continue;
            }
            UUID reservationId = parseUuidNode(ref, CrmResponseKey.Json.RESERVATION_ID);
            if (reservationId == null) {
                continue;
            }
            out.add(new ReservationRefDto(reservationId,
                parseUuidNode(ref, CrmResponseKey.Json.SKU_ID),
                parseUuidNode(ref, CrmResponseKey.Json.WAREHOUSE_ID),
                ref.has(CrmResponseKey.Json.QTY)
                    ? ref.get(CrmResponseKey.Json.QTY).decimalValue() : null,
                text(ref, CrmResponseKey.Json.UOM_CODE), text(ref, CrmResponseKey.Json.STATUS)));
        }
        return out;
    }

    private JsonNode markReservationsReleased(JsonNode refs) {
        if (refs == null || !refs.isArray()) {
            return refs;
        }
        ArrayNode out = objectMapper.createArrayNode();
        for (JsonNode ref : refs) {
            if (ref instanceof ObjectNode obj) {
                ObjectNode copy = obj.deepCopy();
                copy.put(CrmResponseKey.Json.STATUS, "RELEASED");
                out.add(copy);
            }
        }
        return out;
    }

    private static UUID parseUuidNode(JsonNode node, String key) {
        if (node == null || node.isNull()) {
            return null;
        }
        JsonNode value = node.get(key);
        if (value == null || value.isNull()) {
            return null;
        }
        try {
            return UUID.fromString(value.asText());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String text(JsonNode node, String key) {
        JsonNode value = node == null ? null : node.get(key);
        return value == null || value.isNull() ? null : value.asText();
    }

    private List<SalesOrderLineInput> linesFromQuotation(UUID tenantId, CrmQuotation quotation) {
        if (quotation.currentVersionId == null) {
            return List.of();
        }
        List<SalesOrderLineInput> out = new ArrayList<>();
        for (CrmQuotationLine line : quotationLines.find(
                "tenantId = ?1 and quotationVersionId = ?2 order by lineNo asc", tenantId,
                quotation.currentVersionId).list()) {
            out.add(new SalesOrderLineInput(line.skuId, line.skuCode, line.description,
                line.uomCode, line.qty, line.unitPrice, line.discountPct, line.taxRate,
                line.customFieldsData, line.formVersion));
        }
        return out;
    }

    private List<CrmSalesOrderLine> buildLines(UUID tenantId, CrmAccount account, UUID priceListId,
                                               List<SalesOrderLineInput> inputs) {
        List<CrmSalesOrderLine> built = new ArrayList<>();
        int lineNo = 0;
        for (SalesOrderLineInput input : inputs) {
            lineNo++;
            if (input == null) {
                throw CrmSupport.validation("lines", "VALIDATION_REQUIRED",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo));
            }
            if (input.skuId() == null) {
                throw CrmSupport.validation("lines.sku_id", "VALIDATION_REQUIRED",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo));
            }
            if (input.qty() == null || input.qty().signum() <= 0) {
                throw CrmSupport.validation("lines.qty", "VALIDATION_MIN_VALUE",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo, "min", 0));
            }
            BigDecimal qty = CrmSupport.qty(input.qty());
            CrmPriceResolver.ResolvedPrice resolved = priceResolver.resolve(tenantId, account,
                priceListId, input.skuId(), input.uomCode(), qty, LocalDate.now());
            BigDecimal unitPrice;
            if (input.unitPrice() != null) {
                if (input.unitPrice().signum() < 0) {
                    throw CrmSupport.validation("lines.unit_price", "VALIDATION_MIN_VALUE",
                        Map.of(CrmResponseKey.Json.LINE_NO, lineNo, "min", 0));
                }
                unitPrice = input.unitPrice().setScale(4, RoundingMode.HALF_UP);
            } else if (resolved.found()) {
                unitPrice = resolved.unitPrice().setScale(4, RoundingMode.HALF_UP);
            } else {
                throw CrmSupport.validation("lines.unit_price", "VALIDATION_REQUIRED",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo));
            }
            BigDecimal discountPct;
            if (input.discountPct() != null) {
                discountPct = CrmSupport.rate(input.discountPct());
            } else if (resolved.found() && resolved.discountPct() != null) {
                discountPct = CrmSupport.rate(resolved.discountPct());
            } else {
                discountPct = CrmSupport.rate(BigDecimal.ZERO);
            }
            if (discountPct.signum() < 0 || discountPct.compareTo(new BigDecimal("100")) > 0) {
                throw CrmSupport.validation("lines.discount_pct", "VALIDATION_MAX_VALUE",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo, "min", 0, "max", 100));
            }
            BigDecimal taxRate = input.taxRate() == null ? CrmSupport.rate(BigDecimal.ZERO)
                : CrmSupport.rate(input.taxRate());
            if (taxRate.signum() < 0 || taxRate.compareTo(new BigDecimal("100")) > 0) {
                throw CrmSupport.validation("lines.tax_rate", "VALIDATION_MAX_VALUE",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo, "min", 0, "max", 100));
            }
            if (input.customFieldsData() != null && !input.customFieldsData().isNull()
                && !input.customFieldsData().isObject()) {
                throw CrmSupport.validation("lines.custom_fields_data", "VALIDATION_INVALID",
                    Map.of(CrmResponseKey.Json.LINE_NO, lineNo));
            }
            BigDecimal lineSubtotal = qty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
            BigDecimal discountAmount = lineSubtotal.multiply(discountPct)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            BigDecimal taxable = lineSubtotal.subtract(discountAmount);
            BigDecimal lineTotal = taxable.add(taxable.multiply(taxRate)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP));
            CrmSalesOrderLine line = new CrmSalesOrderLine();
            line.lineNo = lineNo;
            line.skuId = input.skuId();
            line.skuCode = CrmSupport.maxLength(CrmSupport.trimToNull(input.skuCode()), 64,
                "lines.sku_code");
            line.description = CrmSupport.maxLength(CrmSupport.trimToNull(input.description()), 500,
                "lines.description");
            line.uomCode = CrmPriceResolver.normalizeUom(input.uomCode());
            line.qty = qty;
            line.deliveredQty = CrmSupport.qty(BigDecimal.ZERO);
            line.closedRemainingQty = CrmSupport.qty(BigDecimal.ZERO);
            line.reservedQty = CrmSupport.qty(BigDecimal.ZERO);
            line.unitPrice = unitPrice;
            line.discountPct = discountPct;
            line.discountAmount = discountAmount;
            line.taxRate = taxRate;
            line.lineSubtotal = lineSubtotal;
            line.lineTotal = lineTotal;
            line.customFieldsData = input.customFieldsData() == null
                || input.customFieldsData().isNull() ? null : input.customFieldsData();
            line.formVersion = CrmSupport.trimToNull(input.formVersion());
            built.add(line);
        }
        return built;
    }

    private static Totals totals(List<CrmSalesOrderLine> built) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discountTotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;
        BigDecimal grandTotal = BigDecimal.ZERO;
        for (CrmSalesOrderLine line : built) {
            subtotal = subtotal.add(CrmSupport.nz(line.lineSubtotal));
            discountTotal = discountTotal.add(CrmSupport.nz(line.discountAmount));
            BigDecimal taxable = CrmSupport.nz(line.lineSubtotal)
                .subtract(CrmSupport.nz(line.discountAmount));
            taxTotal = taxTotal.add(CrmSupport.nz(line.lineTotal).subtract(taxable));
            grandTotal = grandTotal.add(CrmSupport.nz(line.lineTotal));
        }
        return new Totals(CrmSupport.money(subtotal), CrmSupport.money(discountTotal),
            CrmSupport.money(taxTotal), CrmSupport.money(grandTotal));
    }

    private void persistLines(UUID tenantId, UUID actorId, UUID orderId,
                              List<CrmSalesOrderLine> built, Instant now) {
        for (CrmSalesOrderLine line : built) {
            line.id = UUID.randomUUID();
            line.tenantId = tenantId;
            line.orderId = orderId;
            line.createdBy = actorId;
            line.createdAt = now;
            line.updatedBy = actorId;
            line.updatedAt = now;
            lines.persist(line);
        }
    }

    private static QuotationSourceType resolveSourceType(String raw, CrmQuotation quotation,
                                                         CrmOpportunity opportunity) {
        if (raw != null && !raw.isBlank()) {
            String normalized = raw.trim().toUpperCase(Locale.ROOT);
            if ("QUOTATION".equals(normalized)) {
                return quotation != null && quotation.opportunityId != null
                    ? QuotationSourceType.OPPORTUNITY : QuotationSourceType.CUSTOMER;
            }
            if ("LEAD".equals(normalized)) {
                return QuotationSourceType.CUSTOMER;
            }
            return CrmSupport.requireEnum(QuotationSourceType.class,
                CrmSupport.parseEnum(QuotationSourceType.class, normalized, "source_type", null),
                "source_type");
        }
        if (opportunity != null || (quotation != null && quotation.opportunityId != null)) {
            return QuotationSourceType.OPPORTUNITY;
        }
        return QuotationSourceType.CUSTOMER;
    }

    private void recordDirectSales(UUID tenantId, UUID actorId, CrmAccount account,
                                   CrmSalesOrder order, UUID owner, UUID branchId, Instant now) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
        metadata.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
        CrmActivity activity = new CrmActivity();
        activity.id = UUID.randomUUID();
        activity.tenantId = tenantId;
        activity.entityType = CrmEntityType.ACCOUNT;
        activity.entityId = account.id;
        activity.activityType = ActivityType.DIRECT_SALES;
        activity.subject = "DIRECT_SALES";
        activity.happenedAt = now;
        activity.ownerEmployeeId = owner;
        activity.branchId = branchId;
        activity.metadata = audit.toNode(metadata);
        activity.createdBy = actorId;
        activity.createdAt = now;
        activities.persist(activity);
        Map<String, Object> direct = new LinkedHashMap<>();
        direct.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
        direct.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
        direct.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
        audit.recordDiff(tenantId, actorId, "ACCOUNT", account.id, "direct_sales", null, direct,
            "DIRECT_SALES_Q1");
    }

    private CrmProcessedEvent processedEvent(UUID tenantId, String prefix, String key) {
        UUID eventId = CrmLeadService.idempotencyEventId(prefix, key);
        return processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId, eventId)
            .firstResult();
    }

    private CrmSalesOrder findIdempotentOrder(UUID tenantId, String prefix, String key) {
        CrmProcessedEvent event = processedEvent(tenantId, prefix, key);
        if (event == null || event.aggregateId == null) {
            return null;
        }
        try {
            return orders.find("tenantId = ?1 and id = ?2", tenantId,
                UUID.fromString(event.aggregateId)).firstResult();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String nextOrderNo(UUID tenantId) {
        long n = orders.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String no = String.format("SO-%05d", n);
            if (orders.count("tenantId = ?1 and orderNo = ?2", tenantId, no) == 0) {
                return no;
            }
        }
    }

    private static ApiException orderStatusInvalid(SalesOrderStatus status) {
        return CrmSupport.conflict(CrmErrorCode.CRM_ORDER_STATUS_INVALID,
            Map.of(CrmResponseKey.Json.CURRENT_STATUS, status == null ? "" : status.name()));
    }

    private String accountDisplay(UUID tenantId, UUID accountId) {
        if (accountId == null) {
            return null;
        }
        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId)
            .firstResult();
        if (account == null) {
            return null;
        }
        return account.accountCode == null ? account.name
            : account.name + " (" + account.accountCode + ")";
    }

    private boolean matchesQuery(UUID tenantId, CrmSalesOrder order, String q) {
        if (order.orderNo != null && order.orderNo.toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        CrmAccount account = order.accountId == null ? null
            : accounts.find("tenantId = ?1 and id = ?2", tenantId, order.accountId).firstResult();
        return account != null && account.name != null
            && account.name.toLowerCase(Locale.ROOT).contains(q);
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

    private void validateBranch(UUID branchId) {
        if (ctx.findBranch(branchId).isEmpty()) {
            throw CrmSupport.validation("branch_id", "CRM_BRANCH_NOT_FOUND",
                Map.of("branch_id", branchId.toString()));
        }
    }

    private void requireActiveEmployee(UUID employeeId, String field) {
        var employee = ctx.findEmployee(employeeId);
        if (employee.isEmpty() || !"ACTIVE".equalsIgnoreCase(employee.get().status())
            || employee.get().exitDate() != null) {
            throw CrmSupport.validation(field, "CRM_EMPLOYEE_NOT_FOUND",
                Map.of("employee_id", employeeId.toString()));
        }
    }

    private static Map<String, Object> orderSummary(CrmSalesOrder o) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.ORDER_NO, o.orderNo);
        map.put(CrmResponseKey.Json.STATUS, o.status == null ? null : o.status.name());
        map.put(CrmResponseKey.Json.GRAND_TOTAL, o.grandTotal);
        return map;
    }
}
