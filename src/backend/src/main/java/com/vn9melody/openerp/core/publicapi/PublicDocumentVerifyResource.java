package com.vn9melody.openerp.core.publicapi;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.ModuleKey;
import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.PublicSurfaceRateLimiter;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.plugin.sdk.port.DocumentVerifyPort;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import io.vertx.ext.web.RoutingContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Public rate-limited QR verification edge (Sprint 22 / DES-ARCH-S22-001
 * §3.2): resolves the tenant from the signed {@code dtv1} capability token,
 * checks {@code tenant_modules} ACTIVE for {@code document-template} and calls
 * the in-process {@link DocumentVerifyPort} inside a tenant GUC transaction.
 * HMAC, revocation and stale checks stay in the module.
 */
@Path("/api/v1/public/document-verify")
public class PublicDocumentVerifyResource {

    private static final Logger LOG = Logger.getLogger(PublicDocumentVerifyResource.class);

    @Inject
    PublicSurfaceRateLimiter rateLimiter;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    jakarta.enterprise.inject.Instance<DocumentVerifyPort> verifyPort;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantContext tenantContext;

    @GET
    @Path("/{token}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response verify(@PathParam("token") String token, @Context RoutingContext routingContext) {
        rateLimiter.check(clientIp(routingContext));
        UUID tenantId = tenantFromToken(token);
        if (verifyPort == null || verifyPort.isUnsatisfied()) {
            throw new ApiException(503, ErrorCode.DOCTPL_VERIFY_UNAVAILABLE,
                    "Document verification is temporarily unavailable");
        }
        try {
            DocumentVerifyPort.DocumentVerifyResult result = verifyInTenant(tenantId, token);
            return Response.ok(objectMapper.writeValueAsString(view(result)), MediaType.APPLICATION_JSON).build();
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            LOG.warnf("Public document verify failed tenant=%s: %s", tenantId, e.getClass().getSimpleName());
            throw new ApiException(503, ErrorCode.DOCTPL_VERIFY_UNAVAILABLE,
                    "Document verification is temporarily unavailable");
        }
    }

    private DocumentVerifyPort.DocumentVerifyResult verifyInTenant(UUID tenantId, String token) {
        return TenantJpaContext.withTenant(tenantId, () -> {
            try {
                return tenantGucTransaction.execute(tenantId, () -> {
                    if (!tenantModuleService.isEnabledInCurrentTransaction(
                            tenantId, ModuleKey.DOCUMENT_TEMPLATE)) {
                        throw new ApiException(404, ErrorCode.PUBLIC_MODULE_TARGET_NOT_AVAILABLE,
                                "This surface is not available",
                                Map.of(ResponseKey.MODULE.getKey(),
                                        ModuleKey.DOCUMENT_TEMPLATE.value()));
                    }
                    tenantContext.set(tenantId, null, Set.of(), Set.of(), Set.of(), Set.of(), false);
                    tenantContext.setPublic(true);
                    return verifyPort.get().verify(token == null ? "" : token);
                });
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("Document verify failed", e);
            }
        });
    }

    VerifyView view(DocumentVerifyPort.DocumentVerifyResult result) {
        Instant verifiedAt = result.verifiedAt();
        Instant issuedAt = result.issuedAt();
        Map<String, String> maskedFields = new LinkedHashMap<>();
        if (result.maskedFields() != null) {
            for (String entry : result.maskedFields()) {
                int separator = entry.indexOf('=');
                if (separator > 0) {
                    maskedFields.put(entry.substring(0, separator), entry.substring(separator + 1));
                }
            }
        }
        return new VerifyView(result.valid(), result.documentCode(), result.status(), result.code(),
                verifiedAt == null ? 0L : verifiedAt.toEpochMilli(),
                verifiedAt == null ? null : verifiedAt.toString(),
                result.sourceStatus(), issuedAt == null ? null : issuedAt.toString(),
                maskedFields, result.warnings() == null ? List.of() : result.warnings());
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record VerifyView(boolean valid, String documentId, String status, String code,
                             long verifiedAtEpochMs, String verifiedAt, String sourceStatus,
                             String issuedAt, Map<String, String> maskedFields,
                             List<String> warnings) {}

    private UUID tenantFromToken(String token) {
        try {
            String[] parts = token.split("[.]");
            if (parts.length != 3 || !"dtv1".equals(parts[0])) {
                throw invalidToken();
            }
            byte[] payload = Base64.getUrlDecoder().decode(parts[1]);
            JsonNode node = objectMapper.readTree(payload);
            String tenant = node.path("tenant").asText("");
            if (tenant.isBlank()) {
                throw invalidToken();
            }
            return UUID.fromString(tenant);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw invalidToken();
        }
    }

    private ApiException invalidToken() {
        return new ApiException(404, "DOCTPL_QR_TOKEN_INVALID", "QR verification token is invalid");
    }

    private static String clientIp(RoutingContext routingContext) {
        if (routingContext == null || routingContext.request() == null) {
            return null;
        }
        String forwarded = routingContext.request().getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return routingContext.request().remoteAddress() == null
                ? null
                : routingContext.request().remoteAddress().hostAddress();
    }
}
