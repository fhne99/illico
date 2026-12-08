# Illico – Modélisation DDD du domaine métier

7 décembre 2026 · Honorine Faure

Ce document modélise le domaine d'Illico selon le Domain-Driven Design. La décision de suivre cette démarche est consignée dans l'[ADR-0007](../adr/0007-modelisation-ddd-et-bounded-contexts.md).

## 1. Langage omniprésent

Ce glossaire fixe le sens de chaque terme métier : il est utilisé tel quel dans les échanges avec le bailleur, dans les user stories et dans le code (noms de classes, de méthodes et de tables). Il évolue avec la compréhension du domaine.

| Terme | Définition | Dans le code |
| --- | --- | --- |
| Bailleur | Organisme propriétaire des logements, ici Logis de l'Estuaire | (contexte de l'application) |
| Résidence | Ensemble d'immeubles géré par le bailleur, avec un responsable de résidence | `Residence` |
| Logement | Appartement ou maison occupé par un locataire au titre d'un bail | `Logement` |
| Partie commune | Espace partagé d'une résidence : hall, ascenseur, escalier, parking, extérieurs | `PartieCommune` |
| Locataire | Personne titulaire d'un bail, avec ou sans compte en ligne | `Locataire` |
| Demande | Signalement d'un problème dans un logement ou une partie commune, suivi jusqu'à sa résolution complète | `Demande` |
| Canal | Moyen par lequel la demande est arrivée : application, téléphone, accueil, responsable de résidence | `Canal` |
| Saisie pour le compte | Création d'une demande par un agent, à la place d'un locataire qui appelle ou se déplace | `Demande.saisirPourLeCompte` |
| Catégorie | Nature du problème : plomberie, chauffage, électricité, menuiserie… | `Categorie` |
| Urgence | Niveau de gravité d'une demande, qui détermine son délai d'intervention | `Urgence` |
| Délai d'intervention | Temps maximal entre la qualification et la résolution, selon l'urgence | `Echeance` |
| Qualification | Vérification d'une demande par un gestionnaire : correction de la catégorie, de l'urgence, regroupement des doublons | `Demande.qualifier` |
| Doublon | Demande qui signale le même problème qu'une autre, regroupée avec elle | `Demande.regrouperAvec` |
| Intervention | Étape de travaux confiée à un corps de métier, au sein d'une demande | `Intervention` |
| Corps de métier | Spécialité d'une intervention : plombier, plaquiste, peintre, électricien… | `CorpsDeMetier` |
| Interventions en chaîne | Suite ordonnée d'interventions d'une même demande ; une intervention ne se planifie que lorsque la précédente est terminée | `Demande.ajouterIntervention` |
| Intervenant | Celui qui réalise l'intervention : la régie ou une entreprise prestataire | `Intervenant` |
| Régie | Techniciens salariés du bailleur | `Regie` |
| Prestataire | Entreprise extérieure sous contrat avec le bailleur | `Prestataire` |
| Rappel promis | Engagement d'un agent à rappeler un locataire avant une échéance | `Rappel` |
| Rapport d'intervention | Compte rendu des travaux, signé par le locataire, qui prouve le passage | `RapportIntervention` |
| Absence | Locataire absent au rendez-vous : l'intervention est à reprogrammer | `Intervention.signalerAbsence` |
| Clôture | Fin d'une demande, possible seulement quand toutes ses interventions sont terminées | `Demande.cloturer` |

## 2. Sous-domaines

Le domaine cœur d'Illico est le suivi des demandes jusqu'à leur résolution complète : c'est ce qui le distingue d'un simple formulaire de contact ou d'une GMAO du marché, et c'est là que la modélisation DDD est la plus poussée.

| Sous-domaine | Type | Pourquoi | Investissement |
| --- | --- | --- | --- |
| Suivi des demandes et des interventions | **Core domain** | Raison d'être d'Illico : saisie multicanal, interventions en chaîne, délais selon l'urgence, rappels tenus. Aucune solution du marché ne le couvre (étude comparative du cadrage) | DDD complet : agrégats, value objects, patterns |
| Patrimoine (résidences, logements, locataires) | **Supporting subdomain** | Indispensable aux demandes, mais sans valeur différenciante : ses données viennent du logiciel de gestion locative | Modèle simple, alimenté par l'import |
| Notifications aux locataires | **Supporting subdomain** | Nécessaire pour informer, mais le contenu métier est simple | Événements du domaine et adaptateur d'envoi |
| Identité et accès | **Generic subdomain** | Authentification, rôles, sessions : un besoin standard, résolu par des pratiques reconnues (Spring Security, TOTP) | Solutions éprouvées, pas de modélisation métier particulière |
| Suivi des erreurs | **Generic subdomain** | Besoin technique commun à toute application | Service externe (Sentry, ADR-0006) |

Conséquence pour le planning : la priorité va au domaine cœur. C'est ce qui justifie de développer la tranche « demande et interventions » avant l'import du référentiel.

## 3. Bounded contexts et context map

Illico est découpé en quatre bounded contexts, chacun avec son propre modèle et son propre module dans le code ; le contexte Demandes, cœur du domaine, ne dépend d'aucun format extérieur.

![Context map d'Illico : le progiciel de gestion locative alimente le Patrimoine au travers d'une couche anticorruption ; le Patrimoine et Identité et accès fournissent le contexte Demandes et interventions, qui publie des événements écoutés par Notifications.](ddd-context-map.svg)

| Bounded context | Type | Module du code | Responsabilité |
| --- | --- | --- | --- |
| Demandes et interventions | Core | `demandes` | Cycle de vie d'une demande, de la saisie à la clôture |
| Patrimoine | Supporting | `patrimoine` | Résidences, logements, parties communes, locataires |
| Notifications | Supporting | `notifications` | Informer le locataire selon sa préférence de contact |
| Identité et accès | Generic | `securite` | Comptes, connexion forte, rôles, journal de sécurité |

### Les relations (patterns de context map)

- **Patrimoine → Demandes : Customer / Supplier.** Le Patrimoine fournit les logements et locataires ; le contexte Demandes ne conserve que leurs identifiants et les informations utiles à l'intervention (adresse, accès), sans dépendre du modèle complet.
- **Gestion locative → Patrimoine : Anticorruption Layer.** Le progiciel de l'éditeur est un système externe, de type legacy, dont le format peut changer. La couche anticorruption lit son export CSV, le valide et le traduit dans le langage d'Illico. Un changement de format n'affecte que cette couche (risque R2 du registre des risques).
- **Demandes → Notifications : événements.** Le contexte Demandes publie des événements (« statut changé ») sans connaître ceux qui les reçoivent ; le contexte Notifications les écoute (pattern Observer).
- **Identité et accès → tous : Shared Kernel minimal.** Seuls l'identifiant de l'utilisateur connecté et son rôle sont partagés ; aucun contexte n'accède aux données d'authentification.
- **Notifications → Service de mail : adaptateur.** L'envoi passe par une interface du domaine, implémentée par un adaptateur SMTP (ADR-0002).

Ce découpage est vérifié par les tests d'architecture : aucun cycle entre modules, et un domaine indépendant de la technique (ADR-0001).

## 4. Modèle tactique du contexte Demandes et interventions

Le modèle s'organise autour d'un agrégat principal, `Demande`, dont la racine garantit les règles métier : on ne clôture pas une demande tant qu'une intervention reste ouverte, et on ne planifie une intervention que lorsque la précédente est terminée.

### Entités

Objets ayant une identité propre, qui évoluent dans le temps.

| Entité | Identité | Ce qui évolue |
| --- | --- | --- |
| Demande | Numéro de demande | Statut, catégorie, urgence après qualification, interventions |
| Intervention | Identifiant, interne à la demande | Statut, créneau, intervenant, rapport |
| Rappel | Identifiant | Fait ou à faire, en retard ou non |
| Intervenant (régie ou prestataire) | Identifiant | Corps de métier, techniciens, délais contractuels |

### Value objects

Objets immuables, définis uniquement par leurs attributs : deux value objects aux mêmes valeurs sont égaux. En Java, ils s'écrivent naturellement sous forme de records, qui garantissent l'immuabilité et l'égalité par valeur.

| Value object | Contenu | Règle portée |
| --- | --- | --- |
| NumeroDemande | Année et numéro séquentiel (ex. 2027-000142) | Format lisible, à donner au téléphone |
| Localisation | Un logement, ou une partie commune d'une résidence | Exactement l'un des deux |
| Canal | Application, téléphone, accueil, responsable de résidence | Valeur parmi une liste fermée |
| Categorie | Plomberie, chauffage, électricité… | Valeur parmi une liste fermée |
| Urgence | Immédiate, urgente, normale | Détermine le calcul de l'échéance |
| Echeance | Date limite de résolution | Calculée, jamais saisie |
| StatutDemande, StatutIntervention | État courant du cycle de vie | Transitions autorisées seulement |
| CorpsDeMetier | Plombier, plaquiste, peintre… | Doit correspondre à l'intervenant |
| Ordre | Position de l'intervention dans la chaîne | Strictement croissant |
| Creneau | Date et plage horaire du rendez-vous | Début avant la fin |
| RapportIntervention | Travaux, photos, signature, horodatage, empreinte | Immuable une fois signé |
| IdentifiantNormalise | Identifiant de connexion (contexte Identité) | Sans espaces ni majuscules : à extraire de l'entité `Utilisateur` existante |

### Agrégats

![Agrégat Demande : la racine Demande contient ses interventions ordonnées, chacune avec au plus un rapport ; le logement, les intervenants et les rappels sont hors de l'agrégat, référencés par identifiant.](ddd-agregat-demande.svg)

Un agrégat est un ensemble d'objets traité comme un tout, dont toutes les modifications passent par sa racine.

| Agrégat | Racine | Contenu | Règles garanties par la racine |
| --- | --- | --- | --- |
| Demande | `Demande` | Interventions ordonnées, chacune avec son rapport ; value objects | Une intervention n'est planifiée qu'après la fin de la précédente ; clôture seulement si toutes les interventions sont terminées ; transitions de statut autorisées uniquement ; l'échéance est recalculée si l'urgence change |
| Rappel | `Rappel` | Échéance, responsable, identifiant de la demande visée | Un rappel en retard est signalé ; il ne se réalise qu'une fois |
| Intervenant | `Intervenant` | Corps de métier, délais contractuels | Un technicien appartient à un seul intervenant |

Pourquoi le rappel est un agrégat distinct : il a son propre responsable et son propre cycle de vie, et un agent peut le marquer comme fait sans modifier la demande. Les références entre agrégats se font par identifiant, jamais par objet : la demande connaît l'identifiant de son logement et de ses intervenants, pas leurs objets.

Le détail des classes de l'agrégat figure dans le [diagramme C4 de niveau 4](c4-niveau-4-agregat-demande.md).

### Service objects

Opérations du domaine qui n'appartiennent naturellement à aucune entité. Comme le précise le cours, chacun n'existe qu'en une seule instance : c'est le comportement par défaut des composants Spring (portée singleton).

| Service | Rôle |
| --- | --- |
| CalculEcheance | Calcule l'échéance d'une demande selon son urgence (pattern Strategy) |
| AffectationIntervention | Vérifie que l'intervenant choisi exerce le corps de métier de l'intervention, puis l'affecte : la règle porte sur deux agrégats |
| DetectionDoublons | Propose les demandes de même résidence et de même catégorie sur 48 heures (US-21, hors périmètre du cours) |

### Repositories et factories

- **Repositories** : un par agrégat, et seulement par agrégat (`DemandeRepository`, `RappelRepository`, `IntervenantRepository`). On ne charge jamais une intervention seule : on charge sa demande.
- **Factories** : `Demande.saisirEnLigne(…)` pour un locataire connecté et `Demande.saisirPourLeCompte(…)` pour un agent, qui garantissent une demande valide dès sa création, avec le bon canal et une échéance calculée.

## 5. Design patterns retenus

Chaque pattern répond à un problème concret du domaine ; aucun n'est ajouté pour lui-même. Chacun fera l'objet d'une fiche dans `docs/patterns/` (nom, problème, solution, conséquences) et sera couvert par des tests.

| Pattern | Famille | Problème dans Illico | Solution | Où dans le code |
| --- | --- | --- | --- | --- |
| State | Comportement | Une demande n'accepte pas les mêmes actions selon son statut : on ne clôture pas une demande nouvelle, on ne qualifie pas une demande close. Des `if` sur le statut se répéteraient dans chaque méthode. | Chaque statut est un objet qui sait quelles transitions il autorise ; la demande délègue à son état courant. | `StatutDemande` et ses états : nouvelle, qualifiée, planifiée, en cours, terminée, close |
| Strategy | Comportement | Le délai d'intervention dépend de l'urgence (24 h, 72 h, 15 jours ouvrés) et pourra changer selon le contrat d'entretien. | Une interface `RegleEcheance`, une implémentation par urgence, choisie par `CalculEcheance`. Ajouter une règle ne modifie pas le code existant (principe ouvert/fermé). | `domain/echeance` |
| Observer | Comportement | Quand le statut d'une demande change, le locataire doit être prévenu, mais le domaine ne doit pas dépendre du mail. | La demande publie un événement du domaine (`StatutDemandeChange`) ; le contexte Notifications l'écoute. Spring fournit le mécanisme de publication. | `demandes/domain/StatutDemandeChange`, `notifications/application` |
| Adapter | Structure | Le service de mail (SMTP, Mailpit en développement) a sa propre interface technique. | Le domaine définit `Notificateur` ; un adaptateur l'implémente avec le client mail (ADR-0002). | `notifications/infrastructure/NotificateurMail` |
| Factory | Création | Une demande doit être valide dès sa création : canal cohérent, échéance calculée, statut initial. | Méthodes de fabrique nommées selon le langage métier, constructeur privé. Déjà appliqué à `Utilisateur.creer`. | `Demande.saisirEnLigne`, `Demande.saisirPourLeCompte` |

### Patterns fournis par le framework

Ces patterns ne sont pas écrits à la main, mais leur présence est assumée et expliquée :

- **Injection de dépendances** : Spring construit les objets et injecte leurs dépendances par le constructeur ; c'est ce qui rend l'inversion de dépendances (ADR-0002) et les tests possibles.
- **Singleton** : les services Spring ont une seule instance par application, conformément à la définition des service objects.
- **Chain of Responsibility** : la chaîne de filtres de Spring Security (CSRF, session, authentification) déjà configurée pour la connexion.
- **Proxy** : `@Transactional` encapsule les services d'application dans un proxy qui ouvre et valide la transaction.

### Principes SOLID mobilisés

- **Responsabilité unique** : un service d'application par cas d'utilisation (`SaisirDemande`, `QualifierDemande`, `PlanifierIntervention`).
- **Ouvert/fermé** : la Strategy des échéances et les états du State s'étendent sans modifier l'existant.
- **Inversion des dépendances** : le domaine définit les interfaces (`Notificateur`, repositories), l'infrastructure les implémente.

## 6. Conséquences sur le code et prochaines étapes

### Ce que ce modèle change dans le dépôt

- **Nouveaux modules** `demandes`, `patrimoine` et `notifications`, chacun découpé en `api`, `application`, `domain`, `infrastructure`, comme le module `securite` existant (ADR-0001).
- **Nouvelles règles ArchUnit** : le module `demandes` ne dépend ni de `notifications` ni de l'infrastructure d'un autre module ; les autres modules n'accèdent qu'aux identifiants exposés par `patrimoine`.
- **Un repository par agrégat**, et aucun repository pour `Intervention`.
- **ADR-0007** : consigne le choix de la modélisation DDD et du découpage en bounded contexts.
- **Refactoring** : extraire `IdentifiantNormalise` de l'entité `Utilisateur`, ce qui retire une règle de normalisation de l'entité et la rend testable seule.

### Ordre de réalisation

Le domaine est développé en TDD, avant toute couche technique : les règles de l'agrégat se testent sans base de données ni Spring, ce qui donne des tests rapides en bas de la pyramide.

| Période | Livrable |
| --- | --- |
| 7 au 13 décembre | Ce document, diagrammes C4 des quatre niveaux, ADR-0007 |
| 14 au 20 décembre | Agrégat `Demande`, value objects, State et Factory, en TDD ; données de démonstration |
| 21 décembre au 3 janvier | Tranche « saisir une demande et planifier les interventions » de bout en bout : Strategy, API, écrans, tests d'accessibilité |
| 4 au 10 janvier | Observer et notification par mail (Adapter), Dockerfile, manuels technique et utilisateur |
| 11 au 15 janvier | Marge, fiches patterns, préparation de l'oral |

Ce qui reste hors périmètre pour le cours : l'import du patrimoine (la couche anticorruption est conçue ici mais développée plus tard), les rapports signés, la détection des doublons et les rappels promis.
