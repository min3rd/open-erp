package com.vn9melody.openerp.modules.eventhub.crossplugin;

import java.util.Optional;

/**
 * Applier SPI for cross-plugin write events handled inside the Core JVM
 * (SINGLE_COMPANY in-process deployments and tests). In SaaS deployments the
 * target plugin consumes the Kafka topic with its own consumer group instead;
 * Core never writes another plugin's schema.
 */
public interface CrossPluginWriteTargetHandler {

    /** Plugin key whose entities this handler can write (for example {@code catalog}). */
    String targetPlugin();

    /**
     * Applies the command in the current tenant-scoped transaction.
     *
     * @return the aggregate id written, when the target exposes one
     */
    Optional<String> apply(CrossPluginWriteCommand command) throws CrossPluginWriteException;
}
