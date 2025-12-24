package com.appsec.mapper;

import com.appsec.model.Request;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JDBI row mapper for Request model.
 */
public class RequestRowMapper implements RowMapper<Request> {
    @Override
    public Request map(ResultSet rs, StatementContext ctx) throws SQLException {
        Request request = new Request();
        
        request.setId((UUID) rs.getObject("id"));
        request.setSourceId((UUID) rs.getObject("source_id"));
        request.setRequestId(rs.getString("request_id"));
        request.setBranchName(rs.getString("branch_name"));
        request.setBuildId(rs.getString("build_id"));
        request.setSourceDownloadUrl(rs.getString("source_download_url"));
        request.setEventType(rs.getString("event_type"));
        request.setType(rs.getString("type"));
        request.setGitCommitId(rs.getString("git_commit_id"));
        request.setScanType(rs.getString("scan_type"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            request.setCreatedAt(createdAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            request.setUpdatedAt(updatedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        return request;
    }
}

