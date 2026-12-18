package com.vn9melody.openerp.core.security;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import io.smallrye.jwt.auth.principal.JWTParser;
import jakarta.json.JsonString;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;

@ApplicationScoped
public class AccessTokenVerifier {

    @Inject
    JWTParser jwtParser;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String expectedIssuer;

    public record VerifiedAccessToken(UUID userId, String jti, String sessionId, String role,
                                      UUID tenantId, String platformRole, String scope,
                                      Set<String> permissions) {
        public boolean isPlatformToken() {
            return (platformRole != null && !platformRole.isBlank())
                || "PLATFORM".equalsIgnoreCase(scope);
        }
    }

    public VerifiedAccessToken verifyBearer(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Unauthorized access: valid token required");
        }

        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Unauthorized access: valid token required");
        }

        try {
            JsonWebToken jwt = jwtParser.parse(token);

            String type = jwt.getClaim("type");
            if (type != null && !type.isBlank()) {
                throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Invalid or expired access token");
            }

            if (expectedIssuer != null && !expectedIssuer.isBlank()
                    && !expectedIssuer.equals(jwt.getIssuer())) {
                throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Invalid or expired access token");
            }

            long expiration = jwt.getExpirationTime();
            if (expiration > 0 && expiration <= Instant.now().getEpochSecond()) {
                throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Invalid or expired access token");
            }

            UUID userId = UUID.fromString(jwt.getSubject());
            return new VerifiedAccessToken(userId, jwt.getTokenID(), jwt.getClaim("session_id"),
                jwt.getClaim("role"), parseUuid(jwt.getClaim("tenant_id")),
                jwt.getClaim("platform_role"), jwt.getClaim("scope"),
                stringSet(jwt.getClaim("permissions")));
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Invalid or expired access token");
        }
    }

    /** Verified claims of a {@code type=PUBLIC_SURFACE} token (Sprint 22 / DES-ARCH §3.1). */
    public record VerifiedPublicSurfaceToken(UUID tenantId, String moduleKey, String scopeRef, String jti) {
    }

    /**
     * Returns the verified PUBLIC_SURFACE token when the bearer header carries
     * {@code type=PUBLIC_SURFACE}; returns empty for other token types so the
     * caller can fall back to normal tenant bearer verification. A PUBLIC_SURFACE
     * token with a bad signature, issuer, expiry or missing claims fails with
     * {@code 401 UNAUTHORIZED}.
     */
    public java.util.Optional<VerifiedPublicSurfaceToken> tryVerifyPublicSurface(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return java.util.Optional.empty();
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            return java.util.Optional.empty();
        }
        JsonWebToken jwt;
        try {
            jwt = jwtParser.parse(token);
        } catch (Exception e) {
            // Let verifyBearer produce the canonical 401.
            return java.util.Optional.empty();
        }
        String type = jwt.getClaim("type");
        if (!JwtTokenService.TYPE_PUBLIC_SURFACE.equals(type)) {
            return java.util.Optional.empty();
        }
        if (expectedIssuer != null && !expectedIssuer.isBlank() && !expectedIssuer.equals(jwt.getIssuer())) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Invalid or expired access token");
        }
        long expiration = jwt.getExpirationTime();
        if (expiration > 0 && expiration <= Instant.now().getEpochSecond()) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Invalid or expired access token");
        }
        UUID tenantId = parseUuid(jwt.getClaim("tenant_id"));
        String moduleKey = jwt.getClaim("module_key");
        if (tenantId == null || moduleKey == null || moduleKey.isBlank()) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Invalid or expired access token");
        }
        String scopeRef = jwt.getClaim("scope_ref");
        return java.util.Optional.of(new VerifiedPublicSurfaceToken(
                tenantId, moduleKey.trim(), scopeRef, jwt.getTokenID()));
    }

    private UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Permissions claim as a set. The access token carries the resolved
     * functional permission codes; the in-process gate reuses them for plugin
     * authorization (BUG-317). Core enforcement still re-resolves from the DB.
     */
    private Set<String> stringSet(Object claim) {
        if (claim == null) {
            return Set.of();
        }
        if (claim instanceof JsonString jsonString) {
            String value = jsonString.getString();
            return value.isBlank() ? Set.of() : Set.of(value.trim());
        }
        if (claim instanceof Collection<?> values) {
            return values.stream()
                .map(value -> value instanceof JsonString jsonString
                    ? jsonString.getString() : String.valueOf(value))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        }
        String text = String.valueOf(claim);
        if (text.isBlank()) {
            return Set.of();
        }
        return java.util.Arrays.stream(text.split(","))
            .map(String::trim)
            .filter(value -> !value.isEmpty())
            .collect(Collectors.toUnmodifiableSet());
    }
}
