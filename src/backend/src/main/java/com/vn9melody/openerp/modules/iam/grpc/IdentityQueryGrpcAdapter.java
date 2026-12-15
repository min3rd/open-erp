package com.vn9melody.openerp.modules.iam.grpc;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;

/**
 * Typed data-plane adapter for {@code EmployeeQueryService.OffboardingCheck},
 * {@code TenantAdminQueryService.List} and {@code ListActiveTenants} (DES-API
 * 1.7 §20.1, proto package {@code openerp.crossplugin.v1}). Replaces the removed
 * REST data paths for offboarding checks, tenant-admin listing and active-tenant
 * listing (see the deletion list in DES-API 1.7 §20.3).
 *
 * <p>Tenant and plugin identity come only from verified gRPC metadata, not
 * from query parameters or headers. Queries hit Core-owned identity tables with
 * bound parameters. Transport binding to generated stubs is pending
 * REFACTOR-10's canonical proto; this is the typed, transport-agnostic stub.</p>
 */
@ApplicationScoped
public class IdentityQueryGrpcAdapter {

    public record GrpcCaller(UUID tenantId, String pluginKey, String traceId) {
        public GrpcCaller {
            if (tenantId == null) {
                throw new ApiException(401, "TENANT_CONTEXT_REQUIRED", "tenant metadata is required");
            }
        }
    }

    /** Mirrors proto {@code OffboardingResult}. */
    public record OffboardingResult(boolean lastOwner, boolean lastAdmin, boolean platformRole,
                                    long ownerCount, long adminCount, List<String> platformRoles) {}

    /** Mirrors proto {@code AdminList} / {@code TenantList}. */
    public record IdList(List<String> items) {}

    @Inject
    EntityManager entityManager;

    @Inject
    TenantPluginRepository tenantPluginRepository;

    public OffboardingResult offboardingCheck(GrpcCaller caller, UUID userId) {
        if (userId == null) {
            throw new ApiException(404, "TENANT_USER_NOT_FOUND", "user_id is required");
        }
        @SuppressWarnings("unchecked")
        List<?> roleRows = entityManager.createNativeQuery(
                        "select role from user_tenants where user_id = ?1 and tenant_id = ?2")
                .setParameter(1, userId).setParameter(2, caller.tenantId()).getResultList();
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
                """, caller.tenantId());
        long adminCount = count("""
                select count(distinct user_id) from (
                  select user_id from user_tenants where tenant_id = ?1 and role in ('ADMIN', 'TENANT_ADMIN')
                  union
                  select ur.user_id from user_roles ur join roles r on r.id = ur.role_id
                  where ur.tenant_id = ?1 and r.code = 'TENANT_ADMIN') x
                """, caller.tenantId());
        @SuppressWarnings("unchecked")
        List<String> platformRoles = entityManager.createNativeQuery(
                        "select role from platform_super_admins where user_id = ?1 "
                                + "and status in ('ACTIVE', 'INVITED')")
                .setParameter(1, userId).getResultList();
        return new OffboardingResult("OWNER".equals(role) && ownerCount <= 1,
                ("ADMIN".equals(role) || "TENANT_ADMIN".equals(role)) && adminCount <= 1,
                !platformRoles.isEmpty(), ownerCount, adminCount, platformRoles);
    }

    public IdList listTenantAdmins(GrpcCaller caller) {
        @SuppressWarnings("unchecked")
        List<String> userIds = entityManager.createNativeQuery("""
                SELECT ur.user_id::text FROM user_roles ur
                JOIN roles r ON r.id = ur.role_id
                JOIN users u ON u.id = ur.user_id
                WHERE ur.tenant_id = ?1 AND r.code = 'TENANT_ADMIN' AND u.status = 'ACTIVE'
                """)
                .setParameter(1, caller.tenantId()).getResultList()
                .stream().map(String::valueOf).toList();
        return new IdList(userIds);
    }

    /** Tenant list is scoped to the caller plugin key, never a client query param. */
    public IdList listActiveTenants(GrpcCaller caller) {
        if (caller.pluginKey() == null || caller.pluginKey().isBlank()) {
            throw new ApiException(403, "TENANT_LIST_PLUGIN_MISMATCH",
                    "plugin_key metadata is required");
        }
        List<String> tenantIds = tenantPluginRepository
                .list("pluginKey = ?1 and status = ?2", caller.pluginKey(),
                        TenantPluginStatus.ACTIVE)
                .stream().map(ledger -> ledger.tenantId.toString()).toList();
        return new IdList(tenantIds);
    }

    private long count(String sql, UUID tenantId) {
        return ((Number) entityManager.createNativeQuery(sql)
                .setParameter(1, tenantId).getSingleResult()).longValue();
    }
}
