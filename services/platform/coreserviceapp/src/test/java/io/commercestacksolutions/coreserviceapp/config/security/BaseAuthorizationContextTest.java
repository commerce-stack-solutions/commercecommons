package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.AppRoleEntity;
import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.CommonAppPermission;
import io.commercestacksolutions.coreserviceapp.service.approle.AppRoleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaseAuthorizationContextTest {

    @Mock
    private BaseJwtClaimsExtractor jwtClaimsExtractor;

    @Mock
    private AppRoleService appRoleService;

    @Mock
    private Jwt jwt;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        BaseAuthorizationContext.disableBootstrapMode();
    }

    @Test
    void returnsJwtPermissionsWhenAuthenticated() {
        CommonAppPermission perm = new CommonAppPermission();
        perm.setName("app.admin:Product:read");
        when(jwtClaimsExtractor.extractPermissions(jwt)).thenReturn(Set.of(perm));
        when(jwtClaimsExtractor.extractEffectiveOrganization(jwt)).thenReturn("ORG-1");

        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, java.util.List.of()));
        BaseAuthorizationContext context = new BaseAuthorizationContext(jwtClaimsExtractor, appRoleService);

        assertTrue(context.isAuthenticated());
        assertEquals(Set.of(perm), context.getCurrentPermissions());
        assertEquals("ORG-1", context.getCurrentOrganization());
    }

    @Test
    void defaultAnonymousPermissionsAreEmpty() {
        BaseAuthorizationContext context = new BaseAuthorizationContext(jwtClaimsExtractor, appRoleService);

        assertFalse(context.isAuthenticated());
        assertTrue(context.getCurrentPermissions().isEmpty());
    }

    @Test
    void subclassCanEnableAnonymousUserRoleViaExtensionHook() {
        CommonAppPermission anonPerm = new CommonAppPermission();
        anonPerm.setName("app.public:PriceRow:read");
        AppRoleEntity anonRole = new AppRoleEntity();
        anonRole.setName("app.public:AnonymousUser");
        anonRole.setPermissionRefs(Set.of(anonPerm));

        when(appRoleService.getAppRoleWithPermissionsByName("app.public:AnonymousUser"))
                .thenReturn(anonRole);

        BaseAuthorizationContext context = new BaseAuthorizationContext(jwtClaimsExtractor, appRoleService) {
            @Override
            protected String getAnonymousUserRoleName() {
                return "app.public:AnonymousUser";
            }
        };

        assertEquals(Set.of(anonPerm), context.getCurrentPermissions());
    }

    @Test
    void bootstrapModeLifecycleWorksThroughStaticAndInstanceApi() {
        BaseAuthorizationContext context = new BaseAuthorizationContext(jwtClaimsExtractor);
        assertFalse(context.isBootstrapModeEnabled());

        context.activateBootstrapMode();
        assertTrue(BaseAuthorizationContext.isBootstrapMode());
        assertTrue(context.isBootstrapModeEnabled());

        context.deactivateBootstrapMode();
        assertFalse(BaseAuthorizationContext.isBootstrapMode());
        assertFalse(context.isBootstrapModeEnabled());
    }
}
