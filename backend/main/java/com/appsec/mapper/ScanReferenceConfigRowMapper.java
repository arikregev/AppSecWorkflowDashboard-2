package com.appsec.mapper;

import com.appsec.model.ScanReferenceConfig;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JDBI row mapper for ScanReferenceConfig model.
 */
public class ScanReferenceConfigRowMapper implements RowMapper<ScanReferenceConfig> {
    @Override
    public ScanReferenceConfig map(ResultSet rs, StatementContext ctx) throws SQLException {
        ScanReferenceConfig config = new ScanReferenceConfig();
        
        config.setId((UUID) rs.getObject("id"));
        config.setCsi(rs.getString("csi"));
        config.setSector(rs.getString("sector"));
        config.setToolName(rs.getString("tool_name"));
        config.setHubUrl(rs.getString("hub_url"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            config.setCreatedAt(createdAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            config.setUpdatedAt(updatedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        return config;
    }
}

