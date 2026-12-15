package com.vn9melody.openerp.plugins.catalog.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.catalog.dto.CatalogCloneDtos.SyncAction;
import com.vn9melody.openerp.plugins.catalog.dto.CatalogCloneDtos.SyncApplyRequest;
import com.vn9melody.openerp.plugins.catalog.repository.CatalogSyncInboxRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Typed consumer for catalog-sync events published by Core's
 * {@code PluginFanoutService} on {@code openerp.events} (ADR-S21-004 1.2 X13).
 *
 * <p>Ths transport binding is deliberately framework-agnostic: an adapter
 * (SmallRye/Kafka) calls {@link #consumeCatalogTenantSync} /
 * {@link #consumeCatalogSnapshot} with the typed payload. Every event is
 * deduped in the plugin-owned {@code plg_catalog_catalog_sync_inbox} keyed by
 * {@code (event_id, tenant_id)} with idempotency
 * {@code (tenant_id, snapshot_version)}. No REST receiver remains.</p>
 */
@ApplicationScoped
public class CatalogSyncEventConsumer {

    public static final String TENANT_SYNC_REQUESTED = "CATALOG_TENANT_SYNC_REQUESTED";
    public static final String SNAPSHOT_REQUESTED = "CATALOG_SNAPSHOT_REQUESTED";
    public static final String SNAPSHOT_PUBLISHED = "CATALOG_SNAPSHOT_PUBLISHED";

    /** Typed payload mirroring Core's CatalogTenantSyncRequested (TASK-631). */
    public record CatalogTenantSyncEvent(UUID event_id, UUID tenant_id, String code,
                                         JsonNode conflicts, String event_version) {}

    /** Typed payload mirroring Core's CatalogSnapshotRequested (TASK-631). */
    public record CatalogSnapshotEvent(UUID event_id, UUID scope, String event_version) {}

    /** Typed payload for the system snapshot publication. */
    public record CatalogSnapshotPublishedEvent(UUID event_id, UUID tenant_id,
                                                String snapshot_version, JsonNode snapshot) {}

    public record Result(UUID event_id, UUID tenant_id, boolean duplicate) {}

    @Inject
    @PersistenceUnit("pu-catalog")
    CatalogSyncInboxRepository inbox;

    @Inject
    CatalogSyncService catalogSyncService;

    @Inject
    SystemCatalogSyncService systemCatalogSyncService;

    @Inject
    TenantContext tenantContext;

    @Inject
    ObjectMapper objectMapper;

    public void setInbox(CatalogSyncInboxRepository inbox) {
        this.inbox = inbox;
    }

    public void setCatalogSyncService(CatalogSyncService catalogSyncService) {
        this.catalogSyncService = catalogSyncService;
    }

    public void setSystemCatalogSyncService(SystemCatalogSyncService systemCatalogSyncService) {
        this.systemCatalogSyncService = systemCatalogSyncService;
    }

    public void setTenantContext(TenantContext tenantContext) {
        this.tenantContext = tenantContext;
    }

    public void setObjectMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** Consume a CatalogTenantSyncRequested event idempotently. */
    public Result consumeCatalogTenantSync(CatalogTenantSyncEvent event) {
        require(event, event == null ? null : event.tenant_id());
        UUID tenantId = scopedTenant(event.tenant_id());
        if (inbox.alreadyApplied(tenantId, event.event_id())) {
            return new Result(event.event_id(), tenantId, true);
        }
        String snapshotVersion = event.code() == null
                ? "tenant-sync:" + event.event_id() : "tenant-sync:" + event.code();
        if (inbox.versionApplied(tenantId, snapshotVersion)) {
            return new Result(event.event_id(), tenantId, true);
        }
        List<SyncAction> conflicts = parseConflicts(event.conflicts());
        catalogSyncService.apply(tenantId, event.code(), new SyncApplyRequest(conflicts));
        inbox.record(tenantId, event.event_id(), TENANT_SYNC_REQUESTED, snapshotVersion,
                serialize(event));
        return new Result(event.event_id(), tenantId, false);
    }

    /** Consume a CatalogSnapshotPublished event for one tenant, idempotently. */
    public Result consumeCatalogSnapshot(CatalogSnapshotPublishedEvent event) {
        require(event, event == null ? null : event.tenant_id());
        UUID tenantId = scopedTenant(event.tenant_id());
        if (inbox.alreadyApplied(tenantId, event.event_id())) {
            return new Result(event.event_id(), tenantId, true);
        }
        if (inbox.versionApplied(tenantId, event.snapshot_version())) {
            return new Result(event.event_id(), tenantId, true);
        }
        systemCatalogSyncService.apply(event.snapshot());
        inbox.record(tenantId, event.event_id(), SNAPSHOT_PUBLISHED, event.snapshot_version(),
                serialize(event));
        return new Result(event.event_id(), tenantId, false);
    }

    private UUID scopedTenant(UUID eventTenant) {
        UUID authenticated = tenantContext == null ? null : tenantContext.tenantId();
        if (authenticated != null && eventTenant != null && !authenticated.equals(eventTenant)) {
            throw new ApiException(403, "CATALOG_SYNC_TENANT_MISMATCH",
                    "Event tenant does not match the authenticated tenant",
                    Map.of("event_tenant", eventTenant.toString()));
        }
        return eventTenant != null ? eventTenant : authenticated;
    }

    private List<SyncAction> parseConflicts(JsonNode conflicts) {
        if (conflicts == null || conflicts.isNull()) {
            return List.of();
        }
        if (conflicts.isArray()) {
            java.util.ArrayList<SyncAction> out = new java.util.ArrayList<>();
            for (JsonNode node : conflicts) {
                out.add(objectMapper.convertValue(node, SyncAction.class));
            }
            return out;
        }
        return List.of(objectMapper.convertValue(conflicts, SyncAction.class));
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private static void require(Object event, UUID tenantId) {
        if (event == null) {
            throw new ApiException(400, "CATALOG_SYNC_EVENT_INVALID", "Sync event is required", Map.of());
        }
    }
}
