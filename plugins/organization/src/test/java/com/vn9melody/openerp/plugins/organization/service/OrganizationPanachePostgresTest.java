package com.vn9melody.openerp.plugins.organization.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchAccessRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.BranchResponse;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.DepartmentRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.DepartmentResponse;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.MembershipRequest;
import com.vn9melody.openerp.plugins.organization.dto.OrganizationDtos.MembershipResponse;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * TASK-634 rework: real PostgreSQL proof for the framework Panache repositories
 * of the organization plugin. Two tenants are interleaved over one datasource;
 * each request is routed by the Core-owned {@code pu-org-structure} resolver to
 * its own schema. No H2, no mock DB, no descriptor string.
 */
@QuarkusTest
@TestProfile(OrganizationPanachePostgresTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrganizationPanachePostgresTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                "PLUGIN_PERSISTENCE_DATASOURCE", "<default>",
                "quarkus.http.test-port", "0",
                "quarkus.datasource.db-kind", "postgresql",
                "quarkus.datasource.jdbc.url", "jdbc:postgresql://localhost:5432/openerp_test_s21pa",
                "quarkus.datasource.username", "openerp",
                "quarkus.datasource.password", "openerp_dev_password",
                "quarkus.index-dependency.plugin-persistence-spi.group-id", "com.vn9melody.openerp.plugins",
                "quarkus.index-dependency.plugin-persistence-spi.artifact-id", "plugin-persistence-spi",
                "quarkus.hibernate-orm.\"pu-org-structure\".schema-management.strategy", "none"
            );
        }
    }

    private static final String URL = "jdbc:postgresql://localhost:5432/openerp_test_s21pa";
    private static final String USER = "openerp";
    private static final String PASSWORD = "openerp_dev_password";
    private static final String PLUGIN = "org-structure";
    private static final UUID TENANT_A = UUID.fromString("a3000003-0000-4000-8000-000000000003");
    private static final UUID TENANT_B = UUID.fromString("b4000004-0000-4000-8000-000000000004");
    private static final UUID USER_ID = UUID.fromString("00000000-0000-4000-8000-000000000043");
    private static final String SCHEMA_A = TenantSchemaResolver.schemaFor(TENANT_A, PLUGIN);
    private static final String SCHEMA_B = TenantSchemaResolver.schemaFor(TENANT_B, PLUGIN);

    @Inject
    OrganizationService service;

    @BeforeAll
    void provisionSchemas() throws Exception {
        assertEquals("tenant_a3000003_org-structure", SCHEMA_A);
        assertEquals("tenant_b4000004_org-structure", SCHEMA_B);
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                s.execute("CREATE SCHEMA \"" + schema + "\"");
                s.execute("SET search_path TO \"" + schema + "\"");
                s.execute(readMigration("V1.0.0__initial_schema.sql"));
                s.execute("RESET search_path");
            }
        }
    }

    @AfterAll
    void dropSchemas() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_A + "\" CASCADE");
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_B + "\" CASCADE");
        }
    }

    @BeforeEach
    void cleanRows() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("TRUNCATE TABLE \"" + schema + "\".plg_organization_outbox, "
                        + "\"" + schema + "\".plg_organization_branch_access, "
                        + "\"" + schema + "\".plg_organization_memberships, "
                        + "\"" + schema + "\".plg_organization_departments, "
                        + "\"" + schema + "\".plg_organization_branches");
            }
        }
    }

    @Test
    void panacheCrudAndPageThrough() {
        inTenant(TENANT_A, () -> {
            UUID owner = serviceContext().userId();
            var boot1 = service.bootstrap();
            assertTrue(boot1.created());
            assertNotNull(boot1.branchId());
            var boot2 = service.bootstrap();
            assertFalse(boot2.created());
            assertEquals(boot1.branchId(), boot2.branchId());

            BranchResponse branch = service.createBranch(new BranchRequest(
                    "HN", "Hanoi Branch", "0241234567", "123 Cau Giay", false, "ACTIVE"));
            UUID branchId = UUID.fromString(branch.id());
            BranchResponse updated = service.updateBranch(branchId, new BranchRequest(
                    "HN", "Hanoi HQ", "0247654321", "456 Ba Dinh", false, "ACTIVE"));
            assertEquals("Hanoi HQ", updated.name());

            DepartmentResponse dept = service.createDepartment(new DepartmentRequest(
                    branchId, null, "ENG", "Engineering", owner, "ACTIVE"));
            UUID deptId = UUID.fromString(dept.id());
            DepartmentResponse deptUpdated = service.updateDepartment(deptId, new DepartmentRequest(
                    branchId, null, "ENG", "Platform Engineering", owner, "ACTIVE"));
            assertEquals("Platform Engineering", deptUpdated.name());

            UUID memberUser = UUID.randomUUID();
            MembershipResponse mem = service.createMembership(new MembershipRequest(
                    memberUser, branchId, deptId, owner, true, LocalDate.of(2026, 1, 1), null, "ACTIVE"));
            UUID memId = UUID.fromString(mem.id());
            service.updateMembership(memId, new MembershipRequest(memberUser, branchId, deptId, owner,
                    true, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31), "ACTIVE"));
            assertEquals("2027-12-31", String.valueOf(service.listMemberships(memberUser).get(0).validTo()));

            var access = service.createBranchAccess(new BranchAccessRequest(
                    memberUser, branchId, true, true, LocalDate.of(2026, 1, 1), null, "ACTIVE"));
            UUID accessId = UUID.fromString(access.id());
            service.updateBranchAccess(accessId, new BranchAccessRequest(
                    memberUser, branchId, true, false, LocalDate.of(2026, 1, 1), null, "ACTIVE"));
            assertFalse(service.listBranchAccess(memberUser).get(0).canManage());

            // pageThrough: all branch/department rows are returned (no fixed cap).
            assertEquals(2, service.listBranches().size());
            assertTrue(service.listDepartments().size() >= 9);
            assertEquals(1, service.listMemberships(memberUser).size());
            assertEquals(1, service.listBranchAccess(memberUser).size());

            service.deleteMembership(memId);
            service.deleteBranchAccess(accessId);
            assertEquals("INACTIVE", service.archiveDepartment(deptId, null).status());
            assertEquals("INACTIVE", service.archiveBranch(branchId, null).status());
            return null;
        });
    }

    @Test
    void twoTenantSchemaIsolation() {
        UUID onlyA = inTenant(TENANT_A, () -> UUID.fromString(service.createBranch(new BranchRequest(
                "TA", "Tenant A Branch", null, null, true, "ACTIVE")).id()));
        inTenant(TENANT_B, () -> {
            assertTrue(service.listBranches().isEmpty());
            ApiException denied = assertThrows(ApiException.class, () -> service.updateBranch(
                    onlyA, new BranchRequest("TA", "Hijack", null, null, false, "ACTIVE")));
            assertEquals(404, denied.getStatusCode());
            return null;
        });
        inTenant(TENANT_A, () -> {
            assertEquals(1, service.listBranches().size());
            return null;
        });
    }

    private TenantContext serviceContext() {
        return new MutableTenantContext(currentTenant, USER_ID);
    }

    private UUID currentTenant;

    private <T> T inTenant(UUID tenant, Supplier<T> work) {
        currentTenant = tenant;
        service.setContext(new MutableTenantContext(tenant, USER_ID));
        service.setObjectMapper(new ObjectMapper());
        return QuarkusTransaction.requiringNew().call(
                () -> TenantContextBridge.withTenant(tenant, work));
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "organization", "migrations", file);
        }
        return Files.readString(p, StandardCharsets.UTF_8);
    }

    private static final class MutableTenantContext extends TenantContext {
        private final UUID tenantId;
        private final UUID userId;

        MutableTenantContext(UUID tenantId, UUID userId) {
            this.tenantId = tenantId;
            this.userId = userId;
        }

        @Override
        public UUID tenantId() {
            return tenantId;
        }

        @Override
        public UUID userId() {
            return userId;
        }
    }
}
