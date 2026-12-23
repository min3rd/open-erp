package com.vn9melody.openerp.plugins.inappnotification.service;

import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * In-process consumer of CRM notification events (Sprint 14 / ADR-S14-002 1.1
 * §6). Creates one in-app notification per {@code recipient_user_ids} entry
 * with content rendered from i18n keys by {@link CrmNotificationRenderer}.
 *
 * <p>Idempotency: the notification primary key is derived from
 * {@code crm-notif:<tenantId>:<eventId>:<recipientUserId>}, so re-delivering
 * the same outbox event never creates a duplicate notification. Payloads are
 * never logged — only event type, event id and counts.</p>
 */
@ApplicationScoped
public class CrmNotificationEventHandler implements ModuleEventHandler {

    private static final Logger LOG = Logger.getLogger(CrmNotificationEventHandler.class);
    private static final String MODULE_KEY = "in-app-notification";

    @Inject
    NotificationService notifications;

    @Inject
    TenantContext context;

    @Inject
    Instance<ModuleStatusPort> moduleStatus;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        return event != null && event.eventType() != null
                && CrmNotificationRenderer.SUPPORTED_EVENT_TYPES.contains(event.eventType());
    }

    @Override
    @Transactional
    public void handle(ModuleDomainEvent event) {
        if (event == null || !supports(event)) {
            return;
        }
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive(MODULE_KEY)) {
            LOG.debugf("CRM notification skipped (module disabled) event_type=%s event_id=%s",
                    event.eventType(), event.eventId());
            return;
        }
        Map<String, Object> payload = event.payload() == null ? Map.of() : event.payload();
        CrmNotificationRenderer.NotificationType type = resolveType(event, payload);
        if (type == null) {
            LOG.debugf("CRM notification ignored (unknown type) event_type=%s event_id=%s",
                    event.eventType(), event.eventId());
            return;
        }
        List<UUID> recipients = recipients(payload);
        if (recipients.isEmpty()) {
            LOG.debugf("CRM notification skipped (no recipients) event_type=%s event_id=%s",
                    event.eventType(), event.eventId());
            return;
        }
        UUID tenantId = event.tenantId() != null ? event.tenantId()
                : (context == null ? null : context.tenantId());
        if (tenantId == null) {
            LOG.warnf("CRM notification skipped (no tenant) event_type=%s event_id=%s",
                    event.eventType(), event.eventId());
            return;
        }
        if (context != null && context.tenantId() == null) {
            context.set(tenantId, null, Set.of(), Set.of(), Set.of(), false);
        }
        CrmNotificationRenderer.Rendered rendered = CrmNotificationRenderer.render(type, payload);
        int created = 0;
        for (UUID recipient : recipients) {
            UUID notificationId = UUID.nameUUIDFromBytes(("crm-notif:" + tenantId + ":"
                    + event.eventId() + ":" + recipient).getBytes(StandardCharsets.UTF_8));
            if (notifications.createIfAbsent(notificationId, recipient, "",
                    rendered.title(), rendered.body(), rendered.level())) {
                created++;
            }
        }
        LOG.debugf("CRM notifications processed event_type=%s event_id=%s created=%d",
                event.eventType(), event.eventId(), created);
    }

    private CrmNotificationRenderer.NotificationType resolveType(ModuleDomainEvent event,
                                                                 Map<String, Object> payload) {
        Object rawType = payload.get("notification_type");
        if (rawType != null) {
            CrmNotificationRenderer.NotificationType fromPayload =
                    CrmNotificationRenderer.NotificationType.fromCode(String.valueOf(rawType));
            if (fromPayload != null) {
                return fromPayload;
            }
        }
        return CrmNotificationRenderer.NotificationType.fromEventType(event.eventType());
    }

    private List<UUID> recipients(Map<String, Object> payload) {
        Set<UUID> result = new LinkedHashSet<>();
        Object raw = payload.get("recipient_user_ids");
        if (raw instanceof Collection<?> items) {
            for (Object item : items) {
                addRecipient(result, item);
            }
        } else if (raw instanceof Object[] items) {
            for (Object item : items) {
                addRecipient(result, item);
            }
        } else if (raw != null) {
            addRecipient(result, raw);
        }
        if (result.isEmpty()) {
            addRecipient(result, payload.get("recipient_user_id"));
        }
        return new ArrayList<>(result);
    }

    private void addRecipient(Set<UUID> result, Object raw) {
        if (raw == null) {
            return;
        }
        if (raw instanceof UUID uuid) {
            result.add(uuid);
            return;
        }
        String text = String.valueOf(raw).trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            result.add(UUID.fromString(text));
        } catch (IllegalArgumentException ignored) {
            // malformed recipient ids are ignored, never logged with payload
        }
    }
}
