package com.appsec.service;

import com.appsec.model.Activity;
import com.appsec.service.TemporalService.ActivityExecutionInfo;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Service to map Temporal ActivityExecutionInfo to Activity entities.
 */
@ApplicationScoped
public class ActivityMappingService {

    /**
     * Map Temporal ActivityExecutionInfo to Activity entity.
     * 
     * @param activityInfo The Temporal activity execution info
     * @param workflowId The workflow UUID
     * @return Activity entity
     */
    public Activity toActivity(ActivityExecutionInfo activityInfo, UUID workflowId) {
        Activity activity = new Activity();
        
        activity.setId(UUID.randomUUID());
        activity.setWorkflowId(workflowId);
        activity.setActivityId(activityInfo.getActivityId());
        activity.setActivityType(activityInfo.getActivityType());
        activity.setStatus(activityInfo.getStatus());
        
        // Convert Instant to OffsetDateTime
        if (activityInfo.getStartedAt() != null) {
            activity.setStartedAt(activityInfo.getStartedAt().atOffset(java.time.ZoneOffset.UTC));
        }
        
        if (activityInfo.getCompletedAt() != null) {
            activity.setCompletedAt(activityInfo.getCompletedAt().atOffset(java.time.ZoneOffset.UTC));
        }
        
        // Calculate duration
        if (activity.getStartedAt() != null && activity.getCompletedAt() != null) {
            long durationSeconds = java.time.Duration.between(
                activity.getStartedAt(), 
                activity.getCompletedAt()
            ).getSeconds();
            activity.setDurationSeconds((int) durationSeconds);
        }
        
        // Set result as JSONB Map
        Map<String, Object> resultMap = new HashMap<>();
        if (activityInfo.getResult() != null) {
            resultMap.putAll(activityInfo.getResult());
        }
        // Add input/output if available
        if (activityInfo.getResult() != null) {
            resultMap.put("output", activityInfo.getResult());
        }
        activity.setResult(resultMap);
        
        // Set exception
        activity.setException(activityInfo.getException());
        
        return activity;
    }

    /**
     * Map activity status from Temporal format to our format.
     * 
     * @param temporalStatus The Temporal activity status
     * @return Our activity status string
     */
    public String mapActivityStatus(String temporalStatus) {
        if (temporalStatus == null) {
            return "UNKNOWN";
        }
        // Map Temporal statuses to our statuses
        return switch (temporalStatus.toUpperCase()) {
            case "SCHEDULED" -> "SCHEDULED";
            case "STARTED" -> "RUNNING";
            case "COMPLETED" -> "COMPLETED";
            case "FAILED" -> "FAILED";
            case "CANCELED", "CANCELLED" -> "CANCELLED";
            case "TIMED_OUT" -> "TIMED_OUT";
            default -> temporalStatus;
        };
    }
}

