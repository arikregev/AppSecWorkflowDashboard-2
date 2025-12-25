package com.appsec.resource;

import com.appsec.dao.CsiDao;
import com.appsec.model.Csi;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jdbi.v3.core.Jdbi;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * REST endpoint for CSI operations.
 */
@Path("/csis")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class CsiResource {
    private static final Logger LOGGER = Logger.getLogger(CsiResource.class.getName());

    @Inject
    Jdbi jdbi;

    /**
     * Get all CSIs.
     */
    @GET
    public Response getCsis() {
        try {
            CsiDao csiDao = jdbi.onDemand(CsiDao.class);
            List<Csi> csis = csiDao.findAll();
            
            // Map to frontend format: { id: string, name: string, components: string[] }
            List<Map<String, Object>> csiList = csis.stream()
                    .map(csi -> {
                        Map<String, Object> map = new HashMap<>();
                        // Frontend expects: id (csi_id as string), name (csi_id or sector), components (empty array for now)
                        String csiIdStr = csi.getCsiId() != null ? csi.getCsiId().toString() : "";
                        map.put("id", csiIdStr);
                        // Use csi_id as name, or sector if available
                        map.put("name", csi.getSector() != null && !csi.getSector().isEmpty() 
                                ? csi.getSector() 
                                : csiIdStr);
                        map.put("components", new java.util.ArrayList<>()); // Empty for now, can be populated from source table if needed
                        return map;
                    })
                    .collect(Collectors.toList());
            
            return Response.ok(csiList).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting CSIs: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get CSIs: " + e.getMessage()))
                    .build();
        }
    }
}

