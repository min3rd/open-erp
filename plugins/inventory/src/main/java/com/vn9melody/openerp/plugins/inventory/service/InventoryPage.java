package com.vn9melody.openerp.plugins.inventory.service;

import java.util.List;

/** Internal typed page result for services that filter in memory before pagination. */
public record InventoryPage<T>(List<T> items, long totalItems) {}
