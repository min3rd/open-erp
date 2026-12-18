package com.vn9melody.openerp.plugins.catalog.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.port.CatalogQueryPort;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogItem;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogType;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-process implementation of {@link CatalogQueryPort}
 * (Sprint 22 / ADR-S22-002 §2.5.2 X4). Typed JPQL over the catalog module's
 * own entities on {@code pu-catalog}; replaces {@code api_catalog_type_v} /
 * {@code api_catalog_item_v} view reads for form renderer options.
 */
@ApplicationScoped
public class CatalogQueryPortImpl implements CatalogQueryPort {

    private static final int MAX_PAGE_SIZE = 1000;

    @Inject
    @PersistenceUnit("pu-catalog")
    EntityManager entityManager;

    @Inject
    TenantContext context;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    public List<CatalogTypeRef> listVisibleTypes() {
        requireActive();
        UUID tenantId = requireTenant();
        List<CatalogType> rows = entityManager.createQuery(
                "SELECT t FROM CatalogType t WHERE (t.tenantId IS NULL OR t.tenantId = :tid)"
                        + " ORDER BY t.code ASC",
                CatalogType.class)
                .setParameter("tid", tenantId)
                .getResultList();
        return rows.stream().map(this::toTypeRef).toList();
    }

    @Override
    public Optional<CatalogTypeRef> findVisibleTypeByCode(String code) {
        requireActive();
        UUID tenantId = requireTenant();
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        List<CatalogType> rows = entityManager.createQuery(
                "SELECT t FROM CatalogType t WHERE (t.tenantId IS NULL OR t.tenantId = :tid)"
                        + " AND t.code = :code ORDER BY t.tenantId ASC",
                CatalogType.class)
                .setParameter("tid", tenantId)
                .setParameter("code", code.trim())
                .getResultList();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        CatalogType chosen = rows.stream()
                .filter(row -> row.tenantId != null)
                .findFirst()
                .orElse(rows.get(0));
        return Optional.of(toTypeRef(chosen));
    }

    @Override
    public PageResult<CatalogItemOption> listItemsByType(UUID typeId, String status, Instant asOf,
                                                         String q, int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        if (typeId == null) {
            return PageResult.empty(resolvedPage, resolvedSize);
        }
        StringBuilder where = new StringBuilder(
                " WHERE (t.tenantId IS NULL OR t.tenantId = :tid) AND t.typeId = :typeId");
        if (status != null && !status.isBlank()) {
            where.append(" AND t.status = :status");
        }
        if (asOf != null) {
            where.append(" AND t.validFrom <= :asOf AND (t.validTo IS NULL OR t.validTo > :asOf)");
        }
        if (q != null && !q.isBlank()) {
            where.append(" AND (LOWER(t.code) LIKE LOWER(:q) OR LOWER(t.name) LIKE LOWER(:q))");
        }
        Query data = entityManager.createQuery(
                "SELECT t FROM CatalogItem t" + where + " ORDER BY t.sortOrder ASC, t.code ASC",
                CatalogItem.class);
        Query count = entityManager.createQuery("SELECT COUNT(t) FROM CatalogItem t" + where,
                Long.class);
        data.setParameter("tid", tenantId);
        count.setParameter("tid", tenantId);
        data.setParameter("typeId", typeId);
        count.setParameter("typeId", typeId);
        if (status != null && !status.isBlank()) {
            try {
                CatalogStatus statusValue = CatalogStatus.valueOf(status.trim());
                data.setParameter("status", statusValue);
                count.setParameter("status", statusValue);
            } catch (IllegalArgumentException invalid) {
                return PageResult.empty(resolvedPage, resolvedSize);
            }
        }
        if (asOf != null) {
            data.setParameter("asOf", asOf);
            count.setParameter("asOf", asOf);
        }
        if (q != null && !q.isBlank()) {
            String pattern = "%" + q.trim() + "%";
            data.setParameter("q", pattern);
            count.setParameter("q", pattern);
        }
        data.setFirstResult(resolvedPage * resolvedSize);
        data.setMaxResults(resolvedSize);
        @SuppressWarnings("unchecked")
        List<CatalogItem> rows = data.getResultList();
        long total = ((Number) count.getSingleResult()).longValue();
        List<CatalogItemOption> items = rows.stream().map(this::toItemOption).toList();
        return PageResult.of(items, resolvedPage, resolvedSize, total);
    }

    private CatalogTypeRef toTypeRef(CatalogType t) {
        return new CatalogTypeRef(t.id, t.tenantId, t.code, t.nameKey,
                t.status == null ? null : t.status.name());
    }

    private CatalogItemOption toItemOption(CatalogItem item) {
        return new CatalogItemOption(item.id, item.tenantId, item.typeId, item.code, item.name,
                item.nameEn, item.status == null ? null : item.status.name(), item.sortOrder,
                item.validFrom, item.validTo);
    }

    private UUID requireTenant() {
        UUID tenantId = context == null ? null : context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
        return tenantId;
    }

    private void requireActive() {
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive("catalog")) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(com.vn9melody.openerp.plugin.sdk.api.ResponseKey.MODULE.getKey(), "catalog"));
        }
    }

    private static int resolveSize(int size) {
        return size <= 0 ? 50 : Math.min(size, MAX_PAGE_SIZE);
    }
}
