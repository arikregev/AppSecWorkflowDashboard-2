package com.appsec.resource;

import com.appsec.dto.UserInfoDTO;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * REST endpoint for authentication operations.
 * Handles OIDC login flow through backend.
 */
@Path("/auth")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {
    private static final Logger LOGGER = Logger.getLogger(AuthResource.class.getName());

    @ConfigProperty(name = "quarkus.oidc.enabled", defaultValue = "false")
    boolean oidcEnabled;

    @ConfigProperty(name = "quarkus.oidc.auth-server-url")
    Optional<String> oidcAuthServerUrl;

    @ConfigProperty(name = "quarkus.oidc.client-id")
    Optional<String> oidcClientId;

    @Inject
    SecurityIdentity securityIdentity;

    /**
     * Initiates OIDC login flow.
     * Redirects to PingFederate authorization endpoint with all required parameters.
     */
    @GET
    @Path("/login")
    public Response login(
            @QueryParam("redirect_uri") String frontendRedirectUri, 
            @Context UriInfo uriInfo,
            @Context HttpServletRequest request) {
        if (!oidcEnabled) {
            LOGGER.warning("OIDC is disabled - login endpoint not available");
            return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                    .entity(Map.of("error", "OIDC authentication is not enabled"))
                    .build();
        }

        try {
            String authUrl = buildAuthorizationUrl(frontendRedirectUri, uriInfo, request);
            return Response.temporaryRedirect(URI.create(authUrl)).build();
        } catch (Exception e) {
            LOGGER.severe("Error initiating login: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to initiate login: " + e.getMessage()))
                    .build();
        }
    }

    /**
     * Returns current authenticated user information.
     */
    @GET
    @Path("/user")
    public Response getUser(@Context SecurityContext securityContext) {
        if (!oidcEnabled) {
            // In dev mode, return mock user if OIDC is disabled
            UserInfoDTO mockUser = new UserInfoDTO();
            mockUser.setId("dev-user");
            mockUser.setEmail("developer@company.com");
            mockUser.setName("Dev User");
            mockUser.setGroups(Arrays.asList("appsec-admins", "123456-appsec-workflows", "789012-appsec-workflows"));
            return Response.ok(mockUser).build();
        }

        if (securityContext.getUserPrincipal() == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "Not authenticated"))
                    .build();
        }

        try {
            UserInfoDTO userInfo = extractUserInfo(securityIdentity);
            return Response.ok(userInfo).build();
        } catch (Exception e) {
            LOGGER.severe("Error getting user info: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get user info: " + e.getMessage()))
                    .build();
        }
    }

    /**
     * Logs out the current user and clears session.
     */
    @POST
    @Path("/logout")
    public Response logout(@QueryParam("redirect_uri") String redirectUri) {
        if (!oidcEnabled) {
            return Response.ok(Map.of("message", "Logged out")).build();
        }

        try {
            // Quarkus OIDC handles logout through its own endpoint
            // We can redirect to the OIDC logout endpoint or just clear the session
            String logoutUrl = oidcAuthServerUrl.orElse("") + "/logout";
            if (redirectUri != null && !redirectUri.isEmpty()) {
                logoutUrl += "?redirect_uri=" + redirectUri;
            }
            return Response.temporaryRedirect(URI.create(logoutUrl)).build();
        } catch (Exception e) {
            LOGGER.severe("Error during logout: " + e.getMessage());
            return Response.ok(Map.of("message", "Logged out")).build();
        }
    }

    /**
     * Extract user information from SecurityIdentity.
     */
    private UserInfoDTO extractUserInfo(SecurityIdentity identity) {
        UserInfoDTO userInfo = new UserInfoDTO();
        
        // Get user principal name (usually the subject/ID)
        String principalName = identity.getPrincipal().getName();
        userInfo.setId(principalName);

        // Extract claims from the token
        // Groups are typically in the 'groups' claim or as roles
        Set<String> roles = identity.getRoles();
        List<String> groups = new ArrayList<>(roles);
        
        // Also check for groups claim in attributes
        Object groupsClaim = identity.getAttribute("groups");
        if (groupsClaim != null) {
            if (groupsClaim instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> groupsList = (List<String>) groupsClaim;
                groups.addAll(groupsList);
            } else if (groupsClaim instanceof String) {
                groups.add((String) groupsClaim);
            }
        }

        // Extract email from attributes
        String email = identity.getAttribute("email");
        if (email == null) {
            email = identity.getAttribute("preferred_username");
        }
        if (email == null) {
            email = principalName; // Fallback to principal name
        }
        userInfo.setEmail(email);

        // Extract name from attributes
        String name = identity.getAttribute("name");
        if (name == null) {
            name = identity.getAttribute("given_name") + " " + identity.getAttribute("family_name");
        }
        if (name == null || name.trim().isEmpty()) {
            name = principalName; // Fallback to principal name
        }
        userInfo.setName(name);

        // Remove duplicates and set groups
        userInfo.setGroups(groups.stream().distinct().collect(Collectors.toList()));

        return userInfo;
    }

    /**
     * Build authorization URL for OIDC provider.
     * Constructs the OIDC authorization endpoint URL with all required parameters including PKCE.
     */
    private String buildAuthorizationUrl(String frontendRedirectUri, UriInfo uriInfo, HttpServletRequest request) {
        String baseUrl = oidcAuthServerUrl.orElse("");
        if (baseUrl.isEmpty()) {
            throw new IllegalStateException("OIDC auth server URL not configured");
        }
        
        String clientId = oidcClientId.orElse("");
        if (clientId.isEmpty()) {
            throw new IllegalStateException("OIDC client ID not configured");
        }
        
        // Remove trailing slash from base URL
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        
        // Construct authorization endpoint URL
        // PingFederate typically uses /as/authorization.oauth2
        StringBuilder authUrl = new StringBuilder(baseUrl);
        if (!baseUrl.contains("/authorize") && !baseUrl.contains("/as/authorization.oauth2")) {
            // Append PingFederate authorization endpoint
            authUrl.append("/as/authorization.oauth2");
        }
        
        // Build the backend callback URL (absolute URL)
        // Use the request's base URI to construct the full callback URL
        String backendBaseUri = uriInfo.getBaseUri().toString();
        // Remove trailing slash
        if (backendBaseUri.endsWith("/")) {
            backendBaseUri = backendBaseUri.substring(0, backendBaseUri.length() - 1);
        }
        String backendCallbackUrl = backendBaseUri + "/api/auth/callback";
        
        // Generate state parameter (for CSRF protection)
        String state = generateState(frontendRedirectUri);
        
        // Generate PKCE code verifier and challenge
        String codeVerifier = generateCodeVerifier();
        String codeChallenge = generateCodeChallenge(codeVerifier);
        
        // Store code_verifier in session for later use during token exchange
        HttpSession session = request.getSession(true);
        session.setAttribute("oidc_code_verifier", codeVerifier);
        session.setAttribute("oidc_state", state);
        LOGGER.fine("Stored code_verifier and state in session");
        
        // Build query parameters
        StringBuilder queryParams = new StringBuilder();
        queryParams.append("?client_id=").append(java.net.URLEncoder.encode(clientId, StandardCharsets.UTF_8));
        queryParams.append("&redirect_uri=").append(java.net.URLEncoder.encode(backendCallbackUrl, StandardCharsets.UTF_8));
        queryParams.append("&response_type=code");
        queryParams.append("&scope=").append(java.net.URLEncoder.encode("openid profile email groups", StandardCharsets.UTF_8));
        queryParams.append("&state=").append(java.net.URLEncoder.encode(state, StandardCharsets.UTF_8));
        queryParams.append("&code_challenge=").append(java.net.URLEncoder.encode(codeChallenge, StandardCharsets.UTF_8));
        queryParams.append("&code_challenge_method=S256");
        queryParams.append("&response_mode=query");
        
        authUrl.append(queryParams);
        
        LOGGER.info("Built OIDC authorization URL with PKCE: " + authUrl.toString().replace(clientId, "***").replace(codeChallenge, "***"));
        return authUrl.toString();
    }
    
    /**
     * Generate a random state parameter for CSRF protection.
     * Includes the frontend redirect URI if provided.
     */
    private String generateState(String frontendRedirectUri) {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        
        // If frontend redirect URI is provided, append it to state
        if (frontendRedirectUri != null && !frontendRedirectUri.isEmpty()) {
            state = state + ":" + java.net.URLEncoder.encode(frontendRedirectUri, StandardCharsets.UTF_8);
        }
        
        return state;
    }
    
    /**
     * Generate a PKCE code verifier (random string).
     * Must be 43-128 characters, using unreserved characters.
     */
    private String generateCodeVerifier() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        // Base64URL encode without padding
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    
    /**
     * Generate a PKCE code challenge from the code verifier.
     * Uses SHA256 hash and Base64URL encoding (S256 method).
     */
    private String generateCodeChallenge(String codeVerifier) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
            // Base64URL encode without padding
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            LOGGER.severe("Error generating code challenge: " + e.getMessage());
            throw new RuntimeException("Failed to generate code challenge", e);
        }
    }
}
