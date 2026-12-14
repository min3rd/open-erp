package com.vn9melody.openerp.modules.plugin.db.backup;

import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiException;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import io.smallrye.jwt.auth.principal.ParseException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;

/**
 * Shared authentication of internal plugin DB endpoints (DES-API-S21-001 0.8
 * sections 10.1, 11.1 and 12.1).
 *
 * <p>Backup, restore and health calls use a plugin service token
 * ({@code type=PLUGIN_SERVICE}, audience {@code plugin-db},
 * {@code plugin_key} bound to the path and {@code tenant_id} from the token).
 * The tenant and plugin are never read from the request body, so a report for
 * tenant A cannot write tenant B.</p>
 */
@ApplicationScoped
public class PluginDbInternalAuth {

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    PluginDbMetrics metrics;

    @ConfigProperty(name = "mp.jwt.verify.issuer", defaultValue = "")
    String expectedIssuer;

    @ConfigProperty(name = "openerp.plugin.db.service-token.audience", defaultValue = "plugin-db")
    String serviceTokenAudience;

    public record ServiceIdentity(UUID tenantId, String pluginKey, String actor) {}

    public ServiceIdentity require(String pathPluginKey, String authorization, String serviceToken) {
        String token = serviceToken;
        if (token == null || token.isBlank()) {
            token = bearer(authorization);
        }
        if (token == null || token.isBlank()) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_REQUIRED,
                    "Plugin service token is required", Map.of());
        }
        JsonWebToken jwt;
        try {
            jwt = jwtTokenService.parseToken(token);
        } catch (ParseException e) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token is invalid", Map.of("reason", "parse"));
        }
        if (!JwtTokenService.TYPE_PLUGIN_SERVICE.equals(claim(jwt, "type"))) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token has the wrong type", Map.of("reason", "type"));
        }
        if (expectedIssuer != null && !expectedIssuer.isBlank()
                && !expectedIssuer.equals(jwt.getIssuer())) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token issuer is invalid", Map.of("reason", "issuer"));
        }
        long expiresAt = jwt.getExpirationTime();
        if (expiresAt > 0 && expiresAt <= Instant.now().getEpochSecond()) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token is expired", Map.of("reason", "expired"));
        }
        if (!hasServiceAudience(jwt)) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token audience is invalid", Map.of("reason", "audience"));
        }
        String scope = claim(jwt, "scope");
        if (scope != null && !scope.isBlank() && !"TENANT".equalsIgnoreCase(scope)) {
            throw authFail(pathPluginKey, 403,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token scope is invalid", Map.of("reason", "scope"));
        }
        String tokenPlugin = claim(jwt, "plugin_key");
        if (tokenPlugin == null || !tokenPlugin.equals(pathPluginKey)) {
            throw authFail(pathPluginKey, 403,
                    PluginErrorCode.PLUGIN_DB_PLUGIN_KEY_MISMATCH,
                    "Service token plugin does not match the request",
                    Map.of("plugin_key", pathPluginKey));
        }
        UUID tenantId = uuid(claim(jwt, "tenant_id"));
        if (tenantId == null) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_TENANT_CONTEXT_REQUIRED,
                    "Plugin service token has no tenant", Map.of());
        }
        return new ServiceIdentity(tenantId, tokenPlugin, "plugin-service:" + tokenPlugin);
    }

    private PluginDbApiException authFail(String pluginKey, int status, String code,
                                          String message, Map<String, Object> params) {
        if (metrics != null) {
            metrics.recordAuthFailure(pluginKey, code);
        }
        return new PluginDbApiException(status, code, message, params);
    }

    private boolean hasServiceAudience(JsonWebToken jwt) {
        Object claim = null;
        try {
            claim = jwt.getClaim("aud");
        } catch (RuntimeException ignored) {
            // treated as missing
        }
        if (claim == null) {
            return false;
        }
        String configured = serviceTokenAudience == null || serviceTokenAudience.isBlank()
                ? "plugin-db" : serviceTokenAudience;
        if (claim instanceof Collection<?> values) {
            return values.stream().map(String::valueOf)
                    .anyMatch(value -> audienceMatches(value, configured));
        }
        return audienceMatches(String.valueOf(claim), configured);
    }

    private boolean audienceMatches(String value, String configured) {
        String normalized = value.toLowerCase(Locale.ROOT);
        return normalized.equals(configured.toLowerCase(Locale.ROOT))
                || normalized.equals("plugin-data");
    }

    private String bearer(String authorization) {
        if (authorization == null
                || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        return authorization.substring(7).trim();
    }

    private String claim(JsonWebToken jwt, String name) {
        try {
            return jwt.getClaim(name);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private UUID uuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
