package com.appsec.resource;

import com.appsec.service.WorkflowSyncService;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * REST endpoint to manually trigger workflow synchronization.
 */
@Path("/workflows")
public class WorkflowSyncResource {
    private static final Logger LOGGER = Logger.getLogger(WorkflowSyncResource.class.getName());

    @Inject
    WorkflowSyncService workflowSyncService;

    /**
     * Manually trigger sync for a specific workflow.
     * 
     * @param workflowId The workflow ID to sync
     * @return Response indicating success or failure
     */
    @POST
    @Path("/{workflowId}/sync")
    @Produces(MediaType.APPLICATION_JSON)
    public Response syncWorkflow(@PathParam("workflowId") String workflowId) {
        try {
            boolean synced = workflowSyncService.syncWorkflowById(workflowId);
            
            Map<String, Object> response = new HashMap<>();
            if (synced) {
                response.put("success", true);
                response.put("message", "Workflow sync triggered successfully");
                response.put("workflow_id", workflowId);
                return Response.ok(response).build();
            } else {
                response.put("success", false);
                response.put("message", "Workflow not found in database");
                response.put("workflow_id", workflowId);
                return Response.status(Response.Status.NOT_FOUND).entity(response).build();
            }
        } catch (Exception e) {
            LOGGER.severe("Error triggering workflow sync: " + e.getMessage());
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error syncing workflow: " + e.getMessage());
            response.put("workflow_id", workflowId);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(response).build();
        }
    }
}

