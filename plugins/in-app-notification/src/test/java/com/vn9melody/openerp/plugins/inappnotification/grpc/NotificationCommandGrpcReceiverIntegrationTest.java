package com.vn9melody.openerp.plugins.inappnotification.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotificationCommandServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.NotifyLevel;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyRequest;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OnboardingNotifyResult;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.MetadataUtils;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Locale;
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
 * TASK-646 / B2: the production {@code @GrpcService} receiver is exercised over
 * a real TCP gRPC server on a random port (Netty, not an in-process stub), with
 * a real blocking-stub client and real PostgreSQL 16. The notification row is
 * asserted directly in the tenant schema with JDBC. No H2, no .spec.ts.
 */
@QuarkusTest
@TestProfile(NotificationCommandGrpcReceiverIntegrationTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NotificationCommandGrpcReceiverIntegrationTest {

    private static final Logger LOG = Logger.getLogger(NotificationCommandGrpcReceiverIntegrationTest.class);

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
                Map.entry("quarkus.hibernate-orm.\"pu-in-app-notification\".schema-management.strategy", "none"),
                Map.entry("openerp.crossplugin.notification.grpc.service-token", TEST_TOKEN)
            );
        }
    }

    private static final String ADMIN_DB = "openerp_dev";
    private static final String JDBC_DB = "openerp_test_s21grpc_notif";
    private static final String JDBC_URL = "jdbc:postgresql://localhost:5432/" + JDBC_DB;
    private static final String USER = "openerp";
    private static final String PASSWORD = "openerp_dev_password";
    /** Fixed test-only credential; not a production secret and never printed. */
    private static final String TEST_TOKEN = "S21-076-notification-service-token-test-only";
    private static final String PLUGIN = "in-app-notification";
    private static final String EMAIL = "onboarding.s21@example.test";
    private static final UUID TENANT = UUID.fromString("c1000646-0000-4000-8000-000000000001");
    private static final String SCHEMA = TenantSchemaResolver.schemaFor(TENANT, PLUGIN);
    private static final UUID EXPECTED_RECIPIENT = UUID.nameUUIDFromBytes(
            ("onboarding:" + EMAIL.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));

    private Server server;
    private ManagedChannel channel;
    private NotificationCommandServiceGrpc.NotificationCommandServiceBlockingStub stub;

    @io.quarkus.grpc.GrpcService
    @jakarta.inject.Inject
    NotificationCommandGrpcService service;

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
            st.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
            st.execute("CREATE SCHEMA \"" + SCHEMA + "\"");
            st.execute("SET search_path TO \"" + SCHEMA + "\"");
            for (String file : List.of("V1.0.0__initial_schema.sql",
                    "V1.0.1__tenant_notification_settings.sql",
                    "V1.0.2__nullable_tenant_overrides.sql")) {
                st.execute(Files.readString(base.resolve(file)));
            }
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
        stub = NotificationCommandServiceGrpc.newBlockingStub(channel);
        LOG.infof("TASK-646 B2 real gRPC server listening on random port %d", server.getPort());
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
        try (Connection admin = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/" + ADMIN_DB, USER, PASSWORD);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + JDBC_DB + " WITH (FORCE)");
        } catch (Exception ignored) {
            LOG.debugf("TASK-646 B2 test database cleanup skipped");
        }
    }

    @Test
    void notifyOnboardingWritesNotificationInTenantSchema() throws Exception {
        OnboardingNotifyResult result = stub
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers(TENANT, "core")))
                .notifyOnboarding(OnboardingNotifyRequest.newBuilder()
                        .setRecipientEmail(EMAIL)
                        .setInviteLink("https://openerp.9ms.io.vn/onboarding/s21")
                        .setTitle("S21 onboarding")
                        .setBody("Complete your profile")
                        .setLevel(NotifyLevel.INFO)
                        .build());

        assertTrue(result.getNotified());
        assertEquals("NOTIFICATION_ONBOARDED", result.getCode());
        assertEquals(EXPECTED_RECIPIENT.toString(), result.getUserId());

        try (Connection db = DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
             Statement st = db.createStatement();
             ResultSet rs = st.executeQuery("SELECT count(*) FROM \"" + SCHEMA
                     + "\".plg_in_app_notification_notifications WHERE tenant_id = '" + TENANT
                     + "' AND recipient_text = '" + EMAIL + "' AND title = 'S21 onboarding'")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1), "notification must be persisted in the caller tenant schema");
        }
    }

    @Test
    void missingServiceTokenFailsClosed() {
        Metadata noToken = new Metadata();
        noToken.put(GrpcCallerMetadata.TENANT_ID, TENANT.toString());
        noToken.put(GrpcCallerMetadata.PLUGIN_KEY, "core");
        StatusRuntimeException error = assertThrows(StatusRuntimeException.class, () ->
                stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(noToken))
                        .notifyOnboarding(OnboardingNotifyRequest.newBuilder()
                                .setRecipientEmail(EMAIL).build()));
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
                        .notifyOnboarding(OnboardingNotifyRequest.newBuilder()
                                .setRecipientEmail(EMAIL).build()));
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
                        .notifyOnboarding(OnboardingNotifyRequest.newBuilder()
                                .setRecipientEmail(EMAIL).build()));
        assertEquals(Status.Code.UNAUTHENTICATED, error.getStatus().getCode());
        assertFalse(error.getStatus().getDescription().isBlank());
    }

    @Test
    void unlistedPluginKeyFailsClosed() {
        StatusRuntimeException error = assertThrows(StatusRuntimeException.class, () ->
                stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                headers(TENANT, "unknown-plugin")))
                        .notifyOnboarding(OnboardingNotifyRequest.newBuilder()
                                .setRecipientEmail(EMAIL).build()));
        assertEquals(Status.Code.PERMISSION_DENIED, error.getStatus().getCode());
    }

    /** Surefire normally runs from the module base, but tolerate a root CWD. */
    private static Path migrationDir() {
        String marker = "V1.0.0__initial_schema.sql";
        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 4; i++) {
            Path candidate = current.resolve("migrations").resolve(marker);
            if (Files.isRegularFile(candidate)) {
                return current.resolve("migrations");
            }
            candidate = current.resolve("plugins/in-app-notification/migrations").resolve(marker);
            if (Files.isRegularFile(candidate)) {
                return current.resolve("plugins/in-app-notification/migrations");
            }
            current = current.getParent();
            if (current == null) {
                break;
            }
        }
        throw new IllegalStateException("Notification plugin migrations directory not found");
    }

    private static Metadata headers(UUID tenant, String pluginKey) {
        Metadata metadata = new Metadata();
        metadata.put(GrpcCallerMetadata.TENANT_ID, tenant.toString());
        metadata.put(GrpcCallerMetadata.PLUGIN_KEY, pluginKey);
        metadata.put(GrpcCallerMetadata.SERVICE_TOKEN, TEST_TOKEN);
        return metadata;
    }
}
