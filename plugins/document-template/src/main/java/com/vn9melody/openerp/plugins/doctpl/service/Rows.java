package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

/** Null-safe accessors for gateway rows (jsonb values arrive as JSON strings). */
public final class Rows {

    private Rows() {}

    public static String str(Map<String, Object> row, String key) {
        Object value = row == null ? null : row.get(key);
        return value == null ? null : String.valueOf(value);
    }

    public static UUID uuid(Map<String, Object> row, String key) {
        String value = str(row, key);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static int integer(Map<String, Object> row, String key, int fallback) {
        Object value = row == null ? null : row.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? fallback : Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static long longValue(Map<String, Object> row, String key, long fallback) {
        Object value = row == null ? null : row.get(key);
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? fallback : Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static boolean bool(Map<String, Object> row, String key, boolean fallback) {
        Object value = row == null ? null : row.get(key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        return value == null ? fallback : Boolean.parseBoolean(String.valueOf(value));
    }

    public static JsonNode json(Map<String, Object> row, String key) {
        Object value = row == null ? null : row.get(key);
        if (value == null) {
            return Json.MAPPER.nullNode();
        }
        if (value instanceof JsonNode node) {
            return node;
        }
        return Json.parse(String.valueOf(value));
    }

    public static OffsetDateTime time(Map<String, Object> row, String key) {
        Object value = row == null ? null : row.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof OffsetDateTime time) {
            return time;
        }
        if (value instanceof java.time.Instant instant) {
            return instant.atOffset(ZoneOffset.UTC);
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toInstant().atOffset(ZoneOffset.UTC);
        }
        try {
            return OffsetDateTime.parse(String.valueOf(value));
        } catch (Exception e) {
            try {
                return Instant.parse(String.valueOf(value)).atOffset(ZoneOffset.UTC);
            } catch (Exception ignored) {
                return null;
            }
        }
    }
}
