package com.appsec.service;

import com.appsec.dao.RequestDao;
import com.appsec.model.Request;
import com.appsec.model.Source;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.sqlobject.transaction.Transaction;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Service to create Request entities from Kafka message data using JDBI SQL INSERT.
 * Handles transaction management.
 */
@ApplicationScoped
public class RequestService {
    private static final Logger LOGGER = Logger.getLogger(RequestService.class.getName());

    @Inject
    Jdbi jdbi;

    @Inject
    SourceLookupService sourceLookupService;

    /**
     * Create or find existing Request entity from Kafka message data.
     * 
     * @param requestId The request ID
     * @param repositoryUrl The repository URL
     * @param componentId The component ID
     * @param branchName The branch name
     * @param buildId The build ID
     * @param sourceDownloadUrl The source download URL
     * @param eventType The event type
     * @param type The request type (required, not null)
     * @param gitCommitId The git commit ID
     * @param scanType The scan type
     * @return The created or existing Request entity
     */
    public Request createOrFindRequest(
            String requestId,
            String repositoryUrl,
            String componentId,
            String branchName,
            String buildId,
            String sourceDownloadUrl,
            String eventType,
            String type,
            String gitCommitId,
            String scanType) {
        
        if (requestId == null || requestId.isEmpty()) {
            throw new IllegalArgumentException("requestId cannot be null or empty");
        }
        
        if (type == null || type.isEmpty()) {
            throw new IllegalArgumentException("type cannot be null or empty");
        }

        // Lookup Source
        Optional<Source> sourceOpt = sourceLookupService.lookupSource(repositoryUrl, componentId);
        if (sourceOpt.isEmpty()) {
            throw new IllegalStateException(
                String.format("Source not found for repository_url=%s, component_id=%s", 
                    repositoryUrl, componentId));
        }
        
        Source source = sourceOpt.get();
        
        // Check if Request already exists
        RequestDao requestDao = jdbi.onDemand(RequestDao.class);
        Optional<Request> existingRequest = requestDao.findByRequestId(requestId);
        
        if (existingRequest.isPresent()) {
            LOGGER.info(String.format("Request already exists with request_id=%s", requestId));
            return existingRequest.get();
        }
        
        // Create new Request
        Request request = new Request();
        request.setId(UUID.randomUUID());
        request.setSourceId(source.getId());
        request.setRequestId(requestId);
        request.setBranchName(branchName);
        request.setBuildId(buildId);
        request.setSourceDownloadUrl(sourceDownloadUrl);
        request.setEventType(eventType);
        request.setType(type);
        request.setGitCommitId(gitCommitId);
        request.setScanType(scanType);
        
        // Insert using JDBI
        jdbi.useTransaction(handle -> {
            RequestDao dao = handle.attach(RequestDao.class);
            dao.insertWithId(request.getId(), request);
        });
        
        LOGGER.info(String.format("Created new Request with request_id=%s, id=%s", 
            requestId, request.getId()));
        
        return request;
    }
}

