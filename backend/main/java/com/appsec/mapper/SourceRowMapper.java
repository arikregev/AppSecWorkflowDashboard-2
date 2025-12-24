package com.appsec.mapper;

import com.appsec.model.Source;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JDBI row mapper for Source model.
 */
public class SourceRowMapper implements RowMapper<Source> {
    @Override
    public Source map(ResultSet rs, StatementContext ctx) throws SQLException {
        Source source = new Source();
        
        source.setId((UUID) rs.getObject("id"));
        source.setCsiId((UUID) rs.getObject("csi_id"));
        source.setRepositoryUrl(rs.getString("repository_url"));
        source.setComponentId(rs.getString("component_id"));
        source.setAlm(rs.getString("alm"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            source.setCreatedAt(createdAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            source.setUpdatedAt(updatedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        return source;
    }
}

