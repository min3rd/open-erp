package com.vn9melody.openerp.plugins.inappnotification.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import io.quarkus.hibernate.orm.PersistenceUnit;
import com.vn9melody.openerp.plugins.inappnotification.api.NotificationErrorCode;
import com.vn9melody.openerp.plugins.inappnotification.dto.CreateNotificationRequest;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationPreferenceDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationSettingsDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.PreferenceRequest;
import com.vn9melody.openerp.plugins.inappnotification.dto.SaveNotificationSettingsRequest;
import com.vn9melody.openerp.plugins.inappnotification.repository.NotificationPreferenceRepository;
import com.vn9melody.openerp.plugins.inappnotification.repository.NotificationRepository;
import com.vn9melody.openerp.plugins.inappnotification.repository.NotificationSettingsRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Notification use cases. All data access goes through framework Panache
 * repositories bound to {@code pu-in-app-notification}; no SQL/table/column
 * string or query descriptor lives in this service (ADR-S21-004 D-01,
 * AC-S21-08/19).
 */
@ApplicationScoped
public class NotificationService {

    private static final Set<String> LEVELS = Set.of("INFO", "WARN", "ERROR");
    private static final String TENANT_SCOPE = "TENANT";

    @Inject
    @PersistenceUnit("pu-in-app-notification")
    NotificationRepository notifications;

    @Inject
    @PersistenceUnit("pu-in-app-notification")
    NotificationPreferenceRepository preferences;

    @Inject
    @PersistenceUnit("pu-in-app-notification")
    NotificationSettingsRepository settings;

    @Inject
    TenantContext context;

    /** Test hooks for driving the service outside CDI. */
    public void setRepository(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public void setPreferenceRepository(NotificationPreferenceRepository preferences) {
        this.preferences = preferences;
    }

    public void setSettingsRepository(NotificationSettingsRepository settings) {
        this.settings = settings;
    }

    public void setContext(TenantContext context) {
        this.context = context;
    }

    public List<NotificationDto> listMine() {
        UUID userId = requireUser();
        return notifications.listAllMine(tenantId(), userId).stream()
                .map(NotificationDto::from)
                .toList();
    }

    public NotificationDto create(CreateNotificationRequest request) {
        if (request == null || request.recipientId() == null) {
            throw new ApiException(400, NotificationErrorCode.NOTIFICATION_RECIPIENT_REQUIRED,
                    "recipient_id is required");
        }
        if (request.title() == null || request.title().isBlank()) {
            throw new ApiException(400, NotificationErrorCode.NOTIFICATION_TITLE_REQUIRED,
                    "title is required");
        }
        String recipientText = request.recipientText() == null ? "" : request.recipientText();
        String level = normalizeLevel(request.level());
        return NotificationDto.from(notifications.create(tenantId(), request.recipientId(), recipientText,
                request.title(), request.body(), level, Instant.now()));
    }

    /**
     * Idempotent create for event consumers (Sprint 14 / ADR-S14-002 §6).
     * Returns true only when the notification was newly persisted; a retried
     * event with the same deterministic id is a no-op.
     */
    public boolean createIfAbsent(UUID notificationId, UUID recipientId, String recipientText,
                                  String title, String body, String level) {
        if (notificationId == null || recipientId == null) {
            throw new ApiException(400, NotificationErrorCode.NOTIFICATION_RECIPIENT_REQUIRED,
                    "recipient_id is required");
        }
        if (title == null || title.isBlank()) {
            throw new ApiException(400, NotificationErrorCode.NOTIFICATION_TITLE_REQUIRED,
                    "title is required");
        }
        UUID tenantId = tenantId();
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
        if (notifications.exists(tenantId, notificationId)) {
            return false;
        }
        notifications.create(notificationId, tenantId, recipientId,
                recipientText == null ? "" : recipientText, title, body,
                normalizeLevel(level), Instant.now());
        return true;
    }

    public int markRead(UUID id) {
        UUID userId = requireUser();
        int affected = notifications.markRead(tenantId(), id, userId, Instant.now());
        if (affected == 0) {
            throw new ApiException(404, NotificationErrorCode.NOTIFICATION_NOT_FOUND,
                    "Notification was not found for this user");
        }
        return affected;
    }

    public int markAllRead() {
        UUID userId = requireUser();
        return notifications.markAllRead(tenantId(), userId, Instant.now());
    }

    public NotificationPreferenceDto preferences() {
        UUID userId = requireUser();
        var current = preferences.findByUser(tenantId(), userId);
        return current == null
                ? new NotificationPreferenceDto(null, userId, false, true, "INFO", null)
                : NotificationPreferenceDto.from(current);
    }

    public NotificationPreferenceDto savePreferences(PreferenceRequest request) {
        UUID userId = requireUser();
        String level = normalizeLevel(request == null ? null : request.levelMin());
        boolean email = request != null && request.channelEmail();
        boolean inApp = request == null || request.channelInApp();
        return NotificationPreferenceDto.from(
                preferences.upsert(tenantId(), userId, email, inApp, level, Instant.now()));
    }

    public NotificationSettingsDto settings() {
        var current = settings.findByScope(tenantId(), TENANT_SCOPE);
        return current == null
                ? new NotificationSettingsDto(null, null, null, null, null, null, null)
                : NotificationSettingsDto.from(current);
    }

    public NotificationSettingsDto saveSettings(SaveNotificationSettingsRequest request) {
        String level = request == null || request.levelMin() == null || request.levelMin().isBlank()
                ? null : normalizeLevel(request.levelMin());
        String displayName = blankToNull(request == null ? null : request.displayName());
        String supportEmail = blankToNull(request == null ? null : request.supportEmail());
        Boolean email = request == null ? null : request.channelEmail();
        Boolean inApp = request == null ? null : request.channelInApp();
        return NotificationSettingsDto.from(
                settings.upsert(tenantId(), TENANT_SCOPE, displayName, supportEmail,
                        email, inApp, level, Instant.now()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID tenantId() {
        return context == null ? null : context.tenantId();
    }

    private UUID requireUser() {
        UUID userId = context == null ? null : context.userId();
        if (userId == null) {
            throw new ApiException(401, NotificationErrorCode.NOTIFICATION_FORBIDDEN,
                    "Authenticated user is required");
        }
        return userId;
    }

    private String normalizeLevel(String level) {
        if (level == null || level.isBlank()) {
            return "INFO";
        }
        String normalized = level.toUpperCase();
        if (!LEVELS.contains(normalized)) {
            throw new ApiException(400, NotificationErrorCode.NOTIFICATION_LEVEL_INVALID,
                    "level must be INFO, WARN or ERROR");
        }
        return normalized;
    }
}
