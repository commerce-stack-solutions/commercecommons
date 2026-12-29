package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.commons.config.security.AuthorizationContext;
import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.AppRoleEntity;
import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.CommonAppPermission;
import io.commercestacksolutions.coreserviceapp.service.approle.AppRoleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Extensible base class providing access to the current security context for authorization
 * decisions (Open-Closed Principle).
 *
 * <p>Extracts permissions and organization scope from the active JWT via
 * {@link BaseJwtClaimsExtractor}. By default, unauthenticated requests receive no
 * permissions. Applications with public anonymous endpoints can subclass
 * {@code BaseAuthorizationContext} and override {@link #getAnonymousUserRoleName()}
 * (or {@link #getAnonymousUserPermissions()}).</p>
 */
public class BaseAuthorizationContext implements AuthorizationContext {

    private static final Logger logger = LoggerFactory.getLogger(BaseAuthorizationContext.class);

    /**
     * ThreadLocal flag to bypass authorization during initial bootstrap/data import.
     */
    private static final ThreadLocal<Boolean> BOOTSTRAP_MODE = ThreadLocal.withInitial(() -> false);

    private final BaseJwtClaimsExtractor jwtClaimsExtractor;
    private final AppRoleService appRoleService;

    public BaseAuthorizationContext(BaseJwtClaimsExtractor jwtClaimsExtractor) {
        this(jwtClaimsExtractor, null);
    }

    public BaseAuthorizationContext(
            BaseJwtClaimsExtractor jwtClaimsExtractor,
            @Lazy AppRoleService appRoleService) {
        this.jwtClaimsExtractor = jwtClaimsExtractor;
        this.appRoleService = appRoleService;
    }

    protected BaseJwtClaimsExtractor getJwtClaimsExtractor() {
        return jwtClaimsExtractor;
    }

    protected AppRoleService getAppRoleService() {
        return appRoleService;
    }

    /**
     * Enable bootstrap mode for the current thread (bypasses entity authorization during setup).
     */
    public static void enableBootstrapMode() {
        logger.info("Bootstrap mode ENABLED - authorization checks will be bypassed");
        BOOTSTRAP_MODE.set(true);
    }

    /**
     * Disable bootstrap mode for the current thread.
     */
    public static void disableBootstrapMode() {
        logger.info("Bootstrap mode DISABLED - authorization checks restored");
        BOOTSTRAP_MODE.remove();
    }

    /**
     * Returns whether bootstrap mode is currently active on this thread.
     */
    public static boolean isBootstrapMode() {
        return Boolean.TRUE.equals(BOOTSTRAP_MODE.get());
    }

    /**
     * Extension hook returning the DB role name granted to unauthenticated/anonymous callers
     * (e.g. {@code "priceprovider.public:AnonymousUser"}). Returns {@code null} by default.
     */
    protected String getAnonymousUserRoleName() {
        return null;
    }

    @Override
    public Set<CommonAppPermission> getCurrentPermissions() {
        Jwt jwt = getCurrentJwt();
        if (jwt != null && jwtClaimsExtractor != null) {
            return jwtClaimsExtractor.extractPermissions(jwt);
        }
        return getAnonymousUserPermissions();
    }

    /**
     * Extension hook for resolving permissions granted to unauthenticated requests.
     */
    protected Set<CommonAppPermission> getAnonymousUserPermissions() {
        String anonymousRoleName = getAnonymousUserRoleName();
        if (anonymousRoleName == null || anonymousRoleName.isBlank() || appRoleService == null) {
            return Collections.emptySet();
        }
        try {
            AppRoleEntity anonymousRole = appRoleService.getAppRoleWithPermissionsByName(anonymousRoleName);
            if (anonymousRole != null && anonymousRole.getPermissionRefs() != null) {
                logger.debug("Assigning '{}' role permissions to unauthenticated request", anonymousRoleName);
                return new HashSet<>(anonymousRole.getPermissionRefs());
            }
        } catch (Exception e) {
            logger.debug("Anonymous role '{}' not found or could not be loaded: {}",
                    anonymousRoleName, e.getMessage());
        }
        return Collections.emptySet();
    }

    /**
     * Returns the current user's effective organization path for filtering, or {@code null}.
     */
    public String getCurrentOrganization() {
        Jwt jwt = getCurrentJwt();
        if (jwt == null || jwtClaimsExtractor == null) {
            return null;
        }
        return jwtClaimsExtractor.extractEffectiveOrganization(jwt);
    }

    /**
     * Returns {@code true} if the current request carries an authenticated principal.
     */
    public boolean isAuthenticated() {
        Authentication auth = getAuthentication();
        return auth != null && auth.isAuthenticated();
    }

    @Override
    public boolean isBootstrapModeEnabled() {
        return isBootstrapMode();
    }

    @Override
    public void activateBootstrapMode() {
        enableBootstrapMode();
    }

    @Override
    public void deactivateBootstrapMode() {
        disableBootstrapMode();
    }

    /**
     * Returns the current JWT token, or {@code null} when not JWT-authenticated.
     */
    public Jwt getCurrentJwt() {
        Authentication auth = getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        return auth.getPrincipal() instanceof Jwt jwt ? jwt : null;
    }

    protected Authentication getAuthentication() {
        try {
            return SecurityContextHolder.getContext().getAuthentication();
        } catch (Exception e) {
            return null;
        }
    }
}
