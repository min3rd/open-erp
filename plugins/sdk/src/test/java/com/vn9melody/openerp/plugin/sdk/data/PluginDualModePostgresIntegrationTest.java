package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.ListValue;
import com.google.protobuf.NullValue;
import com.google.protobuf.Value;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PGobject;

/**
 * Real PostgreSQL 16 integration tests for the dual-mode SDK facade
 * (TASK-625 Part 1 / DES-ARCH-S21-001 sections 17.5-17.9, covering V-ARCH-47..53).
 *
 * <p>No H2, no mocked database: every case executes against real disposable
 * databases on the local PostgreSQL 16 instance ({@code openerp-postgres-primary}).</p>
 */
class PluginDualModePostgresIntegrationTest {

    private static SdkTestDatabase db;

    private PluginDataSettings settings;
    private PluginDbConnectionManager manager;
    private PluginDbClient dbClient;

    @BeforeAll
    static void provisionDatabase() {
        db = SdkTestDatabase.create();
    }

    @AfterAll
    static void dropDatabase() {
        if (db != null) {
            db.close();
        }
    }

    @BeforeEach
    void setUp() {
        db.resetBindings();
        db.resetPrimaryItems();
        settings = PluginDataSettings.defaults()
                .mode(PluginDataAccessMode.DIRECT)
                .directEnabled(true)
                .pluginKey(db.pluginKey)
                .tenantId(db.tenantA)
                .connectionTimeoutMs(2000)
                .poolIdleTimeoutMs(10_000)
                .poolMaxLifetimeMs(60_000)
                .credentialExpirySkewMs(1000)
                .staleAfterSeconds(180);
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
            manager = null;
            dbClient = null;
        }
    }

    /** V-ARCH-47, V-ARCH-48, V-ARCH-52, V-ARCH-53: full GATEWAY -> SHADOW_READ -> DIRECT -> GATEWAY lifecycle. */
    @Test
    void dualModeLifecycleGatewayShadowDirectAndRollbackOnRealPostgres() {
        open(db.descriptorA(new PluginDbLimits(2, 20, 5000), false));
        dbClient.update("INSERT INTO items (id, name) VALUES (?, ?), (?, ?), (?, ?)",
                2, "beta", 3, "gamma", 4, "delta");

        RealPostgresGateway gateway = new RealPostgresGateway(db, settings);
        DirectPluginDataAccess direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        ShadowPluginDataAccess shadow = new ShadowPluginDataAccess(gateway, direct, settings);
        PluginDataAccessRouter router = new PluginDataAccessRouter(settings, gateway, direct, shadow);
        PluginDataClient facade = new PluginDataClient(router);

        PluginSqlQuery pagedSql = PluginSqlQuery.readPage(
                "SELECT id, name FROM items ORDER BY id ASC LIMIT ? OFFSET ?",
                "SELECT count(*) FROM items",
                List.of(2, 0),
                List.of());
        PluginSqlQuery getSql = PluginSqlQuery.read(
                "SELECT id, name FROM items WHERE id = ?", 2);

        // 1. GATEWAY mode: gateway runs, direct SQL is ignored (even invalid SQL).
        settings.mode(PluginDataAccessMode.GATEWAY);
        PluginSqlQuery brokenSql = PluginSqlQuery.read("SELECT * FROM non_existent_table");
        PluginQueryResult gwPage = facade.query("sdk.items.list", brokenSql,
                Map.of("limit", 2, "offset", 0));
        assertEquals(2, gwPage.rows().size());
        assertEquals(4L, gwPage.totalRows());
        assertEquals(1, gateway.readCalls.get());

        // 2. SHADOW_READ mode: gateway + direct SQL run, returns gateway, 0 fallback & 0 mismatch.
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        PluginQueryResult shadowPage = facade.query("sdk.items.list", pagedSql,
                Map.of("limit", 2, "offset", 0));
        assertEquals(2, shadowPage.rows().size());
        assertEquals(4L, shadowPage.totalRows());
        assertEquals(2, gateway.readCalls.get());
        assertEquals(0L, shadow.fallbackCount());
        assertEquals(0L, shadow.mismatchCount());

        PluginQueryResult shadowGet = facade.query("sdk.items.get", getSql, Map.of("id", 2));
        assertEquals("beta", shadowGet.first().get("name"));
        assertEquals(0L, shadowGet.totalRows());
        assertEquals(0L, shadow.fallbackCount());
        assertEquals(0L, shadow.mismatchCount());

        // SHADOW_READ: missing countSql on paginated query is caught as totalRows mismatch.
        PluginSqlQuery missingCountSql = PluginSqlQuery.read(
                "SELECT id, name FROM items ORDER BY id ASC LIMIT ? OFFSET ?", 2, 0);
        PluginQueryResult shadowMismatch = facade.query("sdk.items.list", missingCountSql,
                Map.of("limit", 2, "offset", 0));
        assertEquals(4L, shadowMismatch.totalRows()); // gateway result still returned
        assertEquals(1L, shadow.mismatchCount());
        assertEquals(0L, shadow.fallbackCount());

        // SHADOW_READ: broken direct SQL falls back cleanly without breaking caller.
        PluginQueryResult shadowFallback = facade.query("sdk.items.get", brokenSql, Map.of("id", 2));
        assertEquals("beta", shadowFallback.first().get("name"));
        assertEquals(1L, shadow.fallbackCount());

        // SHADOW_READ: write never dual-writes; only gateway write runs.
        PluginSqlQuery insertSql = PluginSqlQuery.writeReturning(
                "INSERT INTO items (id, name) VALUES (?, ?) RETURNING id, name", 50, "shadow-direct-must-not-run");
        PluginQueryResult shadowWrite = facade.write("sdk.items.insert", insertSql,
                Map.of("id", 5, "name", "gateway-written"));
        assertEquals(1L, shadowWrite.affectedRows());
        assertEquals(1, gateway.writeCalls.get());
        assertEquals(0, dbClient.queryMapsPrimary("SELECT id FROM items WHERE id = ?", 50).size());
        assertEquals(1, dbClient.queryMapsPrimary("SELECT id FROM items WHERE id = ?", 5).size());

        // 3. DIRECT mode: only direct SQL runs; gateway counters do not advance.
        int gwReadsBeforeDirect = gateway.readCalls.get();
        int gwWritesBeforeDirect = gateway.writeCalls.get();
        settings.mode(PluginDataAccessMode.DIRECT);

        PluginQueryResult directPage = facade.query("sdk.items.list", pagedSql,
                Map.of("limit", 2, "offset", 0));
        assertEquals(2, directPage.rows().size());
        assertEquals(5L, directPage.totalRows());
        assertEquals(gwReadsBeforeDirect, gateway.readCalls.get());

        PluginQueryResult directGet = facade.query("sdk.items.get", getSql, Map.of("id", 2));
        assertEquals(1, directGet.rows().size());
        assertEquals("beta", directGet.first().get("name"));
        assertEquals(0L, directGet.totalRows());

        PluginSqlQuery directInsertReturning = PluginSqlQuery.writeReturning(
                "INSERT INTO items (id, name) VALUES (?, ?) RETURNING id, name", 6, "direct-returning");
        PluginQueryResult directWriteRet = facade.write("sdk.items.insert", directInsertReturning, Map.of());
        assertEquals(1, directWriteRet.rows().size());
        assertEquals(6, ((Number) directWriteRet.first().get("id")).intValue());
        assertEquals("direct-returning", directWriteRet.first().get("name"));
        assertEquals(1L, directWriteRet.affectedRows());
        assertEquals(0L, directWriteRet.totalRows());
        assertEquals(gwWritesBeforeDirect, gateway.writeCalls.get());

        PluginSqlQuery directDeleteNoRet = PluginSqlQuery.write("DELETE FROM items WHERE id = ?", 6);
        PluginQueryResult directDel = facade.write("sdk.items.delete", directDeleteNoRet, Map.of());
        assertTrue(directDel.rows().isEmpty());
        assertEquals(1L, directDel.affectedRows());
        assertEquals(0L, directDel.totalRows());

        // 4. DIRECT mode: legacy named-query calls (without PluginSqlQuery) still fail-closed 410.
        ApiException legacyReadError = assertThrows(ApiException.class,
                () -> facade.query("sdk.items.list", Map.of()));
        assertEquals(410, legacyReadError.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DATA_PROTOCOL_RETIRED, legacyReadError.getCode());

        ApiException legacyWriteError = assertThrows(ApiException.class,
                () -> facade.write("sdk.items.insert", Map.of()));
        assertEquals(410, legacyWriteError.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DATA_PROTOCOL_RETIRED, legacyWriteError.getCode());

        // 5. Rollback to GATEWAY without changing call-site: data intact and gateway serves again.
        settings.mode(PluginDataAccessMode.GATEWAY);
        PluginQueryResult afterRollback = facade.query("sdk.items.list", pagedSql,
                Map.of("limit", 2, "offset", 0));
        assertEquals(5L, afterRollback.totalRows());
        assertEquals(gwReadsBeforeDirect + 1, gateway.readCalls.get());
    }

    /** V-ARCH-50: normalization parity across all PostgreSQL 16 types vs PluginDataExecutor.plain + gRPC wire. */
    @Test
    void normalizationParityMatchesGatewayAcrossAllPostgresTypes() throws Exception {
        open(db.descriptorA(new PluginDbLimits(2, 20, 5000), false));

        UUID recordId = UUID.randomUUID();
        LocalDateTime naiveTs = LocalDateTime.of(2026, 12, 12, 6, 30, 15);
        Instant tzInstant = Instant.parse("2026-12-12T06:30:15.123Z");
        LocalDate dateVal = LocalDate.of(2026, 12, 12);
        LocalTime timeVal = LocalTime.of(9, 30, 0); // tests ":00" seconds parity with java.sql.Time.toString()
        byte[] rawBytes = "hello-s21-binary".getBytes(StandardCharsets.UTF_8);
        List<String> tags = new ArrayList<>();
        tags.add("alpha");
        tags.add(null);
        tags.add("beta");
        PGobject jsonb = new PGobject();
        jsonb.setType("jsonb");
        jsonb.setValue("{\"k\":\"v\",\"n\":42}");
        BigDecimal amount = new BigDecimal("12345.60");

        // Insert via PluginDbClient (also tests bind() with Instant, List<String>, PGobject, byte[], UUID, null).
        List<Map<String, Object>> inserted = dbClient.writeReturningMaps(
                "INSERT INTO typed_records (id, ts_naive, ts_tz, d, t, raw, tags, meta, amount, ratio, flag, label, nullable_col) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING *",
                recordId, naiveTs, tzInstant, dateVal, timeVal, rawBytes, tags, jsonb,
                amount, 5.0d, true, "parity-ok", null);
        assertEquals(1, inserted.size());

        Map<String, Object> directRow = dbClient.queryMapsPrimary(
                "SELECT id, ts_naive, ts_tz, d, t, raw, tags, meta, amount, ratio, flag, label, nullable_col "
                        + "FROM typed_records WHERE id = ?", recordId).get(0);

        // Verify normalized Java types/values directly.
        assertEquals(recordId.toString(), directRow.get("id"));
        assertInstanceOf(String.class, directRow.get("id"));
        assertInstanceOf(String.class, directRow.get("ts_naive"));
        assertEquals(tzInstant.toString(), directRow.get("ts_tz"));
        assertEquals("2026-12-12", directRow.get("d"));
        assertEquals("09:30:00", directRow.get("t"));
        assertEquals(Base64.getEncoder().encodeToString(rawBytes), directRow.get("raw"));
        assertEquals(tags, directRow.get("tags"));
        assertInstanceOf(String.class, directRow.get("meta"));
        assertEquals(amount, directRow.get("amount"));
        assertEquals(5.0d, directRow.get("ratio"));
        assertEquals(Boolean.TRUE, directRow.get("flag"));
        assertEquals("parity-ok", directRow.get("label"));
        assertNull(directRow.get("nullable_col"));

        // Verify exact SHADOW_READ hash parity against real gateway pipeline (plain() -> protobuf -> fromValue()).
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        RealPostgresGateway gateway = new RealPostgresGateway(db, settings);
        DirectPluginDataAccess direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        ShadowPluginDataAccess shadow = new ShadowPluginDataAccess(gateway, direct, settings);

        PluginSqlQuery typedSql = PluginSqlQuery.read(
                "SELECT id, ts_naive, ts_tz, d, t, raw, tags, meta, amount, ratio, flag, label, nullable_col "
                        + "FROM typed_records WHERE id = ?", recordId);
        PluginQueryResult result = shadow.query("sdk.typed.get", typedSql, Map.of("id", recordId));
        assertEquals(1, result.rows().size());
        assertEquals(0L, shadow.fallbackCount());
        assertEquals(0L, shadow.mismatchCount());

        // Also check direct normalize() for java.time types that JDBC drivers may return directly.
        assertEquals("2026-12-12T06:30:00Z",
                PluginDbClient.normalize(OffsetDateTime.of(2026, 12, 12, 8, 30, 0, 0, ZoneOffset.ofHours(2))));
        assertEquals("2026-12-12T06:30:00Z",
                PluginDbClient.normalize(LocalDateTime.of(2026, 12, 12, 6, 30, 0)));
        assertEquals("2026-12-12T06:30:00Z",
                PluginDbClient.normalize(Instant.parse("2026-12-12T06:30:00Z")));
        assertEquals("2026-12-12", PluginDbClient.normalize(LocalDate.of(2026, 12, 12)));
        assertEquals("09:30", PluginDbClient.normalize(LocalTime.of(9, 30)));
        assertEquals("09:30+07:00", PluginDbClient.normalize(OffsetTime.of(9, 30, 0, 0, ZoneOffset.ofHours(7))));
        assertEquals("{\"a\":1}", PluginDbClient.normalize(pgJson("{\"a\":1}")));
    }

    /** V-ARCH-49: queryPage runs page + count on the same connection, computes exact totalRows, enforces limits. */
    @Test
    void queryPageRunsPageAndCountOnSameConnectionAndEnforcesLimits() {
        open(db.descriptorA(new PluginDbLimits(2, 3, 5000), true));
        dbClient.update("INSERT INTO items (id, name) VALUES (?, ?), (?, ?), (?, ?), (?, ?)",
                2, "two", 3, "three", 4, "four", 5, "five");

        // 1. Exact totalRows (> rows.size()) across 0-based pages.
        PageResult<Map<String, Object>> page0 = dbClient.queryMapsPage(
                "SELECT id, name FROM items ORDER BY id ASC LIMIT ? OFFSET ?",
                "SELECT count(*) FROM items",
                List.of(2, 0), List.of(), true);
        assertEquals(2, page0.rows().size());
        assertEquals(5L, page0.totalRows());
        assertEquals(1, ((Number) page0.rows().get(0).get("id")).intValue());
        assertEquals(2, ((Number) page0.rows().get(1).get("id")).intValue());

        PageResult<Map<String, Object>> page1 = dbClient.queryMapsPage(
                "SELECT id, name FROM items ORDER BY id ASC LIMIT ? OFFSET ?",
                "SELECT count(*) FROM items",
                List.of(2, 2), List.of(), true);
        assertEquals(2, page1.rows().size());
        assertEquals(5L, page1.totalRows());
        assertEquals(3, ((Number) page1.rows().get(0).get("id")).intValue());
        assertEquals(4, ((Number) page1.rows().get(1).get("id")).intValue());

        // 2. Prove page + count executed on the exact same PostgreSQL backend connection (pg_backend_pid()).
        PageResult<Long> sameConn = dbClient.queryPage(
                "SELECT pg_backend_pid()",
                "SELECT pg_backend_pid()",
                List.of(), List.of(),
                row -> row.getLong(1),
                true);
        assertEquals(1, sameConn.rows().size());
        assertEquals(sameConn.totalRows(), sameConn.rows().get(0));

        // 3. Enforce maxRows (limit is 3; requesting 4 rows must throw PLUGIN_DB_ROW_LIMIT_EXCEEDED).
        ApiException limitError = assertThrows(ApiException.class, () -> dbClient.queryMapsPage(
                "SELECT id, name FROM items ORDER BY id ASC LIMIT ? OFFSET ?",
                "SELECT count(*) FROM items",
                List.of(4, 0), List.of(), true));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_ROW_LIMIT_EXCEEDED, limitError.getCode());

        // 4. PluginDbSession.queryPage sees uncommitted writes inside transaction on the same connection.
        PageResult<Map<String, Object>> txPage = dbClient.transaction(session -> {
            session.update("INSERT INTO items (id, name) VALUES (?, ?)", 6, "in-tx");
            return session.queryMapsPage(
                    "SELECT id, name FROM items ORDER BY id DESC LIMIT ? OFFSET ?",
                    "SELECT count(*) FROM items",
                    List.of(2, 0), List.of());
        });
        assertEquals(2, txPage.rows().size());
        assertEquals(6L, txPage.totalRows());
        assertEquals(6, ((Number) txPage.rows().get(0).get("id")).intValue());

        // 5. queryPage respects read-after-write window when primary=false.
        PageResult<Map<String, Object>> insideWindow = dbClient.queryMapsPage(
                "SELECT id, name FROM items WHERE id = ?",
                "SELECT count(*) FROM items WHERE id = ?",
                List.of(1), List.of(1), false);
        assertEquals("primary", insideWindow.rows().get(0).get("name"));
    }

    /** V-ARCH-49: queryPage enforces statement_timeout and routes to replica outside RAW window. */
    @Test
    void queryPageEnforcesTimeoutAndReplicaRouting() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), true, 200));

        // Outside read-after-write window (window=0): primary=false routes to replica.
        PageResult<Map<String, Object>> replicaPage = dbClient.queryMapsPage(
                "SELECT id, name FROM items WHERE id = ?",
                "SELECT count(*) FROM items WHERE id = ?",
                List.of(1), List.of(1), false);
        assertEquals(1L, replicaPage.totalRows());
        assertEquals("replica", replicaPage.rows().get(0).get("name"));

        // statement_timeout enforced on queryPage.
        ApiException timeout = assertThrows(ApiException.class, () -> dbClient.queryMapsPage(
                "SELECT pg_sleep(1) AS s",
                "SELECT 1",
                List.of(), List.of(), true));
        assertEquals(PluginDbErrorCode.PLUGIN_DB_TIMEOUT, timeout.getCode());
    }

    /** Binding List<UUID> with ANY(?) and null-SQL fail-closed in DIRECT mode. */
    @Test
    void uuidListBindingAndNullSqlFailClosedOnRealPostgres() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), false));
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        dbClient.update("INSERT INTO typed_records (id, label) VALUES (?, ?), (?, ?)",
                id1, "one", id2, "two");

        List<Map<String, Object>> matched = dbClient.queryMapsPrimary(
                "SELECT id, label FROM typed_records WHERE id = ANY(?) ORDER BY label ASC",
                List.of(id1, id2));
        assertEquals(2, matched.size());
        assertEquals("one", matched.get(0).get("label"));
        assertEquals("two", matched.get(1).get("label"));

        DirectPluginDataAccess direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        ApiException nullSqlRead = assertThrows(ApiException.class,
                () -> direct.query("sdk.typed.list", (PluginSqlQuery) null, Map.of()));
        assertEquals(400, nullSqlRead.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_REQUEST_INVALID, nullSqlRead.getCode());
    }

    /** Write RETURNING returns full rows and updates read-after-write window (primary_until). */
    @Test
    void writeReturningOpensReadAfterWriteWindowAcrossClientSessionAndFacade() throws InterruptedException {
        open(db.descriptorA(new PluginDbLimits(2, 10, 450), true));

        // 1. PluginDbClient.queryMapsPrimary with UPDATE ... RETURNING opens primary_until.
        List<Map<String, Object>> updated = dbClient.queryMapsPrimary(
                "UPDATE items SET name = ? WHERE id = ? RETURNING id, name", "returning-fresh", 1);
        assertEquals(1, updated.size());
        assertEquals("returning-fresh", updated.get(0).get("name"));

        // Inside read-after-write window: routed read (primary=false) MUST hit primary.
        assertEquals("returning-fresh", dbClient.queryMaps("SELECT name FROM items WHERE id = ?", 1)
                .get(0).get("name"));

        // After window expires: routed read returns to replica.
        Thread.sleep(700);
        assertEquals("replica", dbClient.queryMaps("SELECT name FROM items WHERE id = ?", 1)
                .get(0).get("name"));

        // 2. PluginDbSession.queryMaps with UPDATE ... RETURNING inside transaction marks dirty & opens window.
        List<Map<String, Object>> txUpdated = dbClient.transaction(session -> {
            List<Map<String, Object>> rows = session.queryMaps(
                    "UPDATE items SET name = ? WHERE id = ? RETURNING id, name", "tx-returning", 1);
            assertTrue(session.dirty());
            return rows;
        });
        assertEquals("tx-returning", txUpdated.get(0).get("name"));
        assertEquals("tx-returning", dbClient.queryMaps("SELECT name FROM items WHERE id = ?", 1)
                .get(0).get("name"));

        Thread.sleep(700);
        assertEquals("replica", dbClient.queryMaps("SELECT name FROM items WHERE id = ?", 1)
                .get(0).get("name"));

        // 3. DirectPluginDataAccess.write with PluginSqlQuery.writeReturning opens window as well.
        DirectPluginDataAccess direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);
        PluginQueryResult facadeWrite = direct.write("sdk.items.update",
                PluginSqlQuery.writeReturning(
                        "UPDATE items SET name = ? WHERE id = ? RETURNING id, name", "facade-returning", 1),
                Map.of());
        assertEquals(1, facadeWrite.rows().size());
        assertEquals("facade-returning", facadeWrite.first().get("name"));
        assertEquals(1L, facadeWrite.affectedRows());
        assertEquals(0L, facadeWrite.totalRows());
        assertEquals("facade-returning", dbClient.queryMaps("SELECT name FROM items WHERE id = ?", 1)
                .get(0).get("name"));
    }

    /** V-ARCH-51: Tenant A cannot read Tenant B schema via dual-mode DIRECT SQL facade. */
    @Test
    void dualModeDirectEnforcesTenantSchemaIsolation() {
        open(db.descriptorA(new PluginDbLimits(2, 10, 0), false));
        DirectPluginDataAccess direct = new DirectPluginDataAccess(dbClient, (PluginQueryRegistry) null);

        ApiException denied = assertThrows(ApiException.class, () -> direct.query(
                "tenantB.secrets.read",
                PluginSqlQuery.read("SELECT * FROM " + db.schemaB + ".secrets"),
                Map.of()));
        assertEquals(403, denied.getStatusCode());
        assertEquals(PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED, denied.getCode());
    }

    /** Verify isWriteStatement detects DML and writable CTEs while keeping SELECT reads clean. */
    @Test
    void writeStatementDetectionHandlesDmlCteAndComments() {
        assertTrue(PluginDbClient.isWriteStatement("INSERT INTO items VALUES (1, 'a') RETURNING *"));
        assertTrue(PluginDbClient.isWriteStatement("  -- comment\n  /* block */ UPDATE items SET name = 'b' RETURNING id"));
        assertTrue(PluginDbClient.isWriteStatement("DELETE FROM items WHERE id = 1 RETURNING id"));
        assertTrue(PluginDbClient.isWriteStatement("WITH ins AS (INSERT INTO items VALUES (2, 'b') RETURNING *) SELECT * FROM ins"));
        assertFalse(PluginDbClient.isWriteStatement("SELECT id, updated_at, 'INSERT' AS op FROM items"));
        assertFalse(PluginDbClient.isWriteStatement("WITH cte AS (SELECT id, 'UPDATE' AS tag FROM items) SELECT * FROM cte"));
    }

    private void open(PluginDbConnectionDescriptor descriptor) {
        PluginDbCredentialProvider provider = new PluginDbCredentialProvider() {
            @Override
            public PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey,
                                                      PluginDbCredentialPurpose purpose) {
                return descriptor;
            }

            @Override
            public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
                // no-op for test
            }
        };
        manager = new PluginDbConnectionManager(settings, provider);
        dbClient = new PluginDbClient(manager, settings);
        manager.limits(db.tenantA, db.pluginKey);
    }

    private static PGobject pgJson(String json) throws SQLException {
        PGobject obj = new PGobject();
        obj.setType("jsonb");
        obj.setValue(json);
        return obj;
    }

    /**
     * Real PostgreSQL-backed gateway double that runs the exact
     * {@code PluginDataExecutor.plain(Object)} -> {@code PluginDataGrpcService.value(Object)} ->
     * {@code PluginDataGatewayTransport.fromValue(Value)} pipeline against {@link SdkTestDatabase}.
     */
    private static final class RealPostgresGateway extends GatewayPluginDataAccess {

        private final SdkTestDatabase db;
        private final AtomicInteger readCalls = new AtomicInteger();
        private final AtomicInteger writeCalls = new AtomicInteger();

        private RealPostgresGateway(SdkTestDatabase db, PluginDataSettings settings) {
            super(null, settings);
            this.db = db;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params) {
            return query(queryId, params, false);
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
            readCalls.incrementAndGet();
            try (Connection conn = db.adminConnection(db.primaryDb)) {
                return switch (queryId) {
                    case "sdk.items.list" -> {
                        int limit = ((Number) params.get("limit")).intValue();
                        int offset = ((Number) params.get("offset")).intValue();
                        long total;
                        try (PreparedStatement cs = conn.prepareStatement(
                                "SELECT count(*) FROM " + db.schemaA + ".items");
                             ResultSet crs = cs.executeQuery()) {
                            total = crs.next() ? crs.getLong(1) : 0L;
                        }
                        List<Map<String, Object>> rows = executeAsGateway(conn,
                                "SELECT id, name FROM " + db.schemaA + ".items ORDER BY id ASC LIMIT ? OFFSET ?",
                                limit, offset);
                        yield new PluginQueryResult(rows, total, 0);
                    }
                    case "sdk.items.get" -> {
                        int id = ((Number) params.get("id")).intValue();
                        List<Map<String, Object>> rows = executeAsGateway(conn,
                                "SELECT id, name FROM " + db.schemaA + ".items WHERE id = ?", id);
                        yield new PluginQueryResult(rows, 0, 0);
                    }
                    case "sdk.typed.get" -> {
                        UUID id = (UUID) params.get("id");
                        List<Map<String, Object>> rows = executeAsGateway(conn,
                                "SELECT id, ts_naive, ts_tz, d, t, raw, tags, meta, amount, ratio, flag, label, nullable_col "
                                        + "FROM " + db.schemaA + ".typed_records WHERE id = ?", id);
                        yield new PluginQueryResult(rows, 0, 0);
                    }
                    default -> throw new IllegalArgumentException("Unknown test queryId: " + queryId);
                };
            } catch (SQLException e) {
                throw new IllegalStateException("Gateway test SQL failed", e);
            }
        }

        @Override
        public PluginQueryResult write(String queryId, Map<String, ?> params) {
            writeCalls.incrementAndGet();
            try (Connection conn = db.adminConnection(db.primaryDb)) {
                if ("sdk.items.insert".equals(queryId)) {
                    List<Map<String, Object>> rows = executeAsGateway(conn,
                            "INSERT INTO " + db.schemaA + ".items (id, name) VALUES (?, ?) RETURNING id, name",
                            params.get("id"), params.get("name"));
                    return new PluginQueryResult(rows, 0, rows.size());
                }
                throw new IllegalArgumentException("Unknown test write queryId: " + queryId);
            } catch (SQLException e) {
                throw new IllegalStateException("Gateway test write failed", e);
            }
        }

        private static List<Map<String, Object>> executeAsGateway(Connection conn, String sql, Object... args)
                throws SQLException {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < args.length; i++) {
                    ps.setObject(i + 1, args[i]);
                }
                boolean hasRows = ps.execute();
                if (!hasRows) {
                    return List.of();
                }
                List<Map<String, Object>> rows = new ArrayList<>();
                try (ResultSet rs = ps.getResultSet()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int cols = meta.getColumnCount();
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        for (int c = 1; c <= cols; c++) {
                            Object plain = backendPlain(rs.getObject(c));
                            Value proto = grpcEncode(plain);
                            row.put(meta.getColumnLabel(c), grpcDecode(proto));
                        }
                        rows.add(row);
                    }
                }
                return rows;
            }
        }

        /** Exact mirror of backend PluginDataExecutor.plain(Object). */
        private static Object backendPlain(Object value) throws SQLException {
            if (value == null) {
                return null;
            }
            if (value instanceof java.sql.Array array) {
                Object content = array.getArray();
                if (content instanceof Object[] items) {
                    List<String> values = new ArrayList<>(items.length);
                    for (Object item : items) {
                        values.add(item == null ? null : String.valueOf(item));
                    }
                    return values;
                }
                return content == null ? null : String.valueOf(content);
            }
            if (value instanceof OffsetDateTime dateTime) {
                return dateTime.toInstant().toString();
            }
            if (value instanceof LocalDateTime dateTime) {
                return dateTime.toInstant(ZoneOffset.UTC).toString();
            }
            if (value instanceof java.sql.Timestamp timestamp) {
                return timestamp.toInstant().toString();
            }
            if (value instanceof Instant instant) {
                return instant.toString();
            }
            if (value instanceof LocalDate date) {
                return date.toString();
            }
            if (value instanceof OffsetTime time) {
                return time.toString();
            }
            if (value instanceof byte[] bytes) {
                return Base64.getEncoder().encodeToString(bytes);
            }
            if (value instanceof Number || value instanceof Boolean || value instanceof String) {
                return value;
            }
            return String.valueOf(value);
        }

        /** Exact mirror of backend PluginDataGrpcService.value(Object). */
        private static Value grpcEncode(Object raw) {
            if (raw == null) {
                return Value.newBuilder().setNullValue(NullValue.NULL_VALUE).build();
            }
            if (raw instanceof Boolean bool) {
                return Value.newBuilder().setBoolValue(bool).build();
            }
            if (raw instanceof Short || raw instanceof Integer || raw instanceof Long) {
                long v = ((Number) raw).longValue();
                if (Math.abs(v) <= 9_007_199_254_740_991L) {
                    return Value.newBuilder().setNumberValue(v).build();
                }
                return Value.newBuilder().setStringValue(String.valueOf(v)).build();
            }
            if (raw instanceof Double || raw instanceof Float) {
                return Value.newBuilder().setNumberValue(((Number) raw).doubleValue()).build();
            }
            if (raw instanceof BigDecimal decimal) {
                return Value.newBuilder().setStringValue(decimal.toPlainString()).build();
            }
            if (raw instanceof List<?> list) {
                ListValue.Builder values = ListValue.newBuilder();
                list.forEach(item -> values.addValues(grpcEncode(item)));
                return Value.newBuilder().setListValue(values).build();
            }
            return Value.newBuilder().setStringValue(String.valueOf(raw)).build();
        }

        /** Exact mirror of SDK PluginDataGatewayTransport.fromValue(Value). */
        private static Object grpcDecode(Value value) {
            return switch (value.getKindCase()) {
                case NULL_VALUE, KIND_NOT_SET -> null;
                case BOOL_VALUE -> value.getBoolValue();
                case NUMBER_VALUE -> {
                    double number = value.getNumberValue();
                    if (number == Math.rint(number) && Math.abs(number) <= 9_007_199_254_740_991d) {
                        yield (long) number;
                    }
                    yield number;
                }
                case STRING_VALUE -> value.getStringValue();
                case LIST_VALUE -> value.getListValue().getValuesList().stream()
                        .map(RealPostgresGateway::grpcDecode).toList();
                case STRUCT_VALUE -> value.getStructValue().toString();
            };
        }
    }
}
