package com.vn9melody.openerp.plugins.inventory.support;

import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Test-only in-process directory port implementation. Lets tests exercise the
 * optional OrganizationDirectoryPort (branch options/validation) and
 * EmployeeDirectoryPort (display names) without a REST hop. The production
 * plugin only depends on the SDK interfaces and falls back to null/available=false
 * when no implementation is present.
 */
@ApplicationScoped
public class TestDirectoryStub implements OrganizationDirectoryPort, EmployeeDirectoryPort {

    public record BranchRow(UUID id, String code, String name, String status) {}

    private static volatile List<BranchRow> branches = List.of();
    private static volatile Map<UUID, String> userNames = Map.of();
    private static volatile boolean failBranches;

    public static void reset() {
        branches = List.of();
        userNames = Map.of();
        failBranches = false;
    }

    public static void setBranches(List<BranchRow> rows) {
        branches = rows == null ? List.of() : List.copyOf(rows);
    }

    public static void setUserNames(Map<UUID, String> names) {
        userNames = names == null ? Map.of() : new LinkedHashMap<>(names);
    }

    public static void failBranches(boolean fail) {
        failBranches = fail;
    }

    @Override
    public PageResult<BranchView> listBranches(String status, int page, int size) {
        if (failBranches) {
            throw new IllegalStateException("directory unavailable");
        }
        int safeSize = size <= 0 ? 20 : size;
        int safePage = Math.max(0, page);
        List<BranchView> filtered = new ArrayList<>();
        for (BranchRow row : branches) {
            if (status != null && row.status() != null
                && !status.equalsIgnoreCase(row.status())) {
                continue;
            }
            filtered.add(new BranchView(row.id(), row.code(), row.name(), null, null, false,
                row.status(), Instant.now(), Instant.now()));
        }
        int from = Math.min(safePage * safeSize, filtered.size());
        List<BranchView> slice = filtered.subList(from, Math.min(from + safeSize, filtered.size()));
        return new PageResult<>(slice, safePage, safeSize, filtered.size(),
            filtered.isEmpty() ? 0 : (filtered.size() + safeSize - 1) / safeSize);
    }

    @Override
    public PageResult<DepartmentView> listDepartments(String status, int page, int size) {
        return PageResult.empty(Math.max(0, page), size <= 0 ? 20 : size);
    }

    @Override
    public Optional<EmployeeIdentityView> findIdentity(UUID employeeId) {
        String name = userNames.get(employeeId);
        return name == null ? Optional.empty() : Optional.of(view(employeeId, name));
    }

    @Override
    public PageResult<EmployeeIdentityView> listIdentities(String status, int page, int size) {
        int safeSize = size <= 0 ? 20 : size;
        int safePage = Math.max(0, page);
        List<EmployeeIdentityView> all = new ArrayList<>();
        for (Map.Entry<UUID, String> e : userNames.entrySet()) {
            all.add(view(e.getKey(), e.getValue()));
        }
        int from = Math.min(safePage * safeSize, all.size());
        List<EmployeeIdentityView> slice = all.subList(from, Math.min(from + safeSize, all.size()));
        return new PageResult<>(slice, safePage, safeSize, all.size(),
            all.isEmpty() ? 0 : (all.size() + safeSize - 1) / safeSize);
    }

    @Override
    public Optional<EmployeeIdentityView> findIdentityByUserId(UUID userId) {
        String name = userNames.get(userId);
        return name == null ? Optional.empty() : Optional.of(view(userId, name));
    }

    @Override
    public Optional<EmployeeIdentityView> findIdentityByCode(String employeeCode) {
        return Optional.empty();
    }

    @Override
    public PageResult<EmployeeAssignmentView> listAssignments(UUID employeeId, int page, int size) {
        return PageResult.empty(Math.max(0, page), size <= 0 ? 20 : size);
    }

    @Override
    public Optional<EmployeeProfileView> findProfile(UUID employeeId) {
        return Optional.empty();
    }

    @Override
    public PageResult<EmployeeProfileView> listProfiles(String status, int page, int size) {
        return PageResult.empty(Math.max(0, page), size <= 0 ? 20 : size);
    }

    private static EmployeeIdentityView view(UUID userId, String fullName) {
        return new EmployeeIdentityView(userId, null, fullName, userId, "ACTIVE", null, null,
            Instant.now());
    }
}
