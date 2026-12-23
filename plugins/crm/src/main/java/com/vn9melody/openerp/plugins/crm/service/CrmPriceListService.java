package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.CreatePriceListItemRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.CreatePriceListRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.PriceListDetailDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.PriceListDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.PriceListItemDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.UpdatePriceListItemRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmQuotationDtos.UpdatePriceListRequest;
import com.vn9melody.openerp.plugins.crm.entity.CrmPriceList;
import com.vn9melody.openerp.plugins.crm.entity.CrmPriceListItem;
import com.vn9melody.openerp.plugins.crm.entity.CrmTenantSettings;
import com.vn9melody.openerp.plugins.crm.enums.PriceListAppliesTo;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPriceListItemRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPriceListRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Group E — Price lists and items (DES-API §5.5): applicability validation,
 * item uniqueness by (SKU, UoM, min_qty), priority-ordered list and audit.
 */
@ApplicationScoped
public class CrmPriceListService {

    private static final List<String> SORT_FIELDS = List.of("priority", "code", "valid_from");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmSettingsService settingsService;
    @Inject CrmInventorySupport inventory;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPriceListRepository priceLists;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPriceListItemRepository items;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;

    public record PriceListFilter(String appliesTo, Boolean isActive, UUID customerId, String tier,
                                  UUID branchId, LocalDate validOn, int page, Integer size,
                                  String sort, String direction) {}

    public PageResult<PriceListDto> list(UUID tenantId, PriceListFilter filter) {
        PriceListFilter f = filter == null ? new PriceListFilter(null, null, null, null, null, null,
            0, null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "priority", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "asc");
        PriceListAppliesTo appliesTo = CrmSupport.parseEnum(PriceListAppliesTo.class, f.appliesTo(),
            "applies_to", null);
        return tx.run(tenantId, () -> {
            List<CrmPriceList> rows = new ArrayList<>();
            for (CrmPriceList list : priceLists.find("tenantId = ?1", tenantId).list()) {
                if (appliesTo != null && list.appliesTo != appliesTo) continue;
                if (f.isActive() != null && !f.isActive().equals(list.isActive)) continue;
                if (f.customerId() != null && !f.customerId().equals(list.customerId)) continue;
                if (f.tier() != null && !f.tier().isBlank()
                    && (list.tier == null || !list.tier.equalsIgnoreCase(f.tier().trim()))) continue;
                if (f.branchId() != null && !f.branchId().equals(list.branchId)) continue;
                if (f.validOn() != null) {
                    if (list.validFrom != null && f.validOn().isBefore(list.validFrom)) continue;
                    if (list.validTo != null && f.validOn().isAfter(list.validTo)) continue;
                }
                rows.add(list);
            }
            Comparator<CrmPriceList> cmp = switch (sort) {
                case "code" -> Comparator.comparing(l -> l.code,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                case "valid_from" -> Comparator.comparing(l -> l.validFrom,
                    Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(l -> l.priority == null ? 100 : l.priority);
            };
            if ("desc".equals(direction)) cmp = cmp.reversed();
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<PriceListDto> list = rows.subList(from, Math.min(from + size, rows.size())).stream()
                .map(CrmPriceListService::toDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(list, page, size, total, totalPages);
        });
    }

    public PriceListDto create(UUID tenantId, UUID actorId, CreatePriceListRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PRICE_LIST_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String code = CrmSupport.maxLength(CrmSupport.requireText(req.code(), "code"), 64,
                "code");
            String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                "name");
            if (priceLists.count("tenantId = ?1 and code = ?2", tenantId, code) > 0) {
                throw CrmSupport.validation("code", "CRM_DUPLICATE_VALUE", Map.of());
            }
            PriceListAppliesTo appliesTo = CrmSupport.requireEnum(PriceListAppliesTo.class,
                CrmSupport.parseEnum(PriceListAppliesTo.class, req.appliesTo(), "applies_to", null),
                "applies_to");
            validateApplicability(tenantId, appliesTo, req.customerId(), req.tier(), req.branchId());
            validateDates(req.validFrom(), req.validTo());
            CrmTenantSettings settings = CrmSettingsService.effective(tenantId,
                settingsService.findOrNull(tenantId));
            String currency = req.currencyCode() == null || req.currencyCode().isBlank()
                ? (settings.currencyCode == null ? "VND" : settings.currencyCode)
                : req.currencyCode().trim().toUpperCase(Locale.ROOT);
            Instant now = Instant.now();
            CrmPriceList list = new CrmPriceList();
            list.id = UUID.randomUUID();
            list.tenantId = tenantId;
            list.code = code;
            list.name = name;
            list.appliesTo = appliesTo;
            list.customerId = appliesTo == PriceListAppliesTo.CUSTOMER ? req.customerId() : null;
            list.tier = appliesTo == PriceListAppliesTo.TIER ? req.tier().trim() : null;
            list.branchId = appliesTo == PriceListAppliesTo.BRANCH ? req.branchId() : null;
            list.currencyCode = currency;
            list.validFrom = req.validFrom();
            list.validTo = req.validTo();
            list.priority = req.priority() == null ? 100 : req.priority();
            list.isActive = req.isActive() == null ? Boolean.TRUE : req.isActive();
            list.createdBy = actorId;
            list.createdAt = now;
            list.updatedBy = actorId;
            list.updatedAt = now;
            priceLists.persist(list);
            audit.recordDiff(tenantId, actorId, "PRICE_LIST", list.id, "price_list", null,
                summary(list), "CREATE");
            return toDto(list);
        });
    }

    public PriceListDetailDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            CrmPriceList list = requireList(tenantId, id);
            long count = items.count("tenantId = ?1 and priceListId = ?2", tenantId, list.id);
            return new PriceListDetailDto(list.id, list.code, list.name,
                list.appliesTo == null ? null : list.appliesTo.name(), list.customerId, list.tier,
                list.branchId, list.currencyCode, list.validFrom, list.validTo, list.priority,
                list.isActive, count, list.createdAt, list.updatedAt);
        });
    }

    public PriceListDto update(UUID tenantId, UUID actorId, UUID id, UpdatePriceListRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PRICE_LIST_UPDATE");
            CrmPriceList list = requireList(tenantId, id);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.name() != null) {
                String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                    "name");
                changes.add(new CrmAuditService.Change("name", list.name, name));
                list.name = name;
            }
            PriceListAppliesTo appliesTo = req.appliesTo() == null ? list.appliesTo
                : CrmSupport.requireEnum(PriceListAppliesTo.class,
                    CrmSupport.parseEnum(PriceListAppliesTo.class, req.appliesTo(), "applies_to",
                        null), "applies_to");
            UUID customerId = req.customerId() == null ? list.customerId : req.customerId();
            String tier = req.tier() == null ? list.tier : CrmSupport.trimToNull(req.tier());
            UUID branchId = req.branchId() == null ? list.branchId : req.branchId();
            if (req.appliesTo() != null || req.customerId() != null || req.tier() != null
                || req.branchId() != null) {
                validateApplicability(tenantId, appliesTo, customerId, tier, branchId);
            }
            LocalDate validFrom = req.validFrom() == null ? list.validFrom : req.validFrom();
            LocalDate validTo = req.validTo() == null ? list.validTo : req.validTo();
            validateDates(validFrom, validTo);
            changes.add(new CrmAuditService.Change("applies_to",
                list.appliesTo == null ? null : list.appliesTo.name(), appliesTo.name()));
            changes.add(new CrmAuditService.Change("customer_id", list.customerId,
                appliesTo == PriceListAppliesTo.CUSTOMER ? customerId : null));
            changes.add(new CrmAuditService.Change("tier", list.tier,
                appliesTo == PriceListAppliesTo.TIER ? tier : null));
            changes.add(new CrmAuditService.Change("branch_id", list.branchId,
                appliesTo == PriceListAppliesTo.BRANCH ? branchId : null));
            list.appliesTo = appliesTo;
            list.customerId = appliesTo == PriceListAppliesTo.CUSTOMER ? customerId : null;
            list.tier = appliesTo == PriceListAppliesTo.TIER ? tier : null;
            list.branchId = appliesTo == PriceListAppliesTo.BRANCH ? branchId : null;
            if (req.currencyCode() != null && !req.currencyCode().isBlank()) {
                String currency = req.currencyCode().trim().toUpperCase(Locale.ROOT);
                changes.add(new CrmAuditService.Change("currency_code", list.currencyCode, currency));
                list.currencyCode = currency;
            }
            changes.add(new CrmAuditService.Change("valid_from", list.validFrom, validFrom));
            changes.add(new CrmAuditService.Change("valid_to", list.validTo, validTo));
            list.validFrom = validFrom;
            list.validTo = validTo;
            if (req.priority() != null) {
                changes.add(new CrmAuditService.Change("priority", list.priority, req.priority()));
                list.priority = req.priority();
            }
            if (req.isActive() != null) {
                changes.add(new CrmAuditService.Change("is_active", list.isActive, req.isActive()));
                list.isActive = req.isActive();
            }
            list.updatedBy = actorId;
            list.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "PRICE_LIST", list.id, "UPDATE", changes);
            return toDto(list);
        });
    }

    public DeletedDto archive(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PRICE_LIST_ARCHIVE");
            CrmPriceList list = requireList(tenantId, id);
            if (!Boolean.FALSE.equals(list.isActive)) {
                list.isActive = false;
                list.updatedBy = actorId;
                list.updatedAt = Instant.now();
                audit.recordDiff(tenantId, actorId, "PRICE_LIST", list.id, "is_active", true, false,
                    "ARCHIVE");
            }
            return new DeletedDto(id, true);
        });
    }

    public PageResult<PriceListItemDto> listItems(UUID tenantId, UUID priceListId, UUID skuId,
                                                  String q, int page, Integer size) {
        int safePage = CrmSupport.page(page);
        int safeSize = CrmSupport.size(size);
        return tx.run(tenantId, () -> {
            requireList(tenantId, priceListId);
            String needle = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
            List<CrmPriceListItem> rows = new ArrayList<>();
            for (CrmPriceListItem item : items.find(
                    "tenantId = ?1 and priceListId = ?2", tenantId, priceListId).list()) {
                if (skuId != null && !skuId.equals(item.skuId)) continue;
                if (needle != null && (item.uomCode == null
                    || !item.uomCode.toLowerCase(Locale.ROOT).contains(needle))
                    && (item.skuId == null
                        || !item.skuId.toString().toLowerCase(Locale.ROOT).contains(needle)))
                    continue;
                rows.add(item);
            }
            rows.sort(Comparator
                .comparing((CrmPriceListItem i) -> i.minQty == null ? BigDecimal.ONE : i.minQty)
                .thenComparing(i -> i.uomCode == null ? "" : i.uomCode)
                .thenComparing(i -> i.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder())));
            long total = rows.size();
            int from = Math.min(safePage * safeSize, rows.size());
            List<CrmPriceListItem> pageRows = rows.subList(from,
                Math.min(from + safeSize, rows.size()));
            Map<UUID, CrmInventorySupport.SkuInfo> skuInfo = safeSkuInfo(tenantId, pageRows);
            List<PriceListItemDto> list = pageRows.stream()
                .map(i -> toItemDto(i, skuInfo.get(i.skuId))).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + safeSize - 1) / safeSize);
            return new PageResult<>(list, safePage, safeSize, total, totalPages);
        });
    }

    public PriceListItemDto createItem(UUID tenantId, UUID actorId, UUID priceListId,
                                       CreatePriceListItemRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PRICE_LIST_ITEM_CREATE");
            CrmPriceList list = requireList(tenantId, priceListId);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.skuId() == null) {
                throw CrmSupport.validation("sku_id", "VALIDATION_REQUIRED", Map.of());
            }
            if (req.unitPrice() == null) {
                throw CrmSupport.validation("unit_price", "VALIDATION_REQUIRED", Map.of());
            }
            BigDecimal unitPrice = CrmSupport.money(req.unitPrice());
            if (unitPrice.signum() < 0) {
                throw CrmSupport.validation("unit_price", "VALIDATION_MIN_VALUE", Map.of("min", 0));
            }
            BigDecimal minQty = req.minQty() == null ? BigDecimal.ONE : CrmSupport.qty(req.minQty());
            if (minQty.signum() <= 0) {
                throw CrmSupport.validation("min_qty", "VALIDATION_MIN_VALUE", Map.of("min", 0));
            }
            BigDecimal discountPct = req.discountPct() == null ? CrmSupport.rate(BigDecimal.ZERO)
                : CrmSupport.rate(req.discountPct());
            validateDiscount(discountPct);
            String uomCode = CrmPriceResolver.normalizeUom(req.uomCode());
            ensureUniqueItem(tenantId, list.id, req.skuId(), uomCode, minQty, null);
            Instant now = Instant.now();
            CrmPriceListItem item = new CrmPriceListItem();
            item.id = UUID.randomUUID();
            item.tenantId = tenantId;
            item.priceListId = list.id;
            item.skuId = req.skuId();
            item.uomCode = uomCode;
            item.unitPrice = unitPrice;
            item.minQty = minQty;
            item.discountPct = discountPct;
            item.createdBy = actorId;
            item.createdAt = now;
            item.updatedBy = actorId;
            item.updatedAt = now;
            items.persist(item);
            audit.recordDiff(tenantId, actorId, "PRICE_LIST_ITEM", item.id, "item", null,
                itemSummary(item), "CREATE");
            return toItemDto(item, safeSkuInfo(tenantId, List.of(item)).get(item.skuId));
        });
    }

    public PriceListItemDto updateItem(UUID tenantId, UUID actorId, UUID priceListId, UUID itemId,
                                       UpdatePriceListItemRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PRICE_LIST_ITEM_UPDATE");
            CrmPriceList list = requireList(tenantId, priceListId);
            CrmPriceListItem item = items.find(
                "tenantId = ?1 and priceListId = ?2 and id = ?3", tenantId, list.id, itemId)
                .firstResult();
            if (item == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_PRICE_LIST_ITEM_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.ITEM_ID, itemId.toString()));
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            String newUom = req.uomCode() == null ? item.uomCode
                : CrmPriceResolver.normalizeUom(req.uomCode());
            BigDecimal newMinQty = req.minQty() == null ? item.minQty : CrmSupport.qty(req.minQty());
            if (newMinQty == null || newMinQty.signum() <= 0) {
                throw CrmSupport.validation("min_qty", "VALIDATION_MIN_VALUE", Map.of("min", 0));
            }
            BigDecimal newUnitPrice = req.unitPrice() == null ? item.unitPrice
                : CrmSupport.money(req.unitPrice());
            if (newUnitPrice == null || newUnitPrice.signum() < 0) {
                throw CrmSupport.validation("unit_price", "VALIDATION_MIN_VALUE", Map.of("min", 0));
            }
            BigDecimal newDiscount = req.discountPct() == null ? item.discountPct
                : CrmSupport.rate(req.discountPct());
            validateDiscount(newDiscount);
            boolean keyChanged = !Objects.equals(newUom, item.uomCode)
                || newMinQty.compareTo(item.minQty == null ? BigDecimal.ONE : item.minQty) != 0;
            if (keyChanged) {
                ensureUniqueItem(tenantId, list.id, item.skuId, newUom, newMinQty, item.id);
            }
            changes.add(new CrmAuditService.Change("uom_code", item.uomCode, newUom));
            changes.add(new CrmAuditService.Change("unit_price", item.unitPrice, newUnitPrice));
            changes.add(new CrmAuditService.Change("min_qty", item.minQty, newMinQty));
            changes.add(new CrmAuditService.Change("discount_pct", item.discountPct, newDiscount));
            item.uomCode = newUom;
            item.minQty = newMinQty;
            item.unitPrice = newUnitPrice;
            item.discountPct = newDiscount;
            item.updatedBy = actorId;
            item.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "PRICE_LIST_ITEM", item.id, "UPDATE", changes);
            return toItemDto(item, safeSkuInfo(tenantId, List.of(item)).get(item.skuId));
        });
    }

    public DeletedDto deleteItem(UUID tenantId, UUID actorId, UUID priceListId, UUID itemId) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PRICE_LIST_ITEM_DELETE");
            CrmPriceList list = requireList(tenantId, priceListId);
            CrmPriceListItem item = items.find(
                "tenantId = ?1 and priceListId = ?2 and id = ?3", tenantId, list.id, itemId)
                .firstResult();
            if (item != null) {
                audit.recordDiff(tenantId, actorId, "PRICE_LIST_ITEM", item.id, "deleted",
                    itemSummary(item), null, "DELETE");
                items.delete(item);
            }
            return new DeletedDto(itemId, true);
        });
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    public CrmPriceList requireList(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_PRICE_LIST_NOT_FOUND, Map.of());
        }
        CrmPriceList list = priceLists.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (list == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_PRICE_LIST_NOT_FOUND,
                Map.of(CrmResponseKey.Json.PRICE_LIST_ID, id.toString()));
        }
        return list;
    }

    private void validateApplicability(UUID tenantId, PriceListAppliesTo appliesTo, UUID customerId,
                                       String tier, UUID branchId) {
        switch (appliesTo) {
            case CUSTOMER -> {
                if (customerId == null) {
                    throw CrmSupport.validation("customer_id", "VALIDATION_REQUIRED", Map.of());
                }
                if (accounts.count("tenantId = ?1 and id = ?2", tenantId, customerId) == 0) {
                    throw CrmSupport.validation("customer_id", "VALIDATION_NOT_FOUND", Map.of());
                }
            }
            case TIER -> {
                if (tier == null || tier.isBlank()) {
                    throw CrmSupport.validation("tier", "VALIDATION_REQUIRED", Map.of());
                }
            }
            case BRANCH -> {
                if (branchId == null) {
                    throw CrmSupport.validation("branch_id", "VALIDATION_REQUIRED", Map.of());
                }
                if (ctx.findBranch(branchId).isEmpty()) {
                    throw CrmSupport.validation("branch_id", "CRM_BRANCH_NOT_FOUND",
                        Map.of("branch_id", branchId.toString()));
                }
            }
            case STANDARD -> { }
        }
    }

    private static void validateDates(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw CrmSupport.validation("valid_to", "VALIDATION_INVALID", Map.of());
        }
    }

    private static void validateDiscount(BigDecimal discountPct) {
        if (discountPct == null) {
            return;
        }
        if (discountPct.signum() < 0) {
            throw CrmSupport.validation("discount_pct", "VALIDATION_MIN_VALUE", Map.of("min", 0));
        }
        if (discountPct.compareTo(new BigDecimal("100")) > 0) {
            throw CrmSupport.validation("discount_pct", "VALIDATION_MAX_VALUE", Map.of("max", 100));
        }
    }

    private void ensureUniqueItem(UUID tenantId, UUID priceListId, UUID skuId, String uomCode,
                                  BigDecimal minQty, UUID excludeId) {
        for (CrmPriceListItem other : items.find(
                "tenantId = ?1 and priceListId = ?2 and skuId = ?3", tenantId, priceListId,
                skuId).list()) {
            if (excludeId != null && excludeId.equals(other.id)) {
                continue;
            }
            boolean sameUom = (other.uomCode == null && uomCode == null)
                || (other.uomCode != null && other.uomCode.equalsIgnoreCase(uomCode));
            BigDecimal otherMin = other.minQty == null ? BigDecimal.ONE : other.minQty;
            if (sameUom && otherMin.compareTo(minQty) == 0) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(CrmResponseKey.Json.PRICE_LIST_ID, priceListId.toString());
                params.put(CrmResponseKey.Json.SKU_ID, skuId.toString());
                throw CrmSupport.conflict(CrmErrorCode.CRM_PRICE_LIST_ITEM_DUPLICATE, params);
            }
        }
    }

    private static PriceListDto toDto(CrmPriceList l) {
        return new PriceListDto(l.id, l.code, l.name,
            l.appliesTo == null ? null : l.appliesTo.name(), l.customerId, l.tier, l.branchId,
            l.currencyCode, l.validFrom, l.validTo, l.priority, l.isActive, l.createdAt,
            l.updatedAt);
    }

    private Map<UUID, CrmInventorySupport.SkuInfo> safeSkuInfo(UUID tenantId,
                                                               List<CrmPriceListItem> rows) {
        List<UUID> skuIds = new ArrayList<>();
        for (CrmPriceListItem row : rows) {
            if (row.skuId != null && !skuIds.contains(row.skuId)) {
                skuIds.add(row.skuId);
            }
        }
        if (skuIds.isEmpty()) {
            return Map.of();
        }
        try {
            return inventory.skuInfoByIds(tenantId, skuIds);
        } catch (RuntimeException e) {
            // Inventory module disabled/unavailable: keep price list readable,
            // sku_code/sku_name stay null instead of failing the list.
            return Map.of();
        }
    }

    private static PriceListItemDto toItemDto(CrmPriceListItem i, CrmInventorySupport.SkuInfo info) {
        return new PriceListItemDto(i.id, i.priceListId, i.skuId,
            info == null ? null : info.skuCode(), info == null ? null : info.skuName(), i.uomCode,
            i.unitPrice, i.minQty, i.discountPct, i.createdAt, i.updatedAt);
    }

    private static Map<String, Object> summary(CrmPriceList l) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.CODE, l.code);
        map.put(CrmResponseKey.Json.NAME, l.name);
        map.put(CrmResponseKey.Json.APPLIES_TO,
            l.appliesTo == null ? null : l.appliesTo.name());
        map.put(CrmResponseKey.Json.PRIORITY, l.priority);
        return map;
    }

    private static Map<String, Object> itemSummary(CrmPriceListItem i) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.SKU_ID, i.skuId == null ? null : i.skuId.toString());
        map.put(CrmResponseKey.Json.UOM_CODE, i.uomCode);
        map.put(CrmResponseKey.Json.UNIT_PRICE, i.unitPrice);
        map.put(CrmResponseKey.Json.MIN_QTY, i.minQty);
        return map;
    }
}
