# Manuel technique d'Illico

Ce manuel s'adresse aux développeurs qui reprennent ou font évoluer Illico. Il explique comment lancer le projet, comment le code est organisé, et comment ajouter une fonctionnalité sans casser l'existant. Les choix qui le justifient sont dans les [décisions d'architecture](adr/README.md) et la [modélisation DDD](architecture/modelisation-ddd.md) ; les technologies sont listées dans la [description technique](description-technique.md).

## Sommaire

1. [Prérequis](#1-prérequis)
2. [Lancer Illico](#2-lancer-illico)
3. [Organisation du dépôt](#3-organisation-du-dépôt)
4. [Organisation du back-end](#4-organisation-du-back-end)
5. [Organisation du front-end](#5-organisation-du-front-end)
6. [Ajouter une fonctionnalité](#6-ajouter-une-fonctionnalité)
7. [Tests et qualité](#7-tests-et-qualité)
8. [Configuration](#8-configuration)
9. [Exploitation](#9-exploitation)
10. [Conventions de travail](#10-conventions-de-travail)
11. [Dépannage](#11-dépannage)

## 1. Prérequis

- **Java 25** (Temurin conseillé). Maven n'est pas nécessaire : le wrapper `mvnw` le télécharge.
- **Node.js 24** et npm.
- **Docker** et Docker Compose : services de développement, tests d'intégration (Testcontainers), images de l'application.
- **Git** et **GitHub CLI** (`gh`).
- Une **application d'authentification** sur téléphone, pour la connexion en deux étapes.

## 2. Lancer Illico

### Tout en conteneurs (démonstration, recette locale)

```bash
docker compose --profile application up -d --build
```

L'application est servie sur http://localhost:8000 ; elle transmet les appels `/api` à l'API. Les mails envoyés sont visibles sur http://localhost:8025 (Mailpit).

L'API démarre avec le profil `dev`, qui crée un **compte de démonstration** (gestionnaire). Son identifiant, un mot de passe nouveau à chaque démarrage et la clé du second facteur s'affichent dans les journaux de l'API :

```bash
docker compose logs api | grep -A6 "Compte de démonstration"
```

Saisissez la clé une fois dans l'application d'authentification ; elle est conservée d'un démarrage à l'autre.

### En développement

```bash
docker compose up -d                 # PostgreSQL, stockage objet, mails
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
cd frontend && npm ci && npm start   # http://localhost:4200, /api transmis à l'API par proxy.conf.json
```

Le front-end se recharge à chaque modification. Pour lancer l'API avec une base jetable, sans Docker Compose : `./mvnw spring-boot:test-run` (classe `TestIllicoApplication`, base fournie par Testcontainers).

### Arrêter

```bash
docker compose --profile application down        # garde les données
docker compose --profile application down -v     # efface aussi les volumes (base, stockage)
```

## 3. Organisation du dépôt

```
illico/
├── backend/               API Spring Boot (Maven), avec son Dockerfile
├── frontend/              Application Angular, avec son Dockerfile et la configuration nginx (docker/)
├── docs/
│   ├── adr/               Décisions d'architecture (une par fichier, numérotées)
│   ├── architecture/      Modèle C4, modélisation DDD, ateliers ; outils/ génère les schémas
│   ├── description-fonctionnelle.md, description-technique.md
│   ├── manuel-technique.md, manuel-utilisateur.md
│   └── strategie-de-tests.md
├── .github/               Intégration continue et modèle de pull request
├── docker-compose.yml     Services de développement ; profils application et qualite
├── illico_backlog.csv     Backlog (34 user stories), importé dans GitHub Projects par import_backlog.py
└── renovate.json          Mises à jour automatiques des dépendances
```

## 4. Organisation du back-end

### Un module par bounded context, quatre couches par module

Le code est rangé sous `fr.kernelis.illico`, un package par module métier (ADR-0001) :

| Module | Bounded context | État |
| --- | --- | --- |
| `securite` | Identité et accès | Connexion forte, verrouillage, journal de sécurité |
| `demandes` | Traitement des demandes (cœur du domaine) | Saisie, qualification, interventions en chaîne, planification, clôture |
| `exploitation` | Aucun : capacités techniques | Filtrage des données envoyées à Sentry |
| `rgpd` | Aucun : orchestre Patrimoine, Traitement des demandes et Identité et accès (ADR-0010) | Export et effacement des données d'un locataire (US-05) ; aucun module ne dépend de lui |

Chaque module se découpe en couches, et les dépendances ne vont que dans un sens : `api` → `application` → `domain`, et `application` → `infrastructure`.

| Couche | Contenu | Règle |
| --- | --- | --- |
| `api` | Contrôleurs REST, objets échangés avec le front-end (records `…Requete`), traduction des erreurs (`ErreursDemandes`) | Aucune règle métier |
| `application` | Services de cas d'usage, transactions, vues renvoyées au front-end | Orchestre, ne décide pas |
| `domain` | Entités, value objects, règles, événements | Aucune dépendance à Spring ; testé sans base de données |
| `infrastructure` | Dépôts Spring Data, implémentations des services externes | Seule couche qui parle à la base et aux services |
| `config` | Configuration Spring du module | — |

Ces règles sont vérifiées à chaque build par `ArchitectureTest` (ArchUnit) : aucun cycle entre modules, domaine indépendant de Spring, aucun accès des contrôleurs aux dépôts, contrôleurs rangés dans `api`.

### Le domaine

- **Agrégats** : toute modification passe par la racine. `Demande` est la racine ; les méthodes d'`Intervention` ne sont visibles que dans le package, pour que seule la demande puisse les appeler.
- **Value objects** : des records Java, qui vérifient leurs règles dans leur constructeur (`NumeroDemande`, `Creneau`, `Signalement`…). Un objet invalide ne peut pas exister.
- **Fabriques** : on crée une demande par `Demande.saisirEnLigne` ou `Demande.saisirPourLeCompte`, jamais par un constructeur public.
- **Le temps** : le domaine ne lit jamais l'horloge. L'instant est passé en paramètre par les services, qui reçoivent un `Clock` injecté : les tests fixent le temps.
- **Événements** : la demande enregistre ses événements (`StatutDemandeChange`) ; `EnregistrementDemande` les publie après l'enregistrement.
- **Persistance** : les entités portent les annotations JPA, compromis assumé par l'ADR-0001. Le schéma vient uniquement des migrations Flyway.

### Les erreurs

Les règles métier lèvent des exceptions du domaine (`TransitionInterditeException`…). `ErreursDemandes` les traduit en réponses HTTP au format *Problem Details* : 400 pour une donnée invalide, 404 pour une demande introuvable, 409 pour une action interdite ou une modification concurrente. Aucune trace technique n'est renvoyée au navigateur.

### Rôles et autorisations

Cinq rôles existent (`securite/domain/Role`) : locataire, gestionnaire, responsable de résidence, technicien, administrateur. Chaque route est réservée par `@PreAuthorize` dans son contrôleur ; sans session, l'API répond 401, et avec un rôle non autorisé, 403.

| Route | Gestionnaire | Technicien | Locataire, responsable de résidence, administrateur |
| --- | --- | --- | --- |
| Saisir une demande | Oui | Non | Non |
| Lister, consulter une demande (dans son périmètre, US-03) | Oui | Oui | Responsable de résidence et locataire : oui ; administrateur : non |
| Qualifier, ajouter une intervention, planifier, clôturer | Oui | Non | Non |
| Démarrer, terminer l'intervention courante, signaler l'absence | Oui | Oui | Non |
| Consulter les imports du patrimoine, lancer un import (US-06) | Non | Non | Administrateur seulement |
| Gérer la régie et les prestataires, leurs techniciens, mettre fin à un contrat (US-08) | Non | Non | Administrateur seulement |
| Consulter le journal d'audit (US-04) | Non | Non | Administrateur seulement |
| Créer, modifier, désactiver un compte, renvoyer un lien d'activation (US-07) | Non | Non | Administrateur seulement |
| Rechercher un locataire, consulter sa fiche, exporter ou effacer ses données (US-05) | Non | Non | Administrateur seulement |

**Le périmètre (US-03).** Au-delà du rôle, chaque compte ne voit que son périmètre, calculé à chaque requête par `CalculPerimetre` et transmis explicitement aux services des demandes :

| Rôle | Périmètre | D'où vient le rattachement |
| --- | --- | --- |
| Gestionnaire | Tout le patrimoine | — |
| Responsable de résidence | Les parties communes et les logements de sa résidence | Le code de la résidence sur le compte (`utilisateur.code_residence`) |
| Technicien | Les demandes dont une intervention est affectée à son entreprise, ou à la régie | Son adresse, rattachée à un intervenant actif (US-08) |
| Locataire | Les demandes de son logement | Son adresse, celle du titulaire du bail dans l'import (US-06) ; l'activation par code (US-09) la rendra formelle |

La liste est filtrée dans la requête à la base (`DemandesDuPerimetre`), jamais en mémoire : la pagination et les compteurs restent justes. Une demande hors du périmètre répond **404**, comme une demande inexistante, pour ne pas révéler qu'elle existe ; cela vaut pour la fiche et pour chaque action. Les trois critères de US-03 sont vérifiés par `CloisonnementIntegrationTest`.

Cette matrice est vérifiée règle par règle par `MatriceAutorisationsTest`, pour chaque rôle. Un dernier test échoue si une route des demandes est ajoutée sans règle : toute nouvelle route doit entrer dans la matrice, ici et dans le test. Les écrans propres au locataire (US-14) et au technicien (US-26) viendront avec leurs user stories ; le cloisonnement qu'ils utiliseront est déjà en place.

**Le journal d'audit (US-04).** Chaque consultation de la fiche d'une demande et chaque modification (saisie, qualification, ajout d'intervention, planification, démarrage, fin, absence, clôture) crée une entrée dans la table `entree_audit` : l'auteur (identifiant et rôle, lus dans la session), la date, l'action et l'objet (le numéro de la demande). Le service `JournalAudit` l'écrit dans la transaction de l'action : une action refusée ou annulée ne laisse pas de trace. Seul l'administrateur le consulte (`GET /api/audit`, écran Journal d'audit), et aucune route ne l'écrit.

La base protège elle-même le journal (migration V8) : un trigger refuse toute modification, tout vidage, et toute suppression d'une entrée de moins de six mois. Chaque nuit à 3 h, `PurgeJournalAudit` supprime les entrées de plus d'un an (ADR-0008). Les critères sont vérifiés par `JournalAuditIntegrationTest`.

**Règle à suivre :** tout nouvel écran qui affiche des données d'un locataire doit tracer sa consultation par `JournalAudit.tracer(...)`, en ajoutant son action à `ActionAuditee`.

**Les comptes (US-07, ADR-0009).** L'administrateur crée les comptes des agents et des techniciens (écran Utilisateurs, `/api/comptes`). Un compte naît en attente d'activation ; son titulaire reçoit par mail un lien `…/activation#<jeton>`, valable 7 jours et une seule fois. Seule l'empreinte SHA-256 du jeton est en base (table `jeton_activation`). Sur la page d'activation, le titulaire choisit son mot de passe (12 caractères au moins, pas son identifiant) et ajoute la clé de son second facteur dans son application ; le compte n'est activé que si le premier code est juste. Règles de gestion :

- les locataires ne sont pas créés ici (ils activeront leur compte avec un code, US-09) ; un technicien doit déjà figurer chez une entreprise sous contrat (écran Prestataires) ;
- un administrateur ne peut ni se désactiver, ni changer son propre rôle, et le dernier administrateur actif ne peut pas être désactivé ;
- à chaque requête, `SessionDUnCompteFermeFilter` vérifie que le compte de la session est toujours actif, avec le même rôle ; sinon la session est fermée (401) et l'application ramène à la connexion ;
- un compte actif sans connexion depuis 90 jours (ou depuis son activation s'il ne s'est jamais connecté) est signalé dans l'écran Utilisateurs et dans Mon espace de l'administrateur ;
- chaque création, modification, désactivation et envoi de lien est tracé dans le journal d'audit.

Les critères sont vérifiés par `GestionComptesIntegrationTest`. En local, le lien d'activation arrive dans Mailpit (http://localhost:8025).

**Les droits des locataires (US-05, ADR-0010).** Écran Droits des locataires, `/api/locataires` :

- une demande saisie dans un logement est rattachée au titulaire du bail en place (colonne `demande.locataire_id`, migration V10) : c'est ce qui permet de retrouver « ses » demandes ;
- l'export (`GET /api/locataires/{id}/export`) renvoie un fichier JSON indenté `donnees-<code>.json` : ses coordonnées, son logement, son compte Illico s'il en a un, et ses demandes avec leurs interventions ; il n'est pas mis en cache (`Cache-Control: no-store`) ;
- l'effacement (`POST /api/locataires/{id}/effacement`, avec le code du locataire en confirmation) n'est possible que pour un locataire dont le bail est terminé : il supprime le locataire et son compte, et anonymise ses demandes (lien retiré, description remplacée) en gardant leur historique technique ;
- chaque consultation de fiche, export et effacement est inscrit au journal d'audit, avec le code du locataire comme objet.

Les critères sont vérifiés par `DroitsDesLocatairesIntegrationTest`.

Le front-end applique la même matrice pour l'affichage : la garde `roleGuard` réserve chaque page à ses rôles, et la navigation ne montre que les pages du rôle connecté. C'est un confort, pas une protection : l'API reste seule juge.

## 5. Organisation du front-end

```
frontend/src/app/
├── accueil/, connexion/, espace/     Un dossier par écran (composant autonome)
├── demandes/                         Saisie, fiche, service d'appel à l'API, modèles
├── core/auth/                        Service d'authentification, gardes des routes (connexion, rôle)
├── core/supervision/                 Configuration de Sentry
└── app.routes.ts                     Routes, avec un titre de page pour chacune (RGAA 8.6)
```

- **Composants autonomes**, état local en **signals**, formulaires **réactifs**.
- **Les actions affichées viennent de l'API** : la fiche d'une demande n'affiche que les actions listées dans `actionsPossibles`. Le front-end ne duplique pas les règles du domaine.
- **Les messages d'erreur sont écrits pour l'utilisateur** dans les services (`demandes.service.ts`), à partir du statut HTTP et du message du domaine.
- **Accessibilité** : chaque champ a son libellé, chaque erreur est reliée à son champ, le focus est placé sur le message après une action. Chaque nouvel écran est ajouté au test `e2e/accessibilite.spec.ts`.
- **Styles** : SCSS. La charte graphique (couleurs, cartes, boutons, pastilles d'urgence et de statut) est dans `src/styles/_charte.scss`, les styles communs des formulaires dans `src/styles/_formulaires.scss`. Le prototype de conception réalisé avec Figma Make sert de référence visuelle ; chaque nouvel écran reprend ces classes plutôt que de redéfinir ses couleurs.

## 6. Ajouter une fonctionnalité

Une fonctionnalité correspond à une user story du backlog, réalisée de bout en bout.

1. **Vérifier les dépendances** de la user story dans le graphe du dossier de pilotage : on ne commence une story que si celles dont elle dépend sont terminées.
2. **Créer une branche** depuis `main` à jour : `git switch -c feat/US-xx-nom-court`.
3. **Modéliser** : relire le [langage omniprésent](architecture/modelisation-ddd.md#1-langage-omniprésent) et utiliser ses mots dans le code. Si un terme manque, l'ajouter au glossaire.
4. **Le domaine d'abord, en TDD** : un test qui échoue, le code minimal qui le fait passer, puis l'amélioration de la structure. Un test par critère d'acceptation au moins.
5. **La base de données** : une nouvelle migration `backend/src/main/resources/db/migration/V<n>__description.sql`. Ne jamais modifier une migration déjà fusionnée.
6. **Le service d'application, puis le contrôleur**, avec leurs tests d'intégration (Testcontainers).
7. **L'écran**, avec ses tests unitaires, et son ajout au test d'accessibilité.
8. **Documenter** : une ADR pour toute décision structurante (copier `docs/adr/modele.md`), et la mise à jour des schémas si l'architecture change (voir ci-dessous).
9. **Ouvrir la pull request** avec `Closes #<numéro>` et la checklist du modèle remplie ; elle n'est fusionnée qu'avec un pipeline au vert.

### Mettre à jour les schémas

Les schémas C4 et DDD sont générés par deux scripts Python, sans dépendance :

```bash
cd docs/architecture
python outils/generer_diagrammes_c4.py     # C4, context map, distillation, agrégat, séquence de connexion
python outils/generer_ateliers_ddd.py      # Event Storming, Domain Storytelling, Example Mapping
```

On modifie le script, jamais le fichier SVG à la main, puis on commite les deux.

## 7. Tests et qualité

| Commande | Ce qu'elle lance |
| --- | --- |
| `cd backend && ./mvnw verify` | Tests unitaires, d'intégration (Docker requis) et d'architecture ; contrôle de couverture JaCoCo (70 %, bloquant) |
| `cd frontend && npm run lint` | Analyse statique (ESLint) |
| `cd frontend && npm run test:ci` | Tests unitaires avec couverture (Vitest) |
| `cd frontend && npx playwright install chromium && npm run e2e` | Tests de bout en bout et d'accessibilité, sur ordinateur et mobile |

Les règles d'écriture des tests (ce qu'on teste, ce qu'on ne teste pas, la pyramide) sont dans la [stratégie de tests](strategie-de-tests.md). Les tests sont nommés en français et décrivent le comportement attendu.

**Intégration continue** : à chaque pull request et à chaque push sur `main`, GitHub Actions lance les tests et la couverture du back-end, le lint, les tests, la couverture et le build du front-end, puis l'analyse SonarQube Cloud.

**SonarQube en local** :

```bash
docker compose --profile qualite up -d sonarqube     # http://localhost:9002
cd backend && ./mvnw verify sonar:sonar -Dsonar.host.url=http://localhost:9002 -Dsonar.token=<jeton>
cd frontend && npx sonarqube-scanner -Dsonar.host.url=http://localhost:9002 -Dsonar.token=<jeton>
```

## 8. Configuration

L'API se configure par variables d'environnement ; les valeurs par défaut conviennent au développement.

| Variable | Rôle | Par défaut |
| --- | --- | --- |
| `ILLICO_DB_URL` | URL JDBC de la base | `jdbc:postgresql://localhost:5432/illico` |
| `ILLICO_DB_USER`, `ILLICO_DB_PASSWORD` | Compte de la base | `illico`, `illico_dev` |
| `ILLICO_SMTP_HOST`, `ILLICO_SMTP_PORT` | Serveur de mail | `localhost`, `1025` |
| `SENTRY_DSN` | Suivi des erreurs ; vide, Sentry est désactivé | vide |
| `ILLICO_ENVIRONNEMENT` | Nom de l'environnement dans Sentry | `developpement` |
| `SPRING_PROFILES_ACTIVE` | `dev` crée les comptes de démonstration (gestionnaire, administrateur, responsable du Clos Fleuri) | aucun |
| `ILLICO_IMPORT_DOSSIER` | Dossier d'échange où l'éditeur dépose l'export du patrimoine | `./echanges/import` |
| `ILLICO_IMPORT_HORAIRE` | Horaire de l'import nocturne, au format cron de Spring, heure de Paris | `0 0 2 * * *` (2 h) |
| `ILLICO_IMPORT_ALERTE` | Destinataire des alertes quand un import ne modifie rien | `exploitation@logis-estuaire.fr` |
| `ILLICO_AUDIT_CONSERVATION` | Durée de conservation du journal d'audit, au format ISO 8601 ; au moins six mois (ADR-0008) | `P1Y` (un an) |
| `ILLICO_AUDIT_HORAIRE_PURGE` | Horaire de la purge du journal d'audit, au format cron de Spring, heure de Paris | `0 0 3 * * *` (3 h) |
| `ILLICO_ADRESSE_PUBLIQUE` | Adresse à laquelle les utilisateurs ouvrent Illico : base des liens d'activation envoyés par mail | `http://localhost:8000` |

L'import du patrimoine, son format et ses règles sont décrits dans [import-patrimoine.md](import-patrimoine.md). En conteneurs, le dossier `donnees-de-test/import` est monté en lecture seule comme dossier d'échange : il contient le fichier de test qui sert de plan de repli tant que l'éditeur n'a pas livré son export.

**Les secrets ne sont jamais écrits dans le code ni commités** : ils passent par les variables d'environnement ou les secrets GitHub (`SONAR_TOKEN`). Le fichier `.env` est ignoré par Git. Le mot de passe `illico_dev` ne sert qu'au développement.

## 9. Exploitation

- **Santé** : `GET /actuator/health` (état de l'API et de la base). Métriques : `/actuator/metrics`.
- **Erreurs** : envoyées à Sentry quand `SENTRY_DSN` est défini, sans donnée personnelle (`send-default-pii: false`, filtre `FiltreDonneesSensiblesSentry`).
- **Journal de sécurité** : connexions réussies et refusées, verrouillages, en base (table des événements de sécurité, ADR-0005).
- **Sauvegarde** : le volume `postgres-data` contient toutes les données ; `pg_dump` suffit à le sauvegarder.

## 10. Conventions de travail

- **Langue** : le code métier, les tests, les commits et la documentation sont en français, avec les mots du langage omniprésent.
- **Branches** : `feat/US-xx-…` pour une user story, `fix/…`, `docs/…`, `refactor/…` ; jamais de travail direct sur `main`.
- **Commits** : [Conventional Commits 1.0](https://www.conventionalcommits.org/fr/v1.0.0/), au format `<type>(<portée>): <description>` :
  - **type** en minuscules : `feat` (fonctionnalité), `fix` (correction), `docs`, `refactor`, `test`, `build` (construction, Docker, dépendances), `ci` (pipeline), `chore` (le reste), `perf`, `style` ;
  - **portée** facultative : la partie du code concernée, un module ou bounded context (`demandes`, `securite`, `exploitation`, `patrimoine`…) ou une zone transverse (`architecture`, `docker`) ; jamais un numéro de ticket ;
  - **description** : un verbe au présent (« ajoute », « corrige »), en minuscules, sans point final, 72 caractères au plus ;
  - **pied** : `Closes #<numéro>` pour la user story ; un changement incompatible se marque par `!` après la portée.

  Exemples : `feat(demandes): ajoute la fiche d'une demande avec ses interventions ordonnées`, `refactor(securite): extrait le value object IdentifiantNormalise`, `build(docker): conteneurise l'API et l'application`.
- **Pull requests** : une par user story, et un seul type par pull request. Le **titre** suit la même règle que les commits, car la fusion en « squash » en fait le message du commit sur `main`. La description contient `Closes #<numéro>` et la checklist de la définition de terminé ; la pull request n'est fusionnée qu'avec un pipeline au vert.
- **Formatage** : `.editorconfig` à la racine et dans `frontend/` ; l'IDE l'applique automatiquement.
- **Décisions** : toute décision structurante fait l'objet d'une ADR, à partir de `docs/adr/modele.md`.

## 11. Dépannage

| Problème | Solution |
| --- | --- |
| `./mvnw verify` échoue sur les tests d'intégration | Docker doit être lancé : Testcontainers démarre une base PostgreSQL |
| L'API ne démarre pas : erreur Flyway ou de validation du schéma | Une migration a été modifiée après avoir été appliquée. En développement : `docker compose down -v` pour repartir d'une base vide |
| La connexion échoue sur http://localhost:8000 | Le cookie de session est `Secure` : utiliser `localhost`, pas une adresse IP. Vérifier dans `docker compose logs api` que l'API a démarré |
| Le code de vérification est refusé | L'heure du téléphone doit être réglée automatiquement ; le code change toutes les 30 secondes |
| Le port 5432, 8000 ou 8025 est déjà pris | Arrêter le service qui l'occupe, ou changer le port publié dans `docker-compose.yml` |
| SonarQube ne démarre pas sous Linux | `sudo sysctl -w vm.max_map_count=524288` |
