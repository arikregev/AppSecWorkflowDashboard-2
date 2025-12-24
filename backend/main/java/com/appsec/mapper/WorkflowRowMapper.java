package com.appsec.mapper;

import com.appsec.model.Workflow;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * JDBI row mapper for Workflow model.
 * Handles JSONB fields by parsing them as JSON strings to Map objects.
 */
public class WorkflowRowMapper implements RowMapper<Workflow> {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Workflow map(ResultSet rs, StatementContext ctx) throws SQLException {
        Workflow workflow = new Workflow();
        
        workflow.setId((UUID) rs.getObject("id"));
        workflow.setRequestId((UUID) rs.getObject("request_id"));
        workflow.setWorkflowId(rs.getString("workflow_id"));
        workflow.setRunId(rs.getString("run_id"));
        workflow.setScanningTool(rs.getString("scanning_tool"));
        workflow.setScanType(rs.getString("scan_type"));
        workflow.setStatus(rs.getString("status"));
        
        // Handle JSONB result field
        String resultJson = rs.getString("result");
        if (resultJson != null && !resultJson.isEmpty()) {
            try {
                workflow.setResult(objectMapper.readValue(resultJson, new TypeReference<Map<String, Object>>() {}));
            } catch (Exception e) {
                // If parsing fails, set as empty map or log error
                workflow.setResult(new HashMap<>());
            }
        }
        
        // Handle JSONB input field
        String inputJson = rs.getString("input");
        if (inputJson != null && !inputJson.isEmpty()) {
            try {
                workflow.setInput(objectMapper.readValue(inputJson, new TypeReference<Map<String, Object>>() {}));
            } catch (Exception e) {
                // If parsing fails, set as empty map or log error
                workflow.setInput(new HashMap<>());
            }
        }
        
        Timestamp startedAt = rs.getTimestamp("started_at");
        if (startedAt != null) {
            workflow.setStartedAt(startedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        Timestamp completedAt = rs.getTimestamp("completed_at");
        if (completedAt != null) {
            workflow.setCompletedAt(completedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        workflow.setDurationSeconds(rs.getInt("duration_seconds"));
        if (rs.wasNull()) {
            workflow.setDurationSeconds(null);
        }
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            workflow.setCreatedAt(createdAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            workflow.setUpdatedAt(updatedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        return workflow;
    }
}

