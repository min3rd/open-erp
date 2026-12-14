package com.vn9melody.openerp.modules.plugin.db.view;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Code-owned allowlist of cross-plugin read contracts (DES-DB-S21-001 0.12
 * sections 7.4 and 7.7, ADR-S21-001 0.9 section 2.6.2, CONF-S21-001 1.3 A2).
 * A plugin may never obtain a contract view that is not declared here, and only
 * the listed consumers may receive the grant.
 *
 * <p>Every contract lists explicit source-to-view column projections (no
 * {@code SELECT *}), an explicit {@link TenantScope}, and an explicit
 * {@link DataClassification}. Adding or widening a contract is a reviewed code
 * change, never an arbitrary runtime manifest input.</p>
 */
public final class PluginDbContractCatalog {

    /**
     * Row-scoping predicate for a contract view.
     *
     * <ul>
     *   <li>{@link #TENANT_ONLY}: {@code s.tenant_id = public.op_plugin_tenant()}</li>
     *   <li>{@link #TENANT_OR_SYSTEM}: fail-closed S-37 predicate
     *       {@code public.op_plugin_tenant() IS NOT NULL AND (s.tenant_id IS NULL OR s.tenant_id = public.op_plugin_tenant())}</li>
     * </ul>
     */
    public enum TenantScope {
        TENANT_ONLY,
        TENANT_OR_SYSTEM
    }

    /** Data sensitivity classification for a contract view (CONF-S21-001 1.3 A2). */
    public enum DataClassification {
        NON_PII,
        PII
    }

    /**
     * One allowlisted cross-plugin contract view.
     *
     * @param contractName stable canonical contract name, e.g. {@code employee.identity}
     * @param contractVersion contract version, e.g. {@code 1.0}
     * @param producerPlugin producer plugin key, e.g. {@code employee}, {@code org-structure}
     * @param viewName view name inside the producer schema, e.g.
     *                 {@code api_employee_identity_v}
     * @param sourceTable producer source table (unqualified)
     * @param columns ordered source column to view column mapping (explicit allowlist)
     * @param consumers plugins allowed to consume the view
     * @param tenantScope row-filtering scope ({@link TenantScope#TENANT_ONLY} or
     *                    {@link TenantScope#TENANT_OR_SYSTEM})
     * @param dataClassification sensitivity classification ({@link DataClassification#NON_PII}
     *                           or {@link DataClassification#PII})
     */
    public record ContractSpec(String contractName, String contractVersion,
                               String producerPlugin, String viewName, String sourceTable,
                               Map<String, String> columns, Set<String> consumers,
                               TenantScope tenantScope, DataClassification dataClassification) {

        public ContractSpec {
            // Keep declaration order: the view column list and the source
            // GRANT column list are generated from this map.
            columns = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(columns));
            consumers = Set.copyOf(consumers);
            if (tenantScope == null) {
                throw new IllegalArgumentException("tenantScope is required");
            }
            if (dataClassification == null) {
                throw new IllegalArgumentException("dataClassification is required");
            }
        }

        /**
         * Source columns granted to {@code openerp_meta}: {@code tenant_id}
         * plus the allowlist columns, deduplicated so {@code TENANT_OR_SYSTEM}
         * views that expose {@code tenant_id} never generate duplicate columns
         * in {@code GRANT SELECT (...)}.
         */
        public List<String> sourceColumns() {
            Set<String> source = new LinkedHashSet<>();
            source.add("tenant_id");
            source.addAll(columns.keySet());
            return List.copyOf(source);
        }

        /** Columns exposed by the view, in declaration order. */
        public List<String> viewColumns() {
            return List.copyOf(columns.values());
        }

        public boolean allowsConsumer(String consumerPlugin) {
            return consumers.contains(normalize(consumerPlugin));
        }
    }

    private static final String VERSION = "1.0";

    private static final Map<String, ContractSpec> SPECS;

    static {
        Map<String, ContractSpec> specs = new LinkedHashMap<>();
        register(specs, new ContractSpec(
                "employee.identity", VERSION, "employee", "api_employee_identity_v",
                "plg_employee_profiles",
                columns(
                        "id", "employee_id",
                        "employee_code", "employee_code",
                        "full_name", "full_name",
                        "user_id", "user_id",
                        "status", "status",
                        "employee_type", "employee_type",
                        "exit_date", "exit_date",
                        "updated_at", "updated_at"),
                Set.of("attendance"),
                TenantScope.TENANT_ONLY,
                DataClassification.NON_PII));
        register(specs, new ContractSpec(
                "employee.assignment", VERSION, "employee", "api_employee_assignment_v",
                "plg_employee_assignments",
                columns(
                        "id", "id",
                        "employee_id", "employee_id",
                        "branch_id", "branch_id",
                        "department_id", "department_id",
                        "job_title", "job_title",
                        "manager_employee_id", "manager_employee_id",
                        "is_primary", "is_primary",
                        "valid_from", "valid_from",
                        "valid_to", "valid_to",
                        "status", "status",
                        "updated_at", "updated_at"),
                Set.of("attendance", "document-template"),
                TenantScope.TENANT_ONLY,
                DataClassification.NON_PII));
        register(specs, new ContractSpec(
                "employee.profile", VERSION, "employee", "api_employee_profile_v",
                "plg_employee_profiles",
                columns(
                        "id", "id",
                        "employee_code", "employee_code",
                        "user_id", "user_id",
                        "status", "status",
                        "employee_type", "employee_type",
                        "full_name", "full_name",
                        "date_of_birth", "date_of_birth",
                        "gender", "gender",
                        "nationality", "nationality",
                        "marital_status", "marital_status",
                        "national_id", "national_id",
                        "national_id_issue_date", "national_id_issue_date",
                        "national_id_issue_place", "national_id_issue_place",
                        "tax_code", "tax_code",
                        "social_insurance_no", "social_insurance_no",
                        "health_insurance_no", "health_insurance_no",
                        "personal_email", "personal_email",
                        "work_email", "work_email",
                        "phone", "phone",
                        "current_address", "current_address",
                        "permanent_address", "permanent_address",
                        "emergency_contact_name", "emergency_contact_name",
                        "emergency_contact_relationship", "emergency_contact_relationship",
                        "emergency_contact_phone", "emergency_contact_phone",
                        "education_level", "education_level",
                        "school", "school",
                        "major", "major",
                        "graduation_year", "graduation_year",
                        "exit_date", "exit_date",
                        "exit_reason", "exit_reason",
                        "created_at", "created_at",
                        "updated_at", "updated_at"),
                Set.of("document-template"),
                TenantScope.TENANT_ONLY,
                DataClassification.PII));
        register(specs, new ContractSpec(
                "form.response", VERSION, "form", "api_form_response_v",
                "plg_form_responses",
                columns(
                        "id", "id",
                        "form_id", "form_id",
                        "form_version", "form_version",
                        "status", "status",
                        "responder_email", "responder_email",
                        "submitted_by_user_id", "submitted_by_user_id",
                        "submitted_at", "submitted_at",
                        "answers", "answers",
                        "entity_write_status", "entity_write_status",
                        "entity_write_error", "entity_write_error",
                        "entity_write_event_id", "entity_write_event_id"),
                Set.of("document-template"),
                TenantScope.TENANT_ONLY,
                DataClassification.PII));
        register(specs, new ContractSpec(
                "form.file", VERSION, "form", "api_form_file_v",
                "plg_form_files",
                columns(
                        "id", "id",
                        "form_id", "form_id",
                        "response_id", "response_id",
                        "storage_key", "storage_key",
                        "original_name", "original_name",
                        "content_type", "content_type",
                        "size_bytes", "size_bytes",
                        "scan_status", "scan_status",
                        "created_at", "created_at"),
                Set.of("document-template"),
                TenantScope.TENANT_ONLY,
                DataClassification.NON_PII));
        register(specs, new ContractSpec(
                "catalog.type", VERSION, "catalog", "api_catalog_type_v",
                "catalog_types",
                columns(
                        "id", "id",
                        "tenant_id", "tenant_id",
                        "code", "code",
                        "name_key", "name_key",
                        "description_key", "description_key",
                        "hierarchy_mode", "hierarchy_mode",
                        "allowed_relations", "allowed_relations",
                        "allowed_parent_types", "allowed_parent_types",
                        "max_depth", "max_depth",
                        "min_parents", "min_parents",
                        "allow_free_text", "allow_free_text",
                        "versioned", "versioned",
                        "effective_dated", "effective_dated",
                        "attributes_schema", "attributes_schema",
                        "status", "status",
                        "created_at", "created_at",
                        "updated_at", "updated_at",
                        "system_type_id", "system_type_id"),
                Set.of("form"),
                TenantScope.TENANT_OR_SYSTEM,
                DataClassification.NON_PII));
        register(specs, new ContractSpec(
                "catalog.item", VERSION, "catalog", "api_catalog_item_v",
                "catalog_items",
                columns(
                        "id", "id",
                        "tenant_id", "tenant_id",
                        "type_id", "type_id",
                        "version_group_id", "version_group_id",
                        "version", "version",
                        "code", "code",
                        "name", "name",
                        "name_en", "name_en",
                        "description", "description",
                        "attributes", "attributes",
                        "sort_order", "sort_order",
                        "status", "status",
                        "valid_from", "valid_from",
                        "valid_to", "valid_to",
                        "supersedes_item_id", "supersedes_item_id",
                        "system_item_id", "system_item_id",
                        "created_at", "created_at",
                        "updated_at", "updated_at"),
                Set.of("form"),
                TenantScope.TENANT_OR_SYSTEM,
                DataClassification.NON_PII));
        register(specs, new ContractSpec(
                "organization.branch", VERSION, "org-structure", "api_org_branch_v",
                "plg_organization_branches",
                columns(
                        "id", "id",
                        "code", "code",
                        "name", "name",
                        "phone", "phone",
                        "address", "address",
                        "is_default", "is_default",
                        "status", "status",
                        "created_at", "created_at",
                        "updated_at", "updated_at"),
                Set.of("attendance", "document-template"),
                TenantScope.TENANT_ONLY,
                DataClassification.NON_PII));
        register(specs, new ContractSpec(
                "organization.department", VERSION, "org-structure", "api_org_department_v",
                "plg_organization_departments",
                columns(
                        "id", "id",
                        "branch_id", "branch_id",
                        "parent_id", "parent_id",
                        "code", "code",
                        "name", "name",
                        "manager_user_id", "manager_user_id",
                        "status", "status",
                        "created_at", "created_at",
                        "updated_at", "updated_at"),
                Set.of("attendance"),
                TenantScope.TENANT_ONLY,
                DataClassification.NON_PII));
        register(specs, new ContractSpec(
                "workflow.instance", VERSION, "workflow", "api_workflow_instance_v",
                "plg_workflow_instances",
                columns(
                        "id", "id",
                        "definition_id", "definition_id",
                        "definition_version", "definition_version",
                        "status", "status",
                        "outcome", "outcome",
                        "trigger_type", "trigger_type",
                        "source_ref", "source_ref",
                        "initiated_by", "initiated_by",
                        "created_at", "created_at",
                        "completed_at", "completed_at"),
                Set.of("document-template"),
                TenantScope.TENANT_ONLY,
                DataClassification.NON_PII));
        SPECS = Map.copyOf(specs);
    }

    private PluginDbContractCatalog() {}

    public static Optional<ContractSpec> find(String contractName, String contractVersion) {
        if (contractName == null || contractVersion == null) {
            return Optional.empty();
        }
        ContractSpec spec = SPECS.get(key(contractName, contractVersion));
        return Optional.ofNullable(spec);
    }

    public static Optional<ContractSpec> findByViewName(String viewName) {
        if (viewName == null || viewName.isBlank()) {
            return Optional.empty();
        }
        String normalized = normalize(viewName);
        for (ContractSpec spec : SPECS.values()) {
            if (spec.viewName().equals(normalized)) {
                return Optional.of(spec);
            }
        }
        return Optional.empty();
    }

    public static List<ContractSpec> all() {
        return List.copyOf(SPECS.values());
    }

    private static void register(Map<String, ContractSpec> specs, ContractSpec spec) {
        ContractSpec previous = specs.put(key(spec.contractName(), spec.contractVersion()), spec);
        if (previous != null) {
            throw new IllegalStateException("Duplicate contract allowlist entry: "
                    + spec.contractName() + "@" + spec.contractVersion());
        }
    }

    private static String key(String contractName, String contractVersion) {
        return contractName.trim().toLowerCase(Locale.ROOT) + "@"
                + contractVersion.trim().toLowerCase(Locale.ROOT);
    }

    private static Map<String, String> columns(String... columnPairs) {
        if (columnPairs.length % 2 != 0) {
            throw new IllegalArgumentException("Column allowlist must be source/view pairs");
        }
        Map<String, String> columns = new LinkedHashMap<>();
        for (int index = 0; index < columnPairs.length; index += 2) {
            columns.put(columnPairs[index], columnPairs[index + 1]);
        }
        return columns;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
