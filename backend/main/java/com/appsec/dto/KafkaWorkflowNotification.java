package com.appsec.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * Expected Kafka message structure for workflow notifications.
 */
public class KafkaWorkflowNotification {
    @JsonProperty("workflow_id")
    private String workflowId;
    
    @JsonProperty("run_id")
    private String runId;
    
    @JsonProperty("input")
    private Map<String, Object> input;
    
    @JsonProperty("repository_url")
    private String repositoryUrl;
    
    @JsonProperty("branch_name")
    private String branchName;
    
    @JsonProperty("build_id")
    private String buildId;
    
    @JsonProperty("component_id")
    private String componentId;
    
    @JsonProperty("event_type")
    private String eventType;
    
    @JsonProperty("git_commit_id")
    private String gitCommitId;
    
    @JsonProperty("scan_type")
    private String scanType;
    
    @JsonProperty("type")
    private String type;

    // Getters and Setters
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

    public Map<String, Object> getInput() {
        return input;
    }

    public void setInput(Map<String, Object> input) {
        this.input = input;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public void setRepositoryUrl(String repositoryUrl) {
        this.repositoryUrl = repositoryUrl;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getBuildId() {
        return buildId;
    }

    public void setBuildId(String buildId) {
        this.buildId = buildId;
    }

    public String getComponentId() {
        return componentId;
    }

    public void setComponentId(String componentId) {
        this.componentId = componentId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getGitCommitId() {
        return gitCommitId;
    }

    public void setGitCommitId(String gitCommitId) {
        this.gitCommitId = gitCommitId;
    }

    public String getScanType() {
        return scanType;
    }

    public void setScanType(String scanType) {
        this.scanType = scanType;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}

