package com.vn9melody.openerp.onprem.spike;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import java.io.InputStream;
import java.util.Map;
import org.jboss.logging.Logger;

/**
 * Spike S3: serves plugin UI assets from the composed classpath at
 * {@code /plugins-runtime/{pluginKey}/{path}}. The catalog plugin JAR ships its
 * Angular bundle under {@code META-INF/resources}; the production design moves
 * it to {@code META-INF/plugin-ui/{pluginKey}/}. Both layouts are supported here
 * so the spike proves the transport without changing the plugin build.
 */
@Path("/plugins-runtime")
public class PluginInProcessAssetResource {

    private static final Logger LOG = Logger.getLogger(PluginInProcessAssetResource.class);
    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "js", "application/javascript; charset=utf-8",
            "mjs", "application/javascript; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "json", "application/json; charset=utf-8",
            "html", "text/html; charset=utf-8",
            "txt", "text/plain; charset=utf-8",
            "svg", "image/svg+xml",
            "map", "application/json; charset=utf-8");

    @GET
    @Path("/{pluginKey}/{path:.+}")
    public Response asset(@PathParam("pluginKey") String pluginKey, @PathParam("path") String path) {
        if (path.contains("..") || pluginKey.contains("..")) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        InputStream stream = loader.getResourceAsStream("META-INF/plugin-ui/" + pluginKey + "/" + path);
        if (stream == null) {
            stream = loader.getResourceAsStream("META-INF/resources/" + path);
        }
        if (stream == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("success", false, "code", "PLUGIN_INPROCESS_ASSET_NOT_FOUND"))
                    .build();
        }
        LOG.infof("INPROCESS_ASSET plugin=%s path=%s", pluginKey, path);
        return Response.ok(stream)
                .type(contentType(path))
                .header("Cache-Control", "public, max-age=31536000, immutable")
                .build();
    }

    private static String contentType(String path) {
        int dot = path.lastIndexOf('.');
        String extension = dot < 0 ? "" : path.substring(dot + 1);
        return CONTENT_TYPES.getOrDefault(extension, "application/octet-stream");
    }
}
