package com.appsec.service;

import com.appsec.dto.KafkaWorkflowNotification;
import com.fasterxml.jackson.databind.ObjectMapper;
// Temporarily commented - Kafka dependency not resolved
// import io.smallrye.reactive.messaging.annotations.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
// import org.eclipse.microprofile.reactive.messaging.Incoming;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Kafka consumer for workflow notifications.
 * Consumes messages and triggers workflow synchronization.
 */
@ApplicationScoped
public class KafkaWorkflowConsumer {
    private static final Logger LOGGER = Logger.getLogger(KafkaWorkflowConsumer.class.getName());
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Inject
    WorkflowSyncService workflowSyncService;

    // Temporarily commented - Kafka dependency not resolved
    // @Incoming("workflow-notifications")
    // @Blocking
    public void consume(String message) {
        try {
            LOGGER.info("Received Kafka message: " + message);
            
            // Parse JSON message
            KafkaWorkflowNotification notification = objectMapper.readValue(
                message, 
                KafkaWorkflowNotification.class
            );
            
            if (notification.getWorkflowId() == null || notification.getWorkflowId().isEmpty()) {
                LOGGER.warning("Received message without workflow_id, skipping");
                return;
            }
            
            // Convert notification to map for WorkflowSyncService
            Map<String, Object> kafkaData = new HashMap<>();
            kafkaData.put("request_id", notification.getWorkflowId()); // Use workflow_id as request_id for now
            kafkaData.put("repository_url", notification.getRepositoryUrl());
            kafkaData.put("branch_name", notification.getBranchName());
            kafkaData.put("build_id", notification.getBuildId());
            kafkaData.put("source_download_url", null); // Not in notification
            kafkaData.put("event_type", notification.getEventType());
            kafkaData.put("type", notification.getType());
            kafkaData.put("git_commit_id", notification.getGitCommitId());
            kafkaData.put("scan_type", notification.getScanType());
            kafkaData.put("input", notification.getInput());
            
            // Start tracking workflow
            workflowSyncService.startTrackingWorkflow(
                notification.getWorkflowId(),
                notification.getRunId(),
                kafkaData
            );
            
            LOGGER.info("Processed workflow notification for: " + notification.getWorkflowId());
        } catch (Exception e) {
            LOGGER.severe("Error processing Kafka message: " + e.getMessage());
            e.printStackTrace();
            // Don't throw - allow processing to continue
        }
    }
}

