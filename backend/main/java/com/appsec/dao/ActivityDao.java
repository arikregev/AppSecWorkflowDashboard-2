package com.appsec.dao;

import com.appsec.model.Activity;
import org.jdbi.v3.sqlobject.config.RegisterRowMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;
import org.jdbi.v3.sqlobject.transaction.Transaction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBI DAO for Activity table.
 * Supports read and write operations.
 */
@RegisterRowMapper(com.appsec.mapper.ActivityRowMapper.class)
public interface ActivityDao {
    
    @SqlQuery("SELECT * FROM activity WHERE id = :id")
    Optional<Activity> findById(@Bind("id") UUID id);
    
    @SqlQuery("SELECT * FROM activity WHERE workflow_id = :workflowId ORDER BY started_at, created_at")
    List<Activity> findByWorkflowId(@Bind("workflowId") UUID workflowId);
    
    @SqlQuery("SELECT * FROM activity WHERE workflow_id = :workflowId AND activity_id = :activityId")
    Optional<Activity> findByWorkflowIdAndActivityId(
        @Bind("workflowId") UUID workflowId,
        @Bind("activityId") String activityId
    );
    
    @SqlQuery("SELECT * FROM activity WHERE status = :status ORDER BY created_at DESC")
    List<Activity> findByStatus(@Bind("status") String status);
    
    @Transaction
    @SqlUpdate("INSERT INTO activity (id, workflow_id, activity_id, activity_type, status, result, exception, started_at, completed_at, duration_seconds, created_at, updated_at) " +
               "VALUES (gen_random_uuid(), :workflowId, :activityId, :activityType, :status, CAST(:result AS JSONB), :exception, :startedAt, :completedAt, :durationSeconds, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    int insert(@Bind("workflowId") UUID workflowId,
               @Bind("activityId") String activityId,
               @Bind("activityType") String activityType,
               @Bind("status") String status,
               @Bind("result") String resultJson,
               @Bind("exception") String exception,
               @Bind("startedAt") java.time.OffsetDateTime startedAt,
               @Bind("completedAt") java.time.OffsetDateTime completedAt,
               @Bind("durationSeconds") Integer durationSeconds);
    
    @Transaction
    @SqlUpdate("INSERT INTO activity (id, workflow_id, activity_id, activity_type, status, result, exception, started_at, completed_at, duration_seconds, created_at, updated_at) " +
               "VALUES (:id, :workflowId, :activityId, :activityType, :status, CAST(:result AS JSONB), :exception, :startedAt, :completedAt, :durationSeconds, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    int insertWithId(@Bind("id") UUID id,
                     @Bind("workflowId") UUID workflowId,
                     @Bind("activityId") String activityId,
                     @Bind("activityType") String activityType,
                     @Bind("status") String status,
                     @Bind("result") String resultJson,
                     @Bind("exception") String exception,
                     @Bind("startedAt") java.time.OffsetDateTime startedAt,
                     @Bind("completedAt") java.time.OffsetDateTime completedAt,
                     @Bind("durationSeconds") Integer durationSeconds);
    
    @Transaction
    @SqlUpdate("UPDATE activity SET status = :status, result = CAST(:result AS JSONB), exception = :exception, " +
               "started_at = :startedAt, completed_at = :completedAt, duration_seconds = :durationSeconds, updated_at = CURRENT_TIMESTAMP " +
               "WHERE id = :id")
    int update(@Bind("id") UUID id,
               @Bind("status") String status,
               @Bind("result") String resultJson,
               @Bind("exception") String exception,
               @Bind("startedAt") java.time.OffsetDateTime startedAt,
               @Bind("completedAt") java.time.OffsetDateTime completedAt,
               @Bind("durationSeconds") Integer durationSeconds);
    
    @Transaction
    @SqlUpdate("DELETE FROM activity WHERE workflow_id = :workflowId")
    int deleteByWorkflowId(@Bind("workflowId") UUID workflowId);
}

