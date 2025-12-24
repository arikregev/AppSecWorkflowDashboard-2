package com.appsec;

import com.appsec.config.TemporalConfig;
import io.temporal.client.WorkflowClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jdbi.v3.core.Jdbi;

import java.util.logging.Logger;

/**
 * Validates critical configurations and dependencies on application startup.
 */
@ApplicationScoped
public class StartupValidator {
    private static final Logger LOGGER = Logger.getLogger(StartupValidator.class.getName());

    @Inject
    Jdbi jdbi;

    @Inject
    TemporalConfig temporalConfig;

    @ConfigProperty(name = "kafka.bootstrap.servers", defaultValue = "localhost:9092")
    String kafkaBootstrapServers;

    @ConfigProperty(name = "temporal.namespace", defaultValue = "citi")
    String temporalNamespace;

    @ConfigProperty(name = "temporal.address", defaultValue = "localhost:7233")
    String temporalAddress;

    void onStart(@Observes jakarta.enterprise.context.Initialized ev) {
        LOGGER.info("Validating application configuration and dependencies...");

        // Validate database connection
        validateDatabase();

        // Validate Temporal configuration
        validateTemporal();

        // Validate Kafka configuration
        validateKafka();

        LOGGER.info("Startup validation completed successfully");
    }

    private void validateDatabase() {
        try {
            jdbi.withHandle(handle -> {
                handle.execute("SELECT 1");
                return null;
            });
            LOGGER.info("Database connection validated successfully");
        } catch (Exception e) {
            LOGGER.severe("Database validation failed: " + e.getMessage());
            throw new RuntimeException("Database connection validation failed", e);
        }
    }

    private void validateTemporal() {
        try {
            WorkflowClient client = temporalConfig.workflowClient();
            if (client == null) {
                throw new RuntimeException("Temporal client is null");
            }
            String namespace = client.getOptions().getNamespace();
            LOGGER.info("Temporal configuration validated - namespace: " + namespace);
        } catch (Exception e) {
            LOGGER.warning("Temporal validation failed (may be expected if Temporal is not running): " + e.getMessage());
            // Don't fail startup if Temporal is not available - it might be started later
        }
    }

    private void validateKafka() {
        if (kafkaBootstrapServers == null || kafkaBootstrapServers.isEmpty()) {
            LOGGER.warning("Kafka bootstrap servers not configured");
        } else {
            LOGGER.info("Kafka configuration validated - bootstrap servers: " + kafkaBootstrapServers);
        }
    }
}

