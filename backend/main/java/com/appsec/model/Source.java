package com.appsec.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * POJO model for the source table.
 * This table stores repository and component information linked to CSI.
 */
public class Source {
    private UUID id;
    private UUID csiId;
    private String repositoryUrl;
    private String componentId;
    private String alm;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    // Default constructor
    public Source() {
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCsiId() {
        return csiId;
    }

    public void setCsiId(UUID csiId) {
        this.csiId = csiId;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public void setRepositoryUrl(String repositoryUrl) {
        this.repositoryUrl = repositoryUrl;
    }

    public String getComponentId() {
        return componentId;
    }

    public void setComponentId(String componentId) {
        this.componentId = componentId;
    }

    public String getAlm() {
        return alm;
    }

    public void setAlm(String alm) {
        this.alm = alm;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

