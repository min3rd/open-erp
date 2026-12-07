package com.vn9melody.openerp.plugin.sdk.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/**
 * Parses an invalidation payload and fans it out to registered
 * {@link CacheInvalidationSubscriber}s. The SDK owns the event contract; the
 * plugin's existing Redis client owns the transport subscription.
 */
@ApplicationScoped
public class CacheInvalidationDispatcher {

    private static final Logger LOG = Logger.getLogger(CacheInvalidationDispatcher.class);

    @Inject
    ObjectMapper objectMapper;

    @Inject
    Instance<CacheInvalidationSubscriber> subscribers;

    public CacheInvalidationEvent parse(String payload) {
        if (payload == null || payload.isBlank()) {
            return null;
        }
        try {
            CacheInvalidationEvent event = objectMapper.readValue(payload, CacheInvalidationEvent.class);
            return event.valid() ? event : null;
        } catch (Exception e) {
            LOG.warnf("Ignoring malformed cache invalidation payload: %s", e.getMessage());
            return null;
        }
    }

    public int dispatch(String payload) {
        CacheInvalidationEvent event = parse(payload);
        if (event == null) {
            return 0;
        }
        int delivered = 0;
        for (CacheInvalidationSubscriber subscriber : subscribers) {
            try {
                subscriber.onInvalidate(event);
                delivered++;
            } catch (RuntimeException e) {
                LOG.warnf("Cache invalidation subscriber failed namespace=%s: %s",
                        event.namespace(), e.getMessage());
            }
        }
        return delivered;
    }
}
