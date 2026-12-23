package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmPriceList;
import com.vn9melody.openerp.plugins.crm.entity.CrmPriceListItem;
import com.vn9melody.openerp.plugins.crm.enums.PriceListAppliesTo;
import com.vn9melody.openerp.plugins.crm.repository.CrmPriceListItemRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPriceListRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Price list priority resolution (AC-07; DES-API §5.5–§5.6): account-specific
 * list first, then CUSTOMER > TIER > BRANCH > STANDARD, lower priority value
 * wins, then latest valid_from and code; quantity breaks pick the highest
 * min_qty not exceeding the requested quantity.
 */
@ApplicationScoped
public class CrmPriceResolver {

    @Inject
    @PersistenceUnit("pu-crm")
    CrmPriceListRepository priceLists;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPriceListItemRepository items;

    public record ResolvedPrice(UUID priceListId, BigDecimal unitPrice, BigDecimal discountPct,
                                boolean found) {
        public static ResolvedPrice notFound() {
            return new ResolvedPrice(null, null, null, false);
        }
    }

    public ResolvedPrice resolve(UUID tenantId, CrmAccount account, UUID explicitPriceListId,
                                 UUID skuId, String uomCode, BigDecimal qty, LocalDate onDate) {
        if (skuId == null) {
            return ResolvedPrice.notFound();
        }
        LocalDate date = onDate == null ? LocalDate.now() : onDate;
        BigDecimal quantity = qty == null || qty.signum() <= 0 ? BigDecimal.ONE : qty;
        if (explicitPriceListId != null) {
            CrmPriceList list = priceLists.find("tenantId = ?1 and id = ?2", tenantId,
                explicitPriceListId).firstResult();
            if (list == null) {
                return ResolvedPrice.notFound();
            }
            return itemFor(tenantId, list, skuId, uomCode, quantity);
        }
        List<CrmPriceList> candidates = new ArrayList<>();
        for (CrmPriceList list : priceLists.find("tenantId = ?1 and isActive = true", tenantId).list()) {
            if (!applies(list, account)) {
                continue;
            }
            if (list.validFrom != null && date.isBefore(list.validFrom)) {
                continue;
            }
            if (list.validTo != null && date.isAfter(list.validTo)) {
                continue;
            }
            candidates.add(list);
        }
        candidates.sort(Comparator
            .comparingInt((CrmPriceList list) -> account != null && account.priceListId != null
                && account.priceListId.equals(list.id) ? -1 : specificity(list.appliesTo))
            .thenComparingInt(list -> list.priority == null ? 100 : list.priority)
            .thenComparing((CrmPriceList list) -> list.validFrom,
                Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(list -> list.code == null ? "" : list.code));
        for (CrmPriceList list : candidates) {
            ResolvedPrice resolved = itemFor(tenantId, list, skuId, uomCode, quantity);
            if (resolved.found()) {
                return resolved;
            }
        }
        return ResolvedPrice.notFound();
    }

    private ResolvedPrice itemFor(UUID tenantId, CrmPriceList list, UUID skuId, String uomCode,
                                  BigDecimal qty) {
        List<CrmPriceListItem> rows = items.find(
            "tenantId = ?1 and priceListId = ?2 and skuId = ?3", tenantId, list.id, skuId).list();
        CrmPriceListItem best = null;
        for (CrmPriceListItem row : rows) {
            BigDecimal minQty = row.minQty == null ? BigDecimal.ONE : row.minQty;
            if (minQty.compareTo(qty) > 0) {
                continue;
            }
            if (!uomMatches(row.uomCode, uomCode)) {
                continue;
            }
            if (best == null || compareItem(row, best, uomCode) > 0) {
                best = row;
            }
        }
        if (best == null) {
            return ResolvedPrice.notFound();
        }
        return new ResolvedPrice(list.id, best.unitPrice, best.discountPct, true);
    }

    private static int compareItem(CrmPriceListItem candidate, CrmPriceListItem current,
                                   String requestedUom) {
        BigDecimal candidateMin = candidate.minQty == null ? BigDecimal.ONE : candidate.minQty;
        BigDecimal currentMin = current.minQty == null ? BigDecimal.ONE : current.minQty;
        int cmp = candidateMin.compareTo(currentMin);
        if (cmp != 0) {
            return cmp;
        }
        boolean candidateExact = requestedUom != null && candidate.uomCode != null
            && candidate.uomCode.equalsIgnoreCase(requestedUom);
        boolean currentExact = requestedUom != null && current.uomCode != null
            && current.uomCode.equalsIgnoreCase(requestedUom);
        if (candidateExact != currentExact) {
            return candidateExact ? 1 : -1;
        }
        return 0;
    }

    private static boolean uomMatches(String itemUom, String requestedUom) {
        if (requestedUom == null || requestedUom.isBlank()) {
            return true;
        }
        if (itemUom == null || itemUom.isBlank()) {
            return true;
        }
        return itemUom.trim().equalsIgnoreCase(requestedUom.trim());
    }

    private static boolean applies(CrmPriceList list, CrmAccount account) {
        if (list.appliesTo == null) {
            return false;
        }
        if (list.appliesTo == PriceListAppliesTo.STANDARD) {
            return true;
        }
        if (account == null) {
            return false;
        }
        return switch (list.appliesTo) {
            case CUSTOMER -> list.customerId != null && list.customerId.equals(account.id);
            case TIER -> list.tier != null && account.tier != null
                && list.tier.trim().equalsIgnoreCase(account.tier.trim());
            case BRANCH -> list.branchId != null && list.branchId.equals(account.branchId);
            case STANDARD -> true;
        };
    }

    private static int specificity(PriceListAppliesTo appliesTo) {
        if (appliesTo == null) {
            return 9;
        }
        return switch (appliesTo) {
            case CUSTOMER -> 0;
            case TIER -> 1;
            case BRANCH -> 2;
            case STANDARD -> 3;
        };
    }

    public static String normalizeUom(String uomCode) {
        String value = CrmSupport.trimToNull(uomCode);
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }
}
