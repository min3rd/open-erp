package com.vn9melody.openerp.modules.eventhub.resource;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.eventhub.service.PluginPublicRateLimiter;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Public rate-limited QR verification entry. The Core only resolves the tenant
 * encoded in the signed token and forwards to the plugin internal route; HMAC,
 * revocation and stale checks belong to the plugin.
 */
@Path("/api/v1/public/document-verify")
public class PublicDocumentVerifyResource {

    private static final Logger LOG = Logger.getLogger(PublicDocumentVerifyResource.class);

    @Inject
    PluginPublicRateLimiter rateLimiter;

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    PluginRuntimeGatewayService gatewayService;

    @Inject
    ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @GET
    @Path("/{token}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response verify(@PathParam("token") String token,
                           @HeaderParam("X-Forwarded-For") String forwardedFor) {
        rateLimiter.check(forwardedFor == null || forwardedFor.isBlank() ? null : forwardedFor.split(",")[0].trim());
        UUID tenantId = tenantFromToken(token);
        TenantPlugin ledger = tenantPluginRepository.findByTenantAndKey(tenantId, "document-template")
                .orElseThrow(() -> invalidToken());
        if (ledger.status != TenantPluginStatus.ACTIVE) {
            throw invalidToken();
        }
        try {
            String baseUrl = gatewayService.baseUrl(ledger);
            String serviceToken = jwtTokenService.generatePluginServiceToken(
                    tenantId, "document-template", "TENANT", Duration.ofMinutes(2));
            String target = baseUrl + "/api/v1/doctpl/internal/verify/"
                    + URLEncoder.encode(token, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(target))
                    .timeout(Duration.ofSeconds(5))
                    .header("X-Tenant-Id", tenantId.toString())
                    .header("X-Plugin-Key", "document-template")
                    .header("X-Plugin-Service-Token", serviceToken)
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return Response.ok(response.body(), MediaType.APPLICATION_JSON).build();
            }
            throw invalidToken();
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            LOG.warnf("Public document verify failed tenant=%s: %s", tenantId, e.getMessage());
            throw new ApiException(503, "DOCTPL_VERIFY_UNAVAILABLE",
                    "Document verification is temporarily unavailable");
        }
    }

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
}
