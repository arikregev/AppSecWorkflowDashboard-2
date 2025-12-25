package com.appsec.service;

import com.appsec.dao.ActivityDao;
import com.appsec.dao.RequestDao;
import com.appsec.dao.WorkflowDao;
import com.appsec.model.Activity;
import com.appsec.model.Request;
import com.appsec.model.Workflow;
import com.appsec.service.TemporalService.WorkflowExecutionInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jdbi.v3.core.Jdbi;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Service to manage active workflow synchronization.
 * Polls Temporal and updates database using JDBI SQL.
 */
@ApplicationScoped
public class WorkflowSyncService {
    private static final Logger LOGGER = Logger.getLogger(WorkflowSyncService.class.getName());
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Inject
    Jdbi jdbi;

    @Inject
    TemporalService temporalService;

    @Inject
    WorkflowIdParser workflowIdParser;

    @Inject
    RequestService requestService;

    @Inject
    ActivityMappingService activityMappingService;

    @ConfigProperty(name = "workflow.sync.poll-interval-seconds", defaultValue = "5")
    int pollIntervalSeconds;

    @ConfigProperty(name = "workflow.sync.enabled", defaultValue = "true")
    boolean syncEnabled;

    // Track active workflows being polled
    private final Map<String, WorkflowSyncContext> activeWorkflows = new ConcurrentHashMap<>();
    private ScheduledExecutorService scheduler;

    @PostConstruct
    public void init() {
        if (syncEnabled && scheduler == null) {
            scheduler = Executors.newScheduledThreadPool(2);
            scheduler.scheduleAtFixedRate(
                this::pollActiveWorkflows,
                0,
                pollIntervalSeconds,
                TimeUnit.SECONDS
            );
            LOGGER.info("WorkflowSyncService initialized with poll interval: " + pollIntervalSeconds + " seconds");
            
            // Reload existing workflows from database into active tracking
            reloadActiveWorkflows();
        }
    }
    
    /**
     * Reload workflows from database that are not in terminal state into active tracking.
     */
    private void reloadActiveWorkflows() {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            // Find workflows that are QUEUED or RUNNING (not terminal states)
            List<Workflow> queuedWorkflows = workflowDao.findByStatus("QUEUED");
            List<Workflow> runningWorkflows = workflowDao.findByStatus("RUNNING");
            
            int reloaded = 0;
            for (Workflow workflow : queuedWorkflows) {
                if (!activeWorkflows.containsKey(workflow.getWorkflowId())) {
                    WorkflowSyncContext context = new WorkflowSyncContext();
                    context.workflowId = workflow.getWorkflowId();
                    context.runId = workflow.getRunId();
                    context.workflowUuid = workflow.getId();
                    context.requestId = workflow.getRequestId();
                    
                    activeWorkflows.put(workflow.getWorkflowId(), context);
                    reloaded++;
                }
            }
            
            for (Workflow workflow : runningWorkflows) {
                if (!activeWorkflows.containsKey(workflow.getWorkflowId())) {
                    WorkflowSyncContext context = new WorkflowSyncContext();
                    context.workflowId = workflow.getWorkflowId();
                    context.runId = workflow.getRunId();
                    context.workflowUuid = workflow.getId();
                    context.requestId = workflow.getRequestId();
                    
                    activeWorkflows.put(workflow.getWorkflowId(), context);
                    reloaded++;
                }
            }
            
            if (reloaded > 0) {
                LOGGER.info("Reloaded " + reloaded + " workflows into active tracking");
            }
        } catch (Exception e) {
            LOGGER.warning("Error reloading active workflows: " + e.getMessage());
        }
    }

    @PreDestroy
    public void destroy() {
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Start tracking a workflow for synchronization.
     */
    public void startTrackingWorkflow(String workflowId, String runId, Map<String, Object> kafkaData) {
        if (!syncEnabled) {
            LOGGER.warning("Workflow sync is disabled");
            return;
        }

        try {
            // Parse workflow ID to extract components
            WorkflowIdParser.ParsedWorkflowId parsed = workflowIdParser.parseWorkflowId(workflowId);
            if (parsed == null) {
                LOGGER.warning("Invalid workflow ID format: " + workflowId);
                return;
            }

            // Lookup Request - read-only operation
            // Request should be created by the Kafka message producer before sending messages
            String requestId = (String) kafkaData.get("request_id");
            if (requestId == null || requestId.isEmpty()) {
                requestId = workflowId; // Fallback to workflow_id if request_id not provided
                LOGGER.info("Using workflow_id as request_id: " + requestId);
            }
            
            LOGGER.info("Looking up Request with request_id: " + requestId + " (workflow_id: " + workflowId + ")");
            Optional<Request> requestOpt = requestService.findRequest(requestId);
            if (requestOpt.isEmpty()) {
                LOGGER.severe(String.format(
                    "❌ Request not found for request_id=%s (workflow_id=%s). Cannot create workflow. " +
                    "Request should be created by the Kafka message producer before sending messages. " +
                    "Repository URL: %s, Component: %s",
                    requestId, workflowId, 
                    (String) kafkaData.get("repository_url"),
                    parsed.getComponentName()));
                LOGGER.severe("This workflow will be skipped. Please ensure the Request record exists in the database.");
                return; // Skip this workflow - Request must exist first
            }
            
            LOGGER.info("✓ Found Request: request_id=" + requestId + ", uuid=" + requestOpt.get().getId());
            
            Request request = requestOpt.get();

            // Create or find Workflow
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            
            // Try to find existing workflow by workflowId only (runId will be null initially)
            // We'll update runId once we fetch it from Temporal
            Optional<Workflow> existingWorkflow = null;
            if (runId != null && !runId.isEmpty()) {
                existingWorkflow = workflowDao.findByWorkflowIdAndRunId(workflowId, runId);
            } else {
                // Find by workflowId only - get the most recent one
                List<Workflow> workflows = jdbi.withHandle(handle -> {
                    return handle.createQuery("SELECT * FROM workflow WHERE workflow_id = :workflowId ORDER BY created_at DESC LIMIT 1")
                        .bind("workflowId", workflowId)
                        .map(new com.appsec.mapper.WorkflowRowMapper())
                        .list();
                });
                existingWorkflow = workflows.isEmpty() ? Optional.empty() : Optional.of(workflows.get(0));
            }

            UUID workflowUuid;
            String actualRunId = runId; // Will be updated from Temporal if null
            
            if (existingWorkflow.isPresent()) {
                workflowUuid = existingWorkflow.get().getId();
                // Use existing runId if we have one, otherwise keep null to fetch from Temporal
                if (existingWorkflow.get().getRunId() != null && !existingWorkflow.get().getRunId().isEmpty()) {
                    actualRunId = existingWorkflow.get().getRunId();
                }
                LOGGER.info("Workflow already exists: " + workflowId + (actualRunId != null ? " (runId: " + actualRunId + ")" : " (runId will be fetched from Temporal)"));
            } else {
                workflowUuid = UUID.randomUUID();
                
                // Initially store input from Kafka, but it will be replaced with Temporal input during sync
                // This is just a placeholder until we can fetch from Temporal
                String inputJson = "{}";
                if (kafkaData.get("input") != null) {
                    inputJson = objectMapper.writeValueAsString(kafkaData.get("input"));
                }
                
                // Insert workflow with QUEUED status and null runId initially
                // runId, input, and result will be fetched from Temporal during first sync
                try {
                    LOGGER.info("Inserting workflow into database: workflow_id=" + workflowId + ", uuid=" + workflowUuid);
                    int rowsInserted = workflowDao.insertWithId(
                        workflowUuid,
                        request.getId(),
                        workflowId,
                        null, // runId is null initially, will be fetched from Temporal
                        parsed.getScanningTool(),
                        (String) kafkaData.get("scan_type"),
                        "QUEUED", // Start as QUEUED until found in Temporal
                        "{}", // result - will be fetched from Temporal
                        inputJson, // input - placeholder from Kafka, will be replaced with Temporal input
                        null, // started_at
                        null, // completed_at
                        null  // duration_seconds
                    );
                    if (rowsInserted > 0) {
                        LOGGER.info("✓ Successfully created workflow in database: workflow_id=" + workflowId + 
                                   " (UUID: " + workflowUuid + ", status: QUEUED, rows inserted: " + rowsInserted + ")");
                    } else {
                        LOGGER.warning("⚠ Workflow insert returned 0 rows: workflow_id=" + workflowId);
                    }
                } catch (Exception e) {
                    LOGGER.severe("❌ Failed to insert workflow into database: " + e.getMessage());
                    LOGGER.severe("Workflow ID: " + workflowId + ", UUID: " + workflowUuid);
                    e.printStackTrace();
                    throw e; // Re-throw to be caught by outer try-catch
                }
            }

            // Add to active tracking
            WorkflowSyncContext context = new WorkflowSyncContext();
            context.workflowId = workflowId;
            context.runId = actualRunId; // May be null, will be fetched from Temporal
            context.workflowUuid = workflowUuid;
            context.requestId = request.getId();
            activeWorkflows.put(workflowId, context);

            LOGGER.info("Started tracking workflow: " + workflowId);
        } catch (Exception e) {
            LOGGER.severe("Error starting workflow tracking: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Poll all active workflows and sync their status.
     */
    private void pollActiveWorkflows() {
        if (activeWorkflows.isEmpty()) {
            return;
        }

        List<String> toRemove = new ArrayList<>();
        
        for (WorkflowSyncContext context : activeWorkflows.values()) {
            try {
                syncWorkflow(context);
                
                // Check if workflow is in terminal state (only if found in Temporal)
                try {
                if (temporalService.isTerminalState(context.workflowId, context.runId)) {
                    toRemove.add(context.workflowId);
                    LOGGER.info("Workflow reached terminal state, stopping tracking: " + context.workflowId);
                    }
                } catch (Exception e) {
                    // If workflow not found, keep tracking (it might appear later)
                    LOGGER.fine("Could not check terminal state for workflow " + context.workflowId + " (will continue tracking)");
                }
            } catch (Exception e) {
                LOGGER.severe("Error syncing workflow " + context.workflowId + ": " + e.getMessage());
            }
        }

        // Remove completed workflows
        for (String workflowId : toRemove) {
            activeWorkflows.remove(workflowId);
        }
    }

    /**
     * Sync a single workflow from Temporal to database.
     */
    private void syncWorkflow(WorkflowSyncContext context) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            
            // If runId is null or empty, try to fetch it from Temporal first
            if (context.runId == null || context.runId.isEmpty()) {
                try {
                    // Query Temporal without runId to get the current/latest run
                    WorkflowExecutionInfo infoWithoutRunId = temporalService.getWorkflowExecution(context.workflowId, null);
                    if (infoWithoutRunId.getRunId() != null && !infoWithoutRunId.getRunId().isEmpty()) {
                        context.runId = infoWithoutRunId.getRunId();
                        // Update workflow in database with the runId
                        final String fetchedRunId = context.runId;
                        final UUID workflowUuid = context.workflowUuid;
                        jdbi.withHandle(handle -> {
                            handle.createUpdate("UPDATE workflow SET run_id = :runId WHERE id = :id")
                                .bind("runId", fetchedRunId)
                                .bind("id", workflowUuid)
                                .execute();
                            return null;
                        });
                        LOGGER.info("Fetched runId from Temporal and updated workflow: " + context.workflowId + " -> runId: " + context.runId);
                    }
                } catch (Exception e) {
                    // If we can't get runId yet, workflow might not be in Temporal
                    LOGGER.warning("Could not fetch runId from Temporal yet for workflow: " + context.workflowId + " - " + e.getMessage());
                    if (e.getCause() != null) {
                        LOGGER.warning("Cause: " + e.getCause().getMessage());
                    }
                }
            }
            
            // Try to get workflow execution from Temporal
            WorkflowExecutionInfo info;
            try {
                info = temporalService.getWorkflowExecution(context.workflowId, context.runId);
                // Update context with runId from Temporal response (in case it changed or was null)
                if (info.getRunId() != null && !info.getRunId().isEmpty() && 
                    (context.runId == null || !context.runId.equals(info.getRunId()))) {
                    String oldRunId = context.runId;
                    context.runId = info.getRunId();
                    // Update database with the runId
                    final String newRunId = context.runId;
                    final UUID workflowUuid = context.workflowUuid;
                    jdbi.withHandle(handle -> {
                        handle.createUpdate("UPDATE workflow SET run_id = :runId WHERE id = :id")
                            .bind("runId", newRunId)
                            .bind("id", workflowUuid)
                            .execute();
                        return null;
                    });
                    if (oldRunId == null || oldRunId.isEmpty()) {
                        LOGGER.info("Fetched and updated runId from Temporal: " + context.workflowId + " -> " + context.runId);
                    } else {
                        LOGGER.info("Updated runId from Temporal (changed): " + context.workflowId + " " + oldRunId + " -> " + context.runId);
                    }
                }
            } catch (TemporalService.WorkflowNotFoundException e) {
                // Workflow not in Temporal yet - keep as QUEUED
                // But check if error is due to namespace mismatch
                String errorMsg = e.getMessage();
                if (errorMsg != null && errorMsg.contains("Namespace")) {
                    LOGGER.warning("Workflow " + context.workflowId + " not found - possible namespace mismatch: " + errorMsg);
                } else {
                    LOGGER.fine("Workflow not found in Temporal yet, keeping QUEUED status: " + context.workflowId);
                }
                // If runId is null, try to find workflow by workflowId only
                Optional<Workflow> existing;
                if (context.runId == null || context.runId.isEmpty()) {
                    List<Workflow> workflows = jdbi.withHandle(handle -> {
                        return handle.createQuery("SELECT * FROM workflow WHERE workflow_id = :workflowId AND id = :id ORDER BY created_at DESC LIMIT 1")
                            .bind("workflowId", context.workflowId)
                            .bind("id", context.workflowUuid)
                            .map(new com.appsec.mapper.WorkflowRowMapper())
                            .list();
                    });
                    existing = workflows.isEmpty() ? Optional.empty() : Optional.of(workflows.get(0));
                } else {
                    existing = workflowDao.findByWorkflowIdAndRunId(context.workflowId, context.runId);
                }
                
                if (existing.isPresent() && "QUEUED".equals(existing.get().getStatus())) {
                    // Already QUEUED, no update needed
                    return;
                } else if (existing.isPresent()) {
                    // Update to QUEUED if it was in a different state
                    String inputJson = existing.get().getInput() != null 
                        ? objectMapper.writeValueAsString(existing.get().getInput()) 
                        : "{}";
                    workflowDao.update(
                        context.workflowUuid,
                        "QUEUED",
                        "{}",
                        inputJson,
                        null, null, null
                    );
                    LOGGER.info("Workflow not found in Temporal, updated to QUEUED: " + context.workflowId);
                }
                return;
            } catch (Exception e) {
                // Other errors - log and skip this sync cycle
                String errorMsg = e.getMessage();
                if (errorMsg != null && errorMsg.contains("Namespace")) {
                    LOGGER.warning("Error fetching workflow from Temporal (namespace issue?): " + context.workflowId + " - " + errorMsg);
                } else {
                    LOGGER.warning("Error fetching workflow from Temporal (will retry): " + context.workflowId + " - " + errorMsg);
                }
                return;
            }
            
            // Workflow found in Temporal - update status and sync activities
            // Ensure we have runId before proceeding
            if (context.runId == null || context.runId.isEmpty()) {
                // Try one more time to get runId from the info we just received
                if (info.getRunId() != null && !info.getRunId().isEmpty()) {
                    context.runId = info.getRunId();
                    // Update database with runId
                    final String fetchedRunId = context.runId;
                    final UUID workflowUuid = context.workflowUuid;
                    jdbi.withHandle(handle -> {
                        handle.createUpdate("UPDATE workflow SET run_id = :runId WHERE id = :id")
                            .bind("runId", fetchedRunId)
                            .bind("id", workflowUuid)
                            .execute();
                        return null;
                    });
                    LOGGER.info("Got runId from Temporal response and updated database: " + context.workflowId + " -> " + context.runId);
                } else {
                    LOGGER.warning("Workflow found in Temporal but runId is still null for: " + context.workflowId);
                    return; // Can't proceed without runId
                }
            }
            
            // Fetch input and result from Temporal
            Map<String, Object> inputFromTemporal = null;
            Map<String, Object> resultFromTemporal = null;
            
            try {
                inputFromTemporal = temporalService.getWorkflowInput(context.workflowId, context.runId);
                if (inputFromTemporal != null) {
                    LOGGER.info("Fetched input from Temporal for workflow: " + context.workflowId);
                }
            } catch (Exception e) {
                LOGGER.warning("Error fetching input from Temporal for " + context.workflowId + ": " + e.getMessage());
            }
            
            try {
                resultFromTemporal = temporalService.getWorkflowResult(context.workflowId, context.runId);
                if (resultFromTemporal != null) {
                    LOGGER.info("Fetched result from Temporal for workflow: " + context.workflowId);
                }
            } catch (Exception e) {
                LOGGER.warning("Error fetching result from Temporal for " + context.workflowId + ": " + e.getMessage());
            }
            
            // Build result JSON - include exception if present, otherwise use result from Temporal
            String resultJson = "{}";
            Map<String, Object> exception = temporalService.getWorkflowException(context.workflowId, context.runId);
            if (exception != null) {
                Map<String, Object> resultMap = new HashMap<>();
                resultMap.put("exception", exception);
                resultJson = objectMapper.writeValueAsString(resultMap);
            } else if (resultFromTemporal != null) {
                resultJson = objectMapper.writeValueAsString(resultFromTemporal);
            }
            
            // Use input from Temporal if available, otherwise keep existing input
            String inputJson = "{}";
            Optional<Workflow> existing;
            if (context.runId == null || context.runId.isEmpty()) {
                existing = workflowDao.findById(context.workflowUuid);
            } else {
                existing = workflowDao.findByWorkflowIdAndRunId(context.workflowId, context.runId);
            }
            
            if (inputFromTemporal != null) {
                inputJson = objectMapper.writeValueAsString(inputFromTemporal);
                LOGGER.info("Using input from Temporal for workflow: " + context.workflowId);
            } else {
                // Fallback to existing input if Temporal doesn't have it yet
            if (existing.isPresent() && existing.get().getInput() != null) {
                inputJson = objectMapper.writeValueAsString(existing.get().getInput());
                    LOGGER.fine("Using existing input from database for workflow: " + context.workflowId);
                }
            }
            
            // Update runId in database if we just fetched it
            if (context.runId != null && !context.runId.isEmpty() && 
                existing.isPresent() && 
                (existing.get().getRunId() == null || existing.get().getRunId().isEmpty() || 
                 !existing.get().getRunId().equals(context.runId))) {
                final String runIdToUpdate = context.runId;
                final UUID uuidToUpdate = context.workflowUuid;
                jdbi.withHandle(handle -> {
                    handle.createUpdate("UPDATE workflow SET run_id = :runId WHERE id = :id")
                        .bind("runId", runIdToUpdate)
                        .bind("id", uuidToUpdate)
                        .execute();
                    return null;
                });
                LOGGER.info("Updated workflow runId in database: " + context.workflowId + " -> " + context.runId);
            }
            
            // Convert Instant to OffsetDateTime
            OffsetDateTime startedAt = null;
            OffsetDateTime completedAt = null;
            Integer durationSeconds = null;
            
            if (info.getStartedAt() != null) {
                startedAt = info.getStartedAt().atOffset(java.time.ZoneOffset.UTC);
            }
            if (info.getCompletedAt() != null) {
                completedAt = info.getCompletedAt().atOffset(java.time.ZoneOffset.UTC);
                if (startedAt != null) {
                    durationSeconds = (int) Duration.between(startedAt, completedAt).getSeconds();
                }
            }
            
            // Determine status: use Temporal status, map to our status format
            String statusToSet = mapTemporalStatus(info.getStatus());
            
            LOGGER.info("Syncing workflow " + context.workflowId + " - Temporal status: " + info.getStatus() + " -> DB status: " + statusToSet);
            
            // Update workflow (including runId if it was just fetched)
            // Make variables final for lambda
            final String finalRunId = context.runId;
            final String finalStatusToSet = statusToSet;
            final String finalResultJson = resultJson;
            final String finalInputJson = inputJson;
            final OffsetDateTime finalStartedAt = startedAt;
            final OffsetDateTime finalCompletedAt = completedAt;
            final Integer finalDurationSeconds = durationSeconds;
            final UUID finalWorkflowUuid = context.workflowUuid;
            
            if (finalRunId != null && !finalRunId.isEmpty()) {
                // Update with runId
                jdbi.withHandle(handle -> {
                    handle.createUpdate("UPDATE workflow SET run_id = :runId, status = :status, result = CAST(:result AS JSONB), " +
                                       "input = CAST(:input AS JSONB), started_at = :startedAt, completed_at = :completedAt, " +
                                       "duration_seconds = :durationSeconds, updated_at = CURRENT_TIMESTAMP WHERE id = :id")
                        .bind("runId", finalRunId)
                        .bind("status", finalStatusToSet)
                        .bind("result", finalResultJson)
                        .bind("input", finalInputJson)
                        .bind("startedAt", finalStartedAt)
                        .bind("completedAt", finalCompletedAt)
                        .bind("durationSeconds", finalDurationSeconds)
                        .bind("id", finalWorkflowUuid)
                        .execute();
                    return null;
                });
            } else {
                // Update without runId
            workflowDao.update(
                    finalWorkflowUuid,
                    finalStatusToSet,
                    finalResultJson,
                    finalInputJson,
                    finalStartedAt,
                    finalCompletedAt,
                    finalDurationSeconds
                );
            }
            
            // Sync activities if workflow is running or completed
            if ("RUNNING".equals(statusToSet) || "COMPLETED".equals(statusToSet) || "FAILED".equals(statusToSet)) {
                try {
                    syncActivities(context);
                } catch (Exception e) {
                    LOGGER.warning("Error syncing activities for workflow " + context.workflowId + ": " + e.getMessage());
                    // Continue - activity sync failure shouldn't stop workflow sync
                }
            }
            
            LOGGER.fine("Synced workflow: " + context.workflowId + " status: " + statusToSet);
        } catch (Exception e) {
            LOGGER.severe("Error syncing workflow " + context.workflowId + ": " + e.getMessage());
            // Don't throw - allow polling to continue for other workflows
        }
    }
    
    /**
     * Sync activities for a workflow from Temporal.
     */
    private void syncActivities(WorkflowSyncContext context) {
        try {
            // Get activities from Temporal (returns ActivityExecutionInfo list)
            List<TemporalService.ActivityExecutionInfo> activityInfos = temporalService.getWorkflowActivities(context.workflowId, context.runId);
            
            if (activityInfos.isEmpty()) {
                return;
            }
            
            ActivityDao activityDao = jdbi.onDemand(ActivityDao.class);
            
            // Map and save activities
            for (TemporalService.ActivityExecutionInfo activityInfo : activityInfos) {
                // Map to Activity model using ActivityMappingService
                com.appsec.model.Activity activity = activityMappingService.toActivity(activityInfo, context.workflowUuid);
                
                // Check if activity already exists
                Optional<com.appsec.model.Activity> existing = activityDao.findByWorkflowIdAndActivityId(
                    context.workflowUuid, activity.getActivityId());
                
                if (existing.isEmpty()) {
                    // Insert new activity
                    String resultJson = activity.getResult() != null 
                        ? objectMapper.writeValueAsString(activity.getResult()) 
                        : "{}";
                    String exception = activity.getException();
                    
                    activityDao.insert(
                        context.workflowUuid,
                        activity.getActivityId(),
                        activity.getActivityType(),
                        activity.getStatus(),
                        resultJson,
                        exception,
                        activity.getStartedAt(),
                        activity.getCompletedAt(),
                        activity.getDurationSeconds()
                    );
                    LOGGER.fine("Created activity: " + activity.getActivityId() + " for workflow: " + context.workflowId);
                } else {
                    // Update existing activity
                    String resultJson = activity.getResult() != null 
                        ? objectMapper.writeValueAsString(activity.getResult()) 
                        : "{}";
                    String exception = activity.getException();
                    
                    activityDao.update(
                        existing.get().getId(),
                        activity.getStatus(),
                        resultJson,
                        exception,
                        activity.getStartedAt(),
                        activity.getCompletedAt(),
                        activity.getDurationSeconds()
                    );
                    LOGGER.fine("Updated activity: " + activity.getActivityId() + " for workflow: " + context.workflowId);
                }
            }
        } catch (Exception e) {
            LOGGER.warning("Error syncing activities for workflow " + context.workflowId + ": " + e.getMessage());
            // Don't throw - activity sync failure shouldn't stop workflow sync
        }
    }

    /**
     * Stop tracking a workflow.
     */
    public void stopTrackingWorkflow(String workflowId) {
        activeWorkflows.remove(workflowId);
        LOGGER.info("Stopped tracking workflow: " + workflowId);
    }
    
    /**
     * Manually trigger sync for a specific workflow by workflow ID.
     * Useful for forcing a sync when workflow status is out of sync.
     * 
     * @param workflowId The workflow ID to sync
     * @return true if workflow was found and synced, false otherwise
     */
    public boolean syncWorkflowById(String workflowId) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            // Find workflow by workflowId - try with empty runId first, then get most recent
            Optional<Workflow> workflowOpt = workflowDao.findByWorkflowIdAndRunId(workflowId, "");
            if (workflowOpt.isEmpty()) {
                // Try to find by workflowId pattern - get the most recent one
                List<Workflow> workflows = jdbi.withHandle(handle -> {
                    return handle.createQuery("SELECT * FROM workflow WHERE workflow_id = :workflowId ORDER BY created_at DESC LIMIT 1")
                        .bind("workflowId", workflowId)
                        .map(new com.appsec.mapper.WorkflowRowMapper())
                        .list();
                });
                if (!workflows.isEmpty()) {
                    workflowOpt = Optional.of(workflows.get(0));
                }
            }
            
            if (workflowOpt.isEmpty()) {
                LOGGER.warning("Workflow not found in database: " + workflowId);
                return false;
            }
            
            Workflow workflow = workflowOpt.get();
            
            // Create or update context
            WorkflowSyncContext context = new WorkflowSyncContext();
            context.workflowId = workflow.getWorkflowId();
            context.runId = workflow.getRunId();
            context.workflowUuid = workflow.getId();
            context.requestId = workflow.getRequestId();
            
            // Add to active tracking if not already there
            if (!activeWorkflows.containsKey(workflowId)) {
                activeWorkflows.put(workflowId, context);
                LOGGER.info("Added workflow to active tracking for manual sync: " + workflowId);
            } else {
                // Update existing context
                activeWorkflows.put(workflowId, context);
            }
            
            // Trigger immediate sync
            syncWorkflow(context);
            LOGGER.info("Manually synced workflow: " + workflowId);
            return true;
        } catch (Exception e) {
            LOGGER.severe("Error manually syncing workflow " + workflowId + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Map Temporal workflow status to our database status format.
     */
    private String mapTemporalStatus(String temporalStatus) {
        if (temporalStatus == null || temporalStatus.isEmpty()) {
            return "UNKNOWN";
        }
        
        // Map Temporal statuses to our statuses
        return switch (temporalStatus.toUpperCase()) {
            case "WORKFLOW_EXECUTION_STATUS_RUNNING", "RUNNING" -> "RUNNING";
            case "WORKFLOW_EXECUTION_STATUS_COMPLETED", "COMPLETED" -> "COMPLETED";
            case "WORKFLOW_EXECUTION_STATUS_FAILED", "FAILED" -> "FAILED";
            case "WORKFLOW_EXECUTION_STATUS_CANCELED", "WORKFLOW_EXECUTION_STATUS_CANCELLED", "CANCELLED", "CANCELED" -> "CANCELLED";
            case "WORKFLOW_EXECUTION_STATUS_TERMINATED", "TERMINATED" -> "TERMINATED";
            case "WORKFLOW_EXECUTION_STATUS_TIMED_OUT", "TIMED_OUT" -> "TIMED_OUT";
            case "WORKFLOW_EXECUTION_STATUS_CONTINUED_AS_NEW", "CONTINUED_AS_NEW" -> "RUNNING";
            default -> temporalStatus;
        };
    }

    /**
     * Context for tracking a workflow.
     */
    private static class WorkflowSyncContext {
        String workflowId;
        String runId;
        UUID workflowUuid;
        UUID requestId;
    }
}

