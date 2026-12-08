package com.vn9melody.openerp.onprem.spike;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.dto.PluginResponses;
import com.vn9melody.openerp.modules.plugin.service.PluginLifecycleService;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.jboss.logging.Logger;

/**
 * Spike S4: drives {@link PluginLifecycleService#install} with the no-op
 * deployer runtime. Nothing is deployed as a container; schema migration,
 * Entity Registry, permissions and the tenant ledger still run against real
 * PostgreSQL. Calling it twice must not create a second install.
 */
@Path("/api/v1/internal/spike/inprocess/install")
@Produces(MediaType.APPLICATION_JSON)
public class SpikeInstallResource {

    private static final Logger LOG = Logger.getLogger(SpikeInstallResource.class);

    @Inject
    DataSource dataSource;

    @Inject
    PluginLifecycleService lifecycleService;

    @POST
    @Path("/{tenantId}/{pluginKey}")
    @Transactional
    public Response install(@PathParam("tenantId") UUID tenantId,
                            @PathParam("pluginKey") String pluginKey,
                            @QueryParam("version") String version) {
        try {
            seedTenantAndEntitlement(tenantId, pluginKey);
            PluginResponses.OperationStatus status = lifecycleService.install(
                    tenantId, pluginKey, version, tenantId);
            LOG.infof("SPIKE_INSTALL_OK tenant=%s plugin=%s status=%s steps=%s",
                    tenantId, pluginKey, status.status, status.steps);
            return Response.ok(Map.of("success", true, "code", "SPIKE_INSTALL_OK",
                    "message", "In-process install completed", "params", Map.of(),
                    "data", status)).build();
        } catch (ApiException e) {
            LOG.warnf("SPIKE_INSTALL_REJECTED tenant=%s plugin=%s code=%s", tenantId, pluginKey, e.getCode());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("http_status", e.getStatusCode());
            data.put("code", e.getCode());
            return Response.status(e.getStatusCode()).entity(Map.of(
                    "success", false, "code", e.getCode(), "message", e.getMessage(),
                    "params", e.getParams(), "data", data)).build();
        } catch (Exception e) {
            LOG.errorf(e, "SPIKE_INSTALL_FAILED tenant=%s plugin=%s", tenantId, pluginKey);
            return Response.serverError().entity(Map.of("success", false,
                    "code", "SPIKE_INSTALL_FAILED", "message", String.valueOf(e.getMessage()),
                    "params", Map.of(), "data", Map.of())).build();
        }
    }

    private void seedTenantAndEntitlement(UUID tenantId, String pluginKey) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            try (PreparedStatement tenant = connection.prepareStatement(
                    "INSERT INTO tenants (id, slug, name, type, status, created_at, updated_at)"
                            + " VALUES (?, ?, ?, 'ORGANIZATION', 'ACTIVE', now(), now())"
                            + " ON CONFLICT (id) DO NOTHING")) {
                tenant.setObject(1, tenantId);
                tenant.setString(2, "spike-" + tenantId.toString().substring(0, 8));
                tenant.setString(3, "Spike Tenant " + tenantId.toString().substring(0, 8));
                tenant.executeUpdate();
            }
            try (PreparedStatement ledger = connection.prepareStatement(
                    "INSERT INTO tenant_plugins (tenant_id, catalog_id, plugin_key, status, storage_model,"
                            + " created_at, updated_at)"
                            + " SELECT ?, id, plugin_key, 'NOT_INSTALLED', 'DEDICATED_SCHEMA', now(), now()"
                            + " FROM plugin_catalog WHERE plugin_key = ?"
                            + " ON CONFLICT (tenant_id, plugin_key) DO NOTHING")) {
                ledger.setObject(1, tenantId);
                ledger.setString(2, pluginKey);
                ledger.executeUpdate();
            }
        }
    }
}
