package com.appsec.dao;

import com.appsec.model.Source;
import org.jdbi.v3.sqlobject.config.RegisterRowMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBI DAO for Source table.
 * READ-ONLY: This table is managed by another service.
 */
@RegisterRowMapper(com.appsec.mapper.SourceRowMapper.class)
public interface SourceDao {
    
    @SqlQuery("SELECT * FROM source WHERE id = :id")
    Optional<Source> findById(@Bind("id") UUID id);
    
    @SqlQuery("SELECT * FROM source WHERE csi_id = :csiId ORDER BY repository_url, component_id")
    List<Source> findByCsiId(@Bind("csiId") UUID csiId);
    
    @SqlQuery("SELECT * FROM source WHERE repository_url = :repositoryUrl AND component_id = :componentId")
    Optional<Source> findByRepositoryUrlAndComponentId(
        @Bind("repositoryUrl") String repositoryUrl,
        @Bind("componentId") String componentId
    );
    
    @SqlQuery("SELECT * FROM source WHERE repository_url = :repositoryUrl")
    List<Source> findByRepositoryUrl(@Bind("repositoryUrl") String repositoryUrl);
    
    @SqlQuery("SELECT DISTINCT component_id FROM source WHERE csi_id = :csiId ORDER BY component_id")
    List<String> findDistinctComponentsByCsiId(@Bind("csiId") UUID csiId);
    
    @SqlQuery("SELECT * FROM source ORDER BY repository_url, component_id")
    List<Source> findAll();
}

