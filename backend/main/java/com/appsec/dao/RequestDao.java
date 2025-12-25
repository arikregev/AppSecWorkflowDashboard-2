package com.appsec.dao;

import com.appsec.model.Request;
import org.jdbi.v3.sqlobject.config.RegisterRowMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.customizer.BindBean;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;
import org.jdbi.v3.sqlobject.transaction.Transaction;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBI DAO for Request table.
 * READ-ONLY: This table is managed by another service (Kafka message producer).
 * Write methods are kept for reference but should not be used by this backend.
 */
@RegisterRowMapper(com.appsec.mapper.RequestRowMapper.class)
public interface RequestDao {
    
    @SqlQuery("SELECT * FROM request WHERE id = :id")
    Optional<Request> findById(@Bind("id") UUID id);
    
    @SqlQuery("SELECT * FROM request WHERE request_id = :requestId")
    Optional<Request> findByRequestId(@Bind("requestId") String requestId);
    
    @SqlQuery("SELECT * FROM request WHERE source_id = :sourceId ORDER BY created_at DESC")
    List<Request> findBySourceId(@Bind("sourceId") UUID sourceId);
    
    @SqlQuery("SELECT * FROM request ORDER BY created_at DESC")
    List<Request> findAll();
    
    /**
     * @deprecated This backend should not write to the request table.
     * Requests are created by the Kafka message producer.
     * This method is kept for reference only.
     */
    @Deprecated
    @Transaction
    @SqlUpdate("INSERT INTO request (id, source_id, request_id, branch_name, build_id, source_download_url, event_type, type, git_commit_id, scan_type, created_at, updated_at) " +
               "VALUES (gen_random_uuid(), :sourceId, :requestId, :branchName, :buildId, :sourceDownloadUrl, :eventType, :type, :gitCommitId, :scanType, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    int insert(@BindBean Request request);
    
    /**
     * @deprecated This backend should not write to the request table.
     * Requests are created by the Kafka message producer.
     * This method is kept for reference only.
     */
    @Deprecated
    @Transaction
    @SqlUpdate("INSERT INTO request (id, source_id, request_id, branch_name, build_id, source_download_url, event_type, type, git_commit_id, scan_type, created_at, updated_at) " +
               "VALUES (:id, :sourceId, :requestId, :branchName, :buildId, :sourceDownloadUrl, :eventType, :type, :gitCommitId, :scanType, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    int insertWithId(@Bind("id") UUID id, @BindBean Request request);
    
    /**
     * @deprecated This backend should not write to the request table.
     * Requests are created by the Kafka message producer.
     * This method is kept for reference only.
     */
    @Deprecated
    @Transaction
    @SqlUpdate("UPDATE request SET branch_name = :branchName, build_id = :buildId, source_download_url = :sourceDownloadUrl, " +
               "event_type = :eventType, type = :type, git_commit_id = :gitCommitId, scan_type = :scanType, updated_at = CURRENT_TIMESTAMP " +
               "WHERE id = :id")
    int update(@BindBean Request request);
    
    @SqlQuery("SELECT DISTINCT build_id FROM request WHERE source_id = :sourceId AND build_id IS NOT NULL ORDER BY build_id")
    List<String> findDistinctBuildIdsBySourceId(@Bind("sourceId") UUID sourceId);
}

