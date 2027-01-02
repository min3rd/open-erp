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
 * In-process consumer of Accounting outbox events (Sprint 17 deep integration),
 * mirroring {@link CrmNotificationEventHandler}. Idempotent by derived UUID.
 */
@ApplicationScoped
public class AccountingNotificationEventHandler implements ModuleEventHandler {

    private static final Logger LOG = Logger.getLogger(AccountingNotificationEventHandler.class);
    private static final String MODULE_KEY = "in-app-notification";

    @Inject NotificationService notifications;
    @Inject TenantContext context;
    @Inject Instance<ModuleStatusPort> moduleStatus;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        return event != null && event.eventType() != null
                && AccountingNotificationRenderer.SUPPORTED_EVENT_TYPES.contains(event.eventType());
    }

    @Override
    @Transactional
    public void handle(ModuleDomainEvent event) {
        if (event == null || !supports(event)) {
            return;
        }
        if (moduleStatus != null && !moduleStatus.isUnsatisfied()
                && !moduleStatus.get().isActive(MODULE_KEY)) {
            return;
        }
        Map<String, Object> payload = event.payload() == null ? Map.of() : event.payload();
        List<UUID> recipients = recipients(payload);
        if (recipients.isEmpty()) {
            return;
        }
        UUID tenantId = event.tenantId() != null ? event.tenantId()
                : (context == null ? null : context.tenantId());
        if (tenantId == null) {
            return;
        }
        if (context != null) {
            UUID current = context.tenantId();
            if (current != null && !current.equals(tenantId)) {
                LOG.warnf("Accounting notification skipped (tenant mismatch) event_id=%s", event.eventId());
                return;
            }
            if (current == null) {
                context.set(tenantId, null, Set.of(), Set.of(), Set.of(), false);
            }
        }
        AccountingNotificationRenderer.Rendered rendered =
                AccountingNotificationRenderer.render(event.eventType(), payload);
        int created = 0;
        for (UUID recipient : recipients) {
            UUID notificationId = UUID.nameUUIDFromBytes(("acc-notif:" + tenantId + ":"
                    + event.eventId() + ":" + recipient).getBytes(StandardCharsets.UTF_8));
            if (notifications.createIfAbsent(notificationId, recipient, "",
                    rendered.title(), rendered.body(), rendered.level())) {
                created++;
            }
        }
        LOG.debugf("Accounting notifications processed event_type=%s event_id=%s created=%d",
                event.eventType(), event.eventId(), created);
    }

    private List<UUID> recipients(Map<String, Object> payload) {
        Set<UUID> result = new LinkedHashSet<>();
        Object raw = payload.get("recipient_user_ids");
        if (raw instanceof Collection<?> items) {
            for (Object item : items) {
                if (item == null) continue;
                try {
                    result.add(UUID.fromString(String.valueOf(item).trim()));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return new ArrayList<>(result);
    }
}
