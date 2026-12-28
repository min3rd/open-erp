package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAvailabilityApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAvailabilityApi.AvailabilityItem;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAvailabilityApi.AvailabilityQuery;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReleaseRequest;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReleaseResult;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReserveLine;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReserveRequest;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReservationResult;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi.ReservedLine;
import com.vn9melody.openerp.plugins.inventory.service.InventoryOutboxPublisher;
import com.vn9melody.openerp.plugins.inventory.service.ReservationService;
import com.vn9melody.openerp.plugins.inventory.support.InventoryApiTestBase;
import com.vn9melody.openerp.plugins.inventory.support.TestDb;
import com.vn9melody.openerp.plugins.inventory.support.TestModuleEventPublisher;
import com.vn9melody.openerp.plugins.inventory.support.TestModuleStatusPort;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.arc.Arc;
import io.quarkus.arc.ManagedContext;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Sprint 15 / TASK-824 (BUG-815) — bin-aware reservation allocation on real
 * PostgreSQL 16 + Redis 7 (ADR-S14-002 1.4 §2.2.1 / §13.6).
 *
 * <p>Covers SIMPLE warehouse multi-bin allocation order (default bin → code/id
 * bins → legacy bin_id NULL last), {@code stock_reservations.bin_allocations},
 * shortage rollback/alternatives, release/replay/conflict/cancel/expire/consume
 * per bucket, concurrent reserves against shared bin stock, the original
 * receipt-without-bin repro and the {@code bin_mode=NONE} regression.</p>
 */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryBinReservationIntegrationTest extends InventoryApiTestBase {

    private static final Set<String> PERMISSIONS = Set.of(ALL);
    private static final String RESERVATIONS = "/api/v1/inventory/reservations";
    private static final String ISSUES = "/api/v1/inventory/issues";

    @Inject InventoryAvailabilityApi availabilityApi;
    @Inject InventoryReservationApi reservationApi;
    @Inject ReservationService reservationService;
    @Inject ObjectMapper objectMapper;

    @BeforeEach
    void resetInProcessState() {
        TestModuleEventPublisher.reset();
        TestModuleStatusPort.reset();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private <T> T inCallerTransaction(Supplier<T> work) {
        ManagedContext requestContext = Arc.container().requestContext();
        boolean activated = !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        try {
            TenantContext context = Arc.container().instance(TenantContext.class).get();
            context.set(tenantId, actorId, Set.of("test-role"), Set.of(), PERMISSIONS, Set.of(),
                false);
            return TenantContextBridge.withTenant(tenantId, () ->
                QuarkusTransaction.requiringNew().call(work::get));
        } finally {
            if (activated) {
                requestContext.terminate();
            }
        }
    }

    private static void assertQty(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
            "expected " + expected + " but was " + actual);
    }

    private static BigDecimal dec(Object value) {
        return new BigDecimal(String.valueOf(value));
    }

    private record BinWarehouse(UUID warehouseId, UUID binA, UUID binB) {}

    private BinWarehouse simpleWarehouseWithTwoBins(String code, String binACode, String binBCode) {
        UUID wh = createWarehouse(code, "SIMPLE", "PHYSICAL", null, false);
        UUID first = createBin(wh, null, null, binACode);
        createBin(wh, null, null, binBCode);
        assertStatus(setDefaultBin(first), 200);
        List<Map<String, Object>> bins = api(ALL)
            .queryParam("size", 20).get("/api/v1/inventory/warehouses/{id}/bins", wh)
            .jsonPath().getList("data.items");
        UUID binA = null;
        UUID binB = null;
        for (Map<String, Object> bin : bins) {
            if (binACode.equals(bin.get("code"))) {
                binA = UUID.fromString(String.valueOf(bin.get("id")));
            } else if (binBCode.equals(bin.get("code"))) {
                binB = UUID.fromString(String.valueOf(bin.get("id")));
            }
        }
        assertNotNull(binA);
        assertNotNull(binB);
        return new BinWarehouse(wh, binA, binB);
    }

    private Map<UUID, Map<String, Object>> balancesByBin(UUID warehouseId, UUID skuId) {
        Response response = api(ALL)
            .queryParam("warehouse_id", warehouseId)
            .queryParam("sku_id", skuId)
            .queryParam("size", 20)
            .get("/api/v1/inventory/stock-balances");
        assertStatus(response, 200);
        List<Map<String, Object>> items = response.jsonPath().getList("data.items");
        Map<UUID, Map<String, Object>> out = new LinkedHashMap<>();
        for (Map<String, Object> row : items) {
            Object bin = row.get("bin_id");
            UUID key = bin == null ? null : UUID.fromString(String.valueOf(bin));
            out.put(key, row);
        }
        return out;
    }

    private Map<String, Object> balanceRow(UUID warehouseId, UUID skuId, UUID binId) {
        Map<String, Object> row = balancesByBin(warehouseId, skuId).get(binId);
        assertNotNull(row, "missing stock balance bucket " + binId);
        return row;
    }

    private AvailabilityItem availability(UUID warehouseId, UUID skuId) {
        PageResult<AvailabilityItem> result = inCallerTransaction(() ->
            availabilityApi.checkAvailability(new AvailabilityQuery(List.of(skuId), warehouseId, null,
                0, 20)));
        assertEquals(1, result.items().size());
        return result.items().get(0);
    }

    private JsonNode allocations(UUID reservationId) {
        String raw = TestDb.queryString(
            "SELECT bin_allocations::text FROM stock_reservations WHERE tenant_id = ? AND id = ?",
            tenantId, reservationId);
        if (raw == null) {
            return null;
        }
        try {
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            throw new AssertionError("Invalid bin_allocations JSON", e);
        }
    }

    private String reservationStatus(UUID reservationId) {
        return TestDb.queryString(
            "SELECT status FROM stock_reservations WHERE tenant_id = ? AND id = ?",
            tenantId, reservationId);
    }

    private long countReservations(UUID referenceId) {
        return TestDb.queryLong(
            "SELECT count(*) FROM stock_reservations WHERE tenant_id = ? AND reference_id = ?",
            tenantId, referenceId);
    }

    private static JsonNode entry(JsonNode array, int index) {
        JsonNode node = array.get(index);
        assertNotNull(node, "allocation entry " + index + " missing");
        return node;
    }

    private Response createIssue(UUID warehouseId, UUID skuId, BigDecimal qty, UUID referenceId) {
        Response created = api(ALL).body(map(
            "voucher_type", "DELIVERY_OUT",
            "from_warehouse_id", warehouseId,
            "reference_type", "SALES_ORDER_RESERVATION",
            "reference_code", "RES-CONSUME-TEST",
            "reference_id", referenceId,
            "lines", List.of(map("sku_id", skuId, "qty", qty))))
            .post(ISSUES);
        assertStatus(created, 201);
        return created;
    }

    // ------------------------------------------------------------------
    // 1. Availability, allocation order, shortage rollback & alternatives
    // ------------------------------------------------------------------

    @Test
    void binAwareAvailabilityReserveAllocationAndShortageMatchAcrossBins() {
        BinWarehouse whOne = simpleWarehouseWithTwoBins("W-BIN-1", "BIN-1-A", "BIN-1-B");
        BinWarehouse whTwo = simpleWarehouseWithTwoBins("W-BIN-2", "BIN-2-A", "BIN-2-B");
        UUID wh1 = whOne.warehouseId();
        UUID resolvedA = whOne.binA();
        UUID resolvedB = whOne.binB();

        SkuRef sku = createSku("BIN-SKU-1", null, "Bin item", "NONE", null);
        receiveStock(wh1, sku, new BigDecimal("3"), new BigDecimal("10"), resolvedA, null, null);
        receiveStock(wh1, sku, new BigDecimal("2"), new BigDecimal("10"), resolvedB, null, null);
        UUID wh2 = whTwo.warehouseId();
        receiveStock(wh2, sku, new BigDecimal("2"), new BigDecimal("10"), whTwo.binA(), null, null);
        receiveStock(wh2, sku, new BigDecimal("1"), new BigDecimal("10"), whTwo.binB(), null, null);

        AvailabilityItem avail = availability(wh1, sku.id());
        assertQty("5", avail.onHandQty());
        assertQty("0", avail.reservedQty());
        assertQty("5", avail.availableQty());

        // Over-request on the original 5 units: 422 available = 5 across bins, not 0;
        // alternatives sums all bins of the other warehouse (3 = 2 + 1).
        UUID shortRef = UUID.randomUUID();
        ReserveRequest shortReq = new ReserveRequest("SALES_ORDER", shortRef, "SO-BIN-SHORT",
            "bin-short-" + shortRef, null,
            List.of(new ReserveLine(sku.id(), wh1, new BigDecimal("6"), "EA", null)));
        ApiException shortErr = assertThrows(ApiException.class, () ->
            inCallerTransaction(() -> reservationApi.reserve(shortReq)));
        assertEquals(422, shortErr.getStatusCode());
        assertEquals("ERR_INSUFFICIENT_AVAILABLE_STOCK", shortErr.getCode());
        assertEquals(sku.id().toString(), shortErr.getParams().get("sku_id"));
        assertEquals(wh1.toString(), shortErr.getParams().get("warehouse_id"));
        assertQty("5", new BigDecimal(String.valueOf(shortErr.getParams().get("available"))));
        assertQty("6", new BigDecimal(String.valueOf(shortErr.getParams().get("requested"))));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> alternatives = (List<Map<String, Object>>)
            shortErr.getParams().get("alternatives");
        assertEquals(1, alternatives.size());
        assertEquals(wh2.toString(), alternatives.get(0).get("warehouse_id"));
        assertEquals("W-BIN-2", alternatives.get(0).get("warehouse_code"));
        assertQty("3", new BigDecimal(String.valueOf(alternatives.get(0).get("available_qty"))));

        // Rollback is clean: no reservation, no reserved qty, no outbox event.
        assertEquals(0, countReservations(shortRef));
        assertEquals(0, TestModuleEventPublisher.events(tenantId,
            InventoryOutboxPublisher.RESERVATION_CREATED).size());
        Map<UUID, Map<String, Object>> untouched = balancesByBin(wh1, sku.id());
        assertQty("0", dec(untouched.get(resolvedA).get("reserved_qty")));
        assertQty("3", dec(untouched.get(resolvedA).get("available_qty")));
        assertQty("0", dec(untouched.get(resolvedB).get("reserved_qty")));
        assertQty("2", dec(untouched.get(resolvedB).get("available_qty")));

        // Reserve 4: one reservation row, one ReservedLine qty 4, default bin 3 + bin B 1.
        UUID refId = UUID.randomUUID();
        String idem = "bin-res-" + refId;
        ReserveRequest request = new ReserveRequest("SALES_ORDER", refId, "SO-BIN-OK", idem, null,
            List.of(new ReserveLine(sku.id(), wh1, new BigDecimal("4"), "EA", null)));
        ReservationResult result = inCallerTransaction(() -> reservationApi.reserve(request));
        assertEquals("ACTIVE", result.status());
        assertEquals(1, result.lines().size());
        ReservedLine line = result.lines().get(0);
        assertEquals(sku.id(), line.skuId());
        assertEquals(wh1, line.warehouseId());
        assertQty("4", line.qty());
        assertEquals("EA", line.uomCode());
        assertEquals("ACTIVE", line.status());
        assertEquals(1, countReservations(refId));

        JsonNode alloc = allocations(line.reservationId());
        assertNotNull(alloc);
        assertEquals(2, alloc.size());
        assertEquals(resolvedA.toString(), entry(alloc, 0).path("bin_id").asText());
        assertEquals(sku.id().toString(), entry(alloc, 0).path("sku_id").asText());
        assertTrue(entry(alloc, 0).path("lot_id").isNull());
        assertQty("3", new BigDecimal(entry(alloc, 0).path("qty").asText()));
        assertEquals(resolvedB.toString(), entry(alloc, 1).path("bin_id").asText());
        assertQty("1", new BigDecimal(entry(alloc, 1).path("qty").asText()));

        Map<UUID, Map<String, Object>> after = balancesByBin(wh1, sku.id());
        assertQty("3", dec(after.get(resolvedA).get("reserved_qty")));
        assertQty("0", dec(after.get(resolvedA).get("available_qty")));
        assertQty("1", dec(after.get(resolvedB).get("reserved_qty")));
        assertQty("1", dec(after.get(resolvedB).get("available_qty")));

        AvailabilityItem afterAvail = availability(wh1, sku.id());
        assertQty("5", afterAvail.onHandQty());
        assertQty("4", afterAvail.reservedQty());
        assertQty("1", afterAvail.availableQty());

        // Idempotent replay returns the same reservation; changed payload conflicts.
        ReservationResult replay = inCallerTransaction(() -> reservationApi.reserve(request));
        assertEquals(line.reservationId(), replay.lines().get(0).reservationId());
        assertEquals(1, countReservations(refId));
        assertEquals(1, TestModuleEventPublisher.events(tenantId,
            InventoryOutboxPublisher.RESERVATION_CREATED).size());
        ReserveRequest changed = new ReserveRequest("SALES_ORDER", refId, "SO-BIN-OK", idem, null,
            List.of(new ReserveLine(sku.id(), wh1, new BigDecimal("3"), "EA", null)));
        ApiException conflict = assertThrows(ApiException.class, () ->
            inCallerTransaction(() -> reservationApi.reserve(changed)));
        assertEquals(409, conflict.getStatusCode());
        assertEquals("INV_IDEMPOTENCY_CONFLICT", conflict.getCode());
    }

    @Test
    void binAwareReserveKeepsOneReservedLinePerRequestLineInOrder() {
        BinWarehouse bw = simpleWarehouseWithTwoBins("W-BIN-ML", "BIN-ML-A", "BIN-ML-B");
        UUID wh = bw.warehouseId();
        UUID binA = bw.binA();
        UUID binB = bw.binB();
        SkuRef sku = createSku("BIN-ML-SKU", null, "Bin multi line", "NONE", null);
        receiveStock(wh, sku, new BigDecimal("3"), new BigDecimal("10"), binA, null, null);
        receiveStock(wh, sku, new BigDecimal("2"), new BigDecimal("10"), binB, null, null);

        UUID refId = UUID.randomUUID();
        ReservationResult result = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", refId, "SO-BIN-ML", "bin-ml-" + refId, null,
                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("2"), "EA", null),
                    new ReserveLine(sku.id(), wh, new BigDecimal("2"), "EA", null)))));
        assertEquals(2, result.lines().size());
        ReservedLine first = result.lines().get(0);
        ReservedLine second = result.lines().get(1);
        assertQty("2", first.qty());
        assertQty("2", second.qty());
        assertEquals(wh, first.warehouseId());
        assertEquals(wh, second.warehouseId());

        JsonNode firstAlloc = allocations(first.reservationId());
        JsonNode secondAlloc = allocations(second.reservationId());
        assertNotNull(firstAlloc);
        assertNotNull(secondAlloc);
        assertEquals(1, firstAlloc.size());
        assertEquals(binA.toString(), entry(firstAlloc, 0).path("bin_id").asText());
        assertQty("2", new BigDecimal(entry(firstAlloc, 0).path("qty").asText()));
        assertEquals(2, secondAlloc.size());
        assertEquals(binA.toString(), entry(secondAlloc, 0).path("bin_id").asText());
        assertQty("1", new BigDecimal(entry(secondAlloc, 0).path("qty").asText()));
        assertEquals(binB.toString(), entry(secondAlloc, 1).path("bin_id").asText());
        assertQty("1", new BigDecimal(entry(secondAlloc, 1).path("qty").asText()));
    }

    // ------------------------------------------------------------------
    // 2. Release / replay / conflict / cancel / partial release
    // ------------------------------------------------------------------

    @Test
    void binAwareReleaseReplayConflictCancelAndPartialRelease() {
        BinWarehouse bw = simpleWarehouseWithTwoBins("W-BIN-REL", "BIN-REL-A", "BIN-REL-B");
        UUID wh = bw.warehouseId();
        UUID binA = bw.binA();
        UUID binB = bw.binB();
        SkuRef sku = createSku("BIN-REL-SKU", null, "Bin release", "NONE", null);
        receiveStock(wh, sku, new BigDecimal("3"), new BigDecimal("10"), binA, null, null);
        receiveStock(wh, sku, new BigDecimal("2"), new BigDecimal("10"), binB, null, null);

        // Reserve 4 (A3 + B1), release by reference.
        UUID ref1 = UUID.randomUUID();
        ReservationResult res1 = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", ref1, "SO-BIN-REL-1", "bin-rel-res-1-" + ref1, null,
                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("4"), "EA", null)))));
        UUID res1Id = res1.lines().get(0).reservationId();
        String refRelKey = "bin-rel-ref-" + ref1;
        ReleaseRequest byRef = new ReleaseRequest(null, "SALES_ORDER", ref1, refRelKey);
        ReleaseResult refReleased = inCallerTransaction(() -> reservationApi.release(byRef));
        assertEquals("RELEASED", refReleased.status());
        assertEquals(List.of(res1Id), refReleased.releasedReservationIds());
        assertQty("4", refReleased.releasedQty());
        assertEquals("RELEASED", reservationStatus(res1Id));
        assertNotNull(allocations(res1Id));
        assertEquals(0, allocations(res1Id).size());
        Map<UUID, Map<String, Object>> afterRef = balancesByBin(wh, sku.id());
        assertQty("0", dec(afterRef.get(binA).get("reserved_qty")));
        assertQty("0", dec(afterRef.get(binB).get("reserved_qty")));
        assertQty("3", dec(afterRef.get(binA).get("available_qty")));
        assertQty("2", dec(afterRef.get(binB).get("available_qty")));

        // Replay same release key: old result, no double subtract/event.
        ReleaseResult refReplay = inCallerTransaction(() -> reservationApi.release(byRef));
        assertEquals(List.of(res1Id), refReplay.releasedReservationIds());
        assertQty("4", refReplay.releasedQty());
        assertQty("0", dec(balanceRow(wh, sku.id(), binA).get("reserved_qty")));
        assertEquals(1, TestModuleEventPublisher.events(tenantId,
            InventoryOutboxPublisher.RESERVATION_RELEASED).size());

        // Reserve again, release by id, replay same key, then conflict with another row.
        UUID ref2 = UUID.randomUUID();
        ReservationResult res2 = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", ref2, "SO-BIN-REL-2", "bin-rel-res-2-" + ref2, null,
                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("4"), "EA", null)))));
        UUID res2Id = res2.lines().get(0).reservationId();
        String idKey = "bin-rel-id-" + ref2;
        ReleaseRequest byId = new ReleaseRequest(res2Id, "SALES_ORDER", ref2, idKey);
        ReleaseResult idReleased = inCallerTransaction(() -> reservationApi.release(byId));
        assertEquals("RELEASED", idReleased.status());
        assertEquals(List.of(res2Id), idReleased.releasedReservationIds());
        assertQty("4", idReleased.releasedQty());
        assertQty("0", dec(balanceRow(wh, sku.id(), binA).get("reserved_qty")));
        assertQty("0", dec(balanceRow(wh, sku.id(), binB).get("reserved_qty")));
        assertEquals(2, TestModuleEventPublisher.events(tenantId,
            InventoryOutboxPublisher.RESERVATION_RELEASED).size());

        UUID ref3 = UUID.randomUUID();
        ReservationResult res3 = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", ref3, "SO-BIN-REL-3", "bin-rel-res-3-" + ref3, null,
                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("1"), "EA", null)))));
        UUID res3Id = res3.lines().get(0).reservationId();
        ReleaseRequest conflictReq = new ReleaseRequest(res3Id, "SALES_ORDER", ref3, idKey);
        ApiException conflict = assertThrows(ApiException.class, () ->
            inCallerTransaction(() -> reservationApi.release(conflictReq)));
        assertEquals(409, conflict.getStatusCode());
        assertEquals("INV_IDEMPOTENCY_CONFLICT", conflict.getCode());
        assertEquals("ACTIVE", reservationStatus(res3Id));
        assertQty("1", dec(balanceRow(wh, sku.id(), binA).get("reserved_qty")));
        ReleaseResult res3Released = inCallerTransaction(() -> reservationApi.release(
            new ReleaseRequest(res3Id, "SALES_ORDER", ref3, "bin-rel-id-3-" + ref3)));
        assertQty("1", res3Released.releasedQty());

        // Legacy REST cancel releases every allocated bucket.
        UUID ref4 = UUID.randomUUID();
        ReservationResult res4 = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", ref4, "SO-BIN-REL-4", "bin-rel-res-4-" + ref4, null,
                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("4"), "EA", null)))));
        UUID res4Id = res4.lines().get(0).reservationId();
        Response cancelled = api(ALL).body(map("reason", "bin cancel"))
            .post(RESERVATIONS + "/{id}/cancel", res4Id);
        assertStatus(cancelled, 200);
        assertEquals("RELEASED", cancelled.jsonPath().getString("data.status"));
        assertQty("4", dec(cancelled.jsonPath().getString("data.qty_released")));
        assertQty("0", dec(balanceRow(wh, sku.id(), binA).get("reserved_qty")));
        assertQty("0", dec(balanceRow(wh, sku.id(), binB).get("reserved_qty")));
        assertEquals(0, allocations(res4Id).size());

        // Legacy REST partial release takes from the first bucket (A) first.
        UUID ref5 = UUID.randomUUID();
        ReservationResult res5 = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", ref5, "SO-BIN-REL-5", "bin-rel-res-5-" + ref5, null,
                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("4"), "EA", null)))));
        UUID res5Id = res5.lines().get(0).reservationId();
        Response partial = api(ALL).body(map("qty", 2, "reason", "partial bin release"))
            .post(RESERVATIONS + "/{id}/release", res5Id);
        assertStatus(partial, 200);
        assertEquals("PARTIAL", partial.jsonPath().getString("data.status"));
        assertQty("2", dec(partial.jsonPath().getString("data.qty_released")));
        Map<UUID, Map<String, Object>> afterPartial = balancesByBin(wh, sku.id());
        assertQty("1", dec(afterPartial.get(binA).get("reserved_qty")));
        assertQty("1", dec(afterPartial.get(binB).get("reserved_qty")));
        JsonNode partialAlloc = allocations(res5Id);
        assertEquals(2, partialAlloc.size());
        assertEquals(binA.toString(), entry(partialAlloc, 0).path("bin_id").asText());
        assertQty("1", new BigDecimal(entry(partialAlloc, 0).path("qty").asText()));
        assertEquals(binB.toString(), entry(partialAlloc, 1).path("bin_id").asText());
        assertQty("1", new BigDecimal(entry(partialAlloc, 1).path("qty").asText()));
        ReleaseResult rest = inCallerTransaction(() -> reservationApi.release(
            new ReleaseRequest(res5Id, "SALES_ORDER", ref5, "bin-rel-rest-5-" + ref5)));
        assertQty("2", rest.releasedQty());
        assertQty("0", dec(balanceRow(wh, sku.id(), binA).get("reserved_qty")));
        assertQty("0", dec(balanceRow(wh, sku.id(), binB).get("reserved_qty")));
    }

    // ------------------------------------------------------------------
    // 3. Expire and consume release the correct buckets
    // ------------------------------------------------------------------

    @Test
    void binAwareExpireAndConsumeReleaseCorrectBuckets() {
        BinWarehouse bw = simpleWarehouseWithTwoBins("W-BIN-EXP", "BIN-EXP-A", "BIN-EXP-B");
        UUID wh = bw.warehouseId();
        UUID binA = bw.binA();
        UUID binB = bw.binB();
        SkuRef sku = createSku("BIN-EXP-SKU", null, "Bin expire consume", "NONE", null);
        receiveStock(wh, sku, new BigDecimal("3"), new BigDecimal("10"), binA, null, null);
        receiveStock(wh, sku, new BigDecimal("2"), new BigDecimal("10"), binB, null, null);

        // Expire: active hold with hold_expires_at in the past releases each bucket.
        UUID refExp = UUID.randomUUID();
        ReservationResult expiredRes = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", refExp, "SO-BIN-EXP", "bin-exp-" + refExp,
                Instant.now().minusSeconds(60),
                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("4"), "EA", null)))));
        UUID expiredId = expiredRes.lines().get(0).reservationId();
        Integer expiredCount = TenantContextBridge.withTenant(tenantId,
            () -> reservationService.releaseExpired(tenantId));
        assertTrue(expiredCount != null && expiredCount >= 1);
        assertEquals("EXPIRED", reservationStatus(expiredId));
        assertQty("0", dec(balanceRow(wh, sku.id(), binA).get("reserved_qty")));
        assertQty("0", dec(balanceRow(wh, sku.id(), binB).get("reserved_qty")));
        assertNotNull(allocations(expiredId));
        assertEquals(0, allocations(expiredId).size());

        // Consume: issue posting with RESERVATION reference deducts allocations in
        // order and releases reserved_qty on the allocated bucket.
        UUID refConsume = UUID.randomUUID();
        ReservationResult consumeRes = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", refConsume, "SO-BIN-CONSUME",
                "bin-consume-" + refConsume, null,
                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("4"), "EA", null)))));
        UUID consumeId = consumeRes.lines().get(0).reservationId();
        assertQty("3", dec(balanceRow(wh, sku.id(), binA).get("reserved_qty")));
        assertQty("1", dec(balanceRow(wh, sku.id(), binB).get("reserved_qty")));

        Response issueCreated = createIssue(wh, sku.id(), BigDecimal.ONE, consumeId);
        UUID issueId = UUID.fromString(idOf(issueCreated, 201));
        Response issueLines = api(ALL).get(ISSUES + "/{id}/lines", issueId);
        assertStatus(issueLines, 200);
        UUID lineId = UUID.fromString(issueLines.jsonPath().getString("data.items[0].id"));
        Response picked = api(ALL).body(map(
            "lines", List.of(map("line_id", lineId, "picked_qty", 1, "bin_id", binB))))
            .post(ISSUES + "/{id}/pick", issueId);
        assertStatus(picked, 200);
        Response posted = api(ALL).post(ISSUES + "/{id}/post", issueId);
        assertStatus(posted, 200);

        String status = TestDb.queryString(
            "SELECT status FROM stock_reservations WHERE tenant_id = ? AND id = ?",
            tenantId, consumeId);
        assertEquals("PARTIAL", status);
        assertQty("1", dec(TestDb.queryString(
            "SELECT qty_consumed::text FROM stock_reservations WHERE tenant_id = ? AND id = ?",
            tenantId, consumeId)));
        JsonNode remaining = allocations(consumeId);
        assertNotNull(remaining);
        assertEquals(2, remaining.size());
        assertEquals(binA.toString(), entry(remaining, 0).path("bin_id").asText());
        assertQty("2", new BigDecimal(entry(remaining, 0).path("qty").asText()));
        assertEquals(binB.toString(), entry(remaining, 1).path("bin_id").asText());
        assertQty("1", new BigDecimal(entry(remaining, 1).path("qty").asText()));

        Map<UUID, Map<String, Object>> afterConsume = balancesByBin(wh, sku.id());
        assertQty("3", dec(afterConsume.get(binA).get("on_hand_qty")));
        assertQty("2", dec(afterConsume.get(binA).get("reserved_qty")));
        assertQty("1", dec(afterConsume.get(binA).get("available_qty")));
        assertQty("1", dec(afterConsume.get(binB).get("on_hand_qty")));
        assertQty("1", dec(afterConsume.get(binB).get("reserved_qty")));
        assertQty("0", dec(afterConsume.get(binB).get("available_qty")));
        AvailabilityItem avail = availability(wh, sku.id());
        assertQty("4", avail.onHandQty());
        assertQty("3", avail.reservedQty());
        assertQty("1", avail.availableQty());
    }

    // ------------------------------------------------------------------
    // 4. Concurrency on shared bin stock
    // ------------------------------------------------------------------

    @Test
    void concurrentReservesOnSharedBinStockAllowExactlyOne() throws Exception {
        BinWarehouse bw = simpleWarehouseWithTwoBins("W-BIN-CONC", "BIN-CONC-A", "BIN-CONC-B");
        UUID wh = bw.warehouseId();
        UUID binA = bw.binA();
        UUID binB = bw.binB();
        SkuRef sku = createSku("BIN-CONC-SKU", null, "Bin concurrent", "NONE", null);
        receiveStock(wh, sku, new BigDecimal("3"), new BigDecimal("10"), binA, null, null);
        receiveStock(wh, sku, new BigDecimal("2"), new BigDecimal("10"), binB, null, null);

        UUID[] refs = {UUID.randomUUID(), UUID.randomUUID()};
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < 2; i++) {
                final int idx = i;
                futures.add(pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    try {
                        return inCallerTransaction(() -> reservationApi.reserve(
                            new ReserveRequest("SALES_ORDER", refs[idx], "SO-BIN-CONC-" + idx,
                                "bin-conc-" + refs[idx], null,
                                List.of(new ReserveLine(sku.id(), wh, new BigDecimal("4"), "EA",
                                    null)))));
                    } catch (ApiException e) {
                        return e;
                    }
                }));
            }
            start.countDown();
            int succeeded = 0;
            int rejected = 0;
            for (Future<Object> future : futures) {
                Object outcome = future.get(60, TimeUnit.SECONDS);
                if (outcome instanceof ReservationResult result) {
                    succeeded++;
                    assertEquals(1, result.lines().size());
                    assertQty("4", result.lines().get(0).qty());
                } else if (outcome instanceof ApiException e) {
                    rejected++;
                    assertEquals(422, e.getStatusCode());
                    assertEquals("ERR_INSUFFICIENT_AVAILABLE_STOCK", e.getCode());
                    assertQty("1", new BigDecimal(String.valueOf(e.getParams().get("available"))));
                } else {
                    throw new AssertionError("Unexpected outcome: " + outcome);
                }
            }
            assertEquals(1, succeeded, "exactly one concurrent reserve must succeed");
            assertEquals(1, rejected, "the second concurrent reserve must be rejected with 422");
        } finally {
            pool.shutdownNow();
        }
        Map<UUID, Map<String, Object>> balances = balancesByBin(wh, sku.id());
        assertQty("3", dec(balances.get(binA).get("reserved_qty")));
        assertQty("1", dec(balances.get(binB).get("reserved_qty")));
        assertQty("0", dec(balances.get(binA).get("available_qty")));
        assertQty("1", dec(balances.get(binB).get("available_qty")));
        assertEquals(1, TestDb.queryLong(
            "SELECT count(*) FROM stock_reservations WHERE tenant_id = ? AND reference_id IN (?, ?)",
            tenantId, refs[0], refs[1]));
        assertEquals(1, TestModuleEventPublisher.events(tenantId,
            InventoryOutboxPublisher.RESERVATION_CREATED).size());
    }

    // ------------------------------------------------------------------
    // 5. Original BUG-815 repro + bin_mode=NONE regression
    // ------------------------------------------------------------------

    @Test
    void receiptWithoutBinOnSimpleWarehouseReservesSuccessfullyAndNoneKeepsLegacy() {
        // Original repro: SIMPLE warehouse + default bin + receipt 5 without bin.
        UUID whSimple = createWarehouse("W-BIN-REPRO", "SIMPLE", "PHYSICAL", null, false);
        UUID defaultBin = createBin(whSimple, null, null, "BIN-REPRO-DEF");
        assertStatus(setDefaultBin(defaultBin), 200);
        SkuRef sku = createSku("BIN-REPRO-SKU", null, "Bin repro", "NONE", null);
        receiveStock(whSimple, sku, new BigDecimal("5"), new BigDecimal("10"), null, null, null);

        Map<UUID, Map<String, Object>> balances = balancesByBin(whSimple, sku.id());
        assertEquals(1, balances.size());
        assertTrue(balances.containsKey(defaultBin));
        assertQty("5", dec(balances.get(defaultBin).get("on_hand_qty")));
        assertQty("5", dec(balances.get(defaultBin).get("available_qty")));
        AvailabilityItem avail = availability(whSimple, sku.id());
        assertQty("5", avail.onHandQty());
        assertQty("5", avail.availableQty());

        UUID refId = UUID.randomUUID();
        ReservationResult result = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", refId, "SO-BIN-REPRO", "bin-repro-" + refId, null,
                List.of(new ReserveLine(sku.id(), whSimple, new BigDecimal("5"), "EA", null)))));
        assertEquals("ACTIVE", result.status());
        assertEquals(1, result.lines().size());
        assertQty("5", result.lines().get(0).qty());
        JsonNode alloc = allocations(result.lines().get(0).reservationId());
        assertNotNull(alloc);
        assertEquals(1, alloc.size());
        assertEquals(defaultBin.toString(), entry(alloc, 0).path("bin_id").asText());
        assertQty("5", new BigDecimal(entry(alloc, 0).path("qty").asText()));
        assertQty("5", dec(balanceRow(whSimple, sku.id(), defaultBin).get("reserved_qty")));
        assertQty("0", dec(balanceRow(whSimple, sku.id(), defaultBin).get("available_qty")));

        // bin_mode=NONE regression: legacy bucket bin_id NULL, bin_allocations stays NULL.
        UUID whNone = createWarehouse("W-BIN-NONE", "NONE", "PHYSICAL", null, false);
        SkuRef skuNone = createSku("BIN-NONE-SKU", null, "Bin none", "NONE", null);
        receiveStock(whNone, skuNone, new BigDecimal("5"), new BigDecimal("10"), null, null, null);
        UUID noneRef = UUID.randomUUID();
        ReservationResult noneResult = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", noneRef, "SO-NONE", "bin-none-" + noneRef, null,
                List.of(new ReserveLine(skuNone.id(), whNone, new BigDecimal("2"), "EA", null)))));
        assertEquals(1, noneResult.lines().size());
        assertNull(allocations(noneResult.lines().get(0).reservationId()));
        assertQty("2", dec(balanceRow(whNone, skuNone.id(), null).get("reserved_qty")));
        assertQty("3", dec(balanceRow(whNone, skuNone.id(), null).get("available_qty")));
    }
}
