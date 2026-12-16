package com.vn9melody.openerp.plugins.inventory;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * Sprint 13 rework (BUG-352..355) proof on REAL PostgreSQL + Redis.
 * Runs against openerp_test_s13 with schemas provisioned from the 7 migrations;
 * fixtures are seeded through JDBC. No H2, no mock repositories.
 */
@QuarkusTest
@TestProfile(InventoryRealDbIntegrationTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InventoryReworkIntegrationTest {

    private static final String URL = "jdbc:postgresql://localhost:5432/openerp_test_s13";
    private static final String USER = "openerp";
    private static final String PASSWORD = "openerp_dev_password";

    private static final UUID TENANT_C = UUID.fromString("c3000000-0000-4000-8000-000000000003");
    private static final UUID TENANT_D = UUID.fromString("d4000000-0000-4000-8000-000000000004");
    private static final UUID MAKER = UUID.fromString("00000000-0000-4000-8000-000000000021");
    private static final UUID CHECKER = UUID.fromString("00000000-0000-4000-8000-000000000022");
    private static final UUID THIRD = UUID.fromString("00000000-0000-4000-8000-000000000023");
    private static final UUID UOM = UUID.fromString("c0000000-0000-4000-8000-000000000011");
    private static final UUID RWH1 = UUID.fromString("c0000000-0000-4000-8000-000000000101");
    private static final UUID RWH2 = UUID.fromString("c0000000-0000-4000-8000-000000000102");
    private static final UUID RWH3 = UUID.fromString("c0000000-0000-4000-8000-000000000103");
    private static final UUID RSKU1 = UUID.fromString("c0000000-0000-4000-8000-000000000201");
    private static final UUID RSKU2 = UUID.fromString("c0000000-0000-4000-8000-000000000202");
    private static final UUID RSKU3 = UUID.fromString("c0000000-0000-4000-8000-000000000203");
    private static final UUID RSKU4 = UUID.fromString("c0000000-0000-4000-8000-000000000204");
    private static final UUID RLOT1 = UUID.fromString("c0000000-0000-4000-8000-000000000301");
    private static final UUID RLOT2 = UUID.fromString("c0000000-0000-4000-8000-000000000302");
    private static final UUID RLOT3 = UUID.fromString("c0000000-0000-4000-8000-000000000303");
    private static final UUID RZONE = UUID.fromString("c0000000-0000-4000-8000-000000000401");
    private static final UUID RRACK = UUID.fromString("c0000000-0000-4000-8000-000000000402");
    private static final String SCHEMA_C = TenantSchemaResolver.schemaFor(TENANT_C, "inventory");
    private static final String SCHEMA_D = TenantSchemaResolver.schemaFor(TENANT_D, "inventory");

    private static final String ALL_PERMISSIONS = String.join(",",
        "inventory:warehouse:read", "inventory:warehouse:manage",
        "inventory:sku:read", "inventory:sku:manage",
        "inventory:stock:read", "inventory:stock:write",
        "inventory:reservation:manage",
        "inventory:voucher:read", "inventory:voucher:manage",
        "inventory:voucher:post", "inventory:voucher:approve",
        "inventory:stocktake:manage", "inventory:period:manage",
        "inventory:cost:view", "inventory:audit:read", "inventory:config:manage");

    private static final List<String> MIGRATIONS = List.of(
        "V1.0.0__inventory_master_schema.sql",
        "V1.0.1__inventory_ledger_balance.sql",
        "V1.0.2__inventory_vouchers.sql",
        "V1.0.3__inventory_audit_integration.sql",
        "V1.0.4__inventory_rls_immutability.sql",
        "V1.0.5__inventory_seed.sql",
        "V1.0.6__inventory_read_contracts.sql");

    private String issuedVoucherId;
    private String issuedLineId;

    @BeforeAll
    void provision() throws Exception {
        assertEquals("tenant_c3000000_inventory", SCHEMA_C);
        assertEquals("tenant_d4000000_inventory", SCHEMA_D);
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_C, SCHEMA_D)) {
                s.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                s.execute("CREATE SCHEMA \"" + schema + "\"");
                s.execute("SET search_path TO \"" + schema + "\"");
                for (String file : MIGRATIONS) {
                    s.execute(readMigration(file));
                }
                s.execute("RESET search_path");
            }
            seedC(s);
        }
    }

    @AfterAll
    void cleanup() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_C + "\" CASCADE");
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_D + "\" CASCADE");
        }
    }

    private void seedC(Statement s) throws SQLException {
        String t = TENANT_C.toString();
        s.execute("SET search_path TO \"" + SCHEMA_C + "\"");
        s.execute("INSERT INTO warehouses (id,tenant_id,code,name,bin_mode) VALUES "
            + "('" + RWH1 + "','" + t + "','RWH1','Reward WH1','SIMPLE'),"
            + "('" + RWH2 + "','" + t + "','RWH2','Reward WH2','SIMPLE'),"
            + "('" + RWH3 + "','" + t + "','RWH3','Reward WH3','NONE')");
        s.execute("INSERT INTO skus (id,tenant_id,sku_code,name,base_uom_id,tracking_mode,min_qty) VALUES "
            + "('" + RSKU1 + "','" + t + "','RSKU1','Reward Sku One','" + UOM + "','NONE',100),"
            + "('" + RSKU2 + "','" + t + "','RSKU2','Reward Sku Two','" + UOM + "','LOT_EXPIRY',0),"
            + "('" + RSKU3 + "','" + t + "','RSKU3','Reward Sku Three','" + UOM + "','NONE',0),"
            + "('" + RSKU4 + "','" + t + "','RSKU4','Reward Sku Four','" + UOM + "','NONE',0)");
        s.execute("INSERT INTO sku_uoms (id,tenant_id,sku_id,uom_id,uom_code,conversion_factor,is_base) VALUES "
            + "('" + id("uom1") + "','" + t + "','" + RSKU1 + "','" + UOM + "','CAI',1,true),"
            + "('" + id("uom2") + "','" + t + "','" + RSKU2 + "','" + UOM + "','CAI',1,true)");
        s.execute("INSERT INTO lots (id,tenant_id,sku_id,lot_no,expiry_date,qc_status,cost_status) VALUES "
            + "('" + RLOT1 + "','" + t + "','" + RSKU2 + "','RLOT-FAR','2027-12-31','PASS','FINAL'),"
            + "('" + RLOT2 + "','" + t + "','" + RSKU2 + "','RLOT-NEAR','2026-12-20','PASS','FINAL'),"
            + "('" + RLOT3 + "','" + t + "','" + RSKU2 + "','RLOT-BLOCK','2026-01-01','BLOCKED','FINAL')");
        s.execute("INSERT INTO serials (id,tenant_id,sku_id,serial_no,status,current_warehouse_id) VALUES "
            + "('" + id("ser1") + "','" + t + "','" + RSKU3 + "','RSER-1','IN_STOCK','" + RWH2 + "'),"
            + "('" + id("ser2") + "','" + t + "','" + RSKU3 + "','RSER-2','IN_STOCK','" + RWH2 + "'),"
            + "('" + id("ser3") + "','" + t + "','" + RSKU3 + "','RSER-3','ISSUED','" + RWH2 + "')");
        s.execute("INSERT INTO warehouse_zones (id,tenant_id,warehouse_id,code,name) VALUES "
            + "('" + RZONE + "','" + t + "','" + RWH2 + "','RZ1','Reward Zone 1')");
        s.execute("INSERT INTO warehouse_racks (id,tenant_id,warehouse_id,zone_id,code,name) VALUES "
            + "('" + RRACK + "','" + t + "','" + RWH2 + "','" + RZONE + "','RR1','Reward Rack 1')");
        s.execute("INSERT INTO warehouse_bins (id,tenant_id,warehouse_id,zone_id,rack_id,code,name,is_default,is_frozen) VALUES "
            + "('" + id("bin1") + "','" + t + "','" + RWH2 + "','" + RZONE + "','" + RRACK + "','RBIN-1','Reward Bin 1',true,false),"
            + "('" + id("bin2") + "','" + t + "','" + RWH2 + "',NULL,NULL,'RBIN-2','Reward Bin 2',false,true),"
            + "('" + id("bin3") + "','" + t + "','" + RWH2 + "',NULL,NULL,'RBIN-3',NULL,false,false)");
        s.execute("INSERT INTO stock_balances (id,tenant_id,warehouse_id,sku_id,lot_id,on_hand_qty,reserved_qty,"
            + "available_qty,in_transit_qty,incoming_qty,avco_cost,stock_value) VALUES "
            + "('" + id("bal1") + "','" + t + "','" + RWH1 + "','" + RSKU1 + "',NULL,10,0,10,0,0,5,50),"
            + "('" + id("bal2") + "','" + t + "','" + RWH1 + "','" + RSKU2 + "','" + RLOT2
            + "',5,0,5,0,0,8,40),"
            + "('" + id("bal3") + "','" + t + "','" + RWH2 + "','" + RSKU3 + "',NULL,8,0,8,0,0,7,56),"
            + "('" + id("bal4") + "','" + t + "','" + RWH3 + "','" + RSKU4 + "',NULL,100,0,100,0,0,1,100)");
        Instant t0 = Instant.now().minus(3, ChronoUnit.DAYS);
        seedLedger(s, "r-a", new BigDecimal("10"), new BigDecimal("10"), t0, "RECEIPT", "PURCHASE_IN");
        seedLedger(s, "r-b", new BigDecimal("-2"), new BigDecimal("8"), t0.plusSeconds(10), "ISSUE", "DELIVERY_OUT");
        seedLedger(s, "r-c", new BigDecimal("1"), new BigDecimal("9"), t0.plusSeconds(20), "RECEIPT", "PURCHASE_IN");
        Instant now = Instant.now();
        s.execute("INSERT INTO inventory_audit_logs (tenant_id,entity_type,entity_id,action,before_data,"
            + "after_data,reason,actor_id,created_at) VALUES "
            + "('" + t + "','WAREHOUSE','" + RWH1 + "','UPDATE',"
            + "'{\"name\":\"Old\",\"require_qc\":false}'::jsonb,"
            + "'{\"name\":\"New\",\"require_qc\":false}'::jsonb,"
            + "'audit-one','" + MAKER + "','" + now.minus(3, ChronoUnit.MINUTES) + "'),"
            + "('" + t + "','WAREHOUSE','" + RWH1 + "','STATUS_CHANGE',"
            + "'{\"is_active\":true,\"note\":null}'::jsonb,"
            + "'{\"is_active\":false,\"note\":\"x\"}'::jsonb,"
            + "NULL,'" + CHECKER + "','" + now.minus(2, ChronoUnit.MINUTES) + "'),"
            + "('" + t + "','SKU','" + RSKU1 + "','UPDATE',"
            + "'\"old\"'::jsonb,'\"new\"'::jsonb,'audit-scalar','" + MAKER + "','"
            + now.minus(1, ChronoUnit.MINUTES) + "')");
        s.execute("RESET search_path");
    }

    private void seedLedger(Statement s, String tag, BigDecimal delta, BigDecimal after,
                            Instant postingAt, String movement, String voucherType) throws SQLException {
        s.execute("INSERT INTO stock_ledger_entries (tenant_id,posting_at,posted_at,warehouse_id,sku_id,"
            + "qty_delta,qty_after,movement_type,voucher_type,voucher_id,lineage_hash,idempotency_key,created_by) "
            + "VALUES ('" + TENANT_C + "','" + postingAt + "','" + postingAt + "','" + RWH1 + "','" + RSKU1
            + "'," + delta + "," + after + ",'" + movement + "','" + voucherType + "','" + id("v-" + tag)
            + "','hash-" + tag + "','idem-" + tag + "','" + MAKER + "')");
    }

    private RequestSpecification request(UUID tenant, UUID user) {
        return given()
            .contentType(ContentType.JSON)
            .header("X-Tenant-Id", tenant.toString())
            .header("X-User-Id", user.toString())
            .header("X-User-Permissions", ALL_PERMISSIONS)
            .header("X-User-Roles", "inventory-manager");
    }

    private RequestSpecification request() {
        return request(TENANT_C, MAKER);
    }

    private static Map<String, Object> body(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put((String) kv[i], kv[i + 1]);
        }
        return map;
    }

    private static UUID id(String tag) {
        return UUID.nameUUIDFromBytes(tag.getBytes(StandardCharsets.UTF_8));
    }

    private static BigDecimal dec(Object value) {
        return new BigDecimal(String.valueOf(value));
    }

    private static String readMigration(String file) throws Exception {
        for (Path p : List.of(Path.of("migrations", file), Path.of("plugins", "inventory", "migrations", file))) {
            if (Files.exists(p)) {
                return Files.readString(p, StandardCharsets.UTF_8);
            }
        }
        throw new IllegalStateException("Migration not found: " + file);
    }

    private void assertPageInvariant(String path, int expectedItems, int expectedPage, int expectedSize,
                                     int expectedTotalItems, int expectedTotalPages) {
        JsonPath res = request().when().get(path).then().statusCode(200).extract().jsonPath();
        assertTrue(res.getBoolean("success"));
        assertEquals(expectedItems, res.getList("data.items").size(), path + " items");
        assertEquals(expectedPage, res.getInt("data.page"), path + " page");
        assertEquals(expectedSize, res.getInt("data.size"), path + " size");
        assertEquals(expectedTotalItems, res.getLong("data.total_items"), path + " total_items");
        assertEquals(expectedTotalPages, res.getInt("data.total_pages"), path + " total_pages");
    }

    // ---------------------------------------------------------------------
    // BUG-353 / pagination invariants
    // ---------------------------------------------------------------------

    @Test
    @Order(1)
    void paginationTotalItemsAndTotalPagesAreReal() {
        // Warehouses: 3 rows, size=2 -> page0 has 2, page1 has 1.
        assertPageInvariant("/api/v1/inventory/warehouses?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/warehouses?page=1&size=2", 1, 1, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/warehouses?q=RWH1", 1, 0, 20, 1, 1);
        // effective page/size normalization.
        assertPageInvariant("/api/v1/inventory/warehouses?page=-5&size=-1", 3, 0, 20, 3, 1);

        // SKUs: 4 rows; filter reduces count.
        assertPageInvariant("/api/v1/inventory/skus?page=0&size=2", 2, 0, 2, 4, 2);
        assertPageInvariant("/api/v1/inventory/skus?q=RSKU4", 1, 0, 20, 1, 1);
        assertPageInvariant("/api/v1/inventory/skus?tracking_mode=LOT_EXPIRY", 1, 0, 20, 1, 1);

        // Stock balances: 4 rows, post-query filters applied before count.
        assertPageInvariant("/api/v1/inventory/stock-balances?page=0&size=3", 3, 0, 3, 4, 2);
        assertPageInvariant("/api/v1/inventory/stock-balances?page=1&size=3", 1, 1, 3, 4, 2);
        assertPageInvariant("/api/v1/inventory/stock-balances?below_min=true&size=2", 1, 0, 2, 1, 1);
        assertPageInvariant("/api/v1/inventory/stock-balances?near_expiry=true&size=2", 1, 0, 2, 1, 1);
        assertPageInvariant("/api/v1/inventory/stock-balances?page=-2&size=0", 4, 0, 20, 4, 1);

        // Receipts: create 3, one submitted -> filter reduces total.
        List<String> receiptIds = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            JsonPath created = request().body(body(
                "voucher_type", "PURCHASE_IN", "warehouse_id", RWH1.toString(),
                "reference_code", "REF-R" + i,
                "lines", List.of(body("sku_id", RSKU1.toString(), "uom_id", UOM.toString(),
                    "expected_qty", 5, "unit_cost", 2))))
                .when().post("/api/v1/inventory/receipts").then().statusCode(201).extract().jsonPath();
            receiptIds.add(created.getString("data.id"));
        }
        request().when().post("/api/v1/inventory/receipts/" + receiptIds.get(0) + "/submit")
            .then().statusCode(200);
        assertPageInvariant("/api/v1/inventory/receipts?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/receipts?page=1&size=2", 1, 1, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/receipts?status=READY_TO_RECEIVE", 1, 0, 20, 1, 1);
        assertPageInvariant("/api/v1/inventory/receipts?voucher_type=PURCHASE_IN", 3, 0, 20, 3, 1);

        // Issues: 2 DELIVERY_OUT + 1 DISPOSAL_OUT.
        for (int i = 0; i < 3; i++) {
            String type = i == 2 ? "DISPOSAL_OUT" : "DELIVERY_OUT";
            request().body(body("voucher_type", type, "from_warehouse_id", RWH1.toString(),
                "lines", List.of(body("sku_id", RSKU1.toString(), "uom_id", UOM.toString(), "qty", 1))))
                .when().post("/api/v1/inventory/issues").then().statusCode(201);
        }
        assertPageInvariant("/api/v1/inventory/issues?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/issues?page=1&size=2", 1, 1, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/issues?voucher_type=DISPOSAL_OUT", 1, 0, 20, 1, 1);

        // Transfers: 3 outgoing rows; direction filter.
        for (int i = 0; i < 3; i++) {
            request().body(body("from_warehouse_id", RWH2.toString(), "to_warehouse_id", RWH1.toString(),
                "mode", "TWO_STEP",
                "lines", List.of(body("sku_id", RSKU3.toString(), "uom_id", UOM.toString(), "qty", 1))))
                .when().post("/api/v1/inventory/transfers").then().statusCode(201);
        }
        assertPageInvariant("/api/v1/inventory/transfers?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/transfers?page=1&size=2", 1, 1, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/transfers?direction=incoming", 0, 0, 20, 0, 0);
        assertPageInvariant("/api/v1/inventory/transfers?direction=outgoing", 3, 0, 20, 3, 1);

        // Stocktakes: 2 for RWH1 + 1 for RWH2.
        for (int i = 0; i < 3; i++) {
            request().body(body("warehouse_id", i == 2 ? RWH2.toString() : RWH1.toString(),
                "scope_type", "FULL", "blind_count", false, "freeze_bins", false))
                .when().post("/api/v1/inventory/stocktakes").then().statusCode(201);
        }
        assertPageInvariant("/api/v1/inventory/stocktakes?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/stocktakes?page=1&size=2", 1, 1, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/stocktakes?warehouse_id=" + RWH1, 2, 0, 20, 2, 1);

        // Stock card: 3 seeded ledger rows; balance before/after present.
        assertPageInvariant("/api/v1/inventory/stock-card?sku_id=" + RSKU1 + "&page=0&size=2",
            2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/stock-card?sku_id=" + RSKU1 + "&page=1&size=2",
            1, 1, 2, 3, 2);
        JsonPath card = request().when()
            .get("/api/v1/inventory/stock-card?sku_id=" + RSKU1 + "&page=0&size=2")
            .then().statusCode(200).extract().jsonPath();
        for (Map<String, Object> item : card.<Map<String, Object>>getList("data.items")) {
            BigDecimal before = dec(item.get("balance_before"));
            BigDecimal after = dec(item.get("balance_after"));
            BigDecimal delta = dec(item.get("qty_delta"));
            assertEquals(0, before.add(delta).compareTo(after),
                "balance_before + qty_delta must equal balance_after");
        }

        // XNT: 4 SKU rows, filter reduces count.
        Instant from = Instant.now().minus(10, ChronoUnit.DAYS);
        Instant to = Instant.now().plus(1, ChronoUnit.HOURS);
        String xntBase = "/api/v1/inventory/reports/xnt?from=" + from + "&to=" + to;
        assertPageInvariant(xntBase + "&page=0&size=2", 2, 0, 2, 4, 2);
        assertPageInvariant(xntBase + "&page=1&size=2", 2, 1, 2, 4, 2);
        assertPageInvariant(xntBase + "&sku_id=" + RSKU1, 1, 0, 20, 1, 1);

        // Aging: 4 on-hand balances; bucket filter reduces count.
        assertPageInvariant("/api/v1/inventory/reports/aging?page=0&size=2", 2, 0, 2, 4, 2);
        assertPageInvariant("/api/v1/inventory/reports/aging?page=1&size=2", 2, 1, 2, 4, 2);
        assertPageInvariant("/api/v1/inventory/reports/aging?bucket=NO_EXPIRY", 3, 0, 20, 3, 1);

        // Period locks: 3 rows (closed_until in the past to avoid blocking postings).
        for (String month : List.of("2040-01-01", "2040-02-01", "2040-03-01")) {
            request().body(body("period_month", month, "closed_until", "2020-01-01T00:00:00Z"))
                .when().post("/api/v1/inventory/period-locks").then().statusCode(201);
        }
        assertPageInvariant("/api/v1/inventory/period-locks?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/period-locks?page=1&size=2", 1, 1, 2, 3, 2);

        // Audit: 3 seeded rows, size=1 -> total_pages >= 2 (pageThrough can read all).
        assertPageInvariant("/api/v1/inventory/audit?page=0&size=1", 1, 0, 1, 3, 3);
        assertPageInvariant("/api/v1/inventory/audit?page=2&size=1", 1, 2, 1, 3, 3);
        JsonPath trimmedAudit = request().queryParam("entity_type", " warehouse ")
            .when().get("/api/v1/inventory/audit").then().statusCode(200).extract().jsonPath();
        assertEquals(2, trimmedAudit.getLong("data.total_items"), "entity_type must be trimmed+uppercased");
        assertEquals(2, trimmedAudit.getList("data.items").size());
        assertPageInvariant("/api/v1/inventory/audit?auditTab=lineage&size=2", 2, 0, 2, 3, 2);
        JsonPath badAudit = request().when()
            .get("/api/v1/inventory/audit?entity_id=not-a-uuid").then().statusCode(400).extract().jsonPath();
        assertFalse(badAudit.getBoolean("success"));
        assertEquals("INV_VALIDATION_REQUIRED", badAudit.getString("code"));
        assertEquals("entity_id", badAudit.getString("errors[0].field"));
        assertEquals("INV_VALIDATION_REQUIRED", badAudit.getString("errors[0].code"));

        // Reservations: 2 MANUAL + 1 SALES.
        for (int i = 0; i < 3; i++) {
            request().body(body("warehouse_id", RWH3.toString(),
                "reference_type", i == 2 ? "SALES" : "MANUAL",
                "idempotency_key", "rework-res-" + i,
                "lines", List.of(body("sku_id", RSKU4.toString(), "uom_id", UOM.toString(), "qty", 1))))
                .when().post("/api/v1/inventory/reservations").then().statusCode(201);
        }
        assertPageInvariant("/api/v1/inventory/reservations?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/reservations?page=1&size=2", 1, 1, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/reservations?reference_type=SALES", 1, 0, 20, 1, 1);

        // Bins / lots / serials.
        assertPageInvariant("/api/v1/inventory/warehouses/" + RWH2 + "/bins?page=0&size=2",
            2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/warehouses/" + RWH2 + "/bins?page=1&size=2",
            1, 1, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/lots?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/lots?qc_status=BLOCKED", 1, 0, 20, 1, 1);
        assertPageInvariant("/api/v1/inventory/serials?page=0&size=2", 2, 0, 2, 3, 2);
        assertPageInvariant("/api/v1/inventory/serials?status=IN_STOCK", 2, 0, 20, 2, 1);
    }

    // ---------------------------------------------------------------------
    // BUG-352 / issue lines + pick flow
    // ---------------------------------------------------------------------

    @Test
    @Order(2)
    void issueLinesAndPickFlow() {
        JsonPath issue = request().body(body(
            "voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", RWH1.toString(),
            "reference_code", "ISSUE-REF-1",
            "lines", List.of(
                body("sku_id", RSKU1.toString(), "uom_id", UOM.toString(), "qty", 1),
                body("sku_id", RSKU2.toString(), "uom_id", UOM.toString(), "qty", 1))))
            .when().post("/api/v1/inventory/issues").then().statusCode(201).extract().jsonPath();
        String id = issue.getString("data.id");
        issuedVoucherId = id;

        JsonPath voucher = request().when()
            .get("/api/v1/inventory/issues/" + id).then().statusCode(200).extract().jsonPath();
        assertFalse(voucher.getMap("data").containsKey("lines"),
            "GET /issues/{id} stays VoucherDto without embedded lines");

        JsonPath lines = request().when()
            .get("/api/v1/inventory/issues/" + id + "/lines").then().statusCode(200).extract().jsonPath();
        assertEquals("INV_ISSUE_GET_SUCCESS", lines.getString("code"));
        List<Map<String, Object>> items = lines.getList("data.items");
        assertEquals(2, items.size());
        assertEquals(1, ((Number) items.get(0).get("line_no")).intValue());
        assertEquals(2, ((Number) items.get(1).get("line_no")).intValue());
        assertEquals(RSKU1.toString(), items.get(0).get("sku_id"));
        assertEquals("RSKU1", items.get(0).get("sku_code"));
        assertEquals(id, items.get(0).get("voucher_id"));
        assertEquals(UOM.toString(), items.get(0).get("uom_id"));
        assertEquals(RSKU2.toString(), items.get(1).get("sku_id"));
        assertEquals("RSKU2", items.get(1).get("sku_code"));
        String lineId = String.valueOf(items.get(0).get("id"));
        issuedLineId = lineId;

        JsonPath picked = request().body(body("lines", List.of(
            body("line_id", lineId, "picked_qty", 1)), "idempotency_key", "pick-rework-1"))
            .when().post("/api/v1/inventory/issues/" + id + "/pick")
            .then().statusCode(200).extract().jsonPath();
        assertEquals("INV_ISSUE_PICKED", picked.getString("code"));
        assertEquals("READY_TO_DISPATCH", picked.getString("data.status"));

        JsonPath linesAfter = request().when()
            .get("/api/v1/inventory/issues/" + id + "/lines").then().statusCode(200).extract().jsonPath();
        List<Map<String, Object>> afterItems = linesAfter.getList("data.items");
        assertEquals(0, dec(afterItems.get(0).get("actual_qty")).compareTo(BigDecimal.ONE));
        assertFalse(afterItems.get(0).containsKey("picked_qty"),
            "issue line exposes actual_qty, never picked_qty");

        // Missing voucher -> 404 JSON envelope (not HTML), tenant-isolated.
        String fake = UUID.randomUUID().toString();
        JsonPath notFound = request().when()
            .get("/api/v1/inventory/issues/" + fake + "/lines")
            .then().statusCode(404).extract().jsonPath();
        assertFalse(notFound.getBoolean("success"));
        assertEquals("ERR_VOUCHER_NOT_FOUND", notFound.getString("code"));
        assertEquals(fake, notFound.getString("params.voucher_id"));

        JsonPath crossTenant = request(TENANT_D, CHECKER).when()
            .get("/api/v1/inventory/issues/" + id + "/lines")
            .then().statusCode(404).extract().jsonPath();
        assertEquals("ERR_VOUCHER_NOT_FOUND", crossTenant.getString("code"));
    }

    // ---------------------------------------------------------------------
    // BUG-354 / DTO enrichment + audit contract
    // ---------------------------------------------------------------------

    @Test
    @Order(3)
    void enrichedDtosExposeRealData() {
        // Warehouse status/branch_name.
        JsonPath wh = request().when()
            .get("/api/v1/inventory/warehouses/" + RWH1).then().statusCode(200).extract().jsonPath();
        assertEquals("ACTIVE", wh.getString("data.status"));
        assertTrue(wh.getBoolean("data.is_active"));
        assertFalse(wh.getMap("data").containsKey("branch_name"));

        // SKU base_uom/status; category_name omitted (no Sprint 13 source).
        JsonPath sku = request().when()
            .get("/api/v1/inventory/skus/" + RSKU1).then().statusCode(200).extract().jsonPath();
        assertEquals("CAI", sku.getString("data.base_uom"));
        assertEquals("ACTIVE", sku.getString("data.status"));
        assertFalse(sku.getMap("data").containsKey("category_name"));

        // Stock balance codes/names/lot_no.
        JsonPath bal = request().when()
            .get("/api/v1/inventory/stock-balances?warehouse_id=" + RWH1 + "&sku_id=" + RSKU2)
            .then().statusCode(200).extract().jsonPath();
        Map<String, Object> balItem = bal.getMap("data.items[0]");
        assertEquals("RWH1", balItem.get("warehouse_code"));
        assertEquals("RSKU2", balItem.get("sku_code"));
        assertEquals("Reward Sku Two", balItem.get("sku_name"));
        assertEquals("RLOT-NEAR", balItem.get("lot_no"));

        // Bin name/zone_id/rack_id, legacy is_frozen/is_default, no alias frozen.
        JsonPath bins = request().when()
            .get("/api/v1/inventory/warehouses/" + RWH2 + "/bins?size=20")
            .then().statusCode(200).extract().jsonPath();
        List<Map<String, Object>> binItems = bins.getList("data.items");
        Map<String, Object> defaultBin = binItems.stream()
            .filter(b -> "RBIN-1".equals(b.get("code"))).findFirst().orElseThrow();
        assertEquals("Reward Bin 1", defaultBin.get("name"));
        assertTrue((Boolean) defaultBin.get("is_default"));
        assertTrue(defaultBin.containsKey("is_frozen"));
        assertFalse(defaultBin.containsKey("frozen"));
        Map<String, Object> unnamedBin = binItems.stream()
            .filter(b -> "RBIN-3".equals(b.get("code"))).findFirst().orElseThrow();
        assertEquals("RBIN-3", unnamedBin.get("name"));
        assertEquals(RZONE.toString(), defaultBin.get("zone_id"));
        assertEquals(RRACK.toString(), defaultBin.get("rack_id"));

        // Receipt voucher enrichment: warehouse_id/code/reference_code.
        JsonPath wh2 = request().when()
            .get("/api/v1/inventory/warehouses/" + RWH2).then().statusCode(200).extract().jsonPath();
        assertEquals("ACTIVE", wh2.getString("data.status"));

        // Transfer enrichment: codes, direction, in_transit_qty.
        JsonPath transfer = request().body(body(
            "from_warehouse_id", RWH2.toString(), "to_warehouse_id", RWH1.toString(), "mode", "TWO_STEP",
            "lines", List.of(body("sku_id", RSKU3.toString(), "uom_id", UOM.toString(), "qty", 2))))
            .when().post("/api/v1/inventory/transfers").then().statusCode(201).extract().jsonPath();
        String transferId = transfer.getString("data.id");
        assertEquals("RWH2", transfer.getString("data.from_warehouse_code"));
        assertEquals("RWH1", transfer.getString("data.to_warehouse_code"));
        assertEquals(RWH2.toString(), transfer.getString("data.from_warehouse_id"));
        assertEquals(RWH1.toString(), transfer.getString("data.to_warehouse_id"));
        assertEquals("outgoing", transfer.getString("data.direction"));
        assertEquals(0, dec(transfer.get("data.in_transit_qty")).compareTo(BigDecimal.ZERO));
        JsonPath dispatched = request().body(body("lines", List.of(), "idempotency_key", "rework-tr-1"))
            .when().post("/api/v1/inventory/transfers/" + transferId + "/dispatch")
            .then().statusCode(200).extract().jsonPath();
        assertEquals("IN_TRANSIT", dispatched.getString("data.status"));
        assertEquals(0, dec(dispatched.get("data.in_transit_qty")).compareTo(new BigDecimal("2")));
        JsonPath transferList = request().when()
            .get("/api/v1/inventory/transfers?direction=outgoing&size=20")
            .then().statusCode(200).extract().jsonPath();
        Map<String, Object> transferRow = transferList.<Map<String, Object>>getList("data.items").stream()
            .filter(m -> transferId.equals(m.get("id"))).findFirst().orElseThrow();
        assertEquals("RWH2", transferRow.get("from_warehouse_code"));
        assertEquals("RWH1", transferRow.get("to_warehouse_code"));

        // Issue/receipt voucher fields.
        JsonPath issueGet = request().when()
            .get("/api/v1/inventory/issues/" + issuedVoucherId).then().statusCode(200).extract().jsonPath();
        assertEquals(RWH1.toString(), issueGet.getString("data.warehouse_id"));
        assertEquals("RWH1", issueGet.getString("data.warehouse_code"));
        assertEquals("ISSUE-REF-1", issueGet.getString("data.reference_code"));
        assertFalse(issueGet.getMap("data").containsKey("direction"));

        // Stocktake warehouse_name + snapshot_at.
        JsonPath st = request().body(body("warehouse_id", RWH1.toString(), "scope_type", "FULL",
            "blind_count", false, "freeze_bins", false))
            .when().post("/api/v1/inventory/stocktakes").then().statusCode(201).extract().jsonPath();
        String stId = st.getString("data.id");
        assertEquals("Reward WH1", st.getString("data.warehouse_name"));
        JsonPath started = request().when()
            .post("/api/v1/inventory/stocktakes/" + stId + "/start").then().statusCode(200).extract().jsonPath();
        assertNotNull(started.getString("data.snapshot_at"));
        assertEquals("Reward WH1", started.getString("data.warehouse_name"));

        // Stock card balance_before/balance_after + legacy on_hand_qty.
        JsonPath card = request().when()
            .get("/api/v1/inventory/stock-card?sku_id=" + RSKU1 + "&page=0&size=20")
            .then().statusCode(200).extract().jsonPath();
        Map<String, Object> cardItem = card.getMap("data.items[0]");
        assertTrue(cardItem.containsKey("balance_before"));
        assertTrue(cardItem.containsKey("balance_after"));
        assertTrue(cardItem.containsKey("on_hand_qty"));
        assertEquals(0, dec(cardItem.get("balance_after")).compareTo(dec(cardItem.get("on_hand_qty"))));

        // XNT sku_code.
        Instant from = Instant.now().minus(10, ChronoUnit.DAYS);
        Instant to = Instant.now().plus(1, ChronoUnit.HOURS);
        JsonPath xnt = request().when()
            .get("/api/v1/inventory/reports/xnt?from=" + from + "&to=" + to + "&sku_id=" + RSKU1)
            .then().statusCode(200).extract().jsonPath();
        assertEquals("RSKU1", xnt.getString("data.items[0].sku_code"));
        assertEquals(RSKU1.toString(), xnt.getString("data.items[0].sku_id"));

        // Period status/fields.
        JsonPath periods = request().when()
            .get("/api/v1/inventory/period-locks?size=20").then().statusCode(200).extract().jsonPath();
        Map<String, Object> periodRow = periods.getMap("data.items[0]");
        assertEquals("ACTIVE", periodRow.get("status"));
        assertFalse(periodRow.containsKey("unlocked_at"));
        assertFalse(periodRow.containsKey("unlock_approver_id"));

        // Audit contract: event_id/actor/created_at/diff/lineage, ordering desc.
        JsonPath audit = request().when()
            .get("/api/v1/inventory/audit?size=20").then().statusCode(200).extract().jsonPath();
        List<Map<String, Object>> events = audit.getList("data.items");
        assertEquals(3, events.size());
        Map<String, Object> scalarEvent = events.stream()
            .filter(e -> "audit-scalar".equals(e.get("reason"))).findFirst().orElseThrow();
        assertEquals("value", scalarEvent.get("field"));
        assertEquals("old", scalarEvent.get("before_value"));
        assertEquals("new", scalarEvent.get("after_value"));
        assertEquals("SKU:" + RSKU1 + ":UPDATE|reason=audit-scalar", scalarEvent.get("lineage"));
        assertEquals(String.valueOf(scalarEvent.get("id")), scalarEvent.get("event_id"));
        assertEquals(MAKER.toString(), scalarEvent.get("actor"));
        assertNotNull(scalarEvent.get("created_at"));
        Map<String, Object> singleEvent = events.stream()
            .filter(e -> "audit-one".equals(e.get("reason"))).findFirst().orElseThrow();
        assertEquals("name", singleEvent.get("field"));
        assertEquals("Old", singleEvent.get("before_value"));
        assertEquals("New", singleEvent.get("after_value"));
        assertEquals("WAREHOUSE:" + RWH1 + ":UPDATE|reason=audit-one", singleEvent.get("lineage"));
        Map<String, Object> multiEvent = events.stream()
            .filter(e -> "STATUS_CHANGE".equals(e.get("action"))).findFirst().orElseThrow();
        assertEquals("is_active,note", multiEvent.get("field"));
        assertTrue(String.valueOf(multiEvent.get("before_value")).contains("is_active"));
        assertTrue(String.valueOf(multiEvent.get("after_value")).contains("note"));
        // Newest first (created_at DESC, id DESC).
        List<String> eventIds = events.stream().map(e -> String.valueOf(e.get("event_id"))).toList();
        assertTrue(Long.parseLong(eventIds.get(0)) > Long.parseLong(eventIds.get(2)),
            "audit list must be ordered newest first");

        // Single entity audit endpoint.
        JsonPath entityAudit = request().when()
            .get("/api/v1/inventory/audit/SKU/" + RSKU1).then().statusCode(200).extract().jsonPath();
        assertEquals("INV_AUDIT_GET_SUCCESS", entityAudit.getString("code"));
        assertEquals("audit-scalar", entityAudit.getString("data.reason"));
        JsonPath auditMissing = request().when()
            .get("/api/v1/inventory/audit/SKU/" + UUID.randomUUID())
            .then().statusCode(404).extract().jsonPath();
        assertEquals("INV_AUDIT_NOT_FOUND", auditMissing.getString("code"));

        // Warehouse status mutation reflected through status field.
        JsonPath createdWh = request().body(body(
            "code", "RWH4", "name", "Reward WH4", "bin_mode", "NONE"))
            .when().post("/api/v1/inventory/warehouses").then().statusCode(201).extract().jsonPath();
        assertEquals("ACTIVE", createdWh.getString("data.status"));
        String wh4Id = createdWh.getString("data.id");
        JsonPath patched = request().body(body("status", "INACTIVE"))
            .when().patch("/api/v1/inventory/warehouses/" + wh4Id + "/status")
            .then().statusCode(200).extract().jsonPath();
        assertEquals("INACTIVE", patched.getString("data.status"));
        assertFalse(patched.getBoolean("data.is_active"));
    }

    // ---------------------------------------------------------------------
    // BUG-355 / unlock period validation + SoD
    // ---------------------------------------------------------------------

    @Test
    @Order(4)
    void unlockPeriodRequiresCheckerAndEnforcesSod() {
        String lockA = createPeriod("2041-01-01", MAKER);
        // Missing/blank reason -> INV_PERIOD_UNLOCK_REASON_REQUIRED field reason.
        for (Map<String, Object> payload : List.<Map<String, Object>>of(
            body("checker_user_id", CHECKER.toString()),
            body("reason", "   ", "checker_user_id", CHECKER.toString()))) {
            JsonPath missingReason = request().body(payload)
                .when().post("/api/v1/inventory/period-locks/" + lockA + "/unlock")
                .then().statusCode(400).extract().jsonPath();
            assertFalse(missingReason.getBoolean("success"));
            assertEquals("INV_PERIOD_UNLOCK_REASON_REQUIRED", missingReason.getString("code"));
            assertEquals("reason", missingReason.getString("errors[0].field"));
            assertEquals("INV_PERIOD_UNLOCK_REASON_REQUIRED", missingReason.getString("errors[0].code"));
        }

        // Missing/blank/malformed checker_user_id -> 400 INV_VALIDATION_REQUIRED field checker_user_id.
        for (Map<String, Object> payload : List.<Map<String, Object>>of(
            body("reason", "correction"),
            body("reason", "correction", "checker_user_id", ""),
            body("reason", "correction", "checker_user_id", "not-a-uuid"))) {
            JsonPath badChecker = request().body(payload)
                .when().post("/api/v1/inventory/period-locks/" + lockA + "/unlock")
                .then().statusCode(400).extract().jsonPath();
            assertFalse(badChecker.getBoolean("success"));
            assertEquals("INV_VALIDATION_REQUIRED", badChecker.getString("code"));
            assertEquals("checker_user_id", badChecker.getString("errors[0].field"));
            assertEquals("INV_VALIDATION_REQUIRED", badChecker.getString("errors[0].code"));
        }

        // Missing checker on a fake id still returns the canonical JSON envelope.
        String fake = UUID.randomUUID().toString();
        JsonPath fakeEnvelope = request().body(body("reason", "correction"))
            .when().post("/api/v1/inventory/period-locks/" + fake + "/unlock")
            .then().statusCode(400).extract().jsonPath();
        assertEquals("INV_VALIDATION_REQUIRED", fakeEnvelope.getString("code"));
        assertEquals("checker_user_id", fakeEnvelope.getString("errors[0].field"));

        // SoD: checker equals closed_by (maker) -> 403 SOD_VIOLATION.
        JsonPath sameMaker = request(TENANT_C, MAKER).body(body(
            "reason", "correction", "checker_user_id", MAKER.toString()))
            .when().post("/api/v1/inventory/period-locks/" + lockA + "/unlock")
            .then().statusCode(403).extract().jsonPath();
        assertEquals("SOD_VIOLATION", sameMaker.getString("code"));
        assertEquals(MAKER.toString(), sameMaker.getString("params.actor_id"));
        assertEquals(MAKER.toString(), sameMaker.getString("params.maker_id"));
        assertEquals(MAKER.toString(), sameMaker.getString("params.checker_user_id"));
        assertEquals("UNLOCK_PERIOD", sameMaker.getString("params.action"));

        // SoD: checker equals actor (different from closed_by) -> 403 SOD_VIOLATION.
        String lockB = createPeriod("2041-02-01", CHECKER);
        JsonPath sameActor = request(TENANT_C, MAKER).body(body(
            "reason", "correction", "checker_user_id", MAKER.toString()))
            .when().post("/api/v1/inventory/period-locks/" + lockB + "/unlock")
            .then().statusCode(403).extract().jsonPath();
        assertEquals("SOD_VIOLATION", sameActor.getString("code"));
        assertEquals(MAKER.toString(), sameActor.getString("params.actor_id"));
        assertEquals(CHECKER.toString(), sameActor.getString("params.maker_id"));
        assertEquals(MAKER.toString(), sameActor.getString("params.checker_user_id"));
        assertEquals("UNLOCK_PERIOD", sameActor.getString("params.action"));

        // Valid: actor == closed_by (maker) but checker is a different user.
        JsonPath unlocked = request(TENANT_C, MAKER).body(body(
            "reason", "correction", "checker_user_id", CHECKER.toString()))
            .when().post("/api/v1/inventory/period-locks/" + lockA + "/unlock")
            .then().statusCode(200).extract().jsonPath();
        assertEquals("INV_PERIOD_UNLOCKED", unlocked.getString("code"));
        assertEquals("UNLOCKED", unlocked.getString("data.status"));
        assertEquals(CHECKER.toString(), unlocked.getString("data.unlock_approver_id"));
        assertNotNull(unlocked.getString("data.unlocked_at"));

        // Valid: actor is another user, checker is a third user (not maker/actor).
        String lockC = createPeriod("2041-03-01", MAKER);
        JsonPath thirdUnlock = request(TENANT_C, CHECKER).body(body(
            "reason", "dual approval", "checker_user_id", THIRD.toString()))
            .when().post("/api/v1/inventory/period-locks/" + lockC + "/unlock")
            .then().statusCode(200).extract().jsonPath();
        assertEquals("INV_PERIOD_UNLOCKED", thirdUnlock.getString("code"));
        assertEquals("UNLOCKED", thirdUnlock.getString("data.status"));
        assertEquals(THIRD.toString(), thirdUnlock.getString("data.unlock_approver_id"));

        // Unlocked lock persisted and visible via list.
        JsonPath periods = request().when()
            .get("/api/v1/inventory/period-locks?size=50").then().statusCode(200).extract().jsonPath();
        Map<String, Object> row = periods.<Map<String, Object>>getList("data.items").stream()
            .filter(m -> lockA.equals(m.get("id"))).findFirst().orElseThrow();
        assertEquals("UNLOCKED", row.get("status"));
        assertEquals(CHECKER.toString(), row.get("unlock_approver_id"));
    }

    private String createPeriod(String month, UUID user) {
        JsonPath created = request(TENANT_C, user).body(body(
            "period_month", month, "closed_until", "2020-01-01T00:00:00Z"))
            .when().post("/api/v1/inventory/period-locks").then().statusCode(201).extract().jsonPath();
        return created.getString("data.id");
    }
}
