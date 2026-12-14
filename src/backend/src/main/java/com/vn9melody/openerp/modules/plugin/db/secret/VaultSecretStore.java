package com.vn9melody.openerp.modules.plugin.db.secret;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.plugin.db.api.SecretProvider;
import com.vn9melody.openerp.modules.plugin.db.dto.SecretString;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Vault KV v2 {@link SecretStore} implementation, selectable through
 * {@code openerp.plugin.db.secret.provider=VAULT} (ADR-S21-002 section 2.3,
 * DES-ARCH-S21-001 0.12 §3.1/§13.3, TASK-628).
 *
 * <p>Only references are persisted in Core; the value lives in Vault KV v2
 * ({@code /v1/{mount}/data/{path}} and {@code /v1/{mount}/metadata/{path}}). A
 * deployment that selects VAULT without address/token or when Vault is
 * unreachable / rejects the token fails closed with
 * {@code 503 PLUGIN_DB_SECRET_UNAVAILABLE}. Tokens and values are never logged
 * or included in exception messages.</p>
 */
@ApplicationScoped
@Typed(VaultSecretStore.class)
public class VaultSecretStore implements SecretStore {

    private static final String API_VERSION = "v1";
    private static final String DATA_SEGMENT = "data";
    private static final String METADATA_SEGMENT = "metadata";
    private static final Pattern SAFE_SECRET_REF = Pattern.compile("^[A-Za-z0-9:._-]{1,255}$");

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.plugin.db.secret.vault.address")
    Optional<String> address;

    @ConfigProperty(name = "openerp.plugin.db.secret.vault.token")
    Optional<String> token;

    @ConfigProperty(name = "openerp.plugin.db.secret.vault.mount", defaultValue = "secret")
    String mount;

    @ConfigProperty(name = "openerp.plugin.db.secret.vault.namespace")
    Optional<String> namespace;

    @ConfigProperty(name = "openerp.plugin.db.secret.vault.timeout-ms", defaultValue = "2000")
    long timeoutMs;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(2000))
            .build();

    /** Non-CDI factory for integration tests against a live Vault container. */
    public static VaultSecretStore create(ObjectMapper mapper, String address, String token,
                                          String mount, String namespace, long timeoutMs) {
        VaultSecretStore store = new VaultSecretStore();
        store.objectMapper = mapper != null ? mapper : new ObjectMapper();
        store.address = Optional.ofNullable(address);
        store.token = Optional.ofNullable(token);
        store.mount = (mount == null || mount.isBlank()) ? "secret" : mount.trim();
        store.namespace = Optional.ofNullable(namespace);
        store.timeoutMs = timeoutMs > 0 ? timeoutMs : 2000L;
        return store;
    }

    @Override
    public SecretProvider provider() {
        return SecretProvider.VAULT;
    }

    @Override
    public void put(UUID tenantId, String secretRef, SecretString secret) {
        if (secret == null || secret.value() == null || secret.value().isEmpty()) {
            throw new SecretStoreException("Vault secret value is required");
        }
        String path = path(secretRef);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("value", secret.value());
        if (tenantId != null) {
            payload.put("tenant_id", tenantId.toString());
        }
        String body;
        try {
            body = objectMapper.writeValueAsString(Map.of("data", payload));
        } catch (Exception e) {
            throw new SecretStoreException("Vault secret payload could not be serialized");
        }
        send("POST", DATA_SEGMENT, path, body);
    }

    @Override
    public Optional<SecretString> get(UUID tenantId, String secretRef) {
        HttpResponse<String> response = send("GET", DATA_SEGMENT, path(secretRef), null);
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        try {
            JsonNode inner = objectMapper.readTree(response.body()).path("data").path("data");
            if (inner.isMissingNode() || inner.isNull()) {
                return Optional.empty();
            }
            JsonNode storedTenant = inner.path("tenant_id");
            if (tenantId != null && storedTenant.isTextual()
                    && !tenantId.toString().equals(storedTenant.asText())) {
                // Fail-closed cross-tenant isolation defense-in-depth.
                return Optional.empty();
            }
            JsonNode value = inner.path("value");
            return value.isTextual() ? Optional.of(SecretString.of(value.asText())) : Optional.empty();
        } catch (Exception e) {
            throw new SecretStoreException("Vault secret response is invalid");
        }
    }

    /** Returns the current KV v2 version number for {@code secretRef}, if present. */
    public OptionalInt currentVersion(String secretRef) {
        HttpResponse<String> response = send("GET", DATA_SEGMENT, path(secretRef), null);
        if (response.statusCode() == 404) {
            return OptionalInt.empty();
        }
        try {
            JsonNode version = objectMapper.readTree(response.body())
                    .path("data").path("metadata").path("version");
            return version.isInt() ? OptionalInt.of(version.asInt()) : OptionalInt.empty();
        } catch (Exception e) {
            throw new SecretStoreException("Vault secret metadata response is invalid");
        }
    }

    @Override
    public void rotate(UUID tenantId, String secretRef, SecretString secret) {
        put(tenantId, secretRef, secret);
    }

    @Override
    public void delete(UUID tenantId, String secretRef) {
        HttpResponse<String> response = send("DELETE", METADATA_SEGMENT, path(secretRef), null);
        if (response.statusCode() != 404 && !successful(response.statusCode())) {
            throw new SecretStoreException("Vault secret delete failed");
        }
    }

    private HttpResponse<String> send(String method, String segment, String path, String body) {
        requireConfiguration();
        URI uri = URI.create(trimTrailingSlash(address.orElse("")) + "/" + API_VERSION + "/"
                + trimSlashes(mount) + "/" + segment + "/" + path);
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMillis(Math.max(100L, timeoutMs)))
                .header("X-Vault-Token", token.orElse(""))
                .header("Content-Type", "application/json");
        String vaultNamespace = namespace != null ? namespace.orElse("") : "";
        if (!vaultNamespace.isBlank()) {
            builder.header("X-Vault-Namespace", vaultNamespace);
        }
        if (body != null) {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        try {
            HttpResponse<String> response = client.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString());
            if (!successful(response.statusCode()) && response.statusCode() != 404) {
                throw new SecretStoreException("Vault secret request failed");
            }
            return response;
        } catch (SecretStoreException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SecretStoreException("Vault secret request was interrupted");
        } catch (Exception e) {
            throw new SecretStoreException("Vault secret store is unavailable");
        }
    }

    private void requireConfiguration() {
        if (address == null || address.orElse("").isBlank()
                || token == null || token.orElse("").isBlank()
                || mount == null || mount.isBlank()) {
            throw new SecretStoreException("Vault secret store is not configured");
        }
    }

    private String path(String secretRef) {
        if (secretRef == null || secretRef.isBlank()
                || !SAFE_SECRET_REF.matcher(secretRef).matches()
                || secretRef.contains("..")) {
            throw new SecretStoreException("Vault secret reference is invalid");
        }
        return secretRef.replace(':', '/');
    }

    private boolean successful(int status) {
        return status >= 200 && status < 300;
    }

    private String trimTrailingSlash(String value) {
        String result = value.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private String trimSlashes(String value) {
        String result = value.trim();
        while (result.startsWith("/")) {
            result = result.substring(1);
        }
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
