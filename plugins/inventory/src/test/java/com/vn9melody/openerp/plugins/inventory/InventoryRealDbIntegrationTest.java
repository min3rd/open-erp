package com.vn9melody.openerp.plugins.inventory;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * Sprint 13 P0 integration proof on REAL PostgreSQL + Redis (no H2, no mock repo).
 * Schemas are provisioned from the plugin migrations; fixtures are seeded via JDBC.
 */
@QuarkusTest
@TestProfile(InventoryRealDbIntegrationTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InventoryRealDbIntegrationTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                "PLUGIN_PERSISTENCE_DATASOURCE", "<default>",
                "quarkus.datasource.db-kind", "postgresql",
                "quarkus.datasource.jdbc.url", URL,
                "quarkus.datasource.username", USER,
                "quarkus.datasource.password", PASSWORD,
                "quarkus.redis.hosts", REDIS,
                "quarkus.hibernate-orm.\"pu-inventory\".schema-management.strategy", "none");
        }
    }

    private static final String URL = "jdbc:postgresql://localhost:5432/openerp_test_s13";
    private static final String USER = "openerp";
    private static final String PASSWORD = "openerp_dev_password";
    private static final String REDIS = "redis://:openerp_redis_password@localhost:6379";

    private static final UUID TENANT_A = UUID.fromString("a1000000-0000-4000-8000-000000000001");
    private static final UUID TENANT_B = UUID.fromString("b2000000-0000-4000-8000-000000000002");
    private static final UUID MAKER = UUID.fromString("00000000-0000-4000-8000-000000000011");
    private static final UUID CHECKER = UUID.fromString("00000000-0000-4000-8000-000000000012");
    private static final UUID UOM = UUID.fromString("c0000000-0000-4000-8000-000000000001");
    private static final UUID WH_A1 = UUID.fromString("a0000000-0000-4000-8000-000000000101");
    private static final UUID WH_A2 = UUID.fromString("a0000000-0000-4000-8000-000000000102");
    private static final UUID WH_B1 = UUID.fromString("b0000000-0000-4000-8000-000000000101");
    private static final UUID SKU_NONE = UUID.fromString("a0000000-0000-4000-8000-000000000201");
    private static final UUID SKU_LOT = UUID.fromString("a0000000-0000-4000-8000-000000000202");
    private static final UUID SKU_SERIAL = UUID.fromString("a0000000-0000-4000-8000-000000000203");
    private static final UUID SKU_CONC = UUID.fromString("a0000000-0000-4000-8000-000000000204");
    private static final UUID LOT_FAR = UUID.fromString("a0000000-0000-4000-8000-000000000301");
    private static final UUID LOT_NEAR = UUID.fromString("a0000000-0000-4000-8000-000000000302");
    private static final UUID SERIAL_OK = UUID.fromString("a0000000-0000-4000-8000-000000000401");
    private static final UUID SERIAL_WRONG = UUID.fromString("a0000000-0000-4000-8000-000000000402");
    private static final String SCHEMA_A = TenantSchemaResolver.schemaFor(TENANT_A, "inventory");
    private static final String SCHEMA_B = TenantSchemaResolver.schemaFor(TENANT_B, "inventory");

    private static final String ALL_PERMISSIONS = String.join(",",
        "inventory:warehouse:read", "inventory:warehouse:manage",
        "inventory:sku:read", "inventory:sku:manage",
        "inventory:stock:read", "inventory:stock:write",
        "inventory:reservation:manage",
        "inventory:voucher:read", "inventory:voucher:manage",
        "inventory:voucher:post", "inventory:voucher:approve",
        "inventory:stocktake:manage", "inventory:period:manage",
        "inventory:cost:view", "inventory:audit:read", "inventory:config:manage");

    private static final String NO_COST_PERMISSIONS = "inventory:warehouse:read,inventory:sku:read,"
        + "inventory:stock:read,inventory:voucher:read,inventory:voucher:manage,"
        + "inventory:voucher:post,inventory:voucher:approve,inventory:reservation:manage,"
        + "inventory:stocktake:manage,inventory:period:manage";

    private static final List<String> MIGRATIONS = List.of(
        "V1.0.0__inventory_master_schema.sql",
        "V1.0.1__inventory_ledger_balance.sql",
        "V1.0.2__inventory_vouchers.sql",
        "V1.0.3__inventory_audit_integration.sql",
        "V1.0.4__inventory_rls_immutability.sql",
        "V1.0.5__inventory_seed.sql",
        "V1.0.6__inventory_read_contracts.sql");

    private static UUID postedTransferVoucherId;

    @BeforeAll
    void provision() throws Exception {
        assertEquals("tenant_a1000000_inventory", SCHEMA_A);
        assertEquals("tenant_b2000000_inventory", SCHEMA_B);
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                s.execute("CREATE SCHEMA \"" + schema + "\"");
                s.execute("SET search_path TO \"" + schema + "\"");
                for (String file : MIGRATIONS) {
                    s.execute(readMigration(file));
                }
                s.execute("RESET search_path");
            }
            seedA(s);
            seedB(s);
        }
    }

    @AfterAll
    void cleanup() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_A + "\" CASCADE");
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_B + "\" CASCADE");
        }
    }

    private void seedA(Statement s) throws SQLException {
        String t = TENANT_A.toString();
        s.execute("SET search_path TO \"" + SCHEMA_A + "\"");
        s.execute("INSERT INTO warehouses (id,tenant_id,code,name,bin_mode) VALUES "
            + "('" + WH_A1 + "','" + t + "','WH1','Warehouse One','NONE'),"
            + "('" + WH_A2 + "','" + t + "','WH2','Warehouse Two','NONE')");
        s.execute("INSERT INTO skus (id,tenant_id,sku_code,name,base_uom_id,tracking_mode) VALUES "
            + "('" + SKU_NONE + "','" + t + "','SKU-NONE','Qty SKU','" + UOM + "','NONE'),"
            + "('" + SKU_LOT + "','" + t + "','SKU-LOT','Lot SKU','" + UOM + "','LOT_EXPIRY'),"
            + "('" + SKU_SERIAL + "','" + t + "','SKU-SERIAL','Serial SKU','" + UOM + "','SERIAL'),"
            + "('" + SKU_CONC + "','" + t + "','SKU-CONC','Concurrency SKU','" + UOM + "','NONE')");
        s.execute("INSERT INTO lots (id,tenant_id,sku_id,lot_no,expiry_date,qc_status,cost_status) VALUES "
            + "('" + LOT_FAR + "','" + t + "','" + SKU_LOT + "','LOT-FAR','2027-12-31','PASS','FINAL'),"
            + "('" + LOT_NEAR + "','" + t + "','" + SKU_LOT + "','LOT-NEAR','2026-12-20','PASS','FINAL')");
        s.execute("INSERT INTO serials (id,tenant_id,sku_id,serial_no,status,current_warehouse_id) VALUES "
            + "('" + SERIAL_OK + "','" + t + "','" + SKU_SERIAL + "','SER-OK','IN_STOCK','" + WH_A1 + "'),"
            + "('" + SERIAL_WRONG + "','" + t + "','" + SKU_SERIAL + "','SER-WRONG','IN_STOCK','" + WH_A2 + "')");
        s.execute("INSERT INTO stock_balances (id,tenant_id,warehouse_id,sku_id,on_hand_qty,reserved_qty,"
            + "available_qty,in_transit_qty,incoming_qty,avco_cost,stock_value) VALUES "
            + "('" + id("b01") + "','" + t + "','" + WH_A1 + "','" + SKU_NONE + "',24,5,19,0,0,10,240),"
            + "('" + id("b02") + "','" + t + "','" + WH_A2 + "','" + SKU_NONE + "',0,0,0,0,0,NULL,NULL),"
            + "('" + id("b03") + "','" + t + "','" + WH_A1 + "','" + SKU_CONC + "',1,0,1,0,0,5,5),"
            + "('" + id("b04") + "','" + t + "','" + WH_A1 + "','" + SKU_SERIAL + "',2,0,2,0,0,7,14)");
        s.execute("INSERT INTO stock_balances (id,tenant_id,warehouse_id,sku_id,lot_id,on_hand_qty,"
            + "reserved_qty,available_qty,in_transit_qty,incoming_qty,avco_cost,stock_value) VALUES "
            + "('" + id("b05") + "','" + t + "','" + WH_A1 + "','" + SKU_LOT + "','" + LOT_FAR
            + "',5,0,5,0,0,8,40),"
            + "('" + id("b06") + "','" + t + "','" + WH_A1 + "','" + SKU_LOT + "','" + LOT_NEAR
            + "',5,0,5,0,0,9,45)");
        s.execute("RESET search_path");
    }

    private void seedB(Statement s) throws SQLException {
        String t = TENANT_B.toString();
        s.execute("SET search_path TO \"" + SCHEMA_B + "\"");
        s.execute("INSERT INTO warehouses (id,tenant_id,code,name,bin_mode) VALUES "
            + "('" + WH_B1 + "','" + t + "','WH1','Tenant B Warehouse','NONE')");
        s.execute("INSERT INTO skus (id,tenant_id,sku_code,name,base_uom_id,tracking_mode) VALUES "
            + "('b0000000-0000-4000-8000-000000000201','" + t + "','SKU-NONE','B SKU','" + UOM + "','NONE')");
        s.execute("INSERT INTO stock_balances (id,tenant_id,warehouse_id,sku_id,on_hand_qty,reserved_qty,"
            + "available_qty,in_transit_qty,incoming_qty) VALUES "
            + "('b0000000-0000-4000-8000-000000000501','" + t + "','" + WH_B1
            + "','b0000000-0000-4000-8000-000000000201',99,0,99,0,0)");
        s.execute("RESET search_path");
    }

    private static UUID id(String tag) {
        return UUID.nameUUIDFromBytes(tag.getBytes(StandardCharsets.UTF_8));
    }

    private static String readMigration(String file) throws Exception {
        for (Path p : List.of(Path.of("migrations", file), Path.of("plugins", "inventory", "migrations", file))) {
            if (Files.exists(p)) {
                return Files.readString(p, StandardCharsets.UTF_8);
            }
        }
        throw new IllegalStateException("Migration not found: " + file);
    }

    private RequestSpecification request(UUID tenant, UUID user, String permissions) {
        return given()
            .contentType(ContentType.JSON)
            .header("X-Tenant-Id", tenant.toString())
            .header("X-User-Id", user.toString())
            .header("X-User-Permissions", permissions)
            .header("X-User-Roles", "inventory-manager");
    }

    private RequestSpecification request(UUID tenant, UUID user) {
        return request(tenant, user, ALL_PERMISSIONS);
    }

    private static Map<String, Object> body(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put((String) kv[i], kv[i + 1]);
        }
        return map;
    }

    @Test
    @Order(1)
    void buildAndFixtureSanity() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT count(*) FROM \"" + SCHEMA_A + "\".stock_balances")) {
            assertTrue(rs.next());
            assertTrue(rs.getInt(1) >= 5, "fixture balances must be seeded");
        }
    }

    @Test
    @Order(2)
    void tenantIsolationAndFourResponseTemplates() {
        JsonPath a = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/warehouses?page=0&size=20").then().statusCode(200)
            .extract().jsonPath();
        assertTrue(a.getBoolean("success"));
        assertEquals("INV_WAREHOUSE_LIST_SUCCESS", a.getString("code"));
        assertNotNull(a.get("data.items"));
        assertNotNull(a.get("data.page"));
        assertNotNull(a.get("data.size"));
        assertNotNull(a.get("data.total_items"));
        assertNotNull(a.get("data.total_pages"));
        List<String> codesA = a.getList("data.items.code", String.class);
        assertTrue(codesA.contains("WH1"));
        List<String> idsA = a.getList("data.items.id", String.class);
        assertFalse(idsA.contains(WH_B1.toString()), "tenant A must not see tenant B warehouse");

        JsonPath b = request(TENANT_B, CHECKER).when()
            .get("/api/v1/inventory/warehouses").then().statusCode(200).extract().jsonPath();
        List<String> idsB = b.getList("data.items.id", String.class);
        assertEquals(List.of(WH_B1.toString()), idsB);

        JsonPath single = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/warehouses/" + WH_A1).then().statusCode(200).extract().jsonPath();
        assertEquals("INV_WAREHOUSE_GET_SUCCESS", single.getString("code"));
        assertTrue(single.get("data.id") instanceof String);

        JsonPath error = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/warehouses/" + WH_B1).then().statusCode(404).extract().jsonPath();
        assertFalse(error.getBoolean("success"));
        assertEquals("INV_WAREHOUSE_NOT_FOUND", error.getString("code"));
        assertNotNull(error.get("errors"));
        assertNotNull(error.getString("timestamp"));
        assertFalse(error.getString("message").matches(".*[\\u0600-\\u06FF\\u1EA0-\\u1EFF].*"));

        JsonPath list = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/skus/" + SKU_NONE + "/uoms").then().statusCode(200).extract().jsonPath();
        assertTrue(list.get("data.items") instanceof List);
    }

    @Test
    @Order(3)
    void fiveIndicatorsAndCostFieldMasking() {
        JsonPath available = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/stock-balances/available?warehouse_id=" + WH_A1
                + "&sku_id=" + SKU_NONE).then().statusCode(200).extract().jsonPath();
        assertEquals("INV_AVAILABLE_GET_SUCCESS", available.getString("code"));
        assertEquals(24.0, available.getDouble("data.on_hand_qty"), 0.0001);
        assertEquals(5.0, available.getDouble("data.reserved_qty"), 0.0001);
        assertEquals(19.0, available.getDouble("data.available_qty"), 0.0001);
        assertEquals(0.0, available.getDouble("data.in_transit_qty"), 0.0001);
        assertEquals(0.0, available.getDouble("data.incoming_qty"), 0.0001);

        JsonPath withCost = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/stock-balances?warehouse_id=" + WH_A1
                + "&sku_id=" + SKU_NONE).then().statusCode(200).extract().jsonPath();
        Map<String, Object> item = withCost.get("data.items[0]");
        assertTrue(item.containsKey("unit_cost"), "cost viewer must receive unit_cost");
        assertTrue(item.containsKey("stock_value"));

        JsonPath withoutCost = request(TENANT_A, MAKER, NO_COST_PERMISSIONS).when()
            .get("/api/v1/inventory/stock-balances?warehouse_id=" + WH_A1
                + "&sku_id=" + SKU_NONE).then().statusCode(200).extract().jsonPath();
        Map<String, Object> itemNoCost = withoutCost.get("data.items[0]");
        assertFalse(itemNoCost.containsKey("unit_cost"), "non-cost viewer must not receive unit_cost");
        assertFalse(itemNoCost.containsKey("stock_value"));
    }

    @Test
    @Order(4)
    void reservationConcurrencyOnlyOneWins() throws Exception {
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Integer> statuses = java.util.Collections.synchronizedList(new ArrayList<>());
        List<String> codes = java.util.Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < threads; i++) {
            final int n = i;
            pool.submit(() -> {
                try {
                    Response r = request(TENANT_A, MAKER)
                        .body(body("warehouse_id", WH_A1.toString(),
                            "lines", List.of(body("sku_id", SKU_CONC.toString(), "qty", 1,
                                "uom_id", UOM.toString())),
                            "reference_type", "MANUAL",
                            "idempotency_key", "conc-run-" + n))
                        .when().post("/api/v1/inventory/reservations")
                        .then().extract().response();
                    statuses.add(r.statusCode());
                    codes.add(r.jsonPath().getString("code"));
                } catch (Exception e) {
                    statuses.add(0);
                    codes.add(String.valueOf(e.getClass().getSimpleName()));
                }
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(60, TimeUnit.SECONDS), "concurrency test must finish");
        assertEquals(threads, statuses.size());
        assertEquals(1, statuses.stream().filter(s -> s == 201).count(), "exactly one reservation must win");
        assertEquals(threads - 1, codes.stream()
            .filter(c -> "ERR_INSUFFICIENT_AVAILABLE_STOCK".equals(c)).count(),
            "all losers must return the standard insufficient-stock code");
        JsonPath after = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/stock-balances/available?warehouse_id=" + WH_A1
                + "&sku_id=" + SKU_CONC).then().statusCode(200).extract().jsonPath();
        assertEquals(1.0, after.getDouble("data.reserved_qty"), 0.0001);
        assertEquals(0.0, after.getDouble("data.available_qty"), 0.0001);
    }

    @Test
    @Order(5)
    void fefoAndSerialRules() {
        JsonPath issue = request(TENANT_A, MAKER).body(body(
            "voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", WH_A1.toString(),
            "lines", List.of(body("sku_id", SKU_LOT.toString(), "uom_id", UOM.toString(), "qty", 1))))
            .when().post("/api/v1/inventory/issues").then().statusCode(201).extract().jsonPath();
        String lotIssueId = issue.getString("data.id");
        assertNotNull(lotIssueId);
        JsonPath suggestions = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/issues/" + lotIssueId + "/picking-suggestions?strategy=FEFO")
            .then().statusCode(200).extract().jsonPath();
        assertEquals("INV_PICKING_SUGGESTIONS_SUCCESS", suggestions.getString("code"));
        List<String> lotIds = suggestions.getList("data.items.lot_id", String.class);
        assertFalse(lotIds.isEmpty());
        assertEquals(LOT_NEAR.toString(), lotIds.get(0), "FEFO must pick nearest expiry first");

        JsonPath serialIssue = request(TENANT_A, MAKER).body(body(
            "voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", WH_A1.toString(),
            "lines", List.of(body("sku_id", SKU_SERIAL.toString(), "uom_id", UOM.toString(), "qty", 1))))
            .when().post("/api/v1/inventory/issues").then().statusCode(201).extract().jsonPath();
        JsonPath rejected = request(TENANT_A, MAKER).body(body(
            "lines", List.of(body("line_id", firstLineId(serialIssue.getString("data.id")),
                "sku_id", SKU_SERIAL.toString(), "picked_qty", 1,
                "serial_ids", List.of(SERIAL_WRONG.toString())))))
            .when().post("/api/v1/inventory/issues/" + serialIssue.getString("data.id") + "/pick")
            .then().statusCode(422).extract().jsonPath();
        assertEquals("ERR_SERIAL_WRONG_WAREHOUSE", rejected.getString("code"));
    }

    @Test
    @Order(6)
    void twoStepTransferConservation() {
        JsonPath created = request(TENANT_A, MAKER).body(body(
            "from_warehouse_id", WH_A1.toString(),
            "to_warehouse_id", WH_A2.toString(),
            "mode", "TWO_STEP",
            "lines", List.of(body("sku_id", SKU_NONE.toString(), "uom_id", UOM.toString(), "qty", 2))))
            .when().post("/api/v1/inventory/transfers").then().statusCode(201).extract().jsonPath();
        String voucherId = created.getString("data.id");
        assertNotNull(voucherId);
        JsonPath dispatched = request(TENANT_A, MAKER).body(body("lines", List.of()))
            .when().post("/api/v1/inventory/transfers/" + voucherId + "/dispatch")
            .then().statusCode(200).extract().jsonPath();
        assertEquals("INV_TRANSFER_DISPATCHED", dispatched.getString("code"));
        JsonPath source = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/stock-balances/available?warehouse_id=" + WH_A1
                + "&sku_id=" + SKU_NONE).then().statusCode(200).extract().jsonPath();
        assertEquals(22.0, source.getDouble("data.on_hand_qty"), 0.0001);
        JsonPath transit = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/stock-balances/available?warehouse_id=" + WH_A2
                + "&sku_id=" + SKU_NONE).then().statusCode(200).extract().jsonPath();
        assertEquals(2.0, transit.getDouble("data.in_transit_qty"), 0.0001);

        Response received = request(TENANT_A, MAKER).body(body("lines", List.of()))
            .when().post("/api/v1/inventory/transfers/" + voucherId + "/receive");
        assertEquals(200, received.statusCode(), received.asString());
        postedTransferVoucherId = UUID.fromString(voucherId);
        JsonPath target = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/stock-balances/available?warehouse_id=" + WH_A2
                + "&sku_id=" + SKU_NONE).then().statusCode(200).extract().jsonPath();
        assertEquals(2.0, target.getDouble("data.on_hand_qty"), 0.0001);
        assertEquals(0.0, target.getDouble("data.in_transit_qty"), 0.0001);
    }

    @Test
    @Order(7)
    void blindCountHidesSystemQuantityAndPostsGain() {
        JsonPath session = request(TENANT_A, MAKER).body(body(
            "warehouse_id", WH_A2.toString(), "scope_type", "FULL", "blind_count", true,
            "freeze_bins", false, "employee_ids", List.of(MAKER.toString())))
            .when().post("/api/v1/inventory/stocktakes").then().statusCode(201).extract().jsonPath();
        String sessionId = session.getString("data.id");
        assertNotNull(sessionId);
        request(TENANT_A, MAKER).when()
            .post("/api/v1/inventory/stocktakes/" + sessionId + "/start")
            .then().statusCode(200);
        JsonPath lines = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/stocktakes/" + sessionId + "/lines").then().statusCode(200)
            .extract().jsonPath();
        List<Map<String, Object>> items = lines.getList("data.items");
        assertFalse(items.isEmpty());
        for (Map<String, Object> line : items) {
            assertFalse(line.containsKey("system_qty"), "blind lines must omit system_qty");
            assertFalse(line.containsKey("variance_qty"), "blind lines must omit variance_qty");
        }
        String lineId = (String) items.get(0).get("id");
        request(TENANT_A, MAKER).body(body("lines", List.of(body("line_id", lineId, "counted_qty", 9))))
            .when().post("/api/v1/inventory/stocktakes/" + sessionId + "/counts")
            .then().statusCode(200);
        request(TENANT_A, MAKER).when()
            .post("/api/v1/inventory/stocktakes/" + sessionId + "/review").then().statusCode(200);
        JsonPath approved = request(TENANT_A, CHECKER).when()
            .post("/api/v1/inventory/stocktakes/" + sessionId + "/approve")
            .then().statusCode(200).extract().jsonPath();
        assertEquals("INV_STOCKTAKE_POSTED", approved.getString("code"));
        JsonPath vouchers = request(TENANT_A, CHECKER).when()
            .get("/api/v1/inventory/stocktakes/" + sessionId + "/vouchers").then().statusCode(200)
            .extract().jsonPath();
        assertFalse(vouchers.getList("data.items").isEmpty(), "gain voucher must be generated");
    }

    @Test
    @Order(8)
    void sodImmutabilityAndPeriodClose() throws Exception {
        request(TENANT_A, MAKER).body(body("name", "Warehouse One Updated"))
            .when().put("/api/v1/inventory/warehouses/" + WH_A1).then().statusCode(200);
        JsonPath audit = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/audit?entity_type=WAREHOUSE&entity_id=" + WH_A1)
            .then().statusCode(200).extract().jsonPath();
        assertFalse(audit.getList("data.items").isEmpty(), "policy change must write audit diff row");

        JsonPath issue = request(TENANT_A, MAKER).body(body(
            "voucher_type", "DISPOSAL_OUT",
            "from_warehouse_id", WH_A1.toString(),
            "lines", List.of(body("sku_id", SKU_NONE.toString(), "uom_id", UOM.toString(), "qty", 1))))
            .when().post("/api/v1/inventory/issues").then().statusCode(201).extract().jsonPath();
        String id = issue.getString("data.id");
        request(TENANT_A, MAKER).body(body("lines", List.of(body(
            "line_id", firstLineId(id), "picked_qty", 1))))
            .when().post("/api/v1/inventory/issues/" + id + "/pick").then().statusCode(200);
        JsonPath sod = request(TENANT_A, MAKER).when()
            .post("/api/v1/inventory/issues/" + id + "/post").then().statusCode(403)
            .extract().jsonPath();
        assertEquals("SOD_VIOLATION", sod.getString("code"));

        boolean blocked = false;
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("UPDATE \"" + SCHEMA_A + "\".stock_ledger_entries SET qty_delta = qty_delta "
                + "WHERE id = (SELECT min(id) FROM \"" + SCHEMA_A + "\".stock_ledger_entries)");
        } catch (SQLException e) {
            blocked = e.getMessage().contains("immutable");
        }
        assertTrue(blocked, "append-only ledger trigger must reject UPDATE");

        Instant closedUntil = Instant.now().plus(1, ChronoUnit.HOURS);
        JsonPath period = request(TENANT_A, MAKER).body(body(
            "period_month", "2026-12-01", "closed_until", closedUntil.toString()))
            .when().post("/api/v1/inventory/period-locks").then().statusCode(201).extract().jsonPath();
        assertEquals("INV_PERIOD_CLOSED", period.getString("code"));
        JsonPath reversed = request(TENANT_A, MAKER).body(body("reason", "audit"))
            .when().post("/api/v1/inventory/vouchers/" + postedTransferVoucherId + "/reverse")
            .then().statusCode(422).extract().jsonPath();
        assertEquals("ERR_PERIOD_CLOSED", reversed.getString("code"));

        JsonPath sameActorUnlock = request(TENANT_A, MAKER).body(body(
            "reason", "correction", "checker_user_id", MAKER.toString()))
            .when().post("/api/v1/inventory/period-locks/" + period.getString("data.id") + "/unlock")
            .then().statusCode(403).extract().jsonPath();
        assertEquals("SOD_VIOLATION", sameActorUnlock.getString("code"));
    }

    private String firstLineId(String voucherId) {
        JsonPath get = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/issues/" + voucherId).then().statusCode(200).extract().jsonPath();
        // Line ids are exposed through receipt lines listing (same voucher table).
        JsonPath lines = request(TENANT_A, MAKER).when()
            .get("/api/v1/inventory/receipts/" + voucherId + "/lines").then().statusCode(200)
            .extract().jsonPath();
        List<String> ids = lines.getList("data.items.id", String.class);
        assertFalse(ids.isEmpty());
        return ids.get(0);
    }
}
