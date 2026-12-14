package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;

/**
 * Strongly typed command handed to a target plugin applier. The tenant always
 * comes from the authenticated outbox event, never from the payload record.
 */
public record CrossPluginWriteCommand(
        UUID eventId,
        UUID tenantId,
        String producerPlugin,
        String targetPlugin,
        String targetEntity,
        JsonNode record,
        String idempotencyKey,
        String traceId) {
}
