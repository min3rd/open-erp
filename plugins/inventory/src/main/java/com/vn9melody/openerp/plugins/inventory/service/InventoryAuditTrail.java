package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryAuditLog;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryAuditLogRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.UUID;

/** Tier-2 of the 4-tier audit trail: before/after diff of policy changes (AC-21). */
@ApplicationScoped
public class InventoryAuditTrail {

    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryAuditLogRepository repository;

    @Inject
    ObjectMapper objectMapper;

    public void record(UUID tenantId, UUID actorId, String entityType, UUID entityId,
                       InventoryAuditEvent event, Object before, Object after, String reason) {
        InventoryAuditLog row = new InventoryAuditLog();
        row.tenantId = tenantId;
        row.entityType = entityType;
        row.entityId = entityId;
        row.action = event.name();
        row.beforeData = objectMapper.valueToTree(before);
        row.afterData = objectMapper.valueToTree(after);
        row.reason = reason;
        row.actorId = actorId;
        row.createdAt = Instant.now();
        repository.persist(row);
    }
}
