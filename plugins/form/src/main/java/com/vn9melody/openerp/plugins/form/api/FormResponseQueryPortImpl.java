package com.vn9melody.openerp.plugins.form.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.port.FormResponseQueryPort;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.form.entity.FormFileEntity;
import com.vn9melody.openerp.plugins.form.entity.FormResponseEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-process implementation of {@link FormResponseQueryPort}
 * (Sprint 22 / ADR-S22-002 §2.5.2 X3, X6). Typed JPQL over the form module's
 * own entities on {@code pu-form}; replaces {@code api_form_response_v} /
 * {@code api_form_file_v} view reads.
 */
@ApplicationScoped
public class FormResponseQueryPortImpl implements FormResponseQueryPort {

    private static final int MAX_PAGE_SIZE = 1000;

    @Inject
    @PersistenceUnit("pu-form")
    EntityManager entityManager;

    @Inject
    TenantContext context;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    public Optional<FormResponseView> findResponse(UUID responseId) {
        requireActive();
        UUID tenantId = requireTenant();
        List<FormResponseEntity> rows = entityManager.createQuery(
                "SELECT e FROM FormResponseEntity e WHERE e.tenantId = :tid AND e.id = :id",
                FormResponseEntity.class)
                .setParameter("tid", tenantId)
                .setParameter("id", responseId)
                .setMaxResults(1)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(toView(rows.get(0)));
    }

    @Override
    public PageResult<FormResponseView> listResponses(UUID formId, int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        String where = " WHERE e.tenantId = :tid" + (formId != null ? " AND e.formId = :formId" : "");
        Query data = entityManager.createQuery(
                "SELECT e FROM FormResponseEntity e" + where + " ORDER BY e.submittedAt DESC",
                FormResponseEntity.class);
        Query count = entityManager.createQuery(
                "SELECT COUNT(e) FROM FormResponseEntity e" + where, Long.class);
        data.setParameter("tid", tenantId);
        count.setParameter("tid", tenantId);
        if (formId != null) {
            data.setParameter("formId", formId);
            count.setParameter("formId", formId);
        }
        data.setFirstResult(resolvedPage * resolvedSize);
        data.setMaxResults(resolvedSize);
        @SuppressWarnings("unchecked")
        List<FormResponseEntity> rows = data.getResultList();
        long total = ((Number) count.getSingleResult()).longValue();
        List<FormResponseView> items = rows.stream().map(this::toView).toList();
        return PageResult.of(items, resolvedPage, resolvedSize, total);
    }

    @Override
    public Optional<FormFileView> findFile(UUID fileId) {
        requireActive();
        UUID tenantId = requireTenant();
        List<FormFileEntity> rows = entityManager.createQuery(
                "SELECT e FROM FormFileEntity e WHERE e.tenantId = :tid AND e.id = :id",
                FormFileEntity.class)
                .setParameter("tid", tenantId)
                .setParameter("id", fileId)
                .setMaxResults(1)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(toView(rows.get(0)));
    }

    @Override
    public PageResult<FormFileView> listFiles(UUID responseId, UUID formId, int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        StringBuilder where = new StringBuilder(" WHERE e.tenantId = :tid");
        if (responseId != null) {
            where.append(" AND e.responseId = :responseId");
        }
        if (formId != null) {
            where.append(" AND e.formId = :formId");
        }
        Query data = entityManager.createQuery(
                "SELECT e FROM FormFileEntity e" + where + " ORDER BY e.createdAt DESC",
                FormFileEntity.class);
        Query count = entityManager.createQuery(
                "SELECT COUNT(e) FROM FormFileEntity e" + where, Long.class);
        data.setParameter("tid", tenantId);
        count.setParameter("tid", tenantId);
        if (responseId != null) {
            data.setParameter("responseId", responseId);
            count.setParameter("responseId", responseId);
        }
        if (formId != null) {
            data.setParameter("formId", formId);
            count.setParameter("formId", formId);
        }
        data.setFirstResult(resolvedPage * resolvedSize);
        data.setMaxResults(resolvedSize);
        @SuppressWarnings("unchecked")
        List<FormFileEntity> rows = data.getResultList();
        long total = ((Number) count.getSingleResult()).longValue();
        List<FormFileView> items = rows.stream().map(this::toView).toList();
        return PageResult.of(items, resolvedPage, resolvedSize, total);
    }

    private FormResponseView toView(FormResponseEntity e) {
        return new FormResponseView(e.id, e.formId, e.formVersion, e.status, e.responderEmail,
                e.submittedByUserId, e.submittedAt, decodeJson(e.answers), e.entityWriteStatus,
                e.entityWriteError, e.entityWriteEventId);
    }

    private FormFileView toView(FormFileEntity e) {
        return new FormFileView(e.id, e.formId, e.responseId, e.storageKey, e.originalName,
                e.contentType, e.sizeBytes, e.scanStatus, e.createdAt);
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
                && !moduleStatus.get().isActive("form")) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(com.vn9melody.openerp.plugin.sdk.api.ResponseKey.MODULE.getKey(), "form"));
        }
    }

    private static int resolveSize(int size) {
        return size <= 0 ? 50 : Math.min(size, MAX_PAGE_SIZE);
    }
}
