package com.appsec.resource;

import com.appsec.dto.StatisticsDTO;
import com.appsec.service.StatisticsService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * REST endpoint for statistics operations.
 */
@Path("/statistics")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class StatisticsResource {
    private static final Logger LOGGER = Logger.getLogger(StatisticsResource.class.getName());

    @Inject
    StatisticsService statisticsService;

    /**
     * Get workflow statistics.
     */
    @GET
    public Response getStatistics(
            @QueryParam("csiIds") String csiIds,
            @QueryParam("timeRange") String timeRange) {
        try {
            Optional<List<String>> csiIdsList = Optional.empty();
            if (csiIds != null && !csiIds.isEmpty()) {
                csiIdsList = Optional.of(
                        Arrays.stream(csiIds.split(","))
                                .map(String::trim)
                                .filter(s -> !s.isEmpty())
                                .collect(Collectors.toList())
                );
            }

            StatisticsDTO statistics = statisticsService.getStatistics(
                    csiIdsList,
                    Optional.ofNullable(timeRange)
            );

            return Response.ok(statistics).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting statistics: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get statistics: " + e.getMessage()))
                    .build();
        }
    }
}

