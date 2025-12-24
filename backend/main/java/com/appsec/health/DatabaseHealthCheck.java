package com.appsec.health;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.jdbi.v3.core.Jdbi;

import java.util.logging.Logger;

/**
 * Health check for database connectivity.
 */
@Readiness
@ApplicationScoped
public class DatabaseHealthCheck implements HealthCheck {
    private static final Logger LOGGER = Logger.getLogger(DatabaseHealthCheck.class.getName());

    @Inject
    Jdbi jdbi;

    @Override
    public HealthCheckResponse call() {
        try {
            jdbi.withHandle(handle -> {
                handle.execute("SELECT 1");
                return null;
            });
            return HealthCheckResponse.named("Database connections health check")
                    .up()
                    .withData("<default>", "UP")
                    .build();
        } catch (Exception e) {
            LOGGER.severe("Database health check failed: " + e.getMessage());
            return HealthCheckResponse.named("Database connections health check")
                    .down()
                    .withData("error", e.getMessage())
                    .build();
        }
    }
}

