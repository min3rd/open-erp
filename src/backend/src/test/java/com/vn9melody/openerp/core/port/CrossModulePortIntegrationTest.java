package com.vn9melody.openerp.core.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.attendance.service.OrgDirectoryService;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.service.MergeContextService;
import com.vn9melody.openerp.plugins.form.service.FormCatalogService;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W5 in-process cross-module read proofs on real PostgreSQL + Redis
 * (ADR-S22-002 §2.5.2 X1–X4, X6): attendance org directory, document-template
 * merge sources and form catalog options read producer ports, not cross-plugin
 * contract views.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class CrossModulePortIntegrationTest {

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    TenantContext tenantContext;

    @Inject
    EntityManager entityManager;

    @Inject
    OrgDirectoryService orgDirectoryService;

    @Inject
    FormCatalogService formCatalogService;

    @Inject
    MergeContextService mergeContextService;

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("w5-port-" + suffix);
        S2IamFixtures.createUserTx(tenant.id, "w5-port-" + suffix + "@example.com", "S22 Port Admin");
        tenantModuleService.enableDefaults(tenant.id);
        orgDirectoryService.invalidate(tenant.id, null);
    }

    @AfterEach
    void cleanUp() {
        orgDirectoryService.invalidate(tenant.id, null);
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("attendance OrgDirectoryService resolves branch/department names through organization + employee ports")
    void orgDirectoryServiceReadsOrgAndEmployeePorts() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UUID branchId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        String branchName = "Chi nhánh S22 " + suffix;
        String departmentName = "Phòng Kỹ Thuật " + suffix;

        inTenant(() -> {
            entityManager.createNativeQuery(
                    "INSERT INTO plg_organization_branches (id, tenant_id, code, name, is_default, status) "
                            + "VALUES (?1, ?2, ?3, ?4, TRUE, 'ACTIVE')")
                    .setParameter(1, branchId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, "BR-" + suffix)
                    .setParameter(4, branchName)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_organization_departments (id, tenant_id, branch_id, code, name, status) "
                            + "VALUES (?1, ?2, ?3, ?4, ?5, 'ACTIVE')")
                    .setParameter(1, departmentId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, branchId)
                    .setParameter(4, "DP-" + suffix)
                    .setParameter(5, departmentName)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_employee_profiles (id, tenant_id, employee_code, status, employee_type, full_name) "
                            + "VALUES (?1, ?2, ?3, 'ACTIVE', 'EMPLOYEE', ?4)")
                    .setParameter(1, employeeId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, "EMP-" + suffix)
                    .setParameter(4, "Nguyen Van Port " + suffix)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_employee_assignments (id, tenant_id, employee_id, branch_id, department_id, "
                            + "job_title, is_primary, valid_from, status) "
                            + "VALUES (?1, ?2, ?3, ?4, ?5, 'Developer', TRUE, CURRENT_DATE, 'ACTIVE')")
                    .setParameter(1, UUID.randomUUID())
                    .setParameter(2, tenant.id)
                    .setParameter(3, employeeId)
                    .setParameter(4, branchId)
                    .setParameter(5, departmentId)
                    .executeUpdate();
            return null;
        });

        Map<UUID, OrgDirectoryService.EmployeeOrg> org = inTenant(orgDirectoryService::employeeOrg);
        assertNotNull(org.get(employeeId), "employee assignment must resolve through the ports");
        assertEquals(departmentId, org.get(employeeId).departmentId());
        assertEquals(departmentName, org.get(employeeId).departmentName());
        assertEquals(branchId, org.get(employeeId).branchId());
        assertEquals(branchName, org.get(employeeId).branchName());

        Map<UUID, OrgDirectoryService.DepartmentRef> departments =
                inTenant(orgDirectoryService::departmentByEmployee);
        assertEquals(departmentName, departments.get(employeeId).name());
    }

    @Test
    @DisplayName("form FormCatalogService reads visible types and active items through CatalogQueryPort")
    void formCatalogReadsCatalogPort() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UUID typeId = UUID.randomUUID();
        String typeCode = "S22_TYPE_" + suffix;
        inTenant(() -> {
            entityManager.createNativeQuery(
                    "INSERT INTO catalog_types (id, tenant_id, code, name_key, hierarchy_mode, status) "
                            + "VALUES (?1, ?2, ?3, ?4, 'FLAT', 'ACTIVE')")
                    .setParameter(1, typeId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, typeCode)
                    .setParameter(4, "S22_TYPE_NAME")
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO catalog_items (id, tenant_id, type_id, version_group_id, version, code, "
                            + "name, name_en, sort_order, status, valid_from) "
                            + "VALUES (?1, ?2, ?3, ?4, 1, ?5, ?6, ?7, 1, 'ACTIVE', NOW() - INTERVAL '1 day')")
                    .setParameter(1, UUID.randomUUID())
                    .setParameter(2, tenant.id)
                    .setParameter(3, typeId)
                    .setParameter(4, UUID.randomUUID())
                    .setParameter(5, "OPT_A")
                    .setParameter(6, "Lựa chọn A")
                    .setParameter(7, "Option A")
                    .executeUpdate();
            return null;
        });

        List<Map<String, Object>> types = inTenant(formCatalogService::getTypes);
        assertTrue(types.stream().anyMatch(item -> typeCode.equals(item.get("code"))
                && "S22_TYPE_NAME".equals(item.get("name"))));

        List<Map<String, Object>> options = inTenant(() -> formCatalogService.getOptions(typeCode));
        assertFalse(options.isEmpty());
        Map<String, Object> optA = options.stream()
                .filter(item -> "OPT_A".equals(item.get("code")))
                .findFirst().orElseThrow();
        assertEquals("Lựa chọn A", optA.get("name"));
        assertEquals("Option A", optA.get("name_en"));
    }

    @Test
    @DisplayName("document-template MergeContextService loads employee, form response and org branch through ports")
    void mergeContextReadsPorts() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UUID branchId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID responseId = UUID.randomUUID();
        UUID formId = UUID.randomUUID();
        String fullName = "Tran Thi Port " + suffix;
        String branchName = "Chi nhánh Merge " + suffix;

        inTenant(() -> {
            entityManager.createNativeQuery(
                    "INSERT INTO plg_organization_branches (id, tenant_id, code, name, is_default, status) "
                            + "VALUES (?1, ?2, ?3, ?4, TRUE, 'ACTIVE')")
                    .setParameter(1, branchId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, "MB-" + suffix)
                    .setParameter(4, branchName)
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_employee_profiles (id, tenant_id, employee_code, status, employee_type, "
                            + "full_name, work_email) VALUES (?1, ?2, ?3, 'ACTIVE', 'EMPLOYEE', ?4, ?5)")
                    .setParameter(1, employeeId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, "MEMP-" + suffix)
                    .setParameter(4, fullName)
                    .setParameter(5, "merge-" + suffix + "@example.com")
                    .executeUpdate();
            entityManager.createNativeQuery(
                    "INSERT INTO plg_form_responses (id, tenant_id, form_id, form_version, answers, "
                            + "responder_email, entity_write_status, idempotency_key, status) "
                            + "VALUES (?1, ?2, ?3, 1, CAST(?4 AS jsonb), ?5, 'SKIPPED', ?6, 'SUBMITTED')")
                    .setParameter(1, responseId)
                    .setParameter(2, tenant.id)
                    .setParameter(3, formId)
                    .setParameter(4, "{\"full_name\":\"" + fullName + "\"}")
                    .setParameter(5, "respondent-" + suffix + "@example.com")
                    .setParameter(6, "merge-key-" + suffix)
                    .executeUpdate();
            return null;
        });

        DocumentTemplateDtos.DataSourcePreviewDto employeePreview = inTenant(() -> mergeContextService.preview(
                loadedSource("employee_profile", "employee.get", "employee"),
                employeeId, null, null, null));
        assertEquals(1, employeePreview.rowCount(), "employee.get must return one profile row");
        assertTrue(employeePreview.diagnostics().isEmpty(),
                "employee.get must not fall back to diagnostics: " + employeePreview.diagnostics());
        JsonNode employeeRow = employeePreview.sampleRows().get(0);
        assertEquals(fullName, employeeRow.path("full_name").asText());
        assertEquals("MEMP-" + suffix, employeeRow.path("employee_code").asText());

        DocumentTemplateDtos.DataSourcePreviewDto responsePreview = inTenant(() -> mergeContextService.preview(
                loadedSource("form_response", "form.response.get", "form"),
                responseId, null, null, null));
        assertEquals(1, responsePreview.rowCount(), "form.response.get must return one response row");
        assertTrue(responsePreview.diagnostics().isEmpty(),
                "form.response.get must not fall back to diagnostics: " + responsePreview.diagnostics());
        assertEquals("respondent-" + suffix + "@example.com",
                responsePreview.sampleRows().get(0).path("responder_email").asText());

        DocumentTemplateDtos.DataSourcePreviewDto branchPreview = inTenant(() -> mergeContextService.preview(
                loadedSource("branch", "org-structure.branch.list", "org-structure"),
                null, null, null, branchId));
        assertEquals(1, branchPreview.rowCount(), "org-structure.branch.list must return the selected branch");
        assertTrue(branchPreview.diagnostics().isEmpty(),
                "org-structure.branch.list must not fall back to diagnostics: " + branchPreview.diagnostics());
        assertEquals(branchName, branchPreview.sampleRows().get(0).path("name").asText());

        DocumentTemplateDtos.DataSourcePreviewDto otherBranchPreview = inTenant(() -> mergeContextService.preview(
                loadedSource("branch", "org-structure.branch.list", "org-structure"),
                null, null, null, UUID.randomUUID()));
        // preview() falls back to sample rows when a fetch returns nothing; the
        // seeded branch must still be filtered out by its branch_id.
        assertTrue(otherBranchPreview.sampleRows().stream()
                        .noneMatch(r -> branchName.equals(r.path("name").asText())),
                "branch filter must drop non-matching branches");
    }

    private MergeContextService.LoadedSource loadedSource(String sourceKey, String queryId, String pluginKey) {
        MergeContextService.CatalogSource catalog = mergeContextService.findCatalog(queryId, pluginKey);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("source_key", sourceKey);
        row.put("named_query_id", queryId);
        row.put("plugin_key", pluginKey);
        row.put("query_version", 1);
        row.put("schema_hash", "test");
        row.put("field_schema", List.of());
        row.put("is_required", false);
        row.put("cardinality", "MANY".equals(catalog == null ? "" : String.valueOf(catalog.cardinality()))
                ? "MANY" : "ONE");
        row.put("max_rows", 100);
        row.put("on_missing", "FAIL");
        row.put("field_aliases", Map.of());
        return new MergeContextService.LoadedSource(row, catalog);
    }

    private <T> T inTenant(TenantGucTransaction.TenantAction<T> action) {
        return TenantJpaContext.withTenant(tenant.id, () -> {
            tenantContext.set(tenant.id, null, Set.of(), Set.of(), Set.of(), Set.of(), false);
            tenantContext.setPublic(false);
            try {
                return tenantGucTransaction.execute(tenant.id, action);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }
}
