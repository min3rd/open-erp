package com.vn9melody.openerp.plugins.form;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.FormResponseQueryPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApi;
import com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApi.FormDefinitionSnapshot;
import com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApiImpl;
import com.vn9melody.openerp.plugins.form.dto.FormDefinitionDto;
import com.vn9melody.openerp.plugins.form.dto.SaveFormRequest;
import com.vn9melody.openerp.plugins.form.service.FormDefinitionService;
import com.vn9melody.openerp.plugins.form.support.FormTestEnv;
import com.vn9melody.openerp.plugins.form.support.TestModuleStatusPort;
import com.vn9melody.openerp.plugins.form.support.TestTenantSupport;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-807 integration tests for the form in-process contracts
 * (ADR-S14-002 1.1 §5) on real PostgreSQL 16 + Redis: 3-tier Branch → Tenant →
 * System resolution, system-locked fields, all 10 CRM entity types, published
 * only, version increment, module-disabled fail-closed, and the existing
 * {@link FormResponseQueryPort} on a real response row.
 */
@QuarkusTest
@QuarkusTestResource(FormTestEnv.class)
class FormDefinitionQueryContractsIntegrationTest {

    @Inject
    FormDefinitionQueryApi formDefinitionQueryApi;

    @Inject
    FormDefinitionService definitions;

    @Inject
    FormResponseQueryPort formResponseQueryPort;

    @Inject
    TestTenantSupport support;

    @AfterEach
    void resetModuleStatus() {
        TestModuleStatusPort.enableAll();
    }

    @Test
    @DisplayName("resolveDefinition: BRANCH overrides TENANT overrides SYSTEM; locked fields union; drafts ignored")
    void resolvesBranchThenTenantThenSystem() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID otherBranchId = UUID.randomUUID();

        FormDefinitionDto system = createPublished(tenantId, actor, "lead-system",
                metadata("CRM_LEAD", "SYSTEM", null, List.of("system_extra")),
                documentWithLocked("sys_field"));
        FormDefinitionDto tenant = createPublished(tenantId, actor, "lead-tenant",
                metadata("CRM_LEAD", "TENANT", null, List.of("tenant_extra")),
                simpleDocument("tenant_field"));
        FormDefinitionDto branch = createPublished(tenantId, actor, "lead-branch",
                metadata("CRM_LEAD", "BRANCH", branchId, List.of("branch_extra")),
                simpleDocument("branch_field"));
        // A newer DRAFT branch override must never be resolved.
        FormDefinitionDto draft = support.inTenant(tenantId, actor, () -> definitions.create(
                new SaveFormRequest("lead-branch-draft", "Draft branch", null,
                        simpleDocument("draft_field"),
                        metadata("CRM_LEAD", "BRANCH", branchId, List.of("draft_extra")))));

        FormDefinitionSnapshot branchResolved = support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition("CRM_LEAD", branchId).orElseThrow());
        assertEquals("BRANCH", branchResolved.scopeLevel());
        assertEquals(branch.id(), branchResolved.formId());
        assertEquals(1, branchResolved.formVersion());
        assertTrue(branchResolved.schemaJson().contains("branch_field"));
        assertTrue(branchResolved.systemLockedFields().containsAll(List.of(
                "tax_code", "phone", "email", "owner_id", "branch_id",
                "system_extra", "sys_field", "branch_extra")));
        assertFalse(branchResolved.systemLockedFields().contains("tenant_extra"));
        assertFalse(branchResolved.systemLockedFields().contains("draft_extra"));
        assertFalse(branchResolved.schemaJson().contains("draft_field"));
        assertFalse(branchResolved.formId().equals(draft.id()));

        FormDefinitionSnapshot tenantResolved = support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition("crm_lead", otherBranchId).orElseThrow());
        assertEquals("TENANT", tenantResolved.scopeLevel());
        assertEquals(tenant.id(), tenantResolved.formId());
        assertTrue(tenantResolved.schemaJson().contains("tenant_field"));
        assertTrue(tenantResolved.systemLockedFields().containsAll(List.of(
                "tax_code", "system_extra", "sys_field", "tenant_extra")));
        assertFalse(tenantResolved.systemLockedFields().contains("branch_extra"));

        // SYSTEM-only entity type falls back to the SYSTEM form and keeps its locked fields.
        FormDefinitionDto systemOnly = createPublished(tenantId, actor, "account-system",
                metadata("CRM_ACCOUNT", "SYSTEM", null, List.of("account_system_extra")),
                documentWithLocked("account_sys_field"));
        FormDefinitionSnapshot systemResolved = support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition("CRM_ACCOUNT", branchId).orElseThrow());
        assertEquals("SYSTEM", systemResolved.scopeLevel());
        assertEquals(systemOnly.id(), systemResolved.formId());
        assertTrue(systemResolved.systemLockedFields().containsAll(List.of(
                "tax_code", "credit_limit", "account_system_extra", "account_sys_field")));
        assertTrue(systemResolved.systemLockedFields().size() >= 8);
        assertNotNull(system.id());
    }

    @Test
    @DisplayName("all 10 CRM entity types are supported; published update increments form version")
    void supportsTenEntityTypesAndVersioning() {
        assertEquals(10, FormDefinitionQueryApiImpl.SUPPORTED_ENTITY_TYPES.size());
        List<String> types = List.of(
                "CRM_LEAD", "CRM_ACCOUNT", "CRM_CONTACT", "CRM_OPPORTUNITY", "CRM_QUOTATION",
                "CRM_SALES_ORDER", "CRM_CONTRACT", "CRM_RMA", "CRM_TICKET", "CRM_CSAT");
        for (String type : types) {
            UUID tenantId = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            FormDefinitionDto form = createPublished(tenantId, actor, "form-" + type.toLowerCase(),
                    metadata(type, "TENANT", null, List.of("extra_" + type)),
                    simpleDocument("field_" + type.toLowerCase()));
            FormDefinitionSnapshot snapshot = support.inTenant(tenantId, actor,
                    () -> formDefinitionQueryApi.resolveDefinition(type, null).orElseThrow());
            assertEquals(form.id(), snapshot.formId(), type);
            assertEquals("TENANT", snapshot.scopeLevel(), type);
            assertEquals(1, snapshot.formVersion(), type);
            assertTrue(snapshot.schemaJson().contains("field_" + type.toLowerCase()), type);
            assertTrue(snapshot.systemLockedFields().contains("extra_" + type), type);
            assertFalse(snapshot.systemLockedFields().isEmpty(), type);
        }

        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        FormDefinitionDto v1 = createPublished(tenantId, actor, "lead-versioned",
                metadata("CRM_LEAD", "TENANT", null, List.of("v1_locked")),
                simpleDocument("name"));
        FormDefinitionSnapshot first = support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition("CRM_LEAD", null).orElseThrow());
        assertEquals(1, first.formVersion());

        Map<String, Object> v2Document = new LinkedHashMap<>();
        v2Document.put("items", List.of(
                Map.of("type", "SHORT_TEXT", "ref", "name", "label", "Name"),
                Map.of("type", "EMAIL", "ref", "email", "label", "Email", "system_locked", true)));
        support.inTenant(tenantId, actor, () -> definitions.update(v1.id(),
                new SaveFormRequest("lead-versioned", "Lead v2", null, v2Document,
                        metadata("CRM_LEAD", "TENANT", null, List.of("v2_locked")))));
        FormDefinitionSnapshot second = support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition("CRM_LEAD", null).orElseThrow());
        assertEquals(2, second.formVersion());
        assertTrue(second.schemaJson().contains("email"));
        assertTrue(second.systemLockedFields().containsAll(List.of("v2_locked", "email")));
        assertFalse(second.systemLockedFields().contains("v1_locked"));
    }

    @Test
    @DisplayName("draft/closed/unsupported/missing forms resolve to Optional.empty")
    void returnsEmptyForDraftClosedUnsupportedOrMissing() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        FormDefinitionDto draft = support.inTenant(tenantId, actor, () -> definitions.create(
                new SaveFormRequest("lead-draft", "Draft", null, simpleDocument("name"),
                        metadata("CRM_LEAD", "TENANT", null, List.of("x")))));
        assertTrue(support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition("CRM_LEAD", null)).isEmpty());

        FormDefinitionDto published = createPublished(tenantId, actor, "lead-closed",
                metadata("CRM_LEAD", "TENANT", null, List.of("x")), simpleDocument("name"));
        support.inTenant(tenantId, actor, () -> definitions.close(published.id()));
        assertTrue(support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition("CRM_LEAD", null)).isEmpty());

        assertTrue(support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition("CRM_UNKNOWN", null)).isEmpty());
        assertTrue(support.inTenant(tenantId, actor,
                () -> formDefinitionQueryApi.resolveDefinition(null, null)).isEmpty());
        assertNotNull(draft.id());
    }

    @Test
    @DisplayName("module disabled: resolveDefinition and FormResponseQueryPort fail closed with 403")
    void moduleDisabledFailsClosed() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        createPublished(tenantId, actor, "lead-disabled",
                metadata("CRM_LEAD", "TENANT", null, List.of("x")), simpleDocument("name"));

        TestModuleStatusPort.disable("form");
        try {
            ApiException resolveError = assertThrows(ApiException.class, () -> support.inTenant(
                    tenantId, actor, () -> formDefinitionQueryApi.resolveDefinition("CRM_LEAD", null)));
            assertEquals(403, resolveError.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", resolveError.getCode());
            assertEquals("form", resolveError.getParams().get("module"));

            ApiException responseError = assertThrows(ApiException.class, () -> support.inTenant(
                    tenantId, actor, () -> formResponseQueryPort.findResponse(UUID.randomUUID())));
            assertEquals(403, responseError.getStatusCode());
            assertEquals("MODULE_DISABLED_FOR_TENANT", responseError.getCode());
            assertEquals("form", responseError.getParams().get("module"));
        } finally {
            TestModuleStatusPort.enableAll();
        }
    }

    @Test
    @DisplayName("existing FormResponseQueryPort reads real seeded response rows under tenant context")
    void existingFormResponseQueryPortReadsRealRows() {
        UUID tenantId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        FormDefinitionDto form = createPublished(tenantId, actor, "lead-response",
                metadata("CRM_LEAD", "TENANT", null, List.of("x")), simpleDocument("name"));
        UUID responseId = UUID.randomUUID();
        support.execute(
                "INSERT INTO plg_form_responses (id, tenant_id, form_id, form_version, answers, "
                        + "responder_email, idempotency_key) VALUES (?, ?, ?, ?, CAST(? AS jsonb), ?, ?)",
                responseId, tenantId, form.id(), 1, "{\"name\":\"Acme\"}",
                "customer@example.com", "idem-" + responseId);

        Optional<FormResponseQueryPort.FormResponseView> found = support.inTenant(tenantId, actor,
                () -> formResponseQueryPort.findResponse(responseId));
        assertTrue(found.isPresent());
        assertEquals(responseId, found.get().id());
        assertEquals(form.id(), found.get().formId());
        assertEquals(1, found.get().formVersion());
        assertEquals("SUBMITTED", found.get().status());
        assertEquals("customer@example.com", found.get().responderEmail());
        assertNotNull(found.get().answers());

        PageResult<FormResponseQueryPort.FormResponseView> page = support.inTenant(tenantId, actor,
                () -> formResponseQueryPort.listResponses(form.id(), 0, 20));
        assertEquals(1, page.items().size());
        assertEquals(responseId, page.items().get(0).id());
        assertEquals(1, page.totalItems());
        assertTrue(support.inTenant(tenantId, actor,
                () -> formResponseQueryPort.findResponse(UUID.randomUUID())).isEmpty());
    }

    private FormDefinitionDto createPublished(UUID tenantId, UUID actor, String slug,
                                             Map<String, Object> entityMapping,
                                             Map<String, Object> document) {
        return support.inTenant(tenantId, actor, () -> {
            FormDefinitionDto created = definitions.create(
                    new SaveFormRequest(slug, "Form " + slug, null, document, entityMapping));
            return definitions.publish(created.id(), null, null, null);
        });
    }

    private static Map<String, Object> metadata(String entityType, String scope, UUID branchId,
                                                List<String> lockedFields) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("entity_type", entityType);
        meta.put("scope_level", scope);
        if (branchId != null) {
            meta.put("branch_id", branchId.toString());
        }
        meta.put("system_locked_fields", lockedFields);
        return meta;
    }

    private static Map<String, Object> simpleDocument(String ref) {
        return Map.of("items", List.of(Map.of("type", "SHORT_TEXT", "ref", ref, "label", "Field")));
    }

    private static Map<String, Object> documentWithLocked(String lockedRef) {
        return Map.of("items", List.of(
                Map.of("type", "SHORT_TEXT", "ref", lockedRef, "label", "Locked", "system_locked", true)));
    }
}
