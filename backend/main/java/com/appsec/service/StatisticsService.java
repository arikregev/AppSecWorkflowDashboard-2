package com.appsec.service;

import com.appsec.dao.WorkflowDao;
import com.appsec.dto.StatisticsDTO;
import com.appsec.service.ScanReferenceConfigCacheService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Service for aggregating workflow statistics.
 * Supports ScanReferenceConfig caching.
 */
@ApplicationScoped
public class StatisticsService {
    private static final Logger LOGGER = Logger.getLogger(StatisticsService.class.getName());

    @Inject
    Jdbi jdbi;

    @Inject
    ScanReferenceConfigCacheService scanReferenceConfigCacheService;

    /**
     * Get statistics for workflows.
     * 
     * @param csiIds Optional list of CSI IDs to filter by
     * @param timeRange Optional time range (e.g., "7d", "30d", "90d")
     * @return StatisticsDTO with aggregated data
     */
    public StatisticsDTO getStatistics(Optional<List<String>> csiIds, Optional<String> timeRange) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            
            // Calculate time range if provided
            Optional<OffsetDateTime> startTime = calculateStartTime(timeRange);
            String csiIdsStr = csiIds.map(ids -> String.join(",", ids)).orElse(null);
            String startTimeStr = startTime.map(OffsetDateTime::toString).orElse(null);
            
            // Get total count
            long total = workflowDao.countWithFilters(
                    csiIdsStr, null, null, null, null, null, null, null, null
            );
            
            // Get aggregated statistics
            Map<String, Long> byStatus = convertCountsToMap(workflowDao.getStatusCounts(csiIdsStr, startTimeStr), "status");
            Map<String, Long> byCsi = convertCountsToMap(workflowDao.getCsiCounts(csiIdsStr, startTimeStr), "csi");
            Map<String, Long> byComponent = convertCountsToMap(workflowDao.getComponentCounts(csiIdsStr, startTimeStr), "component");
            Map<String, Long> byScanningTool = convertCountsToMap(workflowDao.getScanningToolCounts(csiIdsStr, startTimeStr), "tool");
            Map<String, Long> byScanType = convertCountsToMap(workflowDao.getScanTypeCounts(csiIdsStr, startTimeStr), "scan_type");
            
            StatisticsDTO dto = new StatisticsDTO();
            dto.setTotalWorkflows(total);
            dto.setByStatus(byStatus);
            dto.setByCsi(byCsi);
            dto.setByComponent(byComponent);
            dto.setByScanningTool(byScanningTool);
            dto.setByScanType(byScanType);
            
            return dto;
        } catch (Exception e) {
            LOGGER.severe("Error getting statistics: " + e.getMessage());
            throw new RuntimeException("Failed to get statistics", e);
        }
    }
    
    @SuppressWarnings("unchecked")
    private Map<String, Long> convertCountsToMap(List<Map<String, Object>> counts, String keyField) {
        Map<String, Long> result = new HashMap<>();
        for (Map<String, Object> row : counts) {
            Object key = row.get(keyField);
            Object count = row.get("count");
            if (key != null && count != null) {
                result.put(key.toString(), ((Number) count).longValue());
            }
        }
        return result;
    }

    private Optional<OffsetDateTime> calculateStartTime(Optional<String> timeRange) {
        if (timeRange.isEmpty()) {
            return Optional.empty();
        }
        
        String range = timeRange.get().toLowerCase();
        OffsetDateTime now = OffsetDateTime.now();
        
        if (range.endsWith("d")) {
            int days = Integer.parseInt(range.substring(0, range.length() - 1));
            return Optional.of(now.minusDays(days));
        } else if (range.endsWith("h")) {
            int hours = Integer.parseInt(range.substring(0, range.length() - 1));
            return Optional.of(now.minusHours(hours));
        } else if (range.endsWith("m")) {
            int minutes = Integer.parseInt(range.substring(0, range.length() - 1));
            return Optional.of(now.minusMinutes(minutes));
        }
        
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Long> convertToMap(Object data) {
        if (data == null) {
            return new HashMap<>();
        }
        if (data instanceof Map) {
            return ((Map<String, Object>) data).entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> ((Number) e.getValue()).longValue()
                    ));
        }
        return new HashMap<>();
    }
}

