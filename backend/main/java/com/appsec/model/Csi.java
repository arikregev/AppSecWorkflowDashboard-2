package com.appsec.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * POJO model for the csi table.
 * This table stores comprehensive CSI metadata including security scanning requirements.
 */
public class Csi {
    private UUID id;
    private Long csiId;
    private String status;
    private String sector;
    private String operatingEnv;
    private String hostingModel;
    private String developmentModel;
    private Boolean cvmExemptionIndicator;
    private Boolean cvmRequiredIndicator;
    private Boolean pciInscopeIndicator;
    private Boolean avaRequiredIndicator;
    private Boolean sastRequiredIndicator;
    private Boolean sastExemptionIndicator;
    private Boolean dastRequiredIndicator;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    // Default constructor
    public Csi() {
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Long getCsiId() {
        return csiId;
    }

    public void setCsiId(Long csiId) {
        this.csiId = csiId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSector() {
        return sector;
    }

    public void setSector(String sector) {
        this.sector = sector;
    }

    public String getOperatingEnv() {
        return operatingEnv;
    }

    public void setOperatingEnv(String operatingEnv) {
        this.operatingEnv = operatingEnv;
    }

    public String getHostingModel() {
        return hostingModel;
    }

    public void setHostingModel(String hostingModel) {
        this.hostingModel = hostingModel;
    }

    public String getDevelopmentModel() {
        return developmentModel;
    }

    public void setDevelopmentModel(String developmentModel) {
        this.developmentModel = developmentModel;
    }

    public Boolean getCvmExemptionIndicator() {
        return cvmExemptionIndicator;
    }

    public void setCvmExemptionIndicator(Boolean cvmExemptionIndicator) {
        this.cvmExemptionIndicator = cvmExemptionIndicator;
    }

    public Boolean getCvmRequiredIndicator() {
        return cvmRequiredIndicator;
    }

    public void setCvmRequiredIndicator(Boolean cvmRequiredIndicator) {
        this.cvmRequiredIndicator = cvmRequiredIndicator;
    }

    public Boolean getPciInscopeIndicator() {
        return pciInscopeIndicator;
    }

    public void setPciInscopeIndicator(Boolean pciInscopeIndicator) {
        this.pciInscopeIndicator = pciInscopeIndicator;
    }

    public Boolean getAvaRequiredIndicator() {
        return avaRequiredIndicator;
    }

    public void setAvaRequiredIndicator(Boolean avaRequiredIndicator) {
        this.avaRequiredIndicator = avaRequiredIndicator;
    }

    public Boolean getSastRequiredIndicator() {
        return sastRequiredIndicator;
    }

    public void setSastRequiredIndicator(Boolean sastRequiredIndicator) {
        this.sastRequiredIndicator = sastRequiredIndicator;
    }

    public Boolean getSastExemptionIndicator() {
        return sastExemptionIndicator;
    }

    public void setSastExemptionIndicator(Boolean sastExemptionIndicator) {
        this.sastExemptionIndicator = sastExemptionIndicator;
    }

    public Boolean getDastRequiredIndicator() {
        return dastRequiredIndicator;
    }

    public void setDastRequiredIndicator(Boolean dastRequiredIndicator) {
        this.dastRequiredIndicator = dastRequiredIndicator;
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

