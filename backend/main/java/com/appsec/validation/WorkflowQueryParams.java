package com.appsec.validation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * Validation class for workflow query parameters.
 */
public class WorkflowQueryParams {
    @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "CSI must contain only alphanumeric characters, hyphens, and underscores")
    private String csi;

    @Pattern(regexp = "^[A-Za-z0-9_.-]*$", message = "Component name must contain only alphanumeric characters, dots, hyphens, and underscores")
    private String componentName;

    @Pattern(regexp = "^[A-Za-z0-9_.-]*$", message = "Build ID must contain only alphanumeric characters, dots, hyphens, and underscores")
    private String buildId;

    @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "Scanning tool must contain only alphanumeric characters, hyphens, and underscores")
    private String scanningTool;

    @Pattern(regexp = "^(RUNNING|COMPLETED|FAILED|CANCELLED|TIMED_OUT|TERMINATED)?$", 
             message = "Status must be one of: RUNNING, COMPLETED, FAILED, CANCELLED, TIMED_OUT, TERMINATED")
    private String status;

    @Min(value = 1, message = "Page must be at least 1")
    @Max(value = 1000, message = "Page must be at most 1000")
    private Integer page = 1;

    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 100, message = "Page size must be at most 100")
    private Integer pageSize = 25;

    // Getters and setters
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}

