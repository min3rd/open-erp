package com.vn9melody.openerp.plugins.workflow.support;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Real PostgreSQL 16 + Redis test harness for TASK-807 workflow CRM
 * definitions/callback mapping. Dedicated database
 * {@code openerp_test_s14_807_workflow} recreated from existing baseline
 * migrations (<= V12.13.0, excluding parallel TASK-805 CRM migrations) and
 * dedicated Redis DB index /11. The defaults can be overridden for an isolated
 * run via {@code -Dworkflow.test.db} / {@code -Dworkflow.test.redis.index}.
 */
public class WorkflowTestEnv implements QuarkusTestResourceLifecycleManager {

    public static final String TEST_DB = "openerp_test_s14_807_workflow";
    public static final String TEST_REDIS_DB_INDEX = "11";

    @Override
    public Map<String, String> start() {
        String dbName = System.getProperty("workflow.test.db", TEST_DB);
        String redisIndex = System.getProperty("workflow.test.redis.index", TEST_REDIS_DB_INDEX);
        Map<String, String> fileEnv = readDotEnv();
        String pgHost = envOrDefault("OPENERP_TEST_PG_HOST", fileEnv, "localhost");
        String pgPort = envOrDefault("OPENERP_TEST_PG_PORT", fileEnv, "5432");
        String pgUser = envOrDefault("OPENERP_TEST_PG_USER", fileEnv, "openerp");
        String pgPassword = firstNonBlank(System.getenv("OPENERP_TEST_PG_PASSWORD"),
                fileEnv.get("OPENERP_DB_PASSWORD"), "openerp_dev_password");
        String redisHost = envOrDefault("OPENERP_TEST_REDIS_HOST", fileEnv, "localhost");
        String redisPort = envOrDefault("OPENERP_TEST_REDIS_PORT", fileEnv, "6379");
        String redisPassword = firstNonBlank(System.getenv("OPENERP_TEST_REDIS_PASSWORD"),
                fileEnv.get("OPENERP_REDIS_PASSWORD"), "openerp_redis_password");
        try {
            recreateAndMigrate(pgHost, pgPort, pgUser, pgPassword, dbName);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot prepare dedicated test database " + dbName, e);
        }
        String jdbcUrl = "jdbc:postgresql://" + pgHost + ":" + pgPort + "/" + dbName;

        Map<String, String> overrides = new LinkedHashMap<>();
        overrides.put("quarkus.datasource.db-kind", "postgresql");
        overrides.put("quarkus.datasource.jdbc.url", jdbcUrl);
        overrides.put("quarkus.datasource.username", pgUser);
        overrides.put("quarkus.datasource.password", pgPassword);
        overrides.put("quarkus.datasource.devservices.enabled", "false");
        overrides.put("quarkus.datasource.\"workflow-ds\".db-kind", "postgresql");
        overrides.put("quarkus.datasource.\"workflow-ds\".jdbc.url", jdbcUrl);
        overrides.put("quarkus.datasource.\"workflow-ds\".username", pgUser);
        overrides.put("quarkus.datasource.\"workflow-ds\".password", pgPassword);
        overrides.put("quarkus.index-dependency.plugin-sdk.group-id", "com.vn9melody.openerp.plugins");
        overrides.put("quarkus.index-dependency.plugin-sdk.artifact-id", "plugin-sdk");
        overrides.put("quarkus.index-dependency.plugin-persistence-spi.group-id", "com.vn9melody.openerp.plugins");
        overrides.put("quarkus.index-dependency.plugin-persistence-spi.artifact-id", "plugin-persistence-spi");
        overrides.put("quarkus.index-dependency.persistence-spi.group-id", "com.vn9melody.openerp.plugins");
        overrides.put("quarkus.index-dependency.persistence-spi.artifact-id", "plugin-persistence-spi");
        overrides.put("quarkus.hibernate-orm.\"pu-workflow\".datasource", "<default>");
        overrides.put("quarkus.hibernate-orm.\"pu-workflow\".multitenant", "DATABASE");
        overrides.put("quarkus.hibernate-orm.\"pu-workflow\".packages",
                "com.vn9melody.openerp.plugins.workflow.entity");
        overrides.put("quarkus.hibernate-orm.\"pu-workflow\".database.generation", "none");
        overrides.put("quarkus.hibernate-orm.\"pu-workflow\".schema-management.strategy", "none");
        overrides.put("quarkus.hibernate-orm.\"pu-workflow\".dialect",
                "org.hibernate.dialect.PostgreSQLDialect");
        overrides.put("quarkus.hibernate-orm.\"pu-workflow\".database.version", "16");
        overrides.put("quarkus.redis.hosts", "redis://:" + redisPassword + "@" + redisHost + ":"
                + redisPort + "/" + redisIndex);
        overrides.put("quarkus.redis.devservices.enabled", "false");
        overrides.put("quarkus.http.test-port", "0");
        overrides.put("quarkus.log.level", "WARN");
        return overrides;
    }

    @Override
    public void stop() {
        // no local resources
    }

    static void recreateAndMigrate(String host, String port, String user, String password,
                                   String dbName) throws Exception {
        String adminUrl = "jdbc:postgresql://" + host + ":" + port + "/postgres";
        try (Connection connection = DriverManager.getConnection(adminUrl, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS \"" + dbName + "\" WITH (FORCE)");
            statement.execute("CREATE DATABASE \"" + dbName + "\" OWNER \"" + user + "\"");
        }
        Path migrations = repoRoot().resolve("src/backend/src/main/resources/db/migration");
        if (!Files.isDirectory(migrations)) {
            throw new IllegalStateException("Existing migration directory not found: " + migrations);
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(migrations)) {
            stream.filter(path -> path.getFileName().toString().matches("V\\d+(\\.\\d+)*__.*\\.sql"))
                    .filter(path -> compareVersion(versionOf(path), List.of(12, 13, 0)) <= 0)
                    .forEach(files::add);
        }
        files.sort(Comparator.comparing(path -> versionOf(path), WorkflowTestEnv::compareVersion));
        String url = "jdbc:postgresql://" + host + ":" + port + "/" + dbName;
        try (Connection connection = DriverManager.getConnection(url, user, password);
             Statement statement = connection.createStatement()) {
            connection.setAutoCommit(true);
            for (Path file : files) {
                String sql = Files.readString(file, StandardCharsets.UTF_8);
                try {
                    statement.execute(sql);
                } catch (SQLException e) {
                    throw new IllegalStateException("Migration failed: " + file.getFileName(), e);
                }
            }
        }
    }

    static List<Integer> versionOf(Path file) {
        String name = file.getFileName().toString();
        String raw = name.substring(1, name.indexOf("__"));
        List<Integer> parts = new ArrayList<>();
        for (String part : raw.split("\\.")) {
            parts.add(Integer.parseInt(part));
        }
        return parts;
    }

    static int compareVersion(List<Integer> left, List<Integer> right) {
        int length = Math.max(left.size(), right.size());
        for (int i = 0; i < length; i++) {
            int a = i < left.size() ? left.get(i) : 0;
            int b = i < right.size() ? right.get(i) : 0;
            if (a != b) {
                return Integer.compare(a, b);
            }
        }
        return 0;
    }

    static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        for (int i = 0; i < 6 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("src/backend/src/main/resources/db/migration"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("Repository root not found from " + Path.of("").toAbsolutePath());
    }

    static Map<String, String> readDotEnv() {
        Map<String, String> out = new LinkedHashMap<>();
        try {
            Path file = repoRoot().resolve(".env");
            if (!Files.isRegularFile(file)) {
                return out;
            }
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, eq).trim();
                String value = trimmed.substring(eq + 1).trim();
                if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                out.put(key, value);
            }
        } catch (IOException | RuntimeException ignored) {
            // fall back to defaults / environment variables
        }
        return out;
    }

    static String envOrDefault(String key, Map<String, String> fileEnv, String fallback) {
        return firstNonBlank(System.getenv(key), fileEnv.get(key), fallback);
    }

    static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
