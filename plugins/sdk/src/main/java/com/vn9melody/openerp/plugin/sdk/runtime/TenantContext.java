package com.vn9melody.openerp.plugin.sdk.runtime;

import jakarta.enterprise.context.RequestScoped;
import java.util.Set;
import java.util.UUID;

/** Request-scoped caller context populated by {@link TenantContextFilter}. */
@RequestScoped
public class TenantContext {

    private UUID tenantId;
    private UUID userId;
    private Set<String> roleCodes = Set.of();
    private Set<UUID> roleIds = Set.of();
    private Set<String> permissions = Set.of();
    private Set<UUID> branchIds = Set.of();
    private String serviceToken;
    private boolean platform;

    public UUID tenantId() {
        return tenantId;
    }

    public UUID userId() {
        return userId;
    }

    public Set<String> roleCodes() {
        return roleCodes;
    }

    public Set<UUID> roleIds() {
        return roleIds;
    }

    public Set<String> permissions() {
        return permissions;
    }

    public Set<UUID> branchIds() {
        return branchIds;
    }

    public boolean platform() {
        return platform;
    }

    /** Short-lived data-gateway token minted per request by the core gateway. */
    public String serviceToken() {
        return serviceToken;
    }

    public UserContext user() {
        return new UserContext(tenantId, userId, roleCodes, permissions, platform);
    }

    void set(UUID tenantId, UUID userId, Set<String> roleCodes, Set<String> permissions,
             Set<UUID> branchIds, boolean platform) {
        set(tenantId, userId, roleCodes, Set.of(), permissions, branchIds, platform);
    }

    void set(UUID tenantId, UUID userId, Set<String> roleCodes, Set<UUID> roleIds, Set<String> permissions,
             Set<UUID> branchIds, boolean platform) {
        this.tenantId = tenantId;
        this.userId = userId;
        this.roleCodes = roleCodes;
        this.roleIds = roleIds == null ? Set.of() : roleIds;
        this.permissions = permissions;
        this.branchIds = branchIds == null ? Set.of() : branchIds;
        this.platform = platform;
    }

    void setServiceToken(String serviceToken) {
        this.serviceToken = serviceToken;
    }
}
