package com.vn9melody.openerp.plugin.sdk.cache;

/** Shared Redis Pub/Sub channel used by Core/Gateway and plugin runtimes. */
public final class CacheInvalidationChannel {

    public static final String CHANNEL = "openerp:cache-invalidate";

    private CacheInvalidationChannel() {
    }
}
