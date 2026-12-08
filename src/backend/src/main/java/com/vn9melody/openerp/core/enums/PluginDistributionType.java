package com.vn9melody.openerp.core.enums;

/**
 * Plugin artifact distribution channel (DES-03-API section 3.1).
 */
public enum PluginDistributionType {
    DOCKER_HUB,
    IMAGE_REGISTRY,
    JAR_BUNDLE,
    /** Sprint 20 / FEAT-68: build-time composition inside the Core JVM. */
    IN_PROCESS;
}
