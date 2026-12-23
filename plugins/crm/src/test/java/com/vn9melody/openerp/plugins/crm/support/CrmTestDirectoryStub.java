package com.vn9melody.openerp.plugins.crm.support;

import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.IamDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Test-only in-process directory stub implementing the SDK directory ports
 * (employee, organization, IAM) so CRM tests can exercise data scope, referral
 * validation, routing, workflow role resolution and display names without a
 * REST hop. Not a mock DB: all CRM data is persisted in real PostgreSQL.
 */
@ApplicationScoped
public class CrmTestDirectoryStub
        implements OrganizationDirectoryPort, EmployeeDirectoryPort, IamDirectoryPort {

    public record BranchRow(UUID id, String code, String name, boolean isDefault) {}

    public record EmployeeRow(UUID employeeId, UUID userId, String employeeCode, String fullName,
                              String status, LocalDate exitDate, UUID branchId,
                              UUID departmentId, UUID managerEmployeeId) {}

    private static volatile List<BranchRow> branches = List.of();
    private static volatile List<EmployeeRow> employees = List.of();
    private static volatile List<String> tenantAdmins = List.of();
    private static volatile Map<String, List<String>> roleUsers = Map.of();

    public static void reset() {
        branches = List.of();
        employees = List.of();
        tenantAdmins = List.of();
        roleUsers = Map.of();
    }

    public static void addBranch(UUID id, String code, String name, boolean isDefault) {
        List<BranchRow> next = new ArrayList<>(branches);
        next.add(new BranchRow(id, code, name, isDefault));
        branches = List.copyOf(next);
    }

    /** Employee id equals user id in tests to keep directory resolution simple. */
    public static void addEmployee(UUID id, String code, String fullName, UUID branchId,
                                   UUID departmentId, UUID managerEmployeeId) {
        addEmployee(id, id, code, fullName, "ACTIVE", null, branchId, departmentId,
            managerEmployeeId);
    }

    public static void addEmployee(UUID employeeId, UUID userId, String code, String fullName,
                                   String status, LocalDate exitDate, UUID branchId,
                                   UUID departmentId, UUID managerEmployeeId) {
        List<EmployeeRow> next = new ArrayList<>(employees);
        next.add(new EmployeeRow(employeeId, userId, code, fullName, status, exitDate, branchId,
            departmentId, managerEmployeeId));
        employees = List.copyOf(next);
    }

    public static void setTenantAdmins(List<String> admins) {
        tenantAdmins = admins == null ? List.of() : List.copyOf(admins);
    }

    /** Registers an active tenant user holding the given business role code. */
    public static void addRoleUser(String roleCode, UUID userId) {
        if (roleCode == null || roleCode.isBlank() || userId == null) {
            return;
        }
        String key = roleCode.trim().toUpperCase(Locale.ROOT);
        List<String> next = new ArrayList<>(roleUsers.getOrDefault(key, List.of()));
        String value = userId.toString();
        if (!next.contains(value)) {
            next.add(value);
        }
        Map<String, List<String>> copy = new LinkedHashMap<>(roleUsers);
        copy.put(key, List.copyOf(next));
        roleUsers = Map.copyOf(copy);
    }

    public static void setRoleUsers(String roleCode, List<String> userIds) {
        if (roleCode == null || roleCode.isBlank()) {
            return;
        }
        String key = roleCode.trim().toUpperCase(Locale.ROOT);
        Map<String, List<String>> copy = new LinkedHashMap<>(roleUsers);
        if (userIds == null || userIds.isEmpty()) {
            copy.remove(key);
        } else {
            copy.put(key, List.copyOf(userIds));
        }
        roleUsers = Map.copyOf(copy);
    }

    // ------------------------------------------------------------------
    // OrganizationDirectoryPort
    // ------------------------------------------------------------------

    @Override
    public PageResult<BranchView> listBranches(String status, int page, int size) {
        int safeSize = size <= 0 ? 20 : size;
        int safePage = Math.max(0, page);
        Instant now = Instant.now();
        List<BranchView> rows = branches.stream()
            .map(b -> new BranchView(b.id(), b.code(), b.name(), null, null, b.isDefault(), "ACTIVE",
                now, now))
            .toList();
        return slice(rows, safePage, safeSize);
    }

    @Override
    public PageResult<DepartmentView> listDepartments(String status, int page, int size) {
        return PageResult.empty(Math.max(0, page), size <= 0 ? 20 : size);
    }

    // ------------------------------------------------------------------
    // EmployeeDirectoryPort
    // ------------------------------------------------------------------

    @Override
    public Optional<EmployeeIdentityView> findIdentity(UUID employeeId) {
        return employees.stream().filter(e -> e.employeeId().equals(employeeId)).findFirst()
            .map(CrmTestDirectoryStub::identity);
    }

    @Override
    public PageResult<EmployeeIdentityView> listIdentities(String status, int page, int size) {
        int safeSize = size <= 0 ? 20 : size;
        int safePage = Math.max(0, page);
        List<EmployeeIdentityView> rows = employees.stream()
            .filter(e -> status == null || status.equalsIgnoreCase(e.status()))
            .map(CrmTestDirectoryStub::identity).toList();
        return slice(rows, safePage, safeSize);
    }

    @Override
    public Optional<EmployeeIdentityView> findIdentityByUserId(UUID userId) {
        return employees.stream().filter(e -> userId != null && userId.equals(e.userId()))
            .findFirst().map(CrmTestDirectoryStub::identity);
    }

    @Override
    public Optional<EmployeeIdentityView> findIdentityByCode(String employeeCode) {
        return employees.stream().filter(e -> e.employeeCode().equalsIgnoreCase(employeeCode))
            .findFirst().map(CrmTestDirectoryStub::identity);
    }

    @Override
    public PageResult<EmployeeAssignmentView> listAssignments(UUID employeeId, int page, int size) {
        int safeSize = size <= 0 ? 20 : size;
        int safePage = Math.max(0, page);
        Optional<EmployeeRow> found = employees.stream()
            .filter(e -> e.employeeId().equals(employeeId)).findFirst();
        if (found.isEmpty()) {
            return PageResult.empty(safePage, safeSize);
        }
        EmployeeRow row = found.get();
        EmployeeAssignmentView view = new EmployeeAssignmentView(row.employeeId(), row.employeeId(),
            row.branchId(), row.departmentId(), null, row.managerEmployeeId(), Boolean.TRUE, null,
            null, "ACTIVE", Instant.now());
        return new PageResult<>(List.of(view), safePage, safeSize, 1, 1);
    }

    @Override
    public Optional<EmployeeProfileView> findProfile(UUID employeeId) {
        return employees.stream().filter(e -> e.employeeId().equals(employeeId)).findFirst()
            .map(CrmTestDirectoryStub::profile);
    }

    @Override
    public PageResult<EmployeeProfileView> listProfiles(String status, int page, int size) {
        int safeSize = size <= 0 ? 20 : size;
        int safePage = Math.max(0, page);
        List<EmployeeProfileView> rows = employees.stream()
            .filter(e -> status == null || status.equalsIgnoreCase(e.status()))
            .map(CrmTestDirectoryStub::profile).toList();
        return slice(rows, safePage, safeSize);
    }

    // ------------------------------------------------------------------
    // IamDirectoryPort
    // ------------------------------------------------------------------

    @Override
    public OffboardingDecision offboardingCheck(UUID userId) {
        return new OffboardingDecision(false, false, false, 0, 0, List.of());
    }

    @Override
    public List<String> listTenantAdmins() {
        return tenantAdmins;
    }

    @Override
    public List<String> listUsersByRole(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return List.of();
        }
        return roleUsers.getOrDefault(roleCode.trim().toUpperCase(Locale.ROOT), List.of());
    }

    // ------------------------------------------------------------------
    // Mapping helpers
    // ------------------------------------------------------------------

    private static EmployeeIdentityView identity(EmployeeRow e) {
        return new EmployeeIdentityView(e.employeeId(), e.employeeCode(), e.fullName(), e.userId(),
            e.status(), "FULL_TIME", e.exitDate(), Instant.now());
    }

    private static EmployeeProfileView profile(EmployeeRow e) {
        return new EmployeeProfileView(e.employeeId(), e.employeeCode(), e.userId(), e.status(),
            "FULL_TIME", e.fullName(), null, null, null, null, null, null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null, null, e.exitDate(),
            null, Instant.now(), Instant.now());
    }

    private static <T> PageResult<T> slice(List<T> rows, int page, int size) {
        int from = Math.min(page * size, rows.size());
        List<T> items = rows.subList(from, Math.min(from + size, rows.size()));
        int totalPages = rows.isEmpty() ? 0 : (int) Math.ceil(rows.size() / (double) size);
        return new PageResult<>(items, page, size, rows.size(), totalPages);
    }

    public static Map<UUID, String> employeeNames() {
        Map<UUID, String> out = new LinkedHashMap<>();
        for (EmployeeRow row : employees) {
            out.put(row.employeeId(), row.fullName());
        }
        return out;
    }
}
