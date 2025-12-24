package com.appsec.mapper;

import com.appsec.model.Csi;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JDBI row mapper for Csi model.
 */
public class CsiRowMapper implements RowMapper<Csi> {
    @Override
    public Csi map(ResultSet rs, StatementContext ctx) throws SQLException {
        Csi csi = new Csi();
        
        csi.setId((UUID) rs.getObject("id"));
        csi.setCsiId(rs.getLong("csi_id"));
        csi.setStatus(rs.getString("status"));
        csi.setSector(rs.getString("sector"));
        csi.setOperatingEnv(rs.getString("operating_env"));
        csi.setHostingModel(rs.getString("hosting_model"));
        csi.setDevelopmentModel(rs.getString("development_model"));
        csi.setCvmExemptionIndicator(rs.getBoolean("cvm_exemption_indicator"));
        csi.setCvmRequiredIndicator(rs.getBoolean("cvm_required_indicator"));
        csi.setPciInscopeIndicator(rs.getBoolean("pci_inscope_indicator"));
        csi.setAvaRequiredIndicator(rs.getBoolean("ava_required_indicator"));
        csi.setSastRequiredIndicator(rs.getBoolean("sast_required_indicator"));
        csi.setSastExemptionIndicator(rs.getBoolean("sast_exemption_indicator"));
        csi.setDastRequiredIndicator(rs.getBoolean("dast_required_indicator"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            csi.setCreatedAt(createdAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            csi.setUpdatedAt(updatedAt.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }
        
        return csi;
    }
}

