package com.vn9melody.openerp.modules.plugin.runtime;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Test-only probe target for the in-process gate/ledger regression. The gate
 * rewrites the external plugin path onto this resource, so the response proves
 * which tenant identity the gate actually dispatched.
 */
@Path("/api/v1/test/inprocess-probe")
@Produces(MediaType.APPLICATION_JSON)
public class InProcessProbeResource {

    @GET
    public Response probe(@Context ContainerRequestContext requestContext) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dispatch", requestContext.getProperty(PluginInProcessGateFilter.DISPATCH_PROPERTY));
        body.put("plugin", requestContext.getProperty(PluginInProcessGateFilter.KEY_PROPERTY));
        body.put("tenant", requestContext.getProperty(PluginInProcessGateFilter.TENANT_PROPERTY));
        body.put("platform", requestContext.getProperty(PluginInProcessGateFilter.PLATFORM_PROPERTY));
        return Response.ok(body).build();
    }
}
