import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { CORE_APP_CONFIG, CoreAppConfig } from '../config/core-app-config';
import { AuthService } from '../service/auth.service';

export interface CoreAuthInterceptorOptions {
  /**
   * Explicit URL prefix to attach the Bearer token to.
   * When omitted, derives the prefix from {@link CORE_APP_CONFIG.apiBaseUrl}:
   * `'/admin/'` when `apiBaseUrl === '/'`, otherwise `coreConfig.apiBaseUrl`.
   */
  urlPrefix?: string;
  /**
   * Custom predicate deciding whether a request URL should receive the Bearer token
   * (takes precedence over {@link urlPrefix}).
   */
  urlMatcher?: (url: string, config: CoreAppConfig) => boolean;
}

/**
 * Factory creating an extensible OIDC Bearer-token HTTP interceptor
 * (Open-Closed Principle). Only attaches tokens to configured backend API URLs
 * so credentials are never leaked to third-party origins or static asset requests.
 */
export function createCoreAuthInterceptor(
  options: CoreAuthInterceptorOptions = {},
): HttpInterceptorFn {
  return (req, next) => {
    const authService = inject(AuthService);
    const coreConfig = inject(CORE_APP_CONFIG);

    const matches = options.urlMatcher
      ? options.urlMatcher(req.url, coreConfig)
      : req.url.startsWith(
          options.urlPrefix ??
            (coreConfig.apiBaseUrl === '/' ? '/admin/' : coreConfig.apiBaseUrl),
        );

    if (!matches) {
      return next(req);
    }

    const token = authService.getAccessToken();
    if (!token) {
      return next(req);
    }

    return next(
      req.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`,
        },
      }),
    );
  };
}

/**
 * Default Commerce Stack auth interceptor using {@link CORE_APP_CONFIG} to
 * determine target API URLs (`'/admin/'` for same-origin `'/'`, or the configured
 * absolute `apiBaseUrl`).
 */
export const coreAuthInterceptor: HttpInterceptorFn = createCoreAuthInterceptor();
