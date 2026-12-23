package com.vn9melody.openerp.plugins.crm.support;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Direct JDBC helper on the dedicated TASK-808 test database
 * ({@code openerp_test_s14_808}) used for test fixtures and assertions that are
 * not exposed through the CRM API (tenant rows, inventory stock seeding).
 * Credentials are read by {@link CrmTestEnv} from env/.env and never logged.
 */
public final class CrmTestDb {

    private CrmTestDb() {}

    public static Connection connection() throws SQLException {
        return DriverManager.getConnection(CrmTestEnv.dbUrl(), CrmTestEnv.dbUser(),
            CrmTestEnv.dbPassword());
    }

    public static void execute(String sql, Object... params) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Test SQL failed: " + sql, e);
        }
    }

    public static long queryLong(String sql, Object... params) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Test SQL failed: " + sql, e);
        }
    }

    public static String queryString(String sql, Object... params) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Test SQL failed: " + sql, e);
        }
    }

    public static List<String> queryStrings(String sql, Object... params) {
        List<String> out = new ArrayList<>();
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(rs.getString(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Test SQL failed: " + sql, e);
        }
        return out;
    }

    public static void ensureTenant(UUID tenantId) {
        String slug = "t808-" + tenantId.toString().replace("-", "").substring(0, 20);
        execute("INSERT INTO public.tenants (id, slug, name, type) VALUES (?, ?, ?, 'ORGANIZATION') "
            + "ON CONFLICT (id) DO NOTHING", tenantId, slug, "TASK-808 test tenant " + slug);
    }

    /**
     * Seeds one warehouse (branch scoped), one SKU with a base UoM and a stock
     * balance row in the real inventory tables so {@code InventoryAvailabilityApi}
     * returns a deterministic available quantity.
     */
    public static void seedInventory(UUID tenantId, UUID branchId, UUID skuId, String skuCode,
                                     String uomCode, BigDecimal availableQty) {
        UUID warehouseId = UUID.randomUUID();
        UUID uomId = UUID.randomUUID();
        try (Connection connection = connection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT set_config('app.current_tenant_id', ?, false), "
                            + "set_config('app.tenant_id', ?, false)")) {
                    ps.setString(1, tenantId.toString());
                    ps.setString(2, tenantId.toString());
                    ps.execute();
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO public.warehouses (id, tenant_id, branch_id, code, name, "
                            + "warehouse_type, bin_mode, is_active) "
                            + "VALUES (?, ?, ?, ?, ?, 'PHYSICAL', 'NONE', true)")) {
                    ps.setObject(1, warehouseId);
                    ps.setObject(2, tenantId);
                    ps.setObject(3, branchId);
                    ps.setString(4, "WH-" + skuCode);
                    ps.setString(5, "Warehouse " + skuCode);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO public.skus (id, tenant_id, sku_code, name, base_uom_id, "
                            + "tracking_mode, is_active) VALUES (?, ?, ?, ?, ?, 'NONE', true)")) {
                    ps.setObject(1, skuId);
                    ps.setObject(2, tenantId);
                    ps.setString(3, skuCode);
                    ps.setString(4, "SKU " + skuCode);
                    ps.setObject(5, uomId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO public.sku_uoms (id, tenant_id, sku_id, uom_id, uom_code, "
                            + "conversion_factor, is_base) VALUES (?, ?, ?, ?, ?, 1, true)")) {
                    ps.setObject(1, UUID.randomUUID());
                    ps.setObject(2, tenantId);
                    ps.setObject(3, skuId);
                    ps.setObject(4, uomId);
                    ps.setString(5, uomCode);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO public.stock_balances (id, tenant_id, warehouse_id, sku_id, "
                            + "on_hand_qty, reserved_qty, available_qty) "
                            + "VALUES (?, ?, ?, ?, ?, 0, ?)")) {
                    ps.setObject(1, UUID.randomUUID());
                    ps.setObject(2, tenantId);
                    ps.setObject(3, warehouseId);
                    ps.setObject(4, skuId);
                    ps.setBigDecimal(5, availableQty);
                    ps.setBigDecimal(6, availableQty);
                    ps.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot seed inventory fixture", e);
        }
    }

    /** Executes a single statement with tenant GUC set (for fixture updates). */
    public static void executeInTenant(UUID tenantId, String sql, Object... params) {
        try (Connection connection = connection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT set_config('app.current_tenant_id', ?, false), "
                            + "set_config('app.tenant_id', ?, false)")) {
                    ps.setString(1, tenantId.toString());
                    ps.setString(2, tenantId.toString());
                    ps.execute();
                }
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    bind(ps, params);
                    ps.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Test SQL failed: " + sql, e);
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    public static void closeQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try (Statement ignored = connection.createStatement()) {
            // no-op
        } catch (SQLException ignored) {
            // ignore
        } finally {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // ignore
            }
        }
    }
}
