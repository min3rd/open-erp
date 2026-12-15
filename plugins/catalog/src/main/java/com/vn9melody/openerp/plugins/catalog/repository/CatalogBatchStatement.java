package com.vn9melody.openerp.plugins.catalog.repository;

import java.util.Map;

/** Typed batch statement pairing a query id with positional parameters. */
public record CatalogBatchStatement(String queryId, Map<String, ?> params) {
}
