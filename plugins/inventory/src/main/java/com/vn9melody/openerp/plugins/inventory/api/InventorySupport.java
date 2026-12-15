package com.vn9melody.openerp.plugins.inventory.api;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Validation, pagination and standard error factories for the inventory plugin. */
public final class InventorySupport {
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 200;

    private InventorySupport() {}

    public static int page(int page) {
        return Math.max(page, 0);
    }

    public static int size(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    public static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw validation(field, InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return value.trim();
    }

    public static UUID requireUuid(UUID value, String field) {
        if (value == null) {
            throw validation(field, InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return value;
    }

    public static BigDecimal requirePositive(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0) {
            throw validation(field, InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return value;
    }

    public static Instant parseInstant(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw validation(field, InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
    }

    public static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String field, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw validation(field, InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
    }

    public static String hash(Object... parts) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Object part : parts) {
                digest.update(String.valueOf(part).getBytes(StandardCharsets.UTF_8));
                digest.update((byte) '|');
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static ApiException validation(String field, String code, Map<String, Object> params) {
        return new ApiException(400, "INV_VALIDATION_REQUIRED", "Inventory request validation failed",
            params, List.of(new ApiFieldError(field, code, params)));
    }

    public static ApiException notFound(String code, Map<String, Object> params) {
        return new ApiException(404, code, "Inventory resource not found", params);
    }

    public static ApiException conflict(String code, Map<String, Object> params) {
        return new ApiException(409, code, "Inventory resource conflict", params);
    }

    public static ApiException forbidden(String code, Map<String, Object> params) {
        return new ApiException(403, code, "Inventory access denied", params);
    }

    public static ApiException unprocessable(String code, Map<String, Object> params) {
        return new ApiException(422, code, "Inventory business rule rejected the operation", params);
    }

    public static ApiException sod(UUID actorId, UUID makerId, UUID checkerId, String action) {
        Map<String, Object> params = Map.of(
            InventoryResponseKey.ACTOR_ID.getKey(), actorId == null ? "" : actorId.toString(),
            InventoryResponseKey.MAKER_ID.getKey(), makerId == null ? "" : makerId.toString(),
            InventoryResponseKey.CHECKER_USER_ID.getKey(), checkerId == null ? "" : checkerId.toString(),
            InventoryResponseKey.ACTION.getKey(), action);
        return new ApiException(403, InventoryErrorCode.SOD_VIOLATION, "Maker and checker must differ", params);
    }

    public static ApiException periodClosed(Instant closedUntil, Instant postingAt) {
        Map<String, Object> params = Map.of(
            InventoryResponseKey.CLOSED_UNTIL.getKey(), closedUntil == null ? "" : closedUntil.toString(),
            InventoryResponseKey.POSTING_AT.getKey(), postingAt == null ? "" : postingAt.toString());
        return new ApiException(422, InventoryErrorCode.ERR_PERIOD_CLOSED, "Posting period is closed", params);
    }
}
