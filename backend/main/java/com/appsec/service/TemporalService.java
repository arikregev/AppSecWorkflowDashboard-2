package com.appsec.service;

import io.temporal.api.common.v1.WorkflowExecution;
import io.temporal.api.enums.v1.WorkflowExecutionStatus;
import io.temporal.api.workflowservice.v1.DescribeWorkflowExecutionRequest;
import io.temporal.api.workflowservice.v1.DescribeWorkflowExecutionResponse;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowStub;
import io.temporal.common.RetryOptions;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeoutException;
import java.util.logging.Logger;

/**
 * Service to interact with Temporal SDK.
 * Fetches workflow execution, input, activities, and exceptions.
 */
@ApplicationScoped
public class TemporalService {
    private static final Logger LOGGER = Logger.getLogger(TemporalService.class.getName());

    @Inject
    WorkflowClient workflowClient;

    /**
     * Get workflow execution info.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional, can be null)
     * @return WorkflowExecutionInfo with status and details
     */
    public WorkflowExecutionInfo getWorkflowExecution(String workflowId, String runId) {
        try {
            WorkflowStub workflowStub;
            if (runId != null && !runId.isEmpty()) {
                WorkflowExecution execution = WorkflowExecution.newBuilder()
                    .setWorkflowId(workflowId)
                    .setRunId(runId)
                    .build();
                workflowStub = workflowClient.newUntypedWorkflowStub(execution, Optional.empty());
            } else {
                // Use WorkflowOptions for single workflowId
                io.temporal.client.WorkflowOptions options = io.temporal.client.WorkflowOptions.newBuilder()
                    .setWorkflowId(workflowId)
                    .build();
                workflowStub = workflowClient.newUntypedWorkflowStub(workflowId, options);
            }

            // Get workflow execution description
            DescribeWorkflowExecutionRequest request = DescribeWorkflowExecutionRequest.newBuilder()
                .setNamespace(workflowClient.getOptions().getNamespace())
                .setExecution(WorkflowExecution.newBuilder()
                    .setWorkflowId(workflowId)
                    .setRunId(runId != null ? runId : "")
                    .build())
                .build();

            DescribeWorkflowExecutionResponse response = workflowClient.getWorkflowServiceStubs()
                .blockingStub()
                .describeWorkflowExecution(request);

            WorkflowExecutionInfo info = new WorkflowExecutionInfo();
            info.setWorkflowId(workflowId);
            info.setRunId(response.getWorkflowExecutionInfo().getExecution().getRunId());
            info.setStatus(mapStatus(response.getWorkflowExecutionInfo().getStatus()));
            
            // Extract timestamps
            if (response.getWorkflowExecutionInfo().hasStartTime()) {
                info.setStartedAt(Instant.ofEpochSecond(
                    response.getWorkflowExecutionInfo().getStartTime().getSeconds(),
                    response.getWorkflowExecutionInfo().getStartTime().getNanos()));
            }
            
            if (response.getWorkflowExecutionInfo().hasCloseTime()) {
                info.setCompletedAt(Instant.ofEpochSecond(
                    response.getWorkflowExecutionInfo().getCloseTime().getSeconds(),
                    response.getWorkflowExecutionInfo().getCloseTime().getNanos()));
            }

            return info;
        } catch (Exception e) {
            LOGGER.severe(String.format("Error fetching workflow execution for workflowId=%s, runId=%s: %s", 
                workflowId, runId, e.getMessage()));
            throw new RuntimeException("Failed to fetch workflow execution", e);
        }
    }

    /**
     * Get workflow status.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional)
     * @return The workflow status as String
     */
    public String getWorkflowStatus(String workflowId, String runId) {
        WorkflowExecutionInfo info = getWorkflowExecution(workflowId, runId);
        return info.getStatus();
    }

    /**
     * Check if workflow is in terminal state.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional)
     * @return true if workflow is completed, failed, cancelled, or timed out
     */
    public boolean isTerminalState(String workflowId, String runId) {
        String status = getWorkflowStatus(workflowId, runId);
        return "COMPLETED".equals(status) || 
               "FAILED".equals(status) || 
               "CANCELLED".equals(status) || 
               "TIMED_OUT".equals(status);
    }

    /**
     * Get workflow input from workflow stub.
     * Note: This requires the workflow to expose input via a query or signal.
     * For now, we'll return null and handle input extraction from history if needed.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional)
     * @return Map containing workflow input, or null if not available
     */
    public Map<String, Object> getWorkflowInput(String workflowId, String runId) {
        // Input extraction from history would require parsing workflow history events
        // For now, return null - input should be provided in Kafka message
        return null;
    }

    /**
     * Get workflow exception from failed workflows.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional)
     * @return Exception details as Map, or null if no exception
     */
    public Map<String, Object> getWorkflowException(String workflowId, String runId) {
        try {
            WorkflowExecutionInfo info = getWorkflowExecution(workflowId, runId);
            if (!"FAILED".equals(info.getStatus())) {
                return null;
            }

            // Exception details would need to be extracted from workflow history
            // For now, return a basic exception structure
            Map<String, Object> exception = new HashMap<>();
            exception.put("type", "WorkflowFailure");
            exception.put("message", "Workflow execution failed");
            return exception;
        } catch (Exception e) {
            LOGGER.warning(String.format("Error getting workflow exception for workflowId=%s: %s", 
                workflowId, e.getMessage()));
            return null;
        }
    }

    /**
     * Get workflow activities.
     * Note: Activity details require parsing workflow history.
     * This is a placeholder - full implementation would parse history events.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional)
     * @return List of activity info (empty for now, to be implemented with history parsing)
     */
    public List<ActivityExecutionInfo> getWorkflowActivities(String workflowId, String runId) {
        // Full implementation would require parsing workflow history events
        // This is a placeholder - ActivityMappingService will handle this
        return List.of();
    }

    /**
     * Map Temporal WorkflowExecutionStatus to String.
     */
    private String mapStatus(WorkflowExecutionStatus status) {
        if (status == null) {
            return "UNKNOWN";
        }
        return status.name();
    }

    /**
     * Workflow execution info holder.
     */
    public static class WorkflowExecutionInfo {
        private String workflowId;
        private String runId;
        private String status;
        private Instant startedAt;
        private Instant completedAt;

        public String getWorkflowId() {
            return workflowId;
        }

        public void setWorkflowId(String workflowId) {
            this.workflowId = workflowId;
        }

        public String getRunId() {
            return runId;
        }

        public void setRunId(String runId) {
            this.runId = runId;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public Instant getStartedAt() {
            return startedAt;
        }

        public void setStartedAt(Instant startedAt) {
            this.startedAt = startedAt;
        }

        public Instant getCompletedAt() {
            return completedAt;
        }

        public void setCompletedAt(Instant completedAt) {
            this.completedAt = completedAt;
        }
    }

    /**
     * Activity execution info holder.
     */
    public static class ActivityExecutionInfo {
        private String activityId;
        private String activityType;
        private String status;
        private Instant startedAt;
        private Instant completedAt;
        private Map<String, Object> result;
        private String exception;

        // Getters and setters
        public String getActivityId() {
            return activityId;
        }

        public void setActivityId(String activityId) {
            this.activityId = activityId;
        }

        public String getActivityType() {
            return activityType;
        }

        public void setActivityType(String activityType) {
            this.activityType = activityType;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public Instant getStartedAt() {
            return startedAt;
        }

        public void setStartedAt(Instant startedAt) {
            this.startedAt = startedAt;
        }

        public Instant getCompletedAt() {
            return completedAt;
        }

        public void setCompletedAt(Instant completedAt) {
            this.completedAt = completedAt;
        }

        public Map<String, Object> getResult() {
            return result;
        }

        public void setResult(Map<String, Object> result) {
            this.result = result;
        }

        public String getException() {
            return exception;
        }

        public void setException(String exception) {
            this.exception = exception;
        }
    }
}

