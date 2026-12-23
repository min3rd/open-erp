package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeAssignmentView;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeIdentityView;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeProfileView;
import com.vn9melody.openerp.plugin.sdk.port.IamDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort.BranchView;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Authenticated caller context + in-process directory lookups for the CRM
 * module. Tenant/actor/roles/permissions always come from the authenticated
 * {@link TenantContext}; display helpers use the SDK directory ports (never
 * cross-module entity/repository imports).
 */
@ApplicationScoped
public class CrmContextSupport {

    private static final Logger LOG = Logger.getLogger(CrmContextSupport.class);
    public static final UUID SYSTEM_ACTOR_ID = new UUID(0L, 0L);
    private static final int DIRECTORY_PAGE_SIZE = 50;
    private static final int DIRECTORY_MAX_PAGES = 200;

    @Inject TenantContext tenantContext;
    @Inject Instance<ModuleStatusPort> moduleStatus;
    @Inject Instance<EmployeeDirectoryPort> employees;
    @Inject Instance<OrganizationDirectoryPort> organizations;
    @Inject Instance<IamDirectoryPort> iam;

    public UUID tenantId() {
        UUID tenant = null;
        try {
            tenant = tenantContext.tenantId();
        } catch (ContextNotActiveException ignored) {
            // background/job caller: resolve through the persistence tenant bridge
        }
        if (tenant == null) {
            tenant = TenantContextBridge.currentTenantId();
        }
        if (tenant == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                "Tenant context is required for this operation");
        }
        return tenant;
    }

    public UUID actorId() {
        try {
            UUID actor = tenantContext.userId();
            if (actor != null) {
                return actor;
            }
        } catch (ContextNotActiveException ignored) {
            // no request context
        }
        return SYSTEM_ACTOR_ID;
    }

    public Set<String> roles() {
        try {
            Set<String> roles = tenantContext.roleCodes();
            return roles == null ? Set.of() : roles;
        } catch (ContextNotActiveException ignored) {
            return Set.of();
        }
    }

    public Set<String> permissions() {
        try {
            Set<String> permissions = tenantContext.permissions();
            return permissions == null ? Set.of() : permissions;
        } catch (ContextNotActiveException ignored) {
            return Set.of();
        }
    }

    public Set<UUID> branchIds() {
        try {
            Set<UUID> ids = tenantContext.branchIds();
            return ids == null ? Set.of() : ids;
        } catch (ContextNotActiveException ignored) {
            return Set.of();
        }
    }

    public boolean hasPermission(String permission) {
        return permissions().contains(permission);
    }

    public boolean platform() {
        try {
            return tenantContext.platform();
        } catch (ContextNotActiveException ignored) {
            return false;
        }
    }

    public String primaryRole() {
        Set<String> roles = roles();
        return roles.isEmpty() ? "UNKNOWN" : roles.iterator().next();
    }

    public void requirePermission(String permission) {
        if (!hasPermission(permission)) {
            throw new ApiException(403, ErrorCode.IAM_PERMISSION_DENIED_FUNCTIONAL,
                "Permission denied", Map.of(CrmResponseKey.Json.PERMISSION, permission));
        }
    }

    public void requireActive(String moduleKey) {
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
            && !moduleStatus.get().isActive(moduleKey)) {
            throw new ApiException(403, ErrorCode.MODULE_DISABLED_FOR_TENANT,
                "Module is disabled for this tenant.",
                Map.of(CrmResponseKey.Json.MODULE, moduleKey));
        }
    }

    public void requireCrmActive() {
        requireActive("crm");
    }

    // ------------------------------------------------------------------
    // Directory helpers (display name + code, never raw UUID in copy)
    // ------------------------------------------------------------------

    public Optional<EmployeeIdentityView> findEmployee(UUID employeeId) {
        if (employeeId == null || employees == null || employees.isUnsatisfied()) {
            return Optional.empty();
        }
        try {
            return employees.get().findIdentity(employeeId);
        } catch (RuntimeException e) {
            LOG.debugf("CRM employee directory lookup failed: %s", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    public Optional<EmployeeIdentityView> findEmployeeByUserId(UUID userId) {
        if (userId == null || employees == null || employees.isUnsatisfied()) {
            return Optional.empty();
        }
        try {
            return employees.get().findIdentityByUserId(userId);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public String employeeDisplay(UUID employeeId) {
        return findEmployee(employeeId).map(CrmContextSupport::identityDisplay).orElse(null);
    }

    public static String identityDisplay(EmployeeIdentityView view) {
        if (view == null) {
            return null;
        }
        String name = view.fullName() == null ? "" : view.fullName();
        String code = view.employeeCode();
        if (code != null && !code.isBlank()) {
            return name.isBlank() ? code : name + " (" + code + ")";
        }
        return name.isBlank() ? null : name;
    }

    public List<BranchView> listBranches() {
        if (organizations == null || organizations.isUnsatisfied()) {
            return List.of();
        }
        List<BranchView> out = new ArrayList<>();
        try {
            int page = 0;
            while (page < DIRECTORY_MAX_PAGES) {
                PageResult<BranchView> result = organizations.get().listBranches(null, page,
                    DIRECTORY_PAGE_SIZE);
                out.addAll(result.items());
                if (!result.hasNext() || result.items().isEmpty()) {
                    break;
                }
                page++;
            }
        } catch (RuntimeException e) {
            return out;
        }
        return out;
    }

    public Optional<BranchView> findBranch(UUID branchId) {
        if (branchId == null) {
            return Optional.empty();
        }
        return listBranches().stream().filter(b -> branchId.equals(b.id())).findFirst();
    }

    public String branchDisplay(UUID branchId) {
        return findBranch(branchId).map(CrmContextSupport::branchLabel).orElse(null);
    }

    public static String branchLabel(BranchView view) {
        if (view == null) {
            return null;
        }
        String name = view.name() == null ? "" : view.name();
        String code = view.code();
        if (code != null && !code.isBlank()) {
            return name.isBlank() ? code : name + " (" + code + ")";
        }
        return name.isBlank() ? null : name;
    }

    public List<EmployeeProfileView> listEmployeeProfiles() {
        if (employees == null || employees.isUnsatisfied()) {
            return List.of();
        }
        List<EmployeeProfileView> out = new ArrayList<>();
        try {
            int page = 0;
            while (page < DIRECTORY_MAX_PAGES) {
                PageResult<EmployeeProfileView> result = employees.get().listProfiles(null, page,
                    DIRECTORY_PAGE_SIZE);
                out.addAll(result.items());
                if (!result.hasNext() || result.items().isEmpty()) {
                    break;
                }
                page++;
            }
        } catch (RuntimeException e) {
            return out;
        }
        return out;
    }

    public List<EmployeeAssignmentView> assignments(UUID employeeId) {
        if (employeeId == null || employees == null || employees.isUnsatisfied()) {
            return List.of();
        }
        List<EmployeeAssignmentView> out = new ArrayList<>();
        try {
            int page = 0;
            while (page < 50) {
                PageResult<EmployeeAssignmentView> result = employees.get().listAssignments(
                    employeeId, page, DIRECTORY_PAGE_SIZE);
                out.addAll(result.items());
                if (!result.hasNext() || result.items().isEmpty()) {
                    break;
                }
                page++;
            }
        } catch (RuntimeException e) {
            return out;
        }
        return out;
    }

    public EmployeeAssignmentView primaryAssignment(UUID employeeId) {
        List<EmployeeAssignmentView> rows = assignments(employeeId);
        if (rows.isEmpty()) {
            return null;
        }
        return rows.stream().filter(a -> Boolean.TRUE.equals(a.isPrimary())).findFirst()
            .orElse(rows.get(0));
    }

    public List<String> tenantAdminUserIds() {
        if (iam == null || iam.isUnsatisfied()) {
            return List.of();
        }
        try {
            List<String> admins = iam.get().listTenantAdmins();
            return admins == null ? List.of() : List.copyOf(admins);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    /**
     * Resolves approver user ids for a workflow role (BUG-827 / IR-02): active
     * users actually holding the business role in this tenant, merged with the
     * direct manager of the record owner for manager roles. Falls back to
     * tenant administrators/owners only when no user holds the role.
     */
    public List<String> roleUsers(String role, UUID ownerEmployeeId) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        String normalized = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        if (!normalized.isEmpty()) {
            out.addAll(roleUserIds(normalized));
            if (ownerEmployeeId != null && ("SALES_MANAGER".equals(normalized)
                || "BRANCH_MANAGER".equals(normalized))) {
                EmployeeAssignmentView assignment = primaryAssignment(ownerEmployeeId);
                if (assignment != null && assignment.managerEmployeeId() != null) {
                    findEmployee(assignment.managerEmployeeId())
                        .map(EmployeeIdentityView::userId)
                        .map(UUID::toString)
                        .ifPresent(out::add);
                }
            }
        }
        if (out.isEmpty()) {
            out.addAll(tenantAdminUserIds());
            out.addAll(roleUserIds("TENANT_OWNER"));
        }
        return List.copyOf(out);
    }

    private List<String> roleUserIds(String roleCode) {
        if (iam == null || iam.isUnsatisfied()) {
            return List.of();
        }
        try {
            List<String> users = iam.get().listUsersByRole(roleCode);
            return users == null ? List.of() : List.copyOf(users);
        } catch (RuntimeException e) {
            LOG.debugf("CRM IAM role lookup failed for role=%s: %s", roleCode,
                e.getClass().getSimpleName());
            return List.of();
        }
    }
}
