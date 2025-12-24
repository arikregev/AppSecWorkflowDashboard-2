package com.appsec.resource;

import com.appsec.dao.ActivityDao;
import com.appsec.dao.CsiDao;
import com.appsec.dao.RequestDao;
import com.appsec.dao.SourceDao;
import com.appsec.dao.WorkflowDao;
import com.appsec.dto.PaginatedResponseDTO;
import com.appsec.dto.WorkflowDTO;
import com.appsec.mapper.WorkflowMapper;
import com.appsec.model.Activity;
import com.appsec.model.Csi;
import com.appsec.model.Request;
import com.appsec.model.Source;
import com.appsec.model.Workflow;
import com.appsec.service.WorkflowQueryService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jdbi.v3.core.Jdbi;

import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * REST endpoint for workflow operations.
 * Matches frontend API expectations.
 */
@Path("/workflows")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WorkflowResource {
    private static final Logger LOGGER = Logger.getLogger(WorkflowResource.class.getName());

    @Inject
    Jdbi jdbi;

    @Inject
    WorkflowQueryService workflowQueryService;

    @Inject
    WorkflowMapper workflowMapper;

    /**
     * Get workflows with filtering and pagination.
     */
    @GET
    public Response getWorkflows(
            @QueryParam("csi") String csi,
            @QueryParam("componentName") String componentName,
            @QueryParam("buildId") String buildId,
            @QueryParam("scanningTool") String scanningTool,
            @QueryParam("status") String status,
            @QueryParam("excludeStatus") String excludeStatus,
            @QueryParam("scanType") String scanType,
            @QueryParam("branchName") String branchName,
            @QueryParam("search") String search,
            @QueryParam("page") @DefaultValue("1") int page,
            @QueryParam("pageSize") @DefaultValue("25") int pageSize) {
        try {
            List<Workflow> workflows = workflowQueryService.findWorkflows(
                    Optional.ofNullable(csi),
                    Optional.ofNullable(componentName),
                    Optional.ofNullable(buildId),
                    Optional.ofNullable(scanningTool),
                    Optional.ofNullable(status),
                    Optional.ofNullable(excludeStatus),
                    Optional.ofNullable(scanType),
                    Optional.ofNullable(branchName),
                    Optional.ofNullable(search),
                    page,
                    pageSize
            );

            long total = workflowQueryService.countWorkflows(
                    Optional.ofNullable(csi),
                    Optional.ofNullable(componentName),
                    Optional.ofNullable(buildId),
                    Optional.ofNullable(scanningTool),
                    Optional.ofNullable(status),
                    Optional.ofNullable(excludeStatus),
                    Optional.ofNullable(scanType),
                    Optional.ofNullable(branchName),
                    Optional.ofNullable(search)
            );

            // Map to DTOs with denormalized data
            List<WorkflowDTO> workflowDTOs = workflows.stream()
                    .map(this::mapToDTO)
                    .collect(Collectors.toList());

            PaginatedResponseDTO<WorkflowDTO> response = new PaginatedResponseDTO<>();
            response.setData(workflowDTOs);
            response.setTotal(total);
            response.setPage(page);
            response.setPageSize(pageSize);
            response.setTotalPages((int) Math.ceil((double) total / pageSize));

            return Response.ok(response).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting workflows: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get workflows: " + e.getMessage()))
                    .build();
        }
    }

    /**
     * Get workflow by ID.
     */
    @GET
    @Path("/{id}")
    public Response getWorkflow(@PathParam("id") String id) {
        try {
            UUID workflowId = UUID.fromString(id);
            Optional<Workflow> workflowOpt = workflowQueryService.findById(workflowId);
            
            if (workflowOpt.isEmpty()) {
                return Response.status(Response.Status.NOT_FOUND)
                        .entity(Map.of("error", "Workflow not found"))
                        .build();
            }

            WorkflowDTO dto = mapToDTO(workflowOpt.get());
            return Response.ok(dto).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Invalid workflow ID format"))
                    .build();
        } catch (Exception e) {
            LOGGER.severe("Error getting workflow: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get workflow: " + e.getMessage()))
                    .build();
        }
    }

    /**
     * Map Workflow entity to DTO with denormalized data.
     */
    private WorkflowDTO mapToDTO(Workflow workflow) {
        WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
        RequestDao requestDao = jdbi.onDemand(RequestDao.class);
        SourceDao sourceDao = jdbi.onDemand(SourceDao.class);
        CsiDao csiDao = jdbi.onDemand(CsiDao.class);
        ActivityDao activityDao = jdbi.onDemand(ActivityDao.class);

        Request request = null;
        Source source = null;
        Csi csi = null;
        List<Activity> activities = new ArrayList<>();

        if (workflow.getRequestId() != null) {
            request = requestDao.findById(workflow.getRequestId()).orElse(null);
            if (request != null && request.getSourceId() != null) {
                source = sourceDao.findById(request.getSourceId()).orElse(null);
                if (source != null && source.getCsiId() != null) {
                    csi = csiDao.findById(source.getCsiId()).orElse(null);
                }
            }
        }

        if (workflow.getId() != null) {
            activities = activityDao.findByWorkflowId(workflow.getId());
        }

        return workflowMapper.toDTO(workflow, request, source, csi, activities);
    }
}

