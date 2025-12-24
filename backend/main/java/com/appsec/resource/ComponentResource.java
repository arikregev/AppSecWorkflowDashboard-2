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
 * REST endpoint for component operations.
 */
@Path("/components")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class ComponentResource {
    private static final Logger LOGGER = Logger.getLogger(ComponentResource.class.getName());

    @Inject
    WorkflowQueryService workflowQueryService;

    /**
     * Get distinct component names for a CSI.
     */
    @GET
    public Response getComponents(@QueryParam("csiId") String csiId) {
        try {
            if (csiId == null || csiId.isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("error", "csiId parameter is required"))
                        .build();
            }

            List<String> components = workflowQueryService.getDistinctComponents(csiId);
            return Response.ok(components).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting components: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get components: " + e.getMessage()))
                    .build();
        }
    }
}

