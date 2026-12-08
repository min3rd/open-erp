package com.vn9melody.openerp.onprem.spike;

import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Spike S4/S6 inventory: exposes the tenant plugin ledger of the composed
 * in-process bundle so QA can assert ACTIVE status, version and schema without
 * a plugin container.
 */
@Path("/api/v1/internal/spike/inprocess/inventory")
@Produces(MediaType.APPLICATION_JSON)
public class PluginInProcessInventoryResource {

    @Inject
    TenantContext tenantContext;

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @GET
    public Response inventory() {
        UUID tenantId = tenantContext.tenantId();
        if (tenantId == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("success", false, "code", "UNAUTHORIZED",
                            "message", "Tenant context is required"))
                    .build();
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (TenantPlugin ledger : tenantPluginRepository.listByTenant(tenantId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("plugin_key", ledger.pluginKey);
            item.put("status", ledger.status.name());
            item.put("installed_version", ledger.installedVersion);
            item.put("storage_schema", ledger.storageSchema);
            item.put("runtime", ledger.deployRef == null ? null : ledger.deployRef.path("runtime").asText(null));
            items.add(item);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("tenant_id", tenantId);
        data.put("runtime_mode", "inprocess");
        data.put("plugins", items);
        return Response.ok(Map.of("success", true, "code", "PLUGIN_INPROCESS_INVENTORY_OK",
                "message", "In-process plugin inventory", "params", Map.of(), "data", data)).build();
    }
}
