package com.appsec.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Global exception handler for REST endpoints.
 * Handles all exceptions and returns appropriate HTTP responses.
 */
@Provider
public class GlobalExceptionHandler implements ExceptionMapper<Exception> {
    private static final Logger LOGGER = Logger.getLogger(GlobalExceptionHandler.class.getName());

    @Override
    public Response toResponse(Exception exception) {
        LOGGER.severe("Unhandled exception: " + exception.getMessage());
        exception.printStackTrace();

        Map<String, String> errorResponse = new HashMap<>();
        errorResponse.put("error", exception.getMessage() != null ? exception.getMessage() : "Internal server error");
        errorResponse.put("type", exception.getClass().getSimpleName());

        Response.Status status = Response.Status.INTERNAL_SERVER_ERROR;

        if (exception instanceof IllegalArgumentException) {
            status = Response.Status.BAD_REQUEST;
        } else if (exception instanceof jakarta.ws.rs.NotFoundException) {
            status = Response.Status.NOT_FOUND;
        } else if (exception instanceof jakarta.ws.rs.NotAuthorizedException) {
            status = Response.Status.UNAUTHORIZED;
        } else if (exception instanceof jakarta.ws.rs.ForbiddenException) {
            status = Response.Status.FORBIDDEN;
        }

        return Response.status(status)
                .entity(errorResponse)
                .build();
    }
}

