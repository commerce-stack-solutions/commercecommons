package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.commons.config.security.ApiContextResolver;
import io.commercestacksolutions.commons.config.security.AuthorizationContext;
import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.CommonAppPermission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BasePermissionSecurityServiceTest {

    @Mock
    private AuthorizationContext authorizationContext;

    @Mock
    private ApiContextResolver apiContextResolver;

    private BasePermissionSecurityService service;

    @BeforeEach
    void setUp() {
        service = new BasePermissionSecurityService(authorizationContext, apiContextResolver);
    }

    private CommonAppPermission perm(String name) {
        CommonAppPermission p = new CommonAppPermission();
        p.setName(name);
        return p;
    }

    @Test
    void matchesGlobalAndSelectorBasedPermissionsInCurrentApiContext() {
        when(apiContextResolver.getCurrentPermissionPrefix()).thenReturn("app.admin");
        doReturn(Set.of(
                perm("app.admin:Product:read"),
                perm("app.admin:PriceRow[currencyRef=='EUR']:write")
        )).when(authorizationContext).getCurrentPermissions();

        assertTrue(service.hasPermissionForAction("Product", "read"));
        assertTrue(service.hasPermissionForAction("PriceRow", "write"));
        assertFalse(service.hasPermissionForAction("Product", "delete"));
        assertFalse(service.hasPermissionForAction("PriceRow", "read"));
    }

    @Test
    void rejectsPermissionsFromDifferentApiContext() {
        when(apiContextResolver.getCurrentPermissionPrefix()).thenReturn("app.admin");
        doReturn(Set.of(perm("app.public:PriceRow:read")))
                .when(authorizationContext).getCurrentPermissions();

        assertFalse(service.hasPermissionForAction("PriceRow", "read"));
    }

    @Test
    void checksExactPermissionStrings() {
        doReturn(Set.of(perm("app.admin:ServiceInitialization:write")))
                .when(authorizationContext).getCurrentPermissions();

        assertTrue(service.hasExactPermission("app.admin:ServiceInitialization:write"));
        assertFalse(service.hasExactPermission("app.admin:ServiceInitialization:delete"));
        assertFalse(service.hasExactPermission(null));
    }

    @Test
    void checksExactPermissionInCurrentContextWithoutAllowingSelectors() {
        when(apiContextResolver.getCurrentPermissionPrefix()).thenReturn("pdm.admin");
        doReturn(Set.of(
                perm("pdm.admin:ServiceInitialization:write"),
                perm("pdm.admin:CustomAction[scope=='x']:write"),
                perm("other.admin:ServiceInitialization:write")
        )).when(authorizationContext).getCurrentPermissions();

        assertTrue(service.hasExactPermissionInCurrentContext("ServiceInitialization:write"));
        assertFalse(service.hasExactPermissionInCurrentContext("CustomAction:write"));
        assertFalse(service.hasExactPermissionInCurrentContext("ServiceInitialization:read"));
        assertFalse(service.hasExactPermissionInCurrentContext(""));
        assertFalse(service.hasExactPermissionInCurrentContext(null));
    }
}
