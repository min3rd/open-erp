package com.vn9melody.openerp.plugins.catalog;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BUG-806 integration proof on real PostgreSQL 16 + Redis: the catalog
 * {@code GET /api/v1/catalog/types/{code}/items?relation_type=...} endpoint
 * accepts the four enum values, honors status/pagination, and rejects an
 * unknown relation value with the standard 4xx error envelope (never 500).
 */
@QuarkusTest
@QuarkusTestResource(CatalogTestEnv.class)
class CatalogRelationFilterIntegrationTest {

    private static final String READ_PERMISSION = "catalog:item:read";

    private Response list(String tenantId, String code, String relationType, String status, int page, int size) {
        var spec = given()
            .header(CatalogTestTenantFilter.TENANT_HEADER, tenantId)
            .header(CatalogTestTenantFilter.USER_HEADER, UUID.randomUUID().toString())
            .header(CatalogTestTenantFilter.PERMISSIONS_HEADER, READ_PERMISSION)
            .queryParam("page", page)
            .queryParam("size", size);
        if (relationType != null) {
            spec.queryParam("relation_type", relationType);
        }
        if (status != null) {
            spec.queryParam("status", status);
        }
        return spec.when().get("/api/v1/catalog/types/" + code + "/items");
    }

    @Test
    @DisplayName("BUG-806: relation_type 4 enum values return 200; invalid returns 400; status/paging honored")
    void relationTypeFilterUsesEnumParameter() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UUID tenantId = UUID.randomUUID();
        UUID typeId = CatalogTestDb.queryUuid(
            "SELECT id FROM catalog_types WHERE tenant_id IS NULL AND code = 'COMMUNE' LIMIT 1");
        assertNotNull(typeId, "COMMUNE system type must be seeded by the real migration");

        UUID hierarchyParent = seedItem(tenantId, typeId, "HP-" + suffix, "ACTIVE");
        UUID hierarchyActive = seedItem(tenantId, typeId, "HA-" + suffix, "ACTIVE");
        UUID hierarchyInactive = seedItem(tenantId, typeId, "HI-" + suffix, "INACTIVE");
        UUID classification = seedItem(tenantId, typeId, "CL-" + suffix, "ACTIVE");
        UUID allocation = seedItem(tenantId, typeId, "AL-" + suffix, "ACTIVE");
        UUID custom = seedItem(tenantId, typeId, "CU-" + suffix, "ACTIVE");
        seedEdge(tenantId, hierarchyParent, hierarchyActive, "HIERARCHY");
        seedEdge(tenantId, hierarchyParent, hierarchyInactive, "HIERARCHY");
        seedEdge(tenantId, hierarchyParent, classification, "CLASSIFICATION");
        seedEdge(tenantId, hierarchyParent, allocation, "ALLOCATION");
        seedEdge(tenantId, hierarchyParent, custom, "CUSTOM");

        String tenant = tenantId.toString();

        for (String relation : List.of("HIERARCHY", "CLASSIFICATION", "ALLOCATION", "CUSTOM")) {
            Response response = list(tenant, "COMMUNE", relation, null, 0, 10);
            assertEquals(200, response.statusCode(), relation + " -> " + response.asString());
            assertEquals(true, response.jsonPath().getBoolean("success"));
            assertEquals("CATALOG_ITEM_FETCH_SUCCESS", response.jsonPath().getString("code"));
            assertEquals(0, response.jsonPath().getInt("data.page"));
            assertEquals(10, response.jsonPath().getInt("data.size"));
            assertEquals(true, response.jsonPath().getInt("data.total_pages") >= 1);
        }

        Response hierarchy = list(tenant, "COMMUNE", "HIERARCHY", null, 0, 10);
        assertEquals(2, hierarchy.jsonPath().getInt("data.total_items"));
        assertEquals(List.of("HA-" + suffix, "HI-" + suffix),
            hierarchy.jsonPath().getList("data.items.code", String.class));

        Response active = list(tenant, "COMMUNE", "HIERARCHY", "ACTIVE", 0, 10);
        assertEquals(200, active.statusCode(), active.asString());
        assertEquals(1, active.jsonPath().getInt("data.total_items"));
        assertEquals(List.of("HA-" + suffix), active.jsonPath().getList("data.items.code", String.class));

        Response inactive = list(tenant, "COMMUNE", "HIERARCHY", "INACTIVE", 0, 10);
        assertEquals(200, inactive.statusCode(), inactive.asString());
        assertEquals(1, inactive.jsonPath().getInt("data.total_items"));
        assertEquals(List.of("HI-" + suffix), inactive.jsonPath().getList("data.items.code", String.class));

        // Paged result still contains the single matching row per page.
        given()
            .header(CatalogTestTenantFilter.TENANT_HEADER, tenant)
            .header(CatalogTestTenantFilter.USER_HEADER, UUID.randomUUID().toString())
            .header(CatalogTestTenantFilter.PERMISSIONS_HEADER, READ_PERMISSION)
            .queryParam("relation_type", "HIERARCHY")
            .queryParam("status", "ACTIVE")
            .queryParam("page", 0)
            .queryParam("size", 1)
            .when()
            .get("/api/v1/catalog/types/COMMUNE/items")
            .then()
            .statusCode(200)
            .body("data.items.size()", equalTo(1))
            .body("data.items.code", hasItem("HA-" + suffix))
            .body("data.items.code", not(hasItem("HI-" + suffix)))
            .body("data.total_items", equalTo(1))
            .body("data.total_pages", equalTo(1));

        Response invalid = list(tenant, "COMMUNE", "NOT_A_RELATION", null, 0, 10);
        assertEquals(400, invalid.statusCode(), invalid.asString());
        assertEquals(false, invalid.jsonPath().getBoolean("success"));
        assertEquals("VALIDATION_FAILED", invalid.jsonPath().getString("code"));
        assertEquals("relation_type", invalid.jsonPath().getString("errors[0].field"));
        assertEquals("VALIDATION_INVALID", invalid.jsonPath().getString("errors[0].code"));
        assertEquals("relation_type", invalid.jsonPath().getString("errors[0].params.field"));
        assertNotNull(invalid.jsonPath().getString("timestamp"));
        assertEquals(false, invalid.asString().contains("Không"), "no localized text in errors envelope");

        Response invalidWithStatus = list(tenant, "COMMUNE", "BOGUS", "ACTIVE", 0, 10);
        assertEquals(400, invalidWithStatus.statusCode(), invalidWithStatus.asString());
        assertEquals("VALIDATION_FAILED", invalidWithStatus.jsonPath().getString("code"));
        assertEquals("relation_type", invalidWithStatus.jsonPath().getString("errors[0].field"));
    }

    private static UUID seedItem(UUID tenantId, UUID typeId, String code, String status) {
        UUID id = UUID.randomUUID();
        CatalogTestDb.execute(
            "INSERT INTO catalog_items (id, tenant_id, type_id, version_group_id, version, code, name, "
                + "sort_order, status, valid_from, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, 1, ?, ?, 0, ?, now() - interval '1 day', now(), now())",
            id, tenantId, typeId, id, code, "Name " + code, status);
        return id;
    }

    private static void seedEdge(UUID tenantId, UUID parentId, UUID childId, String relationType) {
        CatalogTestDb.execute(
            "INSERT INTO catalog_item_edges (id, tenant_id, parent_item_id, child_item_id, relation_type, "
                + "sort_order, status, valid_from, created_at) "
                + "VALUES (?, ?, ?, ?, ?, 0, 'ACTIVE', now() - interval '1 day', now())",
            UUID.randomUUID(), tenantId, parentId, childId, relationType);
    }
}
