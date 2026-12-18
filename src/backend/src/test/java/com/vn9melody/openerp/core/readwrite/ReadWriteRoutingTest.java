package com.vn9melody.openerp.core.readwrite;

import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.datasource.ReadQueryExecutor;
import com.vn9melody.openerp.core.datasource.ReadWriteRoutingService;
import com.vn9melody.openerp.core.datasource.ReplicaLagSample;
import com.vn9melody.openerp.core.datasource.ReplicaLagSampleStore;
import com.vn9melody.openerp.core.datasource.RoutingDecision;
import com.vn9melody.openerp.core.datasource.WriteTracker;
import com.vn9melody.openerp.core.enums.PluginDbReadFailureCode;
import java.time.Instant;
import io.agroal.api.AgroalDataSource;
import io.quarkus.agroal.DataSource;
import io.quarkus.arc.Arc;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import com.vn9melody.openerp.support.ReadReplicaTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * AC-S19-05: write traffic goes to the primary datasource while the explicit
 * read path returns data from a different physical database. No mocks.
 */
@QuarkusTest
@TestProfile(ReadReplicaTestProfile.class)
class ReadWriteRoutingTest {

    @Inject
    AgroalDataSource writeDataSource;

    @Inject
    @DataSource("read")
    AgroalDataSource readDataSource;

    @Inject
    ReadQueryExecutor readQueryExecutor;

    @Inject
    ReadWriteRoutingService routing;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Inject
    RedisDataSource redis;

    @Inject
    WriteTracker writeTracker;

    @Inject
    ReplicaLagSampleStore lagSampleStore;

    @BeforeEach
    void seedDifferentRowsInPrimaryAndReadDatabases() throws SQLException {
        prepare(writeDataSource, "write-db");
        prepare(readDataSource, "read-db");
        // Synthetic fresh sample stands in for the TASK-633 probe output so this
        // legacy routing test exercises the read path; injection of bad samples is
        // covered by ReplicaFailClosedRoutingTest.
        lagSampleStore.publish(new ReplicaLagSample("shared", Instant.now(),
            ReplicaLagSample.LagState.OK, 0L, true, "test-seed"));
    }

    @Test
    @DisplayName("AC-S19-05: explicit read query uses the read datasource, write uses primary")
    void readUsesReadDatasource() throws SQLException {
        Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.READ,
            readQueryExecutor.routeForCurrentRequest(), "Read routing must be enabled in the test profile");

        List<String> readRows = readQueryExecutor.query(
            "SELECT source FROM sprint19_read_probe WHERE id = 1", resultSet -> resultSet.getString(1));
        Assertions.assertEquals(List.of("read-db"), readRows,
            "ReadQueryExecutor must return the row stored in the read database");

        List<String> strongRows = readQueryExecutor.query(
            "SELECT source FROM sprint19_read_probe WHERE id = 1", "strong",
            resultSet -> resultSet.getString(1));
        Assertions.assertEquals(List.of("write-db"), strongRows,
            "X-Consistency: strong must force the write datasource");
        RoutingDecision strongDecision = routing.routeDecision("strong");
        Assertions.assertEquals(RoutingDecision.PRIMARY_FALLBACK, strongDecision.decision());
        Assertions.assertEquals(PluginDbReadFailureCode.PLUGIN_DB_READ_FALLBACK_PRIMARY, strongDecision.code());
        Assertions.assertFalse(strongDecision.hardError(), "A fresh-primary fallback is not a hard error");

        try (Connection connection = writeDataSource.getConnection();
             Statement statement = connection.createStatement();
             var result = statement.executeQuery("SELECT source FROM sprint19_read_probe WHERE id = 1")) {
            result.next();
            Assertions.assertEquals("write-db", result.getString(1));
        }
    }

    @Test
    @DisplayName("AC-S19-06: mutation request and the RYW window force the write datasource")
    void mutationAndReadYourWritesForceWrite() {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        var requestContext = Arc.container().requestContext();
        boolean activated = !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        try {
            tenantRequestContext.setTenantId(tenantId);
            tenantRequestContext.setUserId(userId);
            Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.READ,
                routing.route(null), "A clean read request may use the read datasource");

            routing.markMutationInCurrentRequest();
            Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.WRITE,
                routing.route(null), "L1: a mutation request must keep reading from write");
            RoutingDecision l1 = routing.routeDecision(null);
            Assertions.assertEquals(RoutingDecision.PRIMARY_FALLBACK, l1.decision());
            Assertions.assertEquals("write_in_current_request", l1.reason());
        } finally {
            if (activated) {
                requestContext.terminate();
            }
        }

        // L2: a successful mutation marks the user/tenant for a short window,
        // so the next request (new request context) also uses write.
        routing.recordMutation(tenantId, userId);
        try {
            writeTracker.reset();
        } catch (RuntimeException ignored) {
            // No active request context; a fresh one is activated below.
        }
        boolean activatedForRead = !requestContext.isActive();
        if (activatedForRead) {
            requestContext.activate();
        }
        try {
            tenantRequestContext.setTenantId(tenantId);
            tenantRequestContext.setUserId(userId);
            Assertions.assertEquals(ReadWriteRoutingService.RoutedDatasource.WRITE,
                routing.route(null), "L2: read-your-writes window must force write");
            routing.recordMutation(tenantId, userId);
        } finally {
            if (activatedForRead) {
                requestContext.terminate();
            }
            redis.key(String.class).del(routing.rywKey(tenantId, userId));
        }
    }

    private void prepare(AgroalDataSource dataSource, String source) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            connection.setAutoCommit(true);
            statement.execute("""
                CREATE TABLE IF NOT EXISTS sprint19_read_probe (
                    id integer PRIMARY KEY,
                    source text NOT NULL
                )
                """);
            statement.execute("GRANT SELECT ON sprint19_read_probe TO openerp_app");
            statement.execute("""
                INSERT INTO sprint19_read_probe (id, source) VALUES (1, '%s')
                ON CONFLICT (id) DO UPDATE SET source = EXCLUDED.source
                """.formatted(source.replace("'", "''")));
        }
    }
}
