package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugins.crm.support.CrmApiTestBase;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-808 — Pipelines, opportunities, Kanban board, stage guardrails and
 * weighted forecast integration tests on real PostgreSQL 16 + Redis.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv.class, restrictToAnnotatedClass = true)
class CrmOpportunityApiIntegrationTest extends CrmApiTestBase {

    @Test
    @DisplayName("Pipeline/stage CRUD, probability propagation to open opportunities and stage-in-use guard")
    void pipelineAndStageManagement() {
        PipelineFixture pipeline = createDefaultPipeline("SALES");
        Map<String, Object> list = assertStatus(allPerms().get("/api/v1/crm/pipelines"), 200)
            .jsonPath().getMap("data");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> pipelines = (List<Map<String, Object>>) list.get("items");
        assertEquals(1, pipelines.size());
        assertEquals(pipeline.pipelineId(), pipelines.get(0).get("id"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> stages = (List<Map<String, Object>>) pipelines.get(0)
            .get("stages");
        assertEquals(4, stages.size());

        // duplicate code rejected
        assertError(allPerms().body(map("code", "SALES", "name", "Trùng"))
            .post("/api/v1/crm/pipelines"), 400, "CRM_VALIDATION_FAILED");
        // invalid stage probability
        assertError(allPerms().body(map("code", "BAD", "name", "Bad", "stages", List.of(
            map("code", "S1", "name", "S1", "win_probability", 150))))
            .post("/api/v1/crm/pipelines"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("name", "No code")).post("/api/v1/crm/pipelines"),
            400, "CRM_VALIDATION_FAILED");

        // update pipeline
        Map<String, Object> updatedPipeline = assertSingle(allPerms().body(map(
            "name", "Pipeline Bán Hàng", "sort_order", 5))
            .put("/api/v1/crm/pipelines/" + pipeline.pipelineId()), "CRM_PIPELINE_UPDATED");
        assertEquals("Pipeline Bán Hàng", updatedPipeline.get("name"));

        // create new stage
        Map<String, Object> newStage = assertSingle(allPerms().body(map(
            "code", "CARE", "name", "Chăm sóc", "sort_order", 5, "win_probability", 30,
            "stage_type", "OPEN")).post("/api/v1/crm/pipelines/" + pipeline.pipelineId() + "/stages"),
            "CRM_STAGE_CREATED");
        String careStageId = String.valueOf(newStage.get("id"));
        assertError(allPerms().body(map("code", "X", "name", "X", "stage_type", "BAD"))
            .post("/api/v1/crm/pipelines/" + pipeline.pipelineId() + "/stages"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("name", "X", "win_probability", 101))
            .put("/api/v1/crm/pipelines/" + pipeline.pipelineId() + "/stages/" + careStageId),
            400, "CRM_VALIDATION_FAILED");

        // open opportunity in NEGOTIATION (50%) -> update stage probability to 60 propagates + audits
        String accountId = createAccount("Công ty Pipeline", null);
        Map<String, Object> opp = assertSingle(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.secondStageId(), "name", "Cơ hội Pipeline",
            "expected_amount", 1000, "expected_close_date",
            LocalDate.now().plusDays(10).toString()))
            .post("/api/v1/crm/opportunities"), "CRM_OPPORTUNITY_CREATED");
        String oppId = String.valueOf(opp.get("id"));
        assertEquals(0, decimal(opp.get("weighted_amount")).compareTo(new BigDecimal("500.00")));

        Map<String, Object> stageUpdated = assertSingle(allPerms().body(map("win_probability", 60))
            .put("/api/v1/crm/pipelines/" + pipeline.pipelineId() + "/stages/"
                + pipeline.secondStageId()), "CRM_STAGE_UPDATED");
        assertEquals(0, decimal(stageUpdated.get("win_probability")).compareTo(new BigDecimal("60")));
        Map<String, Object> oppAfter = assertSingle(allPerms().get("/api/v1/crm/opportunities/" + oppId),
            "CRM_OPPORTUNITY_GET_SUCCESS");
        assertEquals(0, decimal(oppAfter.get("probability")).compareTo(new BigDecimal("60")));
        assertEquals(0, decimal(oppAfter.get("weighted_amount")).compareTo(new BigDecimal("600.00")));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'OPPORTUNITY' "
                + "AND entity_id = ? AND field_name = 'weighted_amount' "
                + "AND reason = 'STAGE_PROBABILITY_UPDATE'", tenantId, UUID.fromString(oppId)));

        // delete stage in use -> 409; unused stage -> 200
        Response inUse = allPerms().delete("/api/v1/crm/pipelines/" + pipeline.pipelineId()
            + "/stages/" + pipeline.secondStageId());
        assertError(inUse, 409, "CRM_STAGE_IN_USE");
        assertStatus(allPerms().delete("/api/v1/crm/pipelines/" + pipeline.pipelineId()
            + "/stages/" + careStageId), 200);
        assertStatus(allPerms().delete("/api/v1/crm/pipelines/" + pipeline.pipelineId()
            + "/stages/" + careStageId), 200);
        assertError(allPerms().delete("/api/v1/crm/pipelines/" + pipeline.pipelineId()
            + "/stages/" + UUID.randomUUID()), 404, "CRM_STAGE_NOT_FOUND");
    }

    @Test
    @DisplayName("Direct path Q1, guardrails 422, board, forecast, stage moves, close and subresources")
    void opportunityDirectPathGuardrailsBoardForecastAndMoves() {
        PipelineFixture pipeline = createDefaultPipeline("SALES");
        String accountId = createAccount("Công ty Cơ Hội", null);

        // guardrails on OPEN stage
        assertStatus(allPerms().body(map("guardrails", map(
            "required_fields", List.of("expected_amount", "expected_close_date"))))
            .put("/api/v1/crm/pipelines/" + pipeline.pipelineId() + "/stages/"
                + pipeline.openStageId()), 200);
        Response violation = allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội thiếu dữ liệu",
            "expected_amount", 0)).post("/api/v1/crm/opportunities");
        assertError(violation, 422, "CRM_STAGE_GUARDRAIL_VIOLATION");
        assertEquals("CRM_GUARDRAIL_REQUIRED", violation.jsonPath().getString("errors[0].code"));
        assertEquals(0L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_opportunities WHERE tenant_id = ?", tenantId));
        // clear OPEN guardrails for the remaining scenarios
        assertStatus(allPerms().body(map("guardrails", map())).put("/api/v1/crm/pipelines/"
            + pipeline.pipelineId() + "/stages/" + pipeline.openStageId()), 200);

        // direct path Q1 (existing account, no source lead)
        Map<String, Object> opp = assertSingle(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội Direct",
            "expected_amount", 1000,
            "expected_close_date", LocalDate.now().plusDays(20).toString()))
            .post("/api/v1/crm/opportunities"), "CRM_OPPORTUNITY_CREATED");
        String oppId = String.valueOf(opp.get("id"));
        assertEquals(0, decimal(opp.get("weighted_amount")).compareTo(new BigDecimal("200.00")));
        assertEquals("OPEN", opp.get("status"));
        Map<String, Object> accountActivities = assertPaged(allPerms()
            .get("/api/v1/crm/accounts/" + accountId + "/activities"),
            "CRM_ACCOUNT_ACTIVITY_LIST_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> activityItems = (List<Map<String, Object>>) accountActivities
            .get("items");
        assertTrue(activityItems.stream().anyMatch(a -> "DIRECT_SALES".equals(a.get("activity_type"))));
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'ACCOUNT' "
                + "AND entity_id = ? AND field_name = 'direct_sales' AND reason = 'DIRECT_SALES_Q1'",
            tenantId, UUID.fromString(accountId)));

        // Kanban board
        Map<String, Object> board = assertSingle(allPerms()
            .queryParam("pipeline_id", pipeline.pipelineId())
            .get("/api/v1/crm/opportunities/board"), "CRM_OPPORTUNITY_BOARD_SUCCESS");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> columns = (List<Map<String, Object>>) board.get("stages");
        assertEquals(4, columns.size());
        Map<String, Object> openColumn = columns.stream()
            .filter(c -> pipeline.openStageId().equals(c.get("stage_id"))).findFirst().orElseThrow();
        assertEquals(1, ((Number) openColumn.get("total_items")).intValue());
        assertEquals(Boolean.FALSE, openColumn.get("has_more"));
        assertEquals(0, decimal(openColumn.get("total_expected_amount"))
            .compareTo(new BigDecimal("1000.00")));
        assertEquals(0, decimal(openColumn.get("total_weighted_amount"))
            .compareTo(new BigDecimal("200.00")));
        assertEquals(1, ((List<?>) openColumn.get("items")).size());
        assertError(allPerms().get("/api/v1/crm/opportunities/board"), 400, "CRM_VALIDATION_FAILED");
        assertError(allPerms().queryParam("pipeline_id", UUID.randomUUID().toString())
            .get("/api/v1/crm/opportunities/board"), 404, "CRM_PIPELINE_NOT_FOUND");
        assertError(allPerms().queryParam("pipeline_id", pipeline.pipelineId())
            .queryParam("size", 30).get("/api/v1/crm/opportunities/board"), 400,
            "CRM_INVALID_PAGE_SIZE");

        // list contract
        Map<String, Object> list = assertPaged(allPerms()
            .queryParam("status", "OPEN").queryParam("pipeline_id", pipeline.pipelineId())
            .queryParam("sort", "weighted_amount").queryParam("direction", "desc")
            .get("/api/v1/crm/opportunities"), "CRM_OPPORTUNITY_LIST_SUCCESS");
        assertEquals(1, ((Number) list.get("total_items")).intValue());
        assertError(allPerms().queryParam("status", "BAD").get("/api/v1/crm/opportunities"), 400,
            "CRM_INVALID_ENUM");
        assertError(allPerms().queryParam("sort", "name").get("/api/v1/crm/opportunities"), 400,
            "CRM_UNSUPPORTED_SORT");

        // update: stage_id rejected; weighted recomputed
        assertError(allPerms().body(map("stage_id", pipeline.secondStageId()))
            .put("/api/v1/crm/opportunities/" + oppId), 400, "CRM_VALIDATION_FAILED");
        Map<String, Object> updated = assertSingle(allPerms().body(map("expected_amount", 2000))
            .put("/api/v1/crm/opportunities/" + oppId), "CRM_OPPORTUNITY_UPDATED");
        assertEquals(0, decimal(updated.get("weighted_amount")).compareTo(new BigDecimal("400.00")));
        assertError(allPerms().body(map("probability", 150))
            .put("/api/v1/crm/opportunities/" + oppId), 400, "CRM_VALIDATION_FAILED");

        // move stage OPEN -> NEGOTIATION (50%)
        Map<String, Object> moved = assertSingle(allPerms().body(map(
            "stage_id", pipeline.secondStageId(), "idempotency_key", "move-" + UUID.randomUUID()))
            .post("/api/v1/crm/opportunities/" + oppId + "/stage"), "CRM_OPPORTUNITY_STAGE_MOVED");
        assertEquals(pipeline.secondStageId(), moved.get("stage_id"));
        assertEquals("OPEN", moved.get("status"));
        assertEquals(0, decimal(moved.get("probability")).compareTo(new BigDecimal("50")));
        assertEquals(0, decimal(moved.get("weighted_amount")).compareTo(new BigDecimal("1000.00")));
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId,
            "crm.opportunity.stage_changed").size());
        assertEquals(1L, CrmTestDb.queryLong(
            "SELECT count(*) FROM crm_field_diffs WHERE tenant_id = ? AND entity_type = 'OPPORTUNITY' "
                + "AND entity_id = ? AND field_name = 'stage_id' AND reason = 'STAGE_MOVE'",
            tenantId, UUID.fromString(oppId)));

        // same-stage move is idempotent and emits no extra event
        assertStatus(allPerms().body(map("stage_id", pipeline.secondStageId()))
            .post("/api/v1/crm/opportunities/" + oppId + "/stage"), 200);
        assertEquals(1, CrmTestModuleEventPublisher.events(tenantId,
            "crm.opportunity.stage_changed").size());

        // target-stage guardrail (moving into NEGOTIATION requires contact_id)
        assertStatus(allPerms().body(map("guardrails", map("required_fields", List.of("contact_id"))))
            .put("/api/v1/crm/pipelines/" + pipeline.pipelineId() + "/stages/"
                + pipeline.secondStageId()), 200);
        Map<String, Object> opp2 = assertSingle(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội 2",
            "expected_amount", 1000, "expected_close_date", LocalDate.now().plusDays(5).toString()))
            .post("/api/v1/crm/opportunities"), "CRM_OPPORTUNITY_CREATED");
        String opp2Id = String.valueOf(opp2.get("id"));
        Response guardrail = allPerms().body(map("stage_id", pipeline.secondStageId()))
            .post("/api/v1/crm/opportunities/" + opp2Id + "/stage");
        assertError(guardrail, 422, "CRM_STAGE_GUARDRAIL_VIOLATION");
        assertEquals("contact_id", guardrail.jsonPath().getString("errors[0].field"));
        assertStatus(allPerms().body(map("guardrails", map())).put("/api/v1/crm/pipelines/"
            + pipeline.pipelineId() + "/stages/" + pipeline.secondStageId()), 200);
        assertStatus(allPerms().body(map("guardrails", map())).put("/api/v1/crm/pipelines/"
            + pipeline.pipelineId() + "/stages/" + pipeline.openStageId()), 200);

        // move to LOST requires lost_reason_code
        Response lostNoReason = allPerms().body(map("stage_id", pipeline.lostStageId()))
            .post("/api/v1/crm/opportunities/" + oppId + "/stage");
        assertError(lostNoReason, 422, "CRM_LOST_REASON_REQUIRED");
        Map<String, Object> lost = assertSingle(allPerms().body(map(
            "stage_id", pipeline.lostStageId(), "lost_reason_code", "PRICE"))
            .post("/api/v1/crm/opportunities/" + oppId + "/stage"),
            "CRM_OPPORTUNITY_STAGE_MOVED");
        assertEquals("LOST", lost.get("status"));
        assertEquals("PRICE", lost.get("lost_reason_code"));
        assertEquals(0, decimal(lost.get("weighted_amount")).compareTo(BigDecimal.ZERO));
        assertEquals(2, CrmTestModuleEventPublisher.events(tenantId,
            "crm.opportunity.stage_changed").size());

        // close WON
        Map<String, Object> opp3 = assertSingle(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội 3",
            "expected_amount", 500, "expected_close_date", LocalDate.now().plusDays(3).toString()))
            .post("/api/v1/crm/opportunities"), "CRM_OPPORTUNITY_CREATED");
        String opp3Id = String.valueOf(opp3.get("id"));
        Map<String, Object> won = assertSingle(allPerms().body(map("outcome", "WON"))
            .post("/api/v1/crm/opportunities/" + opp3Id + "/close"), "CRM_OPPORTUNITY_CLOSED");
        assertEquals("WON", won.get("status"));
        assertEquals(0, decimal(won.get("probability")).compareTo(new BigDecimal("100")));
        assertEquals(0, decimal(won.get("weighted_amount")).compareTo(new BigDecimal("500.00")));
        assertError(allPerms().body(map("outcome", "WON"))
            .post("/api/v1/crm/opportunities/" + opp3Id + "/close"), 409,
            "CRM_OPPORTUNITY_INVALID_STATE");
        assertError(allPerms().body(map("outcome", "BAD"))
            .post("/api/v1/crm/opportunities/" + opp2Id + "/close"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("outcome", "LOST"))
            .post("/api/v1/crm/opportunities/" + opp2Id + "/close"), 422,
            "CRM_LOST_REASON_REQUIRED");
        Map<String, Object> closedLost = assertSingle(allPerms().body(map(
            "outcome", "LOST", "lost_reason_code", "COMPETITOR"))
            .post("/api/v1/crm/opportunities/" + opp2Id + "/close"), "CRM_OPPORTUNITY_CLOSED");
        assertEquals("LOST", closedLost.get("status"));
        assertEquals("COMPETITOR", closedLost.get("lost_reason_code"));

        // archive
        assertStatus(allPerms().delete("/api/v1/crm/opportunities/" + opp3Id), 200);
        assertStatus(allPerms().delete("/api/v1/crm/opportunities/" + opp3Id), 200);
        assertNotNull(assertSingle(allPerms().get("/api/v1/crm/opportunities/" + opp3Id),
            "CRM_OPPORTUNITY_GET_SUCCESS").get("archived_at"));

        // overview forecast reflects remaining open opportunities (opp1 LOST, opp2 LOST, opp3 archived)
        Map<String, Object> overview = assertSingle(allPerms().get("/api/v1/crm/overview"),
            "CRM_WORKSPACE_OVERVIEW_SUCCESS");
        assertEquals(0, ((Number) overview.get("open_opportunity_count")).intValue());
        assertEquals(0, decimal(overview.get("weighted_pipeline_amount")).compareTo(BigDecimal.ZERO));

        // subresources: quotations + activities
        Map<String, Object> opp4 = assertSingle(allPerms().body(map(
            "account_id", accountId, "pipeline_id", pipeline.pipelineId(),
            "stage_id", pipeline.openStageId(), "name", "Cơ hội 4",
            "expected_amount", 300, "expected_close_date", LocalDate.now().plusDays(4).toString()))
            .post("/api/v1/crm/opportunities"), "CRM_OPPORTUNITY_CREATED");
        String opp4Id = String.valueOf(opp4.get("id"));
        UUID skuId = UUID.randomUUID();
        assertStatus(allPerms().body(map(
            "account_id", accountId, "opportunity_id", opp4Id,
            "lines", List.of(map("sku_id", skuId.toString(), "description", "Hàng mẫu",
                "qty", 1, "unit_price", 100000)))).post("/api/v1/crm/quotations"), 200);
        Map<String, Object> oppQuotations = assertPaged(allPerms()
            .get("/api/v1/crm/opportunities/" + opp4Id + "/quotations"),
            "CRM_OPPORTUNITY_QUOTATION_LIST_SUCCESS");
        assertEquals(1, ((Number) oppQuotations.get("total_items")).intValue());
        assertStatus(allPerms().body(map(
            "entity_type", "OPPORTUNITY", "entity_id", opp4Id, "activity_type", "MEETING",
            "subject", "Họp cơ hội")).post("/api/v1/crm/activities"), 200);
        Map<String, Object> oppActivities = assertPaged(allPerms()
            .get("/api/v1/crm/opportunities/" + opp4Id + "/activities"),
            "CRM_OPPORTUNITY_ACTIVITY_LIST_SUCCESS");
        assertEquals(1, ((Number) oppActivities.get("total_items")).intValue());

        // tenant isolation
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        assertError(allPerms(tenantB, UUID.randomUUID()).get("/api/v1/crm/opportunities/" + opp4Id),
            404, "CRM_OPPORTUNITY_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/opportunities/" + UUID.randomUUID()), 404,
            "CRM_OPPORTUNITY_NOT_FOUND");
    }
}
