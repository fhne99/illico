import {
  ApplicationConfig,
  ErrorHandler,
  inject,
  isDevMode,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideHttpClient, withInterceptors, withXsrfConfiguration } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { provideServiceWorker } from '@angular/service-worker';
import * as Sentry from '@sentry/angular';
import { routes } from './app.routes';
import { AuthService } from './core/auth/auth.service';
import { sessionFermeeInterceptor } from './core/auth/session-fermee.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideServiceWorker('ngsw-worker.js', {
      enabled: !isDevMode(),
      registrationStrategy: 'registerWhenStable:30000',
    }),
    provideHttpClient(
      withXsrfConfiguration({ cookieName: 'XSRF-TOKEN', headerName: 'X-XSRF-TOKEN' }),
      withInterceptors([sessionFermeeInterceptor]),
    ),
    provideAppInitializer(() => inject(AuthService).initialiser()),
    // Les erreurs non gérées d'Angular sont transmises à Sentry (US-32)
    { provide: ErrorHandler, useValue: Sentry.createErrorHandler() },
  ],
};
