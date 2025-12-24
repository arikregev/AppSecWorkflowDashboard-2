package com.appsec.service;

import com.appsec.dao.ActivityDao;
import com.appsec.dao.RequestDao;
import com.appsec.dao.WorkflowDao;
import com.appsec.model.Activity;
import com.appsec.model.Request;
import com.appsec.model.Workflow;
import com.appsec.service.TemporalService.WorkflowExecutionInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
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
        }
    }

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

            // Create Request from Kafka data
            Request request = requestService.createOrFindRequest(
                (String) kafkaData.get("request_id"),
                (String) kafkaData.get("repository_url"),
                parsed.getComponentName(),
                (String) kafkaData.get("branch_name"),
                parsed.getBuildId(),
                (String) kafkaData.get("source_download_url"),
                (String) kafkaData.get("event_type"),
                (String) kafkaData.get("type"),
                (String) kafkaData.get("git_commit_id"),
                (String) kafkaData.get("scan_type")
            );

            // Create or find Workflow
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            Optional<Workflow> existingWorkflow = workflowDao.findByWorkflowIdAndRunId(workflowId, runId);

            UUID workflowUuid;
            if (existingWorkflow.isPresent()) {
                workflowUuid = existingWorkflow.get().getId();
                LOGGER.info("Workflow already exists: " + workflowId);
            } else {
                workflowUuid = UUID.randomUUID();
                
                // Serialize input to JSON
                String inputJson = objectMapper.writeValueAsString(kafkaData.get("input"));
                
                // Insert workflow
                workflowDao.insertWithId(
                    workflowUuid,
                    request.getId(),
                    workflowId,
                    runId,
                    parsed.getScanningTool(),
                    (String) kafkaData.get("scan_type"),
                    "RUNNING",
                    "{}", // result
                    inputJson,
                    null, // started_at
                    null, // completed_at
                    null  // duration_seconds
                );
                LOGGER.info("Created new workflow: " + workflowId);
            }

            // Add to active tracking
            WorkflowSyncContext context = new WorkflowSyncContext();
            context.workflowId = workflowId;
            context.runId = runId;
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
                
                // Check if workflow is in terminal state
                if (temporalService.isTerminalState(context.workflowId, context.runId)) {
                    toRemove.add(context.workflowId);
                    LOGGER.info("Workflow reached terminal state, stopping tracking: " + context.workflowId);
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
            WorkflowExecutionInfo info = temporalService.getWorkflowExecution(context.workflowId, context.runId);
            
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            
            // Serialize result/exception to JSON
            String resultJson = "{}";
            Map<String, Object> exception = temporalService.getWorkflowException(context.workflowId, context.runId);
            if (exception != null) {
                Map<String, Object> resultMap = new HashMap<>();
                resultMap.put("exception", exception);
                resultJson = objectMapper.writeValueAsString(resultMap);
            }
            
            // Get existing workflow to preserve input
            Optional<Workflow> existing = workflowDao.findByWorkflowIdAndRunId(context.workflowId, context.runId);
            String inputJson = "{}";
            if (existing.isPresent() && existing.get().getInput() != null) {
                inputJson = objectMapper.writeValueAsString(existing.get().getInput());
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
            
            // Update workflow
            workflowDao.update(
                context.workflowUuid,
                info.getStatus(),
                resultJson,
                inputJson,
                startedAt,
                completedAt,
                durationSeconds
            );
            
            LOGGER.fine("Synced workflow: " + context.workflowId + " status: " + info.getStatus());
        } catch (Exception e) {
            LOGGER.severe("Error syncing workflow " + context.workflowId + ": " + e.getMessage());
            throw new RuntimeException("Failed to sync workflow", e);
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
     * Context for tracking a workflow.
     */
    private static class WorkflowSyncContext {
        String workflowId;
        String runId;
        UUID workflowUuid;
        UUID requestId;
    }
}

