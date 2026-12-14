package com.vn9melody.openerp.plugins.employee.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugins.employee.api.CrossPluginWriteCodes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Verifies the dispatch-only JWT minted by the Core cross-plugin dispatcher
 * (HANDOFF-S21-026 M-10, DES-ARCH 0.10 §16.4.1 / DES-API 1.3 §3.3).
 *
 * <p>Unlike the previous parser this verifies the RS256 signature with the
 * Core public key before trusting any claim, and rejects {@code alg=none}.
 * Missing key configuration fails closed. Signature/format/expiry problems are
 * 401 {@code CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED}; a validly signed token
 * with the wrong audience, dispatch scope, tenant, plugin or event id is 403
 * {@code CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN}.</p>
 */
public final class PluginServiceToken {

    public static final String TYPE_PLUGIN_SERVICE = "PLUGIN_SERVICE";
    public static final String AUD_PLUGIN_DISPATCH = "plugin-dispatch";
    public static final String AUD_PLUGIN_DATA = "plugin-data";
    public static final String DISPATCH_SCOPE_CROSS_PLUGIN_WRITE = "CROSS_PLUGIN_WRITE";
    public static final String DISPATCH_SUBJECT = "core:cross-plugin-dispatcher";
    private static final String ALG_RS256 = "RS256";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private PluginServiceToken() {
    }

    public record Claims(UUID tenantId, String pluginKey, UUID eventId, Set<String> audiences,
                         String dispatchScope, String subject) {
    }

    /** Loads the Core public key from a filesystem path or {@code classpath:} URI. */
    public static String loadPublicKey(String location) {
        if (location == null || location.isBlank()) {
            throw unauthorized("Dispatch verification key is not configured");
        }
        try {
            String text;
            if (location.startsWith("classpath:")) {
                String resource = location.substring("classpath:".length());
                try (var stream = Thread.currentThread().getContextClassLoader()
                        .getResourceAsStream(resource)) {
                    if (stream == null) {
                        throw unauthorized("Dispatch verification key is not available");
                    }
                    text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                }
            } else {
                text = Files.readString(Path.of(location), StandardCharsets.UTF_8);
            }
            if (!text.contains("BEGIN PUBLIC KEY")) {
                throw unauthorized("Dispatch verification key is invalid");
            }
            return text;
        } catch (IOException | RuntimeException e) {
            if (e instanceof ApiException api) {
                throw api;
            }
            throw unauthorized("Dispatch verification key is unavailable");
        }
    }

    /**
     * Verifies the token signature and the minimum token shape. Claim binding
     * to the actual request is done by {@link #requireDispatch}.
     */
    public static Claims verify(String token, String publicKeyPem) {
        return verifyInternal(token, publicKeyPem, true);
    }

    /**
     * Verifies a Core-signed {@code PLUGIN_SERVICE} JWT for the S-30 legacy
     * proxy endpoint (does not require an {@code event_id} claim because
     * {@code generatePluginServiceToken} omits it).
     */
    public static Claims verifyServiceToken(String token, String publicKeyPem) {
        return verifyInternal(token, publicKeyPem, false);
    }

    private static Claims verifyInternal(String token, String publicKeyPem, boolean requireEventId) {
        if (token == null || token.isBlank()) {
            throw unauthorized("Missing plugin dispatch token");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank()
                || parts[2].isBlank()) {
            throw unauthorized("Malformed plugin dispatch token");
        }
        JsonNode header = decode(parts[0]);
        JsonNode payload = decode(parts[1]);
        if (!ALG_RS256.equals(header.path("alg").asText())) {
            throw unauthorized("Plugin dispatch token must use RS256");
        }
        verifySignature(parts, publicKeyPem);
        if (!TYPE_PLUGIN_SERVICE.equals(payload.path("type").asText())) {
            throw unauthorized("Plugin dispatch token has the wrong type");
        }
        long expiresAt = payload.path("exp").asLong(0);
        if (expiresAt <= 0 || Instant.ofEpochSecond(expiresAt).isBefore(Instant.now())) {
            throw unauthorized("Plugin dispatch token is expired");
        }
        UUID tenantId = uuidClaim(payload, "tenant_id");
        UUID eventId = requireEventId
                ? uuidClaim(payload, "event_id")
                : optionalUuidClaim(payload, "event_id");
        String pluginKey = payload.path("plugin_key").asText("");
        if (pluginKey.isBlank()) {
            throw unauthorized("Plugin dispatch token has no plugin claim");
        }
        return new Claims(tenantId, pluginKey, eventId,
                audiences(payload.path("aud")),
                payload.path("dispatch_scope").asText(""),
                payload.path("sub").asText(""));
    }

    public static void requireLegacyProxy(Claims claims, UUID tenantId, String pluginKey) {
        if (!claims.audiences().contains(AUD_PLUGIN_DATA)
                && !claims.audiences().contains(AUD_PLUGIN_DISPATCH)) {
            throw forbidden("Plugin service token audience is invalid");
        }
        if (tenantId == null || !tenantId.equals(claims.tenantId())) {
            throw forbidden("Plugin service token tenant does not match");
        }
        if (!pluginKey.equals(claims.pluginKey())) {
            throw forbidden("Plugin service token plugin does not match");
        }
    }

    /** Binds a verified token to the tenant/plugin/event of the request. */
    public static void requireDispatch(Claims claims, UUID tenantId, String pluginKey,
                                       UUID eventId) {
        if (!claims.audiences().contains(AUD_PLUGIN_DISPATCH)) {
            throw forbidden("Plugin dispatch token audience is invalid");
        }
        if (!DISPATCH_SCOPE_CROSS_PLUGIN_WRITE.equals(claims.dispatchScope())
                || !DISPATCH_SUBJECT.equals(claims.subject())) {
            throw forbidden("Plugin dispatch token scope is invalid");
        }
        if (tenantId == null || !tenantId.equals(claims.tenantId())) {
            throw forbidden("Plugin dispatch token tenant does not match");
        }
        if (!pluginKey.equals(claims.pluginKey())) {
            throw forbidden("Plugin dispatch token plugin does not match");
        }
        if (eventId == null || !eventId.equals(claims.eventId())) {
            throw forbidden("Plugin dispatch token event does not match");
        }
    }

    private static void verifySignature(String[] parts, String publicKeyPem) {
        if (publicKeyPem == null || publicKeyPem.isBlank()) {
            throw unauthorized("Dispatch verification key is not configured");
        }
        try {
            byte[] der = Base64.getDecoder().decode(
                    publicKeyPem.replaceAll("-----[^-]+-----", "").replaceAll("\\s", ""));
            PublicKey key = KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(der));
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(key);
            verifier.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            if (!verifier.verify(Base64.getUrlDecoder().decode(parts[2]))) {
                throw unauthorized("Plugin dispatch token signature is invalid");
            }
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException | java.security.GeneralSecurityException e) {
            throw unauthorized("Plugin dispatch token signature is invalid");
        }
    }

    private static JsonNode decode(String part) {
        try {
            return MAPPER.readTree(Base64.getUrlDecoder().decode(part));
        } catch (Exception e) {
            throw unauthorized("Malformed plugin dispatch token");
        }
    }

    private static UUID optionalUuidClaim(JsonNode payload, String field) {
        String raw = payload.path(field).asText("");
        if (raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (RuntimeException e) {
            throw unauthorized("Plugin dispatch token has no valid " + field + " claim");
        }
    }

    private static UUID uuidClaim(JsonNode payload, String field) {
        try {
            return UUID.fromString(payload.path(field).asText());
        } catch (RuntimeException e) {
            throw unauthorized("Plugin dispatch token has no valid " + field + " claim");
        }
    }

    private static Set<String> audiences(JsonNode node) {
        Set<String> values = new LinkedHashSet<>();
        if (node.isArray()) {
            node.forEach(value -> {
                if (value.isTextual() && !value.asText().isBlank()) {
                    values.add(value.asText());
                }
            });
        } else if (node.isTextual() && !node.asText().isBlank()) {
            for (String value : node.asText().split(",")) {
                if (!value.isBlank()) {
                    values.add(value.trim());
                }
            }
        }
        return Set.copyOf(values);
    }

    private static ApiException unauthorized(String message) {
        return new ApiException(401, CrossPluginWriteCodes.TARGET_UNAUTHORIZED, message, Map.of(),
                List.of(new ApiFieldError("X-Plugin-Service-Token",
                        CrossPluginWriteCodes.TARGET_UNAUTHORIZED, Map.of())));
    }

    private static ApiException forbidden(String message) {
        return new ApiException(403, CrossPluginWriteCodes.TARGET_DISPATCH_FORBIDDEN, message,
                Map.of(), List.of(new ApiFieldError("X-Plugin-Service-Token",
                        CrossPluginWriteCodes.TARGET_DISPATCH_FORBIDDEN, Map.of())));
    }
}
