package com.appsec.service;

import com.appsec.dao.WorkflowDao;
import com.appsec.model.Workflow;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Service for complex workflow queries using JDBI SQL.
 */
@ApplicationScoped
public class WorkflowQueryService {
    private static final Logger LOGGER = Logger.getLogger(WorkflowQueryService.class.getName());

    @Inject
    Jdbi jdbi;

    /**
     * Find workflows with filters.
     */
    public List<Workflow> findWorkflows(
            Optional<String> csi,
            Optional<String> componentName,
            Optional<String> buildId,
            Optional<String> scanningTool,
            Optional<String> status,
            Optional<String> excludeStatus,
            Optional<String> scanType,
            Optional<String> branchName,
            Optional<String> search,
            int page,
            int pageSize) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            int offset = (page - 1) * pageSize;
            return workflowDao.findWithFilters(
                    csi.orElse(null), componentName.orElse(null), buildId.orElse(null), 
                    scanningTool.orElse(null), status.orElse(null), 
                    excludeStatus.orElse(null), scanType.orElse(null), 
                    branchName.orElse(null), search.orElse(null), pageSize, offset);
        } catch (Exception e) {
            LOGGER.severe("Error querying workflows: " + e.getMessage());
            throw new RuntimeException("Failed to query workflows", e);
        }
    }

    /**
     * Count workflows with filters.
     */
    public long countWorkflows(
            Optional<String> csi,
            Optional<String> componentName,
            Optional<String> buildId,
            Optional<String> scanningTool,
            Optional<String> status,
            Optional<String> excludeStatus,
            Optional<String> scanType,
            Optional<String> branchName,
            Optional<String> search) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            return workflowDao.countWithFilters(
                    csi.orElse(null), componentName.orElse(null), buildId.orElse(null), 
                    scanningTool.orElse(null), status.orElse(null),
                    excludeStatus.orElse(null), scanType.orElse(null), 
                    branchName.orElse(null), search.orElse(null));
        } catch (Exception e) {
            LOGGER.severe("Error counting workflows: " + e.getMessage());
            throw new RuntimeException("Failed to count workflows", e);
        }
    }

    /**
     * Find workflow by ID.
     */
    public Optional<Workflow> findById(UUID id) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            return workflowDao.findById(id);
        } catch (Exception e) {
            LOGGER.severe("Error finding workflow by ID: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Get distinct CSI values.
     */
    public List<String> getDistinctCsis() {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            return workflowDao.findDistinctCsis();
        } catch (Exception e) {
            LOGGER.severe("Error getting distinct CSIs: " + e.getMessage());
            throw new RuntimeException("Failed to get distinct CSIs", e);
        }
    }

    /**
     * Get distinct component names for a CSI.
     */
    public List<String> getDistinctComponents(String csiId) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            return workflowDao.findDistinctComponents(csiId);
        } catch (Exception e) {
            LOGGER.severe("Error getting distinct components: " + e.getMessage());
            throw new RuntimeException("Failed to get distinct components", e);
        }
    }

    /**
     * Get distinct build IDs for a CSI and component.
     */
    public List<String> getDistinctBuildIds(String csiId, String componentName) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            return workflowDao.findDistinctBuildIds(csiId, componentName);
        } catch (Exception e) {
            LOGGER.severe("Error getting distinct build IDs: " + e.getMessage());
            throw new RuntimeException("Failed to get distinct build IDs", e);
        }
    }

    /**
     * Get distinct scanning tools.
     */
    public List<String> getDistinctScanningTools(Optional<String> csiId, Optional<String> componentName) {
        try {
            WorkflowDao workflowDao = jdbi.onDemand(WorkflowDao.class);
            return workflowDao.findDistinctScanningTools(csiId.orElse(null), componentName.orElse(null));
        } catch (Exception e) {
            LOGGER.severe("Error getting distinct scanning tools: " + e.getMessage());
            throw new RuntimeException("Failed to get distinct scanning tools", e);
        }
    }
}

