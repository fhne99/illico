# Illico

GMAO légère pour bailleur social : Illico centralise les demandes d'intervention des locataires, quel que soit leur canal, et les suit jusqu'à leur résolution complète.

## Documentation

| Document | Pour qui | Contenu |
| --- | --- | --- |
| [Description fonctionnelle](docs/description-fonctionnelle.md) | Tous | Le besoin, les utilisateurs, le découpage fonctionnel, ce qui est réalisé |
| [Description technique](docs/description-technique.md) | Tous | Langages, frameworks, bibliothèques, dépendances externes |
| [Manuel utilisateur](docs/manuel-utilisateur.md) | Gestionnaires | Se connecter, saisir une demande, la suivre jusqu'à sa clôture |
| [Manuel technique](docs/manuel-technique.md) | Développeurs | Lancer le projet, organisation du code, ajouter une fonctionnalité, tests, configuration |
| [Architecture](docs/architecture/c4-niveau-1-contexte.md) | Développeurs | Modèle C4 sur quatre niveaux |
| [Modélisation DDD](docs/architecture/modelisation-ddd.md) | Développeurs | Ateliers, sous-domaines, bounded contexts, langage omniprésent, agrégat |
| [Décisions d'architecture](docs/adr/README.md) | Développeurs | Les ADR, une par décision structurante |
| [Stratégie de tests](docs/strategie-de-tests.md) | Développeurs | Ce qu'on teste, comment, et les seuils de qualité |
| [Import du patrimoine](docs/import-patrimoine.md) | Développeurs, DSI | Format de l'export CSV (hypothèse à valider), règles d'import |

## Démarrage rapide

Prérequis : Docker et Docker Compose.

```bash
docker compose --profile application up -d --build
```

L'application est sur http://localhost:8000. Les comptes de démonstration s'affichent dans les journaux de l'API : `demo@illico.local` (gestionnaire), `admin@illico.local` (administrateur : imports et prestataires) et `responsable@illico.local` (responsable du Clos Fleuri, qui ne voit que sa résidence). Un compte créé depuis l'écran Utilisateurs reçoit son lien d'activation dans Mailpit, sur http://localhost:8025.

```bash
docker compose logs api | grep -B2 -A6 "@illico.local"                  # Linux, macOS
docker compose logs api | Select-String -Context 2,6 "@illico.local"   # Windows (PowerShell)
```

Pour développer, lancer les tests ou configurer l'application : voir le [manuel technique](docs/manuel-technique.md).

## Structure du dépôt

```
illico/
├── backend/            API Spring Boot (Java 25)
├── frontend/           Application Angular installable
├── docs/               Documentation, architecture, ADR
├── .github/            Intégration continue et modèle de pull request
├── docker-compose.yml  Services de développement ; profils application et qualite
└── renovate.json       Mises à jour automatiques des dépendances
```

## Mise en place du dépôt GitHub

### SonarQube dans le pipeline

Le pipeline analyse le code avec SonarQube Cloud (gratuit pour un dépôt public) : créer l'organisation et les deux projets, puis déclarer dans le dépôt GitHub le secret `SONAR_TOKEN` et les variables `SONAR_HOST_URL` (`https://sonarcloud.io`) et `SONAR_ORGANIZATION`. Sans jeton, l'étape d'analyse est ignorée et le reste du pipeline s'exécute.

### Importer le backlog

```bash
python3 import_backlog.py --repo <compte>/illico --dry-run
python3 import_backlog.py --repo <compte>/illico --project "Illico"
```

### Activer Renovate

Installer l'application Renovate sur le dépôt GitHub ; elle lit `renovate.json` et propose chaque lundi les mises à jour, en ignorant les versions publiées depuis moins de 14 jours.
