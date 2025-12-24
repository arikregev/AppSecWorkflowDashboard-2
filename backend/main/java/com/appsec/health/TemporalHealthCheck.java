package com.appsec.health;

import com.appsec.config.TemporalConfig;
import io.temporal.client.WorkflowClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

import java.util.logging.Logger;

/**
 * Health check for Temporal connectivity.
 */
@Readiness
@ApplicationScoped
public class TemporalHealthCheck implements HealthCheck {
    private static final Logger LOGGER = Logger.getLogger(TemporalHealthCheck.class.getName());

    @Inject
    TemporalConfig temporalConfig;

    @Override
    public HealthCheckResponse call() {
        try {
            WorkflowClient client = temporalConfig.workflowClient();
            if (client == null) {
                return HealthCheckResponse.named("Temporal connection health check")
                        .down()
                        .withData("error", "Temporal client not initialized")
                        .build();
            }

            // Basic check - verify client is configured
            String namespace = client.getOptions().getNamespace();
            return HealthCheckResponse.named("Temporal connection health check")
                    .up()
                    .withData("namespace", namespace)
                    .build();
        } catch (Exception e) {
            LOGGER.severe("Temporal health check failed: " + e.getMessage());
            return HealthCheckResponse.named("Temporal connection health check")
                    .down()
                    .withData("error", e.getMessage())
                    .build();
        }
    }
}

