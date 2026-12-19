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

    /** Field error whose top-level code equals the field code (DES-API §6 business 400s). */
    public static ApiException fieldError(int status, String code, String message, String field,
                                          Map<String, Object> params) {
        return new ApiException(status, code, message, params,
            List.of(new ApiFieldError(field, code, params)));
    }

    /** Field error with distinct top-level/field codes (e.g. field code INV_UOM_CONVERSION_MISSING). */
    public static ApiException fieldError(int status, String code, String message, String field,
                                          String fieldCode, Map<String, Object> params) {
        return new ApiException(status, code, message, params,
            List.of(new ApiFieldError(field, fieldCode, params)));
    }

    public static ApiException badRequest(String message, String field, String fieldCode,
                                          Map<String, Object> params) {
        return new ApiException(400, fieldCode, message, params,
            List.of(new ApiFieldError(field, fieldCode, params)));
    }

    public static ApiException dateRangeInvalid(String field) {
        return fieldError(400, InventoryErrorCode.INV_DATE_RANGE_INVALID,
            "The date range is missing or invalid", field, Map.of());
    }

    public static UUID parseUuid(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException e) {
            throw validation(field, InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
    }

    public static UUID requireUuidText(String raw, String field) {
        UUID value = parseUuid(raw, field);
        if (value == null) {
            throw validation(field, InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return value;
    }

    /** Parse a JSON array of UUID strings (serial_ids / bin_ids / category_ids). */
    public static java.util.List<UUID> uuidList(com.fasterxml.jackson.databind.JsonNode node) {
        if (node == null || !node.isArray()) {
            return java.util.List.of();
        }
        java.util.List<UUID> out = new java.util.ArrayList<>();
        for (com.fasterxml.jackson.databind.JsonNode item : node) {
            if (item != null && item.isTextual()) {
                try {
                    out.add(UUID.fromString(item.asText()));
                } catch (IllegalArgumentException ignored) {
                    // malformed elements are skipped; callers treat them as missing
                }
            }
        }
        return out;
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
