package com.vn9melody.openerp.modules.plugin.gateway;

import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import javax.sql.DataSource;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 21 / TASK-609: retirement gate for the legacy plugin data protocols.
 *
 * <p>The legacy gRPC data service and the Core internal entity-write proxy stay
 * deployed during the dual-mode rollout, but they are switched off by
 * configuration once the nine plugins have DIRECT/SHADOW_READ evidence. This
 * bean centralises that decision so both routes use the same rules:</p>
 *
 * <ul>
 *   <li>{@code openerp.plugin.data.protocol-retired=true} retires the gRPC
 *       data service for every caller (global cutoff).</li>
 *   <li>{@code openerp.plugin.data.entity-write-proxy-retired=true} retires
 *       the internal write proxy for every caller (global cutoff).</li>
 *   <li>While direct mode is enabled
 *       ({@code openerp.plugin.db.direct-enabled=true}), a plugin whose
 *       {@code tenant_plugins.data_access_mode} is {@code DIRECT} must not use
 *       the legacy data route (ADR-S21-003 section 2.2.1, V-S21-30/31). The
 *       kill switch keeps precedence so an emergency rollback to GATEWAY is
 *       never blocked by a stale ledger row.</li>
 * </ul>
 *
 * <p>The lookup is fail-open for availability: if the ledger cannot be read
 * the legacy route keeps its previous behaviour, because mode is a rollout
 * switch and not an authorization boundary. The global flags are explicit
 * operator decisions and therefore do fail closed for the retired route.</p>
 */
@ApplicationScoped
public class PluginDataProtocolRetirement {

    private static final Logger LOG = Logger.getLogger(PluginDataProtocolRetirement.class);

    public static final String DATA_PROTOCOL_RETIRED = "PLUGIN_DATA_PROTOCOL_RETIRED";
    public static final String ENTITY_WRITE_PROXY_RETIRED = "ENTITY_WRITE_PROXY_RETIRED";

    @ConfigProperty(name = "openerp.plugin.data.protocol-retired", defaultValue = "false")
    boolean protocolRetired;

    @ConfigProperty(name = "openerp.plugin.data.entity-write-proxy-retired", defaultValue = "false")
    boolean entityWriteProxyRetired;

    /**
     * Core global kill switch (DES-ARCH-S21-001 section 13.3, default false).
     * The legacy gateway stays usable while direct mode is disabled, which is
     * the documented emergency rollback path.
     */
    @ConfigProperty(name = "openerp.plugin.db.direct-enabled", defaultValue = "false")
    boolean directEnabled;

    @Inject
    DataSource dataSource;

    /** True when the gRPC data service must answer with PLUGIN_DATA_PROTOCOL_RETIRED. */
    public boolean protocolRetiredFor(PluginServiceIdentity identity) {
        if (protocolRetired) {
            return true;
        }
        return directEnabled && identity != null && isDirect(identity.tenantId(), identity.pluginKey());
    }

    /** True when the internal entity-write proxy must answer 410 ENTITY_WRITE_PROXY_RETIRED. */
    public boolean entityWriteProxyRetiredFor(UUID tenantId, String pluginKey) {
        if (entityWriteProxyRetired) {
            return true;
        }
        return directEnabled && tenantId != null && pluginKey != null && isDirect(tenantId, pluginKey);
    }

    /**
     * Reads the rollout mode from the authoritative ledger. A missing row or a
     * database error means "not direct" so a transition fault cannot break the
     * still-supported GATEWAY path.
     */
    public boolean isDirect(UUID tenantId, String pluginKey) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            return false;
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT data_access_mode FROM public.tenant_plugins
                      WHERE tenant_id = ? AND plugin_key = ?
                     """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return false;
                }
                return "DIRECT".equalsIgnoreCase(rows.getString(1));
            }
        } catch (SQLException e) {
            LOG.debugf("Cannot read data_access_mode tenant=%s plugin=%s: %s",
                    tenantId, pluginKey, e.getMessage());
            return false;
        }
    }
}
