package com.vn9melody.openerp.plugins.inappnotification.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.inappnotification.api.NotificationErrorCode;
import com.vn9melody.openerp.plugins.inappnotification.dto.CreateNotificationRequest;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationPreferenceDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationSettingsDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.PreferenceRequest;
import com.vn9melody.openerp.plugins.inappnotification.dto.SaveNotificationSettingsRequest;
import com.vn9melody.openerp.plugins.inappnotification.model.Notification;
import com.vn9melody.openerp.plugins.inappnotification.model.NotificationPreference;
import com.vn9melody.openerp.plugins.inappnotification.model.NotificationSettings;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@ApplicationScoped
public class NotificationService {

    private static final Set<String> LEVELS = Set.of("INFO", "WARN", "ERROR");
    private static final int DEFAULT_LIST_PAGE_SIZE = 20;

    private static final String SQL_NOTIFICATION_LIST = """
            SELECT id, recipient_id, recipient_text, title, body, level, read_at, created_at
            FROM plg_in_app_notification_notifications
            WHERE tenant_id = ? AND recipient_id = ?
            ORDER BY created_at DESC
            LIMIT ? OFFSET ?
            """;

    private static final String SQL_NOTIFICATION_LIST_COUNT = """
            SELECT count(*)
            FROM plg_in_app_notification_notifications
            WHERE tenant_id = ? AND recipient_id = ?
            """;

    private static final String SQL_NOTIFICATION_CREATE = """
            INSERT INTO plg_in_app_notification_notifications
                (tenant_id, recipient_id, recipient_text, title, body, level, read_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id, recipient_id, title, level, read_at, created_at
            """;

    private static final String SQL_NOTIFICATION_MARK_READ = """
            UPDATE plg_in_app_notification_notifications
            SET read_at = ?
            WHERE tenant_id = ? AND id = ? AND recipient_id = ?
            """;

    private static final String SQL_NOTIFICATION_MARK_ALL_READ = """
            UPDATE plg_in_app_notification_notifications
            SET read_at = ?
            WHERE tenant_id = ? AND recipient_id = ? AND read_at IS NULL
            """;

    private static final String SQL_PREFERENCE_GET = """
            SELECT id, user_id, channel_email, channel_in_app, level_min, updated_at
            FROM plg_in_app_notification_preferences
            WHERE tenant_id = ? AND user_id = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;

    private static final String SQL_PREFERENCE_GET_COUNT = """
            SELECT count(*)
            FROM plg_in_app_notification_preferences
            WHERE tenant_id = ? AND user_id = ?
            """;

    private static final String SQL_PREFERENCE_INSERT = """
            INSERT INTO plg_in_app_notification_preferences
                (tenant_id, user_id, channel_email, channel_in_app, level_min, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id, user_id, channel_email, channel_in_app, level_min, updated_at
            """;

    private static final String SQL_PREFERENCE_UPDATE = """
            UPDATE plg_in_app_notification_preferences
            SET channel_email = ?, channel_in_app = ?, level_min = ?, updated_at = ?
            WHERE tenant_id = ? AND user_id = ?
            RETURNING id, user_id, channel_email, channel_in_app, level_min, updated_at
            """;

    private static final String SQL_SETTINGS_GET = """
            SELECT id, display_name, support_email, channel_email, channel_in_app, level_min, updated_at
            FROM plg_in_app_notification_preferences
            WHERE tenant_id = ? AND scope = ?
            ORDER BY id ASC
            LIMIT ? OFFSET ?
            """;

    private static final String SQL_SETTINGS_GET_COUNT = """
            SELECT count(*)
            FROM plg_in_app_notification_preferences
            WHERE tenant_id = ? AND scope = ?
            """;

    private static final String SQL_SETTINGS_INSERT = """
            INSERT INTO plg_in_app_notification_preferences
                (tenant_id, scope, display_name, support_email, channel_email, channel_in_app, level_min, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, display_name, support_email, channel_email, channel_in_app, level_min, updated_at
            """;

    private static final String SQL_SETTINGS_UPDATE = """
            UPDATE plg_in_app_notification_preferences
            SET display_name = ?, support_email = ?, channel_email = ?, channel_in_app = ?,
                level_min = ?, updated_at = ?
            WHERE tenant_id = ? AND scope = ?
            RETURNING id, display_name, support_email, channel_email, channel_in_app, level_min, updated_at
            """;

    @Inject
    PluginDataClient client;

    @Inject
    TenantContext context;

    public List<NotificationDto> listMine() {
        UUID userId = requireUser();
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
                SQL_NOTIFICATION_LIST,
                SQL_NOTIFICATION_LIST_COUNT,
                Arrays.asList(tenantId, userId, DEFAULT_LIST_PAGE_SIZE, 0),
                Arrays.asList(tenantId, userId));
        return client.query("notification.list", sql, Map.of("recipient_id", userId)).rows().stream()
                .map(Notification::from)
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
        UUID tenantId = tenantId();
        String recipientText = request.recipientText() == null ? "" : request.recipientText();
        String level = normalizeLevel(request.level());
        Map<String, Object> params = new HashMap<>();
        params.put("recipient_id", request.recipientId());
        params.put("recipient_text", recipientText);
        params.put("title", request.title());
        params.put("body", request.body());
        params.put("level", level);
        params.put("read_at", null);
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
                SQL_NOTIFICATION_CREATE,
                Arrays.asList(tenantId, request.recipientId(), recipientText, request.title(),
                        request.body(), level, null));
        var result = client.write("notification.create", sql, params);
        return NotificationDto.from(Notification.from(result.first()));
    }

    public int markRead(UUID id) {
        UUID userId = requireUser();
        UUID tenantId = tenantId();
        Instant now = Instant.now();
        PluginSqlQuery sql = PluginSqlQuery.write(
                SQL_NOTIFICATION_MARK_READ,
                Arrays.asList(now, tenantId, id, userId));
        var result = client.write("notification.read", sql, Map.of(
                "id", id,
                "recipient_id", userId,
                "read_at", now));
        if (result.affectedRows() == 0) {
            throw new ApiException(404, NotificationErrorCode.NOTIFICATION_NOT_FOUND,
                    "Notification was not found for this user");
        }
        return (int) result.affectedRows();
    }

    public int markAllRead() {
        UUID userId = requireUser();
        UUID tenantId = tenantId();
        Instant now = Instant.now();
        PluginSqlQuery sql = PluginSqlQuery.write(
                SQL_NOTIFICATION_MARK_ALL_READ,
                Arrays.asList(now, tenantId, userId));
        var result = client.write("notification.read.all", sql, Map.of(
                "recipient_id", userId,
                "read_at", now));
        return (int) result.affectedRows();
    }

    public NotificationPreferenceDto preferences() {
        UUID userId = requireUser();
        return currentPreference(userId)
                .map(NotificationPreferenceDto::from)
                .orElseGet(() -> new NotificationPreferenceDto(null, userId, false, true, "INFO", null));
    }

    public NotificationPreferenceDto savePreferences(PreferenceRequest request) {
        UUID userId = requireUser();
        UUID tenantId = tenantId();
        String level = normalizeLevel(request == null ? null : request.levelMin());
        boolean email = request != null && request.channelEmail();
        boolean inApp = request == null || request.channelInApp();
        Instant now = Instant.now();

        if (currentPreference(userId).isPresent()) {
            PluginSqlQuery sql = PluginSqlQuery.writeReturning(
                    SQL_PREFERENCE_UPDATE,
                    Arrays.asList(email, inApp, level, now, tenantId, userId));
            var result = client.write("preference.update", sql, Map.of(
                    "user_id", userId,
                    "channel_email", email,
                    "channel_in_app", inApp,
                    "level_min", level,
                    "updated_at", now));
            return NotificationPreferenceDto.from(NotificationPreference.from(result.first()));
        }
        PluginSqlQuery sql = PluginSqlQuery.writeReturning(
                SQL_PREFERENCE_INSERT,
                Arrays.asList(tenantId, userId, email, inApp, level, now));
        var result = client.write("preference.insert", sql, Map.of(
                "user_id", userId,
                "channel_email", email,
                "channel_in_app", inApp,
                "level_min", level,
                "updated_at", now));
        return NotificationPreferenceDto.from(NotificationPreference.from(result.first()));
    }

    public NotificationSettingsDto settings() {
        List<Map<String, Object>> rows = querySettingsRows();
        return rows.isEmpty()
                ? new NotificationSettingsDto(null, null, null, null, null, null, null)
                : NotificationSettingsDto.from(NotificationSettings.from(rows.get(0)));
    }

    public NotificationSettingsDto saveSettings(SaveNotificationSettingsRequest request) {
        UUID tenantId = tenantId();
        String level = request == null || request.levelMin() == null || request.levelMin().isBlank()
                ? null : normalizeLevel(request.levelMin());
        String displayName = blankToNull(request == null ? null : request.displayName());
        String supportEmail = blankToNull(request == null ? null : request.supportEmail());
        Boolean channelEmail = request == null ? null : request.channelEmail();
        Boolean channelInApp = request == null ? null : request.channelInApp();
        Instant now = Instant.now();

        Map<String, Object> values = new HashMap<>();
        values.put("scope", "TENANT");
        values.put("display_name", displayName);
        values.put("support_email", supportEmail);
        values.put("channel_email", channelEmail);
        values.put("channel_in_app", channelInApp);
        values.put("level_min", level);
        values.put("updated_at", now);

        List<Map<String, Object>> rows = querySettingsRows();
        PluginSqlQuery sql = rows.isEmpty()
                ? PluginSqlQuery.writeReturning(
                        SQL_SETTINGS_INSERT,
                        Arrays.asList(tenantId, "TENANT", displayName, supportEmail,
                                channelEmail, channelInApp, level, now))
                : PluginSqlQuery.writeReturning(
                        SQL_SETTINGS_UPDATE,
                        Arrays.asList(displayName, supportEmail, channelEmail, channelInApp,
                                level, now, tenantId, "TENANT"));
        var result = rows.isEmpty()
                ? client.write("settings.insert", sql, values)
                : client.write("settings.update", sql, values);
        return NotificationSettingsDto.from(NotificationSettings.from(result.first()));
    }

    private List<Map<String, Object>> querySettingsRows() {
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
                SQL_SETTINGS_GET,
                SQL_SETTINGS_GET_COUNT,
                Arrays.asList(tenantId, "TENANT", 1, 0),
                Arrays.asList(tenantId, "TENANT"));
        return client.query("settings.get", sql, Map.of("scope", "TENANT")).rows();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Optional<NotificationPreference> currentPreference(UUID userId) {
        UUID tenantId = tenantId();
        PluginSqlQuery sql = PluginSqlQuery.readPage(
                SQL_PREFERENCE_GET,
                SQL_PREFERENCE_GET_COUNT,
                Arrays.asList(tenantId, userId, 1, 0),
                Arrays.asList(tenantId, userId));
        List<Map<String, Object>> rows = client.query("preference.get", sql,
                Map.of("user_id", userId)).rows();
        return rows.isEmpty()
                ? Optional.empty()
                : Optional.of(NotificationPreference.from(rows.get(0)));
    }

    private UUID tenantId() {
        return context == null ? null : context.tenantId();
    }

    private UUID requireUser() {
        UUID userId = context.userId();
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
