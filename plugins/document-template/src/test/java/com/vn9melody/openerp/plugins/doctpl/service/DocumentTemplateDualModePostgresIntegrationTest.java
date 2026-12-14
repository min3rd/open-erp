package com.vn9melody.openerp.plugins.doctpl.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.PagedData;
import com.vn9melody.openerp.plugin.sdk.data.DirectPluginDataAccess;
import com.vn9melody.openerp.plugin.sdk.data.GatewayPluginDataAccess;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataAccessMode;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataAccessRouter;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginDataSettings;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbClient;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbConnectionManager;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbCredentialProvider;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbCredentialPurpose;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbEndpoint;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbErrorCode;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbLimits;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbSessionSettings;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbSettingsStatus;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryRegistry;
import com.vn9melody.openerp.plugin.sdk.data.PluginQueryResult;
import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.data.SecretString;
import com.vn9melody.openerp.plugin.sdk.data.ShadowPluginDataAccess;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.enums.DocumentOutputFormat;
import com.vn9melody.openerp.plugins.doctpl.enums.MailProviderType;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeCardinality;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeJoinType;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeMissingPolicy;
import com.vn9melody.openerp.plugins.doctpl.enums.MergeSourceKind;
import com.vn9melody.openerp.plugins.doctpl.enums.PaperSizePreset;
import com.vn9melody.openerp.plugins.doctpl.enums.QrVerifyStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateDesignerMode;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateScopeLevel;
import com.vn9melody.openerp.plugins.doctpl.enums.TemplateVersionStatus;
import com.vn9melody.openerp.plugins.doctpl.enums.TenantSodMode;
import com.vn9melody.openerp.plugins.doctpl.render.DocumentRenderService;
import com.vn9melody.openerp.plugins.doctpl.render.PdfLayoutEngine;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.postgresql.util.PGobject;

/**
 * TASK-625 / TASK-626 real PostgreSQL 16 integration test for {@code document-template}
 * (Tranche T3): applies real document-template migration ({@code V1.0.0} with RLS),
 * real producer migrations + all 6 Core-managed contract views:
 * <ul>
 *   <li>{@code employee}: {@code api_employee_profile_v} (32 cols, PII A2), {@code api_employee_assignment_v}</li>
 *   <li>{@code form}: {@code api_form_response_v} (11 cols, PII A2), {@code api_form_file_v}</li>
 *   <li>{@code workflow}: {@code api_workflow_instance_v}</li>
 *   <li>{@code org-structure}: {@code api_org_branch_v}</li>
 * </ul>
 * on disposable tenant schemas with least-privilege roles.
 *
 * <p>Proves DIRECT own-schema read/write/{@code queryPage} {@code totalRows},
 * cross-plugin contract view reads + {@code pageThrough} (>200 rows) with base-table
 * 403 denial, SHADOW_READ parity ({@code fallback=0}, {@code mismatch=0}), GATEWAY
 * rollback, and Tenant A/B RLS + schema isolation.</p>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DocumentTemplateDualModePostgresIntegrationTest {

    private static final String HOST = env("OPENERP_PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(env("OPENERP_PG_PORT", "5432"));
    private static final String ADMIN_DB = env("OPENERP_PG_ADMIN_DB", "openerp_dev");
    private static final String ADMIN_USER = env("OPENERP_PG_USER", "openerp");
    private static final String ADMIN_PASSWORD = env("OPENERP_PG_PASSWORD", "openerp_dev_password");
    private static final String PLUGIN_KEY = "document-template";

    private String suffix;
    private String testDb;
    private Path blobTempDir;
    private UUID tenantA;
    private UUID tenantB;
    private UUID makerUserA;
    private UUID checkerUserA;
    private String doctplSchemaA;
    private String doctplSchemaB;
    private String empSchemaA;
    private String empSchemaB;
    private String formSchemaA;
    private String formSchemaB;
    private String wfSchemaA;
    private String wfSchemaB;
    private String orgSchemaA;
    private String orgSchemaB;
    private String appRoleA;
    private String appRoleB;
    private String loginRoleA;
    private String loginRoleB;
    private String password;

    private PluginDataSettings settings;
    private MutableTenantContext tenantContext;
    private PluginDbConnectionManager manager;
    private PluginDbClient dbClient;
    private DirectPluginDataAccess direct;
    private RealPostgresDocTplGateway gwAccess;
    private ShadowPluginDataAccess shadow;
    private PluginDataAccessRouter router;
    private PluginDataClient facade;

    private BlobStore blobStore;
    private FormatterService formatterService;
    private PdfLayoutEngine pdfLayoutEngine;
    private DocumentRenderService renderService;
    private SecretCipher secretCipher;
    private MergeContextService mergeContextService;
    private TemplateRegistryService registryService;
    private DataSourceService dataSourceService;
    private OutputService outputService;
    private SettingsService settingsService;
    private AuditService auditService;

    @BeforeAll
    void provision() throws Exception {
        Class.forName("org.postgresql.Driver");
        try (Connection probe = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD)) {
            assertNotNull(probe);
        } catch (SQLException unavailable) {
            Assumptions.abort("PostgreSQL 16 is not available: " + unavailable.getMessage());
        }

        blobTempDir = Files.createTempDirectory("s21-doctpl-blobs-");
        suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String tail = (suffix + suffix + "0000").substring(0, 12);
        tenantA = UUID.fromString("d7111111-1111-4111-8111-" + tail);
        tenantB = UUID.fromString("d7222222-2222-4222-8222-" + tail);
        makerUserA = UUID.fromString("11111111-d711-4111-8111-" + tail);
        checkerUserA = UUID.fromString("22222222-d711-4111-8111-" + tail);

        doctplSchemaA = DocumentTemplateSqlBuilder.producerSchema(tenantA, PLUGIN_KEY);
        doctplSchemaB = DocumentTemplateSqlBuilder.producerSchema(tenantB, PLUGIN_KEY);
        empSchemaA = DocumentTemplateSqlBuilder.producerSchema(tenantA, "employee");
        empSchemaB = DocumentTemplateSqlBuilder.producerSchema(tenantB, "employee");
        formSchemaA = DocumentTemplateSqlBuilder.producerSchema(tenantA, "form");
        formSchemaB = DocumentTemplateSqlBuilder.producerSchema(tenantB, "form");
        wfSchemaA = DocumentTemplateSqlBuilder.producerSchema(tenantA, "workflow");
        wfSchemaB = DocumentTemplateSqlBuilder.producerSchema(tenantB, "workflow");
        orgSchemaA = DocumentTemplateSqlBuilder.producerSchema(tenantA, "org-structure");
        orgSchemaB = DocumentTemplateSqlBuilder.producerSchema(tenantB, "org-structure");

        testDb = "s21_doctpl_it_" + suffix;
        appRoleA = doctplSchemaA + "_app";
        appRoleB = doctplSchemaB + "_app";
        loginRoleA = "pdb_dt_a_" + suffix;
        loginRoleB = "pdb_dt_b_" + suffix;
        password = "S21DocTpl#" + suffix;

        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + testDb + " WITH (FORCE)");
            st.execute("DROP ROLE IF EXISTS " + appRoleA);
            st.execute("DROP ROLE IF EXISTS " + appRoleB);
            st.execute("CREATE DATABASE " + testDb);
            st.execute("CREATE ROLE " + appRoleA + " NOLOGIN");
            st.execute("CREATE ROLE " + appRoleB + " NOLOGIN");
            st.execute("CREATE ROLE " + loginRoleA + " LOGIN PASSWORD '" + password + "' INHERIT");
            st.execute("CREATE ROLE " + loginRoleB + " LOGIN PASSWORD '" + password + "' INHERIT");
            st.execute("GRANT " + appRoleA + " TO " + loginRoleA);
            st.execute("GRANT " + appRoleB + " TO " + loginRoleB);
            // Mirror Core PluginDbCredentialService: set app.tenant_id GUC on login roles so RLS passes
            st.execute("ALTER ROLE " + loginRoleA + " SET app.tenant_id = '" + tenantA + "'");
            st.execute("ALTER ROLE " + loginRoleB + " SET app.tenant_id = '" + tenantB + "'");
        }

        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD)) {
            installOpPluginTenantFunction(db);
            provisionTenantSchemas(db, doctplSchemaA, empSchemaA, formSchemaA, wfSchemaA, orgSchemaA, appRoleA);
            provisionTenantSchemas(db, doctplSchemaB, empSchemaB, formSchemaB, wfSchemaB, orgSchemaB, appRoleB);
        }
    }

    @AfterAll
    void tearDown() throws Exception {
        if (blobTempDir != null && Files.exists(blobTempDir)) {
            try (var walk = Files.walk(blobTempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                        // best effort
                    }
                });
            }
        }
        if (testDb == null) {
            return;
        }
        try (Connection admin = DriverManager.getConnection(jdbcUrl(ADMIN_DB), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + testDb + " WITH (FORCE)");
            st.execute("DROP ROLE IF EXISTS " + loginRoleA);
            st.execute("DROP ROLE IF EXISTS " + loginRoleB);
            st.execute("DROP ROLE IF EXISTS " + appRoleA);
            st.execute("DROP ROLE IF EXISTS " + appRoleB);
        } catch (SQLException ignored) {
            // best effort
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD);
             Statement st = conn.createStatement()) {
            for (String s : List.of(doctplSchemaA, doctplSchemaB)) {
                for (String t : List.of(
                        "plg_doctpl_approval_logs", "plg_doctpl_template_diffs", "plg_doctpl_email_logs",
                        "plg_doctpl_distribution_ledger", "plg_doctpl_batch_jobs", "plg_doctpl_reprint_overrides",
                        "plg_doctpl_output_revocations", "plg_doctpl_print_counters", "plg_doctpl_output_snapshots",
                        "plg_doctpl_data_sources", "plg_doctpl_runtime_param_bindings", "plg_doctpl_brand_assets",
                        "plg_doctpl_mail_channels", "plg_doctpl_tenant_policies", "plg_doctpl_template_versions",
                        "plg_doctpl_templates")) {
                    st.executeUpdate("DELETE FROM " + s + "." + t);
                }
            }
            for (String s : List.of(empSchemaA, empSchemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_assignments");
                st.executeUpdate("DELETE FROM " + s + ".plg_employee_profiles");
            }
            for (String s : List.of(formSchemaA, formSchemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_form_files");
                st.executeUpdate("DELETE FROM " + s + ".plg_form_responses");
                st.executeUpdate("DELETE FROM " + s + ".plg_form_definitions");
            }
            for (String s : List.of(wfSchemaA, wfSchemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_workflow_instances");
                st.executeUpdate("DELETE FROM " + s + ".plg_workflow_definitions");
            }
            for (String s : List.of(orgSchemaA, orgSchemaB)) {
                st.executeUpdate("DELETE FROM " + s + ".plg_organization_branches");
            }
        }

        tenantContext = new MutableTenantContext(tenantA, makerUserA);
        settings = PluginDataSettings.defaults()
                .mode(PluginDataAccessMode.DIRECT)
                .directEnabled(true)
                .pluginKey(PLUGIN_KEY)
                .tenantId(tenantA)
                .connectionTimeoutMs(3000)
                .poolIdleTimeoutMs(10_000)
                .poolMaxLifetimeMs(60_000)
                .credentialExpirySkewMs(1000);

        PluginDbCredentialProvider provider = new PluginDbCredentialProvider() {
            @Override
            public PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey,
                                                      PluginDbCredentialPurpose purpose) {
                boolean isA = tenantA.equals(tenantId);
                String role = isA ? loginRoleA : loginRoleB;
                String schema = isA ? doctplSchemaA : doctplSchemaB;
                return new PluginDbConnectionDescriptor(
                        "1.0", UUID.randomUUID(), tenantId, PLUGIN_KEY, schema, role, 1,
                        PluginDbSettingsStatus.APPLIED, Instant.now().plusSeconds(3600),
                        new PluginDbEndpoint(HOST, PORT, testDb, "disable", role, SecretString.of(password), null),
                        null,
                        new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000, "openerp:doctpl-it"),
                        new PluginDbLimits(2, 1000, 2000));
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            }
        };

        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings, tenantContext);
        direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        gwAccess = new RealPostgresDocTplGateway(jdbcUrl(testDb), doctplSchemaA, doctplSchemaB,
                tenantA, loginRoleA, loginRoleB, password, tenantContext, settings);
        shadow = new ShadowPluginDataAccess(gwAccess, direct, settings, tenantContext);
        router = new PluginDataAccessRouter(settings, gwAccess, direct, shadow, tenantContext);
        facade = new PluginDataClient(router);

        blobStore = new BlobStore();
        blobStore.storageDir = blobTempDir.toString();
        blobStore.signingSecret = "s21-test-signed-secret";
        blobStore.ttlSeconds = 300;
        blobStore.batchTtlSeconds = 3600;
        blobStore.tenantContext = tenantContext;

        formatterService = new FormatterService();
        pdfLayoutEngine = new PdfLayoutEngine();
        setField(pdfLayoutEngine, "formatters", formatterService);
        String unicodeFont = resolveUnicodeFontPath();
        setField(pdfLayoutEngine, "fontPath", unicodeFont);
        setField(pdfLayoutEngine, "fallbackFontPath", unicodeFont);

        renderService = new DocumentRenderService();
        setField(renderService, "pdfLayoutEngine", pdfLayoutEngine);
        setField(renderService, "formatters", formatterService);

        secretCipher = new SecretCipher();
        secretCipher.secretKey = "s21-test-aes-secret-key-32-chars!";

        mergeContextService = new MergeContextService();
        mergeContextService.client = facade;
        mergeContextService.context = tenantContext;
        mergeContextService.formatters = formatterService;

        registryService = new TemplateRegistryService();
        registryService.client = facade;
        registryService.context = tenantContext;
        registryService.mergeContext = mergeContextService;
        registryService.blobStore = blobStore;

        dataSourceService = new DataSourceService();
        dataSourceService.client = facade;
        dataSourceService.context = tenantContext;
        dataSourceService.mergeContext = mergeContextService;
        dataSourceService.registry = registryService;

        outputService = new OutputService();
        outputService.client = facade;
        outputService.context = tenantContext;
        outputService.registry = registryService;
        outputService.mergeContext = mergeContextService;
        outputService.renderer = renderService;
        outputService.blobStore = blobStore;
        outputService.verifySecret = "s21-test-verify-hmac-secret";

        settingsService = new SettingsService();
        settingsService.client = facade;
        settingsService.context = tenantContext;
        settingsService.cipher = secretCipher;
        settingsService.blobStore = blobStore;
        settingsService.frontendUrl = "https://openerp.9ms.io.vn";
        settingsService.activeApproverCount = 2;

        auditService = new AuditService();
        auditService.client = facade;
        auditService.context = tenantContext;
    }

    @AfterEach
    void closeManager() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void directOwnSchemaCrossPluginContractViewsShadowParityAndGatewayRollback() throws Exception {
        UUID empId = UUID.randomUUID();
        UUID empUserId = UUID.randomUUID();
        UUID formDefId = UUID.randomUUID();
        UUID formRespId = UUID.randomUUID();
        UUID formFileId = UUID.randomUUID();
        UUID wfDefId = UUID.randomUUID();
        UUID wfInstId = UUID.randomUUID();
        UUID primaryBranchId = UUID.randomUUID();

        // Seed all 4 producer schemas in Tenant A (including 205 branches to prove pageThrough >200)
        seedProducersForTenantA(empId, empUserId, primaryBranchId, formDefId, formRespId, formFileId,
                wfDefId, wfInstId);

        // 1. DIRECT mode: own-schema lifecycle + cross-plugin merge context + render + verify + settings + audit
        settings.mode(PluginDataAccessMode.DIRECT);

        DocumentTemplateDtos.TemplateDetailDto created = registryService.create(
                new DocumentTemplateDtos.CreateTemplateRequest(
                        "HR_CONTRACT_S21",
                        "Hop dong lao dong S21",
                        "employee",
                        "Employee",
                        formDefId,
                        TemplateScopeLevel.TENANT,
                        null,
                        "vi",
                        TemplateDesignerMode.VISUAL_PRINT,
                        PaperSizePreset.A4));
        assertNotNull(created);
        UUID templateId = created.summary().templateId();
        UUID versionId = created.versions().get(0).versionId();
        assertEquals(TemplateVersionStatus.DRAFT, created.versions().get(0).versionStatus());

        // Bind cross-plugin data sources: employee.get (PII), employee.assignment.list,
        // org-structure.branch.list (205 rows -> pageThrough!), form.response.get (PII), form.file.get
        dataSourceService.create(templateId, versionId, new DocumentTemplateDtos.DataSourceBindingDto(
                "employee", MergeSourceKind.ENTITY, "employee", "Employee", "employee.get", 1, null,
                MergeCardinality.ONE, MergeJoinType.LEFT, List.of(), Map.of(), null, List.of(),
                10, 5000, true, MergeMissingPolicy.EMPTY, null, 0));
        dataSourceService.create(templateId, versionId, new DocumentTemplateDtos.DataSourceBindingDto(
                "employee_assignments", MergeSourceKind.ENTITY, "employee", "EmployeeAssignment",
                "employee.assignment.list", 1, null, MergeCardinality.MANY, MergeJoinType.LEFT,
                List.of(), Map.of(), null, List.of(), 50, 5000, false, MergeMissingPolicy.EMPTY, null, 0));
        dataSourceService.create(templateId, versionId, new DocumentTemplateDtos.DataSourceBindingDto(
                "branch", MergeSourceKind.ENTITY, "org-structure", "Branch",
                "org-structure.branch.list", 1, null, MergeCardinality.MANY, MergeJoinType.LEFT,
                List.of(), Map.of(), null, List.of(), 250, 5000, false, MergeMissingPolicy.EMPTY, null, 0));
        dataSourceService.create(templateId, versionId, new DocumentTemplateDtos.DataSourceBindingDto(
                "form_response", MergeSourceKind.FORM, "form", "FormResponse",
                "form.response.get", 1, null, MergeCardinality.ONE, MergeJoinType.LEFT,
                List.of(), Map.of(), null, List.of(), 10, 5000, false, MergeMissingPolicy.EMPTY, null, 0));
        dataSourceService.create(templateId, versionId, new DocumentTemplateDtos.DataSourceBindingDto(
                "form_files", MergeSourceKind.FORM, "form", "FormFile",
                "form.file.get", 1, null, MergeCardinality.MANY, MergeJoinType.LEFT,
                List.of(), Map.of(), null, List.of(), 50, 5000, false, MergeMissingPolicy.EMPTY, null, 0));

        List<DocumentTemplateDtos.MergeDataSourceDescriptorDto> boundSources =
                dataSourceService.list(templateId, versionId);
        assertEquals(5, boundSources.size());

        DocumentTemplateDtos.DataSourceExecutionPlanDto plan = dataSourceService.validate(versionId);
        assertTrue(plan.valid());

        // Submit & approve version (different checker user to satisfy SoD)
        registryService.submit(templateId, versionId, "Submit S21 contract template");
        tenantContext.use(tenantA, checkerUserA);
        DocumentTemplateDtos.ApprovalActionDto approved = registryService.decideVersion(
                versionId, "APPROVE", "Approved by checker");
        assertEquals("APPROVE", approved.action());
        tenantContext.use(tenantA, makerUserA);

        // Verify MergeContextService pulls real cross-plugin data through contract views + pageThrough
        Map<String, Object> tplRow = registryService.loadTemplate(templateId);
        Map<String, Object> verRow = registryService.loadVersion(versionId);
        MergeContextService.MergeContext merged = mergeContextService.buildContext(
                tplRow, verRow, mergeContextService.loadSources(versionId), empId, null, null, false);
        JsonNode ctx = merged.context();
        assertEquals("Nguyen Van An", ctx.path("employee").path("full_name").asText());
        assertEquals("079092001234", ctx.path("employee").path("national_id").asText());
        assertEquals("8012345678", ctx.path("employee").path("tax_code").asText());
        assertEquals(1, ctx.path("employee_assignments").size());
        assertEquals("Senior Engineer", ctx.path("employee_assignments").get(0).path("job_title").asText());
        // 205 branches proves pageThrough fetched page 0 (200) + page 1 (5) without size=100 truncation!
        assertEquals(205, ctx.path("branch").size(),
                "MergeContextService must pageThrough all 205 branches from api_org_branch_v");

        // Form response & form file contract views resolved by their own recordId via buildContext
        MergeContextService.MergeContext formRespCtx = mergeContextService.buildContext(
                tplRow, verRow, mergeContextService.loadSources(versionId), formRespId, null, null, false);
        assertEquals("responder@example.com",
                formRespCtx.context().path("form_response").path("responder_email").asText());
        MergeContextService.MergeContext formFileCtx = mergeContextService.buildContext(
                tplRow, verRow, mergeContextService.loadSources(versionId), formFileId, null, null, false);
        assertEquals(1, formFileCtx.context().path("form_files").size());
        assertEquals("signed_id_card.pdf",
                formFileCtx.context().path("form_files").get(0).path("original_name").asText());

        // Verify workflow contract view api_workflow_instance_v directly as well (6th contract view)
        PluginQueryResult wfRes = facade.query("instance.list",
                DocumentTemplateSqlBuilder.build("instance.list", Map.of("status", "COMPLETED"), tenantA),
                Map.of("status", "COMPLETED"));
        assertEquals(1, wfRes.rows().size());
        assertEquals(wfInstId.toString(), String.valueOf(wfRes.rows().get(0).get("id")));
        assertEquals("APPROVED", String.valueOf(wfRes.rows().get(0).get("outcome")));

        // Verify queryPage countSql reports exact totalRows on paged SQL
        PluginQueryResult branchPage0Res = facade.query("org-structure.branch.list",
                DocumentTemplateSqlBuilder.build("org-structure.branch.list", Map.of("page", 0, "size", 50), tenantA),
                Map.of("page", 0, "size", 50));
        assertEquals(50, branchPage0Res.rows().size());
        assertEquals(205L, branchPage0Res.totalRows(), "queryPage countSql must report totalRows=205");

        // Render HTML + PDF outputs in DIRECT mode, verify paging, QR verify, revoke, reprint
        OutputService.RenderOutcome htmlOut = outputService.render(new DocumentTemplateDtos.RenderDocumentRequest(
                "Employee", empId, null, templateId, null, "vi",
                DocumentOutputFormat.HTML, "PRINT", null, "idem-html-1"), false);
        assertNotNull(htmlOut.snapshot());
        assertTrue(htmlOut.snapshot().officialOriginal());
        assertEquals(0, htmlOut.snapshot().copyNumber());
        assertTrue(new String(htmlOut.bytes(), StandardCharsets.UTF_8).contains("HOP DONG LAO DONG S21"));

        OutputService.RenderOutcome pdfOut = outputService.render(new DocumentTemplateDtos.RenderDocumentRequest(
                "Employee", empId, null, templateId, null, "vi",
                DocumentOutputFormat.PDF, "EXPORT", null, "idem-pdf-1"), false);
        assertNotNull(pdfOut.snapshot());
        assertTrue(pdfOut.bytes().length > 100);

        PagedData<DocumentTemplateDtos.OutputSnapshotDto> snapPage = outputService.list(
                "Employee", empId, null, null, 0, 1);
        assertEquals(1, snapPage.getItems().size());
        assertEquals(2L, snapPage.getTotalItems());
        assertEquals(2, snapPage.getTotalPages());

        // Direct queryPage countSql check on own-schema table plg_doctpl_output_snapshots
        PluginQueryResult ownPageRes = facade.query("doctpl.output.list",
                DocumentTemplateSqlBuilder.build("doctpl.output.list", Map.of("page", 0, "size", 1), tenantA),
                Map.of("page", 0, "size", 1));
        assertEquals(1, ownPageRes.rows().size());
        assertEquals(2L, ownPageRes.totalRows(), "own-schema queryPage countSql must report totalRows=2");

        Map<String, Object> htmlSnapshotRow = outputService.loadSnapshot(htmlOut.snapshot().snapshotId());
        String qrToken = outputService.issueVerifyToken(
                htmlOut.snapshot().snapshotId(), String.valueOf(htmlSnapshotRow.get("source_fingerprint_sha256")));
        DocumentTemplateDtos.QrVerifyResultDto qrValid = outputService.verify(qrToken);
        assertEquals(QrVerifyStatus.VALID, qrValid.status());

        outputService.revoke(htmlOut.snapshot().snapshotId(), "Superseded");
        DocumentTemplateDtos.QrVerifyResultDto qrRevoked = outputService.verify(qrToken);
        assertEquals(QrVerifyStatus.REVOKED, qrRevoked.status());

        DocumentTemplateDtos.ReprintOverrideDto reprintReq = outputService.requestReprint(
                new DocumentTemplateDtos.ReprintOverrideRequest(
                        "Employee", empId, "HR_CONTRACT_S21", "Damaged print"));
        tenantContext.use(tenantA, checkerUserA);
        DocumentTemplateDtos.ApprovalActionDto reprintApproved = outputService.decideReprint(
                reprintReq.id(), "APPROVE", "Reprint allowed");
        assertEquals("APPROVE", reprintApproved.action());
        tenantContext.use(tenantA, makerUserA);

        // Settings & Audit in DIRECT mode
        DocumentTemplateDtos.TenantPolicyDto policy = settingsService.updatePolicy(
                new DocumentTemplateDtos.UpdateTenantPolicyRequest(TenantSodMode.ENFORCED, null, true));
        assertEquals(TenantSodMode.ENFORCED, policy.sodMode());

        DocumentTemplateDtos.MailChannelDto mail = settingsService.saveMailChannel(null,
                new DocumentTemplateDtos.MailChannelRequest(
                        TemplateScopeLevel.TENANT, null, MailProviderType.SMTP,
                        "smtp.example.local", 587, true, "mailer", "secret-pass",
                        null, null, "OpenERP HR", "hr@example.local"));
        assertEquals(false, mail.hasSecret());
        assertEquals("hr@example.local", mail.senderEmail());
        assertEquals(1, settingsService.mailChannels().size());

        DocumentTemplateDtos.BrandAssetDto asset = settingsService.uploadBrandAsset(
                "LOGO", "TENANT", null, "company-logo.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A});
        assertNotNull(asset.id());
        assertEquals(1, settingsService.brandAssets().size());

        DocumentTemplateDtos.RuntimeParamBindingDto binding = settingsService.saveParamBinding(
                new DocumentTemplateDtos.RuntimeParamBindingRequest(
                        "HR_CONTRACT_S21", "Employee", TemplateScopeLevel.TENANT, null,
                        formDefId, 1, null, true));
        assertNotNull(binding.id());
        assertEquals(1, settingsService.paramBindings().size());

        PagedData<DocumentTemplateDtos.AuditLineageItemDto> lineage = auditService.lineage(
                "Employee", empId, null, null, 0, 20);
        assertTrue(lineage.getTotalItems() >= 2L);

        assertEquals(0, gwAccess.calls.get(), "DIRECT mode must never call the legacy gateway");

        // 2. SHADOW_READ parity: own-schema + ALL 6 cross-plugin contract views => fallback=0, mismatch=0
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        long fallbackBefore = shadow.fallbackCount();
        long mismatchBefore = shadow.mismatchCount();

        assertEquals(1L, registryService.list(null, null, null, null, null, null, null, 0, 20).getTotalItems());
        assertEquals(5, dataSourceService.list(templateId, versionId).size());
        assertEquals(2L, outputService.list("Employee", empId, null, null, 0, 20).getTotalItems());
        assertEquals(1, settingsService.mailChannels().size());
        assertTrue(auditService.lineage("Employee", empId, null, null, 0, 20).getTotalItems() >= 2L);

        // All 6 cross-plugin contract views under SHADOW_READ
        Map<String, Object> empParams = Map.of("id", empId);
        assertEquals(1, facade.query("employee.get",
                DocumentTemplateSqlBuilder.build("employee.get", empParams, tenantA), empParams).rows().size());
        Map<String, Object> assignParams = Map.of("employee_id", empId);
        assertEquals(1, facade.query("employee.assignment.list",
                DocumentTemplateSqlBuilder.build("employee.assignment.list", assignParams, tenantA),
                assignParams).rows().size());
        Map<String, Object> respParams = Map.of("id", formRespId);
        assertEquals(1, facade.query("form.response.get",
                DocumentTemplateSqlBuilder.build("form.response.get", respParams, tenantA),
                respParams).rows().size());
        Map<String, Object> fileParams = Map.of("response_id", formRespId);
        assertEquals(1, facade.query("form.file.get",
                DocumentTemplateSqlBuilder.build("form.file.get", fileParams, tenantA),
                fileParams).rows().size());
        Map<String, Object> wfParams = Map.of("status", "COMPLETED");
        assertEquals(1, facade.query("instance.list",
                DocumentTemplateSqlBuilder.build("instance.list", wfParams, tenantA), wfParams).rows().size());
        Map<String, Object> branchPage0 = Map.of("page", 0, "size", 200);
        assertEquals(200, facade.query("org-structure.branch.list",
                DocumentTemplateSqlBuilder.build("org-structure.branch.list", branchPage0, tenantA),
                branchPage0).rows().size());

        assertEquals(fallbackBefore, shadow.fallbackCount(),
                "SHADOW_READ fallback count must remain 0");
        assertEquals(mismatchBefore, shadow.mismatchCount(),
                "SHADOW_READ mismatch count must remain 0");
        assertTrue(gwAccess.calls.get() >= 11, "SHADOW_READ must execute gateway as primary");

        // 3. GATEWAY rollback: flipping accessMode back to GATEWAY works with zero code changes
        settings.mode(PluginDataAccessMode.GATEWAY);
        int beforeGw = gwAccess.calls.get();
        PagedData<DocumentTemplateDtos.TemplateSummaryDto> gwList = registryService.list(
                null, null, null, null, null, null, null, 0, 20);
        assertEquals(1L, gwList.getTotalItems());
        assertEquals("HR_CONTRACT_S21", gwList.getItems().get(0).templateCode());
        assertTrue(gwAccess.calls.get() > beforeGw);
    }

    @Test
    void tenantIsolationAndProducerBaseTablesDenied403() {
        settings.mode(PluginDataAccessMode.DIRECT);

        // Direct SELECT against ALL 6 producer base tables must fail with 403 PLUGIN_DB_PERMISSION_DENIED
        List<String> forbiddenTables = List.of(
                empSchemaA + ".plg_employee_profiles",
                empSchemaA + ".plg_employee_assignments",
                formSchemaA + ".plg_form_responses",
                formSchemaA + ".plg_form_files",
                wfSchemaA + ".plg_workflow_instances",
                orgSchemaA + ".plg_organization_branches");
        for (String table : forbiddenTables) {
            ApiException denied = assertThrows(ApiException.class,
                    () -> dbClient.query("SELECT id FROM " + table, rs -> rs.getString(1)));
            assertEquals(403, denied.getHttpStatus(), "Base table must be denied with 403: " + table);
            assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, denied.getErrorCode(),
                    "Error code must be PLUGIN_DB_PERMISSION_DENIED for: " + table);
        }

        // Switch to Tenant B: 0 own-schema rows, 0 cross-plugin rows from Tenant A, 403 on Tenant A schema
        tenantContext.use(tenantB, makerUserA);
        assertEquals(0L, registryService.list(null, null, null, null, null, null, null, 0, 20).getTotalItems());
        assertEquals(0L, outputService.list(null, null, null, null, 0, 20).getTotalItems());
        assertEquals(0, facade.query("employee.list",
                DocumentTemplateSqlBuilder.build("employee.list", Map.of(), tenantB), Map.of()).rows().size());
        assertEquals(0, facade.query("employee.assignment.list",
                DocumentTemplateSqlBuilder.build("employee.assignment.list", Map.of(), tenantB), Map.of())
                .rows().size());
        assertEquals(0, facade.query("form.response.list",
                DocumentTemplateSqlBuilder.build("form.response.list", Map.of(), tenantB), Map.of())
                .rows().size());
        assertEquals(0, facade.query("form.file.list",
                DocumentTemplateSqlBuilder.build("form.file.list", Map.of(), tenantB), Map.of()).rows().size());
        assertEquals(0, facade.query("instance.list",
                DocumentTemplateSqlBuilder.build("instance.list", Map.of(), tenantB), Map.of()).rows().size());
        assertEquals(0, facade.query("org-structure.branch.list",
                DocumentTemplateSqlBuilder.build("org-structure.branch.list", Map.of(), tenantB), Map.of())
                .rows().size());

        ApiException crossTenant = assertThrows(ApiException.class,
                () -> dbClient.query("SELECT id FROM " + doctplSchemaA + ".plg_doctpl_templates",
                        rs -> rs.getString(1)));
        assertEquals(403, crossTenant.getHttpStatus());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, crossTenant.getErrorCode());
    }

    // ------------------------------------------------------------------ seeding

    private void seedProducersForTenantA(UUID empId, UUID empUserId, UUID primaryBranchId,
                                         UUID formDefId, UUID formRespId, UUID formFileId,
                                         UUID wfDefId, UUID wfInstId) throws Exception {
        try (Connection db = DriverManager.getConnection(jdbcUrl(testDb), ADMIN_USER, ADMIN_PASSWORD)) {
            // 1. Seed 205 org branches (tests pageThrough > 200 rows)
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO " + orgSchemaA + ".plg_organization_branches "
                            + "(id, tenant_id, code, name, phone, address, is_default, status) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE')")) {
                for (int i = 0; i < 205; i++) {
                    UUID bid = (i == 0) ? primaryBranchId : UUID.randomUUID();
                    ps.setObject(1, bid);
                    ps.setObject(2, tenantA);
                    ps.setString(3, String.format("BR-%03d", i + 1));
                    ps.setString(4, "Branch " + (i + 1));
                    ps.setString(5, "028-3800-" + String.format("%04d", i));
                    ps.setString(6, "Address " + (i + 1));
                    ps.setBoolean(7, i == 0);
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            // 2. Seed employee profile (with PII fields allowed by CONF 1.3 A2) & assignment
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO " + empSchemaA + ".plg_employee_profiles "
                            + "(id, tenant_id, employee_code, user_id, status, employee_type, full_name, "
                            + " date_of_birth, gender, nationality, marital_status, national_id, "
                            + " tax_code, personal_email, work_email, phone, current_address) "
                            + "VALUES (?, ?, 'EMP-S21-01', ?, 'ACTIVE', 'EMPLOYEE', 'Nguyen Van An', "
                            + " DATE '1992-05-15', 'MALE', 'VN', 'SINGLE', '079092001234', "
                            + " '8012345678', 'an.personal@example.com', 'an.work@example.com', "
                            + " '0901234567', '123 Le Loi, Q1')")) {
                ps.setObject(1, empId);
                ps.setObject(2, tenantA);
                ps.setObject(3, empUserId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO " + empSchemaA + ".plg_employee_assignments "
                            + "(id, tenant_id, employee_id, branch_id, department_id, job_title, is_primary, valid_from, status) "
                            + "VALUES (?, ?, ?, ?, ?, 'Senior Engineer', true, ?, 'ACTIVE')")) {
                ps.setObject(1, UUID.randomUUID());
                ps.setObject(2, tenantA);
                ps.setObject(3, empId);
                ps.setObject(4, primaryBranchId);
                ps.setObject(5, UUID.randomUUID());
                ps.setObject(6, LocalDate.of(2025, 1, 1));
                ps.executeUpdate();
            }

            // 3. Seed form definition, response (PII responder_email + answers), and file
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO " + formSchemaA + ".plg_form_definitions "
                            + "(id, tenant_id, slug, title_text, document, publish_status) "
                            + "VALUES (?, ?, 'hr-onboarding', 'HR Onboarding', '{}'::jsonb, 'PUBLISHED')")) {
                ps.setObject(1, formDefId);
                ps.setObject(2, tenantA);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO " + formSchemaA + ".plg_form_responses "
                            + "(id, tenant_id, form_id, form_version, answers, responder_email, "
                            + " submitted_by_user_id, entity_write_status, idempotency_key, status) "
                            + "VALUES (?, ?, ?, 1, '{\"salary\": 25000000}'::jsonb, 'responder@example.com', "
                            + " ?, 'OK', 'idem-form-1', 'SUBMITTED')")) {
                ps.setObject(1, formRespId);
                ps.setObject(2, tenantA);
                ps.setObject(3, formDefId);
                ps.setObject(4, empUserId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO " + formSchemaA + ".plg_form_files "
                            + "(id, tenant_id, form_id, response_id, storage_key, original_name, "
                            + " content_type, size_bytes, scan_status) "
                            + "VALUES (?, ?, ?, ?, 'tenant/form/id.pdf', 'signed_id_card.pdf', "
                            + " 'application/pdf', 20480, 'CLEAN')")) {
                ps.setObject(1, formFileId);
                ps.setObject(2, tenantA);
                ps.setObject(3, formDefId);
                ps.setObject(4, formRespId);
                ps.executeUpdate();
            }

            // 4. Seed workflow definition & instance
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO " + wfSchemaA + ".plg_workflow_definitions "
                            + "(id, tenant_id, key, version, status, document) "
                            + "VALUES (?, ?, 'contract-approval', 1, 'PUBLISHED', '{}'::jsonb)")) {
                ps.setObject(1, wfDefId);
                ps.setObject(2, tenantA);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO " + wfSchemaA + ".plg_workflow_instances "
                            + "(id, tenant_id, definition_id, definition_version, status, outcome, "
                            + " trigger_type, source_ref, idempotency_key, initiated_by, completed_at) "
                            + "VALUES (?, ?, ?, 1, 'COMPLETED', 'APPROVED', 'MANUAL', "
                            + " '{\"aggregate_id\": \"emp-1\"}'::jsonb, 'idem-wf-1', ?, NOW())")) {
                ps.setObject(1, wfInstId);
                ps.setObject(2, tenantA);
                ps.setObject(3, wfDefId);
                ps.setObject(4, makerUserA);
                ps.executeUpdate();
            }
        }
    }

    // ------------------------------------------------------------------ provisioning

    private void installOpPluginTenantFunction(Connection db) throws SQLException {
        try (Statement st = db.createStatement()) {
            st.execute("GRANT CONNECT ON DATABASE " + testDb + " TO " + loginRoleA + ", " + loginRoleB);
            st.execute("CREATE TABLE public.test_role_binding ("
                    + "role_name TEXT PRIMARY KEY, "
                    + "tenant_id UUID NOT NULL)");
            st.execute("INSERT INTO public.test_role_binding (role_name, tenant_id) VALUES "
                    + "('" + loginRoleA + "', '" + tenantA + "'), "
                    + "('" + loginRoleB + "', '" + tenantB + "')");
            st.execute("CREATE OR REPLACE FUNCTION public.op_plugin_tenant() RETURNS uuid "
                    + "LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog, public AS $$ "
                    + "SELECT b.tenant_id FROM public.test_role_binding b WHERE b.role_name = session_user::text "
                    + "$$");
            st.execute("REVOKE ALL ON public.test_role_binding FROM PUBLIC");
            st.execute("GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO " + loginRoleA + ", " + loginRoleB);
        }
    }

    private void provisionTenantSchemas(Connection db, String dtSchema, String empSchema, String formSchema,
                                        String wfSchema, String orgSchema, String appRole) throws Exception {
        // 1. Own schema: document-template V1.0.0 (RLS enabled on all tables)
        try (Statement st = db.createStatement()) {
            st.execute("CREATE SCHEMA " + dtSchema);
            st.execute("REVOKE ALL ON SCHEMA " + dtSchema + " FROM PUBLIC");
            st.execute("SET search_path TO " + dtSchema + ", public");
            st.execute(readMigration("document-template", "V1.0.0__document_template_schema.sql"));
            st.execute("GRANT USAGE ON SCHEMA " + dtSchema + " TO " + appRole);
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + dtSchema + " TO " + appRole);
        }

        // 2. Producer: employee + api_employee_profile_v (32 cols) + api_employee_assignment_v (11 cols)
        try (Statement st = db.createStatement()) {
            st.execute("CREATE SCHEMA " + empSchema);
            st.execute("REVOKE ALL ON SCHEMA " + empSchema + " FROM PUBLIC");
            st.execute("SET search_path TO " + empSchema + ", public");
            st.execute(readMigration("employee", "V1.0.0__employee_schema.sql"));
            st.execute(readMigration("employee", "V1.0.1__employee_offboarding.sql"));
            st.execute("CREATE VIEW " + empSchema + ".api_employee_profile_v WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.employee_code, s.user_id, s.status, s.employee_type, s.full_name, "
                    + "s.date_of_birth, s.gender, s.nationality, s.marital_status, s.national_id, "
                    + "s.national_id_issue_date, s.national_id_issue_place, s.tax_code, s.social_insurance_no, "
                    + "s.health_insurance_no, s.personal_email, s.work_email, s.phone, s.current_address, "
                    + "s.permanent_address, s.emergency_contact_name, s.emergency_contact_relationship, "
                    + "s.emergency_contact_phone, s.education_level, s.school, s.major, s.graduation_year, "
                    + "s.exit_date, s.exit_reason, s.created_at, s.updated_at "
                    + "FROM " + empSchema + ".plg_employee_profiles s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("CREATE VIEW " + empSchema + ".api_employee_assignment_v WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.employee_id, s.branch_id, s.department_id, s.job_title, "
                    + "s.manager_employee_id, s.is_primary, s.valid_from, s.valid_to, s.status, s.updated_at "
                    + "FROM " + empSchema + ".plg_employee_assignments s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("REVOKE ALL ON ALL TABLES IN SCHEMA " + empSchema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + empSchema + " TO " + appRole);
            st.execute("GRANT SELECT ON " + empSchema + ".api_employee_profile_v, "
                    + empSchema + ".api_employee_assignment_v TO " + appRole);
        }

        // 3. Producer: form + api_form_response_v (11 cols) + api_form_file_v (9 cols)
        try (Statement st = db.createStatement()) {
            st.execute("CREATE SCHEMA " + formSchema);
            st.execute("REVOKE ALL ON SCHEMA " + formSchema + " FROM PUBLIC");
            st.execute("SET search_path TO " + formSchema + ", public");
            st.execute(readMigration("form", "V1.0.0__form_schema.sql"));
            st.execute(readMigration("form", "V1.1.0__form_entity_write_async.sql"));
            st.execute("CREATE VIEW " + formSchema + ".api_form_response_v WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.form_id, s.form_version, s.status, s.responder_email, "
                    + "s.submitted_by_user_id, s.submitted_at, s.answers, s.entity_write_status, "
                    + "s.entity_write_error, s.entity_write_event_id "
                    + "FROM " + formSchema + ".plg_form_responses s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("CREATE VIEW " + formSchema + ".api_form_file_v WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.form_id, s.response_id, s.storage_key, s.original_name, "
                    + "s.content_type, s.size_bytes, s.scan_status, s.created_at "
                    + "FROM " + formSchema + ".plg_form_files s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("REVOKE ALL ON ALL TABLES IN SCHEMA " + formSchema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + formSchema + " TO " + appRole);
            st.execute("GRANT SELECT ON " + formSchema + ".api_form_response_v, "
                    + formSchema + ".api_form_file_v TO " + appRole);
        }

        // 4. Producer: workflow + api_workflow_instance_v (10 cols)
        try (Statement st = db.createStatement()) {
            st.execute("CREATE SCHEMA " + wfSchema);
            st.execute("REVOKE ALL ON SCHEMA " + wfSchema + " FROM PUBLIC");
            st.execute("SET search_path TO " + wfSchema + ", public");
            st.execute(readMigration("workflow", "V1.0.0__workflow_schema.sql"));
            st.execute("CREATE VIEW " + wfSchema + ".api_workflow_instance_v WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.definition_id, s.definition_version, s.status, s.outcome, "
                    + "s.trigger_type, s.source_ref, s.initiated_by, s.created_at, s.completed_at "
                    + "FROM " + wfSchema + ".plg_workflow_instances s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("REVOKE ALL ON ALL TABLES IN SCHEMA " + wfSchema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + wfSchema + " TO " + appRole);
            st.execute("GRANT SELECT ON " + wfSchema + ".api_workflow_instance_v TO " + appRole);
        }

        // 5. Producer: org-structure + api_org_branch_v (9 cols)
        try (Statement st = db.createStatement()) {
            st.execute("CREATE SCHEMA " + orgSchema);
            st.execute("REVOKE ALL ON SCHEMA " + orgSchema + " FROM PUBLIC");
            st.execute("SET search_path TO " + orgSchema + ", public");
            st.execute(readMigration("organization", "V1.0.0__initial_schema.sql"));
            st.execute("CREATE VIEW " + orgSchema + ".api_org_branch_v WITH (security_barrier = true) AS "
                    + "SELECT s.id, s.code, s.name, s.phone, s.address, s.is_default, s.status, "
                    + "s.created_at, s.updated_at "
                    + "FROM " + orgSchema + ".plg_organization_branches s "
                    + "WHERE s.tenant_id = public.op_plugin_tenant()");
            st.execute("REVOKE ALL ON ALL TABLES IN SCHEMA " + orgSchema + " FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA " + orgSchema + " TO " + appRole);
            st.execute("GRANT SELECT ON " + orgSchema + ".api_org_branch_v TO " + appRole);
        }
    }

    private static Path resolveRepoRoot() {
        Path cur = Path.of("").toAbsolutePath();
        while (cur != null && !Files.isDirectory(cur.resolve("plugins"))) {
            cur = cur.getParent();
        }
        if (cur == null) {
            throw new IllegalStateException("Cannot locate repo root containing plugins/");
        }
        return cur;
    }

    private static String readMigration(String pluginDir, String fileName) throws Exception {
        Path p = resolveRepoRoot().resolve("plugins").resolve(pluginDir).resolve("migrations").resolve(fileName);
        return Files.readString(p, StandardCharsets.UTF_8);
    }

    private static String jdbcUrl(String db) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + db;
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String resolveUnicodeFontPath() {
        for (String candidate : List.of(
                "C:\\Windows\\Fonts\\arial.ttf",
                "C:\\Windows\\Fonts\\segoeui.ttf",
                "/usr/share/fonts/dejavu/DejaVuSans.ttf",
                "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")) {
            if (Files.isRegularFile(Path.of(candidate))) {
                return candidate;
            }
        }
        return "";
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        var f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }

    /**
     * Real-PostgreSQL gateway stand-in executing the exact SQL over the tenant's
     * least-privilege role so SHADOW_READ parity and GATEWAY rollback are proven
     * against live PG16 rows without H2 or mocked data.
     */
    private static final class RealPostgresDocTplGateway extends GatewayPluginDataAccess {
        private final String jdbcUrl;
        private final String schemaA;
        private final String schemaB;
        private final UUID tenantA;
        private final String loginRoleA;
        private final String loginRoleB;
        private final String password;
        private final MutableTenantContext ctx;
        final AtomicInteger calls = new AtomicInteger();

        RealPostgresDocTplGateway(String jdbcUrl, String schemaA, String schemaB,
                                  UUID tenantA, String loginRoleA, String loginRoleB, String password,
                                  MutableTenantContext ctx, PluginDataSettings settings) {
            super(null, settings);
            this.jdbcUrl = jdbcUrl;
            this.schemaA = schemaA;
            this.schemaB = schemaB;
            this.tenantA = tenantA;
            this.loginRoleA = loginRoleA;
            this.loginRoleB = loginRoleB;
            this.password = password;
            this.ctx = ctx;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary,
                                       String idempotencyKey) {
            calls.incrementAndGet();
            return runSql(DocumentTemplateSqlBuilder.build(queryId, params, ctx.tenantId()));
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                       boolean primary) {
            return query(queryId, gatewayParams, primary, null);
        }

        @Override
        public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
            calls.incrementAndGet();
            return runSql(DocumentTemplateSqlBuilder.build(queryId, gatewayParams, ctx.tenantId()));
        }

        private PluginQueryResult runSql(PluginSqlQuery sql) {
            boolean isA = tenantA.equals(ctx.tenantId());
            String schema = isA ? schemaA : schemaB;
            String role = isA ? loginRoleA : loginRoleB;
            try (Connection conn = DriverManager.getConnection(jdbcUrl, role, password)) {
                try (Statement st = conn.createStatement()) {
                    st.execute("SET search_path TO " + schema + ", pg_catalog");
                }
                List<Map<String, Object>> rows = executeRows(conn, sql.sql(), sql.args());
                long total = rows.size();
                if (sql.hasCountSql()) {
                    List<Map<String, Object>> countRows = executeRows(conn, sql.countSql(), sql.countArgs());
                    if (!countRows.isEmpty()) {
                        total = ((Number) countRows.get(0).values().iterator().next()).longValue();
                    }
                }
                return new PluginQueryResult(rows, total, rows.size());
            } catch (SQLException e) {
                throw new RuntimeException("Gateway PG error: " + e.getMessage(), e);
            }
        }

        private static List<Map<String, Object>> executeRows(Connection conn, String sql, List<Object> args)
                throws SQLException {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < args.size(); i++) {
                    Object value = args.get(i);
                    if (value == null) {
                        ps.setNull(i + 1, java.sql.Types.NULL);
                    } else if (value instanceof Instant inst) {
                        ps.setTimestamp(i + 1, Timestamp.from(inst));
                    } else if (value instanceof OffsetDateTime odt) {
                        ps.setTimestamp(i + 1, Timestamp.from(odt.toInstant()));
                    } else {
                        ps.setObject(i + 1, value);
                    }
                }
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    List<Map<String, Object>> rows = new ArrayList<>();
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        for (int c = 1; c <= meta.getColumnCount(); c++) {
                            row.put(meta.getColumnLabel(c), normalize(rs.getObject(c)));
                        }
                        rows.add(row);
                    }
                    return rows;
                }
            }
        }

        private static Object normalize(Object v) throws SQLException {
            if (v == null) return null;
            if (v instanceof Timestamp ts) return ts.toInstant().toString();
            if (v instanceof OffsetDateTime odt) return odt.toInstant().toString();
            if (v instanceof LocalDateTime ldt) return ldt.toInstant(ZoneOffset.UTC).toString();
            if (v instanceof LocalDate ld) return ld.toString();
            if (v instanceof java.sql.Date d) return d.toLocalDate().toString();
            if (v instanceof java.sql.Time t) return t.toLocalTime().toString();
            if (v instanceof UUID u) return u.toString();
            if (v instanceof byte[] b) return Base64.getEncoder().encodeToString(b);
            if (v instanceof PGobject pg) return pg.getValue();
            return v;
        }
    }

    private static final class MutableTenantContext extends TenantContext {
        private UUID tenantId;
        private UUID userId;

        MutableTenantContext(UUID tenantId, UUID userId) {
            this.tenantId = tenantId;
            this.userId = userId;
        }

        void use(UUID tenantId, UUID userId) {
            this.tenantId = tenantId;
            this.userId = userId;
        }

        @Override
        public UUID tenantId() {
            return tenantId;
        }

        @Override
        public UUID userId() {
            return userId;
        }
    }
}
