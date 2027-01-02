package com.vn9melody.openerp.plugins.accounting.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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

/** Shared validation, pagination, hashing and BigDecimal helpers for Accounting. */
public final class AccountingSupport {

    public static final int DEFAULT_PAGE_SIZE = 100;
    private static final Set<Integer> ALLOWED_SIZES = Set.of(20, 50, 100, 200);

    private AccountingSupport() {}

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
            throw new ApiException(400, AccountingErrorCode.INVALID_PAGE_SIZE,
                    "Page size must be one of 20, 50, 100 or 200",
                    Map.of(AccountingResponseKey.ALLOWED, List.of(20, 50, 100, 200)));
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
            params.put(AccountingResponseKey.ALLOWED, allowed);
            throw new ApiException(400, AccountingErrorCode.INVALID_FILTER_ENUM,
                    "Invalid filter enum value",
                    Map.of(AccountingResponseKey.FIELD, field, AccountingResponseKey.ALLOWED, allowed),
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

    public static String periodKeyOf(LocalDate date) {
        LocalDate d = date == null ? LocalDate.now() : date;
        return String.format(Locale.ROOT, "%04d-%02d", d.getYear(), d.getMonthValue());
    }

    public static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    public static BigDecimal money(BigDecimal v) {
        return nz(v).setScale(4, RoundingMode.HALF_UP);
    }

    public static BigDecimal fx(BigDecimal v) {
        return v == null ? BigDecimal.ONE.setScale(8, RoundingMode.HALF_UP) : v.setScale(8, RoundingMode.HALF_UP);
    }

    public static BigDecimal roundVnd(BigDecimal v) {
        return nz(v).setScale(0, RoundingMode.HALF_UP);
    }

    public static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public static String genCode(String prefix) {
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        return prefix + "-" + rand;
    }

    public static ApiException validation(String field, String code, Map<String, Object> params) {
        return new ApiException(400, AccountingErrorCode.VALIDATION_FAILED,
                "Accounting validation failed", params == null ? Map.of() : params,
                List.of(new ApiFieldError(field, code, params == null ? Map.of() : params)));
    }

    public static ApiException badRequest(String code, String message, Map<String, Object> params) {
        return new ApiException(400, code, message, params == null ? Map.of() : params);
    }

    public static ApiException notFound(String code, Map<String, Object> params) {
        return new ApiException(404, code, "Accounting resource not found",
                params == null ? Map.of() : params);
    }

    public static ApiException conflict(String code, Map<String, Object> params) {
        return new ApiException(409, code, "Accounting resource conflict",
                params == null ? Map.of() : params);
    }

    public static ApiException forbidden(String code, Map<String, Object> params) {
        return new ApiException(403, code, "Accounting access denied",
                params == null ? Map.of() : params);
    }
}
