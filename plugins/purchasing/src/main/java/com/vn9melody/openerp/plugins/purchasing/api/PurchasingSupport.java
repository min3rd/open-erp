package com.vn9melody.openerp.plugins.purchasing.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Shared validation, pagination and BigDecimal helpers for Purchasing. */
public final class PurchasingSupport {

    public static final int DEFAULT_PAGE_SIZE = 100;
    private static final Set<Integer> ALLOWED_SIZES = Set.of(20, 50, 100, 200);

    private PurchasingSupport() {}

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
        if (!ALLOWED_SIZES.contains(size)) {
            throw new ApiException(400, PurchasingErrorCode.PUR_INVALID_PAGE_SIZE,
                    "Page size must be one of 20, 50, 100 or 200",
                    Map.of(PurchasingResponseKey.ALLOWED, List.of(20, 50, 100, 200)));
        }
        return size;
    }

    public static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            List<String> allowed = Arrays.stream(type.getEnumConstants()).map(Enum::name).toList();
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(PurchasingResponseKey.ALLOWED, allowed);
            throw new ApiException(400, PurchasingErrorCode.PUR_INVALID_FILTER_ENUM,
                    "Invalid filter enum value",
                    Map.of(PurchasingResponseKey.FIELD, field, PurchasingResponseKey.ALLOWED, allowed),
                    List.of(new ApiFieldError(field, "VALIDATION_INVALID_ENUM", params)));
        }
    }

    public static String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    public static String requireText(String s, String field) {
        String t = trimToNull(s);
        if (t == null) {
            throw validation(field, "VALIDATION_REQUIRED", Map.of());
        }
        return t;
    }

    public static String normalizeTaxCode(String raw) {
        String v = trimToNull(raw);
        if (v == null) return null;
        String norm = v.replaceAll("[\\s\\-.]", "").toUpperCase(Locale.ROOT);
        return norm.isEmpty() ? null : norm;
    }

    public static LocalDate parseDate(String raw, String field) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw validation(field, "VALIDATION_INVALID", Map.of());
        }
    }

    public static UUID parseUuid(String raw, String field) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException e) {
            throw validation(field, "VALIDATION_INVALID", Map.of());
        }
    }

    public static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    public static BigDecimal money(BigDecimal v) {
        return nz(v).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal price(BigDecimal v) {
        return nz(v).setScale(4, RoundingMode.HALF_UP);
    }

    public static BigDecimal qty(BigDecimal v) {
        return nz(v).setScale(6, RoundingMode.HALF_UP);
    }

    public static ApiException validation(String field, String code, Map<String, Object> params) {
        return new ApiException(400, PurchasingErrorCode.PUR_VALIDATION_FAILED,
                "Purchasing validation failed", params == null ? Map.of() : params,
                List.of(new ApiFieldError(field, code, params == null ? Map.of() : params)));
    }

    public static ApiException badRequest(String code, String message, Map<String, Object> params) {
        return new ApiException(400, code, message, params == null ? Map.of() : params);
    }

    public static ApiException notFound(String code, Map<String, Object> params) {
        return new ApiException(404, code, "Purchasing resource not found",
                params == null ? Map.of() : params);
    }

    public static ApiException conflict(String code, Map<String, Object> params) {
        return new ApiException(409, code, "Purchasing resource conflict",
                params == null ? Map.of() : params);
    }

    public static ApiException forbidden(String code, Map<String, Object> params) {
        return new ApiException(403, code, "Purchasing access denied",
                params == null ? Map.of() : params);
    }

    public static String genCode(String prefix) {
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        return prefix + "-" + rand;
    }
}
