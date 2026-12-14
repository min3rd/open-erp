package com.vn9melody.openerp.plugin.sdk.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Direct-mode SQL specification paired with a legacy {@code queryId} on the
 * dual-mode {@link PluginDataAccess} facade (DES-ARCH-S21-001 section 17.5).
 *
 * <p>All bind values must be passed via {@code args}/{@code countArgs} (never
 * interpolated into SQL). Argument lists are defensively copied as unmodifiable
 * lists that permit {@code null} bind values.</p>
 *
 * @param sql         parameterized SQL statement using {@code ?} placeholders
 * @param countSql    optional count SQL for paginated reads (same predicates/tenant as {@code sql})
 * @param args        positional bind arguments for {@code sql} (nullable elements allowed)
 * @param countArgs   positional bind arguments for {@code countSql} (nullable elements allowed)
 * @param write       {@code true} for INSERT/UPDATE/DELETE/MERGE, {@code false} for read queries
 * @param returnsRows {@code true} when the statement returns rows (reads or writes with {@code RETURNING})
 */
public record PluginSqlQuery(
        String sql,
        String countSql,
        List<Object> args,
        List<Object> countArgs,
        boolean write,
        boolean returnsRows) {

    public PluginSqlQuery {
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("sql is required");
        }
        if (countSql != null && countSql.isBlank()) {
            countSql = null;
        }
        args = immutableCopy(args);
        countArgs = immutableCopy(countArgs);
    }

    /** Creates a non-paginated read query with varargs positional parameters. */
    public static PluginSqlQuery read(String sql, Object... args) {
        List<Object> list = args == null || args.length == 0
                ? Collections.emptyList()
                : Arrays.asList(args);
        return new PluginSqlQuery(sql, null, list, Collections.emptyList(), false, true);
    }

    /** Creates a non-paginated read query with a list of positional parameters. */
    public static PluginSqlQuery read(String sql, List<?> args) {
        return new PluginSqlQuery(sql, null, copyWildcard(args), Collections.emptyList(), false, true);
    }

    /** Creates a paginated read query whose page SQL and count SQL run on one connection. */
    public static PluginSqlQuery readPage(String sql, String countSql, List<?> args, List<?> countArgs) {
        if (countSql == null || countSql.isBlank()) {
            throw new IllegalArgumentException("countSql is required for readPage");
        }
        return new PluginSqlQuery(sql, countSql, copyWildcard(args), copyWildcard(countArgs), false, true);
    }

    /** Creates a write query without {@code RETURNING} (affected rows only). */
    public static PluginSqlQuery write(String sql, Object... args) {
        List<Object> list = args == null || args.length == 0
                ? Collections.emptyList()
                : Arrays.asList(args);
        return new PluginSqlQuery(sql, null, list, Collections.emptyList(), true, false);
    }

    /** Creates a write query without {@code RETURNING} using a list of positional parameters. */
    public static PluginSqlQuery write(String sql, List<?> args) {
        return new PluginSqlQuery(sql, null, copyWildcard(args), Collections.emptyList(), true, false);
    }

    /** Creates a write query with {@code RETURNING} that yields normalized rows. */
    public static PluginSqlQuery writeReturning(String sql, Object... args) {
        List<Object> list = args == null || args.length == 0
                ? Collections.emptyList()
                : Arrays.asList(args);
        return new PluginSqlQuery(sql, null, list, Collections.emptyList(), true, true);
    }

    /** Creates a write query with {@code RETURNING} using a list of positional parameters. */
    public static PluginSqlQuery writeReturning(String sql, List<?> args) {
        return new PluginSqlQuery(sql, null, copyWildcard(args), Collections.emptyList(), true, true);
    }

    /** Returns {@code true} when a count query is attached for pagination. */
    public boolean hasCountSql() {
        return countSql != null && !countSql.isBlank();
    }

    Object[] argsArray() {
        return args.toArray();
    }

    Object[] countArgsArray() {
        return countArgs.toArray();
    }

    private static List<Object> copyWildcard(List<?> values) {
        if (values == null || values.isEmpty()) {
            return Collections.emptyList();
        }
        return new ArrayList<>(values);
    }

    private static List<Object> immutableCopy(List<Object> values) {
        if (values == null || values.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(values));
    }
}
