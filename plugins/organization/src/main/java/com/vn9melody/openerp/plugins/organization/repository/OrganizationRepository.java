package com.vn9melody.openerp.plugins.organization.repository;

import com.vn9melody.openerp.plugins.organization.entity.OrgBranch;
import com.vn9melody.openerp.plugins.organization.entity.OrgBranchAccess;
import com.vn9melody.openerp.plugins.organization.entity.OrgDepartment;
import com.vn9melody.openerp.plugins.organization.entity.OrgMembership;
import com.vn9melody.openerp.plugins.organization.entity.OrgOutbox;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Typed organization data access backed exclusively by framework Panache
 * repositories bound to {@code pu-org-structure} (ADR-S21-004 D-01/E2).
 *
 * <p>The public method signatures are retained as a thin adapter for the
 * existing use-case service. Every read/write is executed by a
 * {@code PanacheRepositoryBase} with bound parameters; no SQL string, table or
 * column descriptor and no SDK typed-JDBC facade remains here.</p>
 */
@ApplicationScoped
public class OrganizationRepository {

    @Inject
    @PersistenceUnit("pu-org-structure")
    OrgBranchRepository branches;

    @Inject
    @PersistenceUnit("pu-org-structure")
    OrgDepartmentRepository departments;

    @Inject
    @PersistenceUnit("pu-org-structure")
    OrgMembershipRepository memberships;

    @Inject
    @PersistenceUnit("pu-org-structure")
    OrgBranchAccessRepository branchAccess;

    @Inject
    @PersistenceUnit("pu-org-structure")
    OrgOutboxRepository outbox;

    /** Test hook: wire the Panache repositories directly. */
    public void setRepositories(OrgBranchRepository branches, OrgDepartmentRepository departments,
                               OrgMembershipRepository memberships, OrgBranchAccessRepository branchAccess,
                               OrgOutboxRepository outbox) {
        this.branches = branches;
        this.departments = departments;
        this.memberships = memberships;
        this.branchAccess = branchAccess;
        this.outbox = outbox;
    }

    public List<Map<String, Object>> listBranches(UUID tenantId) {
        return branches.listAll(tenantId).stream().map(OrganizationRepository::branchMap).toList();
    }

    public List<Map<String, Object>> listDepartments(UUID tenantId) {
        return departments.listAll(tenantId).stream().map(OrganizationRepository::departmentMap).toList();
    }

    public List<Map<String, Object>> listMemberships(UUID tenantId, UUID userId) {
        return memberships.listAll(tenantId, userId).stream().map(OrganizationRepository::membershipMap).toList();
    }

    public List<Map<String, Object>> listMembershipsByDepartment(UUID tenantId, UUID departmentId) {
        return memberships.listByDepartment(tenantId, departmentId).stream()
                .map(OrganizationRepository::membershipMap).toList();
    }

    public List<Map<String, Object>> listBranchAccess(UUID tenantId, UUID userId) {
        return branchAccess.listAll(tenantId, userId).stream().map(OrganizationRepository::accessMap).toList();
    }

    public List<Map<String, Object>> getBranch(UUID tenantId, UUID id) {
        OrgBranch row = branches.findByIdForTenant(tenantId, id);
        return row == null ? List.of() : List.of(branchMap(row));
    }

    public List<Map<String, Object>> getDepartment(UUID tenantId, UUID id) {
        OrgDepartment row = departments.findByIdForTenant(tenantId, id);
        return row == null ? List.of() : List.of(departmentMap(row));
    }

    public List<Map<String, Object>> getMembership(UUID tenantId, UUID id) {
        OrgMembership row = memberships.findByIdForTenant(tenantId, id);
        return row == null ? List.of() : List.of(membershipMap(row));
    }

    public Map<String, Object> insertBranch(UUID tenantId, String code, String name, String phone,
                                            String address, boolean isDefault, String status) {
        OrgBranch entity = new OrgBranch();
        entity.id = UUID.randomUUID();
        entity.tenantId = tenantId;
        entity.code = code;
        entity.name = name;
        entity.phone = phone;
        entity.address = address;
        entity.isDefault = isDefault;
        entity.status = status;
        entity.createdAt = Instant.now();
        entity.updatedAt = entity.createdAt;
        branches.persist(entity);
        return branchMap(entity);
    }

    public Map<String, Object> updateBranch(UUID tenantId, UUID id, String code, String name, String phone,
                                            String address, boolean isDefault, String status) {
        OrgBranch entity = branches.findByIdForTenant(tenantId, id);
        if (entity == null) {
            return Map.of();
        }
        entity.code = code;
        entity.name = name;
        entity.phone = phone;
        entity.address = address;
        entity.isDefault = isDefault;
        entity.status = status;
        entity.updatedAt = Instant.now();
        return branchMap(entity);
    }

    public Map<String, Object> insertDepartment(UUID tenantId, UUID branchId, UUID parentId, String code,
                                                String name, UUID managerUserId, String status) {
        OrgDepartment entity = new OrgDepartment();
        entity.id = UUID.randomUUID();
        entity.tenantId = tenantId;
        entity.branchId = branchId;
        entity.parentId = parentId;
        entity.code = code;
        entity.name = name;
        entity.managerUserId = managerUserId;
        entity.status = status;
        entity.createdAt = Instant.now();
        entity.updatedAt = entity.createdAt;
        departments.persist(entity);
        return departmentMap(entity);
    }

    public Map<String, Object> updateDepartment(UUID tenantId, UUID id, UUID branchId, UUID parentId,
                                                String code, String name, UUID managerUserId, String status) {
        OrgDepartment entity = departments.findByIdForTenant(tenantId, id);
        if (entity == null) {
            return Map.of();
        }
        entity.branchId = branchId;
        entity.parentId = parentId;
        entity.code = code;
        entity.name = name;
        entity.managerUserId = managerUserId;
        entity.status = status;
        entity.updatedAt = Instant.now();
        return departmentMap(entity);
    }

    public Map<String, Object> insertMembership(UUID tenantId, UUID userId, UUID branchId, UUID departmentId,
                                                UUID directManagerUserId, boolean isPrimary, Instant joinedAt,
                                                LocalDate validFrom, LocalDate validTo, String status) {
        OrgMembership entity = new OrgMembership();
        entity.id = UUID.randomUUID();
        entity.tenantId = tenantId;
        entity.userId = userId;
        entity.branchId = branchId;
        entity.departmentId = departmentId;
        entity.directManagerUserId = directManagerUserId;
        entity.isPrimary = isPrimary;
        entity.joinedAt = joinedAt;
        entity.validFrom = validFrom;
        entity.validTo = validTo;
        entity.status = status;
        entity.createdAt = Instant.now();
        entity.updatedAt = entity.createdAt;
        memberships.persist(entity);
        return membershipMap(entity);
    }

    public Map<String, Object> updateMembership(UUID tenantId, UUID id, UUID branchId, UUID departmentId,
                                                UUID directManagerUserId, boolean isPrimary, LocalDate validFrom,
                                                LocalDate validTo, String status) {
        OrgMembership entity = memberships.findByIdForTenant(tenantId, id);
        if (entity == null) {
            return Map.of();
        }
        entity.branchId = branchId;
        entity.departmentId = departmentId;
        entity.directManagerUserId = directManagerUserId;
        entity.isPrimary = isPrimary;
        entity.validFrom = validFrom;
        entity.validTo = validTo;
        entity.status = status;
        entity.updatedAt = Instant.now();
        return membershipMap(entity);
    }

    public void deleteMembership(UUID tenantId, UUID id) {
        OrgMembership entity = memberships.findByIdForTenant(tenantId, id);
        if (entity != null) {
            memberships.delete(entity);
        }
    }

    public Map<String, Object> insertBranchAccess(UUID tenantId, UUID userId, UUID branchId, boolean isPrimary,
                                                  boolean canManage, Instant assignedAt, LocalDate validFrom,
                                                  LocalDate validTo, String status) {
        OrgBranchAccess entity = new OrgBranchAccess();
        entity.id = UUID.randomUUID();
        entity.tenantId = tenantId;
        entity.userId = userId;
        entity.branchId = branchId;
        entity.isPrimary = isPrimary;
        entity.canManage = canManage;
        entity.assignedAt = assignedAt;
        entity.validFrom = validFrom;
        entity.validTo = validTo;
        entity.status = status;
        branchAccess.persist(entity);
        return accessMap(entity);
    }

    public Map<String, Object> updateBranchAccess(UUID tenantId, UUID id, UUID branchId, boolean isPrimary,
                                                  boolean canManage, LocalDate validFrom, LocalDate validTo,
                                                  String status) {
        OrgBranchAccess entity = branchAccess.findByIdForTenant(tenantId, id);
        if (entity == null) {
            return Map.of();
        }
        entity.branchId = branchId;
        entity.isPrimary = isPrimary;
        entity.canManage = canManage;
        entity.validFrom = validFrom;
        entity.validTo = validTo;
        entity.status = status;
        return accessMap(entity);
    }

    public void deleteBranchAccess(UUID tenantId, UUID id) {
        OrgBranchAccess entity = branchAccess.findByIdForTenant(tenantId, id);
        if (entity != null) {
            branchAccess.delete(entity);
        }
    }

    public void emit(UUID tenantId, String eventType, UUID aggregateId, String payload) {
        OrgOutbox entity = new OrgOutbox();
        entity.id = UUID.randomUUID();
        entity.tenantId = tenantId;
        entity.eventType = eventType;
        entity.aggregateId = aggregateId;
        entity.payload = payload;
        entity.status = "PENDING";
        entity.retryCount = 0;
        entity.createdAt = Instant.now();
        outbox.persist(entity);
    }

    private static Map<String, Object> branchMap(OrgBranch e) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", e.id);
        row.put("code", e.code);
        row.put("name", e.name);
        row.put("phone", e.phone);
        row.put("address", e.address);
        row.put("is_default", e.isDefault);
        row.put("status", e.status);
        row.put("created_at", e.createdAt);
        return row;
    }

    private static Map<String, Object> departmentMap(OrgDepartment e) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", e.id);
        row.put("branch_id", e.branchId);
        row.put("parent_id", e.parentId);
        row.put("code", e.code);
        row.put("name", e.name);
        row.put("manager_user_id", e.managerUserId);
        row.put("status", e.status);
        row.put("created_at", e.createdAt);
        return row;
    }

    private static Map<String, Object> membershipMap(OrgMembership e) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", e.id);
        row.put("user_id", e.userId);
        row.put("branch_id", e.branchId);
        row.put("department_id", e.departmentId);
        row.put("direct_manager_user_id", e.directManagerUserId);
        row.put("is_primary", e.isPrimary);
        row.put("joined_at", e.joinedAt);
        row.put("valid_from", e.validFrom);
        row.put("valid_to", e.validTo);
        row.put("status", e.status);
        return row;
    }

    private static Map<String, Object> accessMap(OrgBranchAccess e) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", e.id);
        row.put("user_id", e.userId);
        row.put("branch_id", e.branchId);
        row.put("is_primary", e.isPrimary);
        row.put("can_manage", e.canManage);
        row.put("assigned_at", e.assignedAt);
        row.put("valid_from", e.validFrom);
        row.put("valid_to", e.validTo);
        row.put("status", e.status);
        return row;
    }
}
