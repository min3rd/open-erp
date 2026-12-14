package com.vn9melody.openerp.modules.eventhub.crossplugin;

import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.PRODUCER_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_ENTITY;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TARGET_PLUGIN;
import static com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteTestSupport.TENANT_A;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.vn9melody.openerp.core.api.ApiException;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-610 fail-closed: without the transactional outbox the producer must
 * reject the write instead of falling back to a REST proxy or writing out of
 * band.
 */
@QuarkusTest
class CrossPluginWriteOutboxDisabledTest {

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    EntityManager entityManager;

    @BeforeEach
    @Transactional
    void setUp() {
        CrossPluginWriteTestSupport.cleanup(entityManager);
        CrossPluginWriteTestSupport.seedRegistry(entityManager, TARGET_ENTITY);
    }

    @Test
    @DisplayName("outbox disabled -> 503 CROSS_PLUGIN_WRITE_OUTBOX_DISABLED")
    void outboxDisabledFailsClosed() {
        ApiException failure = assertThrows(ApiException.class, () ->
                QuarkusTransaction.requiringNew().run(() ->
                        writeService.request(TENANT_A, PRODUCER_PLUGIN, TARGET_PLUGIN, TARGET_ENTITY,
                                CrossPluginWriteTestSupport.record(
                                        new com.fasterxml.jackson.databind.ObjectMapper()),
                                "disabled-" + UUID.randomUUID())));
        assertEquals(503, failure.getStatusCode());
        assertEquals(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OUTBOX_DISABLED, failure.getCode());
    }
}
