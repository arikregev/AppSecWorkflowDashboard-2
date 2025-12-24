package com.appsec.dao;

import com.appsec.model.ScanReferenceConfig;
import org.jdbi.v3.sqlobject.config.RegisterRowMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.customizer.BindBean;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;
import org.jdbi.v3.sqlobject.transaction.Transaction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBI DAO for ScanReferenceConfig table.
 * Supports read and write operations.
 */
@RegisterRowMapper(com.appsec.mapper.ScanReferenceConfigRowMapper.class)
public interface ScanReferenceConfigDao {
    
    @SqlQuery("SELECT * FROM scan_reference_config WHERE id = :id")
    Optional<ScanReferenceConfig> findById(@Bind("id") UUID id);
    
    @SqlQuery("SELECT * FROM scan_reference_config WHERE csi = :csi AND sector = :sector AND tool_name = :toolName")
    Optional<ScanReferenceConfig> findByCsiSectorAndToolName(
        @Bind("csi") String csi,
        @Bind("sector") String sector,
        @Bind("toolName") String toolName
    );
    
    @SqlQuery("SELECT * FROM scan_reference_config WHERE csi = :csi ORDER BY tool_name")
    List<ScanReferenceConfig> findByCsi(@Bind("csi") String csi);
    
    @SqlQuery("SELECT * FROM scan_reference_config WHERE tool_name = :toolName ORDER BY csi")
    List<ScanReferenceConfig> findByToolName(@Bind("toolName") String toolName);
    
    @SqlQuery("SELECT * FROM scan_reference_config ORDER BY csi, tool_name")
    List<ScanReferenceConfig> findAll();
    
    @Transaction
    @SqlUpdate("INSERT INTO scan_reference_config (id, csi, sector, tool_name, hub_url, created_at, updated_at) " +
               "VALUES (gen_random_uuid(), :csi, :sector, :toolName, :hubUrl, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    int insert(@BindBean ScanReferenceConfig config);
    
    @Transaction
    @SqlUpdate("INSERT INTO scan_reference_config (id, csi, sector, tool_name, hub_url, created_at, updated_at) " +
               "VALUES (:id, :csi, :sector, :toolName, :hubUrl, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    int insertWithId(@Bind("id") UUID id, @BindBean ScanReferenceConfig config);
    
    @Transaction
    @SqlUpdate("UPDATE scan_reference_config SET hub_url = :hubUrl, updated_at = CURRENT_TIMESTAMP WHERE id = :id")
    int update(@BindBean ScanReferenceConfig config);
    
    @Transaction
    @SqlUpdate("DELETE FROM scan_reference_config WHERE id = :id")
    int deleteById(@Bind("id") UUID id);
}

