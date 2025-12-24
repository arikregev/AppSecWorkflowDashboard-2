package com.appsec.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * Statistics response matching frontend expectations.
 * Returns snake_case JSON.
 */
public class StatisticsDTO {
    @JsonProperty("total_workflows")
    private long totalWorkflows;
    
    @JsonProperty("by_status")
    private Map<String, Long> byStatus;
    
    @JsonProperty("by_csi")
    private Map<String, Long> byCsi;
    
    @JsonProperty("by_component")
    private Map<String, Long> byComponent;
    
    @JsonProperty("by_scanning_tool")
    private Map<String, Long> byScanningTool;
    
    @JsonProperty("by_scan_type")
    private Map<String, Long> byScanType;

    // Getters and Setters
    public long getTotalWorkflows() {
        return totalWorkflows;
    }

    public void setTotalWorkflows(long totalWorkflows) {
        this.totalWorkflows = totalWorkflows;
    }

    public Map<String, Long> getByStatus() {
        return byStatus;
    }

    public void setByStatus(Map<String, Long> byStatus) {
        this.byStatus = byStatus;
    }

    public Map<String, Long> getByCsi() {
        return byCsi;
    }

    public void setByCsi(Map<String, Long> byCsi) {
        this.byCsi = byCsi;
    }

    public Map<String, Long> getByComponent() {
        return byComponent;
    }

    public void setByComponent(Map<String, Long> byComponent) {
        this.byComponent = byComponent;
    }

    public Map<String, Long> getByScanningTool() {
        return byScanningTool;
    }

    public void setByScanningTool(Map<String, Long> byScanningTool) {
        this.byScanningTool = byScanningTool;
    }

    public Map<String, Long> getByScanType() {
        return byScanType;
    }

    public void setByScanType(Map<String, Long> byScanType) {
        this.byScanType = byScanType;
    }
}

