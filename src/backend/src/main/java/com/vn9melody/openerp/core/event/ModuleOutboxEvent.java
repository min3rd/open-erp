package com.vn9melody.openerp.core.event;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Core entity for {@code module_outbox_events} (Sprint 22 / DES-DB-S22-001 §6).
 * Written by {@link ModuleEventPublisherImpl} and drained by
 * {@link ModuleEventDispatcher} inside tenant GUC transactions so FORCE RLS
 * applies to every read and status update.
 */
@Entity
@Table(name = "module_outbox_events")
@RegisterEntity(
        entityName = "ModuleOutboxEvent",
        moduleKey = "core",
        table = "module_outbox_events",
        repositorySignature = "",
        publicFields = {
                "id", "tenant_id", "event_id", "event_type", "source_module",
                "aggregate_type", "aggregate_id", "payload", "status", "attempts",
                "available_at", "last_error_code", "created_at", "processed_at"
        })
public class ModuleOutboxEvent {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "event_id", nullable = false)
    public UUID eventId;

    @Column(name = "event_type", nullable = false, length = 150)
    public String eventType;

    @Column(name = "source_module", nullable = false, length = 100)
    public String sourceModule;

    @Column(name = "aggregate_type", length = 100)
    public String aggregateType;

    @Column(name = "aggregate_id", length = 200)
    public String aggregateId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb", nullable = false)
    public String payload;

    @Column(name = "status", nullable = false, length = 16)
    public String status = "PENDING";

    @Column(name = "attempts", nullable = false)
    public int attempts;

    @Column(name = "available_at", nullable = false)
    public Instant availableAt;

    @Column(name = "last_error_code", length = 100)
    public String lastErrorCode;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "processed_at")
    public Instant processedAt;

    public ModuleOutboxEvent() {
    }
}
