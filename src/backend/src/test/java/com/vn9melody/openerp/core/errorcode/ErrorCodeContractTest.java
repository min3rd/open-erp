package com.vn9melody.openerp.core.errorcode;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vn9melody.openerp.core.api.ApiErrorResponse;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Sprint 19 / G6: enum shape, wire format and the four response templates. */
class ErrorCodeContractTest {

    private static final Pattern WIRE_NAME = Pattern.compile("^[A-Z][A-Z0-9_]*$");
    private final ObjectMapper mapper = JsonMapper.builder()
        .addModule(new JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .build();

    @Test
    @DisplayName("AC-S19-22: ErrorCode names are unique UPPER_SNAKE_CASE wire values")
    void enumNamesAndLookup() {
        Set<String> names = new HashSet<>();
        for (ErrorCode code : ErrorCode.values()) {
            Assertions.assertTrue(WIRE_NAME.matcher(code.name()).matches(), "invalid wire name: " + code.name());
            Assertions.assertTrue(names.add(code.name()), "duplicate ErrorCode: " + code.name());
            Assertions.assertEquals(code.name(), code.code());
            Assertions.assertSame(code, ErrorCode.fromCode(code.name()));
        }
        Assertions.assertNull(ErrorCode.fromCode(null));
        Assertions.assertNull(ErrorCode.fromCode(""));
        Assertions.assertNull(ErrorCode.fromCode("NOT_A_CORE_CODE"));
    }

    @Test
    @DisplayName("AC-S19-22: Jackson serializes ErrorCode as a UPPER_SNAKE_CASE string")
    void enumSerialization() throws Exception {
        Assertions.assertEquals("\"AUTH_LOGIN_SUCCESS\"",
            mapper.writeValueAsString(ErrorCode.AUTH_LOGIN_SUCCESS));
    }

    @Test
    @DisplayName("AC-S19-22: single-resource response has success/code/message/params/data")
    void singleResponseTemplate() throws Exception {
        ApiResponse<Map<String, Object>> response = ApiResponse.success(
            ErrorCode.ACCOUNT_PROFILE_FETCH_SUCCESS, "Profile retrieved successfully.",
            Map.of("user_id", "b2c9a101-0000-4000-a000-000000000001"));

        JsonNode json = mapper.readTree(mapper.writeValueAsString(response));
        Assertions.assertTrue(json.get("success").asBoolean());
        Assertions.assertEquals("ACCOUNT_PROFILE_FETCH_SUCCESS", json.get("code").asText());
        Assertions.assertEquals("Profile retrieved successfully.", json.get("message").asText());
        Assertions.assertTrue(json.get("params").isObject());
        Assertions.assertTrue(json.get("data").isObject());
    }

    @Test
    @DisplayName("AC-S19-22: paginated response uses items/page/size/total_items/total_pages")
    void paginatedResponseTemplate() throws Exception {
        ApiResponse<?> response = ApiResponse.successPaged(
            ErrorCode.CORE_SAMPLE_RECORD_LIST_SUCCESS, "Records retrieved successfully.",
            List.of(Map.of("id", "0f6b7c1e-0000-4000-a000-000000000001")), 0, 20, 142);

        JsonNode data = mapper.readTree(mapper.writeValueAsString(response)).get("data");
        Assertions.assertTrue(data.get("items").isArray());
        Assertions.assertEquals(0, data.get("page").asInt());
        Assertions.assertEquals(20, data.get("size").asInt());
        Assertions.assertEquals(142, data.get("total_items").asLong());
        Assertions.assertEquals(8, data.get("total_pages").asInt());
        Assertions.assertFalse(data.has("content"));
        Assertions.assertFalse(data.has("total_elements"));
    }

    @Test
    @DisplayName("AC-S19-22: non-paginated list is wrapped in data.items")
    void listResponseTemplate() throws Exception {
        ApiResponse<?> response = ApiResponse.successList(
            ErrorCode.ACCOUNT_SESSIONS_FETCH_SUCCESS, "Sessions retrieved successfully.",
            List.of(Map.of("session_id", "s-001")));

        JsonNode data = mapper.readTree(mapper.writeValueAsString(response)).get("data");
        Assertions.assertTrue(data.get("items").isArray());
        Assertions.assertEquals(1, data.get("items").size());
    }

    @Test
    @DisplayName("AC-S19-22: error response has success=false/errors[]/ISO timestamp")
    void errorResponseTemplate() throws Exception {
        ApiErrorResponse error = new ApiErrorResponse(
            ErrorCode.TENANT_LOCKED, "Tenant is locked.",
            Map.of("tenant_id", "e5b30000-0000-4000-a000-000000000001"),
            List.of(new ApiFieldError("tenant_id", ErrorCode.VALIDATION_REQUIRED, Map.of())));

        JsonNode json = mapper.readTree(mapper.writeValueAsString(error));
        Assertions.assertFalse(json.get("success").asBoolean());
        Assertions.assertEquals("TENANT_LOCKED", json.get("code").asText());
        Assertions.assertTrue(json.get("params").isObject());
        Assertions.assertTrue(json.get("errors").isArray());
        JsonNode fieldError = json.get("errors").get(0);
        Assertions.assertEquals("tenant_id", fieldError.get("field").asText());
        Assertions.assertEquals("VALIDATION_REQUIRED", fieldError.get("code").asText());
        Assertions.assertTrue(fieldError.get("params").isObject());
        Assertions.assertDoesNotThrow(() -> Instant.parse(json.get("timestamp").asText()));
    }

    @Test
    @DisplayName("AC-S19-22: enum set matches the legacy String constant inventory")
    void legacyConstantsPreserved() {
        Set<String> expected = Set.of(
            "NOTIFICATION_SETTINGS_SUCCESS", "NOTIFICATION_SETTINGS_SAVED",
            "AUTH_REGISTER_SUCCESS", "AUTH_EMAIL_VERIFIED_SUCCESS", "AUTH_BUSINESS_REGISTER_SUCCESS",
            "AUTH_LOGIN_SUCCESS", "AUTH_SELECT_TENANT_REQUIRED", "AUTH_2FA_REQUIRED",
            "AUTH_FORGOT_PASSWORD_REQUESTED", "AUTH_PASSWORD_RESET_SUCCESS", "AUTH_LOGOUT_SUCCESS",
            "AUTH_TENANT_SWITCH_SUCCESS", "AUTH_TOKEN_REFRESH_SUCCESS", "AUTH_VERIFICATION_EMAIL_RESENT",
            "AUTH_EMAIL_ALREADY_EXISTS", "AUTH_TENANT_SLUG_DUPLICATE", "AUTH_TENANT_SLUG_AVAILABLE",
            "AUTH_INVALID_CREDENTIALS", "AUTH_ACCOUNT_LOCKED", "AUTH_OTP_INVALID_OR_EXPIRED",
            "AUTH_2FA_CODE_INVALID", "AUTH_2FA_ATTEMPTS_EXCEEDED", "AUTH_RESET_TOKEN_INVALID_OR_EXPIRED",
            "AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED", "AUTH_OTP_RESEND_TOO_SOON", "AUTH_TENANT_ACCESS_DENIED",
            "AUTH_TENANT_SUSPENDED", "AUTH_TENANT_SWITCH_RATE_LIMITED",
            "ACCOUNT_PROFILE_FETCH_SUCCESS", "ACCOUNT_PROFILE_UPDATE_SUCCESS", "ACCOUNT_PASSWORD_CHANGE_SUCCESS",
            "ACCOUNT_2FA_STATUS_FETCH_SUCCESS", "ACCOUNT_2FA_SETUP_SUCCESS", "ACCOUNT_2FA_ENABLED_SUCCESS",
            "ACCOUNT_2FA_DISABLED_SUCCESS", "ACCOUNT_2FA_BACKUP_CODES_REGENERATED",
            "ACCOUNT_SESSIONS_FETCH_SUCCESS", "ACCOUNT_SESSION_REVOKED_SUCCESS",
            "ACCOUNT_AVATAR_UPLOAD_SUCCESS", "ACCOUNT_OTHER_SESSIONS_REVOKED_SUCCESS",
            "ACCOUNT_OLD_PASSWORD_INCORRECT", "ACCOUNT_2FA_ALREADY_ENABLED", "ACCOUNT_2FA_NOT_ENABLED",
            "ACCOUNT_2FA_INVALID_PASSWORD_OR_CODE", "ACCOUNT_SESSION_NOT_FOUND", "ACCOUNT_AVATAR_INVALID_TYPE",
            "ACCOUNT_AVATAR_TOO_LARGE", "ACCOUNT_AVATAR_NOT_FOUND", "STORAGE_WRITE_FAILED",
            "STORAGE_OBJECT_NOT_FOUND", "STORAGE_INVALID_REF", "VALIDATION_FAILED", "VALIDATION_REQUIRED",
            "VALIDATION_EMAIL", "VALIDATION_SIZE", "VALIDATION_PATTERN", "VALIDATION_PASSWORD_TOO_WEAK",
            "VALIDATION_MIN", "VALIDATION_MAX", "VALIDATION_INVALID", "VALIDATION_MALFORMED_JSON",
            "VALIDATION_SLUG_INVALID", "VALIDATION_EMAIL_DUPLICATE", "VALIDATION_SLUG_DUPLICATE",
            "BAD_REQUEST", "UNAUTHORIZED", "FORBIDDEN", "NOT_FOUND", "METHOD_NOT_ALLOWED",
            "UNSUPPORTED_MEDIA_TYPE", "INTERNAL_SERVER_ERROR", "IAM_PERMISSION_DENIED_FUNCTIONAL",
            "IAM_PERMISSION_DENIED_DATA_SCOPE", "IAM_PERMISSION_DENIED_EXPORT", "TENANT_LOCKED",
            "TENANT_SUSPENDED", "TENANT_NOT_FOUND", "TENANT_UI_PREFERENCES_FETCH_SUCCESS",
            "TENANT_UI_PREFERENCES_UPDATE_SUCCESS", "TENANT_UI_PREFERENCES_INVALID_THEME",
            "USER_UI_PREFERENCES_FETCH_SUCCESS", "USER_UI_PREFERENCES_UPDATE_SUCCESS",
            "USER_UI_PREFERENCES_INVALID_VALUE", "ACCOUNT_LANGUAGE_UNSUPPORTED",
            "PLATFORM_TENANT_QUOTA_EXCEEDED", "SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN",
            "CORE_SAMPLE_RECORD_CREATED", "CORE_SAMPLE_RECORD_LIST_SUCCESS",
            "CORE_SAMPLE_RECORD_DETAIL_SUCCESS", "CORE_SAMPLE_RECORD_UPDATED",
            "CORE_SAMPLE_RECORD_DELETED", "CORE_SAMPLE_RECORD_SHARED", "CORE_SAMPLE_RECORD_EXPORTED",
            "TENANT_CONTEXT_REQUIRED", "TENANT_CONTEXT_INVALID",
            "PLUGIN_ROUTE_PAYLOAD_INVALID", "PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED",
            "PLUGIN_ROUTE_PLUGIN_MISMATCH", "PLUGIN_ROUTE_PATH_FORBIDDEN");

        Set<String> actual = new HashSet<>(Arrays.stream(ErrorCode.values()).map(Enum::name).toList());
        // Every legacy wire code must stay present; later sprints append new codes
        // (Sprint 22 module registry/public session codes are asserted below).
        Assertions.assertTrue(actual.containsAll(expected),
            "Missing legacy ErrorCode constants: " + expected.stream().filter(c -> !actual.contains(c)).toList());
        Assertions.assertTrue(actual.containsAll(Set.of(
            "MODULE_LIST_SUCCESS", "MODULE_UI_MANIFEST_SUCCESS", "TENANT_MODULE_LIST_SUCCESS",
            "MODULE_ENABLED_SUCCESS", "MODULE_DISABLED_SUCCESS", "PLATFORM_MODULE_LIST_SUCCESS",
            "PLATFORM_TENANT_MODULE_LIST_SUCCESS", "PLATFORM_MODULE_UPDATED_SUCCESS",
            "PUBLIC_SESSION_ISSUED", "VALIDATION_INVALID_ENUM", "MODULE_DISABLED_FOR_TENANT",
            "MODULE_NOT_FOUND", "MODULE_DEPENDENCY_NOT_ENABLED", "MODULE_DEPENDENCY_CONFLICT",
            "MODULE_STATUS_CONFLICT", "MODULE_STATUS_INVALID", "PUBLIC_TENANT_NOT_FOUND",
            "PUBLIC_MODULE_TARGET_NOT_AVAILABLE", "PUBLIC_SURFACE_SCOPE_FORBIDDEN",
            "PUBLIC_RATE_LIMITED", "DOCTPL_VERIFY_UNAVAILABLE")));
    }
}
