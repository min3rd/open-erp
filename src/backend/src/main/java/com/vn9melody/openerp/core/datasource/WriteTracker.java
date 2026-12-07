package com.vn9melody.openerp.core.datasource;

import jakarta.enterprise.context.RequestScoped;

/**
 * L1 read-your-writes guard (ADR-S19-002): once a request performs a mutation
 * every later read in the same request must use the write datasource.
 */
@RequestScoped
public class WriteTracker {

    private boolean wrote;

    public void markWrite() {
        this.wrote = true;
    }

    public boolean hasWritten() {
        return wrote;
    }

    public void reset() {
        this.wrote = false;
    }
}
