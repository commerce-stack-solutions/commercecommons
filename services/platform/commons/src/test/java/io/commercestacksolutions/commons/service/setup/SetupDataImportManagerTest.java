package io.commercestacksolutions.commons.service.setup;

import io.commercestacksolutions.commons.config.security.ApiContextResolver;
import io.commercestacksolutions.commons.config.security.AuthorizationContext;
import io.commercestacksolutions.commons.dataaccess.approle.entity.CommonAppPermission;
import io.commercestacksolutions.commons.dataaccess.approle.entity.CommonAppRole;
import io.commercestacksolutions.commons.service.approle.AppRoleService;
import io.commercestacksolutions.commons.service.approle.CommonAppPermissionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SetupDataImportManagerTest {

    @Mock
    private AuthorizationContext authorizationContext;
    @Mock
    private CommonAppPermissionService permissionService;
    @Mock
    private AppRoleService roleService;

    @Test
    void bootstrapsPermissionsAndAdminRoleUsingConfiguredAdminPrefix() {
        ApiContextResolver resolver = new ApiContextResolver() {
            @Override
            public String getCurrentPermissionPrefix() {
                throw new IllegalStateException("no HTTP request");
            }

            @Override
            public String getAdminPermissionPrefix() {
                return "customapp.admin";
            }
        };

        when(permissionService.getAllAppPermissions()).thenReturn(List.of());
        when(roleService.getAllAppRoles()).thenReturn(List.of());
        CommonAppPermission initPerm = mock(CommonAppPermission.class);
        CommonAppPermission rolePerm = mock(CommonAppPermission.class);
        CommonAppRole adminRole = mock(CommonAppRole.class);
        when(permissionService.createPermission("customapp.admin:ServiceInitialization:write", "Initialize service data"))
                .thenReturn(initPerm);
        when(permissionService.createPermission("customapp.admin:AppRole:read", "Read app roles"))
                .thenReturn(rolePerm);
        when(roleService.createRole(eq("customapp.admin:Admin"), eq("Full admin access"), anySet()))
                .thenReturn(adminRole);

        SetupDataImportManager manager = new SetupDataImportManager(
                List.of(), authorizationContext, permissionService, roleService, resolver);

        manager.loadData();

        verify(authorizationContext).activateBootstrapMode();
        verify(permissionService).createPermission("customapp.admin:ServiceInitialization:write", "Initialize service data");
        verify(permissionService).createPermission("customapp.admin:AppRole:read", "Read app roles");
        verify(roleService).createRole("customapp.admin:Admin", "Full admin access", Set.of(initPerm, rolePerm));
        verify(authorizationContext).deactivateBootstrapMode();
    }

    @Test
    void skipsBootstrapWhenNoApiContextResolverConfigured() {
        when(permissionService.getAllAppPermissions()).thenReturn(List.of());
        when(roleService.getAllAppRoles()).thenReturn(List.of());

        SetupDataImportManager manager = new SetupDataImportManager(
                List.of(), authorizationContext, permissionService, roleService);

        manager.loadData();

        verify(permissionService, never()).createPermission(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        verify(roleService, never()).createRole(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(), anySet());
    }
}
