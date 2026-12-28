package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.ActivityDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.AcceptQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ApprovalActionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.CreateQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.CreateRevisionRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ConvertQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationLineDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationLineInput;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationVersionDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.QuotationVersionSummaryDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.ReplaceQuotationLinesRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.SubmitQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.UpdateQuotationRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmSalesOrderDtos.SalesOrderDetailDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmActivity;
import com.vn9melody.openerp.plugins.crm.entity.CrmContact;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmProcessedEvent;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotation;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotationLine;
import com.vn9melody.openerp.plugins.crm.entity.CrmQuotationVersion;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.entity.CrmWorkflowLink;
import com.vn9melody.openerp.plugins.crm.enums.ActivityType;
import com.vn9melody.openerp.plugins.crm.enums.ApprovalDecision;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.enums.LineageRelation;
import com.vn9melody.openerp.plugins.crm.enums.QuotationSourceType;
import com.vn9melody.openerp.plugins.crm.enums.QuotationStatus;
import com.vn9melody.openerp.plugins.crm.enums.WorkflowLinkStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmActivityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPriceListRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmQuotationVersionRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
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
import java.util.Objects;
import java.util.UUID;

/**
 * Group F — Quotations with price-list resolution, server-side totals,
 * immutable versions and discount approval through the workflow contract
 * (DES-API §5.6; AC-07, AC-08, AC-29, AC-30, AC-31).
 */
@ApplicationScoped
public class CrmQuotationService {

    private static final List<String> SORT_FIELDS = List.of("created_at", "quotation_no",
        "grand_total", "valid_until");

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
    @Inject CrmSalesOrderService salesOrderService;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationRepository quotations;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationVersionRepository versions;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmQuotationLineRepository lines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmOpportunityRepository opportunities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContactRepository contacts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPriceListRepository priceLists;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmActivityRepository activities;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmProcessedEventRepository processedEvents;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmSalesOrderRepository salesOrders;

    public record QuotationFilter(String status, UUID accountId, UUID opportunityId,
                                  UUID ownerEmployeeId, UUID branchId, LocalDate validUntilFrom,
                                  LocalDate validUntilTo, LocalDate createdFrom, LocalDate createdTo,
                                  String q, int page, Integer size, String sort, String direction) {}

    private record Totals(BigDecimal subtotal, BigDecimal discountTotal, BigDecimal taxTotal,
                          BigDecimal grandTotal) {}

    // ------------------------------------------------------------------
    // List / get
    // ------------------------------------------------------------------

    public PageResult<QuotationListItemDto> list(UUID tenantId, QuotationFilter filter) {
        QuotationFilter f = filter == null ? new QuotationFilter(null, null, null, null, null,
            null, null, null, null, null, 0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "created_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "desc");
        QuotationStatus status = CrmSupport.parseEnum(QuotationStatus.class, f.status(), "status",
            null);
        CrmSupport.validateDateRange(f.validUntilFrom(), f.validUntilTo(), "valid_until");
        CrmSupport.validateDateRange(f.createdFrom(), f.createdTo(), "created_at");
        return tx.run(tenantId, () -> {
            String q = f.q() == null || f.q().isBlank() ? null : f.q().trim().toLowerCase(Locale.ROOT);
            List<CrmQuotation> rows = new ArrayList<>();
            for (CrmQuotation quote : quotations.find(
                    "tenantId = ?1 and archivedAt is null", tenantId).list()) {
                if (!dataScope.inScope(quote.ownerEmployeeId, quote.branchId, quote.teamId,
                    quote.createdBy)) continue;
                if (status != null && quote.status != status) continue;
                if (f.accountId() != null && !f.accountId().equals(quote.accountId)) continue;
                if (f.opportunityId() != null && !f.opportunityId().equals(quote.opportunityId))
                    continue;
                if (f.ownerEmployeeId() != null
                    && !f.ownerEmployeeId().equals(quote.ownerEmployeeId)) continue;
                if (f.branchId() != null && !f.branchId().equals(quote.branchId)) continue;
                if (f.validUntilFrom() != null && (quote.validUntil == null
                    || quote.validUntil.isBefore(f.validUntilFrom()))) continue;
                if (f.validUntilTo() != null && (quote.validUntil == null
                    || quote.validUntil.isAfter(f.validUntilTo()))) continue;
                if (!inDateRange(quote.createdAt, f.createdFrom(), f.createdTo())) continue;
                if (q != null && !matchesQuery(tenantId, quote, q)) continue;
                rows.add(quote);
            }
            Comparator<CrmQuotation> cmp = switch (sort) {
                case "quotation_no" -> Comparator.comparing(x -> x.quotationNo,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "grand_total" -> Comparator.comparing(x -> x.grandTotal,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "valid_until" -> Comparator.comparing(x -> x.validUntil,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(x -> x.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<QuotationListItemDto> items = rows.subList(from, Math.min(from + size, rows.size()))
                .stream().map(x -> toListItem(tenantId, x)).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public QuotationDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toDetail(tenantId, requireQuotation(tenantId, id)));
    }

    // ------------------------------------------------------------------
    // Create / update / archive
    // ------------------------------------------------------------------

    public QuotationDetailDto create(UUID tenantId, UUID actorId, CreateQuotationRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null) {
                CrmQuotation replay = findIdempotentQuotation(tenantId, "crm-quotation-create",
                    idem);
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
                if (!dataScope.inScope(opportunity.ownerEmployeeId, opportunity.branchId,
                    opportunity.teamId, opportunity.createdBy)) {
                    throw CrmSupport.validation("opportunity_id", "VALIDATION_INVALID", Map.of());
                }
            }
            if (req.contactId() != null) {
                CrmContact contact = contacts.find(
                    "tenantId = ?1 and id = ?2 and accountId = ?3", tenantId, req.contactId(),
                    account.id).firstResult();
                if (contact == null) {
                    throw CrmSupport.validation("contact_id", "VALIDATION_INVALID", Map.of());
                }
            }
            UUID priceListId = req.priceListId();
            if (priceListId != null && priceLists.count("tenantId = ?1 and id = ?2", tenantId,
                priceListId) == 0) {
                throw CrmSupport.validation("price_list_id", "VALIDATION_NOT_FOUND", Map.of());
            }
            if (req.lines() == null || req.lines().isEmpty()) {
                throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()
                && !req.customFieldsData().isObject()) {
                throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
            }
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String currency = req.currencyCode() == null || req.currencyCode().isBlank()
                ? (account.currencyCode != null ? account.currencyCode
                    : (settings.currencyCode == null ? "VND" : settings.currencyCode))
                : req.currencyCode().trim().toUpperCase(Locale.ROOT);
            UUID owner = req.ownerEmployeeId() != null ? req.ownerEmployeeId()
                : (account.ownerEmployeeId != null ? account.ownerEmployeeId
                    : dataScope.callerEmployeeId());
            if (req.ownerEmployeeId() != null) {
                requireActiveEmployee(req.ownerEmployeeId(), "owner_employee_id");
                dataScope.requireEmployeeInScope(req.ownerEmployeeId());
            }
            UUID branchId = req.branchId() != null ? req.branchId() : account.branchId;
            if (req.branchId() != null) {
                validateBranch(req.branchId());
            }
            UUID teamId = req.teamId() != null ? req.teamId() : account.teamId;
            QuotationSourceType sourceType;
            if (req.sourceType() != null && !req.sourceType().isBlank()) {
                sourceType = CrmSupport.requireEnum(QuotationSourceType.class,
                    CrmSupport.parseEnum(QuotationSourceType.class, req.sourceType(), "source_type",
                        null), "source_type");
            } else {
                sourceType = opportunity != null ? QuotationSourceType.OPPORTUNITY
                    : QuotationSourceType.CUSTOMER;
            }
            UUID sourceRefId = req.sourceRefId() != null ? req.sourceRefId()
                : (opportunity != null ? opportunity.id : account.id);

            List<CrmQuotationLine> builtLines = buildLines(tenantId, account, priceListId, req.lines());
            Totals totals = totals(builtLines);
            Instant now = Instant.now();
            CrmQuotation quotation = new CrmQuotation();
            quotation.id = UUID.randomUUID();
            quotation.tenantId = tenantId;
            quotation.quotationNo = nextQuotationNo(tenantId);
            quotation.accountId = account.id;
            quotation.opportunityId = opportunity == null ? null : opportunity.id;
            quotation.contactId = req.contactId();
            quotation.priceListId = priceListId;
            quotation.currencyCode = currency;
            quotation.status = QuotationStatus.DRAFT;
            quotation.validUntil = req.validUntil();
            quotation.subtotal = totals.subtotal();
            quotation.discountTotal = totals.discountTotal();
            quotation.taxTotal = totals.taxTotal();
            quotation.grandTotal = totals.grandTotal();
            quotation.ownerEmployeeId = owner;
            quotation.branchId = branchId;
            quotation.teamId = teamId;
            quotation.sourceType = sourceType;
            quotation.sourceRefId = sourceRefId;
            quotation.customFieldsData = req.customFieldsData() == null
                || req.customFieldsData().isNull() ? null : req.customFieldsData();
            quotation.formVersion = CrmSupport.trimToNull(req.formVersion());
            quotation.createdBy = actorId;
            quotation.createdAt = now;
            quotation.updatedBy = actorId;
            quotation.updatedAt = now;

            CrmQuotationVersion version = new CrmQuotationVersion();
            version.id = UUID.randomUUID();
            version.tenantId = tenantId;
            version.quotationId = quotation.id;
            version.versionNo = 1;
            version.status = QuotationStatus.DRAFT;
            version.subtotal = totals.subtotal();
            version.discountTotal = totals.discountTotal();
            version.taxTotal = totals.taxTotal();
            version.grandTotal = totals.grandTotal();
            version.currencyCode = currency;
            version.validUntil = req.validUntil();
            version.isCurrent = true;
            version.createdBy = actorId;
            version.createdAt = now;
            quotation.currentVersionId = version.id;
            quotations.persist(quotation);
            versions.persist(version);
            persistLines(tenantId, actorId, version.id, builtLines, now);

            audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "quotation", null,
                quotationSummary(quotation), "CREATE");
            if (opportunity == null) {
                recordDirectSales(tenantId, actorId, account, quotation, owner, branchId, now);
            }
            forms.captureSnapshot(tenantId, actorId, "CRM_QUOTATION", quotation.id,
                quotation.branchId, quotation.customFieldsData, quotation.formVersion);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-quotation-create", idem), "crm.quotation.created", "crm",
                    quotation.id.toString(), "CREATED");
            }
            return toDetail(tenantId, quotation);
        });
    }

    public QuotationDetailDto update(UUID tenantId, UUID actorId, UUID id,
                                     UpdateQuotationRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_UPDATE");
            CrmQuotation quotation = requireQuotation(tenantId, id);
            requireDraft(quotation);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            CrmQuotationVersion version = requireCurrentVersion(tenantId, quotation);
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.contactId() != null) {
                CrmContact contact = contacts.find(
                    "tenantId = ?1 and id = ?2 and accountId = ?3", tenantId, req.contactId(),
                    quotation.accountId).firstResult();
                if (contact == null) {
                    throw CrmSupport.validation("contact_id", "VALIDATION_INVALID", Map.of());
                }
                changes.add(new CrmAuditService.Change("contact_id", quotation.contactId,
                    req.contactId()));
                quotation.contactId = req.contactId();
            }
            UUID newPriceList = quotation.priceListId;
            if (req.priceListId() != null) {
                if (priceLists.count("tenantId = ?1 and id = ?2", tenantId, req.priceListId()) == 0) {
                    throw CrmSupport.validation("price_list_id", "VALIDATION_NOT_FOUND", Map.of());
                }
                newPriceList = req.priceListId();
                changes.add(new CrmAuditService.Change("price_list_id", quotation.priceListId,
                    newPriceList));
                quotation.priceListId = newPriceList;
            }
            if (req.currencyCode() != null && !req.currencyCode().isBlank()) {
                String currency = req.currencyCode().trim().toUpperCase(Locale.ROOT);
                changes.add(new CrmAuditService.Change("currency_code", quotation.currencyCode,
                    currency));
                quotation.currencyCode = currency;
                version.currencyCode = currency;
            }
            if (req.validUntil() != null) {
                changes.add(new CrmAuditService.Change("valid_until", quotation.validUntil,
                    req.validUntil()));
                quotation.validUntil = req.validUntil();
                version.validUntil = req.validUntil();
            }
            if (req.customFieldsData() != null && !req.customFieldsData().isNull()) {
                if (!req.customFieldsData().isObject()) {
                    throw CrmSupport.validation("custom_fields_data", "VALIDATION_INVALID", Map.of());
                }
                changes.add(new CrmAuditService.Change("custom_fields_data",
                    quotation.customFieldsData, req.customFieldsData()));
                quotation.customFieldsData = req.customFieldsData();
            }
            if (req.formVersion() != null) {
                String versionValue = CrmSupport.trimToNull(req.formVersion());
                changes.add(new CrmAuditService.Change("form_version", quotation.formVersion,
                    versionValue));
                quotation.formVersion = versionValue;
            }
            if (req.lines() != null) {
                if (req.lines().isEmpty()) {
                    throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
                }
                CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                    quotation.accountId).firstResult();
                List<CrmQuotationLine> built = buildLines(tenantId, account, quotation.priceListId,
                    req.lines());
                Totals totals = totals(built);
                replaceVersionLines(tenantId, actorId, version, built, totals, Instant.now());
                applyTotals(quotation, version, totals);
                changes.add(new CrmAuditService.Change("lines", "previous", "replaced"));
            }
            quotation.updatedBy = actorId;
            quotation.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "QUOTATION", quotation.id, "UPDATE", changes);
            forms.captureSnapshot(tenantId, actorId, "CRM_QUOTATION", quotation.id,
                quotation.branchId, quotation.customFieldsData, quotation.formVersion);
            return toDetail(tenantId, quotation);
        });
    }

    public DeletedDto archive(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_ARCHIVE");
            CrmQuotation quotation = requireQuotation(tenantId, id);
            if (quotation.status != QuotationStatus.DRAFT
                && quotation.status != QuotationStatus.CANCELLED
                && quotation.status != QuotationStatus.REJECTED
                && quotation.status != QuotationStatus.SUPERSEDED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_IMMUTABLE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, quotation.status.name()));
            }
            if (quotation.archivedAt == null) {
                Instant now = Instant.now();
                quotation.archivedAt = now;
                quotation.updatedBy = actorId;
                quotation.updatedAt = now;
                audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "archived_at", null,
                    now, "ARCHIVE");
            }
            return new DeletedDto(id, true);
        });
    }

    // ------------------------------------------------------------------
    // Revisions / versions / lines
    // ------------------------------------------------------------------

    public QuotationVersionDetailDto createRevision(UUID tenantId, UUID actorId, UUID id,
                                                    CreateRevisionRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_REVISE");
            CrmQuotation quotation = requireQuotation(tenantId, id);
            if (quotation.archivedAt != null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_IMMUTABLE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, "ARCHIVED"));
            }
            CreateRevisionRequest r = req == null
                ? new CreateRevisionRequest(null, null, null, null) : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            if (idem != null) {
                UUID eventId = CrmLeadService.idempotencyEventId("crm-quotation-revise", idem);
                CrmProcessedEvent event = processedEvents.find("tenantId = ?1 and eventId = ?2",
                    tenantId, eventId).firstResult();
                if (event != null && event.aggregateId != null) {
                    CrmQuotationVersion existing = versions.find(
                        "tenantId = ?1 and id = ?2", tenantId,
                        UUID.fromString(event.aggregateId)).firstResult();
                    if (existing != null) {
                        return toVersionDetail(tenantId, quotation, existing);
                    }
                }
            }
            CrmQuotationVersion current = requireCurrentVersion(tenantId, quotation);
            List<CrmQuotationVersion> allVersions = versions.find(
                "tenantId = ?1 and quotationId = ?2", tenantId, quotation.id).list();
            int nextNo = 1;
            for (CrmQuotationVersion v : allVersions) {
                if (v.versionNo != null && v.versionNo >= nextNo) {
                    nextNo = v.versionNo + 1;
                }
            }
            CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                quotation.accountId).firstResult();
            List<CrmQuotationLine> sourceLines = lines.find(
                "tenantId = ?1 and quotationVersionId = ?2 order by lineNo asc", tenantId,
                current.id).list();
            List<CrmQuotationLine> built;
            if (r.lines() != null) {
                if (r.lines().isEmpty()) {
                    throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
                }
                built = buildLines(tenantId, account, quotation.priceListId, r.lines());
            } else {
                built = new ArrayList<>();
                for (CrmQuotationLine source : sourceLines) {
                    CrmQuotationLine copy = copyLine(source);
                    built.add(copy);
                }
            }
            Totals totals = totals(built);
            Instant now = Instant.now();
            current.isCurrent = false;
            QuotationStatus previousStatus = current.status;
            current.status = QuotationStatus.SUPERSEDED;
            // Flush the previous current version unset before inserting the new
            // current version (partial unique index uq_crm_quotation_versions_current).
            versions.flush();

            CrmQuotationVersion next = new CrmQuotationVersion();
            next.id = UUID.randomUUID();
            next.tenantId = tenantId;
            next.quotationId = quotation.id;
            next.versionNo = nextNo;
            next.status = QuotationStatus.DRAFT;
            next.subtotal = totals.subtotal();
            next.discountTotal = totals.discountTotal();
            next.taxTotal = totals.taxTotal();
            next.grandTotal = totals.grandTotal();
            next.currencyCode = quotation.currencyCode;
            next.validUntil = r.validUntil() != null ? r.validUntil() : current.validUntil;
            next.revisionReason = CrmSupport.maxLength(CrmSupport.trimToNull(r.revisionReason()),
                500, "revision_reason");
            next.isCurrent = true;
            next.createdBy = actorId;
            next.createdAt = now;
            versions.persist(next);
            persistLines(tenantId, actorId, next.id, built, now);

            QuotationStatus oldStatus = quotation.status;
            quotation.status = QuotationStatus.DRAFT;
            quotation.currentVersionId = next.id;
            quotation.validUntil = next.validUntil;
            applyTotals(quotation, next, totals);
            quotation.updatedBy = actorId;
            quotation.updatedAt = now;
            audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                oldStatus == null ? null : oldStatus.name(), QuotationStatus.DRAFT.name(),
                "REVISE");
            audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "current_version_id",
                current.id, next.id, "REVISE");
            audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", current.id, "status",
                previousStatus == null ? null : previousStatus.name(),
                QuotationStatus.SUPERSEDED.name(), "REVISE");
            audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", next.id, "version_no", null,
                nextNo, "REVISE");
            audit.recordLineage(tenantId, actorId, "QUOTATION_VERSION", next.id,
                "QUOTATION_VERSION", current.id, LineageRelation.REVISED_FROM);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString());
            payload.put(CrmResponseKey.Json.QUOTATION_NO, quotation.quotationNo);
            payload.put(CrmResponseKey.Json.VERSION_NO, nextNo);
            payload.put(CrmResponseKey.Json.VERSION_ID, next.id.toString());
            payload.put(CrmResponseKey.Json.PREVIOUS_VERSION_ID, current.id.toString());
            events.publish(tenantId, "crm.quotation.revised", "quotation", quotation.id.toString(),
                payload, "crm-quotation-revised:" + quotation.id + ":v" + nextNo);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-quotation-revise", idem), "crm.quotation.revised", "crm",
                    next.id.toString(), "REVISED");
            }
            return toVersionDetail(tenantId, quotation, next);
        });
    }

    public List<QuotationVersionSummaryDto> versions(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            requireQuotation(tenantId, id);
            return versions.find(
                    "tenantId = ?1 and quotationId = ?2 order by versionNo desc", tenantId, id)
                .list().stream().map(CrmQuotationService::toVersionSummary).toList();
        });
    }

    public QuotationVersionDetailDto version(UUID tenantId, UUID actorId, UUID id,
                                             UUID versionId) {
        return tx.run(tenantId, () -> {
            CrmQuotation quotation = requireQuotation(tenantId, id);
            CrmQuotationVersion version = versions.find(
                "tenantId = ?1 and quotationId = ?2 and id = ?3", tenantId, id, versionId)
                .firstResult();
            if (version == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_QUOTATION_VERSION_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.VERSION_ID, versionId.toString()));
            }
            return toVersionDetail(tenantId, quotation, version);
        });
    }

    public QuotationVersionDetailDto replaceLines(UUID tenantId, UUID actorId, UUID id,
                                                  UUID versionId,
                                                  ReplaceQuotationLinesRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_LINES_REPLACE");
            CrmQuotation quotation = requireQuotation(tenantId, id);
            CrmQuotationVersion version = versions.find(
                "tenantId = ?1 and quotationId = ?2 and id = ?3", tenantId, id, versionId)
                .firstResult();
            if (version == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_QUOTATION_VERSION_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.VERSION_ID, versionId.toString()));
            }
            if (version.status != QuotationStatus.DRAFT) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_IMMUTABLE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, version.status.name()));
            }
            if (req == null || req.lines() == null || req.lines().isEmpty()) {
                throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
            }
            CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId,
                quotation.accountId).firstResult();
            List<CrmQuotationLine> built = buildLines(tenantId, account, quotation.priceListId,
                req.lines());
            Totals totals = totals(built);
            Instant now = Instant.now();
            replaceVersionLines(tenantId, actorId, version, built, totals, now);
            if (quotation.currentVersionId != null && quotation.currentVersionId.equals(version.id)) {
                applyTotals(quotation, version, totals);
                quotation.updatedBy = actorId;
                quotation.updatedAt = now;
            }
            audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "lines",
                "previous", "replaced", "REPLACE_LINES");
            audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "grand_total",
                null, totals.grandTotal(), "REPLACE_LINES");
            return toVersionDetail(tenantId, quotation, version);
        });
    }

    // ------------------------------------------------------------------
    // Submit / approval / accept
    // ------------------------------------------------------------------

    public QuotationDetailDto submit(UUID tenantId, UUID actorId, UUID id,
                                     SubmitQuotationRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_SUBMIT");
            CrmQuotation quotation = requireQuotation(tenantId, id);
            SubmitQuotationRequest r = req == null ? new SubmitQuotationRequest(null, null) : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-quotation-submit", idem)) {
                return toDetail(tenantId, quotation);
            }
            if (quotation.archivedAt != null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_IMMUTABLE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, "ARCHIVED"));
            }
            if (quotation.status != QuotationStatus.DRAFT) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_IMMUTABLE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, quotation.status.name()));
            }
            CrmQuotationVersion version = requireCurrentVersion(tenantId, quotation);
            if (version.status != QuotationStatus.DRAFT) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_IMMUTABLE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, version.status.name()));
            }
            long lineCount = lines.count("tenantId = ?1 and quotationVersionId = ?2", tenantId,
                version.id);
            if (lineCount == 0) {
                throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
            }
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String note = CrmSupport.trimToNull(r.note());
            Instant now = Instant.now();
            boolean needsApproval = exceedsThreshold(settings, quotation);
            QuotationStatus oldStatus = quotation.status;
            if (!needsApproval) {
                quotation.status = QuotationStatus.APPROVED;
                version.status = QuotationStatus.APPROVED;
                version.approvedAt = now;
                version.approvedBy = actorId;
                quotation.updatedBy = actorId;
                quotation.updatedAt = now;
                audit.recordApproval(tenantId, "QUOTATION", quotation.id, null, 1,
                    ApprovalDecision.APPROVE, actorId, ctx.primaryRole(),
                    note == null ? "AUTO_APPROVED_BELOW_THRESHOLD" : note, now);
                audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                    oldStatus.name(), QuotationStatus.APPROVED.name(), "SUBMIT");
                audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "status",
                    QuotationStatus.DRAFT.name(), QuotationStatus.APPROVED.name(), "SUBMIT");
            } else {
                String definitionKey = workflows.resolveDefinitionKey(
                    settings.workflowDefinitionMap, "DISCOUNT_APPROVAL",
                    CrmWorkflowSupport.DISCOUNT_APPROVAL);
                CrmWorkflowSupport.OpenResult opened = workflows.open(tenantId, actorId,
                    definitionKey, "DISCOUNT_APPROVAL", "QUOTATION", quotation.id,
                    quotation.quotationNo,
                    "crm-wf:discount:" + quotation.id + ":v" + version.versionNo,
                    quotation.ownerEmployeeId);
                quotation.status = QuotationStatus.PENDING_APPROVAL;
                version.status = QuotationStatus.PENDING_APPROVAL;
                quotation.updatedBy = actorId;
                quotation.updatedAt = now;
                audit.recordApproval(tenantId, "QUOTATION", quotation.id, opened.instanceId(), 1,
                    ApprovalDecision.SUBMIT, actorId, ctx.primaryRole(), note, now);
                audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                    oldStatus.name(), QuotationStatus.PENDING_APPROVAL.name(), "SUBMIT");
                audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "status",
                    QuotationStatus.DRAFT.name(), QuotationStatus.PENDING_APPROVAL.name(),
                    "SUBMIT");
            }
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-quotation-submit", idem), "crm.quotation.submitted", "crm",
                    quotation.id.toString(), quotation.status.name());
            }
            return toDetail(tenantId, quotation);
        });
    }

    public QuotationDetailDto approvalAction(UUID tenantId, UUID actorId, UUID id,
                                             ApprovalActionRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_APPROVE");
            if (req == null || req.taskId() == null) {
                throw CrmSupport.validation("task_id", "VALIDATION_REQUIRED", Map.of());
            }
            String action = CrmSupport.requireText(req.action(), "action").toUpperCase(Locale.ROOT);
            if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
                throw CrmSupport.invalidEnum("action", List.of("APPROVE", "REJECT"));
            }
            CrmQuotation quotation = requireQuotation(tenantId, id);
            String idem = CrmSupport.trimToNull(req.idempotencyKey());
            if (idem != null && processedEventExists(tenantId, "crm-quotation-approval", idem)) {
                return toDetail(tenantId, quotation);
            }
            if (quotation.status != QuotationStatus.PENDING_APPROVAL) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_INVALID_STATE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS,
                        quotation.status == null ? "" : quotation.status.name()));
            }
            CrmWorkflowLink link = workflows.findOpenLink(tenantId, "QUOTATION", quotation.id);
            if (link == null) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_WORKFLOW_LINK_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString()));
            }
            workflows.requireOpenLinkTask(link, req.taskId());
            // SoD: the approver must differ from owner/maker/requester
            sod.requireActorNotOwner(actorId, quotation.ownerEmployeeId, quotation.createdBy,
                "QUOTATION_APPROVE");
            sod.requireActorNotMaker(actorId, link.requestedBy, "QUOTATION_APPROVE");
            CrmQuotationVersion version = requireCurrentVersion(tenantId, quotation);
            String comment = CrmSupport.trimToNull(req.comment());
            if ("REJECT".equals(action) && comment == null) {
                throw CrmSupport.validation("comment", "VALIDATION_REQUIRED", Map.of());
            }
            workflows.act(req.taskId(), actorId, action, comment);
            Instant now = Instant.now();
            QuotationStatus oldStatus = quotation.status;
            if ("APPROVE".equals(action)) {
                workflows.completeLink(link, WorkflowLinkStatus.APPROVED);
                quotation.status = QuotationStatus.APPROVED;
                version.status = QuotationStatus.APPROVED;
                version.approvedAt = now;
                version.approvedBy = actorId;
                audit.recordApproval(tenantId, "QUOTATION", quotation.id, link.workflowInstanceId,
                    1, ApprovalDecision.APPROVE, actorId, ctx.primaryRole(), comment, now);
                audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                    oldStatus.name(), QuotationStatus.APPROVED.name(), "APPROVAL");
                audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "status",
                    QuotationStatus.PENDING_APPROVAL.name(), QuotationStatus.APPROVED.name(),
                    "APPROVAL");
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString());
                payload.put(CrmResponseKey.Json.QUOTATION_NO, quotation.quotationNo);
                payload.put(CrmResponseKey.Json.VERSION_NO, version.versionNo);
                events.publish(tenantId, "crm.quotation.approved", "quotation",
                    quotation.id.toString(), payload,
                    "crm-quotation-approved:" + quotation.id + ":v" + version.versionNo);
            } else {
                workflows.completeLink(link, WorkflowLinkStatus.REJECTED);
                quotation.status = QuotationStatus.REJECTED;
                version.status = QuotationStatus.REJECTED;
                audit.recordApproval(tenantId, "QUOTATION", quotation.id, link.workflowInstanceId,
                    1, ApprovalDecision.REJECT, actorId, ctx.primaryRole(), comment, now);
                audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                    oldStatus.name(), QuotationStatus.REJECTED.name(), "APPROVAL");
                audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "status",
                    QuotationStatus.PENDING_APPROVAL.name(), QuotationStatus.REJECTED.name(),
                    "APPROVAL");
            }
            quotation.updatedBy = actorId;
            quotation.updatedAt = now;
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-quotation-approval", idem), "crm.quotation.approval_action", "crm",
                    quotation.id.toString(), quotation.status.name());
            }
            return toDetail(tenantId, quotation);
        });
    }

    /**
     * Workflow callback ({@code workflow.instance.completed}) for discount
     * approval when the workflow instance completed outside the CRM approval
     * endpoint. Idempotent: no-op unless the quotation is still
     * {@code PENDING_APPROVAL}.
     */
    public void applyDiscountApproval(UUID tenantId, UUID actorId, UUID quotationId,
                                      boolean approved, String comment) {
        tx.run(tenantId, () -> {
            CrmQuotation quotation = quotationId == null ? null
                : quotations.find("tenantId = ?1 and id = ?2", tenantId, quotationId)
                    .firstResult();
            if (quotation == null || quotation.status != QuotationStatus.PENDING_APPROVAL) {
                return null;
            }
            CrmWorkflowLink link = workflows.findOpenLink(tenantId, "QUOTATION", quotation.id);
            CrmQuotationVersion version = requireCurrentVersion(tenantId, quotation);
            Instant now = Instant.now();
            QuotationStatus oldStatus = quotation.status;
            if (approved) {
                quotation.status = QuotationStatus.APPROVED;
                version.status = QuotationStatus.APPROVED;
                version.approvedAt = now;
                version.approvedBy = actorId;
                // Approval history is recorded once by CrmWorkflowEventHandler for the
                // workflow.instance.completed callback (same as the other CRM callbacks).
                audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                    oldStatus.name(), QuotationStatus.APPROVED.name(), "WORKFLOW");
                audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "status",
                    QuotationStatus.PENDING_APPROVAL.name(), QuotationStatus.APPROVED.name(),
                    "WORKFLOW");
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString());
                payload.put(CrmResponseKey.Json.QUOTATION_NO, quotation.quotationNo);
                payload.put(CrmResponseKey.Json.VERSION_NO, version.versionNo);
                events.publish(tenantId, "crm.quotation.approved", "quotation",
                    quotation.id.toString(), payload,
                    "crm-quotation-approved:" + quotation.id + ":v" + version.versionNo);
            } else {
                quotation.status = QuotationStatus.REJECTED;
                version.status = QuotationStatus.REJECTED;
                audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                    oldStatus.name(), QuotationStatus.REJECTED.name(), "WORKFLOW");
                audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "status",
                    QuotationStatus.PENDING_APPROVAL.name(), QuotationStatus.REJECTED.name(),
                    "WORKFLOW");
            }
            quotation.updatedBy = actorId;
            quotation.updatedAt = now;
            return null;
        });
    }

    public QuotationDetailDto accept(UUID tenantId, UUID actorId, UUID id,
                                     AcceptQuotationRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_ACCEPT");
            CrmQuotation quotation = requireQuotation(tenantId, id);
            AcceptQuotationRequest r = req == null ? new AcceptQuotationRequest(null, null) : req;
            if (quotation.status == QuotationStatus.ACCEPTED) {
                return toDetail(tenantId, quotation);
            }
            if (quotation.status != QuotationStatus.APPROVED
                && quotation.status != QuotationStatus.SENT) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_NOT_APPROVED,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS,
                        quotation.status == null ? "" : quotation.status.name()));
            }
            CrmQuotationVersion version = requireCurrentVersion(tenantId, quotation);
            QuotationStatus oldStatus = quotation.status;
            QuotationStatus oldVersionStatus = version.status;
            Instant now = Instant.now();
            quotation.status = QuotationStatus.ACCEPTED;
            version.status = QuotationStatus.ACCEPTED;
            quotation.updatedBy = actorId;
            quotation.updatedAt = now;
            audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                oldStatus.name(), QuotationStatus.ACCEPTED.name(), "ACCEPT");
            audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "status",
                oldVersionStatus == null ? null : oldVersionStatus.name(),
                QuotationStatus.ACCEPTED.name(), "ACCEPT");
            if (r.note() != null && !r.note().isBlank()) {
                audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "accept_note", null,
                    r.note().trim(), "ACCEPT");
            }
            return toDetail(tenantId, quotation);
        });
    }

    public SalesOrderDetailDto convertToOrder(UUID tenantId, UUID actorId, UUID id,
                                              ConvertQuotationRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("QUOTATION_CONVERT");
            ConvertQuotationRequest r = req == null ? new ConvertQuotationRequest(null, null, null)
                : req;
            String idem = CrmSupport.trimToNull(r.idempotencyKey());
            if (idem != null) {
                UUID eventId = CrmLeadService.idempotencyEventId("crm-quotation-convert", idem);
                CrmProcessedEvent event = processedEvents.find(
                    "tenantId = ?1 and eventId = ?2", tenantId, eventId).firstResult();
                if (event != null && event.aggregateId != null) {
                    try {
                        return salesOrderService.get(tenantId, actorId,
                            UUID.fromString(event.aggregateId));
                    } catch (IllegalArgumentException ignored) {
                        // fall through to normal validation
                    }
                }
            }
            CrmQuotation quotation = requireQuotation(tenantId, id);
            if (quotation.status == QuotationStatus.CONVERTED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_ALREADY_CONVERTED,
                    Map.of(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString()));
            }
            if (quotation.status != QuotationStatus.APPROVED
                && quotation.status != QuotationStatus.ACCEPTED
                && quotation.status != QuotationStatus.SENT) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_NOT_APPROVED,
                    Map.of(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString()));
            }
            CrmQuotationVersion version = requireCurrentVersion(tenantId, quotation);
            if (version.status != QuotationStatus.APPROVED
                && version.status != QuotationStatus.ACCEPTED
                && version.status != QuotationStatus.SENT) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_NOT_APPROVED,
                    Map.of(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString()));
            }
            long existing = salesOrders.count(
                "tenantId = ?1 and quotationVersionId = ?2", tenantId, version.id);
            if (existing > 0) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_ALREADY_CONVERTED,
                    Map.of(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString()));
            }
            List<CrmQuotationLine> lineRows = lines.find(
                "tenantId = ?1 and quotationVersionId = ?2 order by lineNo asc", tenantId,
                version.id).list();
            if (lineRows.isEmpty()) {
                throw CrmSupport.validation("lines", "VALIDATION_REQUIRED", Map.of());
            }
            CrmSalesOrder order = salesOrderService.createFromQuotation(tenantId, actorId, quotation,
                lineRows, r.expectedDeliveryDate(), r.note());
            QuotationStatus oldStatus = quotation.status;
            QuotationStatus oldVersionStatus = version.status;
            Instant now = Instant.now();
            quotation.status = QuotationStatus.CONVERTED;
            quotation.updatedBy = actorId;
            quotation.updatedAt = now;
            version.status = QuotationStatus.CONVERTED;
            audit.recordDiff(tenantId, actorId, "QUOTATION", quotation.id, "status",
                oldStatus.name(), QuotationStatus.CONVERTED.name(), "CONVERT_TO_ORDER");
            audit.recordDiff(tenantId, actorId, "QUOTATION_VERSION", version.id, "status",
                oldVersionStatus == null ? null : oldVersionStatus.name(),
                QuotationStatus.CONVERTED.name(), "CONVERT_TO_ORDER");
            audit.recordLineage(tenantId, actorId, "QUOTATION", quotation.id, "SALES_ORDER",
                order.id, LineageRelation.QUOTED_TO);
            audit.recordLineage(tenantId, actorId, "SALES_ORDER", order.id, "QUOTATION",
                quotation.id, LineageRelation.ORDERED_FROM);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString());
            payload.put(CrmResponseKey.Json.QUOTATION_NO, quotation.quotationNo);
            payload.put(CrmResponseKey.Json.VERSION_NO, version.versionNo);
            payload.put(CrmResponseKey.Json.SALES_ORDER_ID, order.id.toString());
            payload.put(CrmResponseKey.Json.ORDER_NO, order.orderNo);
            events.publish(tenantId, "crm.quotation.converted", "quotation",
                quotation.id.toString(), payload,
                "crm-quotation-converted:" + quotation.id + ":" + order.id);
            if (idem != null) {
                audit.recordProcessedEvent(tenantId, CrmLeadService.idempotencyEventId(
                        "crm-quotation-convert", idem), "crm.quotation.converted", "crm",
                    order.id.toString(), "CONVERTED");
            }
            return salesOrderService.toDetail(tenantId, order);
        });
    }

    // ------------------------------------------------------------------
    // Line computation
    // ------------------------------------------------------------------

    private List<CrmQuotationLine> buildLines(UUID tenantId, CrmAccount account, UUID priceListId,
                                              List<QuotationLineInput> inputs) {
        List<CrmQuotationLine> built = new ArrayList<>();
        int lineNo = 0;
        for (QuotationLineInput input : inputs) {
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
            CrmQuotationLine line = new CrmQuotationLine();
            line.tenantId = tenantId;
            line.lineNo = lineNo;
            line.skuId = input.skuId();
            line.skuCode = CrmSupport.maxLength(CrmSupport.trimToNull(input.skuCode()), 64,
                "lines.sku_code");
            line.description = CrmSupport.maxLength(CrmSupport.trimToNull(input.description()), 500,
                "lines.description");
            line.uomCode = CrmPriceResolver.normalizeUom(input.uomCode());
            line.qty = qty;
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

    private static Totals totals(List<CrmQuotationLine> built) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discountTotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;
        BigDecimal grandTotal = BigDecimal.ZERO;
        for (CrmQuotationLine line : built) {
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

    private void persistLines(UUID tenantId, UUID actorId, UUID versionId,
                              List<CrmQuotationLine> built, Instant now) {
        for (CrmQuotationLine line : built) {
            line.id = UUID.randomUUID();
            line.tenantId = tenantId;
            line.quotationVersionId = versionId;
            line.createdBy = actorId;
            line.createdAt = now;
            line.updatedBy = actorId;
            line.updatedAt = now;
            lines.persist(line);
        }
    }

    private void replaceVersionLines(UUID tenantId, UUID actorId, CrmQuotationVersion version,
                                     List<CrmQuotationLine> built, Totals totals, Instant now) {
        for (CrmQuotationLine old : lines.find(
                "tenantId = ?1 and quotationVersionId = ?2", tenantId, version.id).list()) {
            lines.delete(old);
        }
        lines.flush();
        persistLines(tenantId, actorId, version.id, built, now);
        version.subtotal = totals.subtotal();
        version.discountTotal = totals.discountTotal();
        version.taxTotal = totals.taxTotal();
        version.grandTotal = totals.grandTotal();
    }

    private static void applyTotals(CrmQuotation quotation, CrmQuotationVersion version,
                                    Totals totals) {
        quotation.subtotal = totals.subtotal();
        quotation.discountTotal = totals.discountTotal();
        quotation.taxTotal = totals.taxTotal();
        quotation.grandTotal = totals.grandTotal();
        version.subtotal = totals.subtotal();
        version.discountTotal = totals.discountTotal();
        version.taxTotal = totals.taxTotal();
        version.grandTotal = totals.grandTotal();
    }

    private static boolean exceedsThreshold(CrmTenantSettings settings, CrmQuotation quotation) {
        BigDecimal discountTotal = CrmSupport.nz(quotation.discountTotal);
        BigDecimal subtotal = CrmSupport.nz(quotation.subtotal);
        BigDecimal thresholdPct = settings.discountApprovalThresholdPct;
        BigDecimal thresholdAmount = settings.discountApprovalThresholdAmount;
        boolean exceeds = false;
        if (thresholdPct != null && subtotal.signum() > 0) {
            BigDecimal discountPct = discountTotal.multiply(new BigDecimal("100"))
                .divide(subtotal, 4, RoundingMode.HALF_UP);
            exceeds = discountPct.compareTo(thresholdPct) > 0;
        }
        if (!exceeds && thresholdAmount != null) {
            exceeds = discountTotal.compareTo(thresholdAmount) > 0;
        }
        return exceeds;
    }

    private static CrmQuotationLine copyLine(CrmQuotationLine source) {
        CrmQuotationLine copy = new CrmQuotationLine();
        copy.lineNo = source.lineNo;
        copy.skuId = source.skuId;
        copy.skuCode = source.skuCode;
        copy.description = source.description;
        copy.uomCode = source.uomCode;
        copy.qty = source.qty;
        copy.unitPrice = source.unitPrice;
        copy.discountPct = source.discountPct;
        copy.discountAmount = source.discountAmount;
        copy.taxRate = source.taxRate;
        copy.lineSubtotal = source.lineSubtotal;
        copy.lineTotal = source.lineTotal;
        copy.customFieldsData = source.customFieldsData;
        copy.formVersion = source.formVersion;
        return copy;
    }

    // ------------------------------------------------------------------
    // Mapping / helpers
    // ------------------------------------------------------------------

    public CrmQuotation requireQuotation(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_QUOTATION_NOT_FOUND, Map.of());
        }
        CrmQuotation quotation = quotations.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (quotation == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_QUOTATION_NOT_FOUND,
                Map.of(CrmResponseKey.Json.QUOTATION_ID, id.toString()));
        }
        dataScope.requireInScope(dataScope.inScope(quotation.ownerEmployeeId, quotation.branchId,
                quotation.teamId, quotation.createdBy), CrmErrorCode.CRM_QUOTATION_NOT_FOUND,
            CrmResponseKey.Json.QUOTATION_ID, id);
        return quotation;
    }

    private void requireDraft(CrmQuotation quotation) {
        if (quotation.archivedAt != null) {
            throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_IMMUTABLE,
                Map.of(CrmResponseKey.Json.CURRENT_STATUS, "ARCHIVED"));
        }
        if (quotation.status != QuotationStatus.DRAFT) {
            throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_IMMUTABLE,
                Map.of(CrmResponseKey.Json.CURRENT_STATUS,
                    quotation.status == null ? "" : quotation.status.name()));
        }
    }

    private CrmQuotationVersion requireCurrentVersion(UUID tenantId, CrmQuotation quotation) {
        CrmQuotationVersion version = quotation.currentVersionId == null ? null
            : versions.find("tenantId = ?1 and id = ?2", tenantId, quotation.currentVersionId)
                .firstResult();
        if (version == null) {
            version = versions.find(
                    "tenantId = ?1 and quotationId = ?2 and isCurrent = true", tenantId,
                    quotation.id).firstResult();
        }
        if (version == null) {
            throw CrmSupport.conflict(CrmErrorCode.CRM_QUOTATION_INVALID_STATE,
                Map.of(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString()));
        }
        return version;
    }

    private QuotationDetailDto toDetail(UUID tenantId, CrmQuotation q) {
        List<QuotationVersionSummaryDto> versionList = versions.find(
                "tenantId = ?1 and quotationId = ?2 order by versionNo desc", tenantId, q.id)
            .list().stream().map(CrmQuotationService::toVersionSummary).toList();
        CrmQuotationVersion current = q.currentVersionId == null ? null
            : versions.find("tenantId = ?1 and id = ?2", tenantId, q.currentVersionId)
                .firstResult();
        List<CrmQuotationLine> lineRows = current == null ? List.of()
            : lines.find("tenantId = ?1 and quotationVersionId = ?2 order by lineNo asc", tenantId,
                current.id).list();
        Map<UUID, BigDecimal> availability = availabilityFor(tenantId, lineRows);
        List<QuotationLineDto> lineDtos = lineRows.stream()
            .map(l -> toLineDto(l, inventory.availableForSku(availability, l.skuId))).toList();
        UUID approvalTaskId = null;
        if (q.status == QuotationStatus.PENDING_APPROVAL) {
            CrmWorkflowLink link = workflows.findOpenLink(tenantId, "QUOTATION", q.id);
            if (link != null) {
                var progress = workflows.progress(link.workflowInstanceId);
                if (progress != null && progress.tasks() != null) {
                    for (var task : progress.tasks()) {
                        if ("PENDING".equalsIgnoreCase(task.status())
                            || "IN_PROGRESS".equalsIgnoreCase(task.status())) {
                            try {
                                approvalTaskId = UUID.fromString(task.taskId());
                            } catch (IllegalArgumentException ignored) {
                                approvalTaskId = null;
                            }
                            break;
                        }
                    }
                }
            }
        }
        return new QuotationDetailDto(q.id, q.quotationNo, q.accountId,
            accountDisplay(tenantId, q.accountId), q.opportunityId, q.contactId, q.priceListId,
            q.status == null ? null : q.status.name(), q.currentVersionId, q.currencyCode,
            q.subtotal, q.discountTotal, q.taxTotal, q.grandTotal, q.validUntil,
            q.ownerEmployeeId, ctx.employeeDisplay(q.ownerEmployeeId), q.branchId, q.teamId,
            q.sourceType == null ? null : q.sourceType.name(), q.sourceRefId, q.customFieldsData,
            q.formVersion, q.archivedAt, q.createdAt, q.updatedAt, versionList, lineDtos,
            approvalTaskId);
    }

    private QuotationVersionDetailDto toVersionDetail(UUID tenantId, CrmQuotation q,
                                                      CrmQuotationVersion version) {
        List<CrmQuotationLine> lineRows = lines.find(
            "tenantId = ?1 and quotationVersionId = ?2 order by lineNo asc", tenantId, version.id)
            .list();
        Map<UUID, BigDecimal> availability = availabilityFor(tenantId, lineRows);
        List<QuotationLineDto> lineDtos = lineRows.stream()
            .map(l -> toLineDto(l, inventory.availableForSku(availability, l.skuId))).toList();
        return new QuotationVersionDetailDto(version.id, version.quotationId, version.versionNo,
            version.status == null ? null : version.status.name(), version.subtotal,
            version.discountTotal, version.taxTotal, version.grandTotal, version.currencyCode,
            version.validUntil, version.revisionReason, version.isCurrent, version.approvedAt,
            version.approvedBy, version.createdAt, lineDtos);
    }

    private Map<UUID, BigDecimal> availabilityFor(UUID tenantId, List<CrmQuotationLine> lineRows) {
        if (lineRows == null || lineRows.isEmpty()) {
            return Map.of();
        }
        List<UUID> skuIds = new ArrayList<>();
        for (CrmQuotationLine line : lineRows) {
            if (line.skuId != null && !skuIds.contains(line.skuId)) {
                skuIds.add(line.skuId);
            }
        }
        if (skuIds.isEmpty()) {
            return Map.of();
        }
        return inventory.availableBySku(tenantId, skuIds);
    }

    private static QuotationVersionSummaryDto toVersionSummary(CrmQuotationVersion v) {
        return new QuotationVersionSummaryDto(v.id, v.versionNo,
            v.status == null ? null : v.status.name(), v.subtotal, v.discountTotal, v.taxTotal,
            v.grandTotal, v.currencyCode, v.validUntil, v.revisionReason, v.isCurrent,
            v.approvedAt, v.approvedBy, v.createdAt);
    }

    private static QuotationLineDto toLineDto(CrmQuotationLine l, BigDecimal availableQty) {
        return new QuotationLineDto(l.id, l.lineNo, l.skuId, l.skuCode, l.description, l.uomCode,
            l.qty, l.unitPrice, l.discountPct, l.discountAmount, l.taxRate, l.lineSubtotal,
            l.lineTotal, l.customFieldsData, l.formVersion, availableQty);
    }

    private QuotationListItemDto toListItem(UUID tenantId, CrmQuotation q) {
        return new QuotationListItemDto(q.id, q.quotationNo, q.accountId,
            accountDisplay(tenantId, q.accountId), q.opportunityId,
            q.status == null ? null : q.status.name(), q.currencyCode, q.grandTotal, q.validUntil,
            q.ownerEmployeeId, ctx.employeeDisplay(q.ownerEmployeeId), q.branchId,
            q.sourceType == null ? null : q.sourceType.name(), q.createdAt, q.updatedAt);
    }

    private String accountDisplay(UUID tenantId, UUID accountId) {
        if (accountId == null) return null;
        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId)
            .firstResult();
        if (account == null) return null;
        return account.accountCode == null ? account.name
            : account.name + " (" + account.accountCode + ")";
    }

    private boolean matchesQuery(UUID tenantId, CrmQuotation quote, String q) {
        if (quote.quotationNo != null && quote.quotationNo.toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        CrmAccount account = quote.accountId == null ? null
            : accounts.find("tenantId = ?1 and id = ?2", tenantId, quote.accountId).firstResult();
        return account != null && account.name != null
            && account.name.toLowerCase(Locale.ROOT).contains(q);
    }

    private void recordDirectSales(UUID tenantId, UUID actorId, CrmAccount account,
                                   CrmQuotation quotation, UUID owner, UUID branchId,
                                   Instant now) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString());
        metadata.put(CrmResponseKey.Json.QUOTATION_NO, quotation.quotationNo);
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
        direct.put(CrmResponseKey.Json.QUOTATION_ID, quotation.id.toString());
        direct.put(CrmResponseKey.Json.QUOTATION_NO, quotation.quotationNo);
        direct.put(CrmResponseKey.Json.ACCOUNT_ID, account.id.toString());
        audit.recordDiff(tenantId, actorId, "ACCOUNT", account.id, "direct_sales", null, direct,
            "DIRECT_SALES_Q1");
    }

    private boolean processedEventExists(UUID tenantId, String prefix, String key) {
        UUID eventId = CrmLeadService.idempotencyEventId(prefix, key);
        return processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId, eventId)
            .firstResult() != null;
    }

    private CrmQuotation findIdempotentQuotation(UUID tenantId, String prefix, String key) {
        UUID eventId = CrmLeadService.idempotencyEventId(prefix, key);
        CrmProcessedEvent event = processedEvents.find("tenantId = ?1 and eventId = ?2", tenantId,
            eventId).firstResult();
        if (event == null || event.aggregateId == null) {
            return null;
        }
        try {
            return quotations.find("tenantId = ?1 and id = ?2", tenantId,
                UUID.fromString(event.aggregateId)).firstResult();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String nextQuotationNo(UUID tenantId) {
        long n = quotations.count("tenantId = ?1", tenantId);
        while (true) {
            n++;
            String no = String.format("QUO-%05d", n);
            if (quotations.count("tenantId = ?1 and quotationNo = ?2", tenantId, no) == 0) {
                return no;
            }
        }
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

    private static Map<String, Object> quotationSummary(CrmQuotation q) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.QUOTATION_NO, q.quotationNo);
        map.put(CrmResponseKey.Json.STATUS, q.status == null ? null : q.status.name());
        map.put(CrmResponseKey.Json.GRAND_TOTAL, q.grandTotal);
        return map;
    }
}
