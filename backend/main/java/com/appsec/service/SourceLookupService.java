package com.appsec.service;

import com.appsec.dao.CsiDao;
import com.appsec.dao.SourceDao;
import com.appsec.model.Csi;
import com.appsec.model.Source;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.Optional;
import java.util.logging.Logger;

/**
 * Service to handle read-only Source and CSI lookups using JDBI SQL queries.
 * Gracefully handles missing entities.
 */
@ApplicationScoped
public class SourceLookupService {
    private static final Logger LOGGER = Logger.getLogger(SourceLookupService.class.getName());

    @Inject
    Jdbi jdbi;

    /**
     * Lookup Source by repository_url and component_id.
     * 
     * @param repositoryUrl The repository URL
     * @param componentId The component ID
     * @return Optional Source if found
     */
    public Optional<Source> lookupSource(String repositoryUrl, String componentId) {
        if (repositoryUrl == null || componentId == null) {
            return Optional.empty();
        }

        try {
            SourceDao sourceDao = jdbi.onDemand(SourceDao.class);
            Optional<Source> source = sourceDao.findByRepositoryUrlAndComponentId(repositoryUrl, componentId);
            
            if (source.isEmpty()) {
                LOGGER.warning(String.format("Source not found for repository_url=%s, component_id=%s", 
                    repositoryUrl, componentId));
            }
            
            return source;
        } catch (Exception e) {
            LOGGER.severe(String.format("Error looking up Source for repository_url=%s, component_id=%s: %s", 
                repositoryUrl, componentId, e.getMessage()));
            return Optional.empty();
        }
    }

    /**
     * Lookup CSI by csi_id (Long).
     * 
     * @param csiId The CSI ID as Long
     * @return Optional Csi if found
     */
    public Optional<Csi> lookupCsi(Long csiId) {
        if (csiId == null) {
            return Optional.empty();
        }

        try {
            CsiDao csiDao = jdbi.onDemand(CsiDao.class);
            Optional<Csi> csi = csiDao.findByCsiId(csiId);
            
            if (csi.isEmpty()) {
                LOGGER.warning(String.format("CSI not found for csi_id=%d", csiId));
            }
            
            return csi;
        } catch (Exception e) {
            LOGGER.severe(String.format("Error looking up CSI for csi_id=%d: %s", csiId, e.getMessage()));
            return Optional.empty();
        }
    }

    /**
     * Lookup CSI by csi_id (String).
     * 
     * @param csiIdStr The CSI ID as String
     * @return Optional Csi if found
     */
    public Optional<Csi> lookupCsi(String csiIdStr) {
        if (csiIdStr == null || csiIdStr.isEmpty()) {
            return Optional.empty();
        }

        try {
            Long csiId = Long.parseLong(csiIdStr);
            return lookupCsi(csiId);
        } catch (NumberFormatException e) {
            LOGGER.warning(String.format("Invalid CSI ID format: %s", csiIdStr));
            return Optional.empty();
        }
    }
}

