package com.vn9melody.openerp.core.security;

import com.vn9melody.openerp.core.enums.UserRole;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;

@ApplicationScoped
public class JwtTokenService {

    public static final String TYPE_PRE_AUTH = "PRE_AUTH";
    public static final String TYPE_REFRESH = "REFRESH";
    public static final String TYPE_PLUGIN_RUNTIME = "PLUGIN_RUNTIME";
    public static final String TYPE_PLUGIN_SERVICE = "PLUGIN_SERVICE";

    /** Audience of the data-plane token minted for plugin data access. */
    public static final String AUD_PLUGIN_DATA = "plugin-data";
    /** Audience of the dispatch-only token minted by the Core dispatcher. */
    public static final String AUD_PLUGIN_DISPATCH = "plugin-dispatch";
    public static final String DISPATCH_SCOPE_CROSS_PLUGIN_WRITE = "CROSS_PLUGIN_WRITE";
    public static final String DISPATCH_SUBJECT = "core:cross-plugin-dispatcher";
    /** Hard bounds from DES-ARCH 0.12 §13.3 / §16.4.1 / DES-API 1.4 §3.3 (S-33). */
    public static final long DISPATCH_TOKEN_MIN_TTL_SECONDS = 30L;
    public static final long DISPATCH_TOKEN_MAX_TTL_SECONDS = 60L;

    @Inject
    JWTParser jwtParser;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    public String generateAccessToken(UUID userId, String email, UUID tenantId, String role, String sessionId) {
        return generateAccessToken(userId, email, tenantId, role, sessionId, null);
    }

    /**
     * Tenant access token carrying the resolved functional permission codes so the
     * frontend guard can render navigation without an extra round-trip (TASK-267
     * Wave 3). The backend never trusts this claim for enforcement: the
     * {@code PermissionEnforcementFilter} always re-resolves the
     * {@link com.vn9melody.openerp.core.context.UserSecurityContext} from the database.
     */
    public String generateAccessToken(UUID userId, String email, UUID tenantId, String role, String sessionId,
                                      Set<String> permissions) {
        return Jwt.issuer(issuer)
                .upn(email)
                .subject(userId.toString())
                .claim("jti", UUID.randomUUID().toString())
                .claim("email", email)
                .claim("tenant_id", tenantId != null ? tenantId.toString() : null)
                .claim("role", role != null ? role : "MEMBER")
                .claim("session_id", sessionId)
                .claim("permissions", permissions != null ? permissions : Set.of())
                .groups(role != null ? Set.of(role) : Set.of("MEMBER"))
                .expiresIn(Duration.ofMinutes(15))
                .sign();
    }

    public String generateAccessToken(UUID userId, String email, UUID tenantId, UserRole role, String sessionId) {
        return generateAccessToken(userId, email, tenantId, role != null ? role.name() : "MEMBER", sessionId);
    }

    public String generateRefreshToken(UUID userId, UUID tenantId, String role, String sessionId) {
        return Jwt.issuer(issuer)
                .subject(userId.toString())
                .claim("jti", UUID.randomUUID().toString())
                .claim("type", TYPE_REFRESH)
                .claim("tenant_id", tenantId != null ? tenantId.toString() : null)
                .claim("role", role != null ? role : "MEMBER")
                .claim("session_id", sessionId)
                .expiresIn(Duration.ofDays(7))
                .sign();
    }

    public String generatePreAuthToken(UUID userId, String purpose, String jti) {
        return Jwt.issuer(issuer)
                .subject(userId.toString())
                .claim("jti", jti)
                .claim("type", TYPE_PRE_AUTH)
                .claim("purpose", purpose)
                .expiresIn(Duration.ofMinutes(5))
                .sign();
    }

    /**
     * Short-lived token for plugin runtime asset loading (TASK-343): scoped to
     * one (tenant, plugin) pair and unusable for core APIs because of its type.
     */
    public String generatePluginRuntimeToken(UUID userId, UUID tenantId, String pluginKey, long minutes) {
        return generatePluginRuntimeToken(userId, tenantId, pluginKey, minutes, java.util.Set.of(), java.util.Set.of());
    }

    public String generatePluginRuntimeToken(UUID userId, UUID tenantId, String pluginKey, long minutes,
                                             java.util.Set<String> permissions, java.util.Set<String> roles) {
        return Jwt.issuer(issuer)
                .subject(userId != null ? userId.toString() : "")
                .claim("jti", UUID.randomUUID().toString())
                .claim("type", TYPE_PLUGIN_RUNTIME)
                .claim("tenant_id", tenantId != null ? tenantId.toString() : null)
                .claim("plugin_key", pluginKey)
                .claim("permissions", permissions == null ? java.util.List.of() : java.util.List.copyOf(permissions))
                .claim("roles", roles == null ? java.util.List.of() : java.util.List.copyOf(roles))
                .expiresIn(Duration.ofMinutes(minutes))
                .sign();
    }

    /**
     * Kiosk terminal token: anonymous, empty permissions, and bound to one
     * device code so the runtime gateway can reject any other kiosk path.
     */
    public String generatePluginKioskToken(UUID tenantId, String pluginKey, String deviceCode, long minutes) {
        return Jwt.issuer(issuer)
                .subject("")
                .claim("jti", UUID.randomUUID().toString())
                .claim("type", TYPE_PLUGIN_RUNTIME)
                .claim("tenant_id", tenantId != null ? tenantId.toString() : null)
                .claim("plugin_key", pluginKey)
                .claim("permissions", java.util.List.of())
                .claim("roles", java.util.List.of())
                .claim("kiosk_device", deviceCode)
                .expiresIn(Duration.ofMinutes(minutes))
                .sign();
    }

    /**
     * Validates the configured dispatch token TTL in seconds (S-33: min 30 / max 60,
     * fail-closed — never clamped silently).
     */
    public static long validateDispatchTokenTtlSeconds(long ttlSeconds) {
        if (ttlSeconds < DISPATCH_TOKEN_MIN_TTL_SECONDS
                || ttlSeconds > DISPATCH_TOKEN_MAX_TTL_SECONDS) {
            throw new IllegalStateException("openerp.cross-plugin-write.dispatch-token-ttl-seconds"
                    + " must be between " + DISPATCH_TOKEN_MIN_TTL_SECONDS + " and "
                    + DISPATCH_TOKEN_MAX_TTL_SECONDS + " seconds (was " + ttlSeconds + ")");
        }
        return ttlSeconds;
    }

    /**
     * Dispatch-only identity minted by the Core cross-plugin dispatcher for one
     * event (HANDOFF-S21-026 M-10 / CONF 1.3 S-33). It is deliberately different
     * from the data-plane token: {@code aud=plugin-dispatch}, a dispatch scope,
     * a fixed Core subject and the request event id. The TTL is strictly
     * bounded between 30 and 60 seconds (fail-closed).
     */
    public String generatePluginDispatchToken(UUID tenantId, String targetPlugin, UUID eventId,
                                              Duration ttl) {
        if (tenantId == null || targetPlugin == null || targetPlugin.isBlank() || eventId == null) {
            throw new IllegalArgumentException("tenant, target plugin and event id are required");
        }
        Duration effective = ttl == null ? Duration.ofSeconds(DISPATCH_TOKEN_MIN_TTL_SECONDS) : ttl;
        if (effective.isNegative()
                || effective.getSeconds() < DISPATCH_TOKEN_MIN_TTL_SECONDS
                || effective.getSeconds() > DISPATCH_TOKEN_MAX_TTL_SECONDS
                || (effective.getSeconds() == DISPATCH_TOKEN_MAX_TTL_SECONDS
                        && effective.getNano() > 0)) {
            throw new IllegalArgumentException("Plugin dispatch token TTL must be between "
                    + DISPATCH_TOKEN_MIN_TTL_SECONDS + " and "
                    + DISPATCH_TOKEN_MAX_TTL_SECONDS + " seconds");
        }
        return Jwt.issuer(issuer)
                .subject(DISPATCH_SUBJECT)
                .claim("jti", UUID.randomUUID().toString())
                .claim("type", TYPE_PLUGIN_SERVICE)
                .claim("tenant_id", tenantId.toString())
                .claim("plugin_key", targetPlugin)
                .claim("scope", "TENANT")
                .claim("aud", AUD_PLUGIN_DISPATCH)
                .claim("dispatch_scope", DISPATCH_SCOPE_CROSS_PLUGIN_WRITE)
                .claim("event_id", eventId.toString())
                .expiresIn(effective)
                .sign();
    }

    public JsonWebToken parseToken(String token) throws ParseException {
        return jwtParser.parse(token);
    }

    /**
     * Short-lived identity for the plugin data gateway (SOL-S05-002 D5/D11).
     * It is not a user token: subject is the plugin, and the only authority is
     * the tenant/scope pair bound to the plugin deployment.
     */
    public String generatePluginServiceToken(UUID tenantId, String pluginKey, String scope, Duration ttl) {
        return Jwt.issuer(issuer)
                .subject("plugin:" + pluginKey)
                .claim("jti", UUID.randomUUID().toString())
                .claim("type", TYPE_PLUGIN_SERVICE)
                .claim("tenant_id", tenantId != null ? tenantId.toString() : null)
                .claim("plugin_key", pluginKey)
                .claim("scope", scope != null ? scope : "TENANT")
                .claim("aud", AUD_PLUGIN_DATA)
                .expiresIn(ttl != null ? ttl : Duration.ofHours(24))
                .sign();
    }
}
