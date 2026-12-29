package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.AppRoleEntity;
import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.CommonAppPermission;
import io.commercestacksolutions.coreserviceapp.service.approle.AppRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaseJwtClaimsExtractorTest {

    @Mock
    private AppRoleService appRoleService;

    @Mock
    private Jwt jwt;

    private CoreOidcProperties oidcProperties;
    private BaseJwtClaimsExtractor extractor;

    @BeforeEach
    void setUp() {
        oidcProperties = new CoreOidcProperties("my-app");
        extractor = new BaseJwtClaimsExtractor(oidcProperties, appRoleService);
    }

    @Test
    void extractsClientSpecificRolesBeforeRealmRoles() {
        CommonAppPermission perm = new CommonAppPermission();
        perm.setName("app.admin:Product:read");
        AppRoleEntity role = new AppRoleEntity();
        role.setName("app.admin:Reader");
        role.setPermissionRefs(Set.of(perm));

        when(jwt.getClaim("resource_access"))
                .thenReturn(Map.of("my-app", Map.of("roles", List.of("app.admin:Reader"))));
        when(appRoleService.getAppRoleWithPermissionsByName("app.admin:Reader")).thenReturn(role);

        Set<AppRoleEntity> roles = extractor.extractRoles(jwt);
        assertEquals(1, roles.size());
        assertEquals(1, extractor.extractPermissions(jwt).size());
    }

    @Test
    void fallsBackToRealmRolesWhenClientRolesAbsent() {
        AppRoleEntity role = new AppRoleEntity();
        role.setName("app.admin:Admin");

        when(jwt.getClaim("resource_access")).thenReturn(null);
        when(jwt.getClaim("realm_access")).thenReturn(Map.of("roles", List.of("app.admin:Admin")));
        when(appRoleService.getAppRoleWithPermissionsByName("app.admin:Admin")).thenReturn(role);

        Set<AppRoleEntity> roles = extractor.extractRoles(jwt);
        assertEquals(1, roles.size());
        assertTrue(roles.contains(role));
    }

    @Test
    void supportsCustomConfiguredRolePath() {
        oidcProperties.setResourceAccessRolesPath("custom_claims.{clientId}.app_roles");
        AppRoleEntity role = new AppRoleEntity();
        role.setName("app.admin:Custom");

        when(jwt.getClaim("custom_claims"))
                .thenReturn(Map.of("my-app", Map.of("app_roles", List.of("app.admin:Custom"))));
        when(appRoleService.getAppRoleWithPermissionsByName("app.admin:Custom")).thenReturn(role);

        assertEquals(1, extractor.extractRoles(jwt).size());
    }

    @Test
    void extractsDeepestOrganizationPath() {
        when(jwt.getClaim("groups")).thenReturn(List.of(
                "/organizations/ORG-PARENT",
                "/organizations/ORG-PARENT/ORG-CHILD",
                "/other/GROUP"
        ));

        assertEquals("ORG-PARENT/ORG-CHILD", extractor.extractEffectiveOrganization(jwt));
    }

    @Test
    void returnsNullOrEmptyForNullJwt() {
        assertNull(extractor.extractEffectiveOrganization(null));
        assertTrue(extractor.extractRoles(null).isEmpty());
        assertTrue(extractor.extractPermissions(null).isEmpty());
    }
}
