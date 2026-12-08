# C4 niveau 3 : composants de l'API

Ce diagramme ouvre le conteneur API et montre ses principaux composants pour la tranche « demandes et interventions », avec la connexion déjà développée.

![Diagramme C4 de niveau 3 de l'API d'Illico : les requêtes traversent la chaîne de filtres de sécurité puis les contrôleurs ; les services d'application modifient le domaine Demandes et l'enregistrent ; le domaine publie des événements écoutés par le module de notifications ; une tâche nocturne importe le patrimoine.](c4-niveau-3-composants-api.svg)

## Lecture par couche

| Couche (ADR-0001) | Composants | Ce qu'ils font |
| --- | --- | --- |
| `api` | `AuthentificationController`, `DemandeController` | Traduisent HTTP en appels de cas d'utilisation. Aucune règle métier. |
| `application` | `ConnexionService`, services d'application des demandes, écouteur de notifications | Un service par cas d'utilisation, transaction comprise. |
| `domain` | Domaine Demandes | Agrégat `Demande`, patterns State et Strategy, événements. Java pur, sans Spring : testé sans base de données. |
| `infrastructure` | Repositories, `NotificateurMail`, import du patrimoine | Accès à la base, au mail et au fichier d'export. |

## Patterns visibles à ce niveau

- **Chain of Responsibility** : la chaîne de filtres de Spring Security.
- **Observer** : le domaine publie `StatutDemandeChange`, l'écouteur de notifications réagit sans que le domaine le connaisse.
- **Adapter** : `NotificateurMail` implémente l'interface `Notificateur` définie par le module de notifications (ADR-0002).
- **Anticorruption Layer** : l'import du patrimoine traduit le format du progiciel avant d'écrire dans le référentiel.

## Hors du diagramme

Pour rester lisible, ce diagramme ne montre pas le suivi des erreurs (Sentry), le stockage des photos (SeaweedFS) ni le contrôle de santé. Ils figurent au niveau 2.

> Les composants du module `demandes` sont la conception cible : ce diagramme sera mis à jour à la fin de la tranche verticale.
