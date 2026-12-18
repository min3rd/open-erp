package com.vn9melody.openerp.core.port;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.plugins.doctpl.data.TypedStatement;
import com.vn9melody.openerp.plugins.doctpl.entity.DoctplTemplatesEntity;
import com.vn9melody.openerp.plugins.office.entity.OfficeDocumentsEntity;
import com.vn9melody.openerp.support.S2IamFixtures;
import com.vn9melody.openerp.support.S2IamTestProfile;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W10 dirty-tracking regression test for {@code document-template}
 * and {@code office-webapp} typed executors (same Quarkus entity enhancement
 * issue fixed for workflow/attendance in W5): reflection-set values on a
 * managed entity must be persisted by update/upsert.
 */
@QuarkusTest
@TestProfile(S2IamTestProfile.class)
class ModuleTypedUpdateDirtyTrackingTest {

    @Inject
    com.vn9melody.openerp.plugins.doctpl.data.TypedQueryExecutor doctplExecutor;

    @Inject
    com.vn9melody.openerp.plugins.office.data.TypedQueryExecutor officeExecutor;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    EntityManager entityManager;

    private Tenant tenant;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        tenant = S2IamFixtures.createTenantTx("w10-dirty-" + suffix);
        tenantModuleService.enableDefaults(tenant.id);
    }

    @AfterEach
    void cleanUp() {
        QuarkusTransaction.requiringNew().run(S2IamFixtures::cleanup);
    }

    @Test
    @DisplayName("doctpl TypedQueryExecutor update/upsert persist reflection fields on real PostgreSQL")
    void doctplTypedUpdateAndUpsertPersist() {
        UUID templateId = UUID.randomUUID();
        String code = "S22TPL_" + suffix.toUpperCase();
        String originalName = "Doctpl Original " + suffix;
        inTenant(() -> entityManager.createNativeQuery(
                "INSERT INTO plg_doctpl_templates (id, tenant_id, template_code, name, module_code, "
                        + "entity_type, scope_level, lang, designer_mode, paper_preset, status) "
                        + "VALUES (?1, ?2, ?3, ?4, 'EMPLOYEE', 'Employee', 'TENANT', 'vi', "
                        + "'VISUAL_PRINT', 'A4', 'ACTIVE')")
                .setParameter(1, templateId)
                .setParameter(2, tenant.id)
                .setParameter(3, code)
                .setParameter(4, originalName)
                .executeUpdate());

        Map<String, Object> match = new LinkedHashMap<>();
        match.put("id", templateId);
        match.put("tenantId", tenant.id);
        String updatedName = "Doctpl Updated " + suffix;
        inTenant(() -> doctplExecutor.execute(tenant.id, TypedStatement.update(
                DoctplTemplatesEntity.class, match, Map.of("name", updatedName))));
        assertEquals(updatedName, templateName(templateId),
                "TypedStatement.update must persist the reflection-applied field");

        String upsertedName = "Doctpl Upserted " + suffix;
        inTenant(() -> doctplExecutor.execute(tenant.id, TypedStatement.upsert(
                DoctplTemplatesEntity.class, match, Map.of("name", upsertedName))));
        assertEquals(upsertedName, templateName(templateId),
                "TypedStatement.upsert must persist the reflection-applied field");
    }

    @Test
    @DisplayName("office TypedQueryExecutor update persists reflection fields on real PostgreSQL")
    void officeTypedUpdatePersists() {
        UUID documentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String originalTitle = "Office Original " + suffix;
        inTenant(() -> entityManager.createNativeQuery(
                "INSERT INTO plg_office_documents (id, tenant_id, title, original_filename, "
                        + "file_extension, doc_type, mime_type, size_bytes, storage_key, "
                        + "checksum_sha256, current_version, status, created_by, updated_by) "
                        + "VALUES (?1, ?2, ?3, 'original.docx', 'docx', 'WORD', "
                        + "'application/octet-stream', 0, '', '', 1, 'ACTIVE', ?4, ?4)")
                .setParameter(1, documentId)
                .setParameter(2, tenant.id)
                .setParameter(3, originalTitle)
                .setParameter(4, userId)
                .executeUpdate());

        Map<String, Object> match = new LinkedHashMap<>();
        match.put("id", documentId);
        match.put("tenantId", tenant.id);
        String updatedTitle = "Office Updated " + suffix;
        inTenant(() -> officeExecutor.execute(tenant.id,
                com.vn9melody.openerp.plugins.office.data.TypedStatement.update(
                        OfficeDocumentsEntity.class, match, Map.of("title", updatedTitle))));
        assertEquals(updatedTitle, officeTitle(documentId),
                "TypedStatement.update must persist the reflection-applied field");
    }

    private String templateName(UUID templateId) {
        return inTenant(() -> String.valueOf(entityManager.createNativeQuery(
                "SELECT name FROM plg_doctpl_templates WHERE id = ?1 AND tenant_id = ?2")
                .setParameter(1, templateId)
                .setParameter(2, tenant.id)
                .getSingleResult()));
    }

    private String officeTitle(UUID documentId) {
        return inTenant(() -> String.valueOf(entityManager.createNativeQuery(
                "SELECT title FROM plg_office_documents WHERE id = ?1 AND tenant_id = ?2")
                .setParameter(1, documentId)
                .setParameter(2, tenant.id)
                .getSingleResult()));
    }

    private <T> T inTenant(TenantGucTransaction.TenantAction<T> action) {
        return TenantJpaContext.withTenant(tenant.id, () -> {
            try {
                return tenantGucTransaction.execute(tenant.id, action);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private void inTenant(Runnable action) {
        inTenant(() -> {
            action.run();
            return null;
        });
    }
}
