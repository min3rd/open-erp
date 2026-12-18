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

}
