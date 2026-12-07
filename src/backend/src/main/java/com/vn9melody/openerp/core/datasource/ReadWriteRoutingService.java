package com.vn9melody.openerp.core.datasource;

import com.vn9melody.openerp.core.context.TenantRequestContext;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Explicit read/write routing decisions (ADR-S19-002).
 *
 * <p>Default is always the write datasource. A read is eligible only when the
 * feature flag is on, the current request has not written (L1), the caller did
 * not request strong consistency, and the cross-request read-your-writes key
 * (L2) is absent. Redis failures fall back to the write datasource.</p>
 */
@ApplicationScoped
public class ReadWriteRoutingService {

    private static final Logger LOG = Logger.getLogger(ReadWriteRoutingService.class);
    public static final String RYW_KEY_PREFIX = "ryw:";
    public static final String STRONG_CONSISTENCY = "strong";

    @Inject
    WriteTracker writeTracker;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Inject
    RedisDataSource redis;

    @ConfigProperty(name = "openerp.datasource.read.enabled", defaultValue = "false")
    boolean readEnabled;

    @ConfigProperty(name = "openerp.datasource.read-your-writes-ttl-seconds", defaultValue = "2")
    long readYourWritesTtlSeconds;

    public boolean isReadEnabled() {
        return readEnabled;
    }

    public boolean shouldUseRead(String consistencyHeader) {
        if (!readEnabled) {
            return false;
        }
        if (hasWrittenInCurrentRequest()) {
            return false;
        }
        if (consistencyHeader != null && STRONG_CONSISTENCY.equalsIgnoreCase(consistencyHeader.trim())) {
            return false;
        }
        UUID tenantId = currentTenantId();
        UUID userId = currentUserId();
        if (tenantId == null || userId == null) {
            // Platform/global reads have no tenant, so there is no RYW marker.
            return true;
        }
        try {
            String marker = redis.value(String.class).get(rywKey(tenantId, userId));
            return marker == null || marker.isBlank();
        } catch (RuntimeException e) {
            LOG.debugf("Read-your-writes marker check failed, using write datasource: %s", e.getMessage());
            return false;
        }
    }

    public RoutedDatasource route(String consistencyHeader) {
        return shouldUseRead(consistencyHeader) ? RoutedDatasource.READ : RoutedDatasource.WRITE;
    }

    /** Marks the current request as a mutation so every later read uses write. */
    public void markMutationInCurrentRequest() {
        markWriteInCurrentRequest();
    }

    /** Records a successful mutation for L1 and L2 read-your-writes. */
    public void recordMutation(UUID tenantId, UUID userId) {
        markWriteInCurrentRequest();
        if (!readEnabled || tenantId == null || userId == null) {
            return;
        }
        try {
            redis.value(String.class).setex(rywKey(tenantId, userId), readYourWritesTtlSeconds, "1");
        } catch (RuntimeException e) {
            LOG.debugf("Read-your-writes marker write failed: %s", e.getMessage());
        }
    }

    public String rywKey(UUID tenantId, UUID userId) {
        return RYW_KEY_PREFIX + tenantId + ":" + userId;
    }

    private boolean hasWrittenInCurrentRequest() {
        try {
            return writeTracker.hasWritten();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void markWriteInCurrentRequest() {
        try {
            writeTracker.markWrite();
        } catch (RuntimeException e) {
            LOG.debugf("Write tracker not active: %s", e.getMessage());
        }
    }

    private UUID currentTenantId() {
        try {
            return tenantRequestContext.getTenantId();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private UUID currentUserId() {
        try {
            return tenantRequestContext.getUserId();
        } catch (RuntimeException e) {
            return null;
        }
    }

    public enum RoutedDatasource {
        WRITE,
        READ
    }
}
