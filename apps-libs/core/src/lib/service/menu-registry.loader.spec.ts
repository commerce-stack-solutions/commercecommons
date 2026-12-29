import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MenuRegistryLoader } from './menu-registry.loader';
import { RegistryService } from './registry.service';

describe('MenuRegistryLoader', () => {
  let loader: MenuRegistryLoader;
  let httpMock: HttpTestingController;
  let registry: RegistryService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), MenuRegistryLoader, RegistryService],
    });
    loader = TestBed.inject(MenuRegistryLoader);
    httpMock = TestBed.inject(HttpTestingController);
    registry = TestBed.inject(RegistryService);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('loads menu-registry.json and registers entities and menu items in RegistryService', async () => {
    const loadPromise = loader.load();

    const req = httpMock.expectOne('/assets/config/menu-registry.json');
    req.flush({
      entities: [{ type: 'AuditLog', routePrefix: 'audit-logs', menuSection: 'Monitoring' }],
      menuItems: [
        {
          key: 'service-initialization',
          path: 'service-initialization',
          section: 'System',
          label: 'Service Initialization',
        },
      ],
    });

    await loadPromise;

    expect(registry.getRoutePrefix('AuditLog')).toBe('audit-logs');
    expect(registry.getEntityTypeFromPrefix('audit-logs')).toBe('AuditLog');
    expect(registry.getMenuSection('AuditLog')).toBe('Monitoring');
    expect(registry.getSidebarMenuItems().map((item) => item.key)).toContain('service-initialization');
    expect(loader.sidebarMenuSections().map((section) => section.name)).toContain('Monitoring');
  });
});
