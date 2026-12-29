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
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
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

        verify(permissionService, never()).createPermission(anyString(), anyString());
        verify(roleService, never()).createRole(anyString(), anyString(), anySet());
    }

    @Test
    void springContextStartsCleanlyWithoutApiContextResolverBean() {
        AuthorizationContext authCtx = mock(AuthorizationContext.class);
        CommonAppPermissionService permSvc = mock(CommonAppPermissionService.class);
        AppRoleService roleSvc = mock(AppRoleService.class);
        when(permSvc.getAllAppPermissions()).thenReturn(List.of());
        when(roleSvc.getAllAppRoles()).thenReturn(List.of());

        new ApplicationContextRunner()
                .withPropertyValues(
                        "service-config.initialize.data-folder=/tmp/",
                        "service-config.initialize.essential-data-on=false",
                        "service-config.initialize.sample-data-on=false"
                )
                .withBean(AuthorizationContext.class, () -> authCtx)
                .withBean(CommonAppPermissionService.class, () -> permSvc)
                .withBean(AppRoleService.class, () -> roleSvc)
                .withBean(SetupDataImportManager.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(SetupDataImportManager.class);
                    verify(permSvc, never()).createPermission(anyString(), anyString());
                    verify(roleSvc, never()).createRole(anyString(), anyString(), anySet());
                });
    }

    @Test
    void springContextInjectsApiContextResolverAndBootstrapsWithItsAdminPrefix() {
        AuthorizationContext authCtx = mock(AuthorizationContext.class);
        CommonAppPermissionService permSvc = mock(CommonAppPermissionService.class);
        AppRoleService roleSvc = mock(AppRoleService.class);
        when(permSvc.getAllAppPermissions()).thenReturn(List.of());
        when(roleSvc.getAllAppRoles()).thenReturn(List.of());
        CommonAppPermission initPerm = mock(CommonAppPermission.class);
        CommonAppPermission rolePerm = mock(CommonAppPermission.class);
        CommonAppRole adminRole = mock(CommonAppRole.class);
        when(permSvc.createPermission("springapp.admin:ServiceInitialization:write", "Initialize service data"))
                .thenReturn(initPerm);
        when(permSvc.createPermission("springapp.admin:AppRole:read", "Read app roles"))
                .thenReturn(rolePerm);
        when(roleSvc.createRole(eq("springapp.admin:Admin"), eq("Full admin access"), anySet()))
                .thenReturn(adminRole);

        ApiContextResolver resolver = new ApiContextResolver() {
            @Override
            public String getCurrentPermissionPrefix() {
                return "springapp.admin";
            }

            @Override
            public String getAdminPermissionPrefix() {
                return "springapp.admin";
            }
        };

        new ApplicationContextRunner()
                .withPropertyValues(
                        "service-config.initialize.data-folder=/tmp/",
                        "service-config.initialize.essential-data-on=false",
                        "service-config.initialize.sample-data-on=false"
                )
                .withBean(AuthorizationContext.class, () -> authCtx)
                .withBean(CommonAppPermissionService.class, () -> permSvc)
                .withBean(AppRoleService.class, () -> roleSvc)
                .withBean(ApiContextResolver.class, () -> resolver)
                .withBean(SetupDataImportManager.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    verify(permSvc).createPermission("springapp.admin:ServiceInitialization:write", "Initialize service data");
                    verify(permSvc).createPermission("springapp.admin:AppRole:read", "Read app roles");
                    verify(roleSvc).createRole("springapp.admin:Admin", "Full admin access", Set.of(initPerm, rolePerm));
                });
    }
}
