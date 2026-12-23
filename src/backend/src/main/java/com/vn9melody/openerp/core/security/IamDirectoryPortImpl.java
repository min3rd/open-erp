package com.vn9melody.openerp.core.security;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.plugin.sdk.port.IamDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * In-process Core implementation of the SDK {@link IamDirectoryPort}
 * (Sprint 22 / ADR-S22-002 §2.5.1 X12). Replaces the former
 * {@code IdentityQueryGrpcAdapter}: offboarding checks and tenant-admin
 * listings run directly against Core identity tables using the tenant from
 * the authenticated request context.
 */
@ApplicationScoped
public class IamDirectoryPortImpl implements IamDirectoryPort {

    @Inject
    EntityManager entityManager;

    @Inject
    TenantContext tenantContext;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Override
    public OffboardingDecision offboardingCheck(UUID userId) {
        UUID tenantId = requireTenant();
        if (userId == null) {
            throw new ApiException(404, ErrorCode.NOT_FOUND, "user_id is required");
        }
        @SuppressWarnings("unchecked")
        List<?> roleRows = entityManager.createNativeQuery(
                        "select role from user_tenants where user_id = ?1 and tenant_id = ?2")
                .setParameter(1, userId).setParameter(2, tenantId).getResultList();
        if (roleRows.isEmpty()) {
            throw new ApiException(404, "TENANT_USER_NOT_FOUND",
                    "User does not belong to the token tenant");
        }
        String role = String.valueOf(roleRows.get(0));
        long ownerCount = count("""
                select count(distinct user_id) from (
                  select user_id from user_tenants where tenant_id = ?1 and role = 'OWNER'
                  union
                  select ur.user_id from user_roles ur join roles r on r.id = ur.role_id
                  where ur.tenant_id = ?1 and r.code = 'TENANT_OWNER') x
                """, tenantId);
        long adminCount = count("""
                select count(distinct user_id) from (
                  select user_id from user_tenants where tenant_id = ?1 and role in ('ADMIN', 'TENANT_ADMIN')
                  union
                  select ur.user_id from user_roles ur join roles r on r.id = ur.role_id
                  where ur.tenant_id = ?1 and r.code = 'TENANT_ADMIN') x
                """, tenantId);
        @SuppressWarnings("unchecked")
        List<String> platformRoles = entityManager.createNativeQuery(
                        "select role from platform_super_admins where user_id = ?1 "
                                + "and status in ('ACTIVE', 'INVITED')")
                .setParameter(1, userId).getResultList();
        return new OffboardingDecision("OWNER".equals(role) && ownerCount <= 1,
                ("ADMIN".equals(role) || "TENANT_ADMIN".equals(role)) && adminCount <= 1,
                !platformRoles.isEmpty(), ownerCount, adminCount, List.copyOf(platformRoles));
    }

    @Override
    public List<String> listTenantAdmins() {
        UUID tenantId = requireTenant();
        @SuppressWarnings("unchecked")
        List<String> userIds = entityManager.createNativeQuery("""
                SELECT ur.user_id::text FROM user_roles ur
                JOIN roles r ON r.id = ur.role_id
                JOIN users u ON u.id = ur.user_id
                WHERE ur.tenant_id = ?1 AND r.code = 'TENANT_ADMIN' AND u.status = 'ACTIVE'
                """)
                .setParameter(1, tenantId).getResultList()
                .stream().map(String::valueOf).toList();
        return userIds;
    }

    @Override
    public List<String> listUsersByRole(String roleCode) {
        UUID tenantId = requireTenant();
        if (roleCode == null || roleCode.isBlank()) {
            return List.of();
        }
        List<?> rows = entityManager.createNativeQuery("""
                SELECT ur.user_id::text FROM user_roles ur
                JOIN roles r ON r.id = ur.role_id
                JOIN users u ON u.id = ur.user_id
                WHERE ur.tenant_id = ?1 AND r.code = ?2 AND u.status = 'ACTIVE'
                  AND (r.tenant_id IS NULL OR r.tenant_id = ?1)
                """)
                .setParameter(1, tenantId)
                .setParameter(2, roleCode.trim().toUpperCase(Locale.ROOT))
                .getResultList();
        return rows.stream().map(String::valueOf).toList();
    }

    private UUID requireTenant() {
        UUID tenantId = tenantContext != null ? tenantContext.tenantId() : null;
        if (tenantId == null && tenantRequestContext != null) {
            tenantId = tenantRequestContext.getTenantId();
        }
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required for this operation");
        }
        return tenantId;
    }

    private long count(String sql, UUID tenantId) {
        return ((Number) entityManager.createNativeQuery(sql)
                .setParameter(1, tenantId).getSingleResult()).longValue();
    }
}
