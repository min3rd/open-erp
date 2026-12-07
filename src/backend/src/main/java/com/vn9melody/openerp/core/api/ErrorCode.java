package com.vn9melody.openerp.core.api;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.regex.Pattern;

/**
 * Canonical Core-owned response codes (ADR-S19-003 / DES-API-S19-001).
 *
 * <p>The enum constant name is the wire value: {@link #code()} is annotated with
 * {@link JsonValue}, so Jackson serializes the enum as the UPPER_SNAKE_CASE
 * string expected by the frontend i18n catalog.</p>
 *
 * <p>Plugin-defined codes (for example {@code PluginErrorCode},
 * {@code CatalogErrorCode}) intentionally stay {@code String}; they use the
 * legacy {@code ApiException(String)} overloads.</p>
 */
public enum ErrorCode {

    // Notification settings
    NOTIFICATION_SETTINGS_SUCCESS,
    NOTIFICATION_SETTINGS_SAVED,

    // Auth Success
    AUTH_REGISTER_SUCCESS,
    AUTH_EMAIL_VERIFIED_SUCCESS,
    AUTH_BUSINESS_REGISTER_SUCCESS,
    AUTH_LOGIN_SUCCESS,
    AUTH_SELECT_TENANT_REQUIRED,
    AUTH_2FA_REQUIRED,
    AUTH_FORGOT_PASSWORD_REQUESTED,
    AUTH_PASSWORD_RESET_SUCCESS,
    AUTH_LOGOUT_SUCCESS,
    AUTH_TENANT_SWITCH_SUCCESS,
    AUTH_TOKEN_REFRESH_SUCCESS,
    AUTH_VERIFICATION_EMAIL_RESENT,

    // Auth Errors
    AUTH_EMAIL_ALREADY_EXISTS,
    AUTH_TENANT_SLUG_DUPLICATE,
    AUTH_TENANT_SLUG_AVAILABLE,
    AUTH_INVALID_CREDENTIALS,
    AUTH_ACCOUNT_LOCKED,
    AUTH_OTP_INVALID_OR_EXPIRED,
    AUTH_2FA_CODE_INVALID,
    AUTH_2FA_ATTEMPTS_EXCEEDED,
    AUTH_RESET_TOKEN_INVALID_OR_EXPIRED,
    AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED,
    AUTH_OTP_RESEND_TOO_SOON,
    AUTH_TENANT_ACCESS_DENIED,
    AUTH_TENANT_SUSPENDED,
    AUTH_TENANT_SWITCH_RATE_LIMITED,

    // Account Success
    ACCOUNT_PROFILE_FETCH_SUCCESS,
    ACCOUNT_PROFILE_UPDATE_SUCCESS,
    ACCOUNT_PASSWORD_CHANGE_SUCCESS,
    ACCOUNT_2FA_STATUS_FETCH_SUCCESS,
    ACCOUNT_2FA_SETUP_SUCCESS,
    ACCOUNT_2FA_ENABLED_SUCCESS,
    ACCOUNT_2FA_DISABLED_SUCCESS,
    ACCOUNT_2FA_BACKUP_CODES_REGENERATED,
    ACCOUNT_SESSIONS_FETCH_SUCCESS,
    ACCOUNT_SESSION_REVOKED_SUCCESS,
    ACCOUNT_AVATAR_UPLOAD_SUCCESS,
    ACCOUNT_OTHER_SESSIONS_REVOKED_SUCCESS,

    // Account Errors
    ACCOUNT_OLD_PASSWORD_INCORRECT,
    ACCOUNT_2FA_ALREADY_ENABLED,
    ACCOUNT_2FA_NOT_ENABLED,
    ACCOUNT_2FA_INVALID_PASSWORD_OR_CODE,
    ACCOUNT_SESSION_NOT_FOUND,
    ACCOUNT_AVATAR_INVALID_TYPE,
    ACCOUNT_AVATAR_TOO_LARGE,
    ACCOUNT_AVATAR_NOT_FOUND,
    STORAGE_WRITE_FAILED,
    STORAGE_OBJECT_NOT_FOUND,
    STORAGE_INVALID_REF,

    // General Validation & System
    VALIDATION_FAILED,
    VALIDATION_REQUIRED,
    VALIDATION_EMAIL,
    VALIDATION_SIZE,
    VALIDATION_PATTERN,
    VALIDATION_PASSWORD_TOO_WEAK,
    VALIDATION_MIN,
    VALIDATION_MAX,
    VALIDATION_INVALID,
    VALIDATION_MALFORMED_JSON,
    VALIDATION_SLUG_INVALID,
    VALIDATION_EMAIL_DUPLICATE,
    VALIDATION_SLUG_DUPLICATE,
    BAD_REQUEST,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    METHOD_NOT_ALLOWED,
    UNSUPPORTED_MEDIA_TYPE,
    INTERNAL_SERVER_ERROR,

    // IAM Functional & Data Permission Enforcement (SOL-02, TASK-267/289/290)
    IAM_PERMISSION_DENIED_FUNCTIONAL,
    IAM_PERMISSION_DENIED_DATA_SCOPE,
    IAM_PERMISSION_DENIED_EXPORT,

    // Tenant lifecycle guards (SOL-01, TASK-272/288)
    TENANT_LOCKED,
    TENANT_SUSPENDED,
    TENANT_NOT_FOUND,

    // Tenant request context (Sprint 19 / ADR-S19-001)
    TENANT_CONTEXT_REQUIRED,
    TENANT_CONTEXT_INVALID,

    // Plugin route payload validation (Sprint 19 / FEAT-60)
    PLUGIN_ROUTE_PAYLOAD_INVALID,
    PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED,
    PLUGIN_ROUTE_PLUGIN_MISMATCH,
    PLUGIN_ROUTE_PATH_FORBIDDEN,

    // Tenant UI preferences (Sprint 04, TASK-357)
    TENANT_UI_PREFERENCES_FETCH_SUCCESS,
    TENANT_UI_PREFERENCES_UPDATE_SUCCESS,
    TENANT_UI_PREFERENCES_INVALID_THEME,

    // User UI preferences (Sprint 04, TASK-369)
    USER_UI_PREFERENCES_FETCH_SUCCESS,
    USER_UI_PREFERENCES_UPDATE_SUCCESS,
    USER_UI_PREFERENCES_INVALID_VALUE,

    // Account language preference (Sprint 04, FEAT-29)
    ACCOUNT_LANGUAGE_UNSUPPORTED,

    // Tenant resource quota (TASK-269 / BUG-53)
    PLATFORM_TENANT_QUOTA_EXCEEDED,

    // Impersonation safety guard (BUG-68 / BR-SA-04)
    SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN,

    // Reference Entity success codes (FEAT-17 / TASK-284, DES-02-API 6.3)
    CORE_SAMPLE_RECORD_CREATED,
    CORE_SAMPLE_RECORD_LIST_SUCCESS,
    CORE_SAMPLE_RECORD_DETAIL_SUCCESS,
    CORE_SAMPLE_RECORD_UPDATED,
    CORE_SAMPLE_RECORD_DELETED,
    CORE_SAMPLE_RECORD_SHARED,
    CORE_SAMPLE_RECORD_EXPORTED;

    private static final Pattern WIRE_NAME = Pattern.compile("^[A-Z][A-Z0-9_]*$");

    /** Wire representation; always the enum constant name. */
    @JsonValue
    public String code() {
        return name();
    }

    /** True when the constant name is a valid UPPER_SNAKE_CASE wire code. */
    public boolean hasValidWireName() {
        return WIRE_NAME.matcher(name()).matches();
    }

    /** Lenient lookup for values coming from external/legacy sources. */
    public static ErrorCode fromCode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
