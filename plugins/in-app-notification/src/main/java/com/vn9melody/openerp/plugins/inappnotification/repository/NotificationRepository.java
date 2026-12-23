package com.vn9melody.openerp.plugins.inappnotification.repository;

import com.vn9melody.openerp.plugins.inappnotification.entity.Notification;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Framework Panache repository for notifications (ADR-S21-004 D-01 / §14.1.4).
 * Bound to {@code pu-in-app-notification}; every query filters by the
 * authenticated tenant and uses bound parameters only — no SQL/table/column
 * string is concatenated from input.
 */
@ApplicationScoped
@PersistenceUnit("pu-in-app-notification")
public class NotificationRepository implements PanacheRepositoryBase<Notification, UUID> {

    /** Page size for pageThrough; deliberately not a fixed 100-row cap. */
    static final int LIST_PAGE_SIZE = 20;

    public List<Notification> findMine(UUID tenantId, UUID recipientId, int page, int size) {
        return find("tenantId = ?1 and recipientId = ?2 order by createdAt desc", tenantId, recipientId)
                .page(page, size).list();
    }

    public long countMine(UUID tenantId, UUID recipientId) {
        return count("tenantId = ?1 and recipientId = ?2", tenantId, recipientId);
    }

    /** Reads all of a recipient's notifications with pageThrough (no size=100 cap). */
    public List<Notification> listAllMine(UUID tenantId, UUID recipientId) {
        List<Notification> all = new ArrayList<>();
        int page = 0;
        while (true) {
            List<Notification> rows = findMine(tenantId, recipientId, page, LIST_PAGE_SIZE);
            all.addAll(rows);
            if (rows.size() < LIST_PAGE_SIZE) {
                return all;
            }
            page++;
        }
    }

    public Notification create(UUID tenantId, UUID recipientId, String recipientText, String title,
                               String body, String level, Instant createdAt) {
        Notification entity = new Notification(UUID.randomUUID(), tenantId, recipientId,
                recipientText, title, body, level, null, createdAt);
        persist(entity);
        return entity;
    }

    /**
     * Creates a notification with a caller-supplied id (deterministic id for
     * idempotent event consumers). The primary key makes retries no-ops.
     */
    public Notification create(UUID id, UUID tenantId, UUID recipientId, String recipientText,
                               String title, String body, String level, Instant createdAt) {
        Notification entity = new Notification(id, tenantId, recipientId, recipientText, title,
                body, level, null, createdAt);
        persist(entity);
        return entity;
    }

    /** True when a notification with this id already exists for the tenant. */
    public boolean exists(UUID tenantId, UUID id) {
        return count("tenantId = ?1 and id = ?2", tenantId, id) > 0;
    }

    public int markRead(UUID tenantId, UUID id, UUID recipientId, Instant now) {
        return update("readAt = ?1 where tenantId = ?2 and id = ?3 and recipientId = ?4",
                now, tenantId, id, recipientId);
    }

    public int markAllRead(UUID tenantId, UUID recipientId, Instant now) {
        return update("readAt = ?1 where tenantId = ?2 and recipientId = ?3 and readAt is null",
                now, tenantId, recipientId);
    }
}
