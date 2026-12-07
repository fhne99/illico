import { isDevMode } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import * as Sentry from '@sentry/angular';
import { App } from './app/app';
import { appConfig } from './app/app.config';
import { SENTRY_DSN_FRONTEND } from './app/core/supervision/sentry.config';

// Sentry est initialisé avant l'application, pour capter aussi les erreurs de démarrage.
// Désactivé en développement, et tant qu'aucun DSN n'est renseigné.
Sentry.init({
  dsn: SENTRY_DSN_FRONTEND,
  enabled: !isDevMode() && SENTRY_DSN_FRONTEND.length > 0,
  environment: isDevMode() ? 'developpement' : 'production',
  // Le SDK collecte beaucoup par défaut : on n'envoie que ce qui sert au diagnostic (ADR-0006, RGPD)
  dataCollection: {
    userInfo: false,
    cookies: false,
    httpHeaders: false,
    httpBodies: [],
    urlQueryParams: false,
  },
});

bootstrapApplication(App, appConfig).catch((erreur: unknown) => console.error(erreur));
