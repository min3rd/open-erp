package com.vn9melody.openerp.plugins.inappnotification.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Real framework entity for a per-user notification preference row
 * ({@code scope='USER'}) in the shared preferences table.
 */
@Entity
@Table(name = "plg_in_app_notification_preferences")
@RegisterEntity(
    entityName = "NotificationPreference",
    pluginId = "in-app-notification",
    table = "plg_in_app_notification_preferences",
    schemaPattern = "^tenant_[0-9a-f]{8}_in-app-notification$",
    repositorySignature = "com.vn9melody.openerp.plugins.inappnotification.repository.NotificationPreferenceRepository",
    fields = {"id", "tenantId", "userId", "scope", "displayName", "supportEmail", "channelEmail", "channelInApp", "levelMin", "updatedAt"},
    publicFields = {"id", "userId", "channelEmail", "channelInApp", "levelMin"}
)
public class NotificationPreference {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "user_id")
    public UUID userId;

    @Column(name = "scope", nullable = false)
    public String scope = "USER";

    @Column(name = "display_name")
    public String displayName;

    @Column(name = "support_email")
    public String supportEmail;

    @Column(name = "channel_email")
    public Boolean channelEmail;

    @Column(name = "channel_in_app")
    public Boolean channelInApp;

    @Column(name = "level_min")
    public String levelMin;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public NotificationPreference() {
    }

    public NotificationPreference(UUID id, UUID tenantId, UUID userId, String scope, boolean channelEmail,
                                  boolean channelInApp, String levelMin, Instant updatedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.userId = userId;
        this.scope = scope;
        this.channelEmail = channelEmail;
        this.channelInApp = channelInApp;
        this.levelMin = levelMin;
        this.updatedAt = updatedAt;
    }
}
