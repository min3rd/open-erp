package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv824;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 15 / TASK-824 (BUG-815) — CRM sales-order confirm/cancel against a
 * {@code bin_mode=SIMPLE} inventory warehouse with stock held across bins, on
 * real PostgreSQL 16 + Redis 7. The in-process reservation must allocate the
 * default bin first then the other bin, persist {@code bin_allocations}, and
 * the cancel path must release each bucket. Insufficient total bin stock keeps
 * mapping to 422 {@code CRM_ORDER_INSUFFICIENT_STOCK}.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv824.class, restrictToAnnotatedClass = true)
class CrmSalesOrderBinModeIntegrationTest extends CrmFlowTestBase {

    @Inject ObjectMapper objectMapper;

    private record BinStock(UUID skuId, UUID warehouseId, UUID binA, UUID binB) {}

    private BinStock seedSimpleBinStock(String skuCode, BigDecimal qtyA, BigDecimal qtyB) {
        UUID warehouseId = UUID.randomUUID();
        UUID binA = UUID.randomUUID();
        UUID binB = UUID.randomUUID();
        UUID skuId = UUID.randomUUID();
        UUID uomId = UUID.randomUUID();
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO public.warehouses (id, tenant_id, branch_id, code, name, warehouse_type, "
                + "bin_mode, is_active) VALUES (?, ?, ?, ?, ?, 'PHYSICAL', 'SIMPLE', true)",
            warehouseId, tenantId, branchId, "WH-" + skuCode, "Warehouse " + skuCode);
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO public.warehouse_bins (id, tenant_id, warehouse_id, code, name, is_default, "
                + "is_frozen, is_active) VALUES (?, ?, ?, ?, ?, true, false, true)",
            binA, tenantId, warehouseId, "BIN-A-" + skuCode, "Bin A " + skuCode);
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO public.warehouse_bins (id, tenant_id, warehouse_id, code, name, is_default, "
                + "is_frozen, is_active) VALUES (?, ?, ?, ?, ?, false, false, true)",
            binB, tenantId, warehouseId, "BIN-B-" + skuCode, "Bin B " + skuCode);
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO public.skus (id, tenant_id, sku_code, name, base_uom_id, tracking_mode, "
                + "is_active) VALUES (?, ?, ?, ?, ?, 'NONE', true)",
            skuId, tenantId, skuCode, "SKU " + skuCode, uomId);
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO public.sku_uoms (id, tenant_id, sku_id, uom_id, uom_code, conversion_factor, "
                + "is_base) VALUES (?, ?, ?, ?, 'EA', 1, true)",
            UUID.randomUUID(), tenantId, skuId, uomId);
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO public.stock_balances (id, tenant_id, warehouse_id, bin_id, sku_id, "
                + "on_hand_qty, reserved_qty, available_qty) VALUES (?, ?, ?, ?, ?, ?, 0, ?)",
            UUID.randomUUID(), tenantId, warehouseId, binA, skuId, qtyA, qtyA);
        CrmTestDb.executeInTenant(tenantId,
            "INSERT INTO public.stock_balances (id, tenant_id, warehouse_id, bin_id, sku_id, "
                + "on_hand_qty, reserved_qty, available_qty) VALUES (?, ?, ?, ?, ?, ?, 0, ?)",
            UUID.randomUUID(), tenantId, warehouseId, binB, skuId, qtyB, qtyB);
        return new BinStock(skuId, warehouseId, binA, binB);
    }

    private static void assertQty(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
            "expected " + expected + " but was " + actual);
    }

    private String binBalanceField(UUID warehouseId, UUID skuId, UUID binId, String column) {
        String value = CrmTestDb.queryString(
            "SELECT " + column + "::text FROM public.stock_balances WHERE tenant_id = ? "
                + "AND warehouse_id = ? AND sku_id = ? AND bin_id = ?",
            tenantId, warehouseId, skuId, binId);
        assertNotNull(value, "missing balance bucket for column " + column);
        return value;
    }

    private JsonNode allocations(UUID orderId) {
        String raw = CrmTestDb.queryString(
            "SELECT bin_allocations::text FROM public.stock_reservations WHERE tenant_id = ? "
                + "AND reference_type = 'SALES_ORDER' AND reference_id = ?",
            tenantId, orderId);
        assertNotNull(raw, "sales-order reservation row must exist with bin_allocations");
        try {
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            throw new AssertionError("Invalid bin_allocations JSON", e);
        }
    }

    @Test
    @DisplayName("Confirm on SIMPLE bin stock reserves default bin then other bin; cancel releases each bucket; shortage maps to 422")
    void confirmCancelAndShortageOnSimpleBinWarehouse() {
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        BinStock stock = seedSimpleBinStock("SIMPLE-SO-SKU", new BigDecimal("3"), new BigDecimal("2"));
        String accountId = createAccount("Công ty Kho Bin SIMPLE",
            map("credit_limit", 50000000));
        String idem = "bin-so-confirm-" + UUID.randomUUID();
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), 4, 100000, 0, 0)),
            map("expected_delivery_date", LocalDate.now().plusDays(3).toString()));
        String orderId = String.valueOf(order.get("id"));
        UUID orderUuid = UUID.fromString(orderId);

        Map<String, Object> confirmed = assertSingle(confirmOrder(orderId, idem),
            "CRM_SALES_ORDER_CONFIRMED");
        assertEquals("CONFIRMED", confirmed.get("status"));
        assertEquals("STOCK_RESERVED", confirmed.get("confirmation_mode"));
        List<?> reservationLines = (List<?>) confirmed.get("reservation_lines");
        assertEquals(1, reservationLines.size());

        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM public.stock_reservations WHERE tenant_id = ? "
                + "AND reference_id = ?", tenantId, orderUuid));
        JsonNode alloc = allocations(orderUuid);
        assertEquals(2, alloc.size());
        assertEquals(stock.binA().toString(), alloc.get(0).path("bin_id").asText());
        assertQty("3", new BigDecimal(alloc.get(0).path("qty").asText()));
        assertEquals(stock.binB().toString(), alloc.get(1).path("bin_id").asText());
        assertQty("1", new BigDecimal(alloc.get(1).path("qty").asText()));
        assertEquals(stock.skuId().toString(), alloc.get(0).path("sku_id").asText());
        assertTrue(alloc.get(0).path("lot_id").isNull());

        assertQty("3", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binA(), "reserved_qty")));
        assertQty("0", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binA(), "available_qty")));
        assertQty("1", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binB(), "reserved_qty")));
        assertQty("1", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binB(), "available_qty")));

        // Cancel (delivered_qty == 0) releases every allocated bucket.
        Response cancelled = allPerms().body(map("idempotency_key", "bin-so-cancel-" + UUID.randomUUID()))
            .post("/api/v1/crm/sales-orders/" + orderId + "/cancel");
        assertStatus(cancelled, 200);
        assertEquals("CANCELLED", cancelled.jsonPath().getString("data.status"));
        assertEquals("RELEASED", CrmTestDb.queryString(
            "SELECT status FROM public.stock_reservations WHERE tenant_id = ? AND reference_id = ?",
            tenantId, orderUuid));
        JsonNode afterRelease = allocations(orderUuid);
        assertEquals(0, afterRelease.size());
        assertQty("0", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binA(), "reserved_qty")));
        assertQty("0", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binB(), "reserved_qty")));
        assertQty("3", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binA(), "available_qty")));
        assertQty("2", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binB(), "available_qty")));

        // Shortage against total bin stock (5) still maps to 422 CRM_ORDER_INSUFFICIENT_STOCK.
        Map<String, Object> shortOrder = createOrder(accountId,
            List.of(line(stock.skuId(), 6, 100000, 0, 0)),
            map("expected_delivery_date", LocalDate.now().plusDays(3).toString()));
        String shortOrderId = String.valueOf(shortOrder.get("id"));
        Response insufficient = confirmOrder(shortOrderId, "bin-so-short-" + UUID.randomUUID());
        assertError(insufficient, 422, "CRM_ORDER_INSUFFICIENT_STOCK");
        Object availableValue = insufficient.jsonPath().get("params.available");
        Object requestedValue = insufficient.jsonPath().get("params.requested");
        assertQty("5", new BigDecimal(String.valueOf(availableValue)));
        assertQty("6", new BigDecimal(String.valueOf(requestedValue)));
        assertEquals("DRAFT", assertSingle(allPerms()
            .get("/api/v1/crm/sales-orders/" + shortOrderId), "CRM_SALES_ORDER_GET_SUCCESS")
            .get("status"));
        assertQty("0", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binA(), "reserved_qty")));
        assertQty("0", new BigDecimal(binBalanceField(stock.warehouseId(), stock.skuId(),
            stock.binB(), "reserved_qty")));
    }
}
