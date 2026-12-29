package io.commercestacksolutions.commons.config.security;

public interface ApiContextResolver {

    String getCurrentPermissionPrefix();

    /**
     * Returns the configured admin API permission prefix (e.g. {@code "priceprovider.admin"})
     * for contexts without an active HTTP request or authenticated user (such as initial
     * application bootstrap). Defaults to {@link #getCurrentPermissionPrefix()}.
     */
    default String getAdminPermissionPrefix() {
        return getCurrentPermissionPrefix();
    }
}
