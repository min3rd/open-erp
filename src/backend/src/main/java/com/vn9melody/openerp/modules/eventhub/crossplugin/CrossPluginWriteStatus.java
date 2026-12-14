package com.vn9melody.openerp.modules.eventhub.crossplugin;

/**
 * Settlement status of a cross-plugin write request as seen by the producer
 * (DES-API 1.2 §3.2). Internal contract only: the form plugin maps
 * {@code APPLIED}/{@code FAILED} onto its own {@code FormEntityWriteStatus}.
 */
public enum CrossPluginWriteStatus {

    /** The request event exists but no settlement has been written yet. */
    PENDING,
    /** The target applier committed the record. */
    APPLIED,
    /** The target rejected the record, exhausted retries, timed out or was unavailable. */
    FAILED,
    /** No request event is visible to this producer/tenant (retention or another owner). */
    NOT_FOUND
}
