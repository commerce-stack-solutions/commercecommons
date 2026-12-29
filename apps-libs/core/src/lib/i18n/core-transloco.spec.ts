import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TranslocoService } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import {
  CoreTranslocoHttpLoader,
  DEFAULT_AVAILABLE_LANGS,
  provideCoreTransloco,
} from './core-transloco';

describe('core-transloco', () => {
  it('exposes the 19 standard platform UI languages', () => {
    expect(DEFAULT_AVAILABLE_LANGS).toHaveLength(19);
    expect(DEFAULT_AVAILABLE_LANGS.map((l) => l.id)).toContain('de');
    expect(DEFAULT_AVAILABLE_LANGS.map((l) => l.id)).toContain('en');
  });

  it('CoreTranslocoHttpLoader loads and merges common, pages, and components JSON files', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), CoreTranslocoHttpLoader],
    });
    const loader = TestBed.inject(CoreTranslocoHttpLoader);
    const httpMock = TestBed.inject(HttpTestingController);

    const translationPromise = firstValueFrom(loader.getTranslation('de'));
    httpMock.expectOne('/assets/i18n/de/common.json').flush({ save: 'Speichern' });
    httpMock.expectOne('/assets/i18n/de/pages.json').flush({ title: 'Start' });
    httpMock.expectOne('/assets/i18n/de/components.json').flush({ menu: 'Menü' });

    const result = await translationPromise;
    expect(result).toEqual({
      common: { save: 'Speichern' },
      pages: { title: 'Start' },
      components: { menu: 'Menü' },
    });
    httpMock.verify();
  });

  it('provideCoreTransloco configures default and fallback languages per app', () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideCoreTransloco({ defaultLang: 'de', fallbackLang: 'en' }),
      ],
    });
    const service = TestBed.inject(TranslocoService);
    expect(service.getDefaultLang()).toBe('de');
    expect(service.config.fallbackLang).toBe('en');
    expect(service.config.availableLangs).toHaveLength(19);
  });
});
