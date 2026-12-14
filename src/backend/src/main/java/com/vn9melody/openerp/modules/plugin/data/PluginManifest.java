package com.vn9melody.openerp.modules.plugin.data;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Parsed, validated subset of a published plugin manifest that core needs to
 * compile queries: entities, their public fields, relations and query
 * descriptors. Business logic stays in the plugin.
 *
 * <p>Supports both legacy entity-level {@code public_fields}/{@code relations}
 * and manifest 2.0 {@code fields[]}/{@code relations[]} (Sprint 06). Manifest
 * 2.1 (Sprint 21, REFACTOR-8) adds the optional {@code database} demand block
 * and the {@code cross_plugin_reads} contract allowlist. Both blocks are
 * optional so 2.0 manifests keep working and default to {@code GATEWAY} with no
 * cross-plugin contract.</p>
 *
 * <p>Cross-plugin declarations fail closed with
 * {@value #CROSS_PLUGIN_CONTRACT_MISSING} when a producer, contract, view,
 * columns, or supported version is missing or invalid. A manifest never grants
 * raw access to a producer table; only the declared contract view/columns are
 * allowlisted.</p>
 *
 * <p>Manifest 2.1 also supports the optional {@code cross_plugin_writes}
 * allowlist (HANDOFF-S21-026 M-11). It declares which producer plugin may write
 * which TENANT-scoped entity and exactly which fields. The block is optional:
 * an absent block denies every cross-plugin write (fail closed).</p>
 */
public record PluginManifest(
        String pluginKey,
        String version,
        String schemaVersion,
        Map<String, Entity> entities,
        Map<String, PluginQueryDescriptor> queries,
        Database database,
        List<CrossPluginRead> crossPluginReads,
        List<CrossPluginWrite> crossPluginWrites) {

    public static final String SCHEMA_VERSION_LEGACY = "2.0";
    public static final String SCHEMA_VERSION_CURRENT = "2.1";
    public static final String CROSS_PLUGIN_CONTRACT_MISSING =
            "PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING";
    public static final String CROSS_PLUGIN_WRITE_CONTRACT_MISSING =
            "PLUGIN_CROSS_PLUGIN_WRITE_CONTRACT_MISSING";

    private static final Set<String> SUPPORTED_SCHEMA_VERSIONS =
            Set.of(SCHEMA_VERSION_LEGACY, SCHEMA_VERSION_CURRENT);
    private static final Set<String> SUPPORTED_CONTRACT_VERSIONS = Set.of("1.0");
    private static final Set<String> DATABASE_ACCESS = Set.of("DIRECT", "GATEWAY");
    private static final Set<String> READ_REPLICA_MODES = Set.of("CONTROLLED", "DISABLED");
    private static final Set<String> DATA_CLASSIFICATIONS =
            Set.of("PUBLIC", "INTERNAL", "PII", "SENSITIVE");
    private static final Pattern PLUGIN_KEY_PATTERN =
            Pattern.compile("^[a-z][a-z0-9-]{2,49}$");
    private static final Pattern CONTRACT_PATTERN =
            Pattern.compile("^[a-z][a-z0-9_]{1,119}$");
    private static final Pattern VIEW_PATTERN =
            Pattern.compile("^api_[a-z0-9_]+_v$");
    private static final Pattern COLUMN_PATTERN =
            Pattern.compile("^[a-z][a-z0-9_]*$");

    /**
     * Declared direct-DB demand. Core policy may override the values; the
     * manifest never carries a credential, role password or host.
     */
    public record Database(String access,
                           String schema,
                           String runtimeRole,
                           String contractVersion,
                           int maxPoolSize,
                           int statementTimeoutMs,
                           int maxRows,
                           String readReplica) {

        static Database defaults() {
            return new Database("GATEWAY", "TENANT_PLUGIN", "TENANT_PLUGIN", "1.0",
                    5, 3000, 1000, "CONTROLLED");
        }

        public boolean direct() {
            return "DIRECT".equals(access);
        }
    }

    /**
     * One declared cross-plugin contract. An entry whose {@code producer}
     * equals the owning plugin key is a producer export; any other producer is
     * a consumer allowlist entry. The consumer may only read the declared view
     * and columns.
     */
    public record CrossPluginRead(String producer,
                                  String contract,
                                  String view,
                                  List<String> columns,
                                  String version,
                                  String purpose,
                                  String dataClassification) {

        public CrossPluginRead {
            columns = columns == null ? List.of() : List.copyOf(columns);
        }

        public boolean export(String ownerPluginKey) {
            return producer.equals(ownerPluginKey);
        }
    }

    /**
     * One declared cross-plugin write grant. Only the owning plugin's manifest
     * may declare it; the producer can write the entity but nothing outside
     * {@code fields}. {@code purpose} is mandatory metadata so every grant is
     * auditable without reading code.
     */
    public record CrossPluginWrite(String producer,
                                   String entity,
                                   List<String> fields,
                                   String version,
                                   String purpose) {

        public CrossPluginWrite {
            fields = fields == null ? List.of() : List.copyOf(fields);
        }
    }

    public record Entity(String name, String table, Set<String> fields,
                         Map<String, Relation> relations, boolean tenantScoped) {}

    public record Relation(String name, String targetPlugin, String targetEntity,
                           String type, String localField, String targetField) {}

    public PluginQueryDescriptor requireQuery(String queryId) {
        PluginQueryDescriptor query = queries.get(queryId);
        if (query == null) {
            throw new PluginDataException(PluginDataException.Code.QUERY_NOT_FOUND,
                    "PLUGIN_DATA_QUERY_NOT_ALLOWED");
        }
        return query;
    }

    public Entity requireEntity(String name) {
        Entity entity = entities.get(name);
        if (entity == null) {
            throw new PluginDataException(PluginDataException.Code.QUERY_NOT_FOUND,
                    "PLUGIN_DATA_ENTITY_NOT_ALLOWED");
        }
        return entity;
    }

    /**
     * Resolves a declared cross-plugin contract or fails closed. Callers must
     * not fall back to a raw producer table when the contract is absent.
     */
    public CrossPluginRead requireCrossPluginRead(String producer, String contract, String version) {
        for (CrossPluginRead read : crossPluginReads) {
            if (read.producer().equals(producer)
                    && read.contract().equals(contract)
                    && read.version().equals(version)) {
                return read;
            }
        }
        throw contractMissing("contract " + producer + "/" + contract + "@" + version
                + " is not declared in cross_plugin_reads");
    }

    /**
     * Resolves a declared write grant or fails closed. A missing entry must be
     * treated as "producer is not allowed", never as "all fields allowed".
     */
    public CrossPluginWrite requireCrossPluginWrite(String producer, String entity) {
        for (CrossPluginWrite write : crossPluginWrites) {
            if (write.producer().equals(producer) && write.entity().equals(entity)) {
                return write;
            }
        }
        throw writeContractMissing("producer " + producer + " has no cross_plugin_writes entry for "
                + entity);
    }

    public static PluginManifest parse(String pluginKey, String version, JsonNode manifest) {
        if (manifest == null || !manifest.isObject()) {
            throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                    "PLUGIN_DATA_MANIFEST_INVALID");
        }
        String schemaVersion = manifest.path("schema_version").asText(SCHEMA_VERSION_LEGACY);
        if (!SUPPORTED_SCHEMA_VERSIONS.contains(schemaVersion)) {
            throw invalidManifest("unsupported schema_version " + schemaVersion
                    + "; supported are " + SUPPORTED_SCHEMA_VERSIONS);
        }
        Map<String, MutableEntity> mutableEntities = new LinkedHashMap<>();
        for (JsonNode node : manifest.path("entities")) {
            String name = node.path("name").asText("");
            String table = node.path("table").asText("");
            if (name.isBlank() || table.isBlank()) {
                continue;
            }
            Set<String> fields = new LinkedHashSet<>();
            // System columns are present on every plugin table; manifest 2.0
            // only declares business fields.
            fields.add("id");
            fields.add("created_at");
            node.path("public_fields").forEach(field -> {
                if (field.isTextual()) {
                    fields.add(field.asText());
                }
            });
            for (JsonNode fieldNode : node.path("fields")) {
                String fieldName = fieldNode.path("name").asText("");
                if (!fieldName.isBlank()) {
                    fields.add(fieldName);
                }
            }
            boolean tenantScoped = !"SYSTEM".equalsIgnoreCase(node.path("storage_scope").asText("TENANT"));
            MutableEntity entity = new MutableEntity(name, table, fields, tenantScoped);
            for (JsonNode relationNode : node.path("relations")) {
                Relation relation = relation(pluginKey, relationNode);
                if (relation != null) {
                    entity.relations.put(relation.name(), relation);
                }
            }
            mutableEntities.put(name, entity);
        }

        for (JsonNode relationNode : manifest.path("relations")) {
            String owner = relationNode.path("owner_entity").asText("");
            MutableEntity entity = mutableEntities.get(owner);
            if (entity == null) {
                continue;
            }
            Relation relation = relation(pluginKey, relationNode);
            if (relation != null) {
                entity.relations.put(relation.name(), relation);
            }
        }

        Map<String, Entity> entities = new LinkedHashMap<>();
        for (MutableEntity entity : mutableEntities.values()) {
            entities.put(entity.name, new Entity(entity.name, entity.table,
                    Set.copyOf(entity.fields), Map.copyOf(entity.relations), entity.tenantScoped));
        }
        Map<String, PluginQueryDescriptor> queries = new LinkedHashMap<>();
        for (JsonNode queryNode : manifest.path("queries")) {
            PluginQueryDescriptor query = PluginQueryDescriptor.parse(queryNode);
            queries.put(query.id(), query);
        }
        Map<String, Entity> immutableEntities = Map.copyOf(entities);
        return new PluginManifest(pluginKey, version, schemaVersion, immutableEntities,
                Map.copyOf(queries), database(manifest), crossPluginReads(pluginKey, manifest),
                crossPluginWrites(immutableEntities, manifest));
    }

    private static Relation relation(String pluginKey, JsonNode node) {
        String relationName = node.path("name").asText("");
        String target = node.path("target").asText("");
        String targetEntity = node.path("target_entity").asText("");
        String targetPlugin = node.path("target_plugin").asText("");
        if (relationName.isBlank()) {
            return null;
        }
        if (!target.isBlank()) {
            if (target.startsWith("self.")) {
                targetPlugin = pluginKey;
                targetEntity = target.substring("self.".length());
            } else if (target.startsWith("core.")) {
                targetPlugin = "core";
                targetEntity = target.substring("core.".length());
            } else if (target.startsWith("plugin:")) {
                String value = target.substring("plugin:".length());
                int dot = value.indexOf('.');
                targetPlugin = dot > 0 ? value.substring(0, dot) : value;
                targetEntity = dot > 0 ? value.substring(dot + 1) : "";
            }
        }
        if (targetEntity.isBlank()) {
            return null;
        }
        String localField = node.path("local_field").asText(relationName + "_id");
        return new Relation(relationName, targetPlugin.isBlank() ? pluginKey : targetPlugin,
                targetEntity, node.path("type").asText("many_to_one"), localField,
                node.path("target_field").asText("id"));
    }

    /**
     * Parses the optional {@code database} block. Absent means a legacy 2.0
     * plugin with GATEWAY access; present values are validated fail-closed so a
     * typo cannot silently open a direct path.
     */
    private static Database database(JsonNode manifest) {
        JsonNode node = manifest.path("database");
        if (node.isMissingNode() || node.isNull()) {
            return Database.defaults();
        }
        if (!node.isObject()) {
            throw invalidManifest("database must be an object");
        }
        String access = text(node, "access", "GATEWAY").toUpperCase(Locale.ROOT);
        if (!DATABASE_ACCESS.contains(access)) {
            throw invalidManifest("database.access must be DIRECT or GATEWAY");
        }
        String schema = text(node, "schema", "TENANT_PLUGIN").toUpperCase(Locale.ROOT);
        if (!"TENANT_PLUGIN".equals(schema)) {
            throw invalidManifest("database.schema must be TENANT_PLUGIN");
        }
        String runtimeRole = text(node, "runtime_role", "TENANT_PLUGIN").toUpperCase(Locale.ROOT);
        if (!"TENANT_PLUGIN".equals(runtimeRole)) {
            throw invalidManifest("database.runtime_role must be TENANT_PLUGIN");
        }
        String contractVersion = text(node, "contract_version", "1.0");
        if (!SUPPORTED_CONTRACT_VERSIONS.contains(contractVersion)) {
            throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                    "PLUGIN_DB_CONTRACT_UNSUPPORTED: database.contract_version "
                            + contractVersion + " is not supported");
        }
        int maxPoolSize = boundedInt(node, "max_pool_size", 5, 1, 100);
        int statementTimeoutMs = boundedInt(node, "statement_timeout_ms", 3000, 1, 600000);
        int maxRows = boundedInt(node, "max_rows", 1000, 1, 1000000);
        String readReplica = text(node, "read_replica", "CONTROLLED").toUpperCase(Locale.ROOT);
        if (!READ_REPLICA_MODES.contains(readReplica)) {
            throw invalidManifest("database.read_replica must be CONTROLLED or DISABLED");
        }
        return new Database(access, schema, runtimeRole, contractVersion, maxPoolSize,
                statementTimeoutMs, maxRows, readReplica);
    }

    /**
     * Parses and validates the optional {@code cross_plugin_reads} allowlist.
     * Missing producer/contract/view/columns/version or an unsupported version
     * raises {@code PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING}; there is no implicit
     * grant to a producer table.
     */
    private static List<CrossPluginRead> crossPluginReads(String pluginKey, JsonNode manifest) {
        JsonNode node = manifest.path("cross_plugin_reads");
        if (node.isMissingNode() || node.isNull()) {
            return List.of();
        }
        if (!node.isArray()) {
            throw contractMissing("cross_plugin_reads must be an array");
        }
        List<CrossPluginRead> reads = new ArrayList<>();
        Set<String> unique = new HashSet<>();
        for (JsonNode entry : node) {
            if (!entry.isObject()) {
                throw contractMissing("cross_plugin_reads entry must be an object");
            }
            String producer = requiredContractText(entry, "producer", "cross_plugin_reads");
            if ("core".equals(producer) || !PLUGIN_KEY_PATTERN.matcher(producer).matches()) {
                throw contractMissing("cross_plugin_reads.producer is not a plugin key: " + producer);
            }
            String contract = requiredContractText(entry, "contract", producer);
            if (!CONTRACT_PATTERN.matcher(contract).matches()) {
                throw contractMissing("cross_plugin_reads.contract is invalid: " + contract);
            }
            String view = requiredContractText(entry, "view", producer + "/" + contract);
            if (!VIEW_PATTERN.matcher(view).matches()) {
                throw contractMissing("cross_plugin_reads.view must match api_<name>_v: " + view);
            }
            String version = requiredContractText(entry, "version", producer + "/" + contract);
            if (!SUPPORTED_CONTRACT_VERSIONS.contains(version)) {
                throw contractMissing("cross_plugin_reads.version " + version
                        + " is not supported for " + producer + "/" + contract);
            }
            List<String> columns = contractColumns(entry, producer + "/" + contract);
            String purpose = optionalText(entry, "purpose");
            String classification = optionalText(entry, "data_classification");
            if (classification == null) {
                classification = "INTERNAL";
            } else {
                classification = classification.toUpperCase(Locale.ROOT);
                if (!DATA_CLASSIFICATIONS.contains(classification)) {
                    throw contractMissing("cross_plugin_reads.data_classification "
                            + classification + " is invalid for " + producer + "/" + contract);
                }
            }
            String key = producer + "/" + contract;
            if (!unique.add(key)) {
                throw contractMissing("duplicate cross_plugin_reads contract " + key);
            }
            reads.add(new CrossPluginRead(producer, contract, view, columns, version, purpose,
                    classification));
        }
        return List.copyOf(reads);
    }

    private static List<String> contractColumns(JsonNode entry, String contractRef) {
        JsonNode columns = entry.path("columns");
        if (!columns.isArray() || columns.isEmpty()) {
            throw contractMissing("cross_plugin_reads.columns is required for " + contractRef);
        }
        Set<String> unique = new LinkedHashSet<>();
        for (JsonNode column : columns) {
            String name = column.isTextual() ? column.asText("").trim() : "";
            if (name.isBlank() || "*".equals(name) || !COLUMN_PATTERN.matcher(name).matches()) {
                throw contractMissing("cross_plugin_reads.columns has an invalid column '"
                        + name + "' for " + contractRef);
            }
            if (!unique.add(name)) {
                throw contractMissing("cross_plugin_reads.columns has duplicate column '"
                        + name + "' for " + contractRef);
            }
        }
        return List.copyOf(unique);
    }

    /**
     * Parses and validates the optional {@code cross_plugin_writes} allowlist.
     * Every entry must name a declared TENANT-scoped entity and a non-empty
     * subset of its public fields; wildcards, {@code tenant_id} and unknown
     * fields fail closed. Duplicate {@code (producer, entity)} pairs are
     * rejected. An absent block returns an empty list (deny by default).
     */
    private static List<CrossPluginWrite> crossPluginWrites(Map<String, Entity> entities,
                                                             JsonNode manifest) {
        JsonNode node = manifest.path("cross_plugin_writes");
        if (node.isMissingNode() || node.isNull()) {
            return List.of();
        }
        if (!node.isArray()) {
            throw writeContractMissing("cross_plugin_writes must be an array");
        }
        List<CrossPluginWrite> writes = new ArrayList<>();
        Set<String> unique = new HashSet<>();
        for (JsonNode entry : node) {
            if (!entry.isObject()) {
                throw writeContractMissing("cross_plugin_writes entry must be an object");
            }
            String producer = requiredWriteText(entry, "producer");
            if ("core".equals(producer) || !PLUGIN_KEY_PATTERN.matcher(producer).matches()) {
                throw writeContractMissing("cross_plugin_writes.producer is not a plugin key: "
                        + producer);
            }
            String entityName = requiredWriteText(entry, "entity");
            Entity entity = entities.get(entityName);
            if (entity == null) {
                throw writeContractMissing("cross_plugin_writes.entity " + entityName
                        + " is not declared in entities");
            }
            if (!entity.tenantScoped()) {
                throw writeContractMissing("cross_plugin_writes.entity " + entityName
                        + " must be TENANT-scoped");
            }
            List<String> fields = writeFields(entry, entity, producer + "/" + entityName);
            String version = requiredWriteText(entry, "version");
            if (!SUPPORTED_CONTRACT_VERSIONS.contains(version)) {
                throw writeContractMissing("cross_plugin_writes.version " + version
                        + " is not supported for " + producer + "/" + entityName);
            }
            String purpose = requiredWriteText(entry, "purpose");
            if (purpose.length() > 120) {
                throw writeContractMissing("cross_plugin_writes.purpose is too long for "
                        + producer + "/" + entityName);
            }
            String key = producer + "/" + entityName;
            if (!unique.add(key)) {
                throw writeContractMissing("duplicate cross_plugin_writes entry " + key);
            }
            writes.add(new CrossPluginWrite(producer, entityName, fields, version, purpose));
        }
        return List.copyOf(writes);
    }

    private static List<String> writeFields(JsonNode entry, Entity entity, String ref) {
        JsonNode fields = entry.path("fields");
        if (!fields.isArray() || fields.isEmpty()) {
            throw writeContractMissing("cross_plugin_writes.fields is required for " + ref);
        }
        Set<String> unique = new LinkedHashSet<>();
        for (JsonNode field : fields) {
            String name = field.isTextual() ? field.asText("").trim() : "";
            if (name.isBlank() || "*".equals(name) || "tenant_id".equals(name)
                    || !COLUMN_PATTERN.matcher(name).matches()) {
                throw writeContractMissing("cross_plugin_writes.fields has an invalid field '"
                        + name + "' for " + ref);
            }
            if (!entity.fields().contains(name)) {
                throw writeContractMissing("cross_plugin_writes.fields field '" + name
                        + "' is not public on " + entity.name());
            }
            if (!unique.add(name)) {
                throw writeContractMissing("cross_plugin_writes.fields has duplicate field '"
                        + name + "' for " + ref);
            }
        }
        return List.copyOf(unique);
    }

    private static String requiredWriteText(JsonNode entry, String field) {
        JsonNode value = entry.path(field);
        if (!value.isTextual() || value.asText("").isBlank()) {
            throw writeContractMissing("cross_plugin_writes." + field + " is required");
        }
        return value.asText().trim();
    }

    private static PluginDataException writeContractMissing(String detail) {
        return new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                CROSS_PLUGIN_WRITE_CONTRACT_MISSING + ": " + detail);
    }

    private static String requiredContractText(JsonNode entry, String field, String contractRef) {
        JsonNode value = entry.path(field);
        if (!value.isTextual() || value.asText("").isBlank()) {
            throw contractMissing("cross_plugin_reads." + field + " is required for " + contractRef);
        }
        return value.asText().trim();
    }

    private static String optionalText(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isTextual() && !value.asText("").isBlank() ? value.asText().trim() : null;
    }

    private static String text(JsonNode node, String field, String defaultValue) {
        JsonNode value = node.path(field);
        return value.isTextual() && !value.asText("").isBlank()
                ? value.asText().trim() : defaultValue;
    }

    private static int boundedInt(JsonNode node, String field, int defaultValue, int min, int max) {
        JsonNode value = node.path(field);
        int parsed = value.isMissingNode() || value.isNull() ? defaultValue : value.asInt(defaultValue);
        if (parsed < min || parsed > max) {
            throw invalidManifest("database." + field + " must be between " + min + " and " + max);
        }
        return parsed;
    }

    private static PluginDataException invalidManifest(String detail) {
        return new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                "PLUGIN_DATA_MANIFEST_INVALID: " + detail);
    }

    private static PluginDataException contractMissing(String detail) {
        return new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                CROSS_PLUGIN_CONTRACT_MISSING + ": " + detail);
    }

    private static final class MutableEntity {
        private final String name;
        private final String table;
        private final Set<String> fields;
        private final Map<String, Relation> relations = new LinkedHashMap<>();
        private final boolean tenantScoped;

        private MutableEntity(String name, String table, Set<String> fields, boolean tenantScoped) {
            this.name = name;
            this.table = table;
            this.fields = fields;
            this.tenantScoped = tenantScoped;
        }
    }
}
