package com.vn9melody.openerp.onprem.spike;

import com.vn9melody.openerp.modules.plugin.data.PluginDataException;
import com.vn9melody.openerp.modules.plugin.data.PluginDataExecutor;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentity;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.UUID;

/**
 * Spike S2 probe: invokes Core's {@link PluginDataExecutor} directly with an
 * authenticated plugin identity so the cross-plugin WRITE denial can be
 * asserted without a plugin container.
 */
@Path("/api/v1/internal/spike/data")
@Produces(MediaType.APPLICATION_JSON)
public class SpikeDataProofResource {

    @Inject
    PluginDataExecutor executor;

    @POST
    @Path("/cross-plugin-write/{tenantId}")
    public Response crossPluginWrite(@PathParam("tenantId") UUID tenantId,
                                     @QueryParam("from") String fromPlugin,
                                     @QueryParam("queryId") String queryId) {
        String pluginKey = fromPlugin == null || fromPlugin.isBlank() ? "catalog" : fromPlugin;
        try {
            PluginDataExecutor.Result result = executor.execute(
                    new PluginServiceIdentity(pluginKey, tenantId, PluginServiceIdentity.Scope.TENANT),
                    queryId, UUID.randomUUID().toString(), Map.of());
            return Response.ok(Map.of("success", true, "code", "SPIKE_CROSS_PLUGIN_WRITE_ALLOWED",
                    "message", "Unexpectedly allowed", "params", Map.of(),
                    "data", Map.of("rows", result.rows().size()))).build();
        } catch (PluginDataException e) {
            return Response.status(403).entity(Map.of("success", false,
                    "code", e.getMessage(), "message", "Cross-plugin write denied",
                    "params", Map.of("query_id", queryId, "from", pluginKey),
                    "data", Map.of("exception_code", e.code().name()))).build();
        }
    }
}
