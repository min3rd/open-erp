package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.service.CrmInventoryEventHandler;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv825;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 15 / TASK-825 (BUG-832) — {@code CrmSlaService.evaluateReceivables}
 * must be concurrency-safe under simultaneous {@code aging/summary} +
 * {@code aging/customers} requests on real PostgreSQL 16 + Redis 7
 * (ADR-S14-002 1.4 §13.9). The account row is locked FOR UPDATE in UUID order
 * before checking/inserting {@code crm_processed_events} and publishing the
 * {@code crm.receivable.overdue} outbox event.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv825.class, restrictToAnnotatedClass = true)
class CrmReceivablesAgingConcurrencyIntegrationTest extends CrmFlowTestBase {

    private static final String AGING_SUMMARY = "/api/v1/crm/receivables/aging/summary";
    private static final String AGING_CUSTOMERS = "/api/v1/crm/receivables/aging/customers";

    @Inject CrmInventoryEventHandler inventoryHandler;

    private String createOverdueAccount(StockFixture stock, String label) {
        String accountId = createAccount("Công ty Quá Hạn " + label,
            map("credit_limit", 100000000));
        Map<String, Object> order = createOrder(accountId,
            List.of(line(stock.skuId(), 1, 100000, 0, 0)),
            map("expected_delivery_date", LocalDate.now().minusDays(5).toString()));
        String orderId = String.valueOf(order.get("id"));
        String orderNo = String.valueOf(order.get("order_no"));
        assertSingle(confirmOrder(orderId, "aging-confirm-" + UUID.randomUUID()),
            "CRM_SALES_ORDER_CONFIRMED");
        UUID voucherId = UUID.randomUUID();
        inventoryHandler.handle(domainEvent(UUID.randomUUID(), tenantId,
            "inventory.voucher.posted", "inventory", "voucher", voucherId.toString(),
            deliveryPostedPayload(UUID.fromString(orderId), orderNo, voucherId,
                "DN-AGING-" + label, List.of(deliveryLine(stock.skuId(), "1")))));
        return accountId;
    }

    private void assertCounts(List<String> accountIds) {
        long processed = CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_processed_events WHERE tenant_id = ? "
                + "AND event_type = 'crm.receivable.overdue'", tenantId);
        assertEquals(accountIds.size(), (int) processed,
            "exactly one crm_processed_events row per overdue account");
        long duplicates = CrmTestDb.queryLong(
            "SELECT count(*) FROM (SELECT event_id FROM crm_processed_events WHERE tenant_id = ? "
                + "AND event_type = 'crm.receivable.overdue' GROUP BY event_id "
                + "HAVING count(*) > 1) d", tenantId);
        assertEquals(0L, duplicates, "no duplicate processed event ids");
        List<CrmTestModuleEventPublisher.Event> events = CrmTestModuleEventPublisher.events(
            tenantId, "crm.receivable.overdue");
        assertEquals(accountIds.size(), events.size(),
            "exactly one crm.receivable.overdue outbox event per account");
        Set<String> eventAccounts = events.stream()
            .map(e -> String.valueOf(e.payload().get("account_id")))
            .collect(Collectors.toCollection(HashSet::new));
        assertEquals(new HashSet<>(accountIds), eventAccounts);
    }

    @Test
    @DisplayName("Parallel aging/summary + aging/customers rounds return 200 with one processed/outbox event per overdue account")
    void concurrentAgingRequestsAreIdempotentAcrossRounds() throws Exception {
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        StockFixture stock = seedStock("AGING-CONC-SKU", "PCS", "100");
        List<String> accountIds = new ArrayList<>();
        accountIds.add(createOverdueAccount(stock, "R0-A"));
        accountIds.add(createOverdueAccount(stock, "R0-B"));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 4; round++) {
                if (round > 0) {
                    accountIds.add(createOverdueAccount(stock, "R" + round + "-A"));
                    accountIds.add(createOverdueAccount(stock, "R" + round + "-B"));
                }
                CountDownLatch start = new CountDownLatch(1);
                Future<Response> summaryFuture = pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return allPerms().get(AGING_SUMMARY);
                });
                Future<Response> customersFuture = pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return allPerms().queryParam("page", 0).queryParam("size", 100)
                        .get(AGING_CUSTOMERS);
                });
                start.countDown();
                Response summary = summaryFuture.get(60, TimeUnit.SECONDS);
                Response customers = customersFuture.get(60, TimeUnit.SECONDS);

                assertEquals(200, summary.statusCode(), summary.asString());
                assertEquals(200, customers.statusCode(), customers.asString());
                assertEquals(Boolean.TRUE, summary.jsonPath().getBoolean("success"));
                assertEquals(Boolean.TRUE, customers.jsonPath().getBoolean("success"));
                assertEquals("CRM_RECEIVABLE_AGING_SUMMARY_SUCCESS",
                    summary.jsonPath().getString("code"));
                assertEquals("CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS",
                    customers.jsonPath().getString("code"));
                assertTrue(customers.jsonPath().getMap("data").containsKey("items"));
                assertCounts(accountIds);
            }
        } finally {
            pool.shutdownNow();
        }

        // Sequential reloads must stay 200 and never emit additional processed events/outbox rows.
        Response reloadSummary = allPerms().get(AGING_SUMMARY);
        assertStatus(reloadSummary, 200);
        Response reloadCustomers = allPerms().queryParam("page", 0).queryParam("size", 100)
            .get(AGING_CUSTOMERS);
        assertStatus(reloadCustomers, 200);
        assertCounts(accountIds);

        // Aging data itself is not altered by the concurrency guard: 8 overdue accounts
        // with 100,000 each remain outstanding/overdue.
        assertEquals(0, decimal(reloadSummary.jsonPath().getString("data.total_outstanding"))
            .compareTo(new java.math.BigDecimal("800000.00")));
        assertEquals(0, decimal(reloadSummary.jsonPath().getString("data.total_overdue"))
            .compareTo(new java.math.BigDecimal("800000.00")));
    }
}
