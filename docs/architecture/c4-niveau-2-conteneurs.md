# C4 niveau 2 : diagramme de conteneurs

Ce diagramme ouvre la boîte Illico du niveau 1 et montre les applications et les stockages qui la composent, chacun déployé séparément, avec les technologies retenues.

![Diagramme C4 de niveau 2 d'Illico : les utilisateurs passent par l'application monopage, qui appelle l'API ; l'API utilise PostgreSQL, SeaweedFS, le service de mail, le logiciel de gestion locative et Sentry.](c4-niveau-2-conteneurs.svg)

## Conteneurs

| Conteneur | Technologie | Rôle |
| --- | --- | --- |
| Serveur web | Nginx | Livre les fichiers de l'application monopage et relaie `/api` vers l'API. Le navigateur ne voit qu'une seule origine, ce qui permet des cookies de session `SameSite=Strict` (ADR-0003). |
| Application monopage | Angular 22, PWA | Interface de tous les profils, dans le navigateur ou installée sur mobile pour les techniciens. Ne contient aucune règle métier. |
| API | Java 25, Spring Boot 4 | Règles métier (modules `demandes`, `patrimoine`, `prestataires`, `preuves`, `notifications`, `securite`), authentification à deux facteurs, import nocturne. |
| Base de données | PostgreSQL 17 | Demandes, patrimoine, comptes, journal des événements de sécurité (ADR-0005). |
| Stockage de fichiers | SeaweedFS, API S3 | Photos jointes aux demandes et rapports d'intervention (ADR-0004). |

## Choix de représentation

- La notation suit le modèle C4 : personnes en silhouette, conteneurs en bleu, systèmes externes en gris, cadre en pointillés autour du système.
- Le texte est blanc sur des couleurs foncées, avec un contraste d'au moins 4,5:1 (WCAG AA).
