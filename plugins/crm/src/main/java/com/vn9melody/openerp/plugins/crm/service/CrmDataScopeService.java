package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeAssignmentView;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeIdentityView;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeProfileView;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.enums.DataScope;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * CRM data-scope enforcement (DES-API-S14-001 1.1 §1.5; AC-01): OWN / TEAM /
 * BRANCH / ALL resolved from the authenticated roles and org directory. Scope
 * is never accepted from the client.
 */
@ApplicationScoped
public class CrmDataScopeService {

    @Inject CrmContextSupport ctx;

    /** Effective scope for the authenticated caller. */
    public DataScope currentScope() {
        if (ctx.platform()) {
            return DataScope.ALL;
        }
        Set<String> roles = ctx.roles();
        if (roles.contains("AUDITOR") || roles.contains("CFO") || roles.contains("CRM_ADMIN")
            || roles.contains("TENANT_OWNER") || roles.contains("TENANT_ADMIN")) {
            return DataScope.ALL;
        }
        if (roles.contains("BRANCH_MANAGER")) {
            return DataScope.BRANCH;
        }
        if (roles.contains("AR_ACCOUNTANT")) {
            // BRANCH by default; ALL when the caller has no branch restriction
            // projected (explicit tenant-level scope from Core).
            return effectiveBranchIds().isEmpty() ? DataScope.ALL : DataScope.BRANCH;
        }
        if (roles.contains("SALES_MANAGER")) {
            return DataScope.TEAM;
        }
        if (roles.contains("SALES_REP") || roles.contains("TELESALES")
            || roles.contains("CS_STAFF")) {
            return DataScope.OWN;
        }
        // Fail-closed default: tenant-level read/audit permissions without a
        // recognised business role get ALL only for read-heavy roles.
        if (ctx.permissions().contains("crm:audit:read")
            || ctx.permissions().contains("crm:settings:manage")) {
            return DataScope.ALL;
        }
        return DataScope.OWN;
    }

    public UUID callerEmployeeId() {
        UUID actor = ctx.actorId();
        return ctx.findEmployeeByUserId(actor)
            .map(EmployeeIdentityView::employeeId)
            .orElse(actor);
    }

    public Set<UUID> effectiveBranchIds() {
        Set<UUID> projected = ctx.branchIds();
        if (!projected.isEmpty()) {
            return projected;
        }
        LinkedHashSet<UUID> out = new LinkedHashSet<>();
        EmployeeAssignmentView assignment = ctx.primaryAssignment(callerEmployeeId());
        if (assignment != null && assignment.branchId() != null) {
            out.add(assignment.branchId());
        }
        return out;
    }

    /** Team member employee ids (same department, same manager, or self). */
    public Set<UUID> teamMemberEmployeeIds() {
        LinkedHashSet<UUID> members = new LinkedHashSet<>();
        UUID caller = callerEmployeeId();
        members.add(caller);
        EmployeeAssignmentView callerAssignment = ctx.primaryAssignment(caller);
        UUID callerDepartment = callerAssignment == null ? null : callerAssignment.departmentId();
        UUID callerManager = callerAssignment == null ? null : callerAssignment.managerEmployeeId();
        if (callerDepartment == null && callerManager == null) {
            return members;
        }
        for (EmployeeProfileView profile : ctx.listEmployeeProfiles()) {
            UUID employeeId = profile.id();
            if (employeeId == null) {
                continue;
            }
            EmployeeAssignmentView assignment = ctx.primaryAssignment(employeeId);
            if (assignment == null) {
                continue;
            }
            boolean sameDepartment = callerDepartment != null
                && callerDepartment.equals(assignment.departmentId());
            boolean reportsToCaller = assignment.managerEmployeeId() != null
                && assignment.managerEmployeeId().equals(caller);
            boolean sameManager = callerManager != null
                && callerManager.equals(assignment.managerEmployeeId());
            if (sameDepartment || reportsToCaller || sameManager) {
                members.add(employeeId);
            }
        }
        return members;
    }

    /** True when a record with the given ownership metadata is visible to the caller. */
    public boolean inScope(UUID ownerEmployeeId, UUID branchId, UUID teamId, UUID createdBy) {
        DataScope scope = currentScope();
        UUID actor = ctx.actorId();
        UUID callerEmployee = callerEmployeeId();
        return switch (scope) {
            case ALL -> true;
            case OWN -> isOwned(ownerEmployeeId, createdBy, actor, callerEmployee);
            case TEAM -> {
                if (isOwned(ownerEmployeeId, createdBy, actor, callerEmployee)) {
                    yield true;
                }
                Set<UUID> members = teamMemberEmployeeIds();
                if (ownerEmployeeId != null && members.contains(ownerEmployeeId)) {
                    yield true;
                }
                yield false;
            }
            case BRANCH -> {
                if (isOwned(ownerEmployeeId, createdBy, actor, callerEmployee)) {
                    yield true;
                }
                Set<UUID> branches = effectiveBranchIds();
                if (branches.isEmpty()) {
                    yield false;
                }
                if (branchId != null && branches.contains(branchId)) {
                    yield true;
                }
                if (ownerEmployeeId != null) {
                    EmployeeAssignmentView assignment = ctx.primaryAssignment(ownerEmployeeId);
                    yield assignment != null && assignment.branchId() != null
                        && branches.contains(assignment.branchId());
                }
                yield false;
            }
        };
    }

    /**
     * Owner metadata on CRM records stores an employee id, while the
     * authenticated caller is a user id (BUG-810). Match the owner against the
     * caller's linked employee id; keep the creator fallback (`created_by` is a
     * user id) for legacy rows that have no owner assigned.
     */
    private static boolean isOwned(UUID ownerEmployeeId, UUID createdBy, UUID actor,
                                   UUID callerEmployeeId) {
        if (callerEmployeeId != null && callerEmployeeId.equals(ownerEmployeeId)) {
            return true;
        }
        return ownerEmployeeId == null && actor != null && actor.equals(createdBy);
    }

    /** Employee scope check used by Referral validation (EMPLOYEE referrer). */
    public boolean isEmployeeInScope(UUID employeeId) {
        if (employeeId == null) {
            return false;
        }
        DataScope scope = currentScope();
        if (scope == DataScope.ALL) {
            return true;
        }
        if (employeeId.equals(callerEmployeeId())) {
            return true;
        }
        return switch (scope) {
            case OWN -> false;
            case TEAM -> teamMemberEmployeeIds().contains(employeeId);
            case BRANCH -> {
                Set<UUID> branches = effectiveBranchIds();
                EmployeeAssignmentView assignment = ctx.primaryAssignment(employeeId);
                yield !branches.isEmpty() && assignment != null && assignment.branchId() != null
                    && branches.contains(assignment.branchId());
            }
            default -> false;
        };
    }

    public void requireEmployeeInScope(UUID employeeId) {
        if (!isEmployeeInScope(employeeId)) {
            throw CrmSupport.dataScopeDenied(currentScope().name());
        }
    }

    public void requireInScope(boolean inScope, String notFoundCode, String idKey, UUID id) {
        if (!inScope) {
            throw CrmSupport.notFound(notFoundCode,
                Map.of(idKey, id == null ? "" : id.toString()));
        }
    }

    public String scopeName() {
        return currentScope().name();
    }
}
