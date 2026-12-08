package com.vn9melody.openerp.onprem.spike;

import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.ext.Provider;
import java.net.URI;
import org.jboss.logging.Logger;

/**
 * Spike S3: rewrites the in-process plugin gateway path
 * {@code /api/v1/plugins/runtime/{pluginKey}/api/v1/{...}} to the plugin's own
 * JAX-RS path {@code /api/v1/{...}} and records the plugin key for the
 * in-process data transport.
 */
@Provider
@PreMatching
public class PluginInProcessGateFilter implements ContainerRequestFilter {

    private static final Logger LOG = Logger.getLogger(PluginInProcessGateFilter.class);
    private static final String PREFIX = "api/v1/plugins/runtime/";

    @Inject
    SpikeInProcessContext inProcessContext;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        if (path == null || path.isBlank()) {
            return;
        }
        String normalized = stripLeading(path);
        if (!normalized.startsWith(PREFIX)) {
            return;
        }
        String remainder = normalized.substring(PREFIX.length());
        int slash = remainder.indexOf('/');
        if (slash <= 0 || slash == remainder.length() - 1) {
            return;
        }
        String pluginKey = remainder.substring(0, slash);
        String target = remainder.substring(slash + 1);
        if (target.isBlank()) {
            return;
        }
        inProcessContext.setPluginKey(pluginKey);
        inProcessContext.setOriginalPath("/" + normalized);
        // Plugin API calls carry their own api/v1 prefix; everything else is a
        // UI asset and is served by PluginInProcessAssetResource.
        String rewrittenPath = target.startsWith("api/v1/")
                ? target
                : "plugins-runtime/" + pluginKey + "/" + target;
        URI rewritten = UriBuilder.fromUri(requestContext.getUriInfo().getBaseUri())
                .path(rewrittenPath)
                .replaceQuery(requestContext.getUriInfo().getRequestUri().getRawQuery())
                .build();
        LOG.infof("INPROCESS_GATE rewrite plugin=%s from=/%s to=%s", pluginKey, normalized, rewritten);
        requestContext.setRequestUri(requestContext.getUriInfo().getBaseUri(), rewritten);
    }

    private static String stripLeading(String path) {
        int index = 0;
        while (index < path.length() && path.charAt(index) == '/') {
            index++;
        }
        return path.substring(index);
    }
}
