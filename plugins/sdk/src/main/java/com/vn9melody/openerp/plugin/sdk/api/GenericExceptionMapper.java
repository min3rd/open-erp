package com.vn9melody.openerp.plugin.sdk.api;

import jakarta.annotation.Priority;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;
import org.jboss.logging.Logger;

@Provider
@Priority(5000)
public class GenericExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(GenericExceptionMapper.class);

    @Override
    public Response toResponse(Throwable exception) {
        LOG.error("Unhandled plugin exception", exception);
        ApiException error = new ApiException(500, ErrorCode.INTERNAL_ERROR,
            "Unexpected catalog plugin error", Map.of());
        return Response.status(500)
            .type(MediaType.APPLICATION_JSON_TYPE)
            .entity(ApiErrorResponse.from(error))
            .build();
    }
}
