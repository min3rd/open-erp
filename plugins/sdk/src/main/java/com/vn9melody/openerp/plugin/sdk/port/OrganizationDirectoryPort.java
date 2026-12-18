package com.vn9melody.openerp.plugin.sdk.port;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * In-process directory port implemented by {@code org-structure} and consumed
 * by attendance and document-template (Sprint 22 / ADR-S22-002 §2.5.2 X1, X6;
 * replaces the cross-plugin contract view reads). Tenant always comes from the
 * authenticated {@code TenantContext}; the returned rows keep the column keys
 * of the former contract views so consumers do not change behaviour.
 */
public interface OrganizationDirectoryPort {

    /** Branches ordered by {@code is_default DESC, code ASC}. */
    PageResult<BranchView> listBranches(String status, int page, int size);

    /** Departments ordered by {@code code ASC}. */
    PageResult<DepartmentView> listDepartments(String status, int page, int size);

    record BranchView(UUID id, String code, String name, String phone, String address,
                      boolean isDefault, String status, Instant createdAt, Instant updatedAt) {

        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("code", code);
            row.put("name", name);
            row.put("phone", phone);
            row.put("address", address);
            row.put("is_default", isDefault);
            row.put("status", status);
            row.put("created_at", createdAt);
            row.put("updated_at", updatedAt);
            return row;
        }
    }

    record DepartmentView(UUID id, UUID branchId, UUID parentId, String code, String name,
                          UUID managerUserId, String status, Instant createdAt, Instant updatedAt) {

        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("branch_id", branchId);
            row.put("parent_id", parentId);
            row.put("code", code);
            row.put("name", name);
            row.put("manager_user_id", managerUserId);
            row.put("status", status);
            row.put("created_at", createdAt);
            row.put("updated_at", updatedAt);
            return row;
        }
    }
}
