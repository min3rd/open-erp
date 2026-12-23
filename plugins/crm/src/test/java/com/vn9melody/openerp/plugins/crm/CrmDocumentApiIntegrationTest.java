package com.vn9melody.openerp.plugins.crm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.vn9melody.openerp.plugins.crm.service.CrmDoctplEventHandler;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDb;
import com.vn9melody.openerp.plugins.crm.support.CrmTestDirectoryStub;
import com.vn9melody.openerp.plugins.crm.support.CrmTestEnv809;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleEventPublisher;
import com.vn9melody.openerp.plugins.crm.support.CrmTestModuleStatusPort;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-809 — Group P document render/email through the real
 * {@code document-template} in-process contracts (TASK-807), watermark, QR
 * verify token, email log/resend, {@code doctpl.email.sent} timeline activity
 * idempotency and module-disabled fail-closed on real PostgreSQL 16 + Redis.
 */
@QuarkusTest
@QuarkusTestResource(value = CrmTestEnv809.class, restrictToAnnotatedClass = true)
class CrmDocumentApiIntegrationTest extends CrmFlowTestBase {

    @Inject CrmDoctplEventHandler doctplHandler;

    @Test
    @DisplayName("Render quotation with draft watermark, idempotent replay, email send/resend and doctpl.email.sent timeline")
    void renderEmailAndTimeline() {
        TemplateFixture template = seedTemplate("CRM_QUOTATION", "CRMQUOTE" + shortId());
        String accountId = createAccount("Công ty Tài Liệu", null);
        Map<String, Object> quote = createQuotation(accountId,
            List.of(line(UUID.randomUUID(), 1, 100000, 0, 0)));
        String quoteId = String.valueOf(quote.get("id"));

        // draft quotation -> forced DRAFT_PENDING_APPROVAL watermark
        String renderKey = "render-" + UUID.randomUUID();
        Map<String, Object> renderBody = map("entity_type", "QUOTATION", "entity_id", quoteId,
            "template_id", template.templateId(), "format", "HTML", "idempotency_key", renderKey);
        Map<String, Object> rendered = assertSingle(allPerms().body(renderBody)
            .post("/api/v1/crm/documents/render"), "CRM_DOCUMENT_RENDER_SUCCESS");
        String snapshotId = String.valueOf(rendered.get("snapshot_id"));
        assertNotNull(rendered.get("document_code"));
        assertEquals("HTML", rendered.get("format"));
        assertEquals("QUOTATION", rendered.get("document_type"));
        assertEquals("DRAFT_PENDING_APPROVAL", rendered.get("watermark_mode"));
        assertEquals(Boolean.TRUE, rendered.get("watermarked"));
        assertNotNull(rendered.get("verify_token"));
        assertNotNull(rendered.get("issued_at"));
        assertEquals(snapshotId, assertSingle(allPerms().body(renderBody)
            .post("/api/v1/crm/documents/render"), "CRM_DOCUMENT_RENDER_SUCCESS")
            .get("snapshot_id"));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_document_links "
            + "WHERE tenant_id = ? AND entity_id = ?", tenantId, UUID.fromString(quoteId)));
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_lineage_edges "
            + "WHERE tenant_id = ? AND from_type = 'QUOTATION' AND from_id = ? "
            + "AND to_type = 'DOCUMENT' AND relation = 'DOCUMENTED_BY'", tenantId,
            UUID.fromString(quoteId)));
        assertTrue(CrmTestModuleEventPublisher.events(tenantId, "doctpl.output.issued").stream()
            .anyMatch(e -> snapshotId.equals(e.payload().get("snapshot_id"))
                && "CRM_QUOTATION".equals(e.payload().get("source_entity_type"))));

        // approved quotation -> no watermark
        Map<String, Object> approvedQuote = createQuotation(accountId,
            List.of(line(UUID.randomUUID(), 1, 100000, 0, 0)));
        String approvedId = String.valueOf(approvedQuote.get("id"));
        assertStatus(allPerms().body(map("note", "ok")).post("/api/v1/crm/quotations/" + approvedId
            + "/submit"), 200);
        Map<String, Object> clean = assertSingle(allPerms().body(map(
            "entity_type", "QUOTATION", "entity_id", approvedId, "template_id",
            template.templateId(), "format", "HTML", "idempotency_key", "render-" + UUID.randomUUID()))
            .post("/api/v1/crm/documents/render"), "CRM_DOCUMENT_RENDER_SUCCESS");
        assertEquals("NONE", clean.get("watermark_mode"));
        assertEquals(Boolean.FALSE, clean.get("watermarked"));

        // documents read endpoints + signed download-url (C-04 closed by TASK-812)
        String docLinkId = CrmTestDb.queryString("SELECT id::text FROM crm_document_links "
            + "WHERE tenant_id = ? AND entity_id = ?", tenantId, UUID.fromString(quoteId));
        Map<String, Object> docLink = assertSingle(allPerms().get("/api/v1/crm/documents/"
            + docLinkId), "CRM_DOCUMENT_GET_SUCCESS");
        assertEquals(snapshotId, docLink.get("doctpl_snapshot_id"));
        assertEquals("QUOTATION", docLink.get("document_type"));
        Map<String, Object> docs = assertPaged(allPerms().queryParam("entity_type", "QUOTATION")
            .queryParam("entity_id", quoteId).get("/api/v1/crm/documents"),
            "CRM_DOCUMENT_LIST_SUCCESS");
        assertEquals(1, ((Number) docs.get("total_items")).intValue());
        Map<String, Object> signed = assertSingle(allPerms().body(map())
            .post("/api/v1/crm/documents/" + docLinkId + "/download-url"),
            "CRM_DOCUMENT_DOWNLOAD_URL_SUCCESS");
        String signedUrl = String.valueOf(signed.get("url"));
        assertTrue(signedUrl.contains("/api/v1/doctpl/signed-documents/"), signedUrl);
        assertTrue(signedUrl.contains("sig="), signedUrl);
        assertTrue(signedUrl.contains("exp="), signedUrl);
        assertNotNull(signed.get("expires_at"));
        assertError(allPerms().body(map()).post("/api/v1/crm/documents/" + UUID.randomUUID()
            + "/download-url"), 404, "CRM_DOCUMENT_NOT_FOUND");
        assertError(allPerms().get("/api/v1/crm/documents/" + UUID.randomUUID()), 404,
            "CRM_DOCUMENT_NOT_FOUND");

        // email send through DocumentEmailApi + idempotent replay
        String emailKey = "email-" + UUID.randomUUID();
        Map<String, Object> emailBody = map("entity_type", "QUOTATION", "entity_id", quoteId,
            "template_id", template.templateId(), "snapshot_id", snapshotId, "language", "vi",
            "to", List.of("khachhang@example.com"), "idempotency_key", emailKey);
        Map<String, Object> email = assertSingle(allPerms().body(emailBody)
            .post("/api/v1/crm/documents/email"), "CRM_DOCUMENT_EMAIL_SUCCESS");
        String emailLogId = String.valueOf(email.get("email_log_id"));
        assertNotNull(email.get("queued_at"));
        assertEquals(emailLogId, assertSingle(allPerms().body(emailBody)
            .post("/api/v1/crm/documents/email"), "CRM_DOCUMENT_EMAIL_SUCCESS").get("email_log_id"));
        String doctplEmailLogId = CrmTestDb.queryString("SELECT doctpl_email_log_id::text "
            + "FROM crm_email_logs WHERE tenant_id = ? AND id = ?", tenantId,
            UUID.fromString(emailLogId));
        assertNotNull(doctplEmailLogId);
        Map<String, Object> emailLog = assertSingle(allPerms().get("/api/v1/crm/emails/"
            + emailLogId), "CRM_EMAIL_GET_SUCCESS");
        assertEquals(1, ((Number) emailLog.get("recipient_count")).intValue());
        Map<String, Object> emails = assertPaged(allPerms().queryParam("entity_type", "QUOTATION")
            .queryParam("entity_id", quoteId).get("/api/v1/crm/emails"),
            "CRM_EMAIL_LIST_SUCCESS");
        assertEquals(1, ((Number) emails.get("total_items")).intValue());
        assertError(allPerms().get("/api/v1/crm/emails/" + UUID.randomUUID()), 404,
            "CRM_EMAIL_NOT_FOUND");

        // doctpl.email.sent outbox -> status/sent_at + EMAIL timeline activity (idempotent)
        UUID sentEventId = UUID.randomUUID();
        Map<String, Object> sentPayload = new LinkedHashMap<>();
        sentPayload.put("email_log_id", doctplEmailLogId);
        sentPayload.put("snapshot_id", snapshotId);
        sentPayload.put("source_entity_type", "CRM_QUOTATION");
        sentPayload.put("source_record_id", quoteId);
        sentPayload.put("status", "SENT");
        sentPayload.put("sent_at", Instant.now().toString());
        var sentEvent = domainEvent(sentEventId, tenantId, "doctpl.email.sent",
            "document-template", "email_log", doctplEmailLogId, sentPayload);
        doctplHandler.handle(sentEvent);
        Map<String, Object> afterSent = assertSingle(allPerms().get("/api/v1/crm/emails/"
            + emailLogId), "CRM_EMAIL_GET_SUCCESS");
        assertEquals("SENT", afterSent.get("status"));
        assertNotNull(afterSent.get("sent_at"));
        doctplHandler.handle(sentEvent);
        assertEquals(1L, CrmTestDb.queryLong("SELECT count(*) FROM crm_activities WHERE "
            + "tenant_id = ? AND source_event_id = ? AND activity_type = 'EMAIL'", tenantId,
            sentEventId));

        // resend creates a new linked log, never mutates the old one
        String resendKey = "resend-" + UUID.randomUUID();
        Map<String, Object> resent = assertSingle(allPerms().body(map("idempotency_key", resendKey))
            .post("/api/v1/crm/emails/" + emailLogId + "/resend"), "CRM_EMAIL_RESEND_SUCCESS");
        String newLogId = String.valueOf(resent.get("email_log_id"));
        assertNotEquals(emailLogId, newLogId);
        assertEquals(newLogId, assertSingle(allPerms().body(map("idempotency_key", resendKey))
            .post("/api/v1/crm/emails/" + emailLogId + "/resend"), "CRM_EMAIL_RESEND_SUCCESS")
            .get("email_log_id"));
        assertEquals("SENT", assertSingle(allPerms().get("/api/v1/crm/emails/" + emailLogId),
            "CRM_EMAIL_GET_SUCCESS").get("status"));
        assertEquals(2L, CrmTestDb.queryLong("SELECT count(*) FROM crm_email_logs "
            + "WHERE tenant_id = ? AND entity_id = ?", tenantId, UUID.fromString(quoteId)));
    }

    @Test
    @DisplayName("Module disabled fails closed 403; unsupported entity 422; missing template 422; validation errors")
    void failClosedAndValidation() {
        TemplateFixture template = seedTemplate("CRM_QUOTATION", "CRMQUOTE" + shortId());
        String accountId = createAccount("Công ty Lỗi Tài Liệu", null);
        Map<String, Object> quote = createQuotation(accountId,
            List.of(line(UUID.randomUUID(), 1, 100000, 0, 0)));
        String quoteId = String.valueOf(quote.get("id"));

        assertError(allPerms().body(map("entity_type", "LEAD", "entity_id", quoteId))
            .post("/api/v1/crm/documents/render"), 422, "CRM_DOCUMENT_ENTITY_UNSUPPORTED");
        assertError(allPerms().body(map("entity_type", "QUOTATION", "entity_id", quoteId,
            "format", "BMP")).post("/api/v1/crm/documents/render"), 400, "CRM_INVALID_ENUM");
        assertError(allPerms().body(map("entity_type", "QUOTATION", "entity_id",
            UUID.randomUUID().toString())).post("/api/v1/crm/documents/render"), 404,
            "CRM_QUOTATION_NOT_FOUND");
        // no template seeded for CRM_SALES_ORDER -> 422 template unavailable
        Map<String, Object> order = createOrder(accountId,
            List.of(line(UUID.randomUUID(), 1, 100000, 0, 0)), null);
        assertError(allPerms().body(map("entity_type", "SALES_ORDER", "entity_id",
            order.get("id"), "format", "HTML")).post("/api/v1/crm/documents/render"), 422,
            "CRM_DOCUMENT_TEMPLATE_UNAVAILABLE");
        // email validation: missing idempotency_key / recipient
        assertError(allPerms().body(map("entity_type", "QUOTATION", "entity_id", quoteId,
            "to", List.of("a@example.com"))).post("/api/v1/crm/documents/email"), 400,
            "CRM_VALIDATION_FAILED");
        assertError(allPerms().body(map("entity_type", "QUOTATION", "entity_id", quoteId,
            "to", List.of(), "idempotency_key", "k-" + UUID.randomUUID()))
            .post("/api/v1/crm/documents/email"), 400, "CRM_VALIDATION_FAILED");

        CrmTestModuleStatusPort.disable("document-template");
        try {
            Response blocked = allPerms().body(map("entity_type", "QUOTATION", "entity_id",
                quoteId, "template_id", template.templateId(), "format", "HTML"))
                .post("/api/v1/crm/documents/render");
            assertError(blocked, 403, "MODULE_DISABLED_FOR_TENANT");
            assertEquals("document-template", blocked.jsonPath().getString("params.module"));
            Response emailBlocked = allPerms().body(map("entity_type", "QUOTATION", "entity_id",
                quoteId, "to", List.of("a@example.com"), "idempotency_key",
                "k-" + UUID.randomUUID())).post("/api/v1/crm/documents/email");
            assertError(emailBlocked, 403, "MODULE_DISABLED_FOR_TENANT");
        } finally {
            CrmTestModuleStatusPort.enable("document-template");
        }
        assertEquals(0L, CrmTestDb.queryLong("SELECT count(*) FROM crm_document_links "
            + "WHERE tenant_id = ? AND entity_id = ?", tenantId, UUID.fromString(quoteId)));
        assertFalse(CrmTestModuleEventPublisher.events(tenantId, "doctpl.output.issued").stream()
            .anyMatch(e -> quoteId.equals(e.payload().get("source_record_id"))));
    }

    @Test
    @DisplayName("template_code only resolves the template; download-url 403 module disabled; 404 cross-tenant/out-of-scope")
    void templateCodeOnlyAndDownloadUrlGuards() {
        TemplateFixture template = seedTemplate("CRM_QUOTATION", "CRMQUOTE" + shortId());
        String accountId = createAccount("ASCII Customer", null);
        Map<String, Object> quote = createQuotation(accountId,
            List.of(line(UUID.randomUUID(), 1, 100000, 0, 0)));
        String quoteId = String.valueOf(quote.get("id"));

        // Render with only template_code (no template_id) -> 200 and uses the right template.
        Map<String, Object> rendered = assertSingle(allPerms().body(map(
            "entity_type", "QUOTATION", "entity_id", quoteId,
            "template_code", template.templateCode(), "format", "HTML",
            "idempotency_key", "render-code-" + UUID.randomUUID()))
            .post("/api/v1/crm/documents/render"), "CRM_DOCUMENT_RENDER_SUCCESS");
        String snapshotId = String.valueOf(rendered.get("snapshot_id"));
        assertNotNull(snapshotId);
        assertTrue(String.valueOf(rendered.get("document_code")).startsWith(template.templateCode()),
            String.valueOf(rendered.get("document_code")));
        String docLinkId = CrmTestDb.queryString("SELECT id::text FROM crm_document_links "
            + "WHERE tenant_id = ? AND doctpl_snapshot_id = ?", tenantId,
            UUID.fromString(snapshotId));
        assertNotNull(docLinkId);
        assertEquals(template.templateCode(), assertSingle(allPerms()
            .get("/api/v1/crm/documents/" + docLinkId), "CRM_DOCUMENT_GET_SUCCESS")
            .get("template_code"));

        // Email with only template_code (no template_id / snapshot_id) -> 200.
        Map<String, Object> email = assertSingle(allPerms().body(map(
            "entity_type", "QUOTATION", "entity_id", quoteId,
            "template_code", template.templateCode(), "language", "vi",
            "to", List.of("mamau@example.com"), "idempotency_key", "email-code-" + UUID.randomUUID()))
            .post("/api/v1/crm/documents/email"), "CRM_DOCUMENT_EMAIL_SUCCESS");
        String emailLogId = String.valueOf(email.get("email_log_id"));
        assertNotNull(CrmTestDb.queryString("SELECT doctpl_email_log_id::text "
            + "FROM crm_email_logs WHERE tenant_id = ? AND id = ?", tenantId,
            UUID.fromString(emailLogId)));

        // Module document-template disabled -> 403 MODULE_DISABLED_FOR_TENANT (fail-closed).
        CrmTestModuleStatusPort.disable("document-template");
        try {
            Response blocked = allPerms().body(map()).post("/api/v1/crm/documents/" + docLinkId
                + "/download-url");
            assertError(blocked, 403, "MODULE_DISABLED_FOR_TENANT");
            assertEquals("document-template", blocked.jsonPath().getString("params.module"));
        } finally {
            CrmTestModuleStatusPort.enable("document-template");
        }

        // Cross-tenant -> 404 CRM_DOCUMENT_NOT_FOUND.
        UUID tenantB = UUID.randomUUID();
        CrmTestDb.ensureTenant(tenantB);
        assertError(allPerms(tenantB, UUID.randomUUID()).body(map())
            .post("/api/v1/crm/documents/" + docLinkId + "/download-url"), 404,
            "CRM_DOCUMENT_NOT_FOUND");

        // Same tenant but outside the caller's OWN data scope -> 404 CRM_DOCUMENT_NOT_FOUND.
        CrmTestDirectoryStub.addEmployee(otherActorId, "NV002", "Nhân viên ngoài phạm vi",
            branchId, departmentId, null);
        assertError(asRole(otherActorId, "SALES_REP", branchId).body(map())
            .post("/api/v1/crm/documents/" + docLinkId + "/download-url"), 404,
            "CRM_DOCUMENT_NOT_FOUND");

        // The owner can still issue a signed URL after the blocked attempts.
        Map<String, Object> signed = assertSingle(allPerms().body(map())
            .post("/api/v1/crm/documents/" + docLinkId + "/download-url"),
            "CRM_DOCUMENT_DOWNLOAD_URL_SUCCESS");
        assertTrue(String.valueOf(signed.get("url")).contains("/api/v1/doctpl/signed-documents/"));
        assertNotNull(signed.get("expires_at"));
    }

    @Test
    @DisplayName("BUG-825: template_id-only render/email (template_code null) succeed and never store a UUID in template_code")
    void templateIdOnlyRenderAndEmailSucceed() {
        TemplateFixture template = seedTemplate("CRM_QUOTATION", "CRMQUOTE" + shortId());
        String accountId = createAccount("Công ty Mẫu UUID", null);
        Map<String, Object> quote = createQuotation(accountId,
            List.of(line(UUID.randomUUID(), 1, 100000, 0, 0)));
        String quoteId = String.valueOf(quote.get("id"));

        // Drawer payload when the selected value is a template UUID.
        Map<String, Object> rendered = assertSingle(allPerms().body(map(
            "entity_type", "QUOTATION", "entity_id", quoteId,
            "template_id", template.templateId(), "template_code", null, "format", "HTML",
            "idempotency_key", "render-id-" + UUID.randomUUID()))
            .post("/api/v1/crm/documents/render"), "CRM_DOCUMENT_RENDER_SUCCESS");
        String snapshotId = String.valueOf(rendered.get("snapshot_id"));
        assertNotNull(snapshotId);
        assertNull(CrmTestDb.queryString("SELECT template_code FROM crm_document_links "
            + "WHERE tenant_id = ? AND doctpl_snapshot_id = ?", tenantId,
            UUID.fromString(snapshotId)), "template_id-only render must not persist a UUID in template_code");

        // Drawer default (no template selected): resolve by document_type.
        Map<String, Object> defaultRender = assertSingle(allPerms().body(map(
            "entity_type", "QUOTATION", "entity_id", quoteId,
            "format", "HTML", "idempotency_key", "render-default-" + UUID.randomUUID()))
            .post("/api/v1/crm/documents/render"), "CRM_DOCUMENT_RENDER_SUCCESS");
        assertNotNull(defaultRender.get("snapshot_id"));

        // Email with template_id only (template_code null) -> 200.
        Map<String, Object> email = assertSingle(allPerms().body(map(
            "entity_type", "QUOTATION", "entity_id", quoteId,
            "template_id", template.templateId(), "language", "vi",
            "to", List.of("mauuuid@example.com"),
            "idempotency_key", "email-id-" + UUID.randomUUID()))
            .post("/api/v1/crm/documents/email"), "CRM_DOCUMENT_EMAIL_SUCCESS");
        assertNotNull(email.get("email_log_id"));

        // Email with no template selected (default by document_type) -> 200.
        Map<String, Object> defaultEmail = assertSingle(allPerms().body(map(
            "entity_type", "QUOTATION", "entity_id", quoteId, "language", "vi",
            "to", List.of("maumacdinh@example.com"),
            "idempotency_key", "email-default-" + UUID.randomUUID()))
            .post("/api/v1/crm/documents/email"), "CRM_DOCUMENT_EMAIL_SUCCESS");
        assertNotNull(defaultEmail.get("email_log_id"));
        assertEquals(2L, CrmTestDb.queryLong("SELECT count(*) FROM crm_email_logs "
            + "WHERE tenant_id = ? AND entity_id = ?", tenantId, UUID.fromString(quoteId)));
    }

    private record TemplateFixture(String templateId, String versionId, String templateCode) {}

    private TemplateFixture seedTemplate(String entityType, String code) {
        String perms = allPermissions()
            + ",doctpl:template:manage,doctpl:template:read,doctpl:template:approve";
        Response created = api(tenantId, actorId, perms, "").body(map(
            "template_code", code, "name", "Mẫu " + code, "module_code", "crm",
            "entity_type", entityType, "scope_level", "TENANT", "lang", "vi",
            "designer_mode", "VISUAL_PRINT", "paper_preset", "A4"))
            .post("/api/v1/doctpl/templates");
        assertStatus(created, 201);
        String templateId = created.jsonPath().getString("data.summary.template_id");
        String versionId = created.jsonPath().getString("data.versions[0].version_id");
        assertNotNull(templateId);
        assertNotNull(versionId);
        // Keep the test layout ASCII-only (host Windows has no Unicode PDF font).
        Response detail = api(tenantId, actorId, perms, "")
            .get("/api/v1/doctpl/templates/" + templateId);
        assertStatus(detail, 200);
        Object layout = detail.jsonPath().getMap("data.versions[0].visual_layout");
        Object asciiLayout = MAPPER.convertValue(asciiOnly(MAPPER.valueToTree(layout)), Object.class);
        Response updated = api(tenantId, actorId, perms, "").body(map(
            "visual_layout", asciiLayout, "change_note", "ASCII test layout"))
            .put("/api/v1/doctpl/templates/" + templateId + "/versions/" + versionId);
        assertStatus(updated, 200);
        Response decided = api(tenantId, adminUserId, perms, "").body(map(
            "decision", "APPROVE", "comment", "ok"))
            .post("/api/v1/doctpl/approvals/template-version/" + versionId + "/decide");
        assertStatus(decided, 200);
        return new TemplateFixture(templateId, versionId, code);
    }

    private static String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * The Windows test host has no Unicode TTF for PDFBox (B-809-4), so PDF
     * renders of Vietnamese default layout text fail here. This helper makes
     * the seeded test template layout ASCII-only so template_code resolution
     * can be asserted end-to-end without asserting Vietnamese glyphs; QA
     * verifies real Vietnamese PDF output on the rebuilt backend container.
     */
    private static JsonNode asciiOnly(JsonNode node) {
        if (node == null) {
            return null;
        }
        if (node.isObject()) {
            ObjectNode copy = ((ObjectNode) node).deepCopy();
            copy.fieldNames().forEachRemaining(name -> copy.set(name, asciiOnly(copy.get(name))));
            return copy;
        }
        if (node.isArray()) {
            ArrayNode copy = ((ArrayNode) node).deepCopy();
            for (int i = 0; i < copy.size(); i++) {
                copy.set(i, asciiOnly(copy.get(i)));
            }
            return copy;
        }
        if (node.isTextual()) {
            StringBuilder ascii = new StringBuilder();
            for (char c : node.asText().toCharArray()) {
                ascii.append(c <= 127 ? c : '?');
            }
            return TextNode.valueOf(ascii.toString());
        }
        return node;
    }
}
