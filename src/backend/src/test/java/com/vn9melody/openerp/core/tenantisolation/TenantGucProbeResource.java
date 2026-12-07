package com.vn9melody.openerp.core.tenantisolation;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Test-only JAX-RS probe: reports the transaction runtime user and the
 * transaction-local tenant GUC after the interceptor has run.
 */
@Path("/api/v1/test/tenant-guc-probe")
@Produces(MediaType.APPLICATION_JSON)
public class TenantGucProbeResource {

    @Inject
    EntityManager entityManager;

    @GET
    public Response probe() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("current_user", entityManager.createNativeQuery("SELECT current_user").getSingleResult());
        body.put("current_tenant_guc", entityManager.createNativeQuery(
            "SELECT current_setting('app.current_tenant_id', true)").getSingleResult());
        body.put("legacy_tenant_guc", entityManager.createNativeQuery(
            "SELECT current_setting('app.tenant_id', true)").getSingleResult());
        body.put("policy_count", ((Number) entityManager.createNativeQuery(
            "SELECT count(*) FROM role_data_policies").getSingleResult()).longValue());
        return Response.ok(body).build();
    }
}
