package com.appsec.mapper;

import com.appsec.model.Activity;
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
 * JDBI row mapper for Activity model.
 * Handles JSONB result field by parsing it as JSON string to Map object.
 */
public class ActivityRowMapper implements RowMapper<Activity> {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Activity map(ResultSet rs, StatementContext ctx) throws SQLException {
        Activity activity = new Activity();
        
        activity.setId((UUID) rs.getObject("id"));
        activity.setWorkflowId((UUID) rs.getObject("workflow_id"));
        activity.setActivityId(rs.getString("activity_id"));
        activity.setActivityType(rs.getString("activity_type"));
        activity.setStatus(rs.getString("status"));
        
        // Handle JSONB result field
        String resultJson = rs.getString("result");
        if (resultJson != null && !resultJson.isEmpty()) {
            try {
                activity.setResult(objectMapper.readValue(resultJson, new TypeReference<Map<String, Object>>() {}));
            } catch (Exception e) {
                // If parsing fails, set as empty map or log error
                activity.setResult(new HashMap<>());
            }
        }
        
        activity.setException(rs.getString("exception"));
        
        Timestamp startedAt = rs.getTimestamp("started_at");
        if (startedAt != null) {
            activity.setStartedAt(startedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        Timestamp completedAt = rs.getTimestamp("completed_at");
        if (completedAt != null) {
            activity.setCompletedAt(completedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        activity.setDurationSeconds(rs.getInt("duration_seconds"));
        if (rs.wasNull()) {
            activity.setDurationSeconds(null);
        }
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            activity.setCreatedAt(createdAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            activity.setUpdatedAt(updatedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        return activity;
    }
}

