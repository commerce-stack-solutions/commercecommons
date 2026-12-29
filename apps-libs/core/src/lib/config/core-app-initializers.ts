import { APP_INITIALIZER, Provider } from '@angular/core';
import { AuthService } from '../service/auth.service';
import { MenuRegistryLoader } from '../service/menu-registry.loader';

function initializeAuth(authService: AuthService): () => Promise<void> {
  return () => authService.initialize();
}

function initializeMenuRegistry(
  menuRegistryLoader: MenuRegistryLoader,
): () => Promise<void> {
  return () => menuRegistryLoader.load();
}

/**
 * Provides the standard Commerce Stack Angular APP_INITIALIZER hooks:
 * OIDC bootstrap via {@link AuthService} and menu registry loading via
 * {@link MenuRegistryLoader}.
 */
export function provideCoreAppInitializers(): Provider[] {
  return [
    {
      provide: APP_INITIALIZER,
      useFactory: initializeAuth,
      deps: [AuthService],
      multi: true,
    },
    {
      provide: APP_INITIALIZER,
      useFactory: initializeMenuRegistry,
      deps: [MenuRegistryLoader],
      multi: true,
    },
  ];
}
