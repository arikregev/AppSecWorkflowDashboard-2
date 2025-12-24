package com.appsec.resource;

import com.appsec.service.WorkflowQueryService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * REST endpoint for scanning tool operations.
 */
@Path("/scanningTools")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class ScanningToolResource {
    private static final Logger LOGGER = Logger.getLogger(ScanningToolResource.class.getName());

    @Inject
    WorkflowQueryService workflowQueryService;

    /**
     * Get distinct scanning tools.
     */
    @GET
    public Response getScanningTools(
            @QueryParam("csiId") String csiId,
            @QueryParam("componentName") String componentName) {
        try {
            List<String> tools = workflowQueryService.getDistinctScanningTools(
                    Optional.ofNullable(csiId),
                    Optional.ofNullable(componentName)
            );
            return Response.ok(tools).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting scanning tools: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get scanning tools: " + e.getMessage()))
                    .build();
        }
    }
}

