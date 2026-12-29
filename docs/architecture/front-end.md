# Architecture du front-end

L'application monopage Angular est l'interface de tous les profils. Elle ne contient **aucune règle métier** : elle affiche, guide la saisie et appelle l'API, qui décide. C'est pourquoi elle n'a pas de diagramme C4 de niveau 3 : sa structure suit les conventions d'Angular, et le parcours qui mérite d'être documenté, la connexion, l'est par un [diagramme de séquence](sequence-connexion.md).

## Organisation des dossiers

```
frontend/src/app/
├── app.ts, app.html        Coquille : lien d'évitement, en-tête, zone principale
├── app.routes.ts           Routes, titres des pages (RGAA 8.6), garde d'accès
├── app.config.ts           Fournisseurs globaux (voir ci-dessous)
├── core/                   Services transverses, une seule instance pour toute l'application
│   ├── auth/               Session, connexion, garde de route
│   └── supervision/        Configuration de Sentry
├── accueil/                Page d'accueil
├── connexion/              Connexion en deux étapes
└── espace/                 Espace connecté
```

**Règle à suivre pour la suite** : chaque nouvelle fonctionnalité a son dossier (par exemple `demandes/` pour la saisie et le suivi des demandes), qui peut utiliser `core/` mais n'importe jamais le dossier d'une autre fonctionnalité. Les fonctionnalités restent ainsi indépendantes, comme les modules du back-end.

## Configuration globale (`app.config.ts`)

| Fournisseur | Rôle |
| --- | --- |
| `provideRouter` | Navigation entre les pages |
| `provideHttpClient` avec `withXsrfConfiguration` | Recopie automatiquement le cookie `XSRF-TOKEN` dans l'en-tête `X-XSRF-TOKEN` (protection CSRF) |
| `provideAppInitializer` | Récupère le jeton CSRF avant le premier affichage ; une API indisponible n'empêche pas l'application de s'afficher |
| `provideServiceWorker` | Application installable sur mobile (PWA), activée hors développement |
| `ErrorHandler` de Sentry | Transmet les erreurs non gérées, sans données personnelles (ADR-0006) |

## Conventions

- **Composants autonomes** (standalone) et **signaux** pour l'état local : pas de bibliothèque de gestion d'état, inutile à cette taille.
- **Aucun jeton dans le navigateur** : la session repose sur un cookie `HttpOnly` que le script ne peut pas lire (ADR-0003).
- **La garde de route est un confort d'affichage**, pas une protection : l'API refuse de toute façon les requêtes non authentifiées.
- **Accessibilité** : éléments HTML natifs, étiquettes associées aux champs, erreurs annoncées, focus déplacé à chaque changement d'étape ; règles d'accessibilité d'ESLint sur les gabarits.
- **Tests** : Vitest pour la logique des services et composants, Playwright avec axe-core pour les parcours et l'accessibilité (voir la [stratégie de tests](../strategie-de-tests.md)).
