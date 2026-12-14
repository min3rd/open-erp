package com.vn9melody.openerp.modules.plugin.db.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractCatalog.ContractSpec;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractCatalog.DataClassification;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractCatalog.TenantScope;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * TASK-627 / DES-DB-S21-001 0.12 §7.4 & §7.7 + REV-S21-001 1.6 S-37 verification
 * on real PostgreSQL 16 (no H2/mock): covers {@code V-DB-627-01..06} across all
 * 10 cross-plugin contract views, PII allowlists, S-37 fail-closed system-row
 * scoping, legacy draft cleanup and 42P16-safe view upgrades with multi-consumer
 * re-grant.
 */
@QuarkusTest
public class PluginDbContractViewTask627Test {

    private static final String VERSION = "1.0";

    @Inject
    PluginDbContractViewService contractViewService;

    @Inject
    TenantDatasourceService datasourceService;

    private UUID tenantA;
    private UUID tenantB;
    private String tenantA8;
    private String tenantB8;
    private final List<String> roles = new ArrayList<>();
    private final List<String> schemas = new ArrayList<>();

    @BeforeEach
    void setUp() {
        tenantA = UUID.randomUUID();
        tenantB = UUID.randomUUID();
        tenantA8 = tenantA.toString().replace("-", "").substring(0, 8);
        tenantB8 = tenantB.toString().replace("-", "").substring(0, 8);
    }

    @AfterEach
    void tearDown() {
        for (String schema : schemas) {
            quietly("DROP SCHEMA IF EXISTS " + quote(schema) + " CASCADE");
        }
        for (String role : roles) {
            quietly("DROP ROLE IF EXISTS " + quote(role));
        }
        Set<String> readers = new HashSet<>();
        for (String schema : schemas) {
            readers.add(readerRole(schema));
            quietly("REVOKE " + quote(schema + "_owner") + " FROM openerp_migrator");
            quietly("DROP ROLE IF EXISTS " + quote(schema + "_owner"));
            quietly("DROP ROLE IF EXISTS " + quote(schema + "_backup"));
            quietly("DROP ROLE IF EXISTS " + quote(schema + "_app"));
        }
        for (String reader : readers) {
            quietly("REVOKE ALL ON core_read.user_scope_v, core_read.user_manager_edge_v,"
                    + " core_read.department_closure_v FROM " + quote(reader));
            quietly("REVOKE EXECUTE ON FUNCTION public.op_plugin_tenant() FROM " + quote(reader));
            quietly("REVOKE USAGE ON SCHEMA core_read FROM " + quote(reader));
            quietly("DROP ROLE IF EXISTS " + quote(reader));
        }
        quietly("DELETE FROM core_meta.plugin_cross_plugin_grant WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
        quietly("DELETE FROM core_meta.plugin_db_audit WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
        quietly("DELETE FROM core_meta.plugin_db_role_binding WHERE tenant_id IN ('"
                + tenantA + "','" + tenantB + "')");
    }

    @Test
    void catalogDeclaresTenContractViewsWithDeduplicatedSourceColumns() {
        List<ContractSpec> all = PluginDbContractCatalog.all();
        assertEquals(10, all.size(), "DES-DB 0.12 §7.4 defines exactly 10 contract views");
        assertTrue(PluginDbContractCatalog.find("employee.document", VERSION).isEmpty(),
                "Legacy draft employee.document must be replaced by employee.profile");

        Map<String, Integer> expectedCounts = Map.of(
                "api_employee_identity_v", 8,
                "api_employee_assignment_v", 11,
                "api_employee_profile_v", 32,
                "api_form_response_v", 11,
                "api_form_file_v", 9,
                "api_catalog_type_v", 18,
                "api_catalog_item_v", 18,
                "api_org_branch_v", 9,
                "api_org_department_v", 9,
                "api_workflow_instance_v", 10);
        for (ContractSpec spec : all) {
            assertEquals(expectedCounts.get(spec.viewName()), spec.viewColumns().size(),
                    "Unexpected column count for " + spec.viewName());
            List<String> sourceCols = spec.sourceColumns();
            assertEquals(sourceCols.size(), new HashSet<>(sourceCols).size(),
                    "sourceColumns() must be deduplicated for " + spec.viewName());
            assertTrue(sourceCols.contains("tenant_id"),
                    "sourceColumns() must always include tenant_id for " + spec.viewName());
        }

        ContractSpec catType = PluginDbContractCatalog.find("catalog.type", VERSION).orElseThrow();
        assertEquals(TenantScope.TENANT_OR_SYSTEM, catType.tenantScope());
        assertEquals(DataClassification.NON_PII, catType.dataClassification());

        ContractSpec catItem = PluginDbContractCatalog.find("catalog.item", VERSION).orElseThrow();
        assertEquals(TenantScope.TENANT_OR_SYSTEM, catItem.tenantScope());
        assertEquals(DataClassification.NON_PII, catItem.dataClassification());

        ContractSpec empProfile = PluginDbContractCatalog.find("employee.profile", VERSION)
                .orElseThrow();
        assertEquals(TenantScope.TENANT_ONLY, empProfile.tenantScope());
        assertEquals(DataClassification.PII, empProfile.dataClassification());
        assertEquals(Set.of("document-template"), empProfile.consumers());

        ContractSpec formResp = PluginDbContractCatalog.find("form.response", VERSION).orElseThrow();
        assertEquals(TenantScope.TENANT_ONLY, formResp.tenantScope());
        assertEquals(DataClassification.PII, formResp.dataClassification());
        assertEquals(Set.of("document-template"), formResp.consumers());
    }

    @Test
    void vDb627_01_catalogTenantOrSystemViewsAndS37FailClosed() throws Exception {
        String catalogA = ensureSchema(tenantA, "catalog");
        String formA = ensureSchema(tenantA, "form");
        String formB = ensureSchema(tenantB, "form");
        String formRoleA = createDirectRole("pdb_" + tenantA8 + "_form_627_1", tenantA, "form",
                formA);
        String formRoleB = createDirectRole("pdb_" + tenantB8 + "_form_627_1", tenantB, "form",
                formB);
        String rogueRole = createUnboundRole("pdb_" + tenantA8 + "_form_rogue_627", formA);

        createCatalogSources(catalogA);

        contractViewService.bootstrapProducerSource(tenantA, "catalog", "catalog.type", VERSION,
                "trace-627-01-bt");
        contractViewService.bootstrapProducerSource(tenantA, "catalog", "catalog.item", VERSION,
                "trace-627-01-bi");
        contractViewService.provision(tenantA, "form", "catalog.type", VERSION, "trace-627-01-pt");
        contractViewService.provision(tenantA, "form", "catalog.item", VERSION, "trace-627-01-pi");

        List<String> typeColumns = informationSchemaColumns(catalogA, "api_catalog_type_v");
        assertEquals(List.of(
                "id", "tenant_id", "code", "name_key", "description_key", "hierarchy_mode",
                "allowed_relations", "allowed_parent_types", "max_depth", "min_parents",
                "allow_free_text", "versioned", "effective_dated", "attributes_schema",
                "status", "created_at", "updated_at", "system_type_id"), typeColumns);

        List<String> itemColumns = informationSchemaColumns(catalogA, "api_catalog_item_v");
        assertEquals(List.of(
                "id", "tenant_id", "type_id", "version_group_id", "version", "code", "name",
                "name_en", "description", "attributes", "sort_order", "status", "valid_from",
                "valid_to", "supersedes_item_id", "system_item_id", "created_at", "updated_at"),
                itemColumns);
        assertFalse(itemColumns.contains("created_by"));
        assertFalse(itemColumns.contains("updated_by"));

        // Tenant A form consumer sees system rows (tenant_id IS NULL) + tenant A rows, 0 tenant B.
        assertEquals(2, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_type_v"));
        assertEquals(1, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_type_v WHERE tenant_id IS NULL"));
        assertEquals(1, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_type_v WHERE tenant_id = '" + tenantA + "'"));
        assertEquals(0, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_type_v WHERE tenant_id = '" + tenantB + "'"));

        assertEquals(2, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_item_v"));
        assertEquals(1, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_item_v WHERE tenant_id IS NULL"));
        assertEquals(0, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_item_v WHERE tenant_id = '" + tenantB + "'"));

        // Spoofed GUC must not reveal tenant B rows.
        assertEquals(2, queryIntAs(formRoleA,
                "SET app.current_tenant_id = '" + tenantB + "'",
                "SELECT count(*) FROM " + catalogA + ".api_catalog_type_v"));
        assertEquals(0, queryIntAs(formRoleA,
                "SET app.current_tenant_id = '" + tenantB + "'",
                "SELECT count(*) FROM " + catalogA + ".api_catalog_item_v WHERE tenant_id = '"
                        + tenantB + "'"));

        // Base tables and cross-tenant schema remain denied.
        assertDenied(formRoleA, "SELECT * FROM " + catalogA + ".catalog_types");
        assertDenied(formRoleA, "SELECT * FROM " + catalogA + ".catalog_items");
        assertDenied(formRoleB, "SELECT * FROM " + catalogA + ".api_catalog_type_v");

        // REV-S21-001 1.6 S-37: rogue role (no binding -> op_plugin_tenant() IS NULL) gets 0 rows.
        assertEquals(0, queryIntAs(rogueRole, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_type_v"));
        assertEquals(0, queryIntAs(rogueRole, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_item_v"));

        // REV-S21-001 1.6 S-37: revoked binding -> op_plugin_tenant() IS NULL -> 0 rows (no system leak).
        exec("UPDATE core_meta.plugin_db_role_binding SET status = 'REVOKED' WHERE role_name = '"
                + formRoleA + "'");
        assertEquals(0, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_type_v"));
        assertEquals(0, queryIntAs(formRoleA, "SELECT count(*) FROM " + catalogA
                + ".api_catalog_item_v"));
    }

    @Test
    void vDb627_02_orgStructureBranchAndDepartmentViews() throws Exception {
        String orgA = ensureSchema(tenantA, "org-structure");
        assertEquals("tenant_" + tenantA8 + "_org_structure", orgA);
        String attendanceA = ensureSchema(tenantA, "attendance");
        String docTplA = ensureSchema(tenantA, "document-template");
        String attendanceB = ensureSchema(tenantB, "attendance");

        String attRoleA = createDirectRole("pdb_" + tenantA8 + "_att_627_2", tenantA, "attendance",
                attendanceA);
        String docRoleA = createDirectRole("pdb_" + tenantA8 + "_doc_627_2", tenantA,
                "document-template", docTplA);
        String attRoleB = createDirectRole("pdb_" + tenantB8 + "_att_627_2", tenantB, "attendance",
                attendanceB);

        createOrgSources(orgA);

        contractViewService.bootstrapProducerSource(tenantA, "org-structure",
                "organization.branch", VERSION, "trace-627-02-bb");
        contractViewService.bootstrapProducerSource(tenantA, "org-structure",
                "organization.department", VERSION, "trace-627-02-bd");
        contractViewService.provision(tenantA, "attendance", "organization.branch", VERSION,
                "trace-627-02-pb1");
        contractViewService.provision(tenantA, "document-template", "organization.branch", VERSION,
                "trace-627-02-pb2");
        contractViewService.provision(tenantA, "attendance", "organization.department", VERSION,
                "trace-627-02-pd");

        assertEquals(List.of(
                "id", "code", "name", "phone", "address", "is_default", "status",
                "created_at", "updated_at"),
                informationSchemaColumns(orgA, "api_org_branch_v"));
        assertEquals(List.of(
                "id", "branch_id", "parent_id", "code", "name", "manager_user_id",
                "status", "created_at", "updated_at"),
                informationSchemaColumns(orgA, "api_org_department_v"));

        assertEquals(1, queryIntAs(attRoleA, "SELECT count(*) FROM " + orgA + ".api_org_branch_v"));
        assertEquals("BR-A", queryStringAs(attRoleA,
                "SELECT code FROM " + orgA + ".api_org_branch_v"));
        assertEquals(1, queryIntAs(docRoleA, "SELECT count(*) FROM " + orgA + ".api_org_branch_v"));
        assertEquals(1, queryIntAs(attRoleA,
                "SELECT count(*) FROM " + orgA + ".api_org_department_v"));
        assertEquals("DEP-A", queryStringAs(attRoleA,
                "SELECT code FROM " + orgA + ".api_org_department_v"));

        // document-template is not an allowlisted consumer of organization.department.
        assertDenied(docRoleA, "SELECT * FROM " + orgA + ".api_org_department_v");
        ApiException denied = assertThrows(ApiException.class, () ->
                contractViewService.provision(tenantA, "document-template",
                        "organization.department", VERSION, "trace-627-02-deny"));
        assertEquals(403, denied.getStatusCode());

        // Base tables and cross-tenant access are denied.
        assertDenied(attRoleA, "SELECT * FROM " + orgA + ".plg_organization_branches");
        assertDenied(attRoleA, "SELECT * FROM " + orgA + ".plg_organization_departments");
        assertDenied(docRoleA, "SELECT * FROM " + orgA + ".plg_organization_branches");
        assertDenied(attRoleB, "SELECT * FROM " + orgA + ".api_org_branch_v");
    }

    @Test
    void vDb627_03_workflowInstanceViewExcludesContextAndIdempotencyKey() throws Exception {
        String wfA = ensureSchema(tenantA, "workflow");
        String docTplA = ensureSchema(tenantA, "document-template");
        String docTplB = ensureSchema(tenantB, "document-template");
        String docRoleA = createDirectRole("pdb_" + tenantA8 + "_doc_627_3", tenantA,
                "document-template", docTplA);
        String docRoleB = createDirectRole("pdb_" + tenantB8 + "_doc_627_3", tenantB,
                "document-template", docTplB);

        createWorkflowSource(wfA);

        contractViewService.bootstrapProducerSource(tenantA, "workflow", "workflow.instance",
                VERSION, "trace-627-03-b");
        contractViewService.provision(tenantA, "document-template", "workflow.instance", VERSION,
                "trace-627-03-p");

        List<String> columns = informationSchemaColumns(wfA, "api_workflow_instance_v");
        assertEquals(List.of(
                "id", "definition_id", "definition_version", "status", "outcome",
                "trigger_type", "source_ref", "initiated_by", "created_at", "completed_at"),
                columns);
        assertFalse(columns.contains("context"));
        assertFalse(columns.contains("idempotency_key"));
        assertFalse(columns.contains("tenant_id"));

        assertEquals(1, queryIntAs(docRoleA,
                "SELECT count(*) FROM " + wfA + ".api_workflow_instance_v"));
        assertEquals("COMPLETED", queryStringAs(docRoleA,
                "SELECT status FROM " + wfA + ".api_workflow_instance_v"));
        assertEquals(1, queryIntAs(docRoleA,
                "SET app.current_tenant_id = '" + tenantB + "'",
                "SELECT count(*) FROM " + wfA + ".api_workflow_instance_v"));

        assertDenied(docRoleA, "SELECT * FROM " + wfA + ".plg_workflow_instances");
        assertDenied(docRoleB, "SELECT * FROM " + wfA + ".api_workflow_instance_v");
    }

    @Test
    void vDb627_04_employeeProfilePiiAllowlistAndLegacyDraftCleanup() throws Exception {
        String employeeA = ensureSchema(tenantA, "employee");
        String docTplA = ensureSchema(tenantA, "document-template");
        String attendanceA = ensureSchema(tenantA, "attendance");

        String docRoleA = createDirectRole("pdb_" + tenantA8 + "_doc_627_4", tenantA,
                "document-template", docTplA);
        String attRoleA = createDirectRole("pdb_" + tenantA8 + "_att_627_4", tenantA, "attendance",
                attendanceA);

        createFullEmployeeSource(employeeA);
        seedLegacyEmployeeDocumentDraftView(employeeA);

        contractViewService.bootstrapProducerSource(tenantA, "employee", "employee.profile",
                VERSION, "trace-627-04-b");
        contractViewService.provision(tenantA, "document-template", "employee.profile", VERSION,
                "trace-627-04-p");

        List<String> columns = informationSchemaColumns(employeeA, "api_employee_profile_v");
        assertEquals(32, columns.size());
        assertEquals(List.of(
                "id", "employee_code", "user_id", "status", "employee_type", "full_name",
                "date_of_birth", "gender", "nationality", "marital_status", "national_id",
                "national_id_issue_date", "national_id_issue_place", "tax_code",
                "social_insurance_no", "health_insurance_no", "personal_email", "work_email",
                "phone", "current_address", "permanent_address", "emergency_contact_name",
                "emergency_contact_relationship", "emergency_contact_phone", "education_level",
                "school", "major", "graduation_year", "exit_date", "exit_reason",
                "created_at", "updated_at"), columns);

        for (String excluded : List.of("tenant_id", "photo_url", "notes", "scope_sync_status",
                "archived_at", "version")) {
            assertFalse(columns.contains(excluded), "Excluded column present: " + excluded);
        }

        assertEquals(1, queryIntAs(docRoleA,
                "SELECT count(*) FROM " + employeeA + ".api_employee_profile_v"));
        assertEquals("079090001234", queryStringAs(docRoleA,
                "SELECT national_id FROM " + employeeA + ".api_employee_profile_v"));

        // Attendance must NOT be granted access to the PII profile view.
        assertDenied(attRoleA, "SELECT * FROM " + employeeA + ".api_employee_profile_v");
        ApiException denied = assertThrows(ApiException.class, () ->
                contractViewService.provision(tenantA, "attendance", "employee.profile", VERSION,
                        "trace-627-04-deny"));
        assertEquals(403, denied.getStatusCode());

        // Legacy draft view api_employee_document_v must be dropped and its grant revoked.
        assertFalse(relationExists(employeeA + ".api_employee_document_v"));
        assertEquals(1L, queryLong("SELECT count(*) FROM core_meta.plugin_cross_plugin_grant"
                + " WHERE tenant_id = '" + tenantA + "' AND view_name = 'api_employee_document_v'"
                + " AND status = 'REVOKED'"));

        // Audit metadata must never leak PII values or sensitive column names.
        assertEquals(0L, queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND detail::text ~* '"
                + "079090001234|8888777766|personal-a@example\\.com|national_id|tax_code'"));
    }

    @Test
    void vDb627_05_formResponsePiiAndFormFileViews() throws Exception {
        String formA = ensureSchema(tenantA, "form");
        String docTplA = ensureSchema(tenantA, "document-template");
        String docRoleA = createDirectRole("pdb_" + tenantA8 + "_doc_627_5", tenantA,
                "document-template", docTplA);

        createFormSources(formA);

        contractViewService.bootstrapProducerSource(tenantA, "form", "form.response", VERSION,
                "trace-627-05-br");
        contractViewService.bootstrapProducerSource(tenantA, "form", "form.file", VERSION,
                "trace-627-05-bf");
        contractViewService.provision(tenantA, "document-template", "form.response", VERSION,
                "trace-627-05-pr");
        contractViewService.provision(tenantA, "document-template", "form.file", VERSION,
                "trace-627-05-pf");

        List<String> responseColumns = informationSchemaColumns(formA, "api_form_response_v");
        assertEquals(List.of(
                "id", "form_id", "form_version", "status", "responder_email",
                "submitted_by_user_id", "submitted_at", "answers", "entity_write_status",
                "entity_write_error", "entity_write_event_id"), responseColumns);
        for (String excluded : List.of("tenant_id", "ip_hash", "idempotency_key",
                "workflow_instance_id")) {
            assertFalse(responseColumns.contains(excluded));
        }

        List<String> fileColumns = informationSchemaColumns(formA, "api_form_file_v");
        assertEquals(List.of(
                "id", "form_id", "response_id", "storage_key", "original_name", "content_type",
                "size_bytes", "scan_status", "created_at"), fileColumns);
        assertFalse(fileColumns.contains("tenant_id"));
        assertFalse(fileColumns.contains("scan_error"));

        assertEquals(1, queryIntAs(docRoleA,
                "SELECT count(*) FROM " + formA + ".api_form_response_v"));
        assertEquals("responder-a@example.com", queryStringAs(docRoleA,
                "SELECT responder_email FROM " + formA + ".api_form_response_v"));
        assertEquals("PENDING", queryStringAs(docRoleA,
                "SELECT entity_write_status FROM " + formA + ".api_form_response_v"));
        assertEquals(1, queryIntAs(docRoleA,
                "SELECT count(*) FROM " + formA + ".api_form_file_v"));
        assertEquals("resume.pdf", queryStringAs(docRoleA,
                "SELECT original_name FROM " + formA + ".api_form_file_v"));

        assertDenied(docRoleA, "SELECT * FROM " + formA + ".plg_form_responses");
        assertDenied(docRoleA, "SELECT * FROM " + formA + ".plg_form_files");
        assertEquals(0L, queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND detail::text ~* '"
                + "responder-a@example\\.com|ip_hash|secret-hash'"));
    }

    @Test
    void vDb627_06_upgradesOldViewsWithout42P16AndPreservesActiveConsumers() throws Exception {
        // Part A: Upgrade an old v0.11 api_catalog_type_v with reordered/fewer columns.
        String catalogA = ensureSchema(tenantA, "catalog");
        String formA = ensureSchema(tenantA, "form");
        String formRoleA = createDirectRole("pdb_" + tenantA8 + "_form_627_6", tenantA, "form",
                formA);
        createCatalogSources(catalogA);
        contractViewService.bootstrapProducerSource(tenantA, "catalog", "catalog.type", VERSION,
                "trace-627-06-bc");

        // Pre-create an older, narrower view owned by openerp_meta whose column order would
        // cause PostgreSQL CREATE OR REPLACE VIEW to fail with SQLSTATE 42P16.
        exec("GRANT CREATE ON SCHEMA " + quote(catalogA) + " TO openerp_meta");
        execAsRole("openerp_meta",
                "CREATE VIEW " + quote(catalogA) + ".api_catalog_type_v"
                        + " WITH (security_barrier = true) AS"
                        + " SELECT s.code, s.id, s.name_key, s.status, s.updated_at"
                        + " FROM " + quote(catalogA) + ".catalog_types s"
                        + " WHERE s.tenant_id = public.op_plugin_tenant()",
                "GRANT SELECT ON " + quote(catalogA) + ".api_catalog_type_v TO "
                        + quote(formA + "_app"));
        exec("REVOKE CREATE ON SCHEMA " + quote(catalogA) + " FROM openerp_meta");
        assertEquals(5, informationSchemaColumns(catalogA, "api_catalog_type_v").size());

        PluginDbContractViewService.ContractViewResult upgraded = contractViewService.provision(
                tenantA, "form", "catalog.type", VERSION, "trace-627-06-pc");
        assertTrue(upgraded.viewCreated());
        assertEquals(18, informationSchemaColumns(catalogA, "api_catalog_type_v").size());
        assertEquals(2, queryIntAs(formRoleA,
                "SELECT count(*) FROM " + catalogA + ".api_catalog_type_v"));
        assertTrue(queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND action = 'VIEW_REVOKE'"
                + " AND detail->>'view' = 'api_catalog_type_v'") >= 1L);
        assertTrue(queryLong("SELECT count(*) FROM core_meta.plugin_db_audit"
                + " WHERE tenant_id = '" + tenantA + "' AND action = 'VIEW_GRANT'"
                + " AND detail->>'view' = 'api_catalog_type_v'") >= 1L);

        // Part B: Multi-consumer upgrade — attendance is already ACTIVE on old api_org_branch_v;
        // provisioning document-template drops/recreates the view and MUST re-grant attendance too.
        String orgA = ensureSchema(tenantA, "org-structure");
        String attendanceA = ensureSchema(tenantA, "attendance");
        String docTplA = ensureSchema(tenantA, "document-template");
        String attRoleA = createDirectRole("pdb_" + tenantA8 + "_att_627_6", tenantA, "attendance",
                attendanceA);
        String docRoleA = createDirectRole("pdb_" + tenantA8 + "_doc_627_6", tenantA,
                "document-template", docTplA);
        createOrgSources(orgA);
        contractViewService.bootstrapProducerSource(tenantA, "org-structure",
                "organization.branch", VERSION, "trace-627-06-bo");
        contractViewService.provision(tenantA, "attendance", "organization.branch", VERSION,
                "trace-627-06-pa");

        // Downgrade the view to simulate an old schema prior to document-template provisioning.
        exec("GRANT CREATE ON SCHEMA " + quote(orgA) + " TO openerp_meta");
        execAsRole("openerp_meta",
                "DROP VIEW " + quote(orgA) + ".api_org_branch_v",
                "CREATE VIEW " + quote(orgA) + ".api_org_branch_v"
                        + " WITH (security_barrier = true) AS"
                        + " SELECT s.name, s.id FROM " + quote(orgA)
                        + ".plg_organization_branches s"
                        + " WHERE s.tenant_id = public.op_plugin_tenant()",
                "GRANT SELECT ON " + quote(orgA) + ".api_org_branch_v TO "
                        + quote(attendanceA + "_app"));
        exec("REVOKE CREATE ON SCHEMA " + quote(orgA) + " FROM openerp_meta");

        contractViewService.provision(tenantA, "document-template", "organization.branch", VERSION,
                "trace-627-06-pd");

        assertEquals(9, informationSchemaColumns(orgA, "api_org_branch_v").size());
        assertEquals(1, queryIntAs(attRoleA,
                "SELECT count(*) FROM " + orgA + ".api_org_branch_v"));
        assertEquals(1, queryIntAs(docRoleA,
                "SELECT count(*) FROM " + orgA + ".api_org_branch_v"));
    }

    // ------------------------------------------------------------------
    // Fixtures (schemas, tables, roles)
    // ------------------------------------------------------------------

    private String ensureSchema(UUID tenantId, String pluginKey) {
        String schema = datasourceService.ensureDatasource(tenantId, pluginKey).schema();
        schemas.add(schema);
        return schema;
    }

    private void createCatalogSources(String schema) {
        UUID sysTypeId = UUID.fromString("10000000-0000-4000-8000-000000000001");
        UUID tenantATypeId = UUID.fromString("10000000-0000-4000-8000-000000000002");
        UUID tenantBTypeId = UUID.fromString("10000000-0000-4000-8000-000000000003");
        UUID sysGroupId = UUID.fromString("20000000-0000-4000-8000-000000000001");
        UUID tenantAGroupId = UUID.fromString("20000000-0000-4000-8000-000000000002");
        UUID tenantBGroupId = UUID.fromString("20000000-0000-4000-8000-000000000003");

        execAsRole(schema + "_owner",
                "CREATE TABLE " + schema + ".catalog_types ("
                        + "id uuid PRIMARY KEY, tenant_id uuid, code varchar(64) NOT NULL,"
                        + "name_key varchar(128) NOT NULL, description_key varchar(128),"
                        + "hierarchy_mode varchar(16) NOT NULL DEFAULT 'TREE',"
                        + "allowed_relations varchar(32)[] NOT NULL DEFAULT '{HIERARCHY}',"
                        + "allowed_parent_types varchar(64)[], max_depth smallint,"
                        + "min_parents smallint NOT NULL DEFAULT 0,"
                        + "allow_free_text boolean NOT NULL DEFAULT false,"
                        + "versioned boolean NOT NULL DEFAULT true,"
                        + "effective_dated boolean NOT NULL DEFAULT true,"
                        + "attributes_schema jsonb, status varchar(16) NOT NULL DEFAULT 'ACTIVE',"
                        + "created_at timestamptz NOT NULL DEFAULT now(),"
                        + "updated_at timestamptz NOT NULL DEFAULT now(),"
                        + "system_type_id uuid)",
                "CREATE TABLE " + schema + ".catalog_items ("
                        + "id uuid PRIMARY KEY, tenant_id uuid, type_id uuid NOT NULL,"
                        + "version_group_id uuid NOT NULL, version int NOT NULL DEFAULT 1,"
                        + "code varchar(64) NOT NULL, name varchar(255) NOT NULL,"
                        + "name_en varchar(255), description text, attributes jsonb,"
                        + "sort_order int NOT NULL DEFAULT 0,"
                        + "status varchar(16) NOT NULL DEFAULT 'ACTIVE',"
                        + "valid_from timestamptz NOT NULL DEFAULT now(), valid_to timestamptz,"
                        + "supersedes_item_id uuid, created_by uuid,"
                        + "created_at timestamptz NOT NULL DEFAULT now(), updated_by uuid,"
                        + "updated_at timestamptz NOT NULL DEFAULT now(), system_item_id uuid)",
                "INSERT INTO " + schema + ".catalog_types"
                        + " (id, tenant_id, code, name_key) VALUES"
                        + " ('" + sysTypeId + "', NULL, 'PROVINCE', 'CATALOG_TYPE_PROVINCE'),"
                        + " ('" + tenantATypeId + "', '" + tenantA + "', 'CUSTOM_A', 'TYPE_A'),"
                        + " ('" + tenantBTypeId + "', '" + tenantB + "', 'CUSTOM_B', 'TYPE_B')",
                "INSERT INTO " + schema + ".catalog_items"
                        + " (id, tenant_id, type_id, version_group_id, code, name) VALUES"
                        + " ('30000000-0000-4000-8000-000000000001', NULL, '" + sysTypeId + "', '"
                        + sysGroupId + "', 'HN', 'Ha Noi'),"
                        + " ('30000000-0000-4000-8000-000000000002', '" + tenantA + "', '"
                        + tenantATypeId + "', '" + tenantAGroupId + "', 'ITEM_A', 'Tenant A Item'),"
                        + " ('30000000-0000-4000-8000-000000000003', '" + tenantB + "', '"
                        + tenantBTypeId + "', '" + tenantBGroupId + "', 'ITEM_B', 'Tenant B Item')"
        );
    }

    private void createOrgSources(String schema) {
        UUID branchA = UUID.fromString("40000000-0000-4000-8000-000000000001");
        UUID branchB = UUID.fromString("40000000-0000-4000-8000-000000000002");
        execAsRole(schema + "_owner",
                "CREATE TABLE " + schema + ".plg_organization_branches ("
                        + "id uuid PRIMARY KEY, tenant_id uuid NOT NULL,"
                        + "code varchar(32) NOT NULL, name varchar(255) NOT NULL,"
                        + "phone varchar(32), address text, is_default boolean NOT NULL DEFAULT false,"
                        + "status varchar(32) NOT NULL DEFAULT 'ACTIVE',"
                        + "created_at timestamptz NOT NULL DEFAULT now(),"
                        + "updated_at timestamptz NOT NULL DEFAULT now())",
                "CREATE TABLE " + schema + ".plg_organization_departments ("
                        + "id uuid PRIMARY KEY, tenant_id uuid NOT NULL,"
                        + "branch_id uuid NOT NULL, parent_id uuid,"
                        + "code varchar(32) NOT NULL, name varchar(255) NOT NULL,"
                        + "manager_user_id uuid, status varchar(32) NOT NULL DEFAULT 'ACTIVE',"
                        + "created_at timestamptz NOT NULL DEFAULT now(),"
                        + "updated_at timestamptz NOT NULL DEFAULT now())",
                "INSERT INTO " + schema + ".plg_organization_branches"
                        + " (id, tenant_id, code, name, is_default) VALUES"
                        + " ('" + branchA + "', '" + tenantA + "', 'BR-A', 'Branch A', true),"
                        + " ('" + branchB + "', '" + tenantB + "', 'BR-B', 'Branch B', false)",
                "INSERT INTO " + schema + ".plg_organization_departments"
                        + " (id, tenant_id, branch_id, code, name) VALUES"
                        + " ('41000000-0000-4000-8000-000000000001', '" + tenantA + "', '"
                        + branchA + "', 'DEP-A', 'Department A'),"
                        + " ('41000000-0000-4000-8000-000000000002', '" + tenantB + "', '"
                        + branchB + "', 'DEP-B', 'Department B')");
    }

    private void createWorkflowSource(String schema) {
        execAsRole(schema + "_owner",
                "CREATE TABLE " + schema + ".plg_workflow_instances ("
                        + "id uuid PRIMARY KEY, tenant_id uuid NOT NULL,"
                        + "definition_id uuid NOT NULL, definition_version int NOT NULL,"
                        + "status varchar(16) NOT NULL DEFAULT 'RUNNING', outcome varchar(24),"
                        + "trigger_type varchar(16) NOT NULL, source_ref jsonb, context jsonb,"
                        + "idempotency_key varchar(120) NOT NULL, initiated_by uuid,"
                        + "created_at timestamptz NOT NULL DEFAULT now(), completed_at timestamptz)",
                "INSERT INTO " + schema + ".plg_workflow_instances"
                        + " (id, tenant_id, definition_id, definition_version, status, outcome,"
                        + " trigger_type, context, idempotency_key) VALUES"
                        + " ('50000000-0000-4000-8000-000000000001', '" + tenantA + "',"
                        + " '51000000-0000-4000-8000-000000000001', 1, 'COMPLETED', 'APPROVED',"
                        + " 'MANUAL', '{\"secret\":\"hidden\"}'::jsonb, 'idem-a'),"
                        + " ('50000000-0000-4000-8000-000000000002', '" + tenantB + "',"
                        + " '51000000-0000-4000-8000-000000000002', 1, 'RUNNING', NULL,"
                        + " 'API', '{}'::jsonb, 'idem-b')");
    }

    private void createFullEmployeeSource(String schema) {
        execAsRole(schema + "_owner",
                "CREATE TABLE " + schema + ".plg_employee_profiles ("
                        + "id uuid PRIMARY KEY, tenant_id uuid NOT NULL,"
                        + "employee_code varchar(32) NOT NULL, user_id uuid,"
                        + "status varchar(32) NOT NULL DEFAULT 'ACTIVE',"
                        + "employee_type varchar(32) NOT NULL DEFAULT 'EMPLOYEE',"
                        + "full_name varchar(255) NOT NULL, photo_url text, date_of_birth date,"
                        + "gender varchar(16), nationality varchar(64), marital_status varchar(32),"
                        + "national_id varchar(32), national_id_issue_date date,"
                        + "national_id_issue_place varchar(255), tax_code varchar(32),"
                        + "social_insurance_no varchar(32), health_insurance_no varchar(32),"
                        + "personal_email varchar(255), work_email varchar(255), phone varchar(32),"
                        + "current_address text, permanent_address text,"
                        + "emergency_contact_name varchar(255),"
                        + "emergency_contact_relationship varchar(64),"
                        + "emergency_contact_phone varchar(32), education_level varchar(64),"
                        + "school varchar(255), major varchar(255), graduation_year int,"
                        + "notes text, scope_sync_status varchar(16) NOT NULL DEFAULT 'SYNCED',"
                        + "created_at timestamptz NOT NULL DEFAULT now(),"
                        + "updated_at timestamptz NOT NULL DEFAULT now(), archived_at timestamptz,"
                        + "version bigint NOT NULL DEFAULT 0, exit_date date,"
                        + "exit_reason varchar(255))",
                "INSERT INTO " + schema + ".plg_employee_profiles"
                        + " (id, tenant_id, employee_code, full_name, national_id, tax_code,"
                        + " personal_email, notes, photo_url) VALUES"
                        + " ('60000000-0000-4000-8000-000000000001', '" + tenantA + "',"
                        + " 'EMP-A', 'Alice A', '079090001234', '8888777766',"
                        + " 'personal-a@example.com', 'internal-note', 'https://img/a.png'),"
                        + " ('60000000-0000-4000-8000-000000000002', '" + tenantB + "',"
                        + " 'EMP-B', 'Bob B', '079090009999', '9999888877',"
                        + " 'personal-b@example.com', 'other-note', 'https://img/b.png')");
    }

    private void seedLegacyEmployeeDocumentDraftView(String schema) {
        exec("GRANT USAGE, CREATE ON SCHEMA " + quote(schema) + " TO openerp_meta");
        exec("GRANT SELECT (tenant_id, id, employee_code) ON " + quote(schema)
                + ".plg_employee_profiles TO openerp_meta");
        execAsRole("openerp_meta",
                "CREATE VIEW " + quote(schema) + ".api_employee_document_v"
                        + " WITH (security_barrier = true) AS"
                        + " SELECT s.id AS employee_id, s.employee_code"
                        + " FROM " + quote(schema) + ".plg_employee_profiles s"
                        + " WHERE s.tenant_id = public.op_plugin_tenant()");
        exec("REVOKE CREATE ON SCHEMA " + quote(schema) + " FROM openerp_meta");
        exec("INSERT INTO core_meta.plugin_cross_plugin_grant"
                + " (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version,"
                + " view_name, columns, status, granted_by)"
                + " VALUES ('" + tenantA + "', 'document-template', 'employee',"
                + " 'employee.document', '1.0', 'api_employee_document_v',"
                + " '[\"employee_id\",\"employee_code\"]'::jsonb, 'ACTIVE', 'openerp_migrator')");
    }

    private void createFormSources(String schema) {
        UUID formId = UUID.fromString("70000000-0000-4000-8000-000000000001");
        UUID respA = UUID.fromString("71000000-0000-4000-8000-000000000001");
        UUID respB = UUID.fromString("71000000-0000-4000-8000-000000000002");
        UUID eventIdA = UUID.fromString("72000000-0000-4000-8000-000000000001");
        execAsRole(schema + "_owner",
                "CREATE TABLE " + schema + ".plg_form_responses ("
                        + "id uuid PRIMARY KEY, tenant_id uuid NOT NULL, form_id uuid NOT NULL,"
                        + "form_version int NOT NULL, answers jsonb NOT NULL DEFAULT '{}'::jsonb,"
                        + "responder_email varchar(320), submitted_by_user_id uuid,"
                        + "entity_write_status varchar(16) NOT NULL DEFAULT 'SKIPPED',"
                        + "entity_write_error text, entity_write_event_id uuid,"
                        + "workflow_instance_id uuid, ip_hash varchar(64),"
                        + "idempotency_key varchar(80) NOT NULL,"
                        + "status varchar(16) NOT NULL DEFAULT 'SUBMITTED',"
                        + "submitted_at timestamptz NOT NULL DEFAULT now())",
                "CREATE TABLE " + schema + ".plg_form_files ("
                        + "id uuid PRIMARY KEY, tenant_id uuid NOT NULL, form_id uuid NOT NULL,"
                        + "response_id uuid, storage_key varchar(400) NOT NULL,"
                        + "original_name varchar(255) NOT NULL, content_type varchar(120),"
                        + "size_bytes bigint, scan_status varchar(16) NOT NULL DEFAULT 'CLEAN',"
                        + "scan_error text, created_at timestamptz NOT NULL DEFAULT now())",
                "INSERT INTO " + schema + ".plg_form_responses"
                        + " (id, tenant_id, form_id, form_version, answers, responder_email,"
                        + " entity_write_status, entity_write_event_id, ip_hash, idempotency_key)"
                        + " VALUES"
                        + " ('" + respA + "', '" + tenantA + "', '" + formId + "', 1,"
                        + " '{\"q1\":\"val\"}'::jsonb, 'responder-a@example.com', 'PENDING', '"
                        + eventIdA + "', 'secret-hash-a', 'idem-form-a'),"
                        + " ('" + respB + "', '" + tenantB + "', '" + formId + "', 1,"
                        + " '{}'::jsonb, 'responder-b@example.com', 'OK', NULL,"
                        + " 'secret-hash-b', 'idem-form-b')",
                "INSERT INTO " + schema + ".plg_form_files"
                        + " (id, tenant_id, form_id, response_id, storage_key, original_name,"
                        + " content_type, size_bytes, scan_status, scan_error) VALUES"
                        + " ('73000000-0000-4000-8000-000000000001', '" + tenantA + "', '"
                        + formId + "', '" + respA + "', 'forms/a/resume.pdf', 'resume.pdf',"
                        + " 'application/pdf', 2048, 'CLEAN', NULL),"
                        + " ('73000000-0000-4000-8000-000000000002', '" + tenantB + "', '"
                        + formId + "', '" + respB + "', 'forms/b/other.pdf', 'other.pdf',"
                        + " 'application/pdf', 1024, 'CLEAN', 'ignored')");
    }

    private String createDirectRole(String role, UUID tenantId, String pluginKey, String schema) {
        exec("CREATE ROLE " + quote(role)
                + " NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE");
        roles.add(role);
        exec("GRANT " + quote(readerRole(schema)) + " TO " + quote(role));
        exec("GRANT " + quote(schema + "_app") + " TO " + quote(role));
        exec("INSERT INTO core_meta.plugin_db_role_binding"
                + " (role_name, tenant_id, plugin_key, schema_name, status, settings_status,"
                + " valid_until) VALUES ('" + role + "', '" + tenantId + "', '" + pluginKey
                + "', '" + schema + "', 'ACTIVE', 'APPLIED', now() + interval '1 hour')"
                + " ON CONFLICT (role_name) DO UPDATE SET status = 'ACTIVE',"
                + " valid_until = EXCLUDED.valid_until");
        return role;
    }

    private String createUnboundRole(String role, String schema) {
        exec("CREATE ROLE " + quote(role)
                + " NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE");
        roles.add(role);
        exec("GRANT " + quote(readerRole(schema)) + " TO " + quote(role));
        exec("GRANT " + quote(schema + "_app") + " TO " + quote(role));
        return role;
    }

    private List<String> informationSchemaColumns(String schema, String viewName)
            throws SQLException {
        List<String> columns = new ArrayList<>();
        try (Connection connection = admin();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT column_name FROM information_schema.columns"
                             + " WHERE table_schema = ? AND table_name = ?"
                             + " ORDER BY ordinal_position")) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    columns.add(rows.getString(1));
                }
            }
        }
        return columns;
    }

    private String readerRole(String schema) {
        String suffix = schema.substring("tenant_".length());
        int separator = suffix.indexOf('_');
        return "tenant_" + (separator > 0 ? suffix.substring(0, separator) : suffix) + "_reader";
    }

    private void assertDenied(String role, String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION " + quote(role));
            statement.execute(sql);
            fail("Expected permission denied for role " + role + ": " + sql);
        } catch (SQLException e) {
            assertEquals("42501", e.getSQLState(), "Unexpected SQLState: " + e.getMessage());
        }
    }

    private int queryIntAs(String role, String... statements) throws SQLException {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION " + quote(role));
            for (int index = 0; index < statements.length - 1; index++) {
                statement.execute(statements[index]);
            }
            try (ResultSet rows = statement.executeQuery(statements[statements.length - 1])) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private String queryStringAs(String role, String sql) throws SQLException {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION AUTHORIZATION " + quote(role));
            try (ResultSet rows = statement.executeQuery(sql)) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    private long queryLong(String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean relationExists(String qualifiedName) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT to_regclass('" + qualifiedName + "')")) {
            rows.next();
            return rows.getObject(1) != null;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private void exec(String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("SQL failed: " + sql, e);
        }
    }

    private void execAsRole(String role, String... statements) {
        try (Connection connection = admin()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET LOCAL ROLE " + quote(role));
                for (String sql : statements) {
                    statement.execute(sql);
                }
            }
            connection.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("SQL as " + role + " failed", e);
        }
    }

    private void quietly(String sql) {
        try (Connection connection = admin();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException ignored) {
            // best-effort cleanup
        }
    }

    private Connection admin() throws SQLException {
        return datasourceService.openAdminConnection();
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
