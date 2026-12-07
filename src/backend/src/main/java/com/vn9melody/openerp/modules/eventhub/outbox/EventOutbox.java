package com.vn9melody.openerp.modules.eventhub.outbox;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Transactional outbox row (Sprint 19 / TASK-563). Written in the same
 * transaction as the business mutation; published by the relay at-least-once.
 */
@Entity
@Table(name = "event_outbox")
public class EventOutbox extends PanacheEntityBase {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_DLQ = "DLQ";

    @Id
    @Column(name = "id", nullable = false)
    public UUID id = UUID.randomUUID();

    /** Nullable for auth/platform events that have no tenant scope yet. */
    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "event_type", nullable = false, length = 80)
    public String eventType;

    @Column(name = "aggregate_type", length = 80)
    public String aggregateType;

    @Column(name = "aggregate_id", length = 120)
    public String aggregateId;

    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    public String payload = "{}";

    @Column(name = "idempotency_key", nullable = false, length = 160)
    public String idempotencyKey;

    @Column(name = "status", nullable = false, length = 16)
    public String status = STATUS_PENDING;

    @Column(name = "attempts", nullable = false)
    public int attempts = 0;

    @Column(name = "next_attempt_at", nullable = false)
    public OffsetDateTime nextAttemptAt = OffsetDateTime.now();

    @Column(name = "created_at", nullable = false)
    public OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "published_at")
    public OffsetDateTime publishedAt;

    @Column(name = "last_error", columnDefinition = "text")
    public String lastError;

    @Column(name = "trace_id", length = 64)
    public String traceId;
}
