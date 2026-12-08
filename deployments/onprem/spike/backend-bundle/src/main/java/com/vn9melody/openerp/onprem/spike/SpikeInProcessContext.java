package com.vn9melody.openerp.onprem.spike;

import jakarta.enterprise.context.RequestScoped;

/**
 * Request-scoped holder for the in-process plugin key resolved by
 * {@link PluginInProcessGateFilter}. Production replaces this with the Core
 * gateway context; the spike only proves the path.
 */
@RequestScoped
public class SpikeInProcessContext {

    private String pluginKey;
    private String originalPath;

    public String pluginKey() {
        return pluginKey;
    }

    public void setPluginKey(String pluginKey) {
        this.pluginKey = pluginKey;
    }

    public String originalPath() {
        return originalPath;
    }

    public void setOriginalPath(String originalPath) {
        this.originalPath = originalPath;
    }
}
