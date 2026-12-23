package com.vn9melody.openerp.plugins.doctpl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi.EmailResult;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi.SendEmailCommand;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi.RenderRequest;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi.RenderResult;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi.SignedUrl;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi.WatermarkMode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.PaperSizePreset;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateDesignerMode;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateScopeLevel;
import com.vn9melody.openerp.plugins.doctpl.service.BlobStore;
import com.vn9melody.openerp.plugins.doctpl.service.Json;
import com.vn9melody.openerp.plugins.doctpl.service.TemplateRegistryService;
import com.vn9melody.openerp.plugins.doctpl.support.DoctplTestEnv;
import com.vn9melody.openerp.plugins.doctpl.support.TestModuleStatusPort;
import com.vn9melody.openerp.plugins.doctpl.support.TestTenantSupport;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-807 integration tests for the document-template in-process contracts on
 * real PostgreSQL 16 + Redis: render/watermark/mergeData/idempotency, email
 * send, outbox events {@code doctpl.output.issued}/{@code doctpl.email.sent},
 * rollback (no event), module-disabled fail-closed and validation.
 */
@QuarkusTest
@QuarkusTestResource(DoctplTestEnv.class)
class DocumentTemplateContractsIntegrationTest {

    @Inject
    DocumentOutputApi outputApi;

    @Inject
    DocumentEmailApi emailApi;

    @Inject
    TemplateRegistryService registry;

    @Inject
    BlobStore blobStore;

    @Inject
    TestTenantSupport support;

    @AfterEach
    void resetModuleStatus() {
        TestModuleStatusPort.enableAll();
    }

    @Test
    @DisplayName("render: snapshot + mergeData + QR token + doctpl.output.issued outbox; idempotent replay")
    void renderPublishesOutputIssuedAndIsIdempotent() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Seeded seeded = seedTemplate(tenantId);
        UUID recordId = UUID.randomUUID();
        String idempotencyKey = "render-idem-" + UUID.randomUUID();

        RenderResult first = support.inTenant(tenantId, actorId, () -> outputApi.render(
                new RenderRequest("CRM_QUOTATION", recordId, seeded.templateId(), null, "HTML",
                        "EXPORT", Map.of("lead", Map.of("name", "Acme Lead")), Map.of(),
                        WatermarkMode.NONE, idempotencyKey)));

        assertNotNull(first.snapshotId());
        assertEquals("HTML", first.format());
        assertEquals("ISSUED", first.status());
        assertFalse(first.watermarked());
        assertNotNull(first.verifyToken());
        assertNotNull(first.issuedAt());
        assertTrue(first.documentCode().startsWith(seeded.templateCode()));

        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_doctpl_output_snapshots WHERE tenant_id = ? AND id = ?",
                tenantId, first.snapshotId()));
        assertEquals(1L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.output.issued'",
                tenantId));
        String payload = support.stringValue(
                "SELECT payload::text FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.output.issued'",
                tenantId);
        JsonNode event = parse(payload);
        assertEquals(first.snapshotId().toString(), event.path("snapshot_id").asText());
        assertEquals(first.documentCode(), event.path("document_code").asText());
        assertEquals("CRM_QUOTATION", event.path("source_entity_type").asText());
        assertEquals(recordId.toString(), event.path("source_record_id").asText());
        assertEquals("HTML", event.path("format").asText());
        assertFalse(event.path("issued_at").asText("").isBlank());

        String storageKey = support.stringValue(
                "SELECT storage_key FROM plg_doctpl_output_snapshots WHERE tenant_id = ? AND id = ?",
                tenantId, first.snapshotId());
        byte[] bytes = support.inTenant(tenantId, actorId, () -> blobStore.read(storageKey));
        String html = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(html.contains("Acme Lead"), "mergeData must be rendered into the document");
        assertTrue(html.contains(seeded.templateCode()), "document code must be rendered");

        RenderResult replay = support.inTenant(tenantId, actorId, () -> outputApi.render(
                new RenderRequest("CRM_QUOTATION", recordId, seeded.templateId(), null, "HTML",
                        "EXPORT", Map.of("lead", Map.of("name", "Acme Lead")), Map.of(),
                        WatermarkMode.NONE, idempotencyKey)));
        assertEquals(first.snapshotId(), replay.snapshotId(), "idempotent replay returns same snapshot");
        assertNotNull(replay.verifyToken());
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_doctpl_output_snapshots WHERE tenant_id = ?",
                tenantId));
        assertEquals(1L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.output.issued'",
                tenantId));
    }

    @Test
    @DisplayName("render: DRAFT_PENDING_APPROVAL forces PENDING_APPROVAL watermark; explicit template version works")
    void renderForcesDraftWatermarkAndResolvesVersionNumber() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Seeded seeded = seedTemplate(tenantId);
        UUID recordId = UUID.randomUUID();

        RenderResult result = support.inTenant(tenantId, actorId, () -> outputApi.render(
                new RenderRequest("CRM_SALES_ORDER", recordId, seeded.templateId(), 1, "HTML",
                        "EXPORT", Map.of("lead", Map.of("name", "Watermarked")), Map.of(),
                        WatermarkMode.DRAFT_PENDING_APPROVAL, "render-wm-" + UUID.randomUUID())));
        assertTrue(result.watermarked());
        assertEquals("PENDING_APPROVAL", support.stringValue(
                "SELECT watermark_applied FROM plg_doctpl_output_snapshots WHERE tenant_id = ? AND id = ?",
                tenantId, result.snapshotId()));

        ApiException missingVersion = assertThrows(ApiException.class,
                () -> support.inTenant(tenantId, actorId, () -> outputApi.render(
                        new RenderRequest("CRM_SALES_ORDER", recordId, seeded.templateId(), 99,
                                "HTML", "EXPORT", Map.of(), Map.of(), WatermarkMode.NONE,
                                "render-ver-" + UUID.randomUUID()))));
        assertEquals(404, missingVersion.getStatusCode());
        assertEquals("DOCTPL_VERSION_NOT_FOUND", missingVersion.getCode());
    }

    @Test
    @DisplayName("email: SENT log + doctpl.email.sent outbox payload; idempotent replay returns same log")
    void emailSendPublishesSentEventAndIsIdempotent() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Seeded seeded = seedTemplate(tenantId);
        UUID recordId = UUID.randomUUID();
        RenderResult rendered = support.inTenant(tenantId, actorId, () -> outputApi.render(
                new RenderRequest("CRM_QUOTATION", recordId, seeded.templateId(), null, "HTML",
                        "EXPORT", Map.of("lead", Map.of("name", "Email Lead")), Map.of(),
                        WatermarkMode.NONE, "render-email-" + UUID.randomUUID())));
        String idempotencyKey = "email-idem-" + UUID.randomUUID();

        EmailResult result = support.inTenant(tenantId, actorId, () -> emailApi.send(
                new SendEmailCommand("CRM_QUOTATION", recordId, rendered.snapshotId(),
                        seeded.templateId(), "vi", List.of("customer@example.com"), List.of(),
                        List.of(), Map.of(), idempotencyKey)));

        assertNotNull(result.emailLogId());
        assertEquals("SENT", result.status());
        assertNotNull(result.subject());
        assertNotNull(result.queuedAt());

        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_doctpl_email_logs WHERE tenant_id = ? AND id = ?",
                tenantId, result.emailLogId()));
        assertEquals(1L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.email.sent'",
                tenantId));
        JsonNode event = parse(support.stringValue(
                "SELECT payload::text FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.email.sent'",
                tenantId));
        assertEquals(result.emailLogId().toString(), event.path("email_log_id").asText());
        assertEquals(rendered.snapshotId().toString(), event.path("snapshot_id").asText());
        assertEquals("CRM_QUOTATION", event.path("source_entity_type").asText());
        assertEquals(recordId.toString(), event.path("source_record_id").asText());
        assertEquals("SENT", event.path("status").asText());
        assertFalse(event.path("sent_at").asText("").isBlank());

        EmailResult replay = support.inTenant(tenantId, actorId, () -> emailApi.send(
                new SendEmailCommand("CRM_QUOTATION", recordId, rendered.snapshotId(),
                        seeded.templateId(), "vi", List.of("customer@example.com"), List.of(),
                        List.of(), Map.of(), idempotencyKey)));
        assertEquals(result.emailLogId(), replay.emailLogId());
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_doctpl_email_logs WHERE tenant_id = ?", tenantId));
        assertEquals(1L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.email.sent'",
                tenantId));
    }

    @Test
    @DisplayName("email: snapshotId null renders the attachment then sends (PDF) and publishes both events")
    void emailSendRendersSnapshotWhenMissing() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Seeded seeded = seedTemplate(tenantId);
        UUID recordId = UUID.randomUUID();

        EmailResult result = support.inTenant(tenantId, actorId, () -> emailApi.send(
                new SendEmailCommand("CRM_CONTRACT", recordId, null, seeded.templateId(), "vi",
                        List.of("customer@example.com"), List.of(), List.of(), Map.of(),
                        "email-render-" + UUID.randomUUID())));
        assertEquals("SENT", result.status());
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_doctpl_output_snapshots WHERE tenant_id = ? AND source_record_id = ?",
                tenantId, recordId));
        assertEquals(1L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.output.issued'",
                tenantId));
        assertEquals(1L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.email.sent'",
                tenantId));
    }

    @Test
    @DisplayName("rollback: no output snapshot, no email log and no outbox event after transaction rollback")
    void rollbackLeavesNoEventOrData() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Seeded seeded = seedTemplate(tenantId);
        UUID recordId = UUID.randomUUID();

        support.inTenantRollback(tenantId, actorId, () -> outputApi.render(
                new RenderRequest("CRM_QUOTATION", recordId, seeded.templateId(), null, "HTML",
                        "EXPORT", Map.of(), Map.of(), WatermarkMode.NONE,
                        "rollback-render-" + UUID.randomUUID())));
        assertEquals(0L, support.count(
                "SELECT count(*) FROM plg_doctpl_output_snapshots WHERE tenant_id = ?", tenantId));
        assertEquals(0L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ?", tenantId));

        RenderResult committed = support.inTenant(tenantId, actorId, () -> outputApi.render(
                new RenderRequest("CRM_QUOTATION", recordId, seeded.templateId(), null, "HTML",
                        "EXPORT", Map.of(), Map.of(), WatermarkMode.NONE,
                        "rollback-base-" + UUID.randomUUID())));
        long outputEventsBefore = support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.output.issued'",
                tenantId);

        support.inTenantRollback(tenantId, actorId, () -> emailApi.send(
                new SendEmailCommand("CRM_QUOTATION", recordId, committed.snapshotId(),
                        seeded.templateId(), "vi", List.of("rollback@example.com"), List.of(),
                        List.of(), Map.of(), "rollback-email-" + UUID.randomUUID())));

        assertEquals(0L, support.count(
                "SELECT count(*) FROM plg_doctpl_email_logs WHERE tenant_id = ?", tenantId));
        assertEquals(0L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.email.sent'",
                tenantId));
        assertEquals(outputEventsBefore, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.output.issued'",
                tenantId));
    }

    @Test
    @DisplayName("module disabled: render/send fail closed with 403 MODULE_DISABLED_FOR_TENANT (module=document-template)")
    void moduleDisabledFailsClosed() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Seeded seeded = seedTemplate(tenantId);
        UUID recordId = UUID.randomUUID();
        TestModuleStatusPort.disable("document-template");
        try {
            ApiException renderError = assertThrows(ApiException.class,
                    () -> support.inTenant(tenantId, actorId, () -> outputApi.render(
                            new RenderRequest("CRM_QUOTATION", recordId, seeded.templateId(), null,
                                    "HTML", "EXPORT", Map.of(), Map.of(), WatermarkMode.NONE,
                                    "disabled-render-" + UUID.randomUUID()))));
            assertEquals(403, renderError.getStatusCode());
            assertEquals(ErrorCode.MODULE_DISABLED_FOR_TENANT, renderError.getCode());
            assertEquals("document-template", renderError.getParams().get("module"));

            ApiException emailError = assertThrows(ApiException.class,
                    () -> support.inTenant(tenantId, actorId, () -> emailApi.send(
                            new SendEmailCommand("CRM_QUOTATION", recordId, UUID.randomUUID(),
                                    seeded.templateId(), "vi", List.of("a@example.com"), List.of(),
                                    List.of(), Map.of(), "disabled-email-" + UUID.randomUUID()))));
            assertEquals(403, emailError.getStatusCode());
            assertEquals(ErrorCode.MODULE_DISABLED_FOR_TENANT, emailError.getCode());
            assertEquals("document-template", emailError.getParams().get("module"));
        } finally {
            TestModuleStatusPort.enableAll();
        }
        assertEquals(0L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ?", tenantId));
    }

    @Test
    @DisplayName("downloadUrl: signed URL + expiry + sha256 + DOWNLOAD ledger; unknown snapshot 404; module disabled 403")
    void downloadUrlIssuesSignedUrlAndMissingSnapshotReturns404() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Seeded seeded = seedTemplate(tenantId);
        UUID recordId = UUID.randomUUID();
        RenderResult rendered = support.inTenant(tenantId, actorId, () -> outputApi.render(
                new RenderRequest("CRM_QUOTATION", recordId, seeded.templateId(), null, "HTML",
                        "EXPORT", Map.of("lead", Map.of("name", "Download Lead")), Map.of(),
                        WatermarkMode.NONE, "render-dl-" + UUID.randomUUID())));

        SignedUrl signed = support.inTenant(tenantId, actorId,
                () -> outputApi.downloadUrl(rendered.snapshotId(), "TASK-812 download test"));
        assertNotNull(signed.url());
        assertTrue(signed.url().startsWith("/api/v1/doctpl/signed-documents/"),
                "signed URL must use the doctpl signed-document path: " + signed.url());
        assertTrue(signed.url().contains("sig="));
        assertTrue(signed.url().contains("exp="));
        assertNotNull(signed.expiresAt());
        assertTrue(signed.expiresAt().isAfter(Instant.now()));
        assertTrue(signed.expiresInSeconds() > 0);
        assertNotNull(signed.sha256Hash());
        assertFalse(signed.sha256Hash().isBlank());
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_doctpl_distribution_ledger WHERE tenant_id = ? "
                        + "AND snapshot_id = ? AND event_type = 'DOWNLOAD'",
                tenantId, rendered.snapshotId()));

        ApiException missing = assertThrows(ApiException.class,
                () -> support.inTenant(tenantId, actorId,
                        () -> outputApi.downloadUrl(UUID.randomUUID(), "missing")));
        assertEquals(404, missing.getStatusCode());
        assertEquals("DOCTPL_SNAPSHOT_NOT_FOUND", missing.getCode());

        TestModuleStatusPort.disable("document-template");
        try {
            ApiException disabled = assertThrows(ApiException.class,
                    () -> support.inTenant(tenantId, actorId,
                            () -> outputApi.downloadUrl(rendered.snapshotId(), "disabled")));
            assertEquals(403, disabled.getStatusCode());
            assertEquals(ErrorCode.MODULE_DISABLED_FOR_TENANT, disabled.getCode());
            assertEquals("document-template", disabled.getParams().get("module"));
        } finally {
            TestModuleStatusPort.enableAll();
        }
    }

    @Test
    @DisplayName("render/email: templateCode resolves the published template when templateId is absent")
    void templateCodeResolvesTemplateWithoutTemplateId() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Seeded seeded = seedTemplate(tenantId);
        UUID recordId = UUID.randomUUID();

        RenderResult rendered = support.inTenant(tenantId, actorId, () -> outputApi.render(
                new RenderRequest("CRM_QUOTATION", recordId, null, null, "HTML", "EXPORT",
                        Map.of("lead", Map.of("name", "Template Code Lead")), Map.of(),
                        WatermarkMode.NONE, "render-code-" + UUID.randomUUID(),
                        seeded.templateCode())));
        assertNotNull(rendered.snapshotId());
        assertTrue(rendered.documentCode().startsWith(seeded.templateCode()));
        assertEquals(seeded.templateId().toString(), support.stringValue(
                "SELECT template_id::text FROM plg_doctpl_output_snapshots WHERE tenant_id = ? AND id = ?",
                tenantId, rendered.snapshotId()));

        ApiException unknown = assertThrows(ApiException.class,
                () -> support.inTenant(tenantId, actorId, () -> outputApi.render(
                        new RenderRequest("CRM_QUOTATION", UUID.randomUUID(), null, null, "HTML",
                                "EXPORT", Map.of(), Map.of(), WatermarkMode.NONE,
                                "render-code-missing-" + UUID.randomUUID(),
                                "NO_SUCH_TEMPLATE_CODE"))));
        assertEquals(404, unknown.getStatusCode());
        assertEquals("DOCTPL_TEMPLATE_NOT_FOUND", unknown.getCode());

        UUID emailRecordId = UUID.randomUUID();
        EmailResult email = support.inTenant(tenantId, actorId, () -> emailApi.send(
                new SendEmailCommand("CRM_QUOTATION", emailRecordId, null, null, "vi",
                        List.of("template-code@example.com"), List.of(), List.of(), Map.of(),
                        "email-code-" + UUID.randomUUID(), seeded.templateCode())));
        assertEquals("SENT", email.status());
        assertNotNull(email.emailLogId());
        assertEquals(1L, support.count(
                "SELECT count(*) FROM plg_doctpl_output_snapshots WHERE tenant_id = ? AND source_record_id = ?",
                tenantId, emailRecordId));
        assertEquals(1L, support.count(
                "SELECT count(*) FROM module_outbox_events WHERE tenant_id = ? AND event_type = 'doctpl.email.sent'",
                tenantId));
    }

    @Test
    @DisplayName("validation: missing entity_type/record_id, invalid format and missing recipient return standard 4xx")
    void validationReturnsStandardErrors() {
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();

        ApiException missingEntity = assertThrows(ApiException.class,
                () -> support.inTenant(tenantId, actorId, () -> outputApi.render(
                        new RenderRequest(null, recordId, null, null, "PDF", "EXPORT", Map.of(),
                                Map.of(), WatermarkMode.NONE, "v1"))));
        assertEquals(400, missingEntity.getStatusCode());
        assertEquals("DOCTPL_INVALID_REQUEST", missingEntity.getCode());

        ApiException badFormat = assertThrows(ApiException.class,
                () -> support.inTenant(tenantId, actorId, () -> outputApi.render(
                        new RenderRequest("CRM_LEAD", recordId, null, null, "BMP", "EXPORT",
                                Map.of(), Map.of(), WatermarkMode.NONE, "v2"))));
        assertEquals(400, badFormat.getStatusCode());
        assertEquals("DOCTPL_INVALID_REQUEST", badFormat.getCode());

        ApiException noRecipient = assertThrows(ApiException.class,
                () -> support.inTenant(tenantId, actorId, () -> emailApi.send(
                        new SendEmailCommand("CRM_LEAD", recordId, UUID.randomUUID(), null, "vi",
                                List.of(), List.of(), List.of(), Map.of(), "v3"))));
        assertEquals(400, noRecipient.getStatusCode());
        assertEquals("DOCTPL_EMAIL_RECIPIENT_INVALID", noRecipient.getCode());
        assertNull(noRecipient.getParams().get("module"));
    }

    private Seeded seedTemplate(UUID tenantId) {
        UUID makerId = UUID.randomUUID();
        UUID checkerId = UUID.randomUUID();
        String code = "CRMQUOTE" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 8).toUpperCase();
        DocumentTemplateDtos.TemplateDetailDto created = support.inTenant(tenantId, makerId, () -> {
            DocumentTemplateDtos.TemplateDetailDto detail = registry.create(
                    new DocumentTemplateDtos.CreateTemplateRequest(code, "CRM Quotation Template",
                            "crm", "CRM_QUOTATION", null, TemplateScopeLevel.TENANT, null, "vi",
                            TemplateDesignerMode.VISUAL_PRINT, PaperSizePreset.A4));
            UUID versionId = detail.versions().get(0).versionId();
            ObjectNode layout = layoutWithLeadName();
            registry.updateVersion(detail.summary().templateId(), versionId,
                    new DocumentTemplateDtos.UpdateVersionRequest(layout, null, null, null, null,
                            null, "TASK-807 test layout"));
            return registry.detail(detail.summary().templateId(), null);
        });
        UUID templateId = created.summary().templateId();
        UUID versionId = created.versions().get(0).versionId();
        support.inTenant(tenantId, checkerId, () -> registry.decideVersion(versionId, "APPROVE", "ok"));
        return new Seeded(templateId, versionId, code);
    }

    private ObjectNode layoutWithLeadName() {
        JsonNode base = registry.defaultLayout(PaperSizePreset.A4, "CRM QUOTATION");
        ObjectNode layout = (ObjectNode) base;
        ArrayNode bands = (ArrayNode) layout.get("bands");
        for (JsonNode band : bands) {
            if ("BODY".equals(band.path("type").asText())) {
                ArrayNode elements = (ArrayNode) band.get("elements");
                for (JsonNode element : elements) {
                    if (element instanceof ObjectNode node && "b-intro".equals(node.path("id").asText())) {
                        node.put("text", "Lead {{lead.name}} / {{doc.code}}");
                    }
                }
            }
            ArrayNode elements = band.get("elements") instanceof ArrayNode array ? array : null;
            if (elements == null) {
                continue;
            }
            for (JsonNode element : elements) {
                if (!(element instanceof ObjectNode node)) {
                    continue;
                }
                String id = node.path("id").asText();
                if ("h-code".equals(id)) {
                    node.put("text", "No: {{doc.code}}");
                } else if ("h-org".equals(id)) {
                    node.put("text", "Open-ERP Test Org");
                } else if ("f-page".equals(id)) {
                    node.put("text", "Page {{page}} / {{pages}}");
                } else if ("SIGNATURE".equals(node.path("type").asText())) {
                    if (node.get("columns") instanceof ArrayNode columns) {
                        for (int i = 0; i < columns.size(); i++) {
                            if (columns.get(i) instanceof ObjectNode column) {
                                column.put("title", i == 0 ? "PREPARED BY" : "APPROVED BY");
                                column.put("subtitle", "Sign and print name");
                            }
                        }
                    }
                }
            }
        }
        return layout;
    }

    private static JsonNode parse(String json) {
        try {
            return Json.MAPPER.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot parse JSON", e);
        }
    }

    private record Seeded(UUID templateId, UUID versionId, String templateCode) {
    }
}
