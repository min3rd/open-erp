package com.vn9melody.openerp.core.security;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.ResponseKey;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Map;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * IP rate limit for anonymous public surfaces (public session, form/kiosk and
 * document-verify edges; DES-API-S22-001 §7.2). Uses the same Redis incr
 * window pattern as the previous plugin limiter.
 */
@ApplicationScoped
public class PublicSurfaceRateLimiter {

    private static final long WINDOW_SECONDS = 60;
    private static final String KEY_PREFIX = "public:ratelimit:";

    @Inject
    RedisDataSource redis;

    @ConfigProperty(name = "openerp.public.rate-limit.per-minute", defaultValue = "60")
    int maxPerMinute;

    /** Throws 429 PUBLIC_RATE_LIMITED when the IP exceeds the window budget. */
    public void check(String clientIp) {
        check(clientIp, null);
    }

    /**
     * Scoped variant: the budget is tracked per {@code (ip, scope)} so a burst
     * against one tenant/form does not lock the whole IP.
     */
    public void check(String clientIp, String scope) {
        if (clientIp == null || clientIp.isBlank() || maxPerMinute <= 0) {
            return;
        }
        String key = KEY_PREFIX + clientIp + (scope == null || scope.isBlank() ? "" : ":" + scope);
        long count = redis.value(String.class).incr(key);
        if (count == 1) {
            redis.key(String.class).expire(key, WINDOW_SECONDS);
        }
        if (count > maxPerMinute) {
            throw new ApiException(429, ErrorCode.PUBLIC_RATE_LIMITED,
                    "Too many public requests from this address",
                    Map.of(ResponseKey.RETRY_AFTER.getKey(), WINDOW_SECONDS));
        }
    }
}
