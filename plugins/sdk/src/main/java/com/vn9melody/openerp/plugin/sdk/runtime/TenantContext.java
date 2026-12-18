package com.vn9melody.openerp.plugin.sdk.runtime;

import jakarta.enterprise.context.RequestScoped;
import java.util.Set;
import java.util.UUID;

/**
 * Request-scoped caller context. Populated by Core's {@code ModuleAccessFilter}
 * (Sprint 22 / ADR-S22-005 D-043) from the authenticated access token and the
 * tenant security context; module code never reads client headers directly.
 */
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
    private boolean publicSurface;
    private String publicScopeRef;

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

    /** True when the request is authenticated by a PUBLIC_SURFACE Bearer token. */
    public boolean publicSurface() {
        return publicSurface;
    }

    /**
     * Scope reference carried by a PUBLIC_SURFACE token (form slug / device
     * code / signed document token). Module public endpoints must verify it
     * matches the addressed resource; null for tenant tokens.
     */
    public String publicScopeRef() {
        return publicScopeRef;
    }

    public void setPublicScopeRef(String publicScopeRef) {
        this.publicScopeRef = publicScopeRef;
    }

    /** Legacy data-gateway token; always null in the in-process monolith. */
    public String serviceToken() {
        return serviceToken;
    }

    public UserContext user() {
        return new UserContext(tenantId, userId, roleCodes, permissions, platform);
    }

    /** Populate the caller context (Core ModuleAccessFilter / tests). */
    public void set(UUID tenantId, UUID userId, Set<String> roleCodes, Set<String> permissions,
                    Set<UUID> branchIds, boolean platform) {
        set(tenantId, userId, roleCodes, Set.of(), permissions, branchIds, platform);
    }

    /** Populate the caller context (Core ModuleAccessFilter / tests). */
    public void set(UUID tenantId, UUID userId, Set<String> roleCodes, Set<UUID> roleIds,
                    Set<String> permissions, Set<UUID> branchIds, boolean platform) {
        this.tenantId = tenantId;
        this.userId = userId;
        this.roleCodes = roleCodes == null ? Set.of() : roleCodes;
        this.roleIds = roleIds == null ? Set.of() : roleIds;
        this.permissions = permissions == null ? Set.of() : permissions;
        this.branchIds = branchIds == null ? Set.of() : branchIds;
        this.platform = platform;
    }

    public void setPublic(boolean publicSurface) {
        this.publicSurface = publicSurface;
        if (!publicSurface) {
            this.publicScopeRef = null;
        }
    }

    public void setServiceToken(String serviceToken) {
        this.serviceToken = serviceToken;
    }
}
