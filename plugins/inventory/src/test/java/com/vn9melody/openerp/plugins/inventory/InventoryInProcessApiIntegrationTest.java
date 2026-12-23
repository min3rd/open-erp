package com.vn9melody.openerp.plugins.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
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
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi.CreateReturnInRequest;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi.ReturnInLine;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi.ReturnInResult;
import com.vn9melody.openerp.plugins.inventory.service.InventoryAuditTrail;
import com.vn9melody.openerp.plugins.inventory.service.InventoryOutboxPublisher;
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
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Sprint 14 / TASK-806 — real PostgreSQL + Redis tests for the inventory
 * in-process contracts (ADR-S14-002 §2): availability, reserve/release in the
 * caller's JTA transaction, RETURN_IN DRAFT voucher creation, fail-closed
 * module status and additive voucher event payloads.
 */
@QuarkusTest
@QuarkusTestResource(InventoryTestEnv.class)
class InventoryInProcessApiIntegrationTest extends InventoryApiTestBase {

    private static final Set<String> PERMISSIONS = Set.of(ALL);

    @Inject InventoryAvailabilityApi availabilityApi;
    @Inject InventoryReservationApi reservationApi;
    @Inject InventoryVoucherApi voucherApi;
    @Inject InventoryAuditTrail auditTrail;

    @BeforeEach
    void resetInProcessState() {
        TestModuleEventPublisher.reset();
        TestModuleStatusPort.reset();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private <T> T inCallerTransaction(UUID tenant, UUID actor, Supplier<T> work) {
        ManagedContext requestContext = Arc.container().requestContext();
        boolean activated = !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        try {
            TenantContext context = Arc.container().instance(TenantContext.class).get();
            context.set(tenant, actor, Set.of("test-role"), Set.of(), PERMISSIONS, Set.of(), false);
            return TenantContextBridge.withTenant(tenant, () ->
                QuarkusTransaction.requiringNew().call(work::get));
        } finally {
            if (activated) {
                requestContext.terminate();
            }
        }
    }

    private <T> T inCallerTransaction(Supplier<T> work) {
        return inCallerTransaction(tenantId, actorId, work);
    }

    private void withRequestContextNoTransaction(Runnable work) {
        ManagedContext requestContext = Arc.container().requestContext();
        boolean activated = !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        try {
            TenantContext context = Arc.container().instance(TenantContext.class).get();
            context.set(tenantId, actorId, Set.of("test-role"), Set.of(), PERMISSIONS, Set.of(), false);
            work.run();
        } finally {
            if (activated) {
                requestContext.terminate();
            }
        }
    }

    private SkuRef createBoxSku(String code) {
        return createSkuWithUoms(code, "Sku " + code, "NONE", List.of(
            map("uom_code", "EA", "conversion_factor", BigDecimal.ONE, "is_base", true),
            map("uom_code", "BOX", "conversion_factor", new BigDecimal("12"), "is_base", false)));
    }

    private static void assertQty(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
            "expected " + expected + " but was " + actual);
    }

    private Map<String, Object> balance(UUID warehouseId, UUID skuId) {
        Response response = api(ALL)
            .queryParam("warehouse_id", warehouseId)
            .queryParam("sku_id", skuId)
            .get("/api/v1/inventory/stock-balances");
        assertStatus(response, 200);
        List<Map<String, Object>> items = response.jsonPath().getList("data.items");
        return items.isEmpty() ? Map.of() : items.get(0);
    }

    private static BigDecimal decimalOf(Object value) {
        return new BigDecimal(String.valueOf(value));
    }

    private static List<Map<String, Object>> mapList(Object value) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> list = (List<Map<String, Object>>) value;
        return list;
    }

    private long countReservations(UUID referenceId) {
        return TestDb.queryLong(
            "SELECT count(*) FROM stock_reservations WHERE tenant_id = ? AND reference_id = ?",
            tenantId, referenceId);
    }

    // ------------------------------------------------------------------
    // 1. Availability
    // ------------------------------------------------------------------

    @Test
    void availabilityPaginatesConvertsUomValidatesAndFailsClosed() {
        UUID wh1 = createWarehouse("W-AV-1");
        UUID wh2 = createWarehouse("W-AV-2");
        List<SkuRef> skus = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            skus.add(createSku("AV-SKU-" + i, null, "Avail " + i, "NONE", null));
        }
        SkuRef boxSku = createBoxSku("AV-BOX-SKU");
        receiveStock(wh1, skus.get(0), new BigDecimal("10"), new BigDecimal("5"), null, null, null);
        receiveStock(wh2, skus.get(1), new BigDecimal("5"), new BigDecimal("5"), null, null, null);
        receiveStock(wh1, boxSku, new BigDecimal("24"), new BigDecimal("5"), null, null, null);

        List<UUID> allIds = new ArrayList<>(skus.stream().map(SkuRef::id).toList());
        allIds.add(boxSku.id());

        // 12 SKUs x 2 warehouses = 24 pairs; size 20 must yield 2 pages (no fixed size=100).
        PageResult<AvailabilityItem> page0 = inCallerTransaction(() ->
            availabilityApi.checkAvailability(new AvailabilityQuery(allIds, null, null, 0, 20)));
        assertEquals(20, page0.items().size());
        assertEquals(24, page0.totalItems());
        assertEquals(2, page0.totalPages());
        assertEquals(0, page0.page());
        assertEquals(20, page0.size());
        assertTrue(page0.hasNext());

        PageResult<AvailabilityItem> page1 = inCallerTransaction(() ->
            availabilityApi.checkAvailability(new AvailabilityQuery(allIds, null, null, 1, 20)));
        assertEquals(4, page1.items().size());
        assertFalse(page1.hasNext());

        List<AvailabilityItem> collected = inCallerTransaction(() -> {
            List<AvailabilityItem> out = new ArrayList<>();
            int page = 0;
            while (true) {
                PageResult<AvailabilityItem> result = availabilityApi.checkAvailability(
                    new AvailabilityQuery(allIds, null, null, page, 20));
                out.addAll(result.items());
                if (!result.hasNext()) {
                    break;
                }
                page++;
            }
            return out;
        });
        assertEquals(24, collected.size());
        assertEquals(24, collected.stream()
            .map(i -> i.skuId() + "|" + i.warehouseId()).distinct().count());

        AvailabilityItem first = collected.stream()
            .filter(i -> i.skuId().equals(skus.get(0).id()) && i.warehouseId().equals(wh1))
            .findFirst().orElseThrow();
        assertEquals("AV-SKU-0", first.skuCode());
        assertEquals("Avail 0", first.skuName());
        assertEquals("W-AV-1", first.warehouseCode());
        assertEquals("Warehouse W-AV-1", first.warehouseName());
        assertEquals("EA", first.uomCode());
        assertQty("10", first.onHandQty());
        assertQty("0", first.reservedQty());
        assertQty("10", first.availableQty());

        // Explicit warehouse filter returns only that warehouse's 12 pairs.
        PageResult<AvailabilityItem> filtered = inCallerTransaction(() ->
            availabilityApi.checkAvailability(new AvailabilityQuery(allIds, wh1, null, 0, 20)));
        assertEquals(12, filtered.totalItems());
        assertEquals(12, filtered.items().size());
        assertTrue(filtered.items().stream().allMatch(i -> wh1.equals(i.warehouseId())));

        // UoM conversion: 24 EA = 2 BOX (factor 12).
        PageResult<AvailabilityItem> boxed = inCallerTransaction(() ->
            availabilityApi.checkAvailability(
                new AvailabilityQuery(List.of(boxSku.id()), wh1, "BOX", 0, 20)));
        assertEquals(1, boxed.items().size());
        AvailabilityItem boxItem = boxed.items().get(0);
        assertEquals("BOX", boxItem.uomCode());
        assertQty("2", boxItem.onHandQty());
        assertQty("2", boxItem.availableQty());

        // Validation errors -> 400 INV_VALIDATION_REQUIRED.
        ApiException empty = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            availabilityApi.checkAvailability(new AvailabilityQuery(List.of(), null, null, 0, 20))));
        assertEquals(400, empty.getStatusCode());
        assertEquals("INV_VALIDATION_REQUIRED", empty.getCode());
        ApiException badSize = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            availabilityApi.checkAvailability(new AvailabilityQuery(allIds, null, null, 0, 30))));
        assertEquals(400, badSize.getStatusCode());
        assertEquals("INV_VALIDATION_REQUIRED", badSize.getCode());
        ApiException badPage = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            availabilityApi.checkAvailability(new AvailabilityQuery(allIds, null, null, -1, 20))));
        assertEquals(400, badPage.getStatusCode());
        List<UUID> tooMany = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            tooMany.add(UUID.randomUUID());
        }
        ApiException chunk = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            availabilityApi.checkAvailability(new AvailabilityQuery(tooMany, null, null, 0, 20))));
        assertEquals(400, chunk.getStatusCode());
        ApiException missingWh = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            availabilityApi.checkAvailability(
                new AvailabilityQuery(allIds, UUID.randomUUID(), null, 0, 20))));
        assertEquals(404, missingWh.getStatusCode());
        assertEquals("INV_WAREHOUSE_NOT_FOUND", missingWh.getCode());

        // Fail-closed when module is disabled.
        TestModuleStatusPort.disable("inventory");
        try {
            ApiException disabled = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
                availabilityApi.checkAvailability(new AvailabilityQuery(allIds, null, null, 0, 20))));
            assertEquals(403, disabled.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", disabled.getCode());
            assertEquals("inventory", disabled.getParams().get("module"));
        } finally {
            TestModuleStatusPort.enable("inventory");
        }
    }

    // ------------------------------------------------------------------
    // 2. Reserve
    // ------------------------------------------------------------------

    @Test
    void reserveUsesCallerTransactionIsIdempotentAndRollsBackOnShortage() {
        UUID wh1 = createWarehouse("W-RES-1");
        UUID wh2 = createWarehouse("W-RES-2");
        SkuRef skuA = createSku("RES-SKU-A", null, "Reserve A", "NONE", null);
        SkuRef skuB = createSku("RES-SKU-B", null, "Reserve B", "NONE", null);
        receiveStock(wh1, skuA, new BigDecimal("10"), new BigDecimal("5"), null, null, null);
        receiveStock(wh1, skuB, new BigDecimal("4"), new BigDecimal("5"), null, null, null);
        receiveStock(wh2, skuA, new BigDecimal("5"), new BigDecimal("5"), null, null, null);

        UUID soId = UUID.randomUUID();
        String key = "so-reserve:" + soId + ":a";
        Instant holdExpiresAt = Instant.now().plusSeconds(3600);
        ReserveRequest request = new ReserveRequest("SALES_ORDER", soId, "SO-001", key, holdExpiresAt,
            List.of(new ReserveLine(skuA.id(), wh1, new BigDecimal("3"), "EA", null),
                new ReserveLine(skuB.id(), wh1, new BigDecimal("2"), "EA", null)));

        ReservationResult result = inCallerTransaction(() -> reservationApi.reserve(request));
        assertEquals("ACTIVE", result.status());
        assertEquals(2, result.lines().size());
        ReservedLine lineA = result.lines().get(0);
        ReservedLine lineB = result.lines().get(1);
        assertNotNull(lineA.reservationId());
        assertNotNull(lineB.reservationId());
        assertFalse(lineA.reservationId().equals(lineB.reservationId()));
        assertEquals(skuA.id(), lineA.skuId());
        assertEquals(wh1, lineA.warehouseId());
        assertQty("3", lineA.qty());
        assertEquals("EA", lineA.uomCode());
        assertEquals("ACTIVE", lineA.status());
        assertQty("2", lineB.qty());

        assertQty("3", decimalOf(balance(wh1, skuA.id()).get("reserved_qty")));
        assertQty("7", decimalOf(balance(wh1, skuA.id()).get("available_qty")));
        assertQty("2", decimalOf(balance(wh1, skuB.id()).get("reserved_qty")));

        // Availability reflects the reservation immediately.
        AvailabilityItem availableItem = inCallerTransaction(() -> availabilityApi
            .checkAvailability(new AvailabilityQuery(List.of(skuA.id()), wh1, null, 0, 20)))
            .items().get(0);
        assertQty("3", availableItem.reservedQty());
        assertQty("7", availableItem.availableQty());

        List<TestModuleEventPublisher.Event> created = TestModuleEventPublisher.events(
            tenantId, InventoryOutboxPublisher.RESERVATION_CREATED);
        assertEquals(2, created.size());
        for (TestModuleEventPublisher.Event event : created) {
            assertEquals(tenantId.toString(), event.payload().get("tenant_id"));
            assertEquals(wh1.toString(), event.payload().get("warehouse_id"));
            assertNotNull(event.payload().get("sku_id"));
        }

        // Same key + same payload replays the previous result without new rows/events.
        ReservationResult replay = inCallerTransaction(() -> reservationApi.reserve(request));
        assertEquals(2, replay.lines().size());
        assertEquals(lineA.reservationId(), replay.lines().get(0).reservationId());
        assertEquals(lineB.reservationId(), replay.lines().get(1).reservationId());
        assertEquals(2, countReservations(soId));
        assertEquals(2, TestModuleEventPublisher.events(
            tenantId, InventoryOutboxPublisher.RESERVATION_CREATED).size());

        // Same key + different payload -> 409 INV_IDEMPOTENCY_CONFLICT.
        ReserveRequest changed = new ReserveRequest("SALES_ORDER", soId, "SO-001", key, holdExpiresAt,
            List.of(new ReserveLine(skuA.id(), wh1, new BigDecimal("4"), "EA", null),
                new ReserveLine(skuB.id(), wh1, new BigDecimal("2"), "EA", null)));
        ApiException conflict = assertThrows(ApiException.class, () ->
            inCallerTransaction(() -> reservationApi.reserve(changed)));
        assertEquals(409, conflict.getStatusCode());
        assertEquals("INV_IDEMPOTENCY_CONFLICT", conflict.getCode());

        // MANDATORY: calling reserve outside a JTA transaction must fail and write nothing.
        UUID noTxSo = UUID.randomUUID();
        ReserveRequest noTxRequest = new ReserveRequest("SALES_ORDER", noTxSo, "SO-NOTX",
            "so-reserve:" + noTxSo + ":a", null,
            List.of(new ReserveLine(skuA.id(), wh1, BigDecimal.ONE, "EA", null)));
        assertThrows(RuntimeException.class, () -> withRequestContextNoTransaction(() ->
            reservationApi.reserve(noTxRequest)));
        assertEquals(0, countReservations(noTxSo));

        // Insufficient stock inside a simulated CRM transaction rolls back EVERYTHING:
        // a marker row written earlier in the same transaction (Pending Exposure stand-in)
        // and the first line's reservation must disappear; no event is committed.
        UUID shortSo = UUID.randomUUID();
        UUID markerId = UUID.randomUUID();
        ReserveRequest shortage = new ReserveRequest("SALES_ORDER", shortSo, "SO-SHORT",
            "so-reserve:" + shortSo + ":a", null,
            List.of(new ReserveLine(skuB.id(), wh1, BigDecimal.ONE, "EA", null),
                new ReserveLine(skuA.id(), wh1, new BigDecimal("100"), "EA", null)));
        ApiException insufficient = assertThrows(ApiException.class, () -> inCallerTransaction(() -> {
            auditTrail.record(tenantId, actorId, "CRM_PENDING_EXPOSURE", markerId,
                InventoryAuditEvent.CREATE, null, Map.of("amount", "100"), null);
            return reservationApi.reserve(shortage);
        }));
        assertEquals(422, insufficient.getStatusCode());
        assertEquals("ERR_INSUFFICIENT_AVAILABLE_STOCK", insufficient.getCode());
        assertEquals(skuA.id().toString(), insufficient.getParams().get("sku_id"));
        assertEquals(wh1.toString(), insufficient.getParams().get("warehouse_id"));
        assertQty("7", new BigDecimal(String.valueOf(insufficient.getParams().get("available"))));
        assertQty("100", new BigDecimal(String.valueOf(insufficient.getParams().get("requested"))));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> alternatives = (List<Map<String, Object>>)
            insufficient.getParams().get("alternatives");
        assertEquals(1, alternatives.size());
        assertEquals(wh2.toString(), alternatives.get(0).get("warehouse_id"));
        assertEquals("W-RES-2", alternatives.get(0).get("warehouse_code"));
        assertQty("5", new BigDecimal(String.valueOf(alternatives.get(0).get("available_qty"))));

        assertEquals(0, countReservations(shortSo));
        assertEquals(0, TestDb.queryLong(
            "SELECT count(*) FROM inventory_audit_logs WHERE tenant_id = ? AND entity_id = ?",
            tenantId, markerId));
        assertQty("3", decimalOf(balance(wh1, skuA.id()).get("reserved_qty")));
        assertQty("2", decimalOf(balance(wh1, skuB.id()).get("reserved_qty")));
        assertEquals(2, TestModuleEventPublisher.events(
            tenantId, InventoryOutboxPublisher.RESERVATION_CREATED).size());

        // Module disabled -> 403 on reserve.
        TestModuleStatusPort.disable("inventory");
        try {
            ApiException disabled = assertThrows(ApiException.class, () ->
                inCallerTransaction(() -> reservationApi.reserve(request)));
            assertEquals(403, disabled.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", disabled.getCode());
            assertEquals("inventory", disabled.getParams().get("module"));
        } finally {
            TestModuleStatusPort.enable("inventory");
        }
    }

    // ------------------------------------------------------------------
    // 3. Release
    // ------------------------------------------------------------------

    @Test
    void releaseByIdAndReferenceIsIdempotentAndReleasesRemainingQty() {
        UUID wh = createWarehouse("W-REL-1");
        SkuRef skuA = createSku("REL-SKU-A", null, "Release A", "NONE", null);
        SkuRef skuB = createSku("REL-SKU-B", null, "Release B", "NONE", null);
        receiveStock(wh, skuA, new BigDecimal("10"), new BigDecimal("5"), null, null, null);
        receiveStock(wh, skuB, new BigDecimal("5"), new BigDecimal("5"), null, null, null);

        UUID soId = UUID.randomUUID();
        ReservationResult reserved = inCallerTransaction(() -> reservationApi.reserve(
            new ReserveRequest("SALES_ORDER", soId, "SO-REL", "so-reserve:" + soId + ":a", null,
                List.of(new ReserveLine(skuA.id(), wh, new BigDecimal("3"), "EA", null),
                    new ReserveLine(skuB.id(), wh, new BigDecimal("2"), "EA", null)))));
        UUID resA = reserved.lines().get(0).reservationId();
        UUID resB = reserved.lines().get(1).reservationId();

        String releaseKeyA = "so-release-a:" + soId;
        ReleaseRequest releaseA = new ReleaseRequest(resA, "SALES_ORDER", soId, releaseKeyA);
        ReleaseResult releasedA = inCallerTransaction(() -> reservationApi.release(releaseA));
        assertEquals("RELEASED", releasedA.status());
        assertEquals(List.of(resA), releasedA.releasedReservationIds());
        assertQty("3", releasedA.releasedQty());
        Response resAGet = api(ALL).get("/api/v1/inventory/reservations/{id}", resA);
        assertStatus(resAGet, 200);
        assertEquals("RELEASED", resAGet.jsonPath().getString("data.status"));
        assertQty("3", decimalOf(resAGet.jsonPath().getString("data.qty_released")));
        assertQty("0", decimalOf(balance(wh, skuA.id()).get("reserved_qty")));
        assertQty("10", decimalOf(balance(wh, skuA.id()).get("available_qty")));
        assertEquals(1, TestModuleEventPublisher.events(
            tenantId, InventoryOutboxPublisher.RESERVATION_RELEASED).size());

        // Replay same key + same payload returns the old result, no double release/event.
        ReleaseResult replayA = inCallerTransaction(() -> reservationApi.release(releaseA));
        assertEquals("RELEASED", replayA.status());
        assertEquals(List.of(resA), replayA.releasedReservationIds());
        assertQty("3", replayA.releasedQty());
        assertQty("0", decimalOf(balance(wh, skuA.id()).get("reserved_qty")));
        assertEquals(1, TestModuleEventPublisher.events(
            tenantId, InventoryOutboxPublisher.RESERVATION_RELEASED).size());

        // Same key + different reservation -> 409 INV_IDEMPOTENCY_CONFLICT.
        ReleaseRequest conflictReq = new ReleaseRequest(resB, "SALES_ORDER", soId, releaseKeyA);
        ApiException conflict = assertThrows(ApiException.class, () ->
            inCallerTransaction(() -> reservationApi.release(conflictReq)));
        assertEquals(409, conflict.getStatusCode());
        assertEquals("INV_IDEMPOTENCY_CONFLICT", conflict.getCode());

        // Release by reference releases the remaining reservation.
        String releaseKeyRef = "so-release:" + soId;
        ReleaseRequest releaseByRef = new ReleaseRequest(null, "SALES_ORDER", soId, releaseKeyRef);
        ReleaseResult releasedRef = inCallerTransaction(() -> reservationApi.release(releaseByRef));
        assertEquals("RELEASED", releasedRef.status());
        assertEquals(List.of(resB), releasedRef.releasedReservationIds());
        assertQty("2", releasedRef.releasedQty());
        Response resBGet = api(ALL).get("/api/v1/inventory/reservations/{id}", resB);
        assertStatus(resBGet, 200);
        assertEquals("RELEASED", resBGet.jsonPath().getString("data.status"));
        assertQty("0", decimalOf(balance(wh, skuB.id()).get("reserved_qty")));
        assertEquals(2, TestModuleEventPublisher.events(
            tenantId, InventoryOutboxPublisher.RESERVATION_RELEASED).size());

        ReleaseResult replayRef = inCallerTransaction(() -> reservationApi.release(releaseByRef));
        assertEquals(List.of(resB), replayRef.releasedReservationIds());
        assertQty("2", replayRef.releasedQty());
        assertEquals(2, TestModuleEventPublisher.events(
            tenantId, InventoryOutboxPublisher.RESERVATION_RELEASED).size());

        // Already released with a new key -> 422 INV_RESERVATION_ALREADY_CONSUMED.
        ApiException already = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            reservationApi.release(new ReleaseRequest(resA, null, null, "so-release-new:" + soId))));
        assertEquals(422, already.getStatusCode());
        assertEquals("INV_RESERVATION_ALREADY_CONSUMED", already.getCode());

        ApiException missing = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            reservationApi.release(new ReleaseRequest(UUID.randomUUID(), null, null,
                "so-release-missing:" + soId))));
        assertEquals(404, missing.getStatusCode());
        assertEquals("INV_RESERVATION_NOT_FOUND", missing.getCode());

        ApiException missingRef = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            reservationApi.release(new ReleaseRequest(null, "SALES_ORDER", UUID.randomUUID(),
                "so-release-noref:" + soId))));
        assertEquals(404, missingRef.getStatusCode());
        assertEquals("INV_RESERVATION_NOT_FOUND", missingRef.getCode());

        TestModuleStatusPort.disable("inventory");
        try {
            ApiException disabled = assertThrows(ApiException.class, () ->
                inCallerTransaction(() -> reservationApi.release(releaseA)));
            assertEquals(403, disabled.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", disabled.getCode());
        } finally {
            TestModuleStatusPort.enable("inventory");
        }
    }

    // ------------------------------------------------------------------
    // 4. RETURN_IN voucher
    // ------------------------------------------------------------------

    @Test
    void createReturnInCreatesDraftVoucherIdempotentlyAndNeverPosts() {
        UUID wh = createWarehouse("W-RET-1");
        SkuRef skuA = createSku("RET-SKU-A", null, "Return A", "NONE", null);
        SkuRef skuB = createSku("RET-SKU-B", null, "Return B", "NONE", null);
        UUID rmaId = UUID.randomUUID();
        String key = "rma-return-in:" + rmaId;
        CreateReturnInRequest request = new CreateReturnInRequest("SALES_RETURN", rmaId, "RMA-001",
            wh, key, List.of(
                new ReturnInLine(skuA.id(), new BigDecimal("3"), "EA", null, null, "GOOD"),
                new ReturnInLine(skuB.id(), new BigDecimal("2"), "EA", null, null, "QUARANTINE")));

        ReturnInResult created = inCallerTransaction(() -> voucherApi.createReturnIn(request));
        assertEquals("RETURN_IN", created.voucherType());
        assertEquals("DRAFT", created.status());
        assertNotNull(created.voucherId());
        assertNotNull(created.voucherNo());
        assertEquals(0, TestModuleEventPublisher.events(
            tenantId, InventoryOutboxPublisher.VOUCHER_POSTED).size());

        Response voucherGet = api(ALL).get("/api/v1/inventory/receipts/{id}", created.voucherId());
        assertStatus(voucherGet, 200);
        assertEquals("DRAFT", voucherGet.jsonPath().getString("data.status"));
        assertEquals("RETURN_IN", voucherGet.jsonPath().getString("data.voucher_type"));
        assertEquals("RMA-001", voucherGet.jsonPath().getString("data.reference_code"));
        assertEquals(wh.toString(), voucherGet.jsonPath().getString("data.to_warehouse_id"));
        assertEquals(1, TestDb.queryLong(
            "SELECT count(*) FROM inventory_vouchers WHERE id = ? AND tenant_id = ? "
                + "AND reference_type = 'SALES_RETURN' AND reference_id = ? AND status = 'DRAFT'",
            created.voucherId(), tenantId, rmaId));

        Response linesResponse = api(ALL).get(
            "/api/v1/inventory/receipts/{id}/lines", created.voucherId());
        assertStatus(linesResponse, 200);
        List<Map<String, Object>> lines = linesResponse.jsonPath().getList("data.items");
        assertEquals(2, lines.size());
        assertEquals("NONE", String.valueOf(lines.get(0).get("tracking_mode")));
        assertEquals(skuA.id().toString(), lines.get(0).get("sku_id"));
        assertQty("3", decimalOf(lines.get(0).get("base_qty")));
        assertNull(lines.get(0).get("qc_status"));
        assertEquals(skuB.id().toString(), lines.get(1).get("sku_id"));
        assertQty("2", decimalOf(lines.get(1).get("base_qty")));
        assertEquals("PENDING", lines.get(1).get("qc_status"));

        // DRAFT only: no ledger posting, on-hand/available unchanged, incoming recorded.
        assertEquals(0, TestDb.queryLong(
            "SELECT count(*) FROM stock_ledger_entries WHERE tenant_id = ? AND voucher_id = ?",
            tenantId, created.voucherId()));
        assertQty("0", decimalOf(balance(wh, skuA.id()).get("on_hand_qty")));
        assertQty("0", decimalOf(balance(wh, skuA.id()).get("available_qty")));
        assertQty("3", decimalOf(balance(wh, skuA.id()).get("incoming_qty")));

        // Same key + same payload -> returns the existing voucher, no duplicates.
        ReturnInResult replay = inCallerTransaction(() -> voucherApi.createReturnIn(request));
        assertEquals(created.voucherId(), replay.voucherId());
        assertEquals(created.voucherNo(), replay.voucherNo());
        assertEquals(1, TestDb.queryLong(
            "SELECT count(*) FROM inventory_vouchers WHERE tenant_id = ? AND reference_type = 'SALES_RETURN' "
                + "AND reference_id = ?", tenantId, rmaId));
        assertEquals(2, TestDb.queryLong(
            "SELECT count(*) FROM inventory_voucher_lines WHERE tenant_id = ? AND voucher_id = ?",
            tenantId, created.voucherId()));
        assertQty("3", decimalOf(balance(wh, skuA.id()).get("incoming_qty")));

        // Same key + different payload -> 409 INV_IDEMPOTENCY_CONFLICT.
        CreateReturnInRequest changed = new CreateReturnInRequest("SALES_RETURN", rmaId, "RMA-001",
            wh, key, List.of(
                new ReturnInLine(skuA.id(), new BigDecimal("4"), "EA", null, null, "GOOD")));
        ApiException conflict = assertThrows(ApiException.class, () ->
            inCallerTransaction(() -> voucherApi.createReturnIn(changed)));
        assertEquals(409, conflict.getStatusCode());
        assertEquals("INV_IDEMPOTENCY_CONFLICT", conflict.getCode());

        // Same key with a different RMA reference -> 409 INV_IDEMPOTENCY_CONFLICT.
        UUID otherRma = UUID.randomUUID();
        CreateReturnInRequest keyMismatch = new CreateReturnInRequest("SALES_RETURN", otherRma,
            "RMA-002", wh, key, List.of(
                new ReturnInLine(skuA.id(), BigDecimal.ONE, "EA", null, null, "GOOD")));
        ApiException keyConflict = assertThrows(ApiException.class, () ->
            inCallerTransaction(() -> voucherApi.createReturnIn(keyMismatch)));
        assertEquals(409, keyConflict.getStatusCode());
        assertEquals("INV_IDEMPOTENCY_CONFLICT", keyConflict.getCode());

        // Validation errors.
        ApiException missingWh = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            voucherApi.createReturnIn(new CreateReturnInRequest("SALES_RETURN",
                UUID.randomUUID(), "RMA-X", null, null,
                List.of(new ReturnInLine(skuA.id(), BigDecimal.ONE, "EA", null, null, "GOOD"))))));
        assertEquals(400, missingWh.getStatusCode());
        assertEquals("INV_VALIDATION_REQUIRED", missingWh.getCode());

        UUID unknownWh = UUID.randomUUID();
        ApiException whNotFound = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            voucherApi.createReturnIn(new CreateReturnInRequest("SALES_RETURN",
                UUID.randomUUID(), "RMA-X", unknownWh, null,
                List.of(new ReturnInLine(skuA.id(), BigDecimal.ONE, "EA", null, null, "GOOD"))))));
        assertEquals(404, whNotFound.getStatusCode());
        assertEquals("INV_WAREHOUSE_NOT_FOUND", whNotFound.getCode());

        ApiException skuNotFound = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            voucherApi.createReturnIn(new CreateReturnInRequest("SALES_RETURN",
                UUID.randomUUID(), "RMA-X", wh, null,
                List.of(new ReturnInLine(UUID.randomUUID(), BigDecimal.ONE, "EA", null, null, "GOOD"))))));
        assertEquals(404, skuNotFound.getStatusCode());
        assertEquals("INV_SKU_NOT_FOUND", skuNotFound.getCode());

        ApiException badCondition = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            voucherApi.createReturnIn(new CreateReturnInRequest("SALES_RETURN",
                UUID.randomUUID(), "RMA-X", wh, null,
                List.of(new ReturnInLine(skuA.id(), BigDecimal.ONE, "EA", null, null, "BROKEN"))))));
        assertEquals(400, badCondition.getStatusCode());
        assertEquals("INV_VALIDATION_REQUIRED", badCondition.getCode());

        // Serial SKU: resolve serial numbers, reject duplicates/unknown serials.
        SkuRef serialSku = createSku("RET-SERIAL", null, "Return Serial", "SERIAL", null);
        UUID serial1 = TestDb.seedSerial(tenantId, serialSku.id(), null, "SN-001", "ISSUED", wh, null);
        UUID serial2 = TestDb.seedSerial(tenantId, serialSku.id(), null, "SN-002", "ISSUED", wh, null);
        UUID serialRma = UUID.randomUUID();
        ReturnInResult serialVoucher = inCallerTransaction(() -> voucherApi.createReturnIn(
            new CreateReturnInRequest("SALES_RETURN", serialRma, "RMA-SN", wh, null,
                List.of(new ReturnInLine(serialSku.id(), BigDecimal.ONE, "EA", null,
                    List.of("SN-001", "SN-002"), "GOOD")))));
        Response serialLines = api(ALL).get(
            "/api/v1/inventory/receipts/{id}/lines", serialVoucher.voucherId());
        assertStatus(serialLines, 200);
        List<String> storedSerials = serialLines.jsonPath()
            .getList("data.items[0].serial_ids", String.class);
        assertEquals(2, storedSerials.size());
        assertTrue(storedSerials.contains(serial1.toString()));
        assertTrue(storedSerials.contains(serial2.toString()));

        UUID dupRma = UUID.randomUUID();
        ApiException duplicateSerial = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            voucherApi.createReturnIn(new CreateReturnInRequest("SALES_RETURN", dupRma, "RMA-DUP",
                wh, null, List.of(new ReturnInLine(serialSku.id(), BigDecimal.ONE, "EA", null,
                    List.of("SN-001", "SN-001"), "GOOD"))))));
        assertEquals(422, duplicateSerial.getStatusCode());
        assertEquals("INV_SERIAL_DUPLICATE", duplicateSerial.getCode());

        UUID unknownSerialRma = UUID.randomUUID();
        ApiException unknownSerial = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            voucherApi.createReturnIn(new CreateReturnInRequest("SALES_RETURN", unknownSerialRma,
                "RMA-UNK", wh, null, List.of(new ReturnInLine(serialSku.id(), BigDecimal.ONE,
                    "EA", null, List.of("SN-UNKNOWN"), "GOOD"))))));
        assertEquals(422, unknownSerial.getStatusCode());
        assertEquals("INV_SERIAL_DUPLICATE", unknownSerial.getCode());

        // Warehouse requiring QC rejects GOOD but accepts QUARANTINE.
        UUID qcWh = createWarehouse("W-RET-QC", "NONE", "PHYSICAL", null, true);
        UUID qcRma = UUID.randomUUID();
        ApiException qcRequired = assertThrows(ApiException.class, () -> inCallerTransaction(() ->
            voucherApi.createReturnIn(new CreateReturnInRequest("SALES_RETURN", qcRma, "RMA-QC",
                qcWh, null, List.of(new ReturnInLine(skuA.id(), BigDecimal.ONE, "EA", null,
                    null, "GOOD"))))));
        assertEquals(422, qcRequired.getStatusCode());
        assertEquals("INV_QC_REQUIRED", qcRequired.getCode());
        ReturnInResult quarantine = inCallerTransaction(() -> voucherApi.createReturnIn(
            new CreateReturnInRequest("SALES_RETURN", qcRma, "RMA-QC", qcWh, null,
                List.of(new ReturnInLine(skuA.id(), BigDecimal.ONE, "EA", null, null,
                    "QUARANTINE")))));
        assertEquals("DRAFT", quarantine.status());

        TestModuleStatusPort.disable("inventory");
        try {
            ApiException disabled = assertThrows(ApiException.class, () ->
                inCallerTransaction(() -> voucherApi.createReturnIn(request)));
            assertEquals(403, disabled.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", disabled.getCode());
            assertEquals("inventory", disabled.getParams().get("module"));
        } finally {
            TestModuleStatusPort.enable("inventory");
        }
    }

    // ------------------------------------------------------------------
    // 5. Event payload additive + legacy keys
    // ------------------------------------------------------------------

    @Test
    void voucherEventsCarryAdditivePayloadAndKeepLegacyKeys() {
        UUID wh = createWarehouse("W-EVT-1");
        SkuRef skuA = createSku("EVT-SKU-A", null, "Event A", "NONE", null);
        SkuRef skuB = createSku("EVT-SKU-B", null, "Event B", "NONE", null);
        UUID soId = UUID.randomUUID();

        // Legacy payload helper stays exactly 3 keys.
        Map<String, Object> legacy = InventoryOutboxPublisher.payload(tenantId, wh, skuA.id());
        assertEquals(3, legacy.size());
        assertEquals(tenantId.toString(), legacy.get("tenant_id"));
        assertEquals(wh.toString(), legacy.get("warehouse_id"));
        assertEquals(skuA.id().toString(), legacy.get("sku_id"));

        // Post a 2-line PURCHASE_IN receipt with reference fields.
        Response created = api(ALL).body(map(
            "voucher_type", "PURCHASE_IN",
            "warehouse_id", wh,
            "reference_type", "SALES_ORDER",
            "reference_code", "SO-EVT-1",
            "reference_id", soId,
            "form_version", "v1",
            "lines", List.of(
                map("sku_id", skuA.id(), "expected_qty", 4, "unit_cost", 10),
                map("sku_id", skuB.id(), "expected_qty", 2, "unit_cost", 10))))
            .post("/api/v1/inventory/receipts");
        UUID receiptId = UUID.fromString(idOf(created, 201));
        assertStatus(submitReceipt(receiptId), 200);
        Response lines = api(ALL).get("/api/v1/inventory/receipts/{id}/lines", receiptId);
        assertStatus(lines, 200);
        List<String> lineIds = lines.jsonPath().getList("data.items.id", String.class);
        assertEquals(2, lineIds.size());
        Response received = receiveReceipt(receiptId, List.of(
            map("line_id", UUID.fromString(lineIds.get(0)), "actual_qty", 4),
            map("line_id", UUID.fromString(lineIds.get(1)), "actual_qty", 2)), null);
        assertStatus(received, 200);

        TestModuleEventPublisher.Event posted = TestModuleEventPublisher.events(
                tenantId, InventoryOutboxPublisher.VOUCHER_POSTED).stream()
            .filter(e -> receiptId.toString().equals(e.aggregateId()))
            .findFirst().orElseThrow();
        Map<String, Object> payload = posted.payload();
        assertEquals(tenantId.toString(), payload.get("tenant_id"));
        assertEquals(wh.toString(), payload.get("warehouse_id"));
        assertEquals(skuA.id().toString(), payload.get("sku_id"));
        assertEquals(receiptId.toString(), payload.get("voucher_id"));
        assertNotNull(payload.get("voucher_no"));
        assertEquals("PURCHASE_IN", payload.get("voucher_type"));
        assertEquals("POSTED", payload.get("voucher_status"));
        assertEquals("SALES_ORDER", payload.get("reference_type"));
        assertEquals(soId.toString(), payload.get("reference_id"));
        assertEquals("SO-EVT-1", payload.get("reference_code"));
        assertNotNull(payload.get("posted_at"));
        Instant.parse(String.valueOf(payload.get("posted_at")));
        List<Map<String, Object>> payloadLines = mapList(payload.get("lines"));
        assertEquals(2, payloadLines.size());
        for (Map<String, Object> line : payloadLines) {
            assertTrue(line.containsKey("sku_id"));
            assertTrue(line.containsKey("uom_id"));
            assertTrue(line.containsKey("base_qty"));
            assertTrue(line.containsKey("lot_id"));
            assertTrue(line.containsKey("serial_ids"));
            assertTrue(line.containsKey("source_line_no"));
            assertNull(line.get("source_line_no"));
            assertNotNull(line.get("uom_id"));
        }
        assertQty("4", new BigDecimal(String.valueOf(payloadLines.get(0).get("base_qty"))));
        assertQty("2", new BigDecimal(String.valueOf(payloadLines.get(1).get("base_qty"))));

        // Reverse the receipt: reversed payload is additive and keeps legacy keys.
        Response reversed = asActor(otherActorId, ALL)
            .body(map("reason", "event payload test"))
            .post("/api/v1/inventory/vouchers/{id}/reverse", receiptId);
        assertStatus(reversed, 200);
        UUID reversalId = UUID.fromString(reversed.jsonPath().getString("data.id"));
        String reversalNo = reversed.jsonPath().getString("data.voucher_no");
        TestModuleEventPublisher.Event reversedEvent = TestModuleEventPublisher.events(
                tenantId, InventoryOutboxPublisher.VOUCHER_REVERSED).stream()
            .filter(e -> reversalId.toString().equals(e.aggregateId()))
            .findFirst().orElseThrow();
        Map<String, Object> reversedPayload = reversedEvent.payload();
        assertEquals(tenantId.toString(), reversedPayload.get("tenant_id"));
        assertEquals(wh.toString(), reversedPayload.get("warehouse_id"));
        assertNotNull(reversedPayload.get("sku_id"));
        assertEquals(reversalId.toString(), reversedPayload.get("voucher_id"));
        assertEquals(reversalNo, reversedPayload.get("voucher_no"));
        assertEquals("REVERSAL", reversedPayload.get("voucher_type"));
        assertEquals("SALES_ORDER", reversedPayload.get("reference_type"));
        assertEquals(soId.toString(), reversedPayload.get("reference_id"));
        assertEquals(receiptId.toString(), reversedPayload.get("reversal_of_id"));
        assertNotNull(reversedPayload.get("reversed_at"));
        Instant.parse(String.valueOf(reversedPayload.get("reversed_at")));

        // RETURN_IN: DRAFT creation emits no posted event; posting later emits additive payload.
        UUID rmaId = UUID.randomUUID();
        ReturnInResult returnIn = inCallerTransaction(() -> voucherApi.createReturnIn(
            new CreateReturnInRequest("SALES_RETURN", rmaId, "RMA-EVT-1", wh, null,
                List.of(new ReturnInLine(skuA.id(), new BigDecimal("3"), "EA", null, null, "GOOD"),
                    new ReturnInLine(skuB.id(), new BigDecimal("1"), "EA", null, null, "GOOD")))));
        assertEquals(0, TestModuleEventPublisher.events(
                tenantId, InventoryOutboxPublisher.VOUCHER_POSTED).stream()
            .filter(e -> returnIn.voucherId().toString().equals(e.aggregateId())).count());
        assertStatus(submitReceipt(returnIn.voucherId()), 200);
        Response returnLines = api(ALL).get(
            "/api/v1/inventory/receipts/{id}/lines", returnIn.voucherId());
        assertStatus(returnLines, 200);
        List<String> returnLineIds = returnLines.jsonPath().getList("data.items.id", String.class);
        Response returnReceived = receiveReceipt(returnIn.voucherId(), List.of(
            map("line_id", UUID.fromString(returnLineIds.get(0)), "actual_qty", 3),
            map("line_id", UUID.fromString(returnLineIds.get(1)), "actual_qty", 1)), null);
        assertStatus(returnReceived, 200);
        TestModuleEventPublisher.Event returnPosted = TestModuleEventPublisher.events(
                tenantId, InventoryOutboxPublisher.VOUCHER_POSTED).stream()
            .filter(e -> returnIn.voucherId().toString().equals(e.aggregateId()))
            .findFirst().orElseThrow();
        Map<String, Object> returnPayload = returnPosted.payload();
        assertEquals("RETURN_IN", returnPayload.get("voucher_type"));
        assertEquals("POSTED", returnPayload.get("voucher_status"));
        assertEquals("SALES_RETURN", returnPayload.get("reference_type"));
        assertEquals(rmaId.toString(), returnPayload.get("reference_id"));
        assertEquals("RMA-EVT-1", returnPayload.get("reference_code"));
        assertEquals(returnIn.voucherId().toString(), returnPayload.get("voucher_id"));
        assertEquals(2, mapList(returnPayload.get("lines")).size());
    }
}
