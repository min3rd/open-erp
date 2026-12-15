package com.vn9melody.openerp.plugins.organization.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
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
import com.vn9melody.openerp.plugins.organization.repository.OrganizationRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Organization use cases. All data access goes through the typed
 * {@link OrganizationRepository}; no SQL/table/column string or query descriptor
 * lives in this service (ADR-S21-004 D-01, AC-S21-08/19).
 */
@ApplicationScoped
public class OrganizationService {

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
    OrganizationRepository repository;

    @Inject
    TenantContext context;

    @Inject
    ObjectMapper objectMapper;

    public void setRepository(OrganizationRepository repository) {
        this.repository = repository;
    }

    public void setContext(TenantContext context) {
        this.context = context;
    }

    public void setObjectMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<BranchResponse> listBranches() {
        return repository.listBranches(tenantId()).stream()
            .map(OrgBranch::from).map(BranchResponse::from).toList();
    }

    public List<DepartmentResponse> listDepartments() {
        return repository.listDepartments(tenantId()).stream()
            .map(OrgDepartment::from).map(DepartmentResponse::from).toList();
    }

    public List<MembershipResponse> listMemberships(UUID userId) {
        return repository.listMemberships(tenantId(), userId).stream()
            .map(OrgMembership::from).map(MembershipResponse::from).toList();
    }

    public List<MembershipResponse> listAllMemberships() {
        return repository.listMemberships(tenantId(), null).stream()
            .map(OrgMembership::from).map(MembershipResponse::from).toList();
    }

    public List<BranchAccessResponse> listBranchAccess(UUID userId) {
        return repository.listBranchAccess(tenantId(), userId).stream()
            .map(OrgBranchAccess::from).map(BranchAccessResponse::from).toList();
    }

    public List<BranchAccessResponse> listAllBranchAccess() {
        return repository.listBranchAccess(tenantId(), null).stream()
            .map(OrgBranchAccess::from).map(BranchAccessResponse::from).toList();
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
        Map<String, Object> row = repository.insertBranch(tenantId(), code, name, request.phone(),
            request.address(), isDefault, status);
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
        Map<String, Object> row = repository.updateBranch(tenantId(), id, code, name, request.phone(),
            request.address(), isDefault, status);
        emit("BRANCH_UPSERTED", id, Map.of("code", code, "name", name));
        return BranchResponse.from(OrgBranch.from(row));
    }

    public BranchResponse archiveBranch(UUID id, BranchRequest request) {
        OrgBranch existing = requireBranch(id);
        boolean hasActiveDepartments = repository.listDepartments(tenantId()).stream()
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
        Map<String, Object> row = repository.insertDepartment(tenantId(), branch.id, request.parentId(),
            code, name, request.managerUserId(), status);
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
        Map<String, Object> row = repository.updateDepartment(tenantId(), id, branch.id, request.parentId(),
            code, name, request.managerUserId(), status);
        emit("DEPARTMENT_TREE_CHANGED", id, Map.of("code", code));
        return DepartmentResponse.from(OrgDepartment.from(row));
    }

    public DepartmentResponse archiveDepartment(UUID id, DepartmentRequest request) {
        OrgDepartment existing = requireDepartment(id);
        boolean hasChildren = repository.listDepartments(tenantId()).stream()
            .map(OrgDepartment::from)
            .anyMatch(d -> id.equals(d.parentId) && "ACTIVE".equals(d.status));
        if (hasChildren) {
            throw new ApiException(409, OrganizationErrorCode.DEPARTMENT_IN_USE,
                "Department still has child departments", Map.of("department_id", id.toString()));
        }
        long activeMembers = repository.listMembershipsByDepartment(tenantId(), id).stream()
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
        Map<String, Object> row = repository.insertMembership(tenantId(), request.userId(), branch.id,
            department.id, request.directManagerUserId(), isPrimary, joinedAt, from, request.validTo(), status);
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
        Map<String, Object> row = repository.updateMembership(tenantId(), id, branch.id, department.id,
            request.directManagerUserId(), isPrimary, from, request.validTo(), status);
        emit("MEMBERSHIP_UPSERTED", id, Map.of("user_id", String.valueOf(existing.userId)));
        return MembershipResponse.from(OrgMembership.from(row));
    }

    public void deleteMembership(UUID id) {
        OrgMembership existing = requireMembership(id);
        repository.deleteMembership(tenantId(), id);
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
        Map<String, Object> row = repository.insertBranchAccess(tenantId(), request.userId(), branch.id,
            isPrimary, canManage, assignedAt, from, request.validTo(), status);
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
        Map<String, Object> row = repository.updateBranchAccess(tenantId(), id, branch.id, isPrimary,
            canManage, from, request.validTo(), status);
        emit("BRANCH_ACCESS_UPSERTED", id, Map.of("user_id", String.valueOf(request.userId())));
        return BranchAccessResponse.from(OrgBranchAccess.from(row));
    }

    public void deleteBranchAccess(UUID id) {
        repository.deleteBranchAccess(tenantId(), id);
        emit("BRANCH_ACCESS_REMOVED", id, Map.of());
    }

    /** Idempotent tenant bootstrap: HQ branch + GENERAL department + owner membership. */
    public BootstrapResult bootstrap() {
        UUID userId = context.userId();
        UUID tenantId = context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, OrganizationErrorCode.BOOTSTRAP_TENANT_REQUIRED,
                "Tenant context is required");
        }

        List<Map<String, Object>> branchRows = repository.listBranches(tenantId);
        Map<String, Object> branchRow = first(branchRows);
        boolean created = branchRow == null;
        if (branchRow == null) {
            branchRow = repository.insertBranch(tenantId, "HQ", "Trụ sở chính", null, null, true, "ACTIVE");
        }
        String branchId = text(branchRow.get("id"));

        List<Map<String, Object>> departmentRows = repository.listDepartments(tenantId);
        boolean hasGeneral = departmentRows.stream()
            .anyMatch(row -> "GENERAL".equals(text(row.get("code"))));
        Map<String, Object> departmentRow = departmentRows.stream()
            .filter(row -> "GENERAL".equals(text(row.get("code"))))
            .findFirst().orElse(null);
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
            List<Map<String, Object>> rows = repository.listMemberships(tenantId, userId);
            Map<String, Object> membership = first(rows);
            if (membership == null) {
                membership = repository.insertMembership(tenantId, userId, UUID.fromString(branchId),
                    UUID.fromString(departmentId), null, true, Instant.now(), LocalDate.now(), null, "ACTIVE");
                created = true;
            }
            membershipId = text(membership.get("id"));
        }

        return new BootstrapResult(branchId, departmentId, membershipId, created);
    }

    private Map<String, Object> insertDefaultDepartment(String branchId, String code, String name) {
        return repository.insertDepartment(tenantId(), UUID.fromString(branchId), null, code, name,
            null, "ACTIVE");
    }

    private OrgBranch requireBranch(UUID id) {
        if (id == null) {
            throw new ApiException(400, OrganizationErrorCode.BRANCH_REQUIRED, "branch_id is required");
        }
        List<Map<String, Object>> rows = repository.getBranch(tenantId(), id);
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
        List<Map<String, Object>> rows = repository.getDepartment(tenantId(), id);
        if (rows.isEmpty()) {
            throw new ApiException(404, OrganizationErrorCode.DEPARTMENT_NOT_FOUND,
                "Department not found", Map.of("department_id", id.toString()));
        }
        return OrgDepartment.from(rows.get(0));
    }

    private OrgMembership requireMembership(UUID id) {
        List<Map<String, Object>> rows = repository.getMembership(tenantId(), id);
        if (rows.isEmpty()) {
            throw new ApiException(404, OrganizationErrorCode.MEMBERSHIP_NOT_FOUND,
                "Membership not found", Map.of("membership_id", id.toString()));
        }
        return OrgMembership.from(rows.get(0));
    }

    private Map<String, Object> branchByCode(String code, UUID excludeId) {
        return repository.listBranches(tenantId()).stream()
            .filter(row -> code.equalsIgnoreCase(text(row.get("code"))))
            .filter(row -> excludeId == null || !excludeId.toString().equals(text(row.get("id"))))
            .findFirst().orElse(null);
    }

    private Map<String, Object> departmentByCode(String code, UUID excludeId) {
        return repository.listDepartments(tenantId()).stream()
            .filter(row -> code.equalsIgnoreCase(text(row.get("code"))))
            .filter(row -> excludeId == null || !excludeId.toString().equals(text(row.get("id"))))
            .findFirst().orElse(null);
    }

    private void ensureNoCycle(UUID id, UUID parentId) {
        Map<UUID, UUID> parentById = new HashMap<>();
        for (Map<String, Object> row : repository.listDepartments(tenantId())) {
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
        boolean exists = repository.listMemberships(tenantId(), userId).stream()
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
        boolean exists = repository.listBranchAccess(tenantId(), userId).stream()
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
        repository.emit(tenantId(), eventType, aggregateUuid, serializedPayload);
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
