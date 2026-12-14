package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import org.jboss.logging.Logger;

/**
 * SHADOW_READ implementation (DES-ARCH-S21-001 section 10): reads execute
 * against both direct and gateway, the gateway result is always returned, and
 * mismatches are logged/metric-counted without exposing row values. Writes
 * stay on the gateway; shadow never dual-writes.
 */
@ApplicationScoped
@Typed(ShadowPluginDataAccess.class)
public class ShadowPluginDataAccess implements PluginDataAccess {

    private static final Logger LOG = Logger.getLogger(ShadowPluginDataAccess.class);

    private final GatewayPluginDataAccess gateway;
    private final DirectPluginDataAccess direct;
    private final PluginDataSettings settings;
    private final TenantContext tenantContext;
    private final AtomicLong mismatchCount = new AtomicLong();
    private final AtomicLong fallbackCount = new AtomicLong();

    @Inject
    public ShadowPluginDataAccess(GatewayPluginDataAccess gateway, DirectPluginDataAccess direct,
                                  PluginDataSettings settings, TenantContext tenantContext) {
        this(gateway, direct, settings, tenantContext, true);
    }

    public ShadowPluginDataAccess(GatewayPluginDataAccess gateway, DirectPluginDataAccess direct,
                                  PluginDataSettings settings) {
        this(gateway, direct, settings, null, false);
    }

    private ShadowPluginDataAccess(GatewayPluginDataAccess gateway, DirectPluginDataAccess direct,
                                   PluginDataSettings settings, TenantContext tenantContext, boolean ignore) {
        this.gateway = gateway;
        this.direct = direct;
        this.settings = settings;
        this.tenantContext = tenantContext;
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params) {
        return shadowRead(queryId, params, false, null);
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
        return shadowRead(queryId, params, primary, null);
    }

    @Override
    public PluginQueryResult write(String queryId, Map<String, ?> params) {
        return gateway.write(queryId, params);
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary, String idempotencyKey) {
        return shadowRead(queryId, params, primary, idempotencyKey);
    }

    @Override
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return query(queryId, sql, gatewayParams, false);
    }

    @Override
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                   boolean primary) {
        if (sql != null && sql.write()) {
            // Shadow never dual-writes even if a write SQL is passed to query().
            return gateway.query(queryId, sql, gatewayParams, primary);
        }
        PluginQueryResult gatewayResult = gateway.query(queryId, sql, gatewayParams, primary);
        PluginQueryResult directResult;
        try {
            directResult = direct.query(queryId, sql, gatewayParams, primary);
        } catch (RuntimeException e) {
            fallbackCount.incrementAndGet();
            String code = e instanceof ApiException api ? api.getCode() : e.getClass().getSimpleName();
            LOG.warnf("Plugin DB shadow read fell back to gateway query=%s tenant=%s plugin=%s code=%s",
                    queryId, tenantLabel(), settings.pluginKey(), code);
            return gatewayResult;
        }
        if (!sameSqlResult(gatewayResult, directResult)) {
            mismatchCount.incrementAndGet();
            LOG.warnf("Plugin DB shadow read mismatch query=%s tenant=%s plugin=%s "
                            + "gateway_rows=%d direct_rows=%d gateway_total=%d direct_total=%d "
                            + "gateway_hash=%s direct_hash=%s",
                    queryId, tenantLabel(), settings.pluginKey(),
                    gatewayResult.rows().size(), directResult.rows().size(),
                    gatewayResult.totalRows(), directResult.totalRows(),
                    hash(gatewayResult), hash(directResult));
        }
        return gatewayResult;
    }

    @Override
    public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return gateway.write(queryId, sql, gatewayParams);
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements) {
        return gateway.executeBatch(statements);
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements, String idempotencyKey) {
        return gateway.executeBatch(statements, idempotencyKey);
    }

    @Override
    public PluginDbHealthSummary health() {
        return direct.health();
    }

    public long mismatchCount() {
        return mismatchCount.get();
    }

    public long fallbackCount() {
        return fallbackCount.get();
    }

    private PluginQueryResult shadowRead(String queryId, Map<String, ?> params, boolean primary,
                                         String idempotencyKey) {
        PluginQueryResult gatewayResult = gateway.query(queryId, params, primary, idempotencyKey);
        PluginQueryResult directResult;
        try {
            directResult = direct.query(queryId, params, primary, idempotencyKey);
        } catch (RuntimeException e) {
            fallbackCount.incrementAndGet();
            String code = e instanceof ApiException api ? api.getCode() : e.getClass().getSimpleName();
            LOG.warnf("Plugin DB shadow read fell back to gateway query=%s tenant=%s plugin=%s code=%s",
                    queryId, tenantLabel(), settings.pluginKey(), code);
            return gatewayResult;
        }
        if (!sameResult(gatewayResult, directResult)) {
            mismatchCount.incrementAndGet();
            LOG.warnf("Plugin DB shadow read mismatch query=%s tenant=%s plugin=%s "
                            + "gateway_rows=%d direct_rows=%d gateway_hash=%s direct_hash=%s",
                    queryId, tenantLabel(), settings.pluginKey(),
                    gatewayResult.rows().size(), directResult.rows().size(),
                    hash(gatewayResult), hash(directResult));
        }
        return gatewayResult;
    }

    private static boolean sameResult(PluginQueryResult left, PluginQueryResult right) {
        // Legacy named-query SPI (PluginQueryDefinition) had no countSql, so
        // shadow compares the normalized row set and count only (DES-ARCH section 10).
        return left.rows().size() == right.rows().size() && hash(left).equals(hash(right));
    }

    static boolean sameSqlResult(PluginQueryResult left, PluginQueryResult right) {
        return left.rows().size() == right.rows().size()
                && left.totalRows() == right.totalRows()
                && hash(left).equals(hash(right));
    }

    static String hash(PluginQueryResult result) {
        StringBuilder canonical = new StringBuilder();
        for (Map<String, Object> row : result.rows()) {
            canonical.append('|');
            row.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> canonical.append(entry.getKey()).append('=')
                            .append(canonicalValue(entry.getValue())).append(';'));
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                hex.append(Character.forDigit((value >> 4) & 0xF, 16));
                hex.append(Character.forDigit(value & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(canonical.toString().hashCode());
        }
    }

    private static String canonicalValue(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        if (value instanceof Double || value instanceof Float) {
            double number = ((Number) value).doubleValue();
            if (Double.isFinite(number) && number == Math.rint(number)
                    && Math.abs(number) <= 9_007_199_254_740_991d) {
                return Long.toString((long) number);
            }
            return Double.toString(number);
        }
        if (value instanceof List<?> list) {
            return "[" + list.stream()
                    .map(ShadowPluginDataAccess::canonicalValue)
                    .collect(Collectors.joining(", ")) + "]";
        }
        return String.valueOf(value);
    }

    private String tenantLabel() {
        if (tenantContext != null) {
            try {
                if (tenantContext.tenantId() != null) {
                    return tenantContext.tenantId().toString();
                }
            } catch (RuntimeException ignored) {
                // Background jobs have no request context.
            }
        }
        return settings.tenantId() == null ? "-" : settings.tenantId().toString();
    }
}
