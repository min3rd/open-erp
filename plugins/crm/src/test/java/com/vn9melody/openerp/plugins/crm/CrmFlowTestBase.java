package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.arc.Arc;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Shared fixtures for the TASK-809 transaction-group integration tests
 * (sales order, contract/AR, RMA, ticket/SLA/CSAT, reports, documents, outbox).
 */
public abstract class CrmFlowTestBase extends CrmApiTestBase {

    @Inject TenantContext tenantContext;

    /** Runs work with an activated SDK caller context (for SDK ports outside HTTP). */
    protected void withCaller(UUID userId, String role, Runnable work) {
        boolean activatedHere = !Arc.container().requestContext().isActive();
        if (activatedHere) {
            Arc.container().requestContext().activate();
        }
        try {
            tenantContext.set(tenantId, userId, role == null ? Set.of() : Set.of(role), Set.of(),
                Set.of(), false);
            TenantContextBridge.withTenant(tenantId, () -> {
                work.run();
                return null;
            });
        } finally {
            if (activatedHere) {
                Arc.container().requestContext().terminate();
            }
        }
    }

    protected record StockFixture(UUID skuId, UUID warehouseId, String skuCode) {}

    protected StockFixture seedStock(String skuCode, String uomCode, String qty) {
        UUID skuId = UUID.randomUUID();
        CrmTestDb.seedInventory(tenantId, branchId, skuId, skuCode, uomCode, new BigDecimal(qty));
        String warehouseId = CrmTestDb.queryString(
            "SELECT id::text FROM warehouses WHERE tenant_id = ? AND code = ?", tenantId,
            "WH-" + skuCode);
        assertNotNull(warehouseId, "seeded warehouse must exist");
        return new StockFixture(skuId, UUID.fromString(warehouseId), skuCode);
    }

    protected void addEmployee(UUID employeeId, String code, String fullName) {
        CrmTestDirectoryStub.addEmployee(employeeId, code, fullName, branchId, departmentId, null);
    }

    protected void updateSettings(Map<String, Object> body) {
        Response response = allPerms().body(body).put("/api/v1/crm/settings");
        assertStatus(response, 200);
    }

    protected static Map<String, Object> line(UUID skuId, Number qty, Number unitPrice,
                                              Number discountPct, Number taxRate) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("sku_id", skuId.toString());
        map.put("qty", qty);
        if (unitPrice != null) map.put("unit_price", unitPrice);
        if (discountPct != null) map.put("discount_pct", discountPct);
        if (taxRate != null) map.put("tax_rate", taxRate);
        return map;
    }

    protected String createPriceList(Map<String, Object> body) {
        Response response = allPerms().body(body).post("/api/v1/crm/price-lists");
        return idOf(assertStatus(response, 200));
    }

    protected Map<String, Object> createQuotation(String accountId,
                                                  List<Map<String, Object>> lines) {
        Response response = allPerms().body(map("account_id", accountId, "lines", lines))
            .post("/api/v1/crm/quotations");
        return assertSingle(response, "CRM_QUOTATION_CREATED");
    }

    protected Map<String, Object> createOrder(String accountId, List<Map<String, Object>> lines,
                                              Map<String, Object> extra) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("account_id", accountId);
        body.put("lines", lines);
        if (extra != null) {
            body.putAll(extra);
        }
        Response response = allPerms().body(body).post("/api/v1/crm/sales-orders");
        return assertSingle(response, "CRM_SALES_ORDER_CREATED");
    }

    protected Response confirmOrder(String orderId, String idempotencyKey) {
        return allPerms().body(map("idempotency_key", idempotencyKey))
            .post("/api/v1/crm/sales-orders/" + orderId + "/confirm");
    }

    protected String openWorkflowInstance(String entityType, UUID entityId) {
        String instanceId = CrmTestDb.queryString(
            "SELECT workflow_instance_id::text FROM crm_workflow_links WHERE tenant_id = ? "
                + "AND entity_type = ? AND entity_id = ? AND status = 'OPEN'",
            tenantId, entityType, entityId);
        assertNotNull(instanceId, "open workflow link must exist for " + entityType);
        return instanceId;
    }

    protected String pendingTaskId(String instanceId) {
        String taskId = CrmTestDb.queryString(
            "SELECT id::text FROM plg_workflow_tasks WHERE tenant_id = ? AND instance_id = ? "
                + "AND status = 'PENDING' ORDER BY created_at LIMIT 1", tenantId,
            UUID.fromString(instanceId));
        assertNotNull(taskId, "pending workflow task must exist");
        return taskId;
    }

    protected static ModuleDomainEvent domainEvent(UUID eventId, UUID tenantId, String eventType,
                                                   String sourceModule, String aggregateType,
                                                   String aggregateId, Map<String, Object> payload) {
        return new ModuleDomainEvent(UUID.randomUUID(), tenantId, eventId, eventType, sourceModule,
            aggregateType, aggregateId, payload, 0);
    }

    protected static Map<String, Object> deliveryPostedPayload(UUID orderId, String orderNo,
                                                               UUID voucherId, String voucherNo,
                                                               List<Map<String, Object>> lines) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tenant_id", null);
        payload.put("voucher_id", voucherId.toString());
        payload.put("voucher_no", voucherNo);
        payload.put("voucher_type", "DELIVERY_OUT");
        payload.put("voucher_status", "POSTED");
        payload.put("reference_type", "SALES_ORDER");
        payload.put("reference_id", orderId.toString());
        payload.put("reference_code", orderNo);
        payload.put("posted_at", java.time.Instant.now().toString());
        payload.put("lines", lines);
        return payload;
    }

    protected static Map<String, Object> deliveryLine(UUID skuId, String baseQty) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("sku_id", skuId.toString());
        row.put("uom_id", null);
        row.put("base_qty", baseQty);
        row.put("lot_id", null);
        row.put("serial_ids", List.of());
        row.put("source_line_no", null);
        return row;
    }

    protected static Map<String, Object> returnPostedPayload(UUID rmaId, String rmaNo,
                                                             UUID voucherId, String voucherNo,
                                                             List<Map<String, Object>> lines) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("voucher_id", voucherId.toString());
        payload.put("voucher_no", voucherNo);
        payload.put("voucher_type", "RETURN_IN");
        payload.put("voucher_status", "POSTED");
        payload.put("reference_type", "SALES_RETURN");
        payload.put("reference_id", rmaId.toString());
        payload.put("reference_code", rmaNo);
        payload.put("posted_at", java.time.Instant.now().toString());
        payload.put("lines", lines);
        return payload;
    }
}
