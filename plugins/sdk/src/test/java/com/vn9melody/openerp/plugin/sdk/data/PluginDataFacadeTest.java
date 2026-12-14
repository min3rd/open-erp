package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Facade selection, kill switch and shadow read/fallback semantics. */
class PluginDataFacadeTest {

    private static final PluginQueryResult GATEWAY_RESULT =
            new PluginQueryResult(List.of(Map.of("id", 1, "name", "gateway")), 1, 0);

    @Test
    void gatewayModeUsesGateway() {
        PluginDataSettings settings = settings(PluginDataAccessMode.GATEWAY, true);
        CountingGateway gateway = new CountingGateway(settings);
        CountingDirect direct = new CountingDirect();
        PluginDataAccessRouter router = new PluginDataAccessRouter(settings, gateway, direct,
                new ShadowPluginDataAccess(gateway, direct, settings));

        router.query("catalog.types.visible", Map.of());

        assertEquals(1, gateway.count.get());
        assertEquals(0, direct.count.get());
    }

    @Test
    void directModeUsesDirectClient() {
        PluginDataSettings settings = settings(PluginDataAccessMode.DIRECT, true);
        CountingGateway gateway = new CountingGateway(settings);
        CountingDirect direct = new CountingDirect();
        PluginDataAccessRouter router = new PluginDataAccessRouter(settings, gateway, direct,
                new ShadowPluginDataAccess(gateway, direct, settings));

        router.query("catalog.types.visible", Map.of());

        assertEquals(0, gateway.count.get());
        assertEquals(1, direct.count.get());
    }

    @Test
    void killSwitchForcesGatewayEvenWhenDirectConfigured() {
        PluginDataSettings settings = settings(PluginDataAccessMode.DIRECT, false);
        CountingGateway gateway = new CountingGateway(settings);
        CountingDirect direct = new CountingDirect();
        PluginDataAccessRouter router = new PluginDataAccessRouter(settings, gateway, direct,
                new ShadowPluginDataAccess(gateway, direct, settings));

        router.query("catalog.types.visible", Map.of());

        assertEquals(PluginDataAccessMode.GATEWAY, router.mode());
        assertEquals(1, gateway.count.get());
        assertEquals(0, direct.count.get());
    }

    @Test
    void shadowReadReturnsGatewayResultOnMismatch() {
        PluginDataSettings settings = settings(PluginDataAccessMode.SHADOW_READ, true);
        CountingGateway gateway = new CountingGateway(settings);
        CountingDirect direct = new CountingDirect();
        direct.result = new PluginQueryResult(List.of(Map.of("id", 1, "name", "direct")), 1, 0);
        ShadowPluginDataAccess shadow = new ShadowPluginDataAccess(gateway, direct, settings);

        PluginQueryResult result = shadow.query("catalog.types.visible", Map.of());

        assertSame(GATEWAY_RESULT, result);
        assertEquals(1, shadow.mismatchCount());
        assertEquals(0, shadow.fallbackCount());
        assertEquals(1, gateway.count.get());
        assertEquals(1, direct.count.get());
    }

    @Test
    void shadowReadFallsBackToGatewayWhenDirectFails() {
        PluginDataSettings settings = settings(PluginDataAccessMode.SHADOW_READ, true);
        CountingGateway gateway = new CountingGateway(settings);
        CountingDirect direct = new CountingDirect();
        direct.failure = new ApiException(410, PluginDbErrorCode.PLUGIN_DATA_PROTOCOL_RETIRED,
                "retired", Map.of());
        ShadowPluginDataAccess shadow = new ShadowPluginDataAccess(gateway, direct, settings);

        PluginQueryResult result = shadow.query("catalog.types.visible", Map.of());

        assertSame(GATEWAY_RESULT, result);
        assertEquals(0, shadow.mismatchCount());
        assertEquals(1, shadow.fallbackCount());
    }

    @Test
    void shadowWritesStayOnGateway() {
        PluginDataSettings settings = settings(PluginDataAccessMode.SHADOW_READ, true);
        CountingGateway gateway = new CountingGateway(settings);
        CountingDirect direct = new CountingDirect();
        ShadowPluginDataAccess shadow = new ShadowPluginDataAccess(gateway, direct, settings);

        shadow.write("catalog.type.insert", Map.of());

        assertEquals(1, gateway.writeCount.get());
        assertEquals(0, direct.writeCount.get());
    }

    @Test
    void invalidModeFailsSafeToGateway() {
        PluginDataSettings settings = PluginDataSettings.defaults().mode("not-a-mode");
        assertEquals(PluginDataAccessMode.GATEWAY, settings.mode());
    }

    @Test
    void pluginSqlQueryDefensivelyCopiesAndAllowsNullArgs() {
        List<Object> mutableArgs = new ArrayList<>();
        mutableArgs.add("a");
        mutableArgs.add(null);
        List<Object> mutableCountArgs = new ArrayList<>();
        mutableCountArgs.add(null);

        PluginSqlQuery paged = PluginSqlQuery.readPage(
                "SELECT id FROM items LIMIT ? OFFSET ?",
                "SELECT count(*) FROM items WHERE name IS DISTINCT FROM ?",
                mutableArgs, mutableCountArgs);
        mutableArgs.add("mutated");
        mutableCountArgs.add("mutated");

        assertEquals(2, paged.args().size());
        assertEquals("a", paged.args().get(0));
        assertNull(paged.args().get(1));
        assertEquals(1, paged.countArgs().size());
        assertNull(paged.countArgs().get(0));
        assertTrue(paged.hasCountSql());
        assertFalse(paged.write());
        assertTrue(paged.returnsRows());
        assertThrows(UnsupportedOperationException.class, () -> paged.args().add("x"));
        assertThrows(IllegalArgumentException.class, () -> PluginSqlQuery.read("   "));
        assertThrows(IllegalArgumentException.class,
                () -> PluginSqlQuery.readPage("SELECT 1", "  ", List.of(), List.of()));

        PluginSqlQuery writeNoReturn = PluginSqlQuery.write("DELETE FROM items WHERE id = ?", 1);
        assertTrue(writeNoReturn.write());
        assertFalse(writeNoReturn.returnsRows());
        assertFalse(writeNoReturn.hasCountSql());

        PluginSqlQuery writeReturn = PluginSqlQuery.writeReturning(
                "INSERT INTO items (id, name) VALUES (?, ?) RETURNING id", 2, null);
        assertTrue(writeReturn.write());
        assertTrue(writeReturn.returnsRows());
        assertNull(writeReturn.args().get(1));
    }

    @Test
    void dualModeOverloadRoutesGatewayShadowDirectAndRollback() {
        PluginSqlQuery readSql = PluginSqlQuery.read("SELECT id, name FROM items");
        PluginSqlQuery writeSql = PluginSqlQuery.writeReturning(
                "INSERT INTO items (id, name) VALUES (?, ?) RETURNING id", 2, "two");

        PluginDataSettings settings = settings(PluginDataAccessMode.GATEWAY, true);
        CountingGateway gateway = new CountingGateway(settings);
        CountingDirect direct = new CountingDirect();
        ShadowPluginDataAccess shadow = new ShadowPluginDataAccess(gateway, direct, settings);
        PluginDataAccessRouter router = new PluginDataAccessRouter(settings, gateway, direct, shadow);
        PluginDataClient client = new PluginDataClient(router);

        // GATEWAY: only gateway runs; SQL is ignored.
        assertSame(GATEWAY_RESULT, client.query("catalog.types.visible", readSql, Map.of()));
        assertEquals(1, gateway.count.get());
        assertEquals(0, direct.count.get());

        // SHADOW_READ: both run, returns gateway, 0 fallback & 0 mismatch when equal.
        settings.mode(PluginDataAccessMode.SHADOW_READ);
        assertSame(GATEWAY_RESULT, client.query("catalog.types.visible", readSql, Map.of()));
        assertEquals(2, gateway.count.get());
        assertEquals(1, direct.count.get());
        assertEquals(0, shadow.fallbackCount());
        assertEquals(0, shadow.mismatchCount());

        // SHADOW_READ: totalRows mismatch is detected!
        direct.result = new PluginQueryResult(GATEWAY_RESULT.rows(), 99, 0);
        assertSame(GATEWAY_RESULT, client.query("catalog.types.visible", readSql, Map.of()));
        assertEquals(1, shadow.mismatchCount());
        assertEquals(0, shadow.fallbackCount());

        // SHADOW_READ: write stays strictly on gateway (no dual-write).
        client.write("catalog.type.insert", writeSql, Map.of());
        client.query("catalog.type.insert", writeSql, Map.of(), true);
        assertEquals(1, gateway.writeCount.get());
        assertEquals(4, gateway.count.get());
        assertEquals(0, direct.writeCount.get());

        // DIRECT: only direct runs for read and write.
        settings.mode(PluginDataAccessMode.DIRECT);
        direct.result = new PluginQueryResult(List.of(Map.of("id", 2, "name", "direct")), 10, 0);
        PluginQueryResult directRead = client.query("catalog.types.visible", readSql, Map.of(), true);
        assertEquals(10, directRead.totalRows());
        assertEquals(4, gateway.count.get());
        assertEquals(3, direct.count.get());

        client.write("catalog.type.insert", writeSql, Map.of());
        assertEquals(1, gateway.writeCount.get());
        assertEquals(1, direct.writeCount.get());

        // Rollback to GATEWAY via kill switch without changing call-site.
        settings.directEnabled(false);
        assertSame(GATEWAY_RESULT, client.query("catalog.types.visible", readSql, Map.of()));
        assertEquals(5, gateway.count.get());
        assertEquals(3, direct.count.get());
    }

    @Test
    void legacyPluginDataClientTestSubclassStillWorksWithDualModeOverloads() {
        AtomicInteger legacyQueries = new AtomicInteger();
        AtomicInteger legacyWrites = new AtomicInteger();
        PluginDataClient subclass = new PluginDataClient() {
            @Override
            public PluginQueryResult query(String queryId, Map<String, ?> params) {
                legacyQueries.incrementAndGet();
                return GATEWAY_RESULT;
            }

            @Override
            public PluginQueryResult write(String queryId, Map<String, ?> params) {
                legacyWrites.incrementAndGet();
                return new PluginQueryResult(List.of(Map.of("id", 1)), 0, 1);
            }
        };

        PluginSqlQuery readSql = PluginSqlQuery.read("SELECT 1");
        PluginSqlQuery writeSql = PluginSqlQuery.write("UPDATE items SET name = ?", "x");

        assertSame(GATEWAY_RESULT, subclass.query("legacy.read", readSql, Map.of()));
        assertEquals(1, subclass.write("legacy.write", writeSql, Map.of()).affectedRows());
        assertEquals(1, legacyQueries.get());
        assertEquals(1, legacyWrites.get());
    }

    private static PluginDataSettings settings(PluginDataAccessMode mode, boolean directEnabled) {
        return PluginDataSettings.defaults()
                .mode(mode)
                .directEnabled(directEnabled)
                .pluginKey("catalog")
                .staleAfterSeconds(180);
    }

    private static class CountingGateway extends GatewayPluginDataAccess {
        private final AtomicInteger count = new AtomicInteger();
        private final AtomicInteger writeCount = new AtomicInteger();

        private CountingGateway(PluginDataSettings settings) {
            super(null, settings);
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params) {
            count.incrementAndGet();
            return GATEWAY_RESULT;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
            count.incrementAndGet();
            return GATEWAY_RESULT;
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary,
                                       String idempotencyKey) {
            count.incrementAndGet();
            return GATEWAY_RESULT;
        }

        @Override
        public PluginQueryResult write(String queryId, Map<String, ?> params) {
            writeCount.incrementAndGet();
            return new PluginQueryResult(List.of(), 0, 1);
        }

        @Override
        public PluginDbHealthSummary health() {
            return PluginDbHealthSummary.unknown(180);
        }
    }

    private static final class CountingDirect extends DirectPluginDataAccess {
        private final AtomicInteger count = new AtomicInteger();
        private final AtomicInteger writeCount = new AtomicInteger();
        private PluginQueryResult result = GATEWAY_RESULT;
        private RuntimeException failure;

        private CountingDirect() {
            super(null, (PluginQueryRegistry) null);
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params) {
            return answer();
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
            return answer();
        }

        @Override
        public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary,
                                       String idempotencyKey) {
            return answer();
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
            return answer();
        }

        @Override
        public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                       boolean primary) {
            return answer();
        }

        @Override
        public PluginQueryResult write(String queryId, Map<String, ?> params) {
            writeCount.incrementAndGet();
            return new PluginQueryResult(List.of(), 0, 1);
        }

        @Override
        public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
            writeCount.incrementAndGet();
            return new PluginQueryResult(List.of(), 0, 1);
        }

        @Override
        public PluginDbHealthSummary health() {
            return PluginDbHealthSummary.unknown(180);
        }

        private PluginQueryResult answer() {
            count.incrementAndGet();
            if (failure != null) {
                throw failure;
            }
            return result;
        }
    }
}
