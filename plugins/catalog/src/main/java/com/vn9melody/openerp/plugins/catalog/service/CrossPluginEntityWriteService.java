package com.vn9melody.openerp.plugins.catalog.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.catalog.api.CrossPluginWriteCodes;
import com.vn9melody.openerp.plugins.catalog.dto.CrossPluginEntityWriteDtos.Request;
import com.vn9melody.openerp.plugins.catalog.gateway.CatalogTypedQueries;
import com.vn9melody.openerp.plugins.catalog.repository.CatalogPanacheExecutor;
import com.vn9melody.openerp.plugins.catalog.repository.CatalogQuery;
import com.vn9melody.openerp.plugins.catalog.repository.CatalogResult;
import com.vn9melody.openerp.plugins.catalog.repository.CatalogBatchStatement;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Typed catalog target applier for Core cross-plugin write commands
 * (DES-API-S21-001 1.7 section 20.1/20.3; TASK-641).
 *
 * <p>The applier validates the service identity and the target entity, dedupes
 * by {@code event_id} / {@code (tenant_id, idempotency_key)} in the plugin-owned
 * inbox, and writes the inbox row plus the catalog item atomically in one
 * transaction (Core data gateway batch in {@code GATEWAY}/{@code SHADOW_READ},
 * or {@link CatalogPanacheExecutor#transaction} in {@code DIRECT} mode). It never reads
 * or writes another plugin's schema. The two REST data resources that used to
 * invoke it (internal/legacy entity-write) are removed with the zero-REST data
 * plane: the typed command now reaches this applier through the gRPC/Kafka
 * target consumer. S-30 legacy REST proxy rollback is retired; there is no
 * {@code entity-write-proxy-retired} switch and no HTTP applier path here.</p>
 */
@ApplicationScoped
public class CrossPluginEntityWriteService {

    private static final Logger LOG = Logger.getLogger(CrossPluginEntityWriteService.class);

    private static final String EVENT_VERSION = "1.0";
    private static final String INBOX_GET_QUERY = "catalog.cross_plugin_inbox.get";
    private static final String INBOX_BY_KEY_QUERY = "catalog.cross_plugin_inbox.by_key";
    private static final String INBOX_INSERT_QUERY = "catalog.cross_plugin_inbox.insert";

    private record Applier(String entity, String insertQuery, Set<String> required,
                           Set<String> allowed, Set<String> uuidFields, Set<String> intFields,
                           Set<String> jsonFields) {
    }

    private static final Set<String> FORM_CATALOG_ITEM_FIELDS = Set.of(
            "type_id", "version_group_id", "version", "code", "name", "name_en",
            "description", "attributes", "sort_order", "status", "valid_from",
            "valid_to", "supersedes_item_id");

    /**
     * Compiled copy of the published {@code cross_plugin_writes} allowlist
     * (HANDOFF-S21-026 M-11). {@code CatalogCrossPluginManifestTest} asserts
     * this matches {@code plugin.json} exactly so the two cannot drift.
     */
    private static final Map<String, Set<String>> CROSS_PLUGIN_WRITE_ALLOWLIST = Map.of(
            "form/CatalogItem", FORM_CATALOG_ITEM_FIELDS);

    private static final Map<String, Applier> APPLIERS = Map.of(
            "CatalogItem", new Applier(
                    "CatalogItem",
                    "catalog.cross_plugin_write.insert",
                    Set.of("type_id", "code", "name"),
                    new LinkedHashSet<>(List.of(
                            "type_id", "version_group_id", "version", "code", "name", "name_en",
                            "description", "attributes", "sort_order", "status", "valid_from",
                            "valid_to", "supersedes_item_id")),
                    Set.of("type_id", "version_group_id", "supersedes_item_id"),
                    Set.of("version", "sort_order"),
                    Set.of("attributes")));

    /** Test hook: compiled allowlist for one producer/entity, empty when denied. */
    public static Set<String> allowedFields(String producer, String entity) {
        return CROSS_PLUGIN_WRITE_ALLOWLIST.getOrDefault(producer + "/" + entity, Set.of());
    }

    private final TenantContext context;
    private final ObjectMapper objectMapper;

    @Inject
    @PersistenceUnit("pu-catalog")
    CatalogPanacheExecutor dbClient;

    /** Direct test hook when instantiated outside CDI. */
    public CatalogPanacheExecutor directDbClientOverride;

    @ConfigProperty(name = "plugin.key", defaultValue = "catalog")
    String pluginKey = "catalog";

    @ConfigProperty(name = "plugin.dispatch.public-key-location")
    java.util.Optional<String> dispatchPublicKeyLocation = java.util.Optional.empty();

    volatile String cachedPublicKey;

    @Inject
    public CrossPluginEntityWriteService(TenantContext context, ObjectMapper objectMapper) {
        this.context = context;
        this.objectMapper = objectMapper;
    }

    /** Outcome returned to the typed target consumer; duplicate is a successful no-op. */
    public record Outcome(String aggregateId, boolean duplicate) {
    }

    public Outcome apply(Request request) {
        Applier applier = authenticateAndValidate(request);
        UUID eventId = request.eventId();
        String idempotencyKey = request.idempotencyKey().trim();
        return executeApply(applier, eventId, idempotencyKey, request.record());
    }

    private Outcome executeApply(Applier applier, UUID eventId, String idempotencyKey,
                                 Map<String, Object> record) {
        Outcome existing = findExisting(eventId, idempotencyKey);
        if (existing != null) {
            return existing;
        }

        Map<String, Object> normalized = normalizeRecord(applier, record);
        UUID aggregateId = UUID.randomUUID();
        if (!normalized.containsKey("version_group_id")) {
            normalized.put("version_group_id", aggregateId);
        }
        if (!normalized.containsKey("version")) {
            normalized.put("version", 1);
        }

        Map<String, Object> inbox = new LinkedHashMap<>();
        inbox.put("event_id", eventId);
        inbox.put("idempotency_key", idempotencyKey);
        inbox.put("target_entity", applier.entity());
        inbox.put("aggregate_id", aggregateId.toString());

        Map<String, Object> entity = new LinkedHashMap<>();
        entity.put("aggregate_id", aggregateId);
        entity.putAll(normalized);

        List<CatalogBatchStatement> statements = new ArrayList<>();
        statements.add(new CatalogBatchStatement(INBOX_INSERT_QUERY, inbox));
        statements.add(new CatalogBatchStatement(applier.insertQuery(), entity));
        try {
            List<CatalogResult> results = executeAtomicBatch(statements);
            if (results.size() < 2 || results.get(1).isEmpty()) {
                throw applyFailed(null, "CATALOG_WRITE_EMPTY_RESULT", Map.of());
            }
            LOG.infof("Cross-plugin write applied plugin=%s event_id=%s tenant=%s entity=%s",
                    pluginKey, eventId, context.tenantId(), applier.entity());
            return new Outcome(aggregateId.toString(), false);
        } catch (RuntimeException e) {
            Outcome raced = findExisting(eventId, idempotencyKey);
            if (raced != null) {
                return raced;
            }
            if (e instanceof ApiException api && api.getStatusCode() >= 500) {
                LOG.warnf("Cross-plugin write target unavailable plugin=%s event_id=%s status=%s",
                        pluginKey, eventId, api.getStatusCode());
                throw new ApiException(503, CrossPluginWriteCodes.TARGET_UNAVAILABLE,
                        "Catalog applier is temporarily unavailable", Map.of(),
                        List.of(new ApiFieldError("event_id",
                                CrossPluginWriteCodes.TARGET_UNAVAILABLE, Map.of())));
            }
            LOG.warnf("Cross-plugin write apply failed plugin=%s event_id=%s code=%s",
                    pluginKey, eventId, e instanceof ApiException api ? api.getCode() : "DB_ERROR");
            throw applyFailed("record",
                    e instanceof ApiException api && api.getCode() != null
                            ? api.getCode() : "CATALOG_WRITE_FAILED",
                    Map.of("reason_code", e instanceof ApiException api
                            ? api.getCode() : "CATALOG_WRITE_FAILED"));
        }
    }

    private List<CatalogResult> executeAtomicBatch(List<CatalogBatchStatement> statements) {
        CatalogPanacheExecutor db = resolveDbClient();
        UUID tenantId = context.tenantId();
        return db.transaction(session -> {
            List<CatalogResult> results = new ArrayList<>(statements.size());
            for (CatalogBatchStatement statement : statements) {
                results.add(session.execute(
                        CatalogTypedQueries.build(statement.queryId(), statement.params(), tenantId)));
            }
            return results;
        });
    }

    private CatalogPanacheExecutor resolveDbClient() {
        if (directDbClientOverride != null) {
            return directDbClientOverride;
        }
        if (dbClient != null) {
            return dbClient;
        }
        throw new IllegalStateException("CatalogPanacheExecutor is required for typed data access");
    }

    private Applier authenticateAndValidate(Request request) {
        if (request == null) {
            throw invalid("request", CrossPluginWriteCodes.VALIDATION_REQUIRED);
        }
        UUID tenantId = requireTenant();
        // M-10: verify the Core RS256 signature before trusting any claim.
        PluginServiceToken.Claims claims = PluginServiceToken.verify(
                context.serviceToken(), publicKeyPem());
        if (!tenantId.equals(claims.tenantId())) {
            throw forbidden("tenant_id", CrossPluginWriteCodes.TARGET_TENANT_MISMATCH,
                    Map.of());
        }
        if (!pluginKey.equals(claims.pluginKey())) {
            throw forbidden("target_plugin", CrossPluginWriteCodes.TARGET_ENTITY_FORBIDDEN,
                    Map.of("target_plugin", pluginKey));
        }
        if (request.eventVersion() != null && !request.eventVersion().isBlank()
                && !EVENT_VERSION.equals(request.eventVersion())) {
            throw invalid("event_version", CrossPluginWriteCodes.VALIDATION_INVALID);
        }
        if (request.eventId() == null) {
            throw invalid("event_id", CrossPluginWriteCodes.VALIDATION_REQUIRED);
        }
        PluginServiceToken.requireDispatch(claims, tenantId, pluginKey, request.eventId());
        if (request.producer() == null || request.producer().isBlank()) {
            throw invalid("producer", CrossPluginWriteCodes.VALIDATION_REQUIRED);
        }
        if (request.tenantId() == null || !tenantId.equals(request.tenantId())) {
            throw forbidden("tenant_id", CrossPluginWriteCodes.TARGET_TENANT_MISMATCH, Map.of());
        }
        if (request.targetPlugin() == null || !pluginKey.equals(request.targetPlugin())) {
            throw forbidden("target_plugin", CrossPluginWriteCodes.TARGET_ENTITY_FORBIDDEN,
                    Map.of("target_plugin", pluginKey));
        }
        validateIdempotencyKeyAndRecord(request.idempotencyKey(), request.record());
        return validateAllowlist(request.producer(), request.targetEntity(), request.record());
    }

    private UUID requireTenant() {
        UUID tenantId = context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, CrossPluginWriteCodes.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required", Map.of(),
                    List.of(new ApiFieldError("tenant_id",
                            CrossPluginWriteCodes.TENANT_CONTEXT_REQUIRED, Map.of())));
        }
        return tenantId;
    }

    private static void validateIdempotencyKeyAndRecord(String idempotencyKey,
                                                        Map<String, Object> record) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw invalid("idempotency_key", CrossPluginWriteCodes.VALIDATION_REQUIRED);
        }
        if (idempotencyKey.trim().length() > 160) {
            throw invalid("idempotency_key", CrossPluginWriteCodes.VALIDATION_INVALID);
        }
        if (record == null || record.isEmpty()) {
            throw invalid("record", CrossPluginWriteCodes.VALIDATION_REQUIRED);
        }
    }

    private Applier validateAllowlist(String producer, String targetEntity,
                                      Map<String, Object> record) {
        Applier applier = APPLIERS.get(targetEntity);
        if (applier == null) {
            throw forbidden("target_entity", CrossPluginWriteCodes.TARGET_ENTITY_FORBIDDEN,
                    Map.of("target_entity", targetEntity == null ? "" : targetEntity));
        }
        // M-11 defense in depth: re-validate the producer and every record
        // field against the compiled manifest allowlist. Unknown fields are
        // rejected, never silently skipped.
        Set<String> allowed = CROSS_PLUGIN_WRITE_ALLOWLIST.get(producer + "/" + applier.entity());
        if (allowed == null) {
            throw forbidden("producer", CrossPluginWriteCodes.TARGET_PRODUCER_FORBIDDEN,
                    Map.of("producer", producer, "target_entity", applier.entity()));
        }
        for (String field : record.keySet()) {
            if ("tenant_id".equals(field) || !allowed.contains(field)) {
                throw forbidden("field", CrossPluginWriteCodes.TARGET_FIELD_FORBIDDEN,
                        Map.of("field", field));
            }
        }
        return applier;
    }

    private String publicKeyPem() {
        String current = cachedPublicKey;
        if (current == null) {
            current = PluginServiceToken.loadPublicKey(dispatchPublicKeyLocation.orElse(""));
            cachedPublicKey = current;
        }
        return current;
    }

    private Outcome findExisting(UUID eventId, String idempotencyKey) {
        Map<String, Object> byEvent = queryOne(INBOX_GET_QUERY, Map.of("event_id", eventId));
        if (byEvent != null) {
            return new Outcome(stringValue(byEvent.get("aggregate_id")), true);
        }
        Map<String, Object> byKey = queryOne(INBOX_BY_KEY_QUERY,
                Map.of("idempotency_key", idempotencyKey));
        if (byKey != null) {
            return new Outcome(stringValue(byKey.get("aggregate_id")), true);
        }
        return null;
    }

    private CatalogResult executeQuery(CatalogQuery statement) {
        return resolveDbClient().execute(statement);
    }

    private Map<String, Object> queryOne(String queryId, Map<String, Object> params) {
        try {
            CatalogQuery statement = CatalogTypedQueries.build(queryId, params, context.tenantId());
            CatalogResult result = executeQuery(statement);
            return result.rows().isEmpty() ? null : result.rows().get(0);
        } catch (RuntimeException e) {
            if (e instanceof ApiException api && api.getStatusCode() >= 500) {
                throw new ApiException(503, CrossPluginWriteCodes.TARGET_UNAVAILABLE,
                        "Catalog inbox is temporarily unavailable", Map.of(),
                        List.of(new ApiFieldError("event_id",
                                CrossPluginWriteCodes.TARGET_UNAVAILABLE, Map.of())));
            }
            throw e;
        }
    }

    private Map<String, Object> normalizeRecord(Applier applier, Map<String, Object> record) {
        Map<String, Object> normalized = new LinkedHashMap<>();
        for (String field : applier.required()) {
            Object value = record.get(field);
            if (value == null || String.valueOf(value).isBlank()) {
                throw applyFailed(field, CrossPluginWriteCodes.VALIDATION_REQUIRED,
                        Map.of("reason_code", CrossPluginWriteCodes.VALIDATION_REQUIRED));
            }
        }
        for (Map.Entry<String, Object> entry : record.entrySet()) {
            String field = entry.getKey();
            if ("tenant_id".equals(field) || !applier.allowed().contains(field)) {
                // M-11: never silently drop a field; a mismatch is a reject.
                throw forbidden("field", CrossPluginWriteCodes.TARGET_FIELD_FORBIDDEN,
                        Map.of("field", field));
            }
            Object value = entry.getValue();
            if (value == null) {
                continue;
            }
            normalized.put(field, normalizeValue(field, value, applier));
        }
        return normalized;
    }

    private Object normalizeValue(String field, Object value, Applier applier) {
        if (applier.uuidFields().contains(field)) {
            try {
                return UUID.fromString(String.valueOf(value));
            } catch (RuntimeException e) {
                throw applyFailed(field, CrossPluginWriteCodes.VALIDATION_INVALID,
                        Map.of("reason_code", CrossPluginWriteCodes.VALIDATION_INVALID));
            }
        }
        if (applier.intFields().contains(field)) {
            try {
                return Integer.parseInt(String.valueOf(value).trim());
            } catch (RuntimeException e) {
                throw applyFailed(field, CrossPluginWriteCodes.VALIDATION_INVALID,
                        Map.of("reason_code", CrossPluginWriteCodes.VALIDATION_INVALID));
            }
        }
        if (applier.jsonFields().contains(field)) {
            return jsonText(field, value);
        }
        return value;
    }

    private String jsonText(String field, Object value) {
        if (value instanceof String text) {
            return text;
        }
        if (value instanceof JsonNode node) {
            return node.toString();
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw applyFailed(field, CrossPluginWriteCodes.VALIDATION_INVALID,
                    Map.of("reason_code", CrossPluginWriteCodes.VALIDATION_INVALID));
        }
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static ApiException invalid(String field, String code) {
        return new ApiException(400, CrossPluginWriteCodes.TARGET_INVALID,
                "Cross-plugin write request is invalid", Map.of("field", field),
                List.of(new ApiFieldError(field, code, Map.of())));
    }

    private static ApiException forbidden(String field, String code, Map<String, Object> params) {
        return new ApiException(403, code, "Cross-plugin write target rejected the request",
                params, List.of(new ApiFieldError(field, code, params)));
    }

    private static ApiException applyFailed(String field, String code, Map<String, Object> params) {
        return new ApiException(422, CrossPluginWriteCodes.TARGET_APPLY_FAILED,
                "Cross-plugin write could not be applied", params,
                field == null ? List.of()
                        : List.of(new ApiFieldError(field, code, params)));
    }
}
