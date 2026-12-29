import { ApplicationInitStatus } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { AuthService } from '../service/auth.service';
import { MenuRegistryLoader } from '../service/menu-registry.loader';
import { provideCoreAppInitializers } from './core-app-initializers';

describe('provideCoreAppInitializers', () => {
  it('registers APP_INITIALIZER hooks that invoke AuthService and MenuRegistryLoader on bootstrap', async () => {
    const initialize = vi.fn().mockResolvedValue(undefined);
    const load = vi.fn().mockResolvedValue(undefined);

    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: { initialize } },
        { provide: MenuRegistryLoader, useValue: { load } },
        ...provideCoreAppInitializers(),
      ],
    });

    await TestBed.inject(ApplicationInitStatus).donePromise;

    expect(initialize).toHaveBeenCalledTimes(1);
    expect(load).toHaveBeenCalledTimes(1);
  });
});
