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
 * Service to lookup Request entities.
 * READ-ONLY: This service only reads from the request table.
 * Requests are created by the Kafka message producer (same source that sends Kafka messages).
 */
@ApplicationScoped
public class RequestService {
    private static final Logger LOGGER = Logger.getLogger(RequestService.class.getName());

    @Inject
    Jdbi jdbi;

    @Inject
    SourceLookupService sourceLookupService;

    /**
     * Find existing Request entity by request ID.
     * READ-ONLY: This method only looks up requests, it does not create them.
     * Requests must be created by the Kafka message producer before sending messages.
     * 
     * @param requestId The request ID (typically the workflow_id from Kafka message)
     * @return The existing Request entity, or empty if not found
     */
    public Optional<Request> findRequest(
            String requestId) {
        
        if (requestId == null || requestId.isEmpty()) {
            throw new IllegalArgumentException("requestId cannot be null or empty");
        }
        
        // Lookup Request - read-only operation
        RequestDao requestDao = jdbi.onDemand(RequestDao.class);
        Optional<Request> request = requestDao.findByRequestId(requestId);
        
        if (request.isPresent()) {
            LOGGER.info(String.format("Found Request with request_id=%s", requestId));
        } else {
            LOGGER.warning(String.format("Request not found with request_id=%s. " +
                "Request should be created by the Kafka message producer before sending messages.", requestId));
        }
        
        return request;
    }
}

