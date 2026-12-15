package com.vn9melody.openerp.plugins.catalog.repository;

import com.vn9melody.openerp.plugins.catalog.entity.CatalogSyncInbox;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.PersistenceException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Panache-backed idempotency inbox for catalog-sync events (ADR-S21-004 X13).
 * Idempotency is enforced by the DB unique keys {@code (event_id, tenant_id)}
 * and {@code (tenant_id, snapshot_version)}; repeated delivery is a no-op.
 */
@ApplicationScoped
@PersistenceUnit("pu-catalog")
public class CatalogSyncInboxRepository implements PanacheRepositoryBase<CatalogSyncInbox, UUID> {

    public boolean alreadyApplied(UUID tenantId, UUID eventId) {
        return count("tenantId = ?1 and eventId = ?2", tenantId, eventId) > 0;
    }

    public boolean versionApplied(UUID tenantId, String snapshotVersion) {
        return count("tenantId = ?1 and snapshotVersion = ?2", tenantId, snapshotVersion) > 0;
    }

    /** Records the event; repeated delivery returns an empty list (no-op). */
    public List<Map<String, Object>> record(UUID tenantId, UUID eventId, String eventType,
                                            String snapshotVersion, String payload) {
        if (alreadyApplied(tenantId, eventId) || versionApplied(tenantId, snapshotVersion)) {
            return List.of();
        }
        CatalogSyncInbox entity = new CatalogSyncInbox();
        entity.id = UUID.randomUUID();
        entity.eventId = eventId;
        entity.tenantId = tenantId;
        entity.eventType = eventType;
        entity.snapshotVersion = snapshotVersion;
        entity.payload = payload;
        entity.appliedAt = Instant.now();
        try {
            persist(entity);
        } catch (PersistenceException duplicate) {
            // Concurrent delivery lost the unique-key race: treat as already applied.
            return List.of();
        }
        return List.of(Map.of("event_id", eventId, "tenant_id", tenantId,
                "snapshot_version", snapshotVersion));
    }
}
