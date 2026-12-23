package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-809 — credit lock concurrency on real PostgreSQL 16 + Redis: five
 * simultaneous confirmations against one credit snapshot must never exceed the
 * credit limit (SELECT ... FOR UPDATE on {@code crm_credit_snapshots}).
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmCreditConcurrencyIntegrationTest extends CrmFlowTestBase {

    @Test
    @DisplayName("5 concurrent confirms with 1 remaining slot: exactly 1 confirmed, 0 over limit")
    void concurrentConfirmsNeverExceedCreditLimit() throws Exception {
        updateSettings(map("credit_override_enabled", false, "preorder_backorder_enabled", false));
        StockFixture stock = seedStock("CC-SKU-1", "PCS", "100");
        String accountId = createAccount("Công ty Đồng Thời", map("credit_limit", 1000000));
        List<String> orderIds = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            String orderId = String.valueOf(createOrder(accountId,
                List.of(line(stock.skuId(), 6, 100000, 0, 0)), null).get("id"));
            orderIds.add(orderId);
        }

        ExecutorService pool = Executors.newFixedThreadPool(5);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Response>> futures = new ArrayList<>();
        for (String orderId : orderIds) {
            futures.add(pool.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return confirmOrder(orderId, "cc-" + orderId);
            }));
        }
        start.countDown();
        int confirmed = 0;
        int creditRejected = 0;
        for (Future<Response> future : futures) {
            Response response = future.get(60, TimeUnit.SECONDS);
            if (response.statusCode() == 200) {
                confirmed++;
                assertEquals("CONFIRMED", response.jsonPath().getString("data.status"));
            } else if (response.statusCode() == 422) {
                creditRejected++;
                assertEquals("CRM_CREDIT_LIMIT_EXCEEDED", response.jsonPath().getString("code"));
            } else {
                throw new AssertionError("Unexpected status " + response.statusCode() + ": "
                    + response.asString());
            }
        }
        pool.shutdownNow();

        assertEquals(1, confirmed, "exactly one order fits the remaining credit");
        assertEquals(4, creditRejected, "the other four must be rejected, never over limit");
        String pending = CrmTestDb.queryString(
            "SELECT pending_exposure::text FROM crm_credit_snapshots WHERE tenant_id = ? "
                + "AND account_id = ?", tenantId, UUID.fromString(accountId));
        String remaining = CrmTestDb.queryString(
            "SELECT remaining_credit::text FROM crm_credit_snapshots WHERE tenant_id = ? "
                + "AND account_id = ?", tenantId, UUID.fromString(accountId));
        assertEquals(0, new BigDecimal(pending).compareTo(new BigDecimal("600000.00")));
        assertEquals(0, new BigDecimal(remaining).compareTo(new BigDecimal("400000.00")));
        long confirmedOrders = CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_sales_orders WHERE tenant_id = ? AND account_id = ? "
                + "AND status = 'CONFIRMED'", tenantId, UUID.fromString(accountId));
        assertEquals(1L, confirmedOrders);
        long reserved = CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_sales_order_lines WHERE tenant_id = ? AND reserved_qty > 0",
            tenantId);
        assertEquals(1L, reserved);
        assertTrue(CrmTestDb.queryLong("SELECT count(*) FROM crm_processed_events "
            + "WHERE tenant_id = ? AND event_type = 'crm.sales_order.confirmed'", tenantId) >= 1L);
    }
}
