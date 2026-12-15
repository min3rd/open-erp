package com.vn9melody.openerp.modules.plugin.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.audit.AuditTrail;
import com.vn9melody.openerp.core.enums.PlatformAction;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxService;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * System-catalog fan-out (ADR-S21-004 1.2 X13 / DES-API 1.7 §20.3).
 *
 * <p>The former data plane used {@code java.net.http.HttpClient} GET/POST to the
 * system-catalog resource endpoints with a shared fanout token. That path carried catalog business data
 * ({@code tenant_id}, {@code code}, {@code conflicts}, typed snapshot
 * types/edges/counts) service-to-service over REST and is removed. This class
 * now only publishes typed events into the transactional outbox on
 * {@code openerp.events}; the owning catalog plugin consumes them through its
 * own inbox {@code plg_catalog_catalog_sync_inbox} keyed by
 * {@code (event_id, tenant_id)} with idempotency key
 * {@code (tenant_id, snapshot_version)}. Core never reads catalog tables and
 * never issues a REST call for catalog data.</p>
 *
 * <p>The platform REST fanout/sync triggers have been removed from
 * {@code PlatformPluginAdminResource}; request events are raised by a trusted
 * internal caller (scheduler / gRPC ops adapter), not by an HTTP data path.</p>
 */
@ApplicationScoped
public class PluginFanoutService {

    private static final Logger LOG = Logger.getLogger(PluginFanoutService.class);

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @Inject
    OutboxService outboxService;

    @Inject
    AuditTrail auditTrail;

    @Inject
    PluginAuditService pluginAuditService;

    @ConfigProperty(name = "openerp.platform.system-tenant-id",
        defaultValue = "00000000-0000-0000-0000-000000000001")
    String systemTenantId;

    /** Typed outbox payload: a single-tenant catalog sync request. */
    public record CatalogTenantSyncRequested(
            UUID event_id, UUID tenant_id, String code, JsonNode conflicts, String event_version) {}

    /** Typed outbox payload: a system-wide catalog snapshot request. */
    public record CatalogSnapshotRequested(
            UUID event_id, UUID scope, String event_version) {}

    /** Typed result returned to the internal caller (no business payload). */
    public record FanoutAccepted(UUID event_id, int target_count, boolean created) {}

    /** Publish a targeted catalog sync request; no HTTP call, no business data over REST. */
    @Transactional
    public FanoutAccepted syncTenantCatalog(UUID tenantId, String code, JsonNode conflicts) {
        TenantPlugin target = tenantPluginRepository.findByTenantAndKey(tenantId, "catalog")
            .orElseThrow(() -> new ApiException(404, PluginErrorCode.PLUGIN_NOT_INSTALLED,
                "Catalog plugin is not installed for this tenant"));
        if (target.status != TenantPluginStatus.ACTIVE) {
            throw new ApiException(409, PluginErrorCode.PLUGIN_NOT_INSTALLED,
                "Catalog plugin is not active for this tenant");
        }
        UUID eventId = UUID.randomUUID();
        String idempotencyKey = tenantId + ":" + (code == null ? "" : code);
        UUID persisted = outboxService.enqueue(eventId, tenantId,
                OutboxEventType.CATALOG_TENANT_SYNC_REQUESTED,
                "catalog", tenantId.toString(),
                new CatalogTenantSyncRequested(eventId, tenantId, code, conflicts, "1.0"),
                idempotencyKey);
        pluginAuditService.platform(auditTrail.currentActorUserId(),
                PlatformAction.CATALOG_TENANT_SYNC, "catalog", tenantId, null,
                Map.of("code", code == null ? "" : code, "event_id", eventId.toString()));
        boolean created = persisted != null;
        if (!created) {
            LOG.debugf("Catalog tenant sync request already enqueued tenant=%s key=%s",
                    tenantId, idempotencyKey);
        }
        return new FanoutAccepted(eventId, 1, created);
    }

    /**
     * Publish a system-wide catalog snapshot request. Target plugins consume the
     * typed snapshot event and apply it into their own schema through the catalog
     * inbox; Core neither fetches nor forwards the snapshot over REST.
     */
    @Transactional
    public FanoutAccepted fanoutCatalog() {
        UUID systemTenant = UUID.fromString(systemTenantId);
        TenantPlugin system = tenantPluginRepository.findByTenantAndKey(systemTenant, "catalog")
            .orElseThrow(() -> new ApiException(404, PluginErrorCode.PLUGIN_NOT_INSTALLED,
                "System tenant catalog plugin is not installed"));
        if (system.status != TenantPluginStatus.ACTIVE) {
            throw new ApiException(409, PluginErrorCode.PLUGIN_NOT_INSTALLED,
                "System tenant catalog plugin is not active");
        }
        List<TenantPlugin> targets = tenantPluginRepository.list("pluginKey = ?1 and status = ?2",
            "catalog", TenantPluginStatus.ACTIVE);
        int targetCount = (int) targets.stream()
            .filter(ledger -> !ledger.tenantId.equals(systemTenant))
            .count();

        UUID eventId = UUID.randomUUID();
        UUID persisted = outboxService.enqueue(eventId, systemTenant,
                OutboxEventType.CATALOG_SNAPSHOT_REQUESTED,
                "catalog", systemTenant.toString(),
                new CatalogSnapshotRequested(eventId, systemTenant, "1.0"),
                "catalog-snapshot-requested:" + systemTenant);
        boolean created = persisted != null;
        LOG.infof("Catalog snapshot request published event_id=%s targets=%d created=%s",
                eventId, targetCount, created);
        return new FanoutAccepted(eventId, targetCount, created);
    }
}
