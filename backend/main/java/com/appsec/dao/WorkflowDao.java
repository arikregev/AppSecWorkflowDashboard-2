package com.appsec.dao;

import com.appsec.model.Workflow;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jdbi.v3.sqlobject.config.RegisterRowMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.customizer.BindBean;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;
import org.jdbi.v3.sqlobject.transaction.Transaction;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBI DAO for Workflow table.
 * Supports read and write operations with filtering capabilities.
 */
@RegisterRowMapper(com.appsec.mapper.WorkflowRowMapper.class)
public interface WorkflowDao {
    
    @SqlQuery("SELECT * FROM workflow WHERE id = :id")
    Optional<Workflow> findById(@Bind("id") UUID id);
    
    @SqlQuery("SELECT * FROM workflow WHERE workflow_id = :workflowId AND run_id = :runId")
    Optional<Workflow> findByWorkflowIdAndRunId(
        @Bind("workflowId") String workflowId,
        @Bind("runId") String runId
    );
    
    @SqlQuery("SELECT * FROM workflow WHERE request_id = :requestId ORDER BY created_at DESC")
    List<Workflow> findByRequestId(@Bind("requestId") UUID requestId);
    
    @SqlQuery("SELECT * FROM workflow WHERE status = :status ORDER BY created_at DESC")
    List<Workflow> findByStatus(@Bind("status") String status);
    
    @SqlQuery("SELECT * FROM workflow WHERE status = ANY(CAST(:statuses AS text[])) ORDER BY created_at DESC")
    List<Workflow> findByStatusIn(@Bind("statuses") String statuses);
    
    @SqlQuery("SELECT * FROM workflow WHERE scanning_tool = :scanningTool ORDER BY created_at DESC")
    List<Workflow> findByScanningTool(@Bind("scanningTool") String scanningTool);
    
    @Transaction
    @SqlUpdate("INSERT INTO workflow (id, request_id, workflow_id, run_id, scanning_tool, scan_type, status, result, input, started_at, completed_at, duration_seconds, created_at, updated_at) " +
               "VALUES (gen_random_uuid(), :requestId, :workflowId, :runId, :scanningTool, :scanType, :status, " +
               "CAST(:result AS JSONB), CAST(:input AS JSONB), :startedAt, :completedAt, :durationSeconds, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    int insert(@Bind("requestId") UUID requestId,
               @Bind("workflowId") String workflowId,
               @Bind("runId") String runId,
               @Bind("scanningTool") String scanningTool,
               @Bind("scanType") String scanType,
               @Bind("status") String status,
               @Bind("result") String resultJson,
               @Bind("input") String inputJson,
               @Bind("startedAt") java.time.OffsetDateTime startedAt,
               @Bind("completedAt") java.time.OffsetDateTime completedAt,
               @Bind("durationSeconds") Integer durationSeconds);
    
    @Transaction
    @SqlUpdate("INSERT INTO workflow (id, request_id, workflow_id, run_id, scanning_tool, scan_type, status, result, input, started_at, completed_at, duration_seconds, created_at, updated_at) " +
               "VALUES (:id, :requestId, :workflowId, :runId, :scanningTool, :scanType, :status, " +
               "CAST(:result AS JSONB), CAST(:input AS JSONB), :startedAt, :completedAt, :durationSeconds, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    int insertWithId(@Bind("id") UUID id,
                     @Bind("requestId") UUID requestId,
                     @Bind("workflowId") String workflowId,
                     @Bind("runId") String runId,
                     @Bind("scanningTool") String scanningTool,
                     @Bind("scanType") String scanType,
                     @Bind("status") String status,
                     @Bind("result") String resultJson,
                     @Bind("input") String inputJson,
                     @Bind("startedAt") java.time.OffsetDateTime startedAt,
                     @Bind("completedAt") java.time.OffsetDateTime completedAt,
                     @Bind("durationSeconds") Integer durationSeconds);
    
    @Transaction
    @SqlUpdate("UPDATE workflow SET status = :status, result = CAST(:result AS JSONB), input = CAST(:input AS JSONB), " +
               "started_at = :startedAt, completed_at = :completedAt, duration_seconds = :durationSeconds, updated_at = CURRENT_TIMESTAMP " +
               "WHERE id = :id")
    int update(@Bind("id") UUID id,
               @Bind("status") String status,
               @Bind("result") String resultJson,
               @Bind("input") String inputJson,
               @Bind("startedAt") java.time.OffsetDateTime startedAt,
               @Bind("completedAt") java.time.OffsetDateTime completedAt,
               @Bind("durationSeconds") Integer durationSeconds);
    
    @Transaction
    @SqlUpdate("UPDATE workflow SET status = :status, result = CAST(:result AS JSONB), updated_at = CURRENT_TIMESTAMP WHERE id = :id")
    int updateStatusAndResult(@Bind("id") UUID id,
                              @Bind("status") String status,
                              @Bind("result") String resultJson);
    
    // Complex filtering queries
    @SqlQuery("SELECT w.* FROM workflow w " +
              "JOIN request r ON w.request_id = r.id " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE (:csi IS NULL OR c.csi_id::text = :csi) " +
              "AND (:componentName IS NULL OR s.component_id = :componentName) " +
              "AND (:buildId IS NULL OR r.build_id = :buildId) " +
              "AND (:scanningTool IS NULL OR w.scanning_tool = :scanningTool) " +
              "AND (:status IS NULL OR w.status = :status) " +
              "AND (:excludeStatus IS NULL OR w.status != :excludeStatus) " +
              "AND (:scanType IS NULL OR w.scan_type = :scanType) " +
              "AND (:branchName IS NULL OR r.branch_name = :branchName) " +
              "AND (:search IS NULL OR w.workflow_id ILIKE '%' || :search || '%' OR r.build_id ILIKE '%' || :search || '%') " +
              "ORDER BY w.created_at DESC " +
              "LIMIT :pageSize OFFSET :offset")
    List<Workflow> findWithFilters(
            @Bind("csi") String csi,
            @Bind("componentName") String componentName,
            @Bind("buildId") String buildId,
            @Bind("scanningTool") String scanningTool,
            @Bind("status") String status,
            @Bind("excludeStatus") String excludeStatus,
            @Bind("scanType") String scanType,
            @Bind("branchName") String branchName,
            @Bind("search") String search,
            @Bind("pageSize") int pageSize,
            @Bind("offset") int offset);
    
    @SqlQuery("SELECT COUNT(*) FROM workflow w " +
              "JOIN request r ON w.request_id = r.id " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE (:csi IS NULL OR c.csi_id::text = :csi) " +
              "AND (:componentName IS NULL OR s.component_id = :componentName) " +
              "AND (:buildId IS NULL OR r.build_id = :buildId) " +
              "AND (:scanningTool IS NULL OR w.scanning_tool = :scanningTool) " +
              "AND (:status IS NULL OR w.status = :status) " +
              "AND (:excludeStatus IS NULL OR w.status != :excludeStatus) " +
              "AND (:scanType IS NULL OR w.scan_type = :scanType) " +
              "AND (:branchName IS NULL OR r.branch_name = :branchName) " +
              "AND (:search IS NULL OR w.workflow_id ILIKE '%' || :search || '%' OR r.build_id ILIKE '%' || :search || '%')")
    long countWithFilters(
            @Bind("csi") String csi,
            @Bind("componentName") String componentName,
            @Bind("buildId") String buildId,
            @Bind("scanningTool") String scanningTool,
            @Bind("status") String status,
            @Bind("excludeStatus") String excludeStatus,
            @Bind("scanType") String scanType,
            @Bind("branchName") String branchName,
            @Bind("search") String search);
    
    @SqlQuery("SELECT DISTINCT c.csi_id::text FROM csi c " +
              "JOIN source s ON c.id = s.csi_id " +
              "JOIN request r ON s.id = r.source_id " +
              "JOIN workflow w ON r.id = w.request_id " +
              "ORDER BY c.csi_id::text")
    List<String> findDistinctCsis();
    
    // Get components from source table (even if no workflows exist yet)
    @SqlQuery("SELECT DISTINCT s.component_id FROM source s " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE c.csi_id::text = :csiId " +
              "AND s.component_id IS NOT NULL " +
              "ORDER BY s.component_id")
    List<String> findDistinctComponents(@Bind("csiId") String csiId);
    
    // Get build IDs from request table (even if no workflows exist yet)
    @SqlQuery("SELECT DISTINCT r.build_id FROM request r " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE c.csi_id::text = :csiId AND s.component_id = :componentName " +
              "AND r.build_id IS NOT NULL " +
              "ORDER BY r.build_id DESC")
    List<String> findDistinctBuildIds(@Bind("csiId") String csiId, @Bind("componentName") String componentName);
    
    // Get scanning tools from workflow table (requires workflows to exist)
    // If no workflows exist, return empty list (this is expected)
    @SqlQuery("SELECT DISTINCT w.scanning_tool FROM workflow w " +
              "JOIN request r ON w.request_id = r.id " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE (:csiId IS NULL OR c.csi_id::text = :csiId) " +
              "AND (:componentName IS NULL OR s.component_id = :componentName) " +
              "AND w.scanning_tool IS NOT NULL " +
              "ORDER BY w.scanning_tool")
    List<String> findDistinctScanningTools(@Bind("csiId") String csiId, @Bind("componentName") String componentName);
    
    // Statistics queries - simplified
    @SqlQuery("SELECT w.status, COUNT(*) as count FROM workflow w " +
              "JOIN request r ON w.request_id = r.id " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE (:csiIds IS NULL OR c.csi_id::text = ANY(string_to_array(:csiIds, ','))) " +
              "AND (:startTime IS NULL OR w.created_at >= :startTime::timestamp) " +
              "AND w.status IS NOT NULL " +
              "GROUP BY w.status")
    List<Map<String, Object>> getStatusCounts(@Bind("csiIds") String csiIds, @Bind("startTime") String startTime);
    
    @SqlQuery("SELECT c.csi_id::text as csi, COUNT(*) as count FROM workflow w " +
              "JOIN request r ON w.request_id = r.id " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE (:csiIds IS NULL OR c.csi_id::text = ANY(string_to_array(:csiIds, ','))) " +
              "AND (:startTime IS NULL OR w.created_at >= :startTime::timestamp) " +
              "GROUP BY c.csi_id")
    List<Map<String, Object>> getCsiCounts(@Bind("csiIds") String csiIds, @Bind("startTime") String startTime);
    
    @SqlQuery("SELECT s.component_id as component, COUNT(*) as count FROM workflow w " +
              "JOIN request r ON w.request_id = r.id " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE (:csiIds IS NULL OR c.csi_id::text = ANY(string_to_array(:csiIds, ','))) " +
              "AND (:startTime IS NULL OR w.created_at >= :startTime::timestamp) " +
              "AND s.component_id IS NOT NULL " +
              "GROUP BY s.component_id")
    List<Map<String, Object>> getComponentCounts(@Bind("csiIds") String csiIds, @Bind("startTime") String startTime);
    
    @SqlQuery("SELECT w.scanning_tool as tool, COUNT(*) as count FROM workflow w " +
              "JOIN request r ON w.request_id = r.id " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE (:csiIds IS NULL OR c.csi_id::text = ANY(string_to_array(:csiIds, ','))) " +
              "AND (:startTime IS NULL OR w.created_at >= :startTime::timestamp) " +
              "AND w.scanning_tool IS NOT NULL " +
              "GROUP BY w.scanning_tool")
    List<Map<String, Object>> getScanningToolCounts(@Bind("csiIds") String csiIds, @Bind("startTime") String startTime);
    
    @SqlQuery("SELECT w.scan_type as scan_type, COUNT(*) as count FROM workflow w " +
              "JOIN request r ON w.request_id = r.id " +
              "JOIN source s ON r.source_id = s.id " +
              "JOIN csi c ON s.csi_id = c.id " +
              "WHERE (:csiIds IS NULL OR c.csi_id::text = ANY(string_to_array(:csiIds, ','))) " +
              "AND (:startTime IS NULL OR w.created_at >= :startTime::timestamp) " +
              "AND w.scan_type IS NOT NULL " +
              "GROUP BY w.scan_type")
    List<Map<String, Object>> getScanTypeCounts(@Bind("csiIds") String csiIds, @Bind("startTime") String startTime);
}

