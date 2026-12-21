package com.vn9melody.openerp.plugins.catalog;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/** Direct JDBC helpers on the dedicated real test database (seed/test-fixture rows only). */
public final class CatalogTestDb {

    private CatalogTestDb() {
    }

    private static Connection connection() throws SQLException {
        return DriverManager.getConnection(CatalogTestEnv.dbUrl(), CatalogTestEnv.dbUser(),
            CatalogTestEnv.dbPassword());
    }

    public static void execute(String sql, Object... args) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, args);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Catalog test DB execute failed", e);
        }
    }

    public static UUID queryUuid(String sql, Object... args) {
        try (Connection connection = connection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? (UUID) rs.getObject(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Catalog test DB query failed", e);
        }
    }

    private static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            ps.setObject(i + 1, args[i]);
        }
    }
}
