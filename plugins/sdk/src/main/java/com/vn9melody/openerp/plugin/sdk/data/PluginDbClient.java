package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.sql.Types;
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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import org.postgresql.util.PGobject;

/**
 * Direct data-plane client (DES-ARCH-S21-001 section 6.2). Every SQL value is
 * bound through a {@link PreparedStatement}; identifiers never come from
 * caller-supplied SQL fragments. Reads are routed to the replica outside the
 * read-after-write window; writes always go to the primary.
 */
@ApplicationScoped
public class PluginDbClient {

    private final PluginDbConnectionManager connectionManager;
    private final PluginDataSettings settings;
    private final TenantContext tenantContext;

    @Inject
    public PluginDbClient(PluginDbConnectionManager connectionManager, PluginDataSettings settings,
                          TenantContext tenantContext) {
        this.connectionManager = Objects.requireNonNull(connectionManager, "connectionManager");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.tenantContext = tenantContext;
    }

    public PluginDbClient(PluginDbConnectionManager connectionManager, PluginDataSettings settings) {
        this(connectionManager, settings, null);
    }

    /** Routed read (primary inside the read-after-write window, else replica). */
    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        return queryInternal(sql, mapper, false, false, params);
    }

    /**
     * Read or write with {@code RETURNING} forced to the primary. When the SQL
     * is a write statement ({@code INSERT}/{@code UPDATE}/{@code DELETE}/{@code MERGE}
     * with {@code RETURNING}), opens the read-after-write window on success.
     */
    public <T> List<T> queryPrimary(String sql, RowMapper<T> mapper, Object... params) {
        return queryInternal(sql, mapper, true, isWriteStatement(sql), params);
    }

    public List<Map<String, Object>> queryMaps(String sql, Object... params) {
        return query(sql, PluginDbClient::readRow, params);
    }

    /**
     * Primary read or write with {@code RETURNING} (DES-ARCH-S21-001 section
     * 17.5). Updates the read-after-write window when executing DML.
     */
    public List<Map<String, Object>> queryMapsPrimary(String sql, Object... params) {
        return queryPrimary(sql, PluginDbClient::readRow, params);
    }

    /**
     * Write with {@code RETURNING} routed to the primary; unconditionally opens
     * the read-after-write window on success.
     */
    public <T> List<T> writeReturning(String sql, RowMapper<T> mapper, Object... params) {
        return queryInternal(sql, mapper, true, true, params);
    }

    /** Write with {@code RETURNING} returning normalized row maps. */
    public List<Map<String, Object>> writeReturningMaps(String sql, Object... params) {
        return writeReturning(sql, PluginDbClient::readRow, params);
    }

    /**
     * Runs page query and count query on the same connection (primary inside
     * the read-after-write window or when {@code primary} is {@code true},
     * otherwise replica), enforcing {@code maxRows} and session timeout policy
     * (DES-ARCH-S21-001 section 17.5).
     */
    public <T> PageResult<T> queryPage(String sql, String countSql, List<Object> args,
                                       List<Object> countArgs, RowMapper<T> mapper, boolean primary) {
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(mapper, "mapper");
        UUID tenantId = currentTenant();
        String pluginKey = pluginKey();
        int maxRows = connectionManager.limits(tenantId, pluginKey).maxRows();
        try (Connection connection = primary
                ? connectionManager.openWriteConnection(tenantId, pluginKey)
                : connectionManager.openReadConnection(tenantId, pluginKey)) {
            PageResult<T> page = executePage(connection, maxRows, sql, countSql, args, countArgs, mapper);
            connectionManager.recordQuery(tenantId, pluginKey, null);
            return page;
        } catch (SQLException e) {
            ApiException mapped = mapSqlException(e, "queryPage");
            connectionManager.recordQuery(tenantId, pluginKey, mapped.getCode());
            throw mapped;
        }
    }

    /** Runs paginated page + count queries on one connection, returning normalized row maps. */
    public PageResult<Map<String, Object>> queryMapsPage(String sql, String countSql,
                                                         List<Object> args, List<Object> countArgs,
                                                         boolean primary) {
        return queryPage(sql, countSql, args, countArgs, PluginDbClient::readRow, primary);
    }

    /** Write routed to the primary; opens the read-after-write window on success. */
    public int update(String sql, Object... params) {
        Objects.requireNonNull(sql, "sql");
        UUID tenantId = currentTenant();
        String pluginKey = pluginKey();
        try (Connection connection = connectionManager.openWriteConnection(tenantId, pluginKey);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, params);
            int affected = statement.executeUpdate();
            connectionManager.markWrite(tenantId, pluginKey);
            connectionManager.recordQuery(tenantId, pluginKey, null);
            return affected;
        } catch (SQLException e) {
            ApiException mapped = mapSqlException(e, "update");
            connectionManager.recordQuery(tenantId, pluginKey, mapped.getCode());
            throw mapped;
        }
    }

    /** Runs work on one primary connection/transaction; commits or rolls back atomically. */
    public <T> T transaction(Function<PluginDbSession, T> work) {
        Objects.requireNonNull(work, "work");
        UUID tenantId = currentTenant();
        String pluginKey = pluginKey();
        int maxRows = connectionManager.limits(tenantId, pluginKey).maxRows();
        try (Connection connection = connectionManager.openWriteConnection(tenantId, pluginKey)) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            PluginDbSession session = new PluginDbSession(connection, maxRows, false, null);
            try {
                T result = work.apply(session);
                connection.commit();
                if (session.dirty()) {
                    connectionManager.markWrite(tenantId, pluginKey);
                }
                connectionManager.recordQuery(tenantId, pluginKey, null);
                return result;
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                String code = e instanceof ApiException api ? api.getCode()
                        : PluginDbErrorCode.PLUGIN_DB_QUERY_FAILED;
                connectionManager.recordQuery(tenantId, pluginKey, code);
                throw e;
            } catch (SQLException e) {
                rollbackQuietly(connection);
                ApiException mapped = mapSqlException(e, "commit");
                connectionManager.recordQuery(tenantId, pluginKey, mapped.getCode());
                throw mapped;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // The connection returns to the pool; Hikari resets it.
                }
            }
        } catch (SQLException e) {
            ApiException mapped = mapSqlException(e, "transaction");
            connectionManager.recordQuery(tenantId, pluginKey, mapped.getCode());
            throw mapped;
        }
    }

    /** Caller-owned session for native JDBC/ORM work; closing it releases the connection. */
    public PluginDbSession session() {
        UUID tenantId = currentTenant();
        String pluginKey = pluginKey();
        int maxRows = connectionManager.limits(tenantId, pluginKey).maxRows();
        Connection connection = connectionManager.openWriteConnection(tenantId, pluginKey);
        try {
            connection.setAutoCommit(true);
            return new PluginDbSession(connection, maxRows, true,
                    () -> connectionManager.markWrite(tenantId, pluginKey));
        } catch (SQLException e) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // Hikari discards broken connections.
            }
            throw mapSqlException(e, "session");
        }
    }

    public PluginDbHealth health() {
        UUID tenantId = currentTenant();
        return connectionManager.health(tenantId, pluginKey());
    }

    public PluginDbHealthSummary healthSummary() {
        return health().summary(settings.staleAfterSeconds());
    }

    private <T> List<T> queryInternal(String sql, RowMapper<T> mapper, boolean primary,
                                      boolean markWrite, Object... params) {
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(mapper, "mapper");
        UUID tenantId = currentTenant();
        String pluginKey = pluginKey();
        int maxRows = connectionManager.limits(tenantId, pluginKey).maxRows();
        try (Connection connection = primary
                ? connectionManager.openWriteConnection(tenantId, pluginKey)
                : connectionManager.openReadConnection(tenantId, pluginKey);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setMaxRows(saturatedMaxRows(maxRows));
            bind(statement, params);
            List<T> rows = new ArrayList<>();
            boolean hasRows = statement.execute();
            if (hasRows) {
                try (ResultSet result = statement.getResultSet()) {
                    while (result.next()) {
                        rows.add(mapper.map(result));
                    }
                }
            }
            if (rows.size() > maxRows) {
                throw rowLimitExceeded(maxRows);
            }
            if (markWrite) {
                connectionManager.markWrite(tenantId, pluginKey);
            }
            connectionManager.recordQuery(tenantId, pluginKey, null);
            return rows;
        } catch (SQLException e) {
            ApiException mapped = mapSqlException(e, markWrite ? "writeReturning" : "query");
            connectionManager.recordQuery(tenantId, pluginKey, mapped.getCode());
            throw mapped;
        }
    }

    static <T> PageResult<T> executePage(Connection connection, int maxRows, String sql,
                                         String countSql, List<Object> args, List<Object> countArgs,
                                         RowMapper<T> mapper) throws SQLException {
        long totalRows = -1L;
        if (countSql != null && !countSql.isBlank()) {
            try (PreparedStatement countStatement = connection.prepareStatement(countSql)) {
                bind(countStatement, countArgs == null ? null : countArgs.toArray());
                try (ResultSet countResult = countStatement.executeQuery()) {
                    totalRows = countResult.next() ? countResult.getLong(1) : 0L;
                }
            }
        }
        List<T> rows = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setMaxRows(saturatedMaxRows(maxRows));
            bind(statement, args == null ? null : args.toArray());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(mapper.map(result));
                }
            }
        }
        if (rows.size() > maxRows) {
            throw rowLimitExceeded(maxRows);
        }
        if (totalRows < 0L) {
            totalRows = rows.size();
        }
        return new PageResult<>(rows, totalRows);
    }

    private UUID currentTenant() {
        if (tenantContext != null) {
            try {
                UUID tenantId = tenantContext.tenantId();
                if (tenantId != null) {
                    return tenantId;
                }
            } catch (ContextNotActiveException ignored) {
                // Background jobs use the configured tenant fallback.
            }
        }
        if (settings.tenantId() != null) {
            return settings.tenantId();
        }
        throw new ApiException(401, PluginDbErrorCode.PLUGIN_DB_TENANT_CONTEXT_REQUIRED,
                "Plugin database access requires an authenticated tenant", Map.of());
    }

    private String pluginKey() {
        String key = settings.pluginKey();
        return key == null || key.isBlank() ? "catalog" : key;
    }

    static void bind(PreparedStatement statement, Object[] params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int index = 0; index < params.length; index++) {
            Object value = params[index];
            int jdbc = index + 1;
            if (value == null) {
                statement.setNull(jdbc, Types.NULL);
            } else if (value instanceof java.sql.Array array) {
                statement.setArray(jdbc, array);
            } else if (value instanceof Instant instant) {
                statement.setTimestamp(jdbc, java.sql.Timestamp.from(instant));
            } else if (value instanceof List<?> list) {
                statement.setArray(jdbc, statement.getConnection().createArrayOf(
                        arraySqlType(list), list.toArray()));
            } else {
                statement.setObject(jdbc, value);
            }
        }
    }

    private static String arraySqlType(List<?> list) {
        Class<?> observed = null;
        for (Object item : list) {
            if (item == null) {
                continue;
            }
            if (observed == null) {
                observed = item.getClass();
            } else if (!observed.equals(item.getClass())) {
                return "text";
            }
        }
        if (observed == UUID.class) {
            return "uuid";
        }
        if (observed == Integer.class || observed == Short.class) {
            return "int4";
        }
        if (observed == Long.class) {
            return "int8";
        }
        if (observed == Boolean.class) {
            return "bool";
        }
        return "text";
    }

    static Map<String, Object> readRow(ResultSet result) throws SQLException {
        ResultSetMetaData metadata = result.getMetaData();
        Map<String, Object> row = new LinkedHashMap<>();
        for (int column = 1; column <= metadata.getColumnCount(); column++) {
            row.put(metadata.getColumnLabel(column), normalize(result.getObject(column)));
        }
        return row;
    }

    /**
     * Normalizes JDBC values to match {@code PluginDataExecutor.plain(Object)}
     * for 100% shadow-read hash parity (DES-ARCH-S21-001 section 17.5 / V-ARCH-50).
     */
    static Object normalize(Object value) throws SQLException {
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
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().toString();
        }
        if (value instanceof LocalDate date) {
            return date.toString();
        }
        if (value instanceof java.sql.Time time) {
            return time.toString();
        }
        if (value instanceof LocalTime time) {
            return time.toString();
        }
        if (value instanceof OffsetTime time) {
            return time.toString();
        }
        if (value instanceof byte[] bytes) {
            return Base64.getEncoder().encodeToString(bytes);
        }
        if (value instanceof PGobject pgObject) {
            return pgObject.getValue();
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof String) {
            return value;
        }
        return String.valueOf(value);
    }

    /**
     * Detects DML statements ({@code INSERT}/{@code UPDATE}/{@code DELETE}/{@code MERGE},
     * including writable CTEs) so {@link #queryMapsPrimary} and
     * {@link PluginDbSession#queryMaps} open the read-after-write window when
     * used with {@code RETURNING}.
     */
    static boolean isWriteStatement(String sql) {
        if (sql == null) {
            return false;
        }
        String verb = firstSqlKeyword(sql);
        if (verb == null) {
            return false;
        }
        if ("INSERT".equals(verb) || "UPDATE".equals(verb)
                || "DELETE".equals(verb) || "MERGE".equals(verb)) {
            return true;
        }
        if ("WITH".equals(verb)) {
            return containsWriteKeywordOutsideLiterals(sql);
        }
        return false;
    }

    private static String firstSqlKeyword(String sql) {
        int i = 0;
        int len = sql.length();
        while (i < len) {
            char c = sql.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-') {
                i += 2;
                while (i < len && sql.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < len && !(sql.charAt(i) == '*' && sql.charAt(i + 1) == '/')) {
                    i++;
                }
                i = Math.min(len, i + 2);
            } else {
                break;
            }
        }
        int start = i;
        while (i < len && (Character.isLetter(sql.charAt(i)) || sql.charAt(i) == '_')) {
            i++;
        }
        return i > start ? sql.substring(start, i).toUpperCase(Locale.ROOT) : null;
    }

    private static boolean containsWriteKeywordOutsideLiterals(String sql) {
        int i = 0;
        int len = sql.length();
        while (i < len) {
            char c = sql.charAt(i);
            if (c == '\'') {
                i++;
                while (i < len) {
                    if (sql.charAt(i) == '\'') {
                        if (i + 1 < len && sql.charAt(i + 1) == '\'') {
                            i += 2;
                        } else {
                            i++;
                            break;
                        }
                    } else {
                        i++;
                    }
                }
            } else if (c == '"') {
                i++;
                while (i < len) {
                    if (sql.charAt(i) == '"') {
                        if (i + 1 < len && sql.charAt(i + 1) == '"') {
                            i += 2;
                        } else {
                            i++;
                            break;
                        }
                    } else {
                        i++;
                    }
                }
            } else if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-') {
                i += 2;
                while (i < len && sql.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < len && !(sql.charAt(i) == '*' && sql.charAt(i + 1) == '/')) {
                    i++;
                }
                i = Math.min(len, i + 2);
            } else if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < len && (Character.isLetterOrDigit(sql.charAt(i)) || sql.charAt(i) == '_')) {
                    i++;
                }
                String word = sql.substring(start, i).toUpperCase(Locale.ROOT);
                if ("INSERT".equals(word) || "UPDATE".equals(word)
                        || "DELETE".equals(word) || "MERGE".equals(word)) {
                    return true;
                }
            } else {
                i++;
            }
        }
        return false;
    }

    static ApiException rowLimitExceeded(int maxRows) {
        return new ApiException(400, PluginDbErrorCode.PLUGIN_DB_ROW_LIMIT_EXCEEDED,
                "Plugin database row limit was exceeded",
                Map.of(PluginDataJson.MAX_ROWS, maxRows));
    }

    static ApiException mapSqlException(SQLException error, String operation) {
        String state = error.getSQLState();
        Map<String, Object> params = new LinkedHashMap<>();
        if (state != null) {
            params.put("sql_state", state);
        }
        if ("42501".equals(state)) {
            return new ApiException(403, PluginDbErrorCode.PLUGIN_DB_PERMISSION_DENIED,
                    "Plugin database permission denied", params);
        }
        if ("28P01".equals(state) || "28000".equals(state) || "3D000".equals(state)) {
            return new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable", params);
        }
        if ("57014".equals(state)) {
            return new ApiException(504, PluginDbErrorCode.PLUGIN_DB_TIMEOUT,
                    "Plugin database statement timed out", params);
        }
        if ("53300".equals(state)) {
            return new ApiException(429, PluginDbErrorCode.PLUGIN_DB_QUOTA_EXCEEDED,
                    "Plugin database connection quota was exceeded", params);
        }
        if ("23505".equals(state) || "23503".equals(state) || "23514".equals(state)
                || "23502".equals(state)) {
            return new ApiException(409, PluginDbErrorCode.PLUGIN_DB_CONSTRAINT_VIOLATION,
                    "Plugin database constraint was violated", params);
        }
        if ("40001".equals(state) || "40P01".equals(state)) {
            return new ApiException(409, PluginDbErrorCode.PLUGIN_DB_TRANSACTION_CONFLICT,
                    "Plugin database transaction conflicted", params);
        }
        if (error instanceof SQLTransientConnectionException) {
            return new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin database connection is unavailable", params);
        }
        return new ApiException(500, PluginDbErrorCode.PLUGIN_DB_QUERY_FAILED,
                "Plugin database operation failed", params);
    }

    private static int saturatedMaxRows(int maxRows) {
        return maxRows >= Integer.MAX_VALUE - 1 ? Integer.MAX_VALUE : maxRows + 1;
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // The pool discards broken connections.
        }
    }
}
