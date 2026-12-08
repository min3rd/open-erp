package com.vn9melody.openerp.onprem.spike;

import io.quarkus.runtime.StartupEvent;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.flywaydb.core.Flyway;
import org.jboss.logging.Logger;

/**
 * Spike S7: runs the version guard BEFORE Flyway.migrate().
 *
 * <p>Rules: a database whose latest applied migration is newer than the app
 * bundle is refused (no downgrade), and a non-empty schema without Flyway
 * history is refused instead of auto-baselining. Production must never
 * baseline implicitly.</p>
 */
@ApplicationScoped
public class SpikeMigrationGuard {

    private static final Logger LOG = Logger.getLogger(SpikeMigrationGuard.class);

    @Inject
    DataSource dataSource;

    @ConfigProperty(name = "openerp.bundle.app-version", defaultValue = "1.0.0")
    String appVersion;

    /**
     * Highest Flyway migration bundled with this app release. This is the value
     * compared with the database; the product version (1.0.0) and the schema
     * line (10.x) intentionally use different numbering.
     */
    @ConfigProperty(name = "openerp.bundle.flyway-max-version", defaultValue = "10.2.1")
    String bundledFlywayMaxVersion;

    @Priority(1)
    void onStart(@Observes StartupEvent event) {
        LOG.infof("MIGRATION_GUARD_START app_version=%s bundle_flyway_max=%s strategy=guard-before-migrate",
                appVersion, bundledFlywayMaxVersion);
        String dbVersion = latestAppliedVersion();
        int otherTables = countNonFlywayTables();
        if (dbVersion == null && otherTables > 0) {
            throw new IllegalStateException("MIGRATION_GUARD_BASELINE_FORBIDDEN: public schema has "
                    + otherTables + " table(s) but no flyway_schema_history; refusing to auto-baseline");
        }
        if (dbVersion != null && compare(dbVersion, bundledFlywayMaxVersion) > 0) {
            throw new IllegalStateException("MIGRATION_GUARD_DB_AHEAD_OF_APP: database schema version "
                    + dbVersion + " is newer than bundled Flyway version " + bundledFlywayMaxVersion
                    + " (app " + appVersion + "); refusing to start");
        }
        LOG.infof("MIGRATION_GUARD_OK db_version=%s bundle_flyway_max=%s app_version=%s"
                        + " ordering=before-flyway-migrate",
                dbVersion, bundledFlywayMaxVersion, appVersion);
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .schemas("public")
                .table("flyway_schema_history")
                .baselineOnMigrate(false)
                .cleanDisabled(true)
                .load();
        int applied = flyway.migrate().migrationsExecuted;
        LOG.infof("MIGRATION_GUARD_MIGRATE_DONE applied=%d db_version_before=%s", applied, dbVersion);
    }

    private String latestAppliedVersion() {
        try (Connection connection = dataSource.getConnection()) {
            try (PreparedStatement exists = connection.prepareStatement(
                    "SELECT to_regclass('public.flyway_schema_history')")) {
                try (ResultSet result = exists.executeQuery()) {
                    result.next();
                    if (result.getString(1) == null) {
                        return null;
                    }
                }
            }
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT version FROM flyway_schema_history WHERE success = true"
                            + " ORDER BY installed_rank DESC LIMIT 1")) {
                try (ResultSet result = query.executeQuery()) {
                    return result.next() ? result.getString(1) : null;
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("MIGRATION_GUARD_DB_UNAVAILABLE: " + e.getMessage(), e);
        }
    }

    private int countNonFlywayTables() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT count(*) FROM information_schema.tables"
                             + " WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history'");
             ResultSet result = query.executeQuery()) {
            return result.next() ? result.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("MIGRATION_GUARD_DB_UNAVAILABLE: " + e.getMessage(), e);
        }
    }

    /** Numeric-semver comparison; Flyway versions in this repo are dot-separated integers. */
    static int compare(String left, String right) {
        String[] a = left.split("[._-]");
        String[] b = right.split("[._-]");
        int length = Math.max(a.length, b.length);
        for (int index = 0; index < length; index++) {
            int ai = index < a.length ? number(a[index]) : 0;
            int bi = index < b.length ? number(b[index]) : 0;
            if (ai != bi) {
                return Integer.compare(ai, bi);
            }
        }
        return 0;
    }

    private static int number(String value) {
        try {
            return Integer.parseInt(value.replaceAll("[^0-9].*$", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
