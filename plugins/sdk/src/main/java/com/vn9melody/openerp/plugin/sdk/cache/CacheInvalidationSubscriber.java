package com.vn9melody.openerp.plugin.sdk.cache;

/**
 * Plugin-side subscription API. Implement as a CDI bean and let the plugin's
 * Redis transport feed payloads into {@link CacheInvalidationDispatcher};
 * implementations must verify the event tenant before deleting any cache entry.
 */
public interface CacheInvalidationSubscriber {

    void onInvalidate(CacheInvalidationEvent event);
}
