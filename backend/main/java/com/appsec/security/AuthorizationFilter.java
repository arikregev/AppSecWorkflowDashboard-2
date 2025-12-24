package com.appsec.security;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.*;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Authorization filter for group-based access control.
 * Supports admin, VA, and CSI-specific groups.
 * Note: OIDC is currently disabled, so this is a placeholder for future implementation.
 */
@Provider
@ApplicationScoped
public class AuthorizationFilter implements ContainerRequestFilter {
    private static final Logger LOGGER = Logger.getLogger(AuthorizationFilter.class.getName());

    @ConfigProperty(name = "security.admin-groups", defaultValue = "appsec-admins,platform-admins,security-admins")
    String adminGroups;

    @ConfigProperty(name = "security.va-group", defaultValue = "va-group")
    String vaGroup;

    @ConfigProperty(name = "security.csi-group-pattern", defaultValue = "{CSI}-appsec-workflows")
    String csiGroupPattern;

    @ConfigProperty(name = "quarkus.oidc.enabled", defaultValue = "false")
    boolean oidcEnabled;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        // Skip authorization if OIDC is disabled (local development)
        if (!oidcEnabled) {
            LOGGER.fine("OIDC disabled - skipping authorization");
            return;
        }

        // TODO: Implement actual OIDC token validation and group extraction
        // For now, this is a placeholder that will be implemented when OIDC is enabled
        
        String path = requestContext.getUriInfo().getPath();
        
        // Extract CSI from path if needed (e.g., /workflows?csi=123)
        // Check user groups against admin, VA, or CSI-specific groups
        
        // Placeholder implementation - will be replaced with actual OIDC integration
        LOGGER.fine("Authorization check for path: " + path);
    }

    /**
     * Check if user has access to a CSI.
     */
    private boolean hasAccessToCsi(String csiId, Set<String> userGroups) {
        // Check admin groups
        Set<String> adminGroupsSet = new HashSet<>(Arrays.asList(adminGroups.split(",")));
        if (userGroups.stream().anyMatch(adminGroupsSet::contains)) {
            return true;
        }

        // Check VA group
        if (userGroups.contains(vaGroup)) {
            return true;
        }

        // Check CSI-specific group
        String csiGroup = csiGroupPattern.replace("{CSI}", csiId);
        return userGroups.contains(csiGroup);
    }

    /**
     * Extract user groups from security context.
     * TODO: Implement when OIDC is enabled
     */
    private Set<String> extractUserGroups(ContainerRequestContext requestContext) {
        // Placeholder - will extract from OIDC token claims
        return new HashSet<>();
    }
}

