package com.vn9melody.openerp.core.context;

import jakarta.enterprise.context.RequestScoped;
import java.util.UUID;

/**
 * Request-scoped tenant identity resolved from the validated access token.
 * Used by the tenant GUC filter, read/write routing and the trace filter.
 */
@RequestScoped
public class TenantRequestContext {

    private UUID tenantId;
    private UUID userId;
    private String pluginKey;
    private String queryId;
    private boolean platformToken;
    private boolean publicSurface;

    public UUID getTenantId() {
        return tenantId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getPluginKey() {
        return pluginKey;
    }

    public void setPluginKey(String pluginKey) {
        this.pluginKey = pluginKey;
    }

    public String getQueryId() {
        return queryId;
    }

    public void setQueryId(String queryId) {
        this.queryId = queryId;
    }

    public boolean isPlatformToken() {
        return platformToken;
    }

    public void setPlatformToken(boolean platformToken) {
        this.platformToken = platformToken;
    }

    /** True when the request is authenticated by a PUBLIC_SURFACE Bearer token. */
    public boolean isPublicSurface() {
        return publicSurface;
    }

    public void setPublicSurface(boolean publicSurface) {
        this.publicSurface = publicSurface;
    }
}
