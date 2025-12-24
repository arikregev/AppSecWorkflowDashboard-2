package com.appsec.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

import java.util.logging.Logger;

/**
 * Health check for Kafka connectivity.
 * Note: Actual Kafka connection check would require Kafka client.
 */
@Readiness
@ApplicationScoped
public class KafkaHealthCheck implements HealthCheck {
    private static final Logger LOGGER = Logger.getLogger(KafkaHealthCheck.class.getName());

    @ConfigProperty(name = "kafka.bootstrap.servers", defaultValue = "localhost:9092")
    String bootstrapServers;

    @Override
    public HealthCheckResponse call() {
        try {
            // Basic check - in production, you'd want to actually connect to Kafka
            if (bootstrapServers == null || bootstrapServers.isEmpty()) {
                return HealthCheckResponse.named("Kafka connection health check")
                        .down()
                        .withData("error", "Kafka bootstrap servers not configured")
                        .build();
            }

            return HealthCheckResponse.named("Kafka connection health check")
                    .up()
                    .withData("bootstrap.servers", bootstrapServers)
                    .build();
        } catch (Exception e) {
            LOGGER.severe("Kafka health check failed: " + e.getMessage());
            return HealthCheckResponse.named("Kafka connection health check")
                    .down()
                    .withData("error", e.getMessage())
                    .build();
        }
    }
}

