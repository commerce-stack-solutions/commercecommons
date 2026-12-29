import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideCoreAppConfig } from '../config/core-app-config';
import { AuthService } from '../service/auth.service';
import { coreAuthInterceptor, createCoreAuthInterceptor } from './core-auth.interceptor';

describe('coreAuthInterceptor', () => {
  function setup(
    apiBaseUrl: string,
    token: string | null,
    interceptor = coreAuthInterceptor,
  ) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([interceptor])),
        provideHttpClientTesting(),
        provideCoreAppConfig({ apiBaseUrl }),
        { provide: AuthService, useValue: { getAccessToken: () => token } },
      ],
    });
    return {
      http: TestBed.inject(HttpClient),
      httpMock: TestBed.inject(HttpTestingController),
    };
  }

  it('attaches Bearer token only to /admin/ URLs when apiBaseUrl is same-origin /', () => {
    const { http, httpMock } = setup('/', 'secret-token');

    http.get('/admin/api/products').subscribe();
    const apiReq = httpMock.expectOne('/admin/api/products');
    expect(apiReq.request.headers.get('Authorization')).toBe('Bearer secret-token');
    apiReq.flush({});

    http.get('/assets/i18n/en/common.json').subscribe();
    const assetReq = httpMock.expectOne('/assets/i18n/en/common.json');
    expect(assetReq.request.headers.has('Authorization')).toBe(false);
    assetReq.flush({});

    httpMock.verify();
  });

  it('attaches Bearer token to configured absolute apiBaseUrl only', () => {
    const { http, httpMock } = setup('http://localhost:8080/', 'jwt-123');

    http.get('http://localhost:8080/admin/api/channels').subscribe();
    const apiReq = httpMock.expectOne('http://localhost:8080/admin/api/channels');
    expect(apiReq.request.headers.get('Authorization')).toBe('Bearer jwt-123');
    apiReq.flush({});

    http.get('https://third-party.example.com/data').subscribe();
    const extReq = httpMock.expectOne('https://third-party.example.com/data');
    expect(extReq.request.headers.has('Authorization')).toBe(false);
    extReq.flush({});

    httpMock.verify();
  });

  it('supports custom urlPrefix via createCoreAuthInterceptor', () => {
    const customInterceptor = createCoreAuthInterceptor({ urlPrefix: '/partner/api/' });
    const { http, httpMock } = setup('/', 'partner-token', customInterceptor);

    http.get('/partner/api/items').subscribe();
    const partnerReq = httpMock.expectOne('/partner/api/items');
    expect(partnerReq.request.headers.get('Authorization')).toBe('Bearer partner-token');
    partnerReq.flush({});

    http.get('/admin/api/items').subscribe();
    const adminReq = httpMock.expectOne('/admin/api/items');
    expect(adminReq.request.headers.has('Authorization')).toBe(false);
    adminReq.flush({});

    httpMock.verify();
  });

  it('supports custom urlMatcher predicate and skips header when unauthenticated', () => {
    const customInterceptor = createCoreAuthInterceptor({
      urlMatcher: (url) => url.endsWith('/secure'),
    });
    const { http, httpMock } = setup('/', null, customInterceptor);

    http.get('/custom/secure').subscribe();
    const req = httpMock.expectOne('/custom/secure');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});

    httpMock.verify();
  });
});
