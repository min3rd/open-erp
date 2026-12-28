package com.vn9melody.openerp.modules.iam.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.context.UserSecurityContext;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.SessionManager;
import com.vn9melody.openerp.modules.iam.model.Role;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.support.AuditEnabledTestProfile;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamFixtures.Person;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BUG-838 (High): tenant-scoped callers must not be able to rewrite the
 * permission set of a global system role ({@code roles.tenant_id IS NULL}),
 * because those roles are shared by every tenant.
 *
 * <p>Runs on real PostgreSQL 16 + Redis 7 (dedicated test DB/Redis index),
 * with the audit bridge enabled so the test can also prove that a blocked
 * cross-tenant mutation does not leave a SUCCESS audit entry.</p>
 */
@QuarkusTest
@TestProfile(AuditEnabledTestProfile.class)
public class GlobalRolePermissionIsolationApiTest {

    private static final String ROLES_PATH = "/api/v1/iam/roles";
    private static final String GLOBAL_ROLE_CODE = "AR_ACCOUNTANT";
    private static final int SEED_PERMISSION_COUNT = 27;
    private static final List<String> FORBIDDEN_WORKFLOW_PERMISSIONS = List.of(
        "workflow:definition:manage",
        "workflow:instance:read",
        "workflow:report:read");

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SessionManager sessionManager;

    @Inject
    SecurityContextService securityContextService;

    @Inject
    EntityManager entityManager;

    private Role globalRole;
    private Tenant tenantA;
    private Tenant tenantB;
    private Person adminA;
    private Person staffA;
    private Person arUserB;
    private String adminBearer;

    @BeforeEach
    @Transactional
    public void setUp() {
        S2IamFixtures.cleanup();
        globalRole = S2IamFixtures.systemRole(GLOBAL_ROLE_CODE);
        assertNotNull(globalRole, "Seeded global system role " + GLOBAL_ROLE_CODE + " must exist");
        assertTrue(Boolean.TRUE.equals(globalRole.isSystem), "Global role must be a system role");
        assertNull(globalRole.tenantId, "Global role must have tenant_id NULL");

        tenantA = S2IamFixtures.createTenant("globalrole-a");
        tenantB = S2IamFixtures.createTenant("globalrole-b");
        adminA = S2IamFixtures.createUser(
            tenantA.id, "s2iam.globalrole.admin-a@example.com", "Global Role Admin A");
        staffA = S2IamFixtures.createUser(
            tenantA.id, "s2iam.globalrole.staff-a@example.com", "Global Role Staff A");
        arUserB = S2IamFixtures.createUser(
            tenantB.id, "s2iam.globalrole.ar-b@example.com", "Global Role AR B");
        adminBearer = S2IamFixtures.bearer(jwtTokenService, sessionManager, adminA, "TENANT_ADMIN");
        S2IamFixtures.assignRole(tenantB.id, arUserB, globalRole);
    }

    @Test
    @DisplayName("BUG-838: tenant admin PUT global role permissions bị chặn; role global và user tenant B không đổi; không audit SUCCESS")
    public void tenantAdminCannotRewriteGlobalRolePermissions() {
        List<String> before = rolePermissionCodes(globalRole.id);
        assertSeedPermissionSet(before);

        List<String> attempted = new ArrayList<>(before);
        attempted.addAll(FORBIDDEN_WORKFLOW_PERMISSIONS);

        given()
            .header("Authorization", adminBearer)
            .contentType(ContentType.JSON)
            .body(Map.of("permission_ids", attempted))
        .when()
            .put(ROLES_PATH + "/" + globalRole.id + "/permissions")
        .then()
            .statusCode(409)
            .body("success", equalTo(false))
            .body("code", equalTo("IAM_SYSTEM_ROLE_IMMUTABLE"));

        List<String> after = rolePermissionCodes(globalRole.id);
        assertEquals(before, after,
            "Tenant admin request must not modify permissions of a global system role");
        assertSeedPermissionSet(after);

        // Tenant B user still holds the global role with exactly the original 27 permissions.
        UserSecurityContext contextB = QuarkusTransaction.requiringNew().call(
            () -> securityContextService.buildContext(tenantB.id, arUserB.userId()));
        assertEquals(SEED_PERMISSION_COUNT, contextB.functionalPermissions().size(),
            "Tenant B user must resolve exactly the seeded 27 global-role permissions");
        assertTrue(contextB.hasPermission("workflow:task:action"));
        assertTrue(contextB.hasPermission("crm:workspace:read"));
        assertFalse(contextB.hasPermission("workflow:instance:read"));
        assertFalse(contextB.hasPermission("workflow:definition:manage"));
        assertFalse(contextB.hasPermission("workflow:report:read"));

        // The blocked request must not leave a SUCCESS audit entry for the global role.
        long auditSuccess = QuarkusTransaction.requiringNew().call(() -> ((Number) entityManager.createNativeQuery(
                "SELECT count(*) FROM platform_audit_logs "
                    + "WHERE tenant_id = ?1 AND action = 'IAM_ROLE_PERMISSION_UPDATE' "
                    + "AND result = 'SUCCESS' AND resource_id = ?2")
            .setParameter(1, tenantA.id)
            .setParameter(2, globalRole.id)
            .getSingleResult()).longValue());
        assertEquals(0L, auditSuccess,
            "Blocked cross-tenant role permission update must not record a SUCCESS audit entry");
    }

    @Test
    @DisplayName("BUG-838 regression: tenant admin vẫn cập nhật permission role tenant-owned")
    public void tenantAdminCanUpdateTenantOwnedRolePermissions() {
        Role tenantRole = S2IamFixtures.createCustomRoleTx(tenantA.id, "TENANTROLE", "Tenant Role");

        given()
            .header("Authorization", adminBearer)
            .contentType(ContentType.JSON)
            .body(Map.of("permission_ids", List.of("core:role:read", "core:role:manage")))
        .when()
            .put(ROLES_PATH + "/" + tenantRole.id + "/permissions")
        .then()
            .statusCode(200)
            .body("code", equalTo("IAM_ROLE_PERMISSIONS_UPDATED"))
            .body("data.total_permissions_granted", equalTo(2));

        assertEquals(List.of("core:role:manage", "core:role:read"), rolePermissionCodes(tenantRole.id));
        assertSeedPermissionSet(rolePermissionCodes(globalRole.id));
    }

    @Test
    @DisplayName("BUG-838 regression: tenant vẫn đọc role global và gán/gỡ role global cho user trong tenant")
    public void tenantCanStillAssignAndRemoveGlobalRoleWithinTenant() {
        given()
            .header("Authorization", adminBearer)
        .when()
            .get(ROLES_PATH + "?size=100")
        .then()
            .statusCode(200)
            .body("data.items.find { it.id == '" + globalRole.id + "' }.code", equalTo(GLOBAL_ROLE_CODE));

        given()
            .header("Authorization", adminBearer)
        .when()
            .get(ROLES_PATH + "/" + globalRole.id + "/permissions")
        .then()
            .statusCode(200)
            .body("data.items.size()", equalTo(SEED_PERMISSION_COUNT));

        given()
            .header("Authorization", adminBearer)
            .contentType(ContentType.JSON)
            .body(Map.of("user_ids", List.of(staffA.userId().toString())))
        .when()
            .post(ROLES_PATH + "/" + globalRole.id + "/users")
        .then()
            .statusCode(200)
            .body("code", equalTo("IAM_USER_ROLES_ASSIGNED"))
            .body("data.assigned_users_count", equalTo(1));

        given()
            .header("Authorization", adminBearer)
        .when()
            .get("/api/v1/iam/users/" + staffA.userId() + "/roles")
        .then()
            .statusCode(200)
            .body("data.items.find { it.code == '" + GLOBAL_ROLE_CODE + "' }.role_id",
                equalTo(globalRole.id.toString()));

        given()
            .header("Authorization", adminBearer)
        .when()
            .get(ROLES_PATH + "/" + globalRole.id + "/users")
        .then()
            .statusCode(200)
            .body("data.items.find { it.user_id == '" + staffA.userId() + "' }.email",
                equalTo(staffA.email()));

        given()
            .header("Authorization", adminBearer)
        .when()
            .delete(ROLES_PATH + "/" + globalRole.id + "/users/" + staffA.userId())
        .then()
            .statusCode(200)
            .body("code", equalTo("IAM_USER_ROLE_REMOVED"));

        given()
            .header("Authorization", adminBearer)
        .when()
            .get("/api/v1/iam/users/" + staffA.userId() + "/roles")
        .then()
            .statusCode(200)
            .body("data.items.size()", equalTo(0));

        given()
            .header("Authorization", adminBearer)
            .contentType(ContentType.JSON)
            .body(Map.of("role_ids", List.of(globalRole.id.toString())))
        .when()
            .post("/api/v1/iam/users/" + staffA.userId() + "/roles")
        .then()
            .statusCode(200)
            .body("data.assigned_roles_count", equalTo(1));

        given()
            .header("Authorization", adminBearer)
        .when()
            .delete("/api/v1/iam/users/" + staffA.userId() + "/roles/" + globalRole.id)
        .then()
            .statusCode(200)
            .body("code", equalTo("IAM_USER_ROLE_REMOVED"));
    }

    private void assertSeedPermissionSet(List<String> codes) {
        assertEquals(SEED_PERMISSION_COUNT, codes.size(),
            "Global role " + GLOBAL_ROLE_CODE + " must keep its seeded permission count");
        assertTrue(codes.contains("workflow:task:action"),
            "Global role " + GLOBAL_ROLE_CODE + " must keep workflow:task:action");
        assertEquals(26L, codes.stream().filter(code -> code.startsWith("crm:")).count(),
            "Global role " + GLOBAL_ROLE_CODE + " must keep exactly 26 crm:* permissions");
        for (String forbidden : FORBIDDEN_WORKFLOW_PERMISSIONS) {
            assertFalse(codes.contains(forbidden),
                "Global role " + GLOBAL_ROLE_CODE + " must not grant " + forbidden);
        }
    }

    private List<String> rolePermissionCodes(UUID roleId) {
        return QuarkusTransaction.requiringNew().call(() -> {
            List<?> rows = entityManager.createNativeQuery(
                    "SELECT p.code FROM role_permissions rp "
                        + "JOIN permissions p ON p.id = rp.permission_id "
                        + "WHERE rp.role_id = ?1 ORDER BY p.code")
                .setParameter(1, roleId)
                .getResultList();
            return rows.stream().map(Object::toString).toList();
        });
    }
}
