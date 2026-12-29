package io.commercestacksolutions.coreserviceapp.config.security;

/**
 * Extensible base class for OIDC/JWT claim-mapping properties (Open-Closed Principle).
 *
 * <p>Applications bind this configuration under their own namespace prefix by subclassing
 * {@code CoreOidcProperties} with {@code @Component} and
 * {@code @ConfigurationProperties(prefix = "<app>.oidc")}:</p>
 *
 * <pre>
 * &#64;Component
 * &#64;ConfigurationProperties(prefix = "myservice.oidc")
 * public class OidcProperties extends CoreOidcProperties {
 *     public OidcProperties() {
 *         super("myservice-client");
 *     }
 * }
 * </pre>
 */
public class CoreOidcProperties {

    /**
     * Path to the client-specific roles array in the JWT.
     * Use {@code {clientId}} as a placeholder for the configured OAuth2 client ID.
     */
    private String resourceAccessRolesPath = "resource_access.{clientId}.roles";

    /**
     * Path to the realm-level roles array in the JWT (fallback when client roles are absent).
     */
    private String realmRolesPath = "realm_access.roles";

    /**
     * Claim name holding the user's group paths (e.g. Keycloak {@code groups}).
     * Used to derive the effective organization filter.
     */
    private String groupsClaim = "groups";

    /**
     * Group path prefix used to identify organization assignments.
     */
    private String organizationPathPrefix = "/organizations/";

    /**
     * OAuth2 client ID registered in the IDP for this service.
     */
    private String clientId = "";

    public CoreOidcProperties() {
    }

    protected CoreOidcProperties(String defaultClientId) {
        this.clientId = defaultClientId;
    }

    public String getResourceAccessRolesPath() {
        return resourceAccessRolesPath;
    }

    public void setResourceAccessRolesPath(String resourceAccessRolesPath) {
        this.resourceAccessRolesPath = resourceAccessRolesPath;
    }

    public String getRealmRolesPath() {
        return realmRolesPath;
    }

    public void setRealmRolesPath(String realmRolesPath) {
        this.realmRolesPath = realmRolesPath;
    }

    public String getGroupsClaim() {
        return groupsClaim;
    }

    public void setGroupsClaim(String groupsClaim) {
        this.groupsClaim = groupsClaim;
    }

    public String getOrganizationPathPrefix() {
        return organizationPathPrefix;
    }

    public void setOrganizationPathPrefix(String organizationPathPrefix) {
        this.organizationPathPrefix = organizationPathPrefix;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }
}
