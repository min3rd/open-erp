package com.vn9melody.openerp.plugins.inappnotification.repository;

import com.vn9melody.openerp.plugins.inappnotification.entity.NotificationSettings;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.util.UUID;

/** Framework Panache repository for the tenant settings row ({@code scope='TENANT'}). */
@ApplicationScoped
@PersistenceUnit("pu-in-app-notification")
public class NotificationSettingsRepository implements PanacheRepositoryBase<NotificationSettings, UUID> {

    public NotificationSettings findByScope(UUID tenantId, String scope) {
        return find("tenantId = ?1 and scope = ?2", tenantId, scope).firstResult();
    }

    public NotificationSettings upsert(UUID tenantId, String scope, String displayName, String supportEmail,
                                       Boolean email, Boolean inApp, String level, Instant now) {
        NotificationSettings entity = findByScope(tenantId, scope);
        if (entity == null) {
            entity = new NotificationSettings(UUID.randomUUID(), tenantId, displayName,
                    supportEmail, email, inApp, level, now);
            entity.scope = scope;
            persist(entity);
        } else {
            entity.displayName = displayName;
            entity.supportEmail = supportEmail;
            entity.channelEmail = email;
            entity.channelInApp = inApp;
            entity.levelMin = level;
            entity.updatedAt = now;
        }
        return entity;
    }
}
