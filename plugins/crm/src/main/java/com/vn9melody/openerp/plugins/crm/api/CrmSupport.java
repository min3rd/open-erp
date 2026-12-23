package com.vn9melody.openerp.plugins.crm.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Validation, pagination, normalisation and standard error factories for the CRM module. */
public final class CrmSupport {

    public static final int DEFAULT_PAGE_SIZE = 100;
    public static final List<Integer> ALLOWED_PAGE_SIZES = List.of(20, 50, 100, 200);
    private static final Set<Integer> ALLOWED_PAGE_SIZE_SET = Set.copyOf(ALLOWED_PAGE_SIZES);

    private CrmSupport() {}

    // ------------------------------------------------------------------
    // Pagination / sort contract (DES-API §4)
    // ------------------------------------------------------------------

    public static int page(int page) {
        if (page < 0) {
            throw validation("page", "VALIDATION_MIN_VALUE", Map.of("min", 0));
        }
        return page;
    }

    public static int size(Integer size) {
        if (size == null) {
            return DEFAULT_PAGE_SIZE;
        }
        if (!ALLOWED_PAGE_SIZE_SET.contains(size)) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.ALLOWED, ALLOWED_PAGE_SIZES);
            throw new ApiException(400, CrmErrorCode.CRM_INVALID_PAGE_SIZE,
                "Page size must be one of 20, 50, 100 or 200", params);
        }
        return size;
    }

    public static String direction(String direction, String defaultDirection) {
        if (direction == null || direction.isBlank()) {
            return defaultDirection;
        }
        String normalized = direction.trim().toLowerCase(Locale.ROOT);
        if (!"asc".equals(normalized) && !"desc".equals(normalized)) {
            throw invalidEnum("direction", List.of("asc", "desc"));
        }
        return normalized;
    }

    public static String sortField(String sort, String defaultField, List<String> allowlist) {
        if (sort == null || sort.isBlank()) {
            return defaultField;
        }
        String normalized = sort.trim();
        if (!allowlist.contains(normalized)) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.FIELD, normalized);
            params.put(CrmResponseKey.Json.ALLOWED, allowlist);
            throw new ApiException(400, CrmErrorCode.CRM_UNSUPPORTED_SORT,
                "Unsupported sort field", params);
        }
        return normalized;
    }

    public static void validateDateRange(LocalDate from, LocalDate to, String field) {
        if (from != null && to != null && from.isAfter(to)) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.FROM, from.toString());
            params.put(CrmResponseKey.Json.TO, to.toString());
            throw new ApiException(400, CrmErrorCode.CRM_DATE_RANGE_INVALID,
                "The date range is invalid", params);
        }
    }

    // ------------------------------------------------------------------
    // Parsing / normalisation
    // ------------------------------------------------------------------

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String requireText(String value, String field) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw validation(field, "VALIDATION_REQUIRED", Map.of());
        }
        return trimmed;
    }

    public static String maxLength(String value, int max, String field) {
        if (value != null && value.length() > max) {
            throw validation(field, "VALIDATION_MAX_LENGTH", Map.of("max", max));
        }
        return value;
    }

    public static UUID requireUuid(UUID value, String field) {
        if (value == null) {
            throw validation(field, "VALIDATION_REQUIRED", Map.of());
        }
        return value;
    }

    public static UUID parseUuid(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException e) {
            throw validation(field, "VALIDATION_INVALID", Map.of());
        }
    }

    public static UUID requireUuidText(String raw, String field) {
        UUID value = parseUuid(raw, field);
        if (value == null) {
            throw validation(field, "VALIDATION_REQUIRED", Map.of());
        }
        return value;
    }

    public static Instant parseInstant(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw validation(field, "VALIDATION_INVALID", Map.of());
        }
    }

    public static LocalDate parseDate(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw validation(field, "VALIDATION_INVALID", Map.of());
        }
    }

    public static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String field, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw invalidEnum(field, Arrays.stream(type.getEnumConstants()).map(Enum::name).toList());
        }
    }

    public static <E extends Enum<E>> E requireEnum(Class<E> type, E value, String field) {
        if (value == null) {
            throw validation(field, "VALIDATION_REQUIRED", Map.of());
        }
        return value;
    }

    public static ApiException invalidEnum(String field, List<String> allowed) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.ALLOWED, allowed);
        return new ApiException(400, CrmErrorCode.CRM_INVALID_ENUM,
            "Invalid enum value", Map.of(CrmResponseKey.Json.FIELD, field),
            List.of(new ApiFieldError(field, "VALIDATION_INVALID_ENUM", params)));
    }

    public static String normalizePhone(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            return null;
        }
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.startsWith("84") && digits.length() >= 10) {
            digits = "0" + digits.substring(2);
        }
        return digits.isEmpty() ? null : digits;
    }

    public static String normalizeEmail(String raw) {
        String value = trimToNull(raw);
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    public static String normalizeTaxCode(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            return null;
        }
        String normalized = value.replaceAll("[\\s\\-.]", "").toUpperCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }

    public static BigDecimal money(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal rate(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal qty(BigDecimal value) {
        return value == null ? null : value.setScale(6, RoundingMode.HALF_UP);
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static String hash(String... parts) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String part : parts) {
                digest.update(String.valueOf(part).getBytes(StandardCharsets.UTF_8));
                digest.update((byte) '|');
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------
    // Error factories (4 standard envelopes via ApiExceptionMapper)
    // ------------------------------------------------------------------

    public static ApiException validation(String field, String fieldCode, Map<String, Object> params) {
        return new ApiException(400, CrmErrorCode.CRM_VALIDATION_FAILED,
            "CRM request validation failed", params,
            List.of(new ApiFieldError(field, fieldCode, params == null ? Map.of() : params)));
    }

    public static ApiException fieldError(int status, String code, String message, String field,
                                          Map<String, Object> params) {
        return new ApiException(status, code, message, params == null ? Map.of() : params,
            List.of(new ApiFieldError(field, code, params == null ? Map.of() : params)));
    }

    public static ApiException fieldError(int status, String code, String message, String field,
                                          String fieldCode, Map<String, Object> params) {
        return new ApiException(status, code, message, params == null ? Map.of() : params,
            List.of(new ApiFieldError(field, fieldCode, params == null ? Map.of() : params)));
    }

    public static ApiException errors(int status, String code, String message,
                                      Map<String, Object> params, List<ApiFieldError> errors) {
        return new ApiException(status, code, message, params == null ? Map.of() : params, errors);
    }

    public static ApiException badRequest(String code, String message, Map<String, Object> params) {
        return new ApiException(400, code, message, params == null ? Map.of() : params);
    }

    public static ApiException notFound(String code, Map<String, Object> params) {
        return new ApiException(404, code, "CRM resource not found", params == null ? Map.of() : params);
    }

    public static ApiException conflict(String code, Map<String, Object> params) {
        return new ApiException(409, code, "CRM resource conflict", params == null ? Map.of() : params);
    }

    public static ApiException forbidden(String code, Map<String, Object> params) {
        return new ApiException(403, code, "CRM access denied", params == null ? Map.of() : params);
    }

    public static ApiException unprocessable(String code, Map<String, Object> params) {
        return new ApiException(422, code, "CRM business rule rejected the operation",
            params == null ? Map.of() : params);
    }

    public static ApiException unprocessableErrors(String code, String message,
                                                   Map<String, Object> params, List<ApiFieldError> errors) {
        return new ApiException(422, code, message, params == null ? Map.of() : params, errors);
    }

    public static ApiException dataScopeDenied(String scope) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.SCOPE, scope);
        return forbidden(CrmErrorCode.CRM_DATA_SCOPE_DENIED, params);
    }
}
