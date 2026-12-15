package com.vn9melody.openerp.plugins.spi;

/**
 * Fail-closed schema resolution error raised by the shared SPI. The Core
 * backend translates it into its canonical {@code ApiException} in the thin
 * adapter layer; plugins surface it through their own exception mapper.
 */
public class SchemaResolutionException extends RuntimeException {

    public SchemaResolutionException(String message) {
        super(message);
    }
}
