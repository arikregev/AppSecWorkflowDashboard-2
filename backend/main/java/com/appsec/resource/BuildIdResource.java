package com.appsec.resource;

import com.appsec.service.WorkflowQueryService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * REST endpoint for build ID operations.
 */
@Path("/buildIds")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class BuildIdResource {
    private static final Logger LOGGER = Logger.getLogger(BuildIdResource.class.getName());

    @Inject
    WorkflowQueryService workflowQueryService;

    /**
     * Get distinct build IDs for a CSI and component.
     */
    @GET
    public Response getBuildIds(
            @QueryParam("csiId") String csiId,
            @QueryParam("componentName") String componentName) {
        try {
            if (csiId == null || csiId.isEmpty() || componentName == null || componentName.isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("error", "csiId and componentName parameters are required"))
                        .build();
            }

            List<String> buildIds = workflowQueryService.getDistinctBuildIds(csiId, componentName);
            return Response.ok(buildIds).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting build IDs: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get build IDs: " + e.getMessage()))
                    .build();
        }
    }
}

