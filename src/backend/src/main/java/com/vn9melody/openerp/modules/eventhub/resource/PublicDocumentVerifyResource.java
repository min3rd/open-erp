package com.vn9melody.openerp.modules.eventhub.resource;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.eventhub.grpc.CrossPluginGrpcCredentials;
import com.vn9melody.openerp.modules.eventhub.service.PluginPublicRateLimiter;
import com.vn9melody.openerp.modules.plugin.data.PluginServiceIdentityResolver;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyResult;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Public rate-limited QR verification edge (ADR-S21-004 1.4 §4.2.2 X8 / A9-c).
 *
 * <p>The {@code browser -> Core} hop is a public first-party edge and stays a
 * rate-limited JAX-RS GET: the caller is an anonymous phone browser, not a
 * plugin. The {@code Core -> document-template} hop is cross-plugin data and is
 * therefore a typed gRPC {@code DocumentVerifyService.Verify} call over the
 * canonical {@code openerp.crossplugin.v1} contract; the old internal HTTP hop
 * and its {@code HttpClient} are removed. The Core only resolves the tenant
 * from the signed token; HMAC, revocation and stale checks stay in the plugin.</p>
 */
@Path("/api/v1/public/document-verify")
public class PublicDocumentVerifyResource {

    private static final Logger LOG = Logger.getLogger(PublicDocumentVerifyResource.class);

    @Inject
    PluginPublicRateLimiter rateLimiter;

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.crossplugin.document-verify.grpc-host", defaultValue = "localhost")
    String verifyHost;

    @ConfigProperty(name = "openerp.crossplugin.document-verify.grpc-port", defaultValue = "9093")
    int verifyPort;

    @ConfigProperty(name = "openerp.crossplugin.document-verify.grpc-timeout-seconds", defaultValue = "5")
    int timeoutSeconds;

    /** B4: mandatory outbound service token; absent/blank fails closed. */
    @ConfigProperty(name = CrossPluginGrpcCredentials.CONFIG_KEY)
    java.util.Optional<String> configuredServiceToken;

    String serviceToken() {
        return configuredServiceToken.orElse("");
    }

    /** Test seam: a real blocking stub bound to a random-port in-process server. */
    volatile DocumentVerifyServiceGrpc.DocumentVerifyServiceBlockingStub stubOverride;

    private volatile ManagedChannel channel;
    private volatile DocumentVerifyServiceGrpc.DocumentVerifyServiceBlockingStub channelStub;

    public void setStubOverride(
            DocumentVerifyServiceGrpc.DocumentVerifyServiceBlockingStub stubOverride) {
        this.stubOverride = stubOverride;
    }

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
            DocumentVerifyResult result = verifyOverGrpc(tenantId, token);
            return Response.ok(objectMapper.writeValueAsString(view(result)), MediaType.APPLICATION_JSON).build();
        } catch (ApiException e) {
            throw e;
        } catch (StatusRuntimeException e) {
            LOG.warnf("Public document verify gRPC unavailable tenant=%s: %s", tenantId, e.getStatus().getCode());
            throw new ApiException(503, "DOCTPL_VERIFY_UNAVAILABLE",
                    "Document verification is temporarily unavailable");
        } catch (Exception e) {
            LOG.warnf("Public document verify failed tenant=%s: %s", tenantId, e.getMessage());
            throw new ApiException(503, "DOCTPL_VERIFY_UNAVAILABLE",
                    "Document verification is temporarily unavailable");
        }
    }

    /** Typed cross-plugin hop; tenant identity travels in verified gRPC metadata. */
    DocumentVerifyResult verifyOverGrpc(UUID tenantId, String token) {
        Metadata metadata = new Metadata();
        metadata.put(PluginServiceIdentityResolver.TENANT_ID, tenantId.toString());
        metadata.put(PluginServiceIdentityResolver.PLUGIN_KEY, "document-template");
        CrossPluginGrpcCredentials.attach(metadata, serviceToken());
        DocumentVerifyServiceGrpc.DocumentVerifyServiceBlockingStub callStub = stub()
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata))
                .withDeadlineAfter(Math.max(1, timeoutSeconds), TimeUnit.SECONDS);
        return callStub.verify(DocumentVerifyRequest.newBuilder()
                .setToken(token == null ? "" : token)
                .build());
    }

    VerifyView view(DocumentVerifyResult result) {
        String verifiedAt = result.getVerifiedAtEpochMs() <= 0
                ? null : Instant.ofEpochMilli(result.getVerifiedAtEpochMs()).toString();
        String issuedAt = result.getIssuedAtEpochMs() <= 0
                ? null : Instant.ofEpochMilli(result.getIssuedAtEpochMs()).toString();
        // B3: proto carries masked fields as "<field>=<value>" strings; rebuild
        // the public JSON object with string values only (no free-form wire map).
        Map<String, String> maskedFields = new LinkedHashMap<>();
        for (String entry : result.getMaskedFieldsList()) {
            int separator = entry.indexOf('=');
            if (separator > 0) {
                maskedFields.put(entry.substring(0, separator), entry.substring(separator + 1));
            }
        }
        return new VerifyView(result.getValid(), result.getDocumentId(), result.getStatus(),
                result.getCode(), result.getVerifiedAtEpochMs(), verifiedAt,
                result.getSourceStatus(), issuedAt, maskedFields, result.getWarningsList());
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

    private DocumentVerifyServiceGrpc.DocumentVerifyServiceBlockingStub stub() {
        DocumentVerifyServiceGrpc.DocumentVerifyServiceBlockingStub override = stubOverride;
        if (override != null) {
            return override;
        }
        DocumentVerifyServiceGrpc.DocumentVerifyServiceBlockingStub cached = channelStub;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (channelStub == null) {
                channel = ManagedChannelBuilder.forAddress(verifyHost, Math.max(1, verifyPort))
                        .usePlaintext()
                        .build();
                channelStub = DocumentVerifyServiceGrpc.newBlockingStub(channel);
            }
            return channelStub;
        }
    }

    @PreDestroy
    void closeChannel() {
        ManagedChannel active = channel;
        if (active != null) {
            active.shutdownNow();
        }
    }
}
