package com.vn9melody.openerp.plugins.workflow.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.port.WorkflowInstanceQueryPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.workflow.entity.WorkflowInstanceEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In-process implementation of {@link WorkflowInstanceQueryPort}
 * (Sprint 22 / ADR-S22-002 §2.5.2 X3, X6). Typed JPQL over
 * {@code plg_workflow_instances} on {@code pu-workflow}; replaces the
 * {@code api_workflow_instance_v} view read.
 */
@ApplicationScoped
public class WorkflowInstanceQueryPortImpl implements WorkflowInstanceQueryPort {

    private static final int MAX_PAGE_SIZE = 1000;

    @Inject
    @PersistenceUnit("pu-workflow")
    EntityManager entityManager;

    @Inject
    TenantContext context;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    public PageResult<WorkflowInstanceView> listInstances(UUID id, UUID definitionId,
                                                          String sourceRef, String status,
                                                          int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        StringBuilder where = new StringBuilder(" WHERE e.tenantId = :tid");
        if (id != null) {
            where.append(" AND e.id = :id");
        }
        if (definitionId != null) {
            where.append(" AND e.definitionId = :definitionId");
        }
        if (status != null && !status.isBlank()) {
            where.append(" AND e.status = :status");
        }
        String base = " FROM WorkflowInstanceEntity e" + where;
        if (sourceRef == null || sourceRef.isBlank()) {
            Query data = entityManager.createQuery(
                    "SELECT e" + base + " ORDER BY e.createdAt DESC", WorkflowInstanceEntity.class);
            Query count = entityManager.createQuery("SELECT COUNT(e)" + base, Long.class);
            bindFilters(data, tenantId, id, definitionId, status);
            bindFilters(count, tenantId, id, definitionId, status);
            data.setFirstResult(resolvedPage * resolvedSize);
            data.setMaxResults(resolvedSize);
            @SuppressWarnings("unchecked")
            List<WorkflowInstanceEntity> rows = data.getResultList();
            long total = ((Number) count.getSingleResult()).longValue();
            List<WorkflowInstanceView> items = rows.stream().map(this::toView).toList();
            return PageResult.of(items, resolvedPage, resolvedSize, total);
        }
        Query all = entityManager.createQuery(
                "SELECT e" + base + " ORDER BY e.createdAt DESC", WorkflowInstanceEntity.class);
        bindFilters(all, tenantId, id, definitionId, status);
        @SuppressWarnings("unchecked")
        List<WorkflowInstanceEntity> candidates = all.getResultList();
        List<WorkflowInstanceEntity> matched = new ArrayList<>();
        String ref = sourceRef.trim();
        for (WorkflowInstanceEntity row : candidates) {
            if (matchesSourceRef(row.sourceRef, ref)) {
                matched.add(row);
            }
        }
        int from = Math.min(matched.size(), resolvedPage * resolvedSize);
        int to = Math.min(matched.size(), from + resolvedSize);
        List<WorkflowInstanceView> items = matched.subList(from, to).stream()
                .map(this::toView)
                .toList();
        return PageResult.of(items, resolvedPage, resolvedSize, matched.size());
    }

    private void bindFilters(Query query, UUID tenantId, UUID id, UUID definitionId, String status) {
        query.setParameter("tid", tenantId);
        if (id != null) {
            query.setParameter("id", id);
        }
        if (definitionId != null) {
            query.setParameter("definitionId", definitionId);
        }
        if (status != null && !status.isBlank()) {
            query.setParameter("status", status);
        }
    }

    private boolean matchesSourceRef(String raw, String ref) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        if (raw.trim().equals(ref)) {
            return true;
        }
        try {
            var node = objectMapper.readTree(raw);
            if (node.isObject() && node.hasNonNull("aggregate_id")) {
                return ref.equals(node.get("aggregate_id").asText());
            }
        } catch (Exception ignored) {
            // not JSON: textual match already checked above
        }
        return false;
    }

    private WorkflowInstanceView toView(WorkflowInstanceEntity e) {
        return new WorkflowInstanceView(e.id, e.definitionId, e.definitionVersion, e.status,
                e.outcome, e.triggerType, decodeJson(e.sourceRef), e.initiatedBy, e.createdAt,
                e.completedAt);
    }

    private Object decodeJson(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(value, Object.class);
        } catch (Exception e) {
            return value;
        }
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
                && !moduleStatus.get().isActive("workflow")) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(com.vn9melody.openerp.plugin.sdk.api.ResponseKey.MODULE.getKey(), "workflow"));
        }
    }

    private static int resolveSize(int size) {
        return size <= 0 ? 50 : Math.min(size, MAX_PAGE_SIZE);
    }
}
