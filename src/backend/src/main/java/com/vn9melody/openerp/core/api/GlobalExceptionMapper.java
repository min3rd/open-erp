package com.vn9melody.openerp.core.api;

import jakarta.annotation.Priority;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

@Provider
@Priority(1)
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {
    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class);

    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof ApiException apiEx) {
            LOG.debugf("ApiException handled: code=%s, status=%d, message=%s", 
                apiEx.getCode(), apiEx.getStatusCode(), apiEx.getMessage());
            ApiErrorResponse error = new ApiErrorResponse(apiEx.getCode(), apiEx.getMessage(), apiEx.getParams(), apiEx.getErrors());
            // Error envelopes are always JSON even when the matched resource method
            // declares a non-JSON @Produces (e.g. the avatar binary download).
            return Response.status(apiEx.getStatusCode()).type(MediaType.APPLICATION_JSON).entity(error).build();
        }

        LOG.error("Unhandled exception caught by GlobalExceptionMapper", exception);
        ApiErrorResponse fallback = new ApiErrorResponse(
            ErrorCode.INTERNAL_SERVER_ERROR, 
            "An unexpected internal error occurred"
        );
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR).type(MediaType.APPLICATION_JSON).entity(fallback).build();
    }
}
