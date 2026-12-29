import { HttpClient } from '@angular/common/http';
import { EnvironmentProviders, inject, Injectable, isDevMode, Type } from '@angular/core';
import {
  LangDefinition,
  provideTransloco,
  Translation,
  TranslocoLoader,
} from '@jsverse/transloco';
import { forkJoin, Observable } from 'rxjs';
import { map } from 'rxjs/operators';

/**
 * Standard 19 UI languages supported across Commerce Stack frontend applications.
 */
export const DEFAULT_AVAILABLE_LANGS: LangDefinition[] = [
  { id: 'de', label: 'Deutsch' },
  { id: 'en', label: 'English' },
  { id: 'es', label: 'Español' },
  { id: 'fr', label: 'Français' },
  { id: 'pt', label: 'Português' },
  { id: 'nl', label: 'Nederlands' },
  { id: 'da', label: 'Dansk' },
  { id: 'sv', label: 'Svenska' },
  { id: 'no', label: 'Norsk' },
  { id: 'fi', label: 'Suomi' },
  { id: 'zh', label: '中文' },
  { id: 'ja', label: '日本語' },
  { id: 'sl', label: 'Slovenščina' },
  { id: 'cs', label: 'Čeština' },
  { id: 'pl', label: 'Polski' },
  { id: 'hr', label: 'Hrvatski' },
  { id: 'et', label: 'Eesti' },
  { id: 'lv', label: 'Latviešu' },
  { id: 'lt', label: 'Lietuvių' },
];

/**
 * Shared Transloco HTTP loader that loads and merges `common.json`,
 * `pages.json` and `components.json` for a given language from `/assets/i18n/<lang>/`.
 */
@Injectable({ providedIn: 'root' })
export class CoreTranslocoHttpLoader implements TranslocoLoader {
  private readonly http = inject(HttpClient);

  getTranslation(lang: string): Observable<Translation> {
    return forkJoin({
      common: this.http.get<Translation>(`/assets/i18n/${lang}/common.json`),
      pages: this.http.get<Translation>(`/assets/i18n/${lang}/pages.json`),
      components: this.http.get<Translation>(`/assets/i18n/${lang}/components.json`),
    }).pipe(
      map(({ common, pages, components }) => ({
        common,
        pages,
        components,
      })),
    );
  }
}

export interface CoreTranslocoOptions {
  defaultLang?: string;
  fallbackLang?: string;
  availableLangs?: LangDefinition[];
  reRenderOnLangChange?: boolean;
  prodMode?: boolean;
  loader?: Type<TranslocoLoader>;
}

/**
 * Configures Transloco with Commerce Stack defaults ({@link DEFAULT_AVAILABLE_LANGS},
 * {@link CoreTranslocoHttpLoader}, `reRenderOnLangChange: true`), overridable per app.
 */
export function provideCoreTransloco(
  options: CoreTranslocoOptions = {},
): EnvironmentProviders[] {
  const defaultLang = options.defaultLang ?? 'en';
  return provideTransloco({
    config: {
      availableLangs: options.availableLangs ?? DEFAULT_AVAILABLE_LANGS,
      defaultLang,
      fallbackLang: options.fallbackLang ?? defaultLang,
      reRenderOnLangChange: options.reRenderOnLangChange ?? true,
      prodMode: options.prodMode ?? !isDevMode(),
    },
    loader: options.loader ?? CoreTranslocoHttpLoader,
  });
}
