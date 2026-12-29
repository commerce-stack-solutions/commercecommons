package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.commons.config.security.ApiContextResolver;
import io.commercestacksolutions.commons.config.security.AuthorizationContext;
import io.commercestacksolutions.commons.dataaccess.approle.entity.CommonAppPermission;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Extensible Spring Security expression bean for {@code @PreAuthorize} permission checks
 * including selector-based permissions (Open-Closed Principle).
 *
 * <p>Registered automatically as bean {@code "permissionSecurityService"} by
 * {@link CoreSecurityAutoConfiguration}. Applications can subclass this class and register
 * their own {@code @Service("permissionSecurityService")} bean to add custom SpEL checks.</p>
 */
public class BasePermissionSecurityService {

    private static final Logger logger = LoggerFactory.getLogger(BasePermissionSecurityService.class);

    private final AuthorizationContext authorizationContext;
    private final ApiContextResolver apiContextResolver;

    public BasePermissionSecurityService(
            AuthorizationContext authorizationContext,
            ApiContextResolver apiContextResolver) {
        this.authorizationContext = authorizationContext;
        this.apiContextResolver = apiContextResolver;
    }

    protected AuthorizationContext getAuthorizationContext() {
        return authorizationContext;
    }

    protected ApiContextResolver getApiContextResolver() {
        return apiContextResolver;
    }

    /**
     * Checks whether the current user holds any permission (global or selector-scoped)
     * for the given entity type and action in the current API context.
     */
    public boolean hasPermissionForAction(String entityType, String action) {
        Set<? extends CommonAppPermission> permissions = authorizationContext.getCurrentPermissions();
        String permissionPrefix = apiContextResolver.getCurrentPermissionPrefix();
        String prefix = permissionPrefix + ":" + entityType;
        String suffix = ":" + action;

        for (CommonAppPermission permission : permissions) {
            String permissionName = permission.getName();
            if (matchesPermission(permissionName, prefix, suffix)) {
                logger.debug("User has permission '{}' matching pattern '{}:*:{}' for API context '{}'",
                        permissionName, entityType, action, permissionPrefix);
                return true;
            }
        }

        logger.debug("User does not have any permission matching pattern '{}:*:{}' for API context '{}'",
                entityType, action, permissionPrefix);
        return false;
    }

    /**
     * Checks whether the current user holds the exact permission string
     * (used for non-entity permissions such as ServiceInitialization).
     */
    public boolean hasExactPermission(String permission) {
        if (permission == null) {
            return false;
        }
        for (CommonAppPermission perm : authorizationContext.getCurrentPermissions()) {
            if (permission.equals(perm.getName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether the current user holds the exact non-entity permission
     * {@code <currentPermissionPrefix>:<permissionSuffix>} (for example
     * {@code "ServiceInitialization:write"}), without allowing selector wildcards.
     */
    public boolean hasExactPermissionInCurrentContext(String permissionSuffix) {
        if (permissionSuffix == null || permissionSuffix.isBlank()) {
            return false;
        }
        String permissionPrefix = apiContextResolver.getCurrentPermissionPrefix();
        return hasExactPermission(permissionPrefix + ":" + permissionSuffix);
    }

    /**
     * Extension hook matching a single permission string against {@code <prefix>[:<selector>]<suffix>}.
     */
    protected boolean matchesPermission(String permissionName, String prefix, String suffix) {
        if (permissionName == null
                || !permissionName.startsWith(prefix)
                || !permissionName.endsWith(suffix)
                || permissionName.length() < prefix.length() + suffix.length()) {
            return false;
        }
        String middle = permissionName.substring(prefix.length(), permissionName.length() - suffix.length());
        return middle.isEmpty() || middle.startsWith("[");
    }
}
