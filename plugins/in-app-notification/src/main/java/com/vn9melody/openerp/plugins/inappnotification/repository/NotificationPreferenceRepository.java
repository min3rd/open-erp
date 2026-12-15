package com.vn9melody.openerp.plugins.inappnotification.repository;

import com.vn9melody.openerp.plugins.inappnotification.entity.NotificationPreference;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.util.UUID;

/** Framework Panache repository for per-user preference rows ({@code scope='USER'}). */
@ApplicationScoped
@PersistenceUnit("pu-in-app-notification")
public class NotificationPreferenceRepository implements PanacheRepositoryBase<NotificationPreference, UUID> {

    public NotificationPreference findByUser(UUID tenantId, UUID userId) {
        return find("tenantId = ?1 and userId = ?2 and scope = ?3", tenantId, userId, "USER")
                .firstResult();
    }

    public NotificationPreference upsert(UUID tenantId, UUID userId, boolean email, boolean inApp,
                                         String level, Instant now) {
        NotificationPreference entity = findByUser(tenantId, userId);
        if (entity == null) {
            entity = new NotificationPreference(UUID.randomUUID(), tenantId, userId, "USER",
                    email, inApp, level, now);
            persist(entity);
        } else {
            entity.channelEmail = email;
            entity.channelInApp = inApp;
            entity.levelMin = level;
            entity.updatedAt = now;
        }
        return entity;
    }
}
