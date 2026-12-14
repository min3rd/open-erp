package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A single direct connection with parameterized query/update helpers. The
 * session is either managed by {@link PluginDbClient#transaction} or owned by
 * the caller ({@link PluginDbClient#session()}); DDL is denied by the database
 * role, never by string inspection.
 */
public final class PluginDbSession implements AutoCloseable {

    private final Connection connection;
    private final int maxRows;
    private final boolean ownsConnection;
    private final Runnable writeMarker;
    private boolean dirty;
    private boolean closed;

    PluginDbSession(Connection connection, int maxRows, boolean ownsConnection, Runnable writeMarker) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.maxRows = maxRows;
        this.ownsConnection = ownsConnection;
        this.writeMarker = writeMarker;
    }

    public Connection connection() {
        return connection;
    }

    public boolean dirty() {
        return dirty;
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        return queryInternal(sql, mapper, PluginDbClient.isWriteStatement(sql), params);
    }

    public List<Map<String, Object>> queryMaps(String sql, Object... params) {
        return query(sql, PluginDbClient::readRow, params);
    }

    /** Write with {@code RETURNING} on this session; marks the session dirty. */
    public <T> List<T> writeReturning(String sql, RowMapper<T> mapper, Object... params) {
        return queryInternal(sql, mapper, true, params);
    }

    /** Write with {@code RETURNING} returning normalized row maps on this session. */
    public List<Map<String, Object>> writeReturningMaps(String sql, Object... params) {
        return writeReturning(sql, PluginDbClient::readRow, params);
    }

    /** Runs page query and count query on this session's single connection. */
    public <T> PageResult<T> queryPage(String sql, String countSql, List<Object> args,
                                       List<Object> countArgs, RowMapper<T> mapper) {
        ensureOpen();
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(mapper, "mapper");
        try {
            return PluginDbClient.executePage(connection, maxRows, sql, countSql, args, countArgs, mapper);
        } catch (SQLException e) {
            throw PluginDbClient.mapSqlException(e, "queryPage");
        }
    }

    /** Runs paginated page + count queries on this session, returning normalized row maps. */
    public PageResult<Map<String, Object>> queryMapsPage(String sql, String countSql,
                                                         List<Object> args, List<Object> countArgs) {
        return queryPage(sql, countSql, args, countArgs, PluginDbClient::readRow);
    }

    private <T> List<T> queryInternal(String sql, RowMapper<T> mapper, boolean markWrite, Object... params) {
        ensureOpen();
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(mapper, "mapper");
        List<T> rows = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setMaxRows(saturatedMaxRows());
            PluginDbClient.bind(statement, params);
            boolean hasRows = statement.execute();
            if (hasRows) {
                try (ResultSet result = statement.getResultSet()) {
                    while (result.next()) {
                        rows.add(mapper.map(result));
                    }
                }
            }
            if (rows.size() > maxRows) {
                throw PluginDbClient.rowLimitExceeded(maxRows);
            }
            if (markWrite) {
                dirty = true;
                if (ownsConnection && connection.getAutoCommit() && writeMarker != null) {
                    writeMarker.run();
                }
            }
        } catch (SQLException e) {
            throw PluginDbClient.mapSqlException(e, markWrite ? "writeReturning" : "query");
        }
        return rows;
    }

    public int update(String sql, Object... params) {
        ensureOpen();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            PluginDbClient.bind(statement, params);
            int affected = statement.executeUpdate();
            if (affected >= 0) {
                dirty = true;
                if (ownsConnection && connection.getAutoCommit() && writeMarker != null) {
                    writeMarker.run();
                }
            }
            return affected;
        } catch (SQLException e) {
            throw PluginDbClient.mapSqlException(e, "update");
        }
    }

    public void commit() {
        ensureOpen();
        try {
            connection.commit();
            if (dirty && writeMarker != null) {
                writeMarker.run();
            }
            dirty = false;
        } catch (SQLException e) {
            throw PluginDbClient.mapSqlException(e, "commit");
        }
    }

    public void rollback() {
        ensureOpen();
        try {
            connection.rollback();
            dirty = false;
        } catch (SQLException e) {
            throw PluginDbClient.mapSqlException(e, "rollback");
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (!ownsConnection) {
            return;
        }
        try {
            if (!connection.getAutoCommit() && dirty) {
                connection.rollback();
            }
        } catch (SQLException ignored) {
            // Closing is best effort; the connection is discarded by the pool.
        }
        try {
            connection.close();
        } catch (SQLException ignored) {
            // The pool invalidates broken connections on its own.
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_QUERY_FAILED,
                    "Plugin database session is closed", Map.of());
        }
    }

    private int saturatedMaxRows() {
        return maxRows >= Integer.MAX_VALUE - 1 ? Integer.MAX_VALUE : maxRows + 1;
    }
}
