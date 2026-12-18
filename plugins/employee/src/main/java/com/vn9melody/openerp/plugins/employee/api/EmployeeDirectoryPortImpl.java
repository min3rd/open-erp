package com.vn9melody.openerp.plugins.employee.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeAssignmentEntity;
import com.vn9melody.openerp.plugins.employee.entity.EmployeeEntity;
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
 * In-process implementation of {@link EmployeeDirectoryPort}
 * (Sprint 22 / ADR-S22-002 §2.5.2 X2, X6). Typed JPQL over the employee
 * module's own entities on {@code pu-employee}; no cross-plugin view access.
 */
@ApplicationScoped
public class EmployeeDirectoryPortImpl implements EmployeeDirectoryPort {

    private static final int MAX_PAGE_SIZE = 1000;

    @Inject
    @PersistenceUnit("pu-employee")
    EntityManager entityManager;

    @Inject
    TenantContext context;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    public Optional<EmployeeIdentityView> findIdentity(UUID employeeId) {
        requireActive();
        UUID tenantId = requireTenant();
        List<EmployeeEntity> rows = entityManager.createQuery(
                "SELECT e FROM EmployeeEntity e WHERE e.tenantId = :tid AND e.id = :id",
                EmployeeEntity.class)
                .setParameter("tid", tenantId)
                .setParameter("id", employeeId)
                .setMaxResults(1)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(toIdentity(rows.get(0)));
    }

    @Override
    public PageResult<EmployeeIdentityView> listIdentities(String status, int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        boolean hasStatus = status != null && !status.isBlank();
        String where = " WHERE e.tenantId = :tid" + (hasStatus ? " AND e.status = :status" : "");
        Query data = entityManager.createQuery(
                "SELECT e FROM EmployeeEntity e" + where + " ORDER BY e.employeeCode ASC",
                EmployeeEntity.class);
        Query count = entityManager.createQuery(
                "SELECT COUNT(e) FROM EmployeeEntity e" + where, Long.class);
        data.setParameter("tid", tenantId);
        count.setParameter("tid", tenantId);
        if (hasStatus) {
            data.setParameter("status", status);
            count.setParameter("status", status);
        }
        data.setFirstResult(resolvedPage * resolvedSize);
        data.setMaxResults(resolvedSize);
        @SuppressWarnings("unchecked")
        List<EmployeeEntity> rows = data.getResultList();
        long total = ((Number) count.getSingleResult()).longValue();
        List<EmployeeIdentityView> items = rows.stream().map(this::toIdentity).toList();
        return PageResult.of(items, resolvedPage, resolvedSize, total);
    }

    @Override
    public Optional<EmployeeIdentityView> findIdentityByUserId(UUID userId) {
        requireActive();
        UUID tenantId = requireTenant();
        List<EmployeeEntity> rows = entityManager.createQuery(
                "SELECT e FROM EmployeeEntity e WHERE e.tenantId = :tid AND e.userId = :uid",
                EmployeeEntity.class)
                .setParameter("tid", tenantId)
                .setParameter("uid", userId)
                .setMaxResults(1)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(toIdentity(rows.get(0)));
    }

    @Override
    public Optional<EmployeeIdentityView> findIdentityByCode(String employeeCode) {
        requireActive();
        UUID tenantId = requireTenant();
        if (employeeCode == null || employeeCode.isBlank()) {
            return Optional.empty();
        }
        List<EmployeeEntity> rows = entityManager.createQuery(
                "SELECT e FROM EmployeeEntity e WHERE e.tenantId = :tid"
                        + " AND LOWER(e.employeeCode) = LOWER(:code)",
                EmployeeEntity.class)
                .setParameter("tid", tenantId)
                .setParameter("code", employeeCode.trim())
                .setMaxResults(1)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(toIdentity(rows.get(0)));
    }

    @Override
    public PageResult<EmployeeAssignmentView> listAssignments(UUID employeeId, int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        String where = " WHERE e.tenantId = :tid"
                + (employeeId != null ? " AND e.employeeId = :empId" : "");
        Query data = entityManager.createQuery(
                "SELECT e FROM EmployeeAssignmentEntity e" + where
                        + " ORDER BY e.isPrimary DESC, e.validFrom DESC",
                EmployeeAssignmentEntity.class);
        Query count = entityManager.createQuery(
                "SELECT COUNT(e) FROM EmployeeAssignmentEntity e" + where, Long.class);
        data.setParameter("tid", tenantId);
        count.setParameter("tid", tenantId);
        if (employeeId != null) {
            data.setParameter("empId", employeeId);
            count.setParameter("empId", employeeId);
        }
        data.setFirstResult(resolvedPage * resolvedSize);
        data.setMaxResults(resolvedSize);
        @SuppressWarnings("unchecked")
        List<EmployeeAssignmentEntity> rows = data.getResultList();
        long total = ((Number) count.getSingleResult()).longValue();
        List<EmployeeAssignmentView> items = rows.stream().map(this::toAssignment).toList();
        return PageResult.of(items, resolvedPage, resolvedSize, total);
    }

    @Override
    public Optional<EmployeeProfileView> findProfile(UUID employeeId) {
        requireActive();
        UUID tenantId = requireTenant();
        List<EmployeeEntity> rows = entityManager.createQuery(
                "SELECT e FROM EmployeeEntity e WHERE e.tenantId = :tid AND e.id = :id",
                EmployeeEntity.class)
                .setParameter("tid", tenantId)
                .setParameter("id", employeeId)
                .setMaxResults(1)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(toProfile(rows.get(0)));
    }

    @Override
    public PageResult<EmployeeProfileView> listProfiles(String status, int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        boolean hasStatus = status != null && !status.isBlank();
        String where = " WHERE e.tenantId = :tid" + (hasStatus ? " AND e.status = :status" : "");
        Query data = entityManager.createQuery(
                "SELECT e FROM EmployeeEntity e" + where + " ORDER BY e.employeeCode ASC",
                EmployeeEntity.class);
        Query count = entityManager.createQuery(
                "SELECT COUNT(e) FROM EmployeeEntity e" + where, Long.class);
        data.setParameter("tid", tenantId);
        count.setParameter("tid", tenantId);
        if (hasStatus) {
            data.setParameter("status", status);
            count.setParameter("status", status);
        }
        data.setFirstResult(resolvedPage * resolvedSize);
        data.setMaxResults(resolvedSize);
        @SuppressWarnings("unchecked")
        List<EmployeeEntity> rows = data.getResultList();
        long total = ((Number) count.getSingleResult()).longValue();
        List<EmployeeProfileView> items = rows.stream().map(this::toProfile).toList();
        return PageResult.of(items, resolvedPage, resolvedSize, total);
    }

    private EmployeeIdentityView toIdentity(EmployeeEntity e) {
        return new EmployeeIdentityView(e.id, e.employeeCode, e.fullName, e.userId, e.status,
                e.employeeType, e.exitDate, e.updatedAt);
    }

    private EmployeeAssignmentView toAssignment(EmployeeAssignmentEntity e) {
        return new EmployeeAssignmentView(e.id, e.employeeId, e.branchId, e.departmentId,
                e.jobTitle, e.managerEmployeeId, e.isPrimary, e.validFrom, e.validTo, e.status,
                e.updatedAt);
    }

    private EmployeeProfileView toProfile(EmployeeEntity e) {
        return new EmployeeProfileView(e.id, e.employeeCode, e.userId, e.status, e.employeeType,
                e.fullName, e.dateOfBirth, e.gender, e.nationality, e.maritalStatus, e.nationalId,
                e.nationalIdIssueDate, e.nationalIdIssuePlace, e.taxCode, e.socialInsuranceNo,
                e.healthInsuranceNo, e.personalEmail, e.workEmail, e.phone, e.currentAddress,
                e.permanentAddress, e.emergencyContactName, e.emergencyContactRelationship,
                e.emergencyContactPhone, e.educationLevel, e.school, e.major, e.graduationYear,
                e.exitDate, e.exitReason, e.createdAt, e.updatedAt);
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
                && !moduleStatus.get().isActive("employee")) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(com.vn9melody.openerp.plugin.sdk.api.ResponseKey.MODULE.getKey(), "employee"));
        }
    }

    private static int resolveSize(int size) {
        return size <= 0 ? 50 : Math.min(size, MAX_PAGE_SIZE);
    }
}
