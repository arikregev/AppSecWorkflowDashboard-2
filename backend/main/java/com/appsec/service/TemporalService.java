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
     * Custom exception for workflow not found in Temporal.
     */
    public static class WorkflowNotFoundException extends RuntimeException {
        public WorkflowNotFoundException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Get workflow execution info.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional, can be null)
     * @return WorkflowExecutionInfo with status and details
     */
    public WorkflowExecutionInfo getWorkflowExecution(String workflowId, String runId) {
        try {
            LOGGER.info(String.format("Querying Temporal for workflow: workflowId=%s, runId=%s, namespace=%s", 
                workflowId, runId != null ? runId : "null", workflowClient.getOptions().getNamespace()));
            
            // If runId is null/empty, use ListWorkflowExecutions to find the latest execution
            if (runId == null || runId.isEmpty()) {
                LOGGER.info("runId is null/empty, using ListWorkflowExecutions to find latest execution");
                return getWorkflowExecutionByList(workflowId);
            }
            
            // Get workflow execution description with specific runId
            DescribeWorkflowExecutionRequest.Builder requestBuilder = DescribeWorkflowExecutionRequest.newBuilder()
                .setNamespace(workflowClient.getOptions().getNamespace());
            
            WorkflowExecution.Builder executionBuilder = WorkflowExecution.newBuilder()
                .setWorkflowId(workflowId)
                .setRunId(runId);
            
            LOGGER.info(String.format("Querying with specific runId: %s", runId));
            
            requestBuilder.setExecution(executionBuilder.build());
            DescribeWorkflowExecutionRequest request = requestBuilder.build();

            DescribeWorkflowExecutionResponse response = workflowClient.getWorkflowServiceStubs()
                .blockingStub()
                .describeWorkflowExecution(request);
            
            String returnedRunId = response.getWorkflowExecutionInfo().getExecution().getRunId();
            LOGGER.info(String.format("Temporal returned: workflowId=%s, runId=%s, status=%s", 
                workflowId, returnedRunId, response.getWorkflowExecutionInfo().getStatus()));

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
        } catch (io.grpc.StatusRuntimeException e) {
            // Check if it's a NOT_FOUND error
            if (e.getStatus().getCode() == io.grpc.Status.Code.NOT_FOUND) {
                LOGGER.warning(String.format("Workflow not found in Temporal: workflowId=%s, runId=%s, namespace=%s, error=%s", 
                    workflowId, runId != null ? runId : "null", workflowClient.getOptions().getNamespace(), e.getMessage()));
                throw new WorkflowNotFoundException("Workflow not found in Temporal: " + e.getMessage(), e);
            }
            LOGGER.severe(String.format("gRPC error fetching workflow execution for workflowId=%s, runId=%s, namespace=%s: %s", 
                workflowId, runId != null ? runId : "null", workflowClient.getOptions().getNamespace(), e.getMessage()));
            e.printStackTrace();
            throw new RuntimeException("Failed to fetch workflow execution", e);
        } catch (Exception e) {
            LOGGER.severe(String.format("Error fetching workflow execution for workflowId=%s, runId=%s, namespace=%s: %s", 
                workflowId, runId != null ? runId : "null", workflowClient.getOptions().getNamespace(), e.getMessage()));
            e.printStackTrace();
            throw new RuntimeException("Failed to fetch workflow execution", e);
        }
    }
    
    /**
     * Get workflow execution by listing workflows and finding the latest one.
     * Used when runId is not known.
     * 
     * @param workflowId The workflow ID
     * @return WorkflowExecutionInfo with status and details
     */
    private WorkflowExecutionInfo getWorkflowExecutionByList(String workflowId) {
        try {
            // Use ListWorkflowExecutions to find workflows by workflowId
            String query = "WorkflowId = '" + workflowId + "'";
            
            io.temporal.api.workflowservice.v1.ListWorkflowExecutionsRequest listRequest = 
                io.temporal.api.workflowservice.v1.ListWorkflowExecutionsRequest.newBuilder()
                    .setNamespace(workflowClient.getOptions().getNamespace())
                    .setPageSize(10)
                    .setQuery(query)
                    .build();
            
            io.temporal.api.workflowservice.v1.ListWorkflowExecutionsResponse listResponse = 
                workflowClient.getWorkflowServiceStubs()
                    .blockingStub()
                    .listWorkflowExecutions(listRequest);
            
            if (listResponse.getExecutionsCount() == 0) {
                LOGGER.warning("No workflows found with workflowId: " + workflowId);
                throw new WorkflowNotFoundException("No workflows found with workflowId: " + workflowId, null);
            }
            
            // Get the first (most recent) execution
            io.temporal.api.workflow.v1.WorkflowExecutionInfo executionInfo = listResponse.getExecutions(0);
            String foundRunId = executionInfo.getExecution().getRunId();
            String foundWorkflowId = executionInfo.getExecution().getWorkflowId();
            
            LOGGER.info(String.format("Found workflow via ListWorkflowExecutions: workflowId=%s, runId=%s, status=%s", 
                foundWorkflowId, foundRunId, executionInfo.getStatus()));
            
            // Now get full details using DescribeWorkflowExecution
            DescribeWorkflowExecutionRequest describeRequest = DescribeWorkflowExecutionRequest.newBuilder()
                .setNamespace(workflowClient.getOptions().getNamespace())
                .setExecution(WorkflowExecution.newBuilder()
                    .setWorkflowId(foundWorkflowId)
                    .setRunId(foundRunId)
                    .build())
                .build();
            
            DescribeWorkflowExecutionResponse describeResponse = workflowClient.getWorkflowServiceStubs()
                .blockingStub()
                .describeWorkflowExecution(describeRequest);
            
            WorkflowExecutionInfo info = new WorkflowExecutionInfo();
            info.setWorkflowId(foundWorkflowId);
            info.setRunId(foundRunId);
            info.setStatus(mapStatus(describeResponse.getWorkflowExecutionInfo().getStatus()));
            
            // Extract timestamps
            if (describeResponse.getWorkflowExecutionInfo().hasStartTime()) {
                info.setStartedAt(Instant.ofEpochSecond(
                    describeResponse.getWorkflowExecutionInfo().getStartTime().getSeconds(),
                    describeResponse.getWorkflowExecutionInfo().getStartTime().getNanos()));
            }
            
            if (describeResponse.getWorkflowExecutionInfo().hasCloseTime()) {
                info.setCompletedAt(Instant.ofEpochSecond(
                    describeResponse.getWorkflowExecutionInfo().getCloseTime().getSeconds(),
                    describeResponse.getWorkflowExecutionInfo().getCloseTime().getNanos()));
            }
            
            return info;
        } catch (io.grpc.StatusRuntimeException e) {
            if (e.getStatus().getCode() == io.grpc.Status.Code.NOT_FOUND) {
                LOGGER.warning(String.format("Workflow not found via ListWorkflowExecutions: workflowId=%s, namespace=%s", 
                    workflowId, workflowClient.getOptions().getNamespace()));
                throw new WorkflowNotFoundException("Workflow not found in Temporal: " + e.getMessage(), e);
            }
            LOGGER.severe(String.format("Error listing workflows for workflowId=%s: %s", workflowId, e.getMessage()));
            e.printStackTrace();
            throw new RuntimeException("Failed to list workflow executions", e);
        } catch (Exception e) {
            LOGGER.severe(String.format("Error listing workflows for workflowId=%s: %s", workflowId, e.getMessage()));
            e.printStackTrace();
            throw new RuntimeException("Failed to list workflow executions", e);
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
        try {
            WorkflowExecutionInfo info = getWorkflowExecution(workflowId, runId);
            return info.getStatus();
        } catch (WorkflowNotFoundException e) {
            throw e; // Re-throw to indicate workflow not found
        } catch (Exception e) {
            LOGGER.warning("Error getting workflow status for " + workflowId + ": " + e.getMessage());
            throw new RuntimeException("Failed to get workflow status", e);
        }
    }

    /**
     * Check if workflow is in terminal state.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional)
     * @return true if workflow is completed, failed, cancelled, or timed out
     */
    public boolean isTerminalState(String workflowId, String runId) {
        try {
            String status = getWorkflowStatus(workflowId, runId);
            return "COMPLETED".equals(status) || 
                   "FAILED".equals(status) || 
                   "CANCELLED".equals(status) || 
                   "TIMED_OUT".equals(status);
        } catch (WorkflowNotFoundException e) {
            // Workflow not found - not terminal yet
            return false;
        } catch (Exception e) {
            LOGGER.warning("Error checking terminal state for workflow " + workflowId + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Get workflow input from workflow history.
     * Extracts input from the WorkflowExecutionStarted event.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (required)
     * @return Map containing workflow input, or null if not available
     */
    public Map<String, Object> getWorkflowInput(String workflowId, String runId) {
        if (runId == null || runId.isEmpty()) {
            LOGGER.warning("Cannot get workflow input without runId for workflow: " + workflowId);
            return null;
        }
        
        try {
            // Get workflow history
            io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryRequest historyRequest = 
                io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryRequest.newBuilder()
                    .setNamespace(workflowClient.getOptions().getNamespace())
                    .setExecution(WorkflowExecution.newBuilder()
                        .setWorkflowId(workflowId)
                        .setRunId(runId)
                        .build())
                    .build();
            
            io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryResponse historyResponse = 
                workflowClient.getWorkflowServiceStubs()
                    .blockingStub()
                    .getWorkflowExecutionHistory(historyRequest);
            
            // Look for WorkflowExecutionStarted event which contains the input
            for (io.temporal.api.history.v1.HistoryEvent event : historyResponse.getHistory().getEventsList()) {
                if (event.hasWorkflowExecutionStartedEventAttributes()) {
                    io.temporal.api.history.v1.WorkflowExecutionStartedEventAttributes attrs = 
                        event.getWorkflowExecutionStartedEventAttributes();
                    
                    if (attrs.hasInput() && attrs.getInput().getPayloadsCount() > 0) {
                        // Parse the input payload
                        io.temporal.api.common.v1.Payload inputPayload = attrs.getInput().getPayloads(0);
                        String inputJson = inputPayload.getData().toStringUtf8();
                        
                        try {
                            // Parse JSON string to Map
                            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                            Map<String, Object> inputMap = mapper.readValue(inputJson, Map.class);
                            LOGGER.info("Extracted workflow input for: " + workflowId);
                            return inputMap;
                        } catch (Exception e) {
                            LOGGER.warning("Failed to parse workflow input JSON for " + workflowId + ": " + e.getMessage());
                            // Return as string if JSON parsing fails
                            Map<String, Object> inputMap = new HashMap<>();
                            inputMap.put("raw", inputJson);
                            return inputMap;
                        }
                    }
                }
            }
            
            LOGGER.fine("No input found in workflow history for: " + workflowId);
            return null;
        } catch (Exception e) {
            LOGGER.warning("Error fetching workflow input for " + workflowId + ": " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Get workflow result from workflow history.
     * Extracts result from the WorkflowExecutionCompleted event.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (required)
     * @return Map containing workflow result, or null if not available
     */
    public Map<String, Object> getWorkflowResult(String workflowId, String runId) {
        if (runId == null || runId.isEmpty()) {
            LOGGER.warning("Cannot get workflow result without runId for workflow: " + workflowId);
            return null;
        }
        
        try {
            // Get workflow history
            io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryRequest historyRequest = 
                io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryRequest.newBuilder()
                    .setNamespace(workflowClient.getOptions().getNamespace())
                    .setExecution(WorkflowExecution.newBuilder()
                        .setWorkflowId(workflowId)
                        .setRunId(runId)
                        .build())
                    .build();
            
            io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryResponse historyResponse = 
                workflowClient.getWorkflowServiceStubs()
                    .blockingStub()
                    .getWorkflowExecutionHistory(historyRequest);
            
            // Look for WorkflowExecutionCompleted event which contains the result
            for (io.temporal.api.history.v1.HistoryEvent event : historyResponse.getHistory().getEventsList()) {
                if (event.hasWorkflowExecutionCompletedEventAttributes()) {
                    io.temporal.api.history.v1.WorkflowExecutionCompletedEventAttributes attrs = 
                        event.getWorkflowExecutionCompletedEventAttributes();
                    
                    if (attrs.hasResult() && attrs.getResult().getPayloadsCount() > 0) {
                        // Parse the result payload
                        io.temporal.api.common.v1.Payload resultPayload = attrs.getResult().getPayloads(0);
                        String resultJson = resultPayload.getData().toStringUtf8();
                        
                        try {
                            // Parse JSON string to Map
                            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                            Map<String, Object> resultMap = mapper.readValue(resultJson, Map.class);
                            LOGGER.info("Extracted workflow result for: " + workflowId);
                            return resultMap;
                        } catch (Exception e) {
                            LOGGER.warning("Failed to parse workflow result JSON for " + workflowId + ": " + e.getMessage());
                            // Return as string if JSON parsing fails
                            Map<String, Object> resultMap = new HashMap<>();
                            resultMap.put("raw", resultJson);
                            return resultMap;
                        }
                    }
                }
            }
            
            LOGGER.fine("No result found in workflow history for: " + workflowId);
            return null;
        } catch (Exception e) {
            LOGGER.warning("Error fetching workflow result for " + workflowId + ": " + e.getMessage());
            return null;
        }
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
     * Get workflow activities from Temporal workflow history.
     * 
     * @param workflowId The workflow ID
     * @param runId The run ID (optional)
     * @return List of activity execution info
     */
    public List<ActivityExecutionInfo> getWorkflowActivities(String workflowId, String runId) {
        try {
            List<ActivityExecutionInfo> activities = new java.util.ArrayList<>();
            
            // Get workflow history
            io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryRequest historyRequest = 
                io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryRequest.newBuilder()
                    .setNamespace(workflowClient.getOptions().getNamespace())
                    .setExecution(WorkflowExecution.newBuilder()
                        .setWorkflowId(workflowId)
                        .setRunId(runId != null && !runId.isEmpty() ? runId : "")
                        .build())
                    .build();
            
            io.temporal.api.workflowservice.v1.GetWorkflowExecutionHistoryResponse historyResponse = 
                workflowClient.getWorkflowServiceStubs()
                    .blockingStub()
                    .getWorkflowExecutionHistory(historyRequest);
            
            // Parse history events to extract activity information
            // Use a map to track activities by their scheduled event ID
            Map<Long, ActivityExecutionInfo> activityMap = new HashMap<>();
            
            for (io.temporal.api.history.v1.HistoryEvent event : historyResponse.getHistory().getEventsList()) {
                if (event.hasActivityTaskScheduledEventAttributes()) {
                    // Activity scheduled
                    io.temporal.api.history.v1.ActivityTaskScheduledEventAttributes attrs = 
                        event.getActivityTaskScheduledEventAttributes();
                    ActivityExecutionInfo activityInfo = new ActivityExecutionInfo();
                    // Use the activity ID from the scheduled event
                    activityInfo.setActivityId(String.valueOf(attrs.getActivityId()));
                    activityInfo.setActivityType(attrs.getActivityType().getName());
                    activityInfo.setStatus("SCHEDULED");
                    activityInfo.setStartedAt(Instant.ofEpochSecond(event.getEventTime().getSeconds(), 
                        event.getEventTime().getNanos()));
                    // Store by event ID for later updates
                    activityMap.put(event.getEventId(), activityInfo);
                    activities.add(activityInfo);
                } else if (event.hasActivityTaskStartedEventAttributes()) {
                    // Activity started - update existing activity
                    io.temporal.api.history.v1.ActivityTaskStartedEventAttributes attrs = 
                        event.getActivityTaskStartedEventAttributes();
                    long scheduledEventId = attrs.getScheduledEventId();
                    ActivityExecutionInfo activity = activityMap.get(scheduledEventId);
                    if (activity != null) {
                        activity.setStatus("RUNNING");
                        activity.setStartedAt(Instant.ofEpochSecond(event.getEventTime().getSeconds(), 
                            event.getEventTime().getNanos()));
                    }
                } else if (event.hasActivityTaskCompletedEventAttributes()) {
                    // Activity completed
                    io.temporal.api.history.v1.ActivityTaskCompletedEventAttributes attrs = 
                        event.getActivityTaskCompletedEventAttributes();
                    long scheduledEventId = attrs.getScheduledEventId();
                    ActivityExecutionInfo activity = activityMap.get(scheduledEventId);
                    if (activity != null) {
                        activity.setStatus("COMPLETED");
                        activity.setCompletedAt(Instant.ofEpochSecond(event.getEventTime().getSeconds(), 
                            event.getEventTime().getNanos()));
                        if (attrs.hasResult() && attrs.getResult().getPayloadsCount() > 0) {
                            // Parse result payload if available
                            Map<String, Object> result = new HashMap<>();
                            try {
                                // Get first payload and convert to string
                                io.temporal.api.common.v1.Payload payload = attrs.getResult().getPayloads(0);
                                result.put("result", payload.getData().toStringUtf8());
                            } catch (Exception e) {
                                result.put("result", "Unable to parse result");
                            }
                            activity.setResult(result);
                        }
                    }
                } else if (event.hasActivityTaskFailedEventAttributes()) {
                    // Activity failed
                    io.temporal.api.history.v1.ActivityTaskFailedEventAttributes attrs = 
                        event.getActivityTaskFailedEventAttributes();
                    long scheduledEventId = attrs.getScheduledEventId();
                    ActivityExecutionInfo activity = activityMap.get(scheduledEventId);
                    if (activity != null) {
                        activity.setStatus("FAILED");
                        activity.setCompletedAt(Instant.ofEpochSecond(event.getEventTime().getSeconds(), 
                            event.getEventTime().getNanos()));
                        if (attrs.hasFailure()) {
                            activity.setException(attrs.getFailure().getMessage());
                        }
                    }
                }
            }
            
            return activities;
        } catch (io.grpc.StatusRuntimeException e) {
            if (e.getStatus().getCode() == io.grpc.Status.Code.NOT_FOUND) {
                LOGGER.fine("Workflow history not found for workflowId=" + workflowId + ", runId=" + runId);
                return List.of();
            }
            LOGGER.warning("Error fetching workflow activities for workflowId=" + workflowId + 
                ", runId=" + runId + ": " + e.getMessage());
            return List.of();
        } catch (Exception e) {
            LOGGER.warning("Error fetching workflow activities for workflowId=" + workflowId + 
                ", runId=" + runId + ": " + e.getMessage());
            return List.of();
        }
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

