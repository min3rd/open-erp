package com.vn9melody.openerp.plugins.doctpl.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyResult;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.DocumentVerifyServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbCredentialPurpose;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbCredentialProvider;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbEndpoint;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbLimits;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbSessionSettings;
import com.vn9melody.openerp.plugin.sdk.data.PluginDbSettingsStatus;
import com.vn9melody.openerp.plugin.sdk.data.SecretString;
import com.vn9melody.openerp.plugins.doctpl.service.DocumentTemplateTypedQueries;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.MetadataUtils;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.jboss.logging.Logger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * TASK-646 / B1: the production {@code @GrpcService} receiver is exercised over
 * a real TCP gRPC server on a random port (Netty, not an in-process stub), with
 * a real blocking-stub client and real PostgreSQL 16. A signed QR token is
 * verified against a seeded output-snapshot row; identity comes only from
 * gRPC metadata. No H2, no .spec.ts.
 */
@QuarkusTest
@TestProfile(DocumentVerifyGrpcReceiverIntegrationTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DocumentVerifyGrpcReceiverIntegrationTest {

    private static final Logger LOG = Logger.getLogger(DocumentVerifyGrpcReceiverIntegrationTest.class);

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.ofEntries(
                Map.entry("PLUGIN_PERSISTENCE_DATASOURCE", "<default>"),
                Map.entry("quarkus.http.test-port", "0"),
                Map.entry("quarkus.grpc.server.test-port", "0"),
                Map.entry("quarkus.datasource.db-kind", "postgresql"),
                Map.entry("quarkus.datasource.jdbc.url", JDBC_URL),
                Map.entry("quarkus.datasource.username", USER),
                Map.entry("quarkus.datasource.password", PASSWORD),
                Map.entry("quarkus.index-dependency.plugin-persistence-spi.group-id", "com.vn9melody.openerp.plugins"),
                Map.entry("quarkus.index-dependency.plugin-persistence-spi.artifact-id", "plugin-persistence-spi"),
                Map.entry("quarkus.hibernate-orm.\"pu-document-template\".schema-management.strategy", "none"),
                Map.entry("plugin.data.mode", "DIRECT"),
                Map.entry("plugin.data.direct-enabled", "true"),
                Map.entry("plugin.key", "document-template"),
                Map.entry("doctpl.verify.hmac-secret", SECRET),
                Map.entry("openerp.crossplugin.doctpl.grpc.service-token", TEST_TOKEN),
                Map.entry("quarkus.arc.exclude-types",
                        "com.vn9melody.openerp.plugins.doctpl.resource.InternalVerifyResource")
            );
        }
    }

    /** Test-only credential source: real descriptor pointing at a real seeded PG schema. */
    @ApplicationScoped
    @Alternative
    @Priority(1)
    public static class TestCredentialProvider implements PluginDbCredentialProvider {
        @Override
        public PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey,
                                                   PluginDbCredentialPurpose purpose) {
            UUID tenant = tenantId == null ? TENANT : tenantId;
            String schema = DocumentTemplateTypedQueries.producerSchema(tenant, "document-template");
            return new PluginDbConnectionDescriptor(
                    "1.0", UUID.randomUUID(), tenant, "document-template", schema, USER, 1,
                    PluginDbSettingsStatus.APPLIED, Instant.now().plusSeconds(3600),
                    new PluginDbEndpoint("localhost", 5432, JDBC_DB, "disable", USER,
                            SecretString.of(PASSWORD), null),
                    null,
                    new PluginDbSessionSettings(schema + ", pg_catalog", 3000, 10000, 2000,
                            "openerp:s21-646:grpc"),
                    new PluginDbLimits(4, 500, 3000));
        }

        @Override
        public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
            // Test-scoped credentials are not revocable; no secret is retained.
        }
    }

    private static final String ADMIN_DB = "openerp_dev";
    private static final String JDBC_DB = "openerp_test_s21grpc_doctpl";
    private static final String JDBC_URL = "jdbc:postgresql://localhost:5432/" + JDBC_DB;
    private static final String USER = "openerp";
    private static final String PASSWORD = "openerp_dev_password";
    private static final String SECRET = "S21-DOCTPL-GRPC-TEST-SECRET";
    /** Fixed test-only credential; not a production secret and never printed. */
    private static final String TEST_TOKEN = "S21-076-doctpl-service-token-test-only";
    private static final String FINGERPRINT = "f1".repeat(32);
    private static final String DOC_CODE = "DOC-S21-646";
    private static final UUID TENANT = UUID.fromString("d1000646-0000-4000-8000-000000000001");
    private static final UUID SNAPSHOT = UUID.fromString("d2000646-0000-4000-8000-000000000002");
    private static final String SCHEMA =
            DocumentTemplateTypedQueries.producerSchema(TENANT, "document-template");

    private Server server;
    private ManagedChannel channel;
    private DocumentVerifyServiceGrpc.DocumentVerifyServiceBlockingStub stub;

    @io.quarkus.grpc.GrpcService
    @jakarta.inject.Inject
    DocumentVerifyGrpcService service;

    @BeforeAll
    void startRealGrpcServer() throws Exception {
        Path base = migrationDir();
        try (Connection admin = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/" + ADMIN_DB, USER, PASSWORD);
             Statement st = admin.createStatement()) {
            assertNotNull(admin);
            st.execute("DROP DATABASE IF EXISTS " + JDBC_DB + " WITH (FORCE)");
            st.execute("CREATE DATABASE " + JDBC_DB);
        } catch (Exception unavailable) {
            Assumptions.abort("PostgreSQL 16 unavailable: " + unavailable.getMessage());
        }
        try (Connection db = DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
             Statement st = db.createStatement()) {
            // SDK direct-session identity check requires the Core-owned function.
            st.execute("CREATE OR REPLACE FUNCTION public.op_plugin_tenant() RETURNS uuid "
                    + "LANGUAGE sql STABLE AS $$ SELECT '" + TENANT + "'::uuid $$");
            st.execute("CREATE SCHEMA \"" + SCHEMA + "\"");
            st.execute("SET search_path TO \"" + SCHEMA + "\"");
            st.execute(Files.readString(base.resolve("V1.0.0__document_template_schema.sql")));
            st.execute("INSERT INTO plg_doctpl_output_snapshots ("
                    + "id, tenant_id, source_plugin_key, source_entity_type, source_record_id, "
                    + "source_doc_code, source_status, source_fingerprint_sha256, template_id, "
                    + "template_version_id, template_version_number, output_format, action_mode, "
                    + "sha256_hash, storage_key, execution_plan_hash, created_by) VALUES ('"
                    + SNAPSHOT + "','" + TENANT + "','form','employee','"
                    + UUID.fromString("00000000-0000-4000-8000-000000000099") + "','" + DOC_CODE
                    + "','ACTIVE','" + FINGERPRINT + "','"
                    + UUID.fromString("00000000-0000-4000-8000-000000000001") + "','"
                    + UUID.fromString("00000000-0000-4000-8000-000000000002")
                    + "',1,'PDF','EXPORT','" + "ab".repeat(32) + "','s21/646','plan-646','"
                    + UUID.fromString("00000000-0000-4000-8000-000000000003") + "')");
            st.execute("RESET search_path");
        }

        // S21-072: typed business reads go through pu-document-template on the
        // module's real-PostgreSQL test database, so seed the same snapshot row
        // in the tenant schema resolved by the SPI for this authenticated tenant.
        String puSchema = com.vn9melody.openerp.plugins.spi.TenantSchemaResolver
                .schemaFor(TENANT, "document-template");
        try (Connection pu = DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
             Statement st = pu.createStatement()) {
            st.execute("DROP SCHEMA IF EXISTS \"" + puSchema + "\" CASCADE");
            st.execute("CREATE SCHEMA \"" + puSchema + "\"");
            st.execute("SET search_path TO \"" + puSchema + "\"");
            st.execute(Files.readString(base.resolve("V1.0.0__document_template_schema.sql")));
            st.execute("INSERT INTO plg_doctpl_output_snapshots ("
                    + "id, tenant_id, source_plugin_key, source_entity_type, source_record_id, "
                    + "source_doc_code, source_status, source_fingerprint_sha256, template_id, "
                    + "template_version_id, template_version_number, output_format, action_mode, "
                    + "sha256_hash, storage_key, execution_plan_hash, created_by) VALUES ('"
                    + SNAPSHOT + "','" + TENANT + "','form','employee','"
                    + UUID.fromString("00000000-0000-4000-8000-000000000099") + "','" + DOC_CODE
                    + "','ACTIVE','" + FINGERPRINT + "','"
                    + UUID.fromString("00000000-0000-4000-8000-000000000001") + "','"
                    + UUID.fromString("00000000-0000-4000-8000-000000000002")
                    + "',1,'PDF','EXPORT','" + "ab".repeat(32) + "','s21/646','plan-646','"
                    + UUID.fromString("00000000-0000-4000-8000-000000000003") + "')");
            st.execute("RESET search_path");
        }

        assertNotNull(service, "@GrpcService bean must be hosted by Quarkus");
        server = NettyServerBuilder.forPort(0)
                .addService(service)
                .intercept(new PluginMetadataInterceptor())
                .build()
                .start();
        channel = ManagedChannelBuilder.forAddress("localhost", server.getPort())
                .usePlaintext()
                .build();
        stub = DocumentVerifyServiceGrpc.newBlockingStub(channel);
        LOG.infof("TASK-646 B1 real gRPC server listening on random port %d", server.getPort());
    }

    @AfterAll
    void stopRealGrpcServer() throws Exception {
        if (channel != null) {
            channel.shutdownNow();
            channel.awaitTermination(5, TimeUnit.SECONDS);
        }
        if (server != null) {
            server.shutdownNow();
            server.awaitTermination(5, TimeUnit.SECONDS);
        }
        TenantContextBridge.clear();
        try (Connection admin = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/" + ADMIN_DB, USER, PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + JDBC_DB + " WITH (FORCE)");
        } catch (Exception ignored) {
            LOG.debugf("TASK-646 B1 test database cleanup skipped");
        }
    }

    @Test
    void verifySignedDocumentOverRealGrpc() throws Exception {
        DocumentVerifyResult result = stub
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers(TENANT, "core")))
                .verify(DocumentVerifyRequest.newBuilder().setToken(signedToken()).build());

        assertTrue(result.getValid());
        assertEquals(DOC_CODE, result.getDocumentId());
        assertEquals("VALID", result.getStatus());
        assertEquals("DOCTPL_QR_VERIFY_SUCCESS", result.getCode());
        assertTrue(result.getVerifiedAtEpochMs() > 0);
        // B3: all four restored fields must survive the canonical proto hop with
        // real values from the seeded snapshot (never a fabricated constant).
        assertEquals("ACTIVE", result.getSourceStatus());
        assertTrue(result.getIssuedAtEpochMs() > 0, "issued_at must come from snapshot created_at");
        assertTrue(result.getMaskedFieldsList().contains("document_code=" + DOC_CODE));
        assertTrue(result.getMaskedFieldsList().contains("source_status=ACTIVE"));
        assertTrue(result.getWarningsList().isEmpty(), "a valid document has no warning codes");
        // document_code/status can only come from the seeded snapshot row in the
        // real tenant schema, so this also proves the typed DB read path.
    }

    @Test
    void staleTokenCarriesTypedWarningCodes() throws Exception {
        DocumentVerifyResult result = stub
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers(TENANT, "core")))
                .verify(DocumentVerifyRequest.newBuilder()
                        .setToken(signedToken("ff".repeat(32))).build());

        assertEquals("STALE_MODIFIED", result.getStatus());
        assertFalse(result.getValid());
        assertEquals("ACTIVE", result.getSourceStatus());
        assertTrue(result.getWarningsList().contains("DOCTPL_QR_STALE_MODIFIED"),
                "warning is a typed code, never localized text");
    }

    @Test
    void missingServiceTokenFailsClosed() {
        Metadata noToken = new Metadata();
        noToken.put(GrpcCallerMetadata.TENANT_ID, TENANT.toString());
        noToken.put(GrpcCallerMetadata.PLUGIN_KEY, "core");
        StatusRuntimeException error = assertThrows(StatusRuntimeException.class, () ->
                stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(noToken))
                        .verify(DocumentVerifyRequest.newBuilder().setToken("dtv1.bad.bad").build()));
        assertEquals(Status.Code.UNAUTHENTICATED, error.getStatus().getCode());
        assertTrue(error.getStatus().getDescription().contains("SERVICE_TOKEN_REQUIRED"));
        assertFalse(error.getStatus().getDescription().contains(TEST_TOKEN));
    }

    @Test
    void wrongServiceTokenFailsClosed() {
        Metadata wrong = headers(TENANT, "core");
        wrong.put(GrpcCallerMetadata.SERVICE_TOKEN, "definitely-wrong-token");
        StatusRuntimeException error = assertThrows(StatusRuntimeException.class, () ->
                stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(wrong))
                        .verify(DocumentVerifyRequest.newBuilder().setToken("dtv1.bad.bad").build()));
        assertEquals(Status.Code.UNAUTHENTICATED, error.getStatus().getCode());
        assertTrue(error.getStatus().getDescription().contains("SERVICE_TOKEN_INVALID"));
        assertFalse(error.getStatus().getDescription().contains(TEST_TOKEN));
    }

    @Test
    void missingTenantMetadataFailsClosed() {
        Metadata bad = new Metadata();
        bad.put(GrpcCallerMetadata.PLUGIN_KEY, "core");
        StatusRuntimeException error = assertThrows(StatusRuntimeException.class, () ->
                stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(bad))
                        .verify(DocumentVerifyRequest.newBuilder().setToken("dtv1.bad.bad").build()));
        assertEquals(Status.Code.UNAUTHENTICATED, error.getStatus().getCode());
    }

    @Test
    void unlistedPluginKeyFailsClosed() {
        StatusRuntimeException error = assertThrows(StatusRuntimeException.class, () ->
                stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                headers(TENANT, "unknown-plugin")))
                        .verify(DocumentVerifyRequest.newBuilder().setToken("dtv1.bad.bad").build()));
        assertEquals(Status.Code.PERMISSION_DENIED, error.getStatus().getCode());
    }

    private static Metadata headers(UUID tenant, String pluginKey) {
        Metadata metadata = new Metadata();
        metadata.put(GrpcCallerMetadata.TENANT_ID, tenant.toString());
        metadata.put(GrpcCallerMetadata.PLUGIN_KEY, pluginKey);
        metadata.put(GrpcCallerMetadata.SERVICE_TOKEN, TEST_TOKEN);
        return metadata;
    }

    /** Same dtv1 HMAC construction as OutputService.issueVerifyToken/parseVerifyToken. */
    private static String signedToken() throws Exception {
        return signedToken(FINGERPRINT);
    }

    private static String signedToken(String fingerprint) throws Exception {
        String payload = "{\"snapshot\":\"" + SNAPSHOT + "\",\"tenant\":\"" + TENANT
                + "\",\"fingerprint\":\"" + fingerprint + "\",\"issued\":\""
                + Instant.now().toString() + "\"}";
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] full = mac.doFinal(bytes);
        byte[] signature = new byte[16];
        System.arraycopy(full, 0, signature, 0, 16);
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        return "dtv1." + encoder.encodeToString(bytes) + "." + encoder.encodeToString(signature);
    }

    private static Path migrationDir() {
        String marker = "V1.0.0__document_template_schema.sql";
        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 4; i++) {
            Path candidate = current.resolve("migrations").resolve(marker);
            if (Files.isRegularFile(candidate)) {
                return current.resolve("migrations");
            }
            candidate = current.resolve("plugins/document-template/migrations").resolve(marker);
            if (Files.isRegularFile(candidate)) {
                return current.resolve("plugins/document-template/migrations");
            }
            current = current.getParent();
            if (current == null) {
                break;
            }
        }
        throw new IllegalStateException("Document-template plugin migrations directory not found");
    }
}
