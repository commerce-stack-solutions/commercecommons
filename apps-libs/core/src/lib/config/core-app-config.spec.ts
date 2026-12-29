import {
  CORE_APP_CONFIG,
  DEFAULT_CORE_APP_CONFIG,
  provideCoreAppConfig,
} from './core-app-config';

describe('provideCoreAppConfig', () => {
  function providedValue(overrides: Parameters<typeof provideCoreAppConfig>[0]) {
    const provider = provideCoreAppConfig(overrides) as {
      provide: unknown;
      useValue: typeof DEFAULT_CORE_APP_CONFIG;
    };
    expect(provider.provide).toBe(CORE_APP_CONFIG);
    return provider.useValue;
  }

  it('uses neutral app-agnostic defaults when nothing is overridden', () => {
    const config = providedValue({});
    expect(config).toEqual(DEFAULT_CORE_APP_CONFIG);
    expect(config.brand).toBe('Commerce Stack');
    expect(config.permissionPrefix).toBe('app.admin');
    expect(config.apiBaseUrl).toBe('/');
    expect(config.oidc.clientId).toBe('');
  });

  it('applies an app brand, permission prefix and own OIDC client', () => {
    const config = providedValue({
      brand: 'Product | Manager',
      permissionPrefix: 'productdataprovider.admin',
      apiBaseUrl: '/',
      oidc: {
        issuerUri: 'http://localhost:8081/realms/demo',
        clientId: 'productdatamanager-app',
      },
    });
    expect(config.brand).toBe('Product | Manager');
    expect(config.permissionPrefix).toBe('productdataprovider.admin');
    expect(config.apiBaseUrl).toBe('/');
    expect(config.oidc.clientId).toBe('productdatamanager-app');
    expect(config.oidc.issuerUri).toBe('http://localhost:8081/realms/demo');
    expect(config.oidc.scope).toBe(DEFAULT_CORE_APP_CONFIG.oidc.scope);
  });

  it('normalises apiBaseUrl to end with a slash', () => {
    expect(providedValue({ apiBaseUrl: 'http://localhost:8080' }).apiBaseUrl)
      .toBe('http://localhost:8080/');
  });
});
