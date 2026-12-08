package com.vn9melody.openerp.modules.plugin.runtime;

import com.vn9melody.openerp.core.api.ApiErrorResponse;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.io.InputStream;
import java.util.Map;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / FEAT-68 (TASK-591): serves plugin UI assets from the composed
 * on-premise classpath under {@code META-INF/plugin-ui/{pluginKey}/}.
 *
 * <p>Only active when {@code openerp.plugin.runtime.mode=inprocess}. Assets are
 * static code (no tenant data) and therefore anonymous; API/internal paths
 * remain token-protected by {@link PluginInProcessGateFilter}. Path traversal
 * is rejected and directory listings are never served.</p>
 */
@Blocking
@Path("/plugins-runtime")
public class PluginInProcessAssetResource {

    private static final Logger LOG = Logger.getLogger(PluginInProcessAssetResource.class);
    private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            Map.entry("js", "application/javascript; charset=utf-8"),
            Map.entry("mjs", "application/javascript; charset=utf-8"),
            Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("json", "application/json; charset=utf-8"),
            Map.entry("html", "text/html; charset=utf-8"),
            Map.entry("txt", "text/plain; charset=utf-8"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("gif", "image/gif"),
            Map.entry("ico", "image/x-icon"),
            Map.entry("woff", "font/woff"),
            Map.entry("woff2", "font/woff2"),
            Map.entry("map", "application/json; charset=utf-8"));

    @ConfigProperty(name = "openerp.plugin.runtime.mode", defaultValue = "container")
    String runtimeMode;

    @GET
    @Path("/{pluginKey}/{path:.+}")
    @Produces(MediaType.WILDCARD)
    public Response asset(@PathParam("pluginKey") String pluginKey, @PathParam("path") String path) {
        if (!"inprocess".equalsIgnoreCase(runtimeMode)) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        if (pluginKey == null || !pluginKey.matches("[a-z0-9-]+")
                || path == null || path.isBlank()
                || path.contains("..") || path.contains("\\") || path.startsWith("/")) {
            return error(Response.Status.BAD_REQUEST, PluginErrorCode.PLUGIN_INPROCESS_ASSET_NOT_FOUND);
        }
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        String resource = "META-INF/plugin-ui/" + pluginKey + "/" + path;
        InputStream stream = loader.getResourceAsStream(resource);
        if (stream == null) {
            // Backward compatibility for bundles that still ship META-INF/resources.
            stream = loader.getResourceAsStream("META-INF/resources/" + path);
        }
        if (stream == null) {
            return error(Response.Status.NOT_FOUND, PluginErrorCode.PLUGIN_INPROCESS_ASSET_NOT_FOUND);
        }
        LOG.debugf("INPROCESS_ASSET plugin=%s path=%s", pluginKey, path);
        return Response.ok(stream)
                .type(contentType(path))
                .header("Cache-Control", isHashed(path)
                        ? "public, max-age=31536000, immutable"
                        : "no-cache")
                .build();
    }

    private static boolean isHashed(String path) {
        return path.matches(".*-[A-Z0-9]{8}\\.(js|css)$");
    }

    private static String contentType(String path) {
        int dot = path.lastIndexOf('.');
        String extension = dot < 0 ? "" : path.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
        return CONTENT_TYPES.getOrDefault(extension, "application/octet-stream");
    }

    private static Response error(Response.Status status, String code) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiErrorResponse(code, "Plugin asset is not available", Map.of()))
                .build();
    }
}
