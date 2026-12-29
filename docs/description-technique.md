# Description technique d'Illico

## Vue d'ensemble

Illico est composé d'une **application web Angular**, installable sur ordinateur et sur téléphone, et d'une **API Spring Boot**. L'application et l'API sont servies sur la même origine : la session reste côté serveur, protégée par un jeton CSRF (ADR-0003). L'API s'appuie sur une base PostgreSQL, un stockage objet compatible S3 et un service de mail.

L'architecture est décrite par le [modèle C4](architecture/c4-niveau-1-contexte.md) sur quatre niveaux, et chaque choix structurant par une [décision d'architecture (ADR)](adr/README.md).

## Langages

| Partie | Langage | Version |
| --- | --- | --- |
| API | Java | 25 |
| Application web | TypeScript | Version fournie par Angular 22 |
| Base de données | SQL (PostgreSQL) | PostgreSQL 17 |

## Frameworks et bibliothèques principaux

### API (back-end)

| Bibliothèque | Rôle |
| --- | --- |
| Spring Boot 4 | Socle de l'API : web (Spring MVC), validation, configuration |
| Spring Security 7 | Session côté serveur, protection CSRF, contrôle d'accès par rôle |
| Spring Data JPA, Hibernate | Accès aux données ; le schéma n'est jamais modifié par Hibernate (`ddl-auto: validate`) |
| Flyway | Migrations versionnées du schéma de la base (`db/migration`) |
| Bouncy Castle | Hachage des mots de passe en Argon2id |
| Spring Boot Actuator | Contrôle de santé et métriques |
| Sentry | Suivi des erreurs, sans donnée personnelle (ADR-0006) |
| Maven | Construction, avec le wrapper `mvnw` |

### Application web (front-end)

| Bibliothèque | Rôle |
| --- | --- |
| Angular 22 | Composants autonomes, signals, formulaires réactifs, routage |
| Service worker Angular | Application installable (PWA) |
| Sentry | Suivi des erreurs du navigateur |

### Tests et qualité

| Outil | Rôle |
| --- | --- |
| JUnit 5, AssertJ | Tests unitaires et d'intégration du back-end |
| Testcontainers | Vraie base PostgreSQL dans les tests d'intégration |
| ArchUnit | Tests d'architecture : couches, cycles entre modules, indépendance du domaine |
| JaCoCo | Couverture du back-end, seuil bloquant de 70 % |
| Vitest | Tests unitaires du front-end |
| Playwright, axe-core | Tests de bout en bout et contrôle d'accessibilité (WCAG 2.1 A et AA) |
| ESLint | Analyse statique du front-end |
| SonarQube | Analyse de qualité et porte de qualité, en local et dans le pipeline (SonarQube Cloud) |

### Livraison

| Outil | Rôle |
| --- | --- |
| GitHub Actions | Intégration continue : tests, couverture, lint, build et analyse à chaque pull request et sur `main` |
| Docker, Docker Compose | Images de l'API et de l'application ; services de développement |
| nginx | Sert l'application et transmet les appels `/api` à l'API, dans l'image du front-end |
| Renovate | Propositions de mises à jour des dépendances |

## Dépendances externes

| Service | Utilisation | En développement |
| --- | --- | --- |
| Logiciel de gestion locative du bailleur | Source des logements et des locataires, lue chaque nuit depuis un export CSV, au travers d'une couche anticorruption (US-06) | Fichier d'exemple |
| Service de mail (SMTP) | Notifications aux locataires (US-15) | Mailpit, qui capture les mails |
| Stockage objet compatible S3 | Photos des demandes et rapports d'intervention | SeaweedFS (ADR-0004) |
| Sentry | Suivi des erreurs | Désactivé sans DSN |

## Architecture

- **Style** : architecture en couches, organisée par module métier (ADR-0001). Chaque module correspond à un bounded context de la [modélisation DDD](architecture/modelisation-ddd.md) et se découpe en `api`, `application`, `domain` et `infrastructure`.
- **Modules existants** : `securite` (Identité et accès), `demandes` (Traitement des demandes, cœur du domaine), `exploitation` (santé, suivi des erreurs). Les modules `patrimoine`, `prestataires`, `preuves` et `notifications` arrivent avec leurs user stories.
- **Services externes** : derrière une interface définie dans le langage du métier, implémentée dans l'infrastructure (ADR-0002).
- **Design patterns** : State, Strategy, Factory, Command et Observer dans le code, détaillés dans la [modélisation DDD](architecture/modelisation-ddd.md#5-design-patterns-retenus).

## Sécurité

- Connexion en deux étapes : mot de passe haché en Argon2id, puis code à usage unique (TOTP, RFC 6238).
- Verrouillage du compte après 5 échecs consécutifs, pendant 15 minutes ; journal des événements de sécurité (ADR-0005).
- Cookies de session `HttpOnly`, `Secure` et `SameSite=Strict` ; aucune trace technique renvoyée au navigateur.
- Secrets (jeton SonarQube, DSN Sentry de l'API) uniquement dans les secrets GitHub ou les variables d'environnement, jamais dans le code.
