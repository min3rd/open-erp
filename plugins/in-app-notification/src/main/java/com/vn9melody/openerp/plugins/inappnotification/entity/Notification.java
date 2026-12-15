package com.vn9melody.openerp.plugins.inappnotification.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Real framework entity for one in-app notification (ADR-S21-004 1.3 §14.1.4
 * step 3, AC-S21-08/19). Table/column identifiers are fixed here at compile
 * time; the tenant schema is routed by the Core-owned connection provider
 * bound to {@code pu-in-app-notification} — never by a manifest string.
 */
@Entity
@Table(name = "plg_in_app_notification_notifications")
@RegisterEntity(
    entityName = "Notification",
    pluginId = "in-app-notification",
    table = "plg_in_app_notification_notifications",
    schemaPattern = "^tenant_[0-9a-f]{8}_in-app-notification$",
    repositorySignature = "com.vn9melody.openerp.plugins.inappnotification.repository.NotificationRepository",
    fields = {"id", "tenantId", "recipientId", "recipientText", "title", "body", "level", "readAt", "createdAt"},
    publicFields = {"id", "recipientId", "title", "body", "level", "readAt", "createdAt"}
)
public class Notification {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "recipient_id", nullable = false)
    public UUID recipientId;

    @Column(name = "recipient_text")
    public String recipientText;

    @Column(name = "title", nullable = false)
    public String title;

    @Column(name = "body")
    public String body;

    @Column(name = "level", nullable = false)
    public String level;

    @Column(name = "read_at")
    public Instant readAt;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    public Notification() {
    }

    public Notification(UUID id, UUID tenantId, UUID recipientId, String recipientText, String title,
                        String body, String level, Instant readAt, Instant createdAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.recipientId = recipientId;
        this.recipientText = recipientText;
        this.title = title;
        this.body = body;
        this.level = level;
        this.readAt = readAt;
        this.createdAt = createdAt;
    }
}
