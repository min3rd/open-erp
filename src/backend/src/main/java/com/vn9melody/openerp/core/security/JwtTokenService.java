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
    /** Short-lived anonymous module surface token (Sprint 22, DES-ARCH §3.2). */
    public static final String TYPE_PUBLIC_SURFACE = "PUBLIC_SURFACE";
    /** Default public surface token lifetime: 15 minutes. */
    public static final long PUBLIC_SURFACE_TTL_SECONDS = 900L;

    @Inject
    JWTParser jwtParser;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    /** ADR-S13-009 — access token TTL (default 15 minutes). */
    @ConfigProperty(name = "openerp.auth.access-token-ttl-seconds", defaultValue = "900")
    long accessTokenTtlSeconds;

    /** ADR-S13-009 — absolute session/refresh lifetime (default 7 days). */
    @ConfigProperty(name = "openerp.auth.refresh-absolute-ttl-seconds", defaultValue = "604800")
    long refreshAbsoluteTtlSeconds;

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtlSeconds > 0 ? accessTokenTtlSeconds : 900L;
    }

    public long getRefreshAbsoluteTtlSeconds() {
        return refreshAbsoluteTtlSeconds > 0 ? refreshAbsoluteTtlSeconds : 604800L;
    }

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
                .expiresIn(Duration.ofSeconds(getAccessTokenTtlSeconds()))
                .sign();
    }

    public String generateAccessToken(UUID userId, String email, UUID tenantId, UserRole role, String sessionId) {
        return generateAccessToken(userId, email, tenantId, role != null ? role.name() : "MEMBER", sessionId);
    }

    /** ADR-S13-009 D2 — refresh JWT with explicit rotation generation and absolute expiry. */
    public record IssuedRefreshToken(String jti, String token, int generation, java.time.Instant expiresAt) {}

    public IssuedRefreshToken issueRefreshToken(UUID userId, UUID tenantId, String role,
                                                String sessionId, java.time.Instant absoluteExpiresAt,
                                                int generation) {
        String jti = UUID.randomUUID().toString();
        String token = Jwt.issuer(issuer)
                .subject(userId.toString())
                .claim("jti", jti)
                .claim("type", TYPE_REFRESH)
                .claim("tenant_id", tenantId != null ? tenantId.toString() : null)
                .claim("role", role != null ? role : "MEMBER")
                .claim("session_id", sessionId)
                .claim("gen", generation)
                .expiresAt(absoluteExpiresAt)
                .sign();
        return new IssuedRefreshToken(jti, token, generation, absoluteExpiresAt);
    }

    /** Legacy helper kept for callers that only need the encoded refresh token. */
    public String generateRefreshToken(UUID userId, UUID tenantId, String role, String sessionId) {
        java.time.Instant absolute = java.time.Instant.now()
            .plusSeconds(getRefreshAbsoluteTtlSeconds());
        return issueRefreshToken(userId, tenantId, role, sessionId, absolute, 1).token();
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
     * Mints a short-lived PUBLIC_SURFACE token for anonymous module clients
     * (form fill / attendance kiosk). Claims: {@code type=PUBLIC_SURFACE},
     * {@code tenant_id}, {@code module_key}, {@code scope_ref}, {@code jti},
     * {@code sub=public-session:<jti>}, {@code iat}/{@code exp} (15 minutes).
     * The token carries no role or permission; it must only be accepted on
     * {@code @PublicModuleEndpoint} resources of the matching module.
     */
    public String generatePublicSurfaceToken(UUID tenantId, String moduleKey, String scopeRef, long minutes) {
        if (tenantId == null || moduleKey == null || moduleKey.isBlank()) {
            throw new IllegalArgumentException("tenant and module key are required for a public surface token");
        }
        long effectiveMinutes = minutes > 0 ? minutes : PUBLIC_SURFACE_TTL_SECONDS / 60;
        String jti = UUID.randomUUID().toString();
        return Jwt.issuer(issuer)
                .subject("public-session:" + jti)
                .claim("jti", jti)
                .claim("type", TYPE_PUBLIC_SURFACE)
                .claim("tenant_id", tenantId.toString())
                .claim("module_key", moduleKey)
                .claim("scope_ref", scopeRef != null ? scopeRef : "")
                .expiresIn(Duration.ofMinutes(effectiveMinutes))
                .sign();
    }

    public JsonWebToken parseToken(String token) throws ParseException {
        return jwtParser.parse(token);
    }

    /** Unverified claim read — used only to locate expired sessions for cleanup. */
    public JsonWebToken parseTokenWithoutVerification(String token) throws ParseException {
        return jwtParser.parseOnly(token);
    }

}
