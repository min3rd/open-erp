package com.vn9melody.openerp.plugins.organization.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.organization.entity.OrgBranch;
import com.vn9melody.openerp.plugins.organization.entity.OrgDepartment;
import com.vn9melody.openerp.plugins.organization.repository.OrgBranchRepository;
import com.vn9melody.openerp.plugins.organization.repository.OrgDepartmentRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In-process implementation of {@link OrganizationDirectoryPort}
 * (Sprint 22 / ADR-S22-002 §2.5.2 X1, X6). Reads the organization module's own
 * entities through {@code pu-org-structure}; no cross-module view/schema
 * access. Tenant comes from the authenticated {@code TenantContext} and the
 * module fails closed when disabled for the tenant.
 */
@ApplicationScoped
public class OrganizationDirectoryPortImpl implements OrganizationDirectoryPort {

    private static final int MAX_PAGE_SIZE = 1000;

    @Inject
    @PersistenceUnit("pu-org-structure")
    OrgBranchRepository branches;

    @Inject
    @PersistenceUnit("pu-org-structure")
    OrgDepartmentRepository departments;

    @Inject
    TenantContext context;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    public PageResult<BranchView> listBranches(String status, int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        boolean hasStatus = status != null && !status.isBlank();
        String filter = "tenantId = ?1" + (hasStatus ? " and status = ?2" : "")
                + " order by isDefault desc, code asc";
        PanacheQuery<OrgBranch> query = hasStatus
                ? branches.find(filter, tenantId, status)
                : branches.find(filter, tenantId);
        long total = query.count();
        List<BranchView> items = query.page(resolvedPage, resolvedSize).list().stream()
                .map(this::toView)
                .toList();
        return PageResult.of(items, resolvedPage, resolvedSize, total);
    }

    @Override
    public PageResult<DepartmentView> listDepartments(String status, int page, int size) {
        requireActive();
        UUID tenantId = requireTenant();
        int resolvedPage = Math.max(0, page);
        int resolvedSize = resolveSize(size);
        boolean hasStatus = status != null && !status.isBlank();
        String filter = "tenantId = ?1" + (hasStatus ? " and status = ?2" : "")
                + " order by code asc";
        PanacheQuery<OrgDepartment> query = hasStatus
                ? departments.find(filter, tenantId, status)
                : departments.find(filter, tenantId);
        long total = query.count();
        List<DepartmentView> items = query.page(resolvedPage, resolvedSize).list().stream()
                .map(this::toView)
                .toList();
        return PageResult.of(items, resolvedPage, resolvedSize, total);
    }

    private BranchView toView(OrgBranch branch) {
        return new BranchView(branch.id, branch.code, branch.name, branch.phone, branch.address,
                branch.isDefault, branch.status, branch.createdAt, branch.updatedAt);
    }

    private DepartmentView toView(OrgDepartment department) {
        return new DepartmentView(department.id, department.branchId, department.parentId,
                department.code, department.name, department.managerUserId, department.status,
                department.createdAt, department.updatedAt);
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
                && !moduleStatus.get().isActive("org-structure")) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                    "Module is disabled for this tenant.",
                    Map.of(com.vn9melody.openerp.plugin.sdk.api.ResponseKey.MODULE.getKey(), "org-structure"));
        }
    }

    private static int resolveSize(int size) {
        return size <= 0 ? 50 : Math.min(size, MAX_PAGE_SIZE);
    }
}
