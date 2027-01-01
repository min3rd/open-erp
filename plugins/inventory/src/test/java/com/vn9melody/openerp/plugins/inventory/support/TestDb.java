package com.vn9melody.openerp.plugins.inventory.support;

import com.vn9melody.openerp.plugins.inventory.InventoryTestEnv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/** Direct JDBC helpers on the dedicated real test database (seed rows not exposed by API). */
public final class TestDb {

    private TestDb() {}

    private static Connection connection() throws SQLException {
        return DriverManager.getConnection(InventoryTestEnv.dbUrl(), InventoryTestEnv.dbUser(),
            InventoryTestEnv.dbPassword());
    }

    public static void execute(String sql, Object... args) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, args);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Test DB execute failed", e);
        }
    }

    public static void executeBatch(String sql, List<Object[]> rows) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            connection.setAutoCommit(false);
            for (Object[] row : rows) {
                bind(ps, row);
                ps.addBatch();
            }
            ps.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("Test DB batch execute failed", e);
        }
    }

    public static long queryLong(String sql, Object... args) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Test DB query failed", e);
        }
    }

    public static String queryString(String sql, Object... args) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Test DB query failed", e);
        }
    }

    public static UUID seedSerial(UUID tenantId, UUID skuId, UUID lotId, String serialNo,
                                  String status, UUID warehouseId, UUID binId) {
        UUID id = UUID.randomUUID();
        execute("INSERT INTO serials (id, tenant_id, sku_id, serial_no, lot_id, status, "
                + "current_warehouse_id, current_bin_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            id, tenantId, skuId, serialNo, lotId, status, warehouseId, binId);
        return id;
    }

    private static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            ps.setObject(i + 1, args[i]);
        }
    }
}
