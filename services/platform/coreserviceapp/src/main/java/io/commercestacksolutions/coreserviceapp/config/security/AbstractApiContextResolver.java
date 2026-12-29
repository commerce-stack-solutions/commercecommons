package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.commons.config.security.ApiContextResolver;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collection;

/**
 * Extensible template-method base class for resolving the current API permission prefix
 * (Open-Closed Principle).
 *
 * <p>Resolves the permission prefix first from the incoming HTTP request URI and falls back
 * to the authenticated principal's authorities when executed outside an HTTP request
 * (e.g. background jobs or service-layer tests).</p>
 *
 * <p>Subclasses only need to supply {@link #getAdminPermissionPrefix()}, and optionally
 * override {@link #getPublicPermissionPrefix()}, {@link #resolvePrefixFromRequest(HttpServletRequest)},
 * or {@link #resolvePrefixFromAuthentication(Authentication)} for custom API contexts.</p>
 */
public abstract class AbstractApiContextResolver implements ApiContextResolver {

    public static final String DEFAULT_ADMIN_PATH_PREFIX = "/admin/api";
    public static final String DEFAULT_PUBLIC_PATH_PREFIX = "/public/api";

    /**
     * Permission prefix for admin API endpoints (e.g. {@code "priceprovider.admin"}).
     */
    @Override
    public abstract String getAdminPermissionPrefix();

    /**
     * Optional permission prefix for public API endpoints (e.g. {@code "priceprovider.public"}).
     * Returns {@code null} by default for admin-only services.
     */
    protected String getPublicPermissionPrefix() {
        return null;
    }

    /**
     * Request URI prefix identifying admin API calls. Defaults to {@code "/admin/api"}.
     */
    protected String getAdminPathPrefix() {
        return DEFAULT_ADMIN_PATH_PREFIX;
    }

    /**
     * Request URI prefix identifying public API calls. Defaults to {@code "/public/api"}.
     */
    protected String getPublicPathPrefix() {
        return DEFAULT_PUBLIC_PATH_PREFIX;
    }

    @Override
    public String getCurrentPermissionPrefix() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes servletAttributes) {
            String requestPrefix = resolvePrefixFromRequest(servletAttributes.getRequest());
            if (requestPrefix != null) {
                return requestPrefix;
            }
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String authPrefix = resolvePrefixFromAuthentication(authentication);
        if (authPrefix != null) {
            return authPrefix;
        }

        throw new IllegalStateException(
                "Unable to determine API context - request path and authentication do not match configured API patterns");
    }

    /**
     * Extension hook for mapping an HTTP request URI to a permission prefix.
     *
     * @return matching permission prefix, or {@code null} if the request URI does not match
     */
    protected String resolvePrefixFromRequest(HttpServletRequest request) {
        if (request == null || request.getRequestURI() == null) {
            return null;
        }
        String requestPath = request.getRequestURI();
        if (requestPath.startsWith(getAdminPathPrefix())) {
            return getAdminPermissionPrefix();
        }
        String publicPermissionPrefix = getPublicPermissionPrefix();
        if (publicPermissionPrefix != null && requestPath.startsWith(getPublicPathPrefix())) {
            return publicPermissionPrefix;
        }
        return null;
    }

    /**
     * Extension hook for deriving a permission prefix from the current {@link Authentication}
     * when no matching HTTP request context is present.
     *
     * @return matching permission prefix, or {@code null} if none matches
     */
    protected String resolvePrefixFromAuthentication(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        String adminPrefix = getAdminPermissionPrefix();
        String publicPrefix = getPublicPermissionPrefix();
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        boolean hasAdminAuthority = false;
        boolean hasPublicAuthority = false;

        for (GrantedAuthority authority : authorities) {
            String name = authority.getAuthority();
            if (name == null) {
                continue;
            }
            if (adminPrefix != null && name.startsWith(adminPrefix + ":")) {
                hasAdminAuthority = true;
            } else if (publicPrefix != null && name.startsWith(publicPrefix + ":")) {
                hasPublicAuthority = true;
            }
        }

        if (hasAdminAuthority) {
            return adminPrefix;
        }
        if (hasPublicAuthority) {
            return publicPrefix;
        }
        return null;
    }
}
