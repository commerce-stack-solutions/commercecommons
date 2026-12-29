package io.commercestacksolutions.coreserviceapp.config.security;

import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.AppRoleEntity;
import io.commercestacksolutions.coreserviceapp.dataaccess.approle.entity.CommonAppPermission;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.cors.CorsConfiguration;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbstractSecurityConfigTest {

    @Mock
    private BaseJwtClaimsExtractor jwtClaimsExtractor;

    @Mock
    private Jwt jwt;

    @Test
    void convertsRolesAndPermissionsIncludingSlashNormalization() {
        CommonAppPermission perm = new CommonAppPermission();
        perm.setName("app.admin/Product/read");
        AppRoleEntity role = new AppRoleEntity();
        role.setName("app.admin:Reader");
        role.setPermissionRefs(Set.of(perm));
        when(jwtClaimsExtractor.extractRoles(jwt)).thenReturn(Set.of(role));

        AbstractSecurityConfig config = new AbstractSecurityConfig(jwtClaimsExtractor) {
            @Override
            protected String[] getAllowedOrigins() {
                return new String[]{"http://localhost:4200"};
            }
        };

        Collection<GrantedAuthority> authorities = config.convertJwtToAuthorities(jwt);
        Set<String> names = authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        assertTrue(names.contains("app.admin:Reader"));
        assertTrue(names.contains("app.admin/Product/read"));
        assertTrue(names.contains("app.admin:Product:read"));
    }

    @Test
    void createsCorsConfigurationFromSubclassAllowedOrigins() {
        AbstractSecurityConfig config = new AbstractSecurityConfig(jwtClaimsExtractor) {
            @Override
            protected String[] getAllowedOrigins() {
                return new String[]{"http://localhost:4200", "http://app.commerce.local"};
            }
        };

        CorsConfiguration cors = config.createCorsConfiguration(new MockHttpServletRequest());
        assertEquals(List.of("http://localhost:4200", "http://app.commerce.local"),
                cors.getAllowedOriginPatterns());
        assertTrue(Boolean.TRUE.equals(cors.getAllowCredentials()));
        assertEquals(List.of("Authorization"), cors.getExposedHeaders());
    }
}
