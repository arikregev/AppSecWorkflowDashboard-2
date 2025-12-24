package com.appsec.mapper;

import com.appsec.dto.ActivityDTO;
import com.appsec.dto.WorkflowDTO;
import com.appsec.model.Activity;
import com.appsec.model.Csi;
import com.appsec.model.Request;
import com.appsec.model.Source;
import com.appsec.model.Workflow;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Maps Entity to DTO with denormalization logic.
 * Extracts csi, componentName, buildId from request → source → csi relationships.
 * Extracts repositoryUrl, branchName, gitCommitId from request and workflow.input.
 */
@ApplicationScoped
public class WorkflowMapper {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Map Workflow entity to DTO with denormalized fields.
     */
    public WorkflowDTO toDTO(Workflow workflow, Request request, Source source, Csi csi, List<Activity> activities) {
        WorkflowDTO dto = new WorkflowDTO();
        
        // Basic workflow fields
        dto.setId(workflow.getId() != null ? workflow.getId().toString() : null);
        dto.setWorkflowId(workflow.getWorkflowId());
        dto.setRunId(workflow.getRunId());
        dto.setScanningTool(workflow.getScanningTool());
        dto.setScanType(workflow.getScanType());
        dto.setStatus(workflow.getStatus());
        dto.setResult(workflow.getResult());
        dto.setInput(workflow.getInput());
        dto.setStartedAt(workflow.getStartedAt());
        dto.setCompletedAt(workflow.getCompletedAt());
        dto.setCreatedAt(workflow.getCreatedAt());
        dto.setUpdatedAt(workflow.getUpdatedAt());
        
        // Request ID
        if (request != null) {
            dto.setRequestId(request.getRequestId());
        }
        
        // Denormalized fields from relationships
        if (csi != null && csi.getCsiId() != null) {
            dto.setCsi(csi.getCsiId().toString());
        }
        
        if (source != null) {
            dto.setComponentName(source.getComponentId());
            dto.setRepositoryUrl(source.getRepositoryUrl());
        }
        
        if (request != null) {
            dto.setBuildId(request.getBuildId());
            dto.setBranchName(request.getBranchName());
            dto.setGitCommitId(request.getGitCommitId());
        }
        
        // Extract exception from result JSONB if present
        if (workflow.getResult() != null) {
            Object exceptionObj = workflow.getResult().get("exception");
            if (exceptionObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> exceptionMap = (Map<String, Object>) exceptionObj;
                dto.setException(exceptionMap);
            }
        }
        
        // Map activities
        if (activities != null && !activities.isEmpty()) {
            List<ActivityDTO> activityDTOs = new ArrayList<>();
            for (Activity activity : activities) {
                activityDTOs.add(toActivityDTO(activity));
            }
            dto.setActivities(activityDTOs);
        }
        
        return dto;
    }

    /**
     * Map Activity entity to ActivityDTO.
     */
    public ActivityDTO toActivityDTO(Activity activity) {
        ActivityDTO dto = new ActivityDTO();
        
        dto.setId(activity.getId() != null ? activity.getId().toString() : null);
        dto.setName(activity.getActivityType());
        dto.setStatus(activity.getStatus());
        dto.setStartTime(activity.getStartedAt());
        dto.setEndTime(activity.getCompletedAt());
        dto.setScheduledTime(activity.getStartedAt()); // Use started_at as scheduled time
        
        // Calculate duration
        if (activity.getDurationSeconds() != null) {
            dto.setDuration(activity.getDurationSeconds().longValue());
        } else if (activity.getStartedAt() != null && activity.getCompletedAt() != null) {
            Duration duration = Duration.between(activity.getStartedAt(), activity.getCompletedAt());
            dto.setDuration(duration.getSeconds());
        }
        
        // Extract error from exception field
        dto.setError(activity.getException());
        
        // Extract input/output from result JSONB
        if (activity.getResult() != null) {
            Object inputObj = activity.getResult().get("input");
            if (inputObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> inputMap = (Map<String, Object>) inputObj;
                dto.setInput(inputMap);
            }
            
            Object outputObj = activity.getResult().get("output");
            if (outputObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> outputMap = (Map<String, Object>) outputObj;
                dto.setOutput(outputMap);
            }
        }
        
        // Retry count (if available in result)
        if (activity.getResult() != null) {
            Object retryCountObj = activity.getResult().get("retryCount");
            if (retryCountObj instanceof Number) {
                dto.setRetryCount(((Number) retryCountObj).intValue());
            }
        }
        
        return dto;
    }
}

