package com.appsec.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * DTO matching frontend Workflow type expectations.
 * Includes denormalized fields computed from relationships.
 * Returns snake_case JSON to match frontend expectations.
 */
public class WorkflowDTO {
    @JsonProperty("id")
    private String id;
    
    @JsonProperty("workflow_id")
    private String workflowId;
    
    @JsonProperty("run_id")
    private String runId;
    
    @JsonProperty("csi")
    private String csi;
    
    @JsonProperty("component_name")
    private String componentName;
    
    @JsonProperty("build_id")
    private String buildId;
    
    @JsonProperty("scanning_tool")
    private String scanningTool;
    
    @JsonProperty("repository_url")
    private String repositoryUrl;
    
    @JsonProperty("branch_name")
    private String branchName;
    
    @JsonProperty("scan_type")
    private String scanType;
    
    @JsonProperty("git_commit_id")
    private String gitCommitId;
    
    @JsonProperty("status")
    private String status;
    
    @JsonProperty("result")
    private Map<String, Object> result;
    
    @JsonProperty("exception")
    private Map<String, Object> exception;
    
    @JsonProperty("request_id")
    private String requestId;
    
    @JsonProperty("logs")
    private String logs;
    
    @JsonProperty("input")
    private Map<String, Object> input;
    
    @JsonProperty("activities")
    private List<ActivityDTO> activities;
    
    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
    
    @JsonProperty("updated_at")
    private OffsetDateTime updatedAt;
    
    @JsonProperty("started_at")
    private OffsetDateTime startedAt;
    
    @JsonProperty("completed_at")
    private OffsetDateTime completedAt;

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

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

    public String getCsi() {
        return csi;
    }

    public void setCsi(String csi) {
        this.csi = csi;
    }

    public String getComponentName() {
        return componentName;
    }

    public void setComponentName(String componentName) {
        this.componentName = componentName;
    }

    public String getBuildId() {
        return buildId;
    }

    public void setBuildId(String buildId) {
        this.buildId = buildId;
    }

    public String getScanningTool() {
        return scanningTool;
    }

    public void setScanningTool(String scanningTool) {
        this.scanningTool = scanningTool;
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

    public String getScanType() {
        return scanType;
    }

    public void setScanType(String scanType) {
        this.scanType = scanType;
    }

    public String getGitCommitId() {
        return gitCommitId;
    }

    public void setGitCommitId(String gitCommitId) {
        this.gitCommitId = gitCommitId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Map<String, Object> getResult() {
        return result;
    }

    public void setResult(Map<String, Object> result) {
        this.result = result;
    }

    public Map<String, Object> getException() {
        return exception;
    }

    public void setException(Map<String, Object> exception) {
        this.exception = exception;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getLogs() {
        return logs;
    }

    public void setLogs(String logs) {
        this.logs = logs;
    }

    public Map<String, Object> getInput() {
        return input;
    }

    public void setInput(Map<String, Object> input) {
        this.input = input;
    }

    public List<ActivityDTO> getActivities() {
        return activities;
    }

    public void setActivities(List<ActivityDTO> activities) {
        this.activities = activities;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(OffsetDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public OffsetDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(OffsetDateTime completedAt) {
        this.completedAt = completedAt;
    }
}

