# C4 niveau 3 : composants de l'API

Ce diagramme ouvre le conteneur API et montre ses principaux composants : la connexion et le traitement des demandes, déjà développés, en trait plein ; les composants conçus mais pas encore codés, en pointillés, avec la user story qui les apportera.

![Diagramme C4 de niveau 3 de l'API d'Illico : les requêtes traversent la chaîne de filtres de sécurité puis les contrôleurs ; les services d'application modifient le domaine Demandes et l'enregistrent ; le domaine publie des événements écoutés par le module de notifications ; une tâche nocturne importe le patrimoine.](c4-niveau-3-composants-api.svg)

## Lecture par couche

| Couche (ADR-0001) | Composants | Ce qu'ils font |
| --- | --- | --- |
| `api` | `AuthentificationController`, `DemandeController`, `SuiviDemandeController`, `ImportController`, `IntervenantController`, `JournalAuditController`, `CompteController`, `ActivationController`, `LocataireController` (module `rgpd`) | Traduisent HTTP en appels de cas d'utilisation. Aucune règle métier. Les erreurs du domaine deviennent des réponses explicites (`ErreursDemandes`). |
| `application` | `ConnexionService`, `JournalSecurite`, `SaisieDemandeService`, `ConsultationDemandesService`, `SuiviDemandeService`, `EnregistrementDemande`, `ImportPatrimoineService` et ses ports `ExportGestionLocative`, `AlerteImport`, `GestionIntervenantsService`, `DesactivationDesTechniciens` (écoute la fin d'un contrat), `CalculPerimetre` (ce que voit chaque compte), `ConsultationPatrimoine`, `JournalAudit`, `ConsultationJournalAudit` et `PurgeJournalAudit` (US-04), `GestionComptesService`, `ActivationService` et son port `EnvoiLienActivation`, `ControleDesSessions` (US-07), `DroitsDesLocataires` et les services publiés qu'il orchestre : `RegistreLocataires`, `DemandesDuLocataire`, `ComptesDesLocataires` (US-05) ; prévu : écouteur de notifications (US-15) | Un service par famille de cas d'usage, transaction comprise. `EnregistrementDemande` enregistre l'agrégat puis publie ses événements. |
| `domain` | Domaines Demandes, Patrimoine et Prestataires | Agrégat `Demande`, patterns State et Strategy, événements. Sans Spring, testé sans base de données ; les entités portent les annotations JPA, compromis assumé par l'ADR-0001. |
| `infrastructure` | `DemandeRepository`, `UtilisateurRepository`, `EvenementSecuriteRepository`, dépôts du patrimoine, `IntervenantRepository`, `DemandesDuPerimetre` (filtre des demandes par périmètre), `EntreeAuditRepository` (ajout seul), `JetonActivationRepository`, adaptateur `LienActivationParMail`, couche anticorruption `TraducteurExportCsv`, adaptateurs `DossierEchange` et `AlerteImportParMail` ; prévu : `NotificateurMail` (US-15) | Accès à la base, au mail et au fichier d'export. |

## Patterns visibles à ce niveau

- **Chain of Responsibility** : la chaîne de filtres de Spring Security.
- **Observer** : le domaine publie `StatutDemandeChange` ; l'écouteur de notifications (US-15) réagira sans que le domaine le connaisse.
- **Adapter** : `NotificateurMail` (US-15) implémentera l'interface `Notificateur` définie par le module de notifications (ADR-0002).
- **Anticorruption Layer** : l'import du patrimoine (US-06) traduira le format du progiciel avant d'écrire dans le contexte Patrimoine.

## Hors du diagramme

Pour rester lisible, ce diagramme ne montre pas le suivi des erreurs (Sentry), le stockage des photos (SeaweedFS) ni le contrôle de santé. Ils figurent au niveau 2.

> Le diagramme suit le code : chaque composant prévu passe en trait plein quand sa user story est terminée.
