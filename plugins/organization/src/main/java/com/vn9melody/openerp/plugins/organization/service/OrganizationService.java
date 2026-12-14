package com.vn9melody.openerp.plugins.organization.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.organization.api.OrganizationErrorCode;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BootstrapResult;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchAccessRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchAccessResponse;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchResponse;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.DepartmentRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.DepartmentResponse;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.MembershipRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.MembershipResponse;
import com.vn9melody.openerp.plugins.organization.model.OrgBranch;
import com.vn9melody.openerp.plugins.organization.model.OrgBranchAccess;
import com.vn9melody.openerp.plugins.organization.model.OrgDepartment;
import com.vn9melody.openerp.plugins.organization.model.OrgMembership;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@ApplicationScoped
public class OrganizationService {

    private static final int DEFAULT_LIST_PAGE_SIZE = 20;

    private static final String SQL_BRANCH_LIST = """
            SELECT id, code, name, phone, address, is_default, status, created_at
            FROM plg_organization_branches
            WHERE tenant_id = ?
            ORDER BY code ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_BRANCH_LIST_COUNT = """
            SELECT count(*)
            FROM plg_organization_branches
            WHERE tenant_id = ?
            """;
    private static final String SQL_BRANCH_GET = """
            SELECT id, code, name, phone, address, is_default, status, created_at
            FROM plg_organization_branches
            WHERE tenant_id = ? AND id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_BRANCH_GET_COUNT = """
            SELECT count(*)
            FROM plg_organization_branches
            WHERE tenant_id = ? AND id = ?
            """;
    private static final String SQL_BRANCH_INSERT = """
            INSERT INTO plg_organization_branches
                (tenant_id, code, name, phone, address, is_default, status)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id, code, name, is_default, status, created_at
            """;
    private static final String SQL_BRANCH_UPDATE = """
            UPDATE plg_organization_branches
            SET code = ?, name = ?, phone = ?, address = ?, is_default = ?, status = ?
            WHERE tenant_id = ? AND id = ?
            RETURNING id, code, name, is_default, status, created_at
            """;

    private static final String SQL_DEPARTMENT_LIST = """
            SELECT id, branch_id, parent_id, code, name, manager_user_id, status, created_at
            FROM plg_organization_departments
            WHERE tenant_id = ?
            ORDER BY code ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_DEPARTMENT_LIST_COUNT = """
            SELECT count(*)
            FROM plg_organization_departments
            WHERE tenant_id = ?
            """;
    private static final String SQL_DEPARTMENT_GET = """
            SELECT id, branch_id, parent_id, code, name, manager_user_id, status, created_at
            FROM plg_organization_departments
            WHERE tenant_id = ? AND id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_DEPARTMENT_GET_COUNT = """
            SELECT count(*)
            FROM plg_organization_departments
            WHERE tenant_id = ? AND id = ?
            """;
    private static final String SQL_DEPARTMENT_INSERT = """
            INSERT INTO plg_organization_departments
                (tenant_id, branch_id, parent_id, code, name, manager_user_id, status)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id, branch_id, parent_id, code, name, status, created_at
            """;
    private static final String SQL_DEPARTMENT_UPDATE = """
            UPDATE plg_organization_departments
            SET branch_id = ?, parent_id = ?, code = ?, name = ?, manager_user_id = ?, status = ?
            WHERE tenant_id = ? AND id = ?
            RETURNING id, branch_id, parent_id, code, name, status, created_at
            """;

    private static final String SQL_MEMBERSHIP_LIST_BY_USER = """
            SELECT id, user_id, branch_id, department_id, direct_manager_user_id,
                   is_primary, valid_from, valid_to, status
            FROM plg_organization_memberships
            WHERE tenant_id = ? AND user_id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_MEMBERSHIP_LIST_BY_USER_COUNT = """
            SELECT count(*)
            FROM plg_organization_memberships
            WHERE tenant_id = ? AND user_id = ?
            """;
    private static final String SQL_MEMBERSHIP_LIST_UNFILTERED = """
            SELECT id, user_id, branch_id, department_id, direct_manager_user_id,
                   is_primary, valid_from, valid_to, status
            FROM plg_organization_memberships
            WHERE tenant_id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_MEMBERSHIP_LIST_ALL = """
            SELECT id, user_id, branch_id, department_id, direct_manager_user_id,
                   is_primary, valid_from, valid_to, status, joined_at
            FROM plg_organization_memberships
            WHERE tenant_id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_MEMBERSHIP_LIST_ALL_COUNT = """
            SELECT count(*)
            FROM plg_organization_memberships
            WHERE tenant_id = ?
            """;
    private static final String SQL_MEMBERSHIP_LIST_BY_DEPARTMENT = """
            SELECT id, user_id, department_id, status
            FROM plg_organization_memberships
            WHERE tenant_id = ? AND department_id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_MEMBERSHIP_LIST_BY_DEPARTMENT_COUNT = """
            SELECT count(*)
            FROM plg_organization_memberships
            WHERE tenant_id = ? AND department_id = ?
            """;
    private static final String SQL_MEMBERSHIP_GET = """
            SELECT id, user_id, branch_id, department_id, direct_manager_user_id,
                   is_primary, joined_at, valid_from, valid_to, status
            FROM plg_organization_memberships
            WHERE tenant_id = ? AND id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_MEMBERSHIP_GET_COUNT = """
            SELECT count(*)
            FROM plg_organization_memberships
            WHERE tenant_id = ? AND id = ?
            """;
    private static final String SQL_MEMBERSHIP_INSERT = """
            INSERT INTO plg_organization_memberships
                (tenant_id, user_id, branch_id, department_id, direct_manager_user_id,
                 is_primary, joined_at, valid_from, valid_to, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, user_id, branch_id, department_id, is_primary, valid_from, valid_to, status
            """;
    private static final String SQL_MEMBERSHIP_UPDATE = """
            UPDATE plg_organization_memberships
            SET branch_id = ?, department_id = ?, direct_manager_user_id = ?,
                is_primary = ?, valid_from = ?, valid_to = ?, status = ?
            WHERE tenant_id = ? AND id = ?
            RETURNING id, user_id, branch_id, department_id, is_primary, valid_from, valid_to, status
            """;
    private static final String SQL_MEMBERSHIP_DELETE = """
            DELETE FROM plg_organization_memberships
            WHERE tenant_id = ? AND id = ?
            """;

    private static final String SQL_BRANCH_ACCESS_LIST = """
            SELECT id, user_id, branch_id, is_primary, can_manage, assigned_at,
                   valid_from, valid_to, status
            FROM plg_organization_branch_access
            WHERE tenant_id = ? AND user_id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_BRANCH_ACCESS_LIST_COUNT = """
            SELECT count(*)
            FROM plg_organization_branch_access
            WHERE tenant_id = ? AND user_id = ?
            """;
    private static final String SQL_BRANCH_ACCESS_LIST_ALL = """
            SELECT id, user_id, branch_id, is_primary, can_manage, assigned_at,
                   valid_from, valid_to, status
            FROM plg_organization_branch_access
            WHERE tenant_id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;
    private static final String SQL_BRANCH_ACCESS_LIST_ALL_COUNT = """
            SELECT count(*)
            FROM plg_organization_branch_access
            WHERE tenant_id = ?
            """;
    private static final String SQL_BRANCH_ACCESS_INSERT = """
            INSERT INTO plg_organization_branch_access
                (tenant_id, user_id, branch_id, is_primary, can_manage, assigned_at,
                 valid_from, valid_to, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, user_id, branch_id, is_primary, can_manage, valid_from, valid_to, status
            """;
    private static final String SQL_BRANCH_ACCESS_UPDATE = """
            UPDATE plg_organization_branch_access
            SET branch_id = ?, is_primary = ?, can_manage = ?, valid_from = ?, valid_to = ?, status = ?
            WHERE tenant_id = ? AND id = ?
            RETURNING id, user_id, branch_id, is_primary, can_manage, valid_from, valid_to, status
            """;
    private static final String SQL_BRANCH_ACCESS_DELETE = """
            DELETE FROM plg_organization_branch_access
            WHERE tenant_id = ? AND id = ?
            """;

    private static final String SQL_OUTBOX_INSERT = """
            INSERT INTO plg_organization_outbox
                (tenant_id, event_type, aggregate_id, payload, status, retry_count, next_retry_at)
            VALUES (?, ?, ?, CAST(? AS jsonb), ?, ?, ?)
            """;

    private static final List<String[]> DEFAULT_DEPARTMENTS = List.of(
        new String[]{"GENERAL", "Phòng ban chung"},
        new String[]{"HR", "Nhân sự"},
        new String[]{"FINANCE", "Tài chính - Kế toán"},
        new String[]{"SALES", "Kinh doanh"},
        new String[]{"MARKETING", "Marketing"},
        new String[]{"IT", "Công nghệ thông tin"},
        new String[]{"OPERATIONS", "Vận hành"},
        new String[]{"CUSTOMER_SERVICE", "Chăm sóc khách hàng"}
    );

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    @Inject
    ObjectMapper objectMapper;

    public List<BranchResponse> listBranches() {
        return queryBranchList().stream()
            .map(OrgBranch::from)
            .map(BranchResponse::from)
            .toList();
    }

    public List<DepartmentResponse> listDepartments() {
        return queryDepartmentList().stream()
            .map(OrgDepartment::from)
            .map(DepartmentResponse::from)
            .toList();
    }

    public List<MembershipResponse> listMemberships(UUID userId) {
        return queryMembershipList(userId).stream()
            .map(OrgMembership::from)
            .map(MembershipResponse::from)
            .toList();
    }

    public List<MembershipResponse> listAllMemberships() {
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_MEMBERSHIP_LIST_ALL,
            SQL_MEMBERSHIP_LIST_ALL_COUNT,
            Arrays.asList(tenantId, DEFAULT_LIST_PAGE_SIZE, 0),
            Arrays.asList(tenantId));
        return client.query("membership.list_all", sql, Map.of()).rows().stream()
            .map(OrgMembership::from)
            .map(MembershipResponse::from)
            .toList();
    }

    public List<BranchAccessResponse> listBranchAccess(UUID userId) {
        return queryBranchAccessList(userId).stream()
            .map(OrgBranchAccess::from)
            .map(BranchAccessResponse::from)
            .toList();
    }

    public List<BranchAccessResponse> listAllBranchAccess() {
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_BRANCH_ACCESS_LIST_ALL,
            SQL_BRANCH_ACCESS_LIST_ALL_COUNT,
            Arrays.asList(tenantId, DEFAULT_LIST_PAGE_SIZE, 0),
            Arrays.asList(tenantId));
        return client.query("branch_access.list_all", sql, Map.of()).rows().stream()
            .map(OrgBranchAccess::from)
            .map(BranchAccessResponse::from)
            .toList();
    }

    public BranchResponse createBranch(BranchRequest request) {
        requireBody(request);
        String code = OrganizationValidation.code(request.code(), "code");
        String name = OrganizationValidation.name(request.name(), "name");
        if (branchByCode(code, null) != null) {
            throw new ApiException(409, OrganizationErrorCode.BRANCH_CODE_EXISTS,
                "Branch code already exists", Map.of("code", code));
        }
        boolean isDefault = Boolean.TRUE.equals(request.isDefault());
        String status = OrganizationValidation.status(request.status());
        Map<String, Object> params = new HashMap<>();
        params.put("code", code);
        params.put("name", name);
        params.put("phone", request.phone());
        params.put("address", request.address());
        params.put("is_default", isDefault);
        params.put("status", status);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_BRANCH_INSERT,
            Arrays.asList(tenantId(), code, name, request.phone(), request.address(), isDefault, status));
        Map<String, Object> row = first(client.write("branch.insert", sql, params).rows());
        emit("BRANCH_UPSERTED", row.get("id"), Map.of("code", code, "name", name));
        return BranchResponse.from(OrgBranch.from(row));
    }

    public BranchResponse updateBranch(UUID id, BranchRequest request) {
        requireBody(request);
        OrgBranch existing = requireBranch(id);
        String code = OrganizationValidation.code(request.code(), "code");
        String name = OrganizationValidation.name(request.name(), "name");
        Map<String, Object> duplicate = branchByCode(code, id);
        if (duplicate != null) {
            throw new ApiException(409, OrganizationErrorCode.BRANCH_CODE_EXISTS,
                "Branch code already exists", Map.of("code", code));
        }
        boolean isDefault = request.isDefault() == null ? existing.isDefault : request.isDefault();
        String status = request.status() == null ? existing.status : OrganizationValidation.status(request.status());
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("code", code);
        params.put("name", name);
        params.put("phone", request.phone());
        params.put("address", request.address());
        params.put("is_default", isDefault);
        params.put("status", status);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_BRANCH_UPDATE,
            Arrays.asList(code, name, request.phone(), request.address(), isDefault, status, tenantId(), id));
        Map<String, Object> row = first(client.write("branch.update", sql, params).rows());
        emit("BRANCH_UPSERTED", id, Map.of("code", code, "name", name));
        return BranchResponse.from(OrgBranch.from(row));
    }

    public BranchResponse archiveBranch(UUID id, BranchRequest request) {
        OrgBranch existing = requireBranch(id);
        boolean hasActiveDepartments = queryDepartmentList().stream()
            .map(OrgDepartment::from)
            .anyMatch(d -> id.equals(d.branchId) && "ACTIVE".equals(d.status));
        if (hasActiveDepartments) {
            throw new ApiException(409, OrganizationErrorCode.BRANCH_IN_USE,
                "Branch still has active departments", Map.of("branch_id", id.toString()));
        }
        BranchRequest archive = new BranchRequest(
            existing.code, existing.name, existing.phone, existing.address,
            existing.isDefault, "INACTIVE");
        return updateBranch(id, archive);
    }

    public DepartmentResponse createDepartment(DepartmentRequest request) {
        requireBody(request);
        String code = OrganizationValidation.code(request.code(), "code");
        String name = OrganizationValidation.name(request.name(), "name");
        OrgBranch branch = requireBranch(request.branchId());
        if (request.parentId() != null) {
            OrgDepartment parent = requireDepartment(request.parentId());
            if (!branch.id.equals(parent.branchId)) {
                throw new ApiException(400, OrganizationErrorCode.DEPARTMENT_BRANCH_MISMATCH,
                    "Parent department belongs to another branch", Map.of());
            }
        }
        if (departmentByCode(code, null) != null) {
            throw new ApiException(409, OrganizationErrorCode.DEPARTMENT_CODE_EXISTS,
                "Department code already exists", Map.of("code", code));
        }
        String status = OrganizationValidation.status(request.status());
        Map<String, Object> params = new HashMap<>();
        params.put("branch_id", branch.id);
        params.put("parent_id", request.parentId());
        params.put("code", code);
        params.put("name", name);
        params.put("manager_user_id", request.managerUserId());
        params.put("status", status);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_DEPARTMENT_INSERT,
            Arrays.asList(tenantId(), branch.id, request.parentId(), code, name, request.managerUserId(), status));
        Map<String, Object> row = first(client.write("department.insert", sql, params).rows());
        emit("DEPARTMENT_TREE_CHANGED", row.get("id"), Map.of("code", code));
        return DepartmentResponse.from(OrgDepartment.from(row));
    }

    public DepartmentResponse updateDepartment(UUID id, DepartmentRequest request) {
        requireBody(request);
        OrgDepartment existing = requireDepartment(id);
        String code = OrganizationValidation.code(request.code(), "code");
        String name = OrganizationValidation.name(request.name(), "name");
        OrgBranch branch = requireBranch(request.branchId());
        if (request.parentId() != null) {
            if (id.equals(request.parentId())) {
                throw new ApiException(400, OrganizationErrorCode.DEPARTMENT_CYCLE,
                    "Department cannot be its own parent", Map.of());
            }
            OrgDepartment parent = requireDepartment(request.parentId());
            if (!branch.id.equals(parent.branchId)) {
                throw new ApiException(400, OrganizationErrorCode.DEPARTMENT_BRANCH_MISMATCH,
                    "Parent department belongs to another branch", Map.of());
            }
            ensureNoCycle(id, request.parentId());
        }
        if (departmentByCode(code, id) != null) {
            throw new ApiException(409, OrganizationErrorCode.DEPARTMENT_CODE_EXISTS,
                "Department code already exists", Map.of("code", code));
        }
        String status = request.status() == null ? existing.status : OrganizationValidation.status(request.status());
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("branch_id", branch.id);
        params.put("parent_id", request.parentId());
        params.put("code", code);
        params.put("name", name);
        params.put("manager_user_id", request.managerUserId());
        params.put("status", status);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_DEPARTMENT_UPDATE,
            Arrays.asList(branch.id, request.parentId(), code, name, request.managerUserId(), status, tenantId(), id));
        Map<String, Object> row = first(client.write("department.update", sql, params).rows());
        emit("DEPARTMENT_TREE_CHANGED", id, Map.of("code", code));
        return DepartmentResponse.from(OrgDepartment.from(row));
    }

    public DepartmentResponse archiveDepartment(UUID id, DepartmentRequest request) {
        OrgDepartment existing = requireDepartment(id);
        boolean hasChildren = queryDepartmentList().stream()
            .map(OrgDepartment::from)
            .anyMatch(d -> id.equals(d.parentId) && "ACTIVE".equals(d.status));
        if (hasChildren) {
            throw new ApiException(409, OrganizationErrorCode.DEPARTMENT_IN_USE,
                "Department still has child departments", Map.of("department_id", id.toString()));
        }
        UUID tenantId = tenantId();
        PluginSqlQuery membersByDeptSql = PluginSqlQuery.readPage(
            SQL_MEMBERSHIP_LIST_BY_DEPARTMENT,
            SQL_MEMBERSHIP_LIST_BY_DEPARTMENT_COUNT,
            Arrays.asList(tenantId, id, DEFAULT_LIST_PAGE_SIZE, 0),
            Arrays.asList(tenantId, id));
        long activeMembers = client.query("membership.list_by_department", membersByDeptSql,
                Map.of("department_id", id)).rows().stream()
            .map(OrgMembership::from)
            .filter(m -> "ACTIVE".equals(m.status))
            .count();
        if (activeMembers > 0) {
            throw new ApiException(409, OrganizationErrorCode.DEPARTMENT_NOT_FOUND,
                "Department still has active members", Map.of("department_id", id.toString()));
        }
        DepartmentRequest archive = new DepartmentRequest(
            existing.branchId, existing.parentId, existing.code, existing.name,
            existing.managerUserId, "INACTIVE");
        return updateDepartment(id, archive);
    }

    public MembershipResponse createMembership(MembershipRequest request) {
        requireBody(request);
        OrgBranch branch = requireBranch(request.branchId());
        OrgDepartment department = requireDepartment(request.departmentId());
        if (!branch.id.equals(department.branchId)) {
            throw new ApiException(400, OrganizationErrorCode.DEPARTMENT_BRANCH_MISMATCH,
                "Department does not belong to branch", Map.of());
        }
        LocalDate from = request.validFrom() == null ? LocalDate.now() : request.validFrom();
        OrganizationValidation.dateRange(from, request.validTo());
        if (Boolean.TRUE.equals(request.isPrimary())) {
            ensurePrimaryAvailable(request.userId(), null);
        }
        boolean isPrimary = Boolean.TRUE.equals(request.isPrimary());
        Instant joinedAt = Instant.now();
        String status = OrganizationValidation.status(request.status());
        Map<String, Object> params = new HashMap<>();
        params.put("user_id", request.userId());
        params.put("branch_id", branch.id);
        params.put("department_id", department.id);
        params.put("direct_manager_user_id", request.directManagerUserId());
        params.put("is_primary", isPrimary);
        params.put("joined_at", joinedAt);
        params.put("valid_from", from);
        params.put("valid_to", request.validTo());
        params.put("status", status);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_MEMBERSHIP_INSERT,
            Arrays.asList(tenantId(), request.userId(), branch.id, department.id,
                request.directManagerUserId(), isPrimary, joinedAt, from, request.validTo(), status));
        Map<String, Object> row = first(client.write("membership.insert", sql, params).rows());
        emit("MEMBERSHIP_UPSERTED", row.get("id"), Map.of("user_id", String.valueOf(request.userId())));
        return MembershipResponse.from(OrgMembership.from(row));
    }

    public MembershipResponse updateMembership(UUID id, MembershipRequest request) {
        requireBody(request);
        OrgMembership existing = requireMembership(id);
        if (request.userId() != null && !request.userId().equals(existing.userId)) {
            throw new ApiException(400, "VALIDATION_IMMUTABLE_FIELD",
                "user_id cannot be changed", Map.of("field", "user_id"));
        }
        OrgBranch branch = requireBranch(request.branchId());
        OrgDepartment department = requireDepartment(request.departmentId());
        if (!branch.id.equals(department.branchId)) {
            throw new ApiException(400, OrganizationErrorCode.DEPARTMENT_BRANCH_MISMATCH,
                "Department does not belong to branch", Map.of());
        }
        LocalDate from = request.validFrom() == null ? existing.validFrom : request.validFrom();
        OrganizationValidation.dateRange(from, request.validTo());
        if (Boolean.TRUE.equals(request.isPrimary())) {
            ensurePrimaryAvailable(request.userId(), id);
        }
        boolean isPrimary = request.isPrimary() == null ? existing.isPrimary : request.isPrimary();
        String status = request.status() == null ? existing.status : OrganizationValidation.status(request.status());
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("branch_id", branch.id);
        params.put("department_id", department.id);
        params.put("direct_manager_user_id", request.directManagerUserId());
        params.put("is_primary", isPrimary);
        params.put("valid_from", from);
        params.put("valid_to", request.validTo());
        params.put("status", status);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_MEMBERSHIP_UPDATE,
            Arrays.asList(branch.id, department.id, request.directManagerUserId(),
                isPrimary, from, request.validTo(), status, tenantId(), id));
        Map<String, Object> row = first(client.write("membership.update", sql, params).rows());
        emit("MEMBERSHIP_UPSERTED", id, Map.of("user_id", String.valueOf(existing.userId)));
        return MembershipResponse.from(OrgMembership.from(row));
    }

    public void deleteMembership(UUID id) {
        OrgMembership existing = requireMembership(id);
        PluginSqlQuery sql = PluginSqlQuery.write(SQL_MEMBERSHIP_DELETE, Arrays.asList(tenantId(), id));
        client.write("membership.delete", sql, Map.of("id", id));
        emit("MEMBERSHIP_REMOVED", id, Map.of("user_id", String.valueOf(existing.userId)));
    }

    public BranchAccessResponse createBranchAccess(BranchAccessRequest request) {
        requireBody(request);
        OrgBranch branch = requireBranch(request.branchId());
        LocalDate from = request.validFrom() == null ? LocalDate.now() : request.validFrom();
        OrganizationValidation.dateRange(from, request.validTo());
        if (Boolean.TRUE.equals(request.isPrimary())) {
            ensurePrimaryBranchAccessAvailable(request.userId(), null);
        }
        boolean isPrimary = Boolean.TRUE.equals(request.isPrimary());
        boolean canManage = Boolean.TRUE.equals(request.canManage());
        Instant assignedAt = Instant.now();
        String status = OrganizationValidation.status(request.status());
        Map<String, Object> params = new HashMap<>();
        params.put("user_id", request.userId());
        params.put("branch_id", branch.id);
        params.put("is_primary", isPrimary);
        params.put("can_manage", canManage);
        params.put("assigned_at", assignedAt);
        params.put("valid_from", from);
        params.put("valid_to", request.validTo());
        params.put("status", status);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_BRANCH_ACCESS_INSERT,
            Arrays.asList(tenantId(), request.userId(), branch.id, isPrimary, canManage,
                assignedAt, from, request.validTo(), status));
        Map<String, Object> row = first(client.write("branch_access.insert", sql, params).rows());
        emit("BRANCH_ACCESS_UPSERTED", row.get("id"), Map.of("user_id", String.valueOf(request.userId())));
        return BranchAccessResponse.from(OrgBranchAccess.from(row));
    }

    public BranchAccessResponse updateBranchAccess(UUID id, BranchAccessRequest request) {
        requireBody(request);
        OrgBranch branch = requireBranch(request.branchId());
        LocalDate from = request.validFrom() == null ? LocalDate.now() : request.validFrom();
        OrganizationValidation.dateRange(from, request.validTo());
        boolean isPrimary = Boolean.TRUE.equals(request.isPrimary());
        boolean canManage = Boolean.TRUE.equals(request.canManage());
        String status = OrganizationValidation.status(request.status());
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("branch_id", branch.id);
        params.put("is_primary", isPrimary);
        params.put("can_manage", canManage);
        params.put("valid_from", from);
        params.put("valid_to", request.validTo());
        params.put("status", status);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_BRANCH_ACCESS_UPDATE,
            Arrays.asList(branch.id, isPrimary, canManage, from, request.validTo(), status, tenantId(), id));
        Map<String, Object> row = first(client.write("branch_access.update", sql, params).rows());
        emit("BRANCH_ACCESS_UPSERTED", id, Map.of("user_id", String.valueOf(request.userId())));
        return BranchAccessResponse.from(OrgBranchAccess.from(row));
    }

    public void deleteBranchAccess(UUID id) {
        PluginSqlQuery sql = PluginSqlQuery.write(SQL_BRANCH_ACCESS_DELETE, Arrays.asList(tenantId(), id));
        client.write("branch_access.delete", sql, Map.of("id", id));
        emit("BRANCH_ACCESS_REMOVED", id, Map.of());
    }

    /**
     * Idempotent tenant bootstrap: HQ branch + GENERAL department + owner membership.
     * Core onboarding calls this after tenant creation.
     */
    public BootstrapResult bootstrap() {
        UUID userId = context.userId();
        UUID tenantId = context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, OrganizationErrorCode.BOOTSTRAP_TENANT_REQUIRED,
                "Tenant context is required");
        }

        Map<String, Object> branchRow = first(queryBranchList());
        boolean created = branchRow == null;
        if (branchRow == null) {
            Map<String, Object> params = new HashMap<>();
            params.put("code", "HQ");
            params.put("name", "Trụ sở chính");
            params.put("phone", null);
            params.put("address", null);
            params.put("is_default", true);
            params.put("status", "ACTIVE");
            PluginSqlQuery sql = PluginSqlQuery.writeReturning(
                SQL_BRANCH_INSERT,
                Arrays.asList(tenantId, "HQ", "Trụ sở chính", null, null, true, "ACTIVE"));
            branchRow = first(client.write("branch.insert", sql, params).rows());
        }
        String branchId = text(branchRow.get("id"));

        List<Map<String, Object>> departmentRows = queryDepartmentList();
        boolean hasGeneral = departmentRows.stream()
            .anyMatch(row -> "GENERAL".equals(text(row.get("code"))));
        Map<String, Object> departmentRow = departmentRows.stream()
            .filter(row -> "GENERAL".equals(text(row.get("code"))))
            .findFirst()
            .orElse(null);
        if (!hasGeneral) {
            departmentRow = insertDefaultDepartment(branchId, "GENERAL", "Phòng ban chung");
            created = true;
        }
        for (String[] seed : DEFAULT_DEPARTMENTS) {
            if ("GENERAL".equals(seed[0])) {
                continue;
            }
            boolean exists = departmentRows.stream()
                .anyMatch(row -> seed[0].equals(text(row.get("code"))));
            if (!exists) {
                insertDefaultDepartment(branchId, seed[0], seed[1]);
                created = true;
            }
        }
        String departmentId = text(departmentRow.get("id"));

        String membershipId = null;
        if (userId != null) {
            List<Map<String, Object>> rows = queryMembershipList(userId);
            Map<String, Object> membership = first(rows);
            if (membership == null) {
                UUID branchUuid = UUID.fromString(branchId);
                UUID departmentUuid = UUID.fromString(departmentId);
                Instant joinedAt = Instant.now();
                LocalDate validFrom = LocalDate.now();
                Map<String, Object> params = new HashMap<>();
                params.put("user_id", userId);
                params.put("branch_id", branchUuid);
                params.put("department_id", departmentUuid);
                params.put("direct_manager_user_id", null);
                params.put("is_primary", true);
                params.put("joined_at", joinedAt);
                params.put("valid_from", validFrom);
                params.put("valid_to", null);
                params.put("status", "ACTIVE");
                PluginSqlQuery sql = PluginSqlQuery.writeReturning(
                    SQL_MEMBERSHIP_INSERT,
                    Arrays.asList(tenantId, userId, branchUuid, departmentUuid, null,
                        true, joinedAt, validFrom, null, "ACTIVE"));
                membership = first(client.write("membership.insert", sql, params).rows());
                created = true;
            }
            membershipId = text(membership.get("id"));
        }

        return new BootstrapResult(branchId, departmentId, membershipId, created);
    }

    private Map<String, Object> insertDefaultDepartment(String branchId, String code, String name) {
        UUID branchUuid = UUID.fromString(branchId);
        Map<String, Object> params = new HashMap<>();
        params.put("branch_id", branchUuid);
        params.put("parent_id", null);
        params.put("code", code);
        params.put("name", name);
        params.put("manager_user_id", null);
        params.put("status", "ACTIVE");
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
            SQL_DEPARTMENT_INSERT,
            Arrays.asList(tenantId(), branchUuid, null, code, name, null, "ACTIVE"));
        return first(client.write("department.insert", sql, params).rows());
    }

    private OrgBranch requireBranch(UUID id) {
        if (id == null) {
            throw new ApiException(400, OrganizationErrorCode.BRANCH_REQUIRED, "branch_id is required");
        }
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_BRANCH_GET,
            SQL_BRANCH_GET_COUNT,
            Arrays.asList(tenantId, id, 1, 0),
            Arrays.asList(tenantId, id));
        List<Map<String, Object>> rows = client.query("branch.get", sql, Map.of("id", id)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, OrganizationErrorCode.BRANCH_NOT_FOUND,
                "Branch not found", Map.of("branch_id", id.toString()));
        }
        return OrgBranch.from(rows.get(0));
    }

    private OrgDepartment requireDepartment(UUID id) {
        if (id == null) {
            throw new ApiException(400, "VALIDATION_REQUIRED", "department_id is required");
        }
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_DEPARTMENT_GET,
            SQL_DEPARTMENT_GET_COUNT,
            Arrays.asList(tenantId, id, 1, 0),
            Arrays.asList(tenantId, id));
        List<Map<String, Object>> rows = client.query("department.get", sql, Map.of("id", id)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, OrganizationErrorCode.DEPARTMENT_NOT_FOUND,
                "Department not found", Map.of("department_id", id.toString()));
        }
        return OrgDepartment.from(rows.get(0));
    }

    private OrgMembership requireMembership(UUID id) {
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_MEMBERSHIP_GET,
            SQL_MEMBERSHIP_GET_COUNT,
            Arrays.asList(tenantId, id, 1, 0),
            Arrays.asList(tenantId, id));
        List<Map<String, Object>> rows = client.query("membership.get", sql, Map.of("id", id)).rows();
        if (rows.isEmpty()) {
            throw new ApiException(404, OrganizationErrorCode.MEMBERSHIP_NOT_FOUND,
                "Membership not found", Map.of("membership_id", id.toString()));
        }
        return OrgMembership.from(rows.get(0));
    }

    private List<Map<String, Object>> queryBranchList() {
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_BRANCH_LIST,
            SQL_BRANCH_LIST_COUNT,
            Arrays.asList(tenantId, DEFAULT_LIST_PAGE_SIZE, 0),
            Arrays.asList(tenantId));
        return client.query("branch.list", sql, Map.of()).rows();
    }

    private List<Map<String, Object>> queryDepartmentList() {
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_DEPARTMENT_LIST,
            SQL_DEPARTMENT_LIST_COUNT,
            Arrays.asList(tenantId, DEFAULT_LIST_PAGE_SIZE, 0),
            Arrays.asList(tenantId));
        return client.query("department.list", sql, Map.of()).rows();
    }

    private List<Map<String, Object>> queryMembershipList(UUID userId) {
        UUID tenantId = tenantId();
        if (userId == null) {
            PluginSqlQuery sql = PluginSqlQuery.readPage(
                SQL_MEMBERSHIP_LIST_UNFILTERED,
                SQL_MEMBERSHIP_LIST_ALL_COUNT,
                Arrays.asList(tenantId, DEFAULT_LIST_PAGE_SIZE, 0),
                Arrays.asList(tenantId));
            return client.query("membership.list", sql, Map.of()).rows();
        }
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_MEMBERSHIP_LIST_BY_USER,
            SQL_MEMBERSHIP_LIST_BY_USER_COUNT,
            Arrays.asList(tenantId, userId, DEFAULT_LIST_PAGE_SIZE, 0),
            Arrays.asList(tenantId, userId));
        return client.query("membership.list", sql, Map.of("user_id", userId)).rows();
    }

    private List<Map<String, Object>> queryBranchAccessList(UUID userId) {
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
            SQL_BRANCH_ACCESS_LIST,
            SQL_BRANCH_ACCESS_LIST_COUNT,
            Arrays.asList(tenantId, userId, DEFAULT_LIST_PAGE_SIZE, 0),
            Arrays.asList(tenantId, userId));
        return client.query("branch_access.list", sql, Map.of("user_id", userId)).rows();
    }

    private Map<String, Object> branchByCode(String code, UUID excludeId) {
        return queryBranchList().stream()
            .filter(row -> code.equalsIgnoreCase(text(row.get("code"))))
            .filter(row -> excludeId == null || !excludeId.toString().equals(text(row.get("id"))))
            .findFirst().orElse(null);
    }

    private Map<String, Object> departmentByCode(String code, UUID excludeId) {
        return queryDepartmentList().stream()
            .filter(row -> code.equalsIgnoreCase(text(row.get("code"))))
            .filter(row -> excludeId == null || !excludeId.toString().equals(text(row.get("id"))))
            .findFirst().orElse(null);
    }

    private void ensureNoCycle(UUID id, UUID parentId) {
        Map<UUID, UUID> parentById = new HashMap<>();
        for (Map<String, Object> row : queryDepartmentList()) {
            OrgDepartment item = OrgDepartment.from(row);
            parentById.put(item.id, item.parentId);
        }
        Set<UUID> seen = new HashSet<>();
        UUID cursor = parentId;
        while (cursor != null) {
            if (!seen.add(cursor)) {
                throw new ApiException(400, OrganizationErrorCode.DEPARTMENT_CYCLE,
                    "Department hierarchy cycle detected", Map.of());
            }
            if (cursor.equals(id)) {
                throw new ApiException(400, OrganizationErrorCode.DEPARTMENT_CYCLE,
                    "Department hierarchy cycle detected", Map.of());
            }
            cursor = parentById.get(cursor);
        }
    }

    private void ensurePrimaryAvailable(UUID userId, UUID excludeId) {
        if (userId == null) {
            throw new ApiException(400, "VALIDATION_REQUIRED", "user_id is required");
        }
        boolean exists = queryMembershipList(userId).stream()
            .map(OrgMembership::from)
            .anyMatch(m -> Boolean.TRUE.equals(m.isPrimary)
                && "ACTIVE".equals(m.status)
                && (excludeId == null || !excludeId.equals(m.id)));
        if (exists) {
            throw new ApiException(409, OrganizationErrorCode.MEMBERSHIP_PRIMARY_EXISTS,
                "User already has a primary membership", Map.of("user_id", userId.toString()));
        }
    }

    private void ensurePrimaryBranchAccessAvailable(UUID userId, UUID excludeId) {
        if (userId == null) {
            throw new ApiException(400, "VALIDATION_REQUIRED", "user_id is required");
        }
        boolean exists = queryBranchAccessList(userId).stream()
            .map(OrgBranchAccess::from)
            .anyMatch(a -> Boolean.TRUE.equals(a.isPrimary)
                && "ACTIVE".equals(a.status)
                && (excludeId == null || !excludeId.equals(a.id)));
        if (exists) {
            throw new ApiException(409, OrganizationErrorCode.BRANCH_ACCESS_PRIMARY_EXISTS,
                "User already has a primary branch access", Map.of("user_id", userId.toString()));
        }
    }

    private void emit(String eventType, Object aggregateId, Map<String, Object> payload) {
        UUID aggregateUuid = UUID.fromString(String.valueOf(aggregateId));
        String serializedPayload;
        try {
            serializedPayload = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            serializedPayload = "{}";
        }
        Map<String, Object> params = new HashMap<>();
        params.put("event_type", eventType);
        params.put("aggregate_id", aggregateUuid);
        params.put("payload", serializedPayload);
        params.put("status", "PENDING");
        params.put("retry_count", 0);
        params.put("next_retry_at", null);
        PluginSqlQuery sql = PluginSqlQuery.write(
            SQL_OUTBOX_INSERT,
            Arrays.asList(tenantId(), eventType, aggregateUuid, serializedPayload, "PENDING", 0, null));
        client.write("outbox.insert", sql, params);
    }

    private UUID tenantId() {
        return context == null ? null : context.tenantId();
    }

    private static void requireBody(Object request) {
        if (request == null) {
            throw new ApiException(400, "VALIDATION_REQUIRED", "Request body is required");
        }
    }

    private static Map<String, Object> first(List<Map<String, Object>> rows) {
        return rows == null || rows.isEmpty() ? null : rows.get(0);
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
