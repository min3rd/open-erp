package com.vn9melody.openerp.plugins.doctpl.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Shared JSON helpers; object payloads never leak untyped maps through services. */
public final class Json {

    public static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private Json() {}

    public static JsonNode parse(String value) {
        if (value == null || value.isBlank()) {
            return MAPPER.nullNode();
        }
        try {
            return MAPPER.readTree(value);
        } catch (JsonProcessingException e) {
            throw new ApiException(500, DocumentTemplateErrorCode.RENDER_FAILED,
                    "Stored JSON payload is invalid");
        }
    }

    public static JsonNode parseOrObject(String value) {
        JsonNode node = parse(value);
        return node.isNull() ? MAPPER.createObjectNode() : node;
    }

    public static JsonNode parseOrArray(String value) {
        JsonNode node = parse(value);
        return node.isNull() ? MAPPER.createArrayNode() : node;
    }

    public static String write(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new ApiException(400, DocumentTemplateErrorCode.INVALID_REQUEST,
                    "Cannot serialize request payload");
        }
    }

    public static String writeOrNull(JsonNode value) {
        return value == null || value.isNull() ? null : value.toString();
    }

    public static List<String> stringList(JsonNode array) {
        List<String> values = new ArrayList<>();
        if (array != null && array.isArray()) {
            array.forEach(item -> {
                if (item.isTextual() && !item.asText().isBlank()) {
                    values.add(item.asText());
                }
            });
        }
        return values;
    }

    public static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public static String sha256(byte[] value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    /** Deterministic JSON (sorted object keys) used for schema/plan hashes. */
    public static String canonical(Object value) {
        return canonicalNode(MAPPER.valueToTree(value));
    }

    public static String canonicalNode(JsonNode node) {
        StringBuilder builder = new StringBuilder();
        appendCanonical(builder, node);
        return builder.toString();
    }

    private static void appendCanonical(StringBuilder builder, JsonNode node) {
        if (node == null || node.isNull()) {
            builder.append("null");
        } else if (node.isObject()) {
            Map<String, JsonNode> sorted = new TreeMap<>();
            node.fields().forEachRemaining(entry -> sorted.put(entry.getKey(), entry.getValue()));
            builder.append('{');
            boolean first = true;
            for (Map.Entry<String, JsonNode> entry : sorted.entrySet()) {
                if (!first) builder.append(',');
                first = false;
                builder.append(MAPPER.getNodeFactory().textNode(entry.getKey()).toString());
                builder.append(':');
                appendCanonical(builder, entry.getValue());
            }
            builder.append('}');
        } else if (node.isArray()) {
            builder.append('[');
            for (int i = 0; i < node.size(); i++) {
                if (i > 0) builder.append(',');
                appendCanonical(builder, node.get(i));
            }
            builder.append(']');
        } else {
            builder.append(node.toString());
        }
    }
}
