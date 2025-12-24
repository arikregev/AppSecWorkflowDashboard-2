package com.appsec.service;

import com.appsec.dao.ScanReferenceConfigDao;
import com.appsec.model.ScanReferenceConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Service for caching scan reference config lookups.
 * Uses Quarkus Cache API for caching.
 */
@ApplicationScoped
public class ScanReferenceConfigCacheService {
    private static final Logger LOGGER = Logger.getLogger(ScanReferenceConfigCacheService.class.getName());

    @Inject
    Jdbi jdbi;

    /**
     * Find scan reference config by CSI, sector, and tool name.
     */
    public Optional<ScanReferenceConfig> findByCsiSectorTool(String csi, String sector, String toolName) {
        try {
            ScanReferenceConfigDao dao = jdbi.onDemand(ScanReferenceConfigDao.class);
            return dao.findByCsiSectorAndToolName(csi, sector, toolName);
        } catch (Exception e) {
            LOGGER.severe("Error finding scan reference config: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Find all scan reference configs for a CSI.
     */
    public List<ScanReferenceConfig> findByCsi(String csi) {
        try {
            ScanReferenceConfigDao dao = jdbi.onDemand(ScanReferenceConfigDao.class);
            return dao.findByCsi(csi);
        } catch (Exception e) {
            LOGGER.severe("Error finding scan reference configs by CSI: " + e.getMessage());
            throw new RuntimeException("Failed to find scan reference configs", e);
        }
    }

    /**
     * Find scan reference config by ID.
     */
    public Optional<ScanReferenceConfig> findById(UUID id) {
        try {
            ScanReferenceConfigDao dao = jdbi.onDemand(ScanReferenceConfigDao.class);
            return dao.findById(id);
        } catch (Exception e) {
            LOGGER.severe("Error finding scan reference config by ID: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Find all scan reference configs.
     */
    public List<ScanReferenceConfig> findAll() {
        try {
            ScanReferenceConfigDao dao = jdbi.onDemand(ScanReferenceConfigDao.class);
            return dao.findAll();
        } catch (Exception e) {
            LOGGER.severe("Error finding all scan reference configs: " + e.getMessage());
            throw new RuntimeException("Failed to find all scan reference configs", e);
        }
    }
}

