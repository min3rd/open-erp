package com.vn9melody.openerp.db;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;

/**
 * Shared real-PostgreSQL helpers for the Sprint 22 / W1 DB tests. No H2 or
 * in-memory substitutes are used anywhere (AGENTS.md testing invariant).
 *
 * <p>Migrations are executed with Flyway. The backend Maven test classpath only
 * contains {@code flyway-core}; the matching {@code flyway-database-postgresql}
 * module is supplied by the Quarkus {@code quarkus-flyway-postgresql}
 * conditional extension at augmentation/fast-jar time. When that module is not
 * on the test classpath, this helper loads it from the local Maven repository
 * through the thread context classloader; if it is not present at all it falls
 * back to executing the exact {@code classpath:db/migration} SQL files in
 * Flyway version order and recording {@code flyway_schema_history} rows.
 * Tests still run the real migration SQL against real PostgreSQL.</p>
 */
final class PostgresTestSupport {

    static final String HOST = envOrDefault("OPENERP_TEST_PG_HOST", "localhost");
    static final String PORT = envOrDefault("OPENERP_TEST_PG_PORT", "5432");
    static final String USER = envOrDefault("OPENERP_TEST_PG_USER", "openerp");
    static final String PASSWORD = envOrDefault("OPENERP_TEST_PG_PASSWORD", "openerp_dev_password");
    static final String APP_USER = envOrDefault("OPENERP_TEST_PG_APP_USER", "openerp_app");
    static final String APP_PASSWORD = envOrDefault("OPENERP_TEST_PG_APP_PASSWORD", "openerp_app_s22_test");

    private PostgresTestSupport() {}

    static String jdbcUrl(String database) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + database;
    }

    static void recreateDatabase(String database) throws SQLException {
        validateIdentifier(database);
        try (Connection admin = DriverManager.getConnection(jdbcUrl("postgres"), USER, PASSWORD);
             Statement statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS \"" + database + "\" WITH (FORCE)");
            statement.execute("CREATE DATABASE \"" + database + "\" OWNER \"" + USER + "\"");
        }
    }

    static void dropDatabaseQuietly(String database) {
        try {
            validateIdentifier(database);
            try (Connection admin = DriverManager.getConnection(jdbcUrl("postgres"), USER, PASSWORD);
                 Statement statement = admin.createStatement()) {
                statement.execute("DROP DATABASE IF EXISTS \"" + database + "\" WITH (FORCE)");
            }
        } catch (Exception ignored) {
            // best effort cleanup
        }
    }

    static void migrate(String database, String target) {
        try {
            runFlyway(database, target);
            return;
        } catch (FlywayException e) {
            if (!String.valueOf(e.getMessage()).contains("No database found to handle")) {
                throw e;
            }
        }
        Path pgJar = findFlywayPostgresJar();
        if (pgJar != null) {
            ClassLoader previous = Thread.currentThread().getContextClassLoader();
            try (URLClassLoader loader = new URLClassLoader(
                    new URL[]{pgJar.toUri().toURL()}, previous)) {
                Thread.currentThread().setContextClassLoader(loader);
                runFlyway(database, target);
                return;
            } catch (FlywayException e) {
                if (!String.valueOf(e.getMessage()).contains("No database found to handle")) {
                    throw e;
                }
            } catch (IOException e) {
                throw new IllegalStateException("Cannot load Flyway PostgreSQL plugin " + pgJar, e);
            } finally {
                Thread.currentThread().setContextClassLoader(previous);
            }
        }
        executeMigrationsDirectly(database, target);
    }

    private static void runFlyway(String database, String target) {
        var configuration = Flyway.configure()
                .dataSource(jdbcUrl(database), USER, PASSWORD)
                .locations("classpath:db/migration")
                .cleanDisabled(true);
        if (target != null && !target.isBlank()) {
            configuration = configuration.target(target);
        }
        configuration.load().migrate();
    }

    private static Path findFlywayPostgresJar() {
        List<Path> candidates = new ArrayList<>();
        String home = System.getProperty("user.home");
        if (home != null) {
            Path repo = Path.of(home, ".m2", "repository", "org", "flywaydb",
                    "flyway-database-postgresql");
            collectJars(repo, candidates);
        }
        collectJars(Path.of("target", "quarkus-app", "lib", "main"), candidates);
        String override = System.getenv("OPENERP_TEST_FLYWAY_PG_JAR");
        if (override != null && !override.isBlank()) {
            Path path = Path.of(override);
            if (Files.isRegularFile(path)) {
                return path;
            }
        }
        String coreVersion = null;
        try {
            URL location = Flyway.class.getProtectionDomain().getCodeSource().getLocation();
            if (location != null) {
                String name = Path.of(location.toURI()).getFileName().toString();
                int idx = name.indexOf("flyway-core-");
                if (idx >= 0 && name.endsWith(".jar")) {
                    coreVersion = name.substring(idx + "flyway-core-".length(), name.length() - 4);
                }
            }
        } catch (Exception ignored) {
            // fall back to any available Flyway PostgreSQL plugin jar
        }
        if (coreVersion != null) {
            for (Path candidate : candidates) {
                if (candidate.getFileName().toString().contains("-" + coreVersion + ".jar")) {
                    return candidate;
                }
            }
        }
        candidates.sort(Comparator.comparing((Path p) -> p.toString()).reversed());
        return candidates.isEmpty() ? null : candidates.get(0);
    }

    private static void collectJars(Path dir, List<Path> out) {
        if (dir == null || !Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> paths = Files.find(dir, 2,
                (path, attrs) -> attrs.isRegularFile()
                        && path.getFileName().toString().startsWith("flyway-database-postgresql-")
                        && path.getFileName().toString().endsWith(".jar"))) {
            paths.forEach(out::add);
        } catch (IOException ignored) {
            // ignore unreadable candidate dirs
        }
    }

    private static void executeMigrationsDirectly(String database, String target) {
        try (Connection connection = DriverManager.getConnection(jdbcUrl(database), USER, PASSWORD);
             Statement stmt = connection.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS public.flyway_schema_history (
                        installed_rank INT NOT NULL,
                        version VARCHAR(50),
                        description VARCHAR(200) NOT NULL,
                        type VARCHAR(20) NOT NULL,
                        script VARCHAR(1000) NOT NULL,
                        checksum INT,
                        installed_by VARCHAR(100) NOT NULL,
                        installed_on TIMESTAMP NOT NULL DEFAULT now(),
                        execution_time INT NOT NULL,
                        success BOOLEAN NOT NULL,
                        CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank)
                    )
                    """);
            Set<String> applied = new HashSet<>();
            int maxRank = 0;
            try (Statement q = connection.createStatement();
                 ResultSet rs = q.executeQuery(
                         "SELECT installed_rank, version FROM public.flyway_schema_history")) {
                while (rs.next()) {
                    maxRank = Math.max(maxRank, rs.getInt(1));
                    applied.add(rs.getString(2));
                }
            }
            List<Migration> migrations = loadMigrations();
            int rank = maxRank;
            connection.setAutoCommit(false);
            for (Migration migration : migrations) {
                if (target != null && !target.isBlank() && compareVersions(migration.version, target) > 0) {
                    continue;
                }
                if (applied.contains(migration.version)) {
                    continue;
                }
                long start = System.currentTimeMillis();
                try {
                    stmt.execute(migration.sql);
                    int elapsed = (int) (System.currentTimeMillis() - start);
                    rank++;
                    try (PreparedStatement ps = connection.prepareStatement(
                            "INSERT INTO public.flyway_schema_history "
                                    + "(installed_rank, version, description, type, script, checksum, "
                                    + "installed_by, execution_time, success) "
                                    + "VALUES (?, ?, ?, 'SQL', ?, NULL, current_user, ?, true)")) {
                        ps.setInt(1, rank);
                        ps.setString(2, migration.version);
                        ps.setString(3, migration.description);
                        ps.setString(4, migration.script);
                        ps.setInt(5, elapsed);
                        ps.executeUpdate();
                    }
                    connection.commit();
                } catch (SQLException e) {
                    connection.rollback();
                    throw new SQLException("Migration " + migration.script + " failed: " + e.getMessage(), e);
                }
            }
            connection.setAutoCommit(true);
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Direct migration execution failed: " + e.getMessage(), e);
        }
    }

    private static List<MigrationSource> loadMigrationSources() throws IOException {
        URL dirUrl = PostgresTestSupport.class.getClassLoader().getResource("db/migration");
        if (dirUrl == null) {
            throw new IllegalStateException("classpath:db/migration not found");
        }
        Path dir = Path.of(java.net.URI.create(dirUrl.toString()));
        List<MigrationSource> sources = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(p -> p.getFileName().toString().startsWith("V")
                            && p.getFileName().toString().endsWith(".sql"))
                    .forEach(p -> {
                        String name = p.getFileName().toString();
                        try {
                            sources.add(new MigrationSource(name, Files.readString(p, StandardCharsets.UTF_8)));
                        } catch (IOException e) {
                            throw new IllegalStateException(e);
                        }
                    });
        }
        sources.sort(Comparator.comparing(MigrationSource::version, PostgresTestSupport::compareVersions));
        return sources;
    }

    private static final class MigrationSource {
        final String file;
        final String sql;
        final String version;
        final String description;

        MigrationSource(String file, String sql) {
            this.file = file;
            this.sql = sql;
            int sep = file.indexOf("__");
            this.version = file.substring(1, sep);
            this.description = file.substring(sep + 2, file.length() - 4).replace('_', ' ');
        }

        String version() {
            return version;
        }

        String script() {
            return file;
        }

        String description() {
            return description;
        }

        String sql() {
            return sql;
        }
    }

    private static final class Migration {
        final String version;
        final String description;
        final String script;
        final String sql;

        Migration(String version, String description, String script, String sql) {
            this.version = version;
            this.description = description;
            this.script = script;
            this.sql = sql;
        }
    }

    private static List<Migration> loadMigrations() throws IOException {
        List<MigrationSource> sources = loadMigrationSources();
        List<Migration> migrations = new ArrayList<>();
        for (MigrationSource source : sources) {
            migrations.add(new Migration(source.version, source.description, source.file, source.sql));
        }
        return migrations;
    }

    private static int compareVersions(String left, String right) {
        String[] a = left.split("\\.");
        String[] b = right.split("\\.");
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            int av = i < a.length ? parseInt(a[i]) : 0;
            int bv = i < b.length ? parseInt(b[i]) : 0;
            if (av != bv) {
                return Integer.compare(av, bv);
            }
        }
        return 0;
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.replaceAll("[^0-9].*$", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static Connection ownerConnection(String database) throws SQLException {
        return DriverManager.getConnection(jdbcUrl(database), USER, PASSWORD);
    }

    /**
     * The dev image creates {@code openerp_app} without a password (the
     * backend normally connects as the owner and uses SET LOCAL ROLE). Tests
     * that must prove fail-closed RLS with a DIRECT non-superuser connection
     * set a test-only password on the role as the superuser owner.
     */
    static void ensureAppPassword(String database) throws SQLException {
        String escaped = APP_PASSWORD.replace("'", "''");
        try (Connection connection = ownerConnection(database);
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER ROLE " + APP_USER + " PASSWORD '" + escaped + "'");
        }
    }

    static Connection appConnection(String database) throws SQLException {
        return DriverManager.getConnection(jdbcUrl(database), APP_USER, APP_PASSWORD);
    }

    private static void validateIdentifier(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Unsafe database identifier: " + value);
        }
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
