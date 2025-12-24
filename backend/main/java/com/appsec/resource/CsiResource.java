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
            
            // Map to frontend format (CSI array with csi_id as string)
            List<Map<String, Object>> csiList = csis.stream()
                    .map(csi -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("csi_id", csi.getCsiId() != null ? csi.getCsiId().toString() : "");
                        map.put("status", csi.getStatus() != null ? csi.getStatus() : "");
                        map.put("sector", csi.getSector() != null ? csi.getSector() : "");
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

