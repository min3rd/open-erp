package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Segregation-of-duties (AC-21): maker and checker must be different actors. */
@ApplicationScoped
public class SodGuard {

    public void requireDistinct(UUID makerId, UUID checkerId, UUID actorId, String action) {
        if (makerId != null && checkerId != null && makerId.equals(checkerId)) {
            throw InventorySupport.sod(actorId, makerId, checkerId, action);
        }
    }
}
