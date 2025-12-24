package com.appsec.dao;

import com.appsec.model.Csi;
import org.jdbi.v3.sqlobject.config.RegisterRowMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBI DAO for Csi table.
 * READ-ONLY: This table is managed by another service.
 */
@RegisterRowMapper(com.appsec.mapper.CsiRowMapper.class)
public interface CsiDao {
    
    @SqlQuery("SELECT * FROM csi WHERE id = :id")
    Optional<Csi> findById(@Bind("id") UUID id);
    
    @SqlQuery("SELECT * FROM csi WHERE csi_id = :csiId")
    Optional<Csi> findByCsiId(@Bind("csiId") Long csiId);
    
    @SqlQuery("SELECT * FROM csi ORDER BY csi_id")
    List<Csi> findAll();
    
    @SqlQuery("SELECT * FROM csi WHERE sector = :sector ORDER BY csi_id")
    List<Csi> findBySector(@Bind("sector") String sector);
    
    @SqlQuery("SELECT * FROM csi WHERE status = :status ORDER BY csi_id")
    List<Csi> findByStatus(@Bind("status") String status);
}

