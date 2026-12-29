package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.AppRoleEntity;
import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.CommonAppPermission;
import io.commercestacksolutions.coreserviceapp.service.approle.AppRoleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Extensible base class for extracting application roles, permissions, and organization
 * scope from a JWT token (Open-Closed Principle).
 *
 * <p>Acts as the IDP-agnostic claim mapping layer using {@link CoreOidcProperties}.
 * Applications receive a default bean via {@link CoreSecurityAutoConfiguration} and may
 * subclass {@code BaseJwtClaimsExtractor} to customize claim extraction or role resolution
 * without modifying platform code.</p>
 */
public class BaseJwtClaimsExtractor {

    private static final Logger logger = LoggerFactory.getLogger(BaseJwtClaimsExtractor.class);

    private static final String DEFAULT_RESOURCE_ACCESS_ROLES_PATH = "resource_access.{clientId}.roles";
    private static final String DEFAULT_REALM_ROLES_PATH = "realm_access.roles";

    private final CoreOidcProperties oidcProperties;
    private final AppRoleService appRoleService;

    public BaseJwtClaimsExtractor(CoreOidcProperties oidcProperties, @Lazy AppRoleService appRoleService) {
        this.oidcProperties = oidcProperties;
        this.appRoleService = appRoleService;
    }

    protected CoreOidcProperties getOidcProperties() {
        return oidcProperties;
    }

    protected AppRoleService getAppRoleService() {
        return appRoleService;
    }

    /**
     * Extracts all {@link AppRoleEntity} instances named in the JWT by resolving them in the DB.
     */
    public Set<AppRoleEntity> extractRoles(Jwt jwt) {
        if (jwt == null) {
            return Collections.emptySet();
        }
        Set<AppRoleEntity> roles = new HashSet<>();
        for (String roleName : extractRoleNames(jwt)) {
            AppRoleEntity role = resolveRoleByName(roleName);
            if (role != null) {
                roles.add(role);
            }
        }
        return roles;
    }

    /**
     * Extracts all {@link CommonAppPermission}s granted by the token's resolved roles.
     */
    public Set<CommonAppPermission> extractPermissions(Jwt jwt) {
        return extractRoles(jwt).stream()
                .flatMap(role -> role.getPermissionRefs().stream())
                .collect(Collectors.toSet());
    }

    /**
     * Derives the effective organization path from the deepest matching entry in the
     * configured groups claim, or returns {@code null} if none matches.
     */
    public String extractEffectiveOrganization(Jwt jwt) {
        return extractEffectiveOrganizationPath(jwt);
    }

    /**
     * Returns the full organization path (without the configured prefix) for filtering.
     */
    public String extractEffectiveOrganizationPath(Jwt jwt) {
        if (jwt == null) {
            return null;
        }
        String prefix = oidcProperties.getOrganizationPathPrefix();
        if (prefix == null) {
            return null;
        }
        return extractGroups(jwt).stream()
                .filter(group -> group != null && group.startsWith(prefix))
                .max(Comparator.comparingInt(group -> countOccurrences(group, '/')))
                .map(path -> path.substring(prefix.length()))
                .orElse(null);
    }

    /**
     * Extension hook to resolve a single role name to an {@link AppRoleEntity}.
     */
    protected AppRoleEntity resolveRoleByName(String roleName) {
        if (roleName == null || appRoleService == null) {
            return null;
        }
        try {
            return appRoleService.getAppRoleWithPermissionsByName(roleName);
        } catch (Exception e) {
            logger.trace("Failed to load role '{}' from DB: {}", roleName, e.getMessage());
            return null;
        }
    }

    /**
     * Extension hook to extract raw role names from a JWT.
     *
     * <p>Default order:
     * <ol>
     *   <li>{@link CoreOidcProperties#getResourceAccessRolesPath()} (client-specific roles)</li>
     *   <li>{@link CoreOidcProperties#getRealmRolesPath()} (realm-level fallback)</li>
     * </ol></p>
     */
    protected List<String> extractRoleNames(Jwt jwt) {
        String resourcePath = oidcProperties.getResourceAccessRolesPath();
        if (resourcePath == null || resourcePath.isBlank()) {
            resourcePath = DEFAULT_RESOURCE_ACCESS_ROLES_PATH;
        }
        String clientId = oidcProperties.getClientId();
        if (clientId != null && !clientId.isBlank()) {
            List<String> clientRoles = extractStringListByPath(jwt, resourcePath.replace("{clientId}", clientId));
            if (clientRoles != null) {
                return clientRoles;
            }
        }

        String realmPath = oidcProperties.getRealmRolesPath();
        if (realmPath == null || realmPath.isBlank()) {
            realmPath = DEFAULT_REALM_ROLES_PATH;
        }
        List<String> realmRoles = extractStringListByPath(jwt, realmPath);
        return realmRoles != null ? realmRoles : Collections.emptyList();
    }

    /**
     * Extension hook to extract group paths from the configured groups claim.
     */
    @SuppressWarnings("unchecked")
    protected List<String> extractGroups(Jwt jwt) {
        try {
            Object groups = jwt.getClaim(oidcProperties.getGroupsClaim());
            if (groups instanceof List<?>) {
                return (List<String>) groups;
            }
        } catch (Exception e) {
            logger.trace("Failed to extract groups from claim '{}': {}",
                    oidcProperties.getGroupsClaim(), e.getMessage());
        }
        return Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    protected List<String> extractStringListByPath(Jwt jwt, String dotPath) {
        if (jwt == null || dotPath == null || dotPath.isBlank()) {
            return null;
        }
        try {
            String[] segments = dotPath.split("\\.");
            Object current = jwt.getClaim(segments[0]);
            for (int i = 1; i < segments.length; i++) {
                if (!(current instanceof Map<?, ?> map)) {
                    return null;
                }
                current = map.get(segments[i]);
            }
            if (current instanceof List<?>) {
                return (List<String>) current;
            }
        } catch (Exception e) {
            logger.trace("Failed to extract string list from JWT claim path '{}': {}", dotPath, e.getMessage());
        }
        return null;
    }

    private int countOccurrences(String str, char ch) {
        int count = 0;
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == ch) {
                count++;
            }
        }
        return count;
    }
}
