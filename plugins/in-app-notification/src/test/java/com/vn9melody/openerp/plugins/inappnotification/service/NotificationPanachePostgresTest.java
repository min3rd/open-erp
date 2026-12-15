package com.vn9melody.openerp.plugins.inappnotification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.inappnotification.dto.CreateNotificationRequest;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationPreferenceDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.NotificationSettingsDto;
import com.vn9melody.openerp.plugins.inappnotification.dto.PreferenceRequest;
import com.vn9melody.openerp.plugins.inappnotification.dto.SaveNotificationSettingsRequest;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import com.vn9melody.openerp.plugins.spi.TenantSchemaResolver;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * TASK-634 rework: real PostgreSQL proof that the framework Panache
 * repositories bound to {@code pu-in-app-notification} route each request to
 * its own {@code tenant_<id8>_in-app-notification} schema. Two tenants are
 * interleaved on one datasource; no H2, no mock DB, no descriptor string.
 */
@QuarkusTest
@TestProfile(NotificationPanachePostgresTest.Profile.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NotificationPanachePostgresTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                "PLUGIN_PERSISTENCE_DATASOURCE", "<default>",
                "quarkus.http.test-port", "0",
                "quarkus.datasource.db-kind", "postgresql",
                "quarkus.datasource.jdbc.url", "jdbc:postgresql://localhost:5432/openerp_test_s21pa",
                "quarkus.datasource.username", "openerp",
                "quarkus.datasource.password", "openerp_dev_password",
                "quarkus.index-dependency.plugin-persistence-spi.group-id", "com.vn9melody.openerp.plugins",
                "quarkus.index-dependency.plugin-persistence-spi.artifact-id", "plugin-persistence-spi",
                "quarkus.hibernate-orm.\"pu-in-app-notification\".schema-management.strategy", "none"
            );
        }
    }

    private static final String URL = "jdbc:postgresql://localhost:5432/openerp_test_s21pa";
    private static final String USER = "openerp";
    private static final String PASSWORD = "openerp_dev_password";
    private static final String PLUGIN = "in-app-notification";
    private static final UUID TENANT_A = UUID.fromString("a1000001-0000-4000-8000-000000000001");
    private static final UUID TENANT_B = UUID.fromString("b2000002-0000-4000-8000-000000000002");
    private static final UUID USER_ID = UUID.fromString("00000000-0000-4000-8000-000000000042");
    private static final String SCHEMA_A = TenantSchemaResolver.schemaFor(TENANT_A, PLUGIN);
    private static final String SCHEMA_B = TenantSchemaResolver.schemaFor(TENANT_B, PLUGIN);

    @Inject
    NotificationService service;

    @BeforeAll
    void provisionSchemas() throws Exception {
        assertEquals("tenant_a1000001_in-app-notification", SCHEMA_A);
        assertEquals("tenant_b2000002_in-app-notification", SCHEMA_B);
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                s.execute("CREATE SCHEMA \"" + schema + "\"");
                s.execute("SET search_path TO \"" + schema + "\"");
                for (String file : List.of("V1.0.0__initial_schema.sql",
                        "V1.0.1__tenant_notification_settings.sql",
                        "V1.0.2__nullable_tenant_overrides.sql")) {
                    s.execute(readMigration(file));
                }
                s.execute("RESET search_path");
            }
        }
    }

    @AfterAll
    void dropSchemas() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_A + "\" CASCADE");
            s.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA_B + "\" CASCADE");
        }
    }

    @BeforeEach
    void cleanRows() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement s = c.createStatement()) {
            for (String schema : List.of(SCHEMA_A, SCHEMA_B)) {
                s.execute("TRUNCATE TABLE \"" + schema + "\".plg_in_app_notification_notifications, "
                        + "\"" + schema + "\".plg_in_app_notification_preferences");
            }
        }
    }

    @Test
    void panacheCrudAndPageThrough() {
        inTenant(TENANT_A, () -> {
            NotificationDto n1 = service.create(new CreateNotificationRequest(
                    USER_ID, "User One", "Title 1", "Body 1", "INFO"));
            NotificationDto n2 = service.create(new CreateNotificationRequest(
                    USER_ID, "User One", "Title 2", "Body 2", "WARN"));
            assertNotNull(n1.id());
            assertNotNull(n2.id());

            assertEquals(2, service.listMine().size());
            assertEquals(1, service.markRead(n1.id()));
            assertEquals(1, service.markAllRead());

            NotificationPreferenceDto prefCreated = service.savePreferences(new PreferenceRequest(true, true, "WARN"));
            assertTrue(prefCreated.channelEmail());
            assertEquals("WARN", prefCreated.levelMin());
            NotificationPreferenceDto prefUpdated = service.savePreferences(new PreferenceRequest(false, true, "ERROR"));
            assertFalse(prefUpdated.channelEmail());
            assertEquals("ERROR", service.preferences().levelMin());

            NotificationSettingsDto settingsCreated = service.saveSettings(
                    new SaveNotificationSettingsRequest("Acme Alerts", "support@acme.test", true, true, "INFO"));
            assertEquals("Acme Alerts", settingsCreated.displayName());
            NotificationSettingsDto settingsUpdated = service.saveSettings(
                    new SaveNotificationSettingsRequest("Acme Alerts v2", "ops@acme.test", false, true, "WARN"));
            assertEquals("Acme Alerts v2", settingsUpdated.displayName());
            assertEquals("Acme Alerts v2", service.settings().displayName());

            // pageThrough: more than one 20-row page must all be returned.
            for (int i = 0; i < 25; i++) {
                service.create(new CreateNotificationRequest(USER_ID, "User One", "Bulk " + i, "b", "INFO"));
            }
            assertEquals(27, service.listMine().size());
            return null;
        });
    }

    @Test
    void twoTenantSchemaIsolation() {
        UUID onlyA = inTenant(TENANT_A, () -> service.create(new CreateNotificationRequest(
                USER_ID, "Tenant A", "Secret A", "Confidential", "ERROR")).id());
        inTenant(TENANT_A, () -> {
            service.saveSettings(new SaveNotificationSettingsRequest("Tenant A Org", "a@test", true, true, "WARN"));
            return null;
        });

        // Tenant B uses the same user id but a different schema: no rows, no settings.
        inTenant(TENANT_B, () -> {
            assertTrue(service.listMine().isEmpty());
            assertNull(service.settings().displayName());
            ApiException notFound = assertThrows(ApiException.class, () -> service.markRead(onlyA));
            assertEquals(404, notFound.getStatusCode());
            return null;
        });

        // Tenant A still sees its own row after the interleaved Tenant B access.
        inTenant(TENANT_A, () -> {
            assertEquals(1, service.listMine().size());
            assertEquals("Tenant A Org", service.settings().displayName());
            return null;
        });
    }

    private <T> T inTenant(UUID tenant, Supplier<T> work) {
        service.setContext(new MutableTenantContext(tenant, USER_ID));
        return QuarkusTransaction.requiringNew().call(
                () -> TenantContextBridge.withTenant(tenant, work));
    }

    private static String readMigration(String file) throws Exception {
        Path p = Path.of("migrations", file);
        if (!Files.exists(p)) {
            p = Path.of("plugins", "in-app-notification", "migrations", file);
        }
        return Files.readString(p, StandardCharsets.UTF_8);
    }

    private static final class MutableTenantContext extends TenantContext {
        private final UUID tenantId;
        private final UUID userId;

        MutableTenantContext(UUID tenantId, UUID userId) {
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
