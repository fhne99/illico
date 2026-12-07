/**
 * Adresse de collecte Sentry du front-end (ADR-0006).
 * Un DSN de navigateur n'est pas un secret : il est forcément visible dans le code envoyé au navigateur,
 * et ne permet que d'envoyer des erreurs, pas de les lire. À renseigner avec le DSN du projet « illico-frontend ».
 */
export const SENTRY_DSN_FRONTEND: string = 'https://6de829ad899aa2a9fcdf70d7d4d3e412@o4512464017031170.ingest.de.sentry.io/4512464270131280';
