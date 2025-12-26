package com.appsec.security;

import io.quarkus.security.identity.SecurityIdentity;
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
import java.util.stream.Collectors;

/**
 * Authorization filter for group-based access control.
 * Supports admin, VA, and CSI-specific groups.
 * Extracts user groups from OIDC token claims via SecurityIdentity.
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

    @Inject
    SecurityIdentity securityIdentity;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        // Skip authorization if OIDC is disabled (local development)
        if (!oidcEnabled) {
            LOGGER.fine("OIDC disabled - skipping authorization");
            return;
        }

        // Skip auth endpoints - they handle their own authentication
        String path = requestContext.getUriInfo().getPath();
        if (path.startsWith("/auth") || path.startsWith("/api/auth")) {
            return;
        }

        // Skip health and metrics endpoints
        if (path.startsWith("/health") || path.startsWith("/metrics") || 
            path.startsWith("/openapi") || path.startsWith("/swagger-ui")) {
            return;
        }

        // Check if user is authenticated
        if (securityIdentity.isAnonymous()) {
            LOGGER.fine("Unauthenticated request to: " + path);
            requestContext.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "Authentication required"))
                    .build());
            return;
        }

        // Extract user groups
        Set<String> userGroups = extractUserGroups();
        LOGGER.fine("User groups: " + userGroups + " for path: " + path);

        // Check if path requires CSI-specific access (e.g., /workflows?csi=123)
        String csiParam = requestContext.getUriInfo().getQueryParameters().getFirst("csi");
        if (csiParam != null && !csiParam.isEmpty()) {
            if (!hasAccessToCsi(csiParam, userGroups)) {
                LOGGER.warning("User " + securityIdentity.getPrincipal().getName() + 
                        " denied access to CSI: " + csiParam);
                requestContext.abortWith(Response.status(Response.Status.FORBIDDEN)
                        .entity(Map.of("error", "Access denied to CSI: " + csiParam))
                        .build());
                return;
            }
        }

        // For now, allow all authenticated users to access other endpoints
        // Additional authorization can be added here for specific paths
        LOGGER.fine("Authorization check passed for path: " + path);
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
     * Extract user groups from SecurityIdentity.
     * Groups are extracted from OIDC token claims (typically 'groups' claim)
     * and also from roles assigned to the SecurityIdentity.
     */
    private Set<String> extractUserGroups() {
        Set<String> groups = new HashSet<>();

        // Get roles (which may include groups)
        Set<String> roles = securityIdentity.getRoles();
        groups.addAll(roles);

        // Extract groups from token claims
        // Groups are typically in the 'groups' claim
        Object groupsClaim = securityIdentity.getAttribute("groups");
        if (groupsClaim != null) {
            if (groupsClaim instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> groupsList = (List<String>) groupsClaim;
                groups.addAll(groupsList);
            } else if (groupsClaim instanceof String) {
                groups.add((String) groupsClaim);
            } else if (groupsClaim instanceof String[]) {
                groups.addAll(Arrays.asList((String[]) groupsClaim));
            }
        }

        // Also check for 'group' (singular) claim
        Object groupClaim = securityIdentity.getAttribute("group");
        if (groupClaim != null) {
            if (groupClaim instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> groupList = (List<String>) groupClaim;
                groups.addAll(groupList);
            } else if (groupClaim instanceof String) {
                groups.add((String) groupClaim);
            }
        }

        LOGGER.fine("Extracted groups from SecurityIdentity: " + groups);
        return groups;
    }
}

