package com.appsec.service;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service to parse workflow_id format: {CSI}:{ComponentName}:{BuildID}:{ScanningTool}
 * and extract components.
 */
@ApplicationScoped
public class WorkflowIdParser {
    
    // Pattern: CSI:ComponentName:BuildID:ScanningTool
    private static final Pattern WORKFLOW_ID_PATTERN = Pattern.compile(
        "^([^:]+):([^:]+):([^:]+):([^:]+)$"
    );

    /**
     * Parsed workflow ID components.
     */
    public static class ParsedWorkflowId {
        private final String csi;
        private final String componentName;
        private final String buildId;
        private final String scanningTool;

        public ParsedWorkflowId(String csi, String componentName, String buildId, String scanningTool) {
            this.csi = csi;
            this.componentName = componentName;
            this.buildId = buildId;
            this.scanningTool = scanningTool;
        }

        public String getCsi() {
            return csi;
        }

        public String getComponentName() {
            return componentName;
        }

        public String getBuildId() {
            return buildId;
        }

        public String getScanningTool() {
            return scanningTool;
        }
    }

    /**
     * Parse workflow_id format and extract components.
     * 
     * @param workflowId The workflow ID to parse
     * @return ParsedWorkflowId with extracted components, or null if format is invalid
     */
    public ParsedWorkflowId parseWorkflowId(String workflowId) {
        if (workflowId == null || workflowId.isEmpty()) {
            return null;
        }

        Matcher matcher = WORKFLOW_ID_PATTERN.matcher(workflowId);
        if (matcher.matches()) {
            return new ParsedWorkflowId(
                matcher.group(1),  // CSI
                matcher.group(2),  // ComponentName
                matcher.group(3),  // BuildID
                matcher.group(4)   // ScanningTool
            );
        }

        return null;
    }

    /**
     * Check if workflow ID format is valid.
     * 
     * @param workflowId The workflow ID to validate
     * @return true if format is valid, false otherwise
     */
    public boolean isValidFormat(String workflowId) {
        return parseWorkflowId(workflowId) != null;
    }
}

