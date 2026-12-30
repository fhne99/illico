# Illico – Modélisation DDD du domaine métier

7 décembre 2026 · Honorine Faure

Ce document modélise le domaine d'Illico selon le Domain-Driven Design. La décision de suivre cette démarche est consignée dans l'[ADR-0007](../adr/0007-modelisation-ddd-et-bounded-contexts.md).

Il suit le cycle du DDD : **explorer** le métier avec des ateliers (partie 0), **découper** le domaine et définir les frontières entre contextes (DDD stratégique, parties 1 à 3), puis **concevoir** le code du domaine cœur (DDD tactique, parties 4 et 5).

## 0. Exploration du domaine (DDD exploratoire)

Les trois ateliers portent sur le même scénario fil rouge, tiré d'une situation réelle : une locataire âgée, qui n'utilise pas d'application, constate une tache au plafond. Une fuite chez le voisin du dessus demande deux corps de métier dans l'ordre : le plombier, puis le plaquiste.

> **Conditions de réalisation.** Le commanditaire est fictif : les ateliers ont été menés à partir de témoignages de locataires (appels au gestionnaire, rappels promis non tenus, interventions qui s'enchaînent mal) et d'un dégât des eaux vécu. Ils sont à rejouer avec un gestionnaire et un responsable de résidence du bailleur ; les questions ouvertes (hot spots et questions en suspens, en rouge) sont préparées pour cette rencontre.

### Event Storming

Objectif : comprendre le processus de bout en bout et faire apparaître les questions oubliées, avant toute conception. L'atelier est mené au niveau **conception logicielle**, le troisième niveau de la méthode (après la vue d'ensemble et la modélisation du processus). Chaque commande (bleu), décidée par un acteur (petit post-it jaune), est reçue par un **agrégat** (grand post-it jaune pâle) qui vérifie les règles et produit un événement (orange, au passé). Les policies (violet) disent ce qui doit suivre, les read models (vert) ce dont l'acteur a besoin pour décider, les systèmes externes (rose) ce qui échappe à Illico. Les points chauds (rouge) sont les questions sans réponse.

![Event Storming du scénario du plafond : commandes, agrégats Demande et Rappel, événements, policies, read models, service de mail, deux chemins alternatifs et six hot spots.](atelier-event-storming.svg)

Ce que l'atelier a apporté au modèle :

- **Les agrégats apparaissent d'eux-mêmes** : toutes les commandes du cycle de vie (qualifier, ajouter, planifier, démarrer, terminer, signaler une absence, clôturer) arrivent sur le même post-it, **Demande**. C'est la racine de l'agrégat de la partie 4. « Promettre un rappel » arrive ailleurs, sur **Rappel** : d'où le choix d'en faire un agrégat distinct.
- **Les événements deviennent le cycle de vie** de la demande (pattern State, partie 5) et les événements du domaine publiés vers les notifications.
- **Les policies révèlent des règles** : « s'il reste une intervention, la planifier » et « une absence remet l'intervention à planifier » sont aujourd'hui garanties par l'agrégat.
- **Les frontières apparaissent** : prévenir le locataire passe par un système externe, le service de mail, au travers du contexte Notifications.
- **Deux entrées mènent au même événement « Demande saisie »** : la commande « Saisir pour le compte » du gestionnaire, quand la locataire appelle, et la commande « Signaler en ligne » de la locataire elle-même. Mme Lemoine, sans application, passe par la première : son appel est un événement du métier, hors d'Illico. D'où l'importance de la saisie pour le compte (US-11) à côté du signalement en ligne (US-10).
- **Deux chemins alternatifs** se greffent sur le scénario : le gestionnaire qui promet de rappeler, quand il ne peut pas traiter l'appel tout de suite, et la locataire absente au rendez-vous, à la place du démarrage de l'intervention. Chacun est collé sous l'élément d'où il part, comme sur un mur d'atelier. La frise chronologique, elle, est repliée sur plusieurs lignes pour tenir sur une page : elle se lit de gauche à droite, puis ligne après ligne.
- **Six hot spots** (points chauds) sont à trancher avec le bailleur. Celui des jours fériés est tranché (voir l'Example Mapping de US-24) ; celui de la confirmation de la résolution est noté dans US-18.

### Domain Storytelling

Objectif : raconter, avec les mots du métier, comment une demande est traitée, pour fixer le vocabulaire et repérer les objets métier. Le cours en donne le déroulement (réunir métier et technique, définir le scope, raconter, dessiner, découper en bounded contexts) et le langage : l'acteur (la personne qui agit), le work object (ce sur quoi porte l'action), l'activité et son numéro de séquence.

- **Scope** : le traitement d'une demande, du signalement à la clôture, c'est-à-dire le core domain. Les comptes, l'import du référentiel et le pilotage sont hors scope.
- **Règles appliquées** : chaque acteur n'est dessiné qu'une fois ; un work object est redessiné à chaque activité qui porte sur lui ; pas de conditionnel, donc un récit pour le cas nominal et un autre pour l'absence au rendez-vous.
- **Langage du métier seulement** : le logiciel n'apparaît pas dans les récits. Ils décrivent ce que font les personnes ; c'est le modèle, ensuite, qui décide de ce qu'Illico automatise.

![Domain Storytelling, récit 1 : Mme Lemoine signale une tache au plafond à M. Bernard, son gestionnaire, qui enregistre, qualifie, ajoute deux interventions, les planifie l'une après l'autre avec le plombier puis le plaquiste, envoie les avis de passage et clôture la demande.](atelier-domain-storytelling-1-plafond.svg)

![Domain Storytelling, récit 2 : le plombier trouve porte close et signale l'absence ; M. Bernard propose un nouveau créneau à Mme Lemoine, replanifie l'intervention et envoie un nouvel avis de passage.](atelier-domain-storytelling-2-absence.svg)

Ce que les récits ont apporté au modèle :

- **Les work objects sont les objets du modèle** : la demande, l'intervention, le créneau et l'avis de passage deviennent l'agrégat `Demande`, son entité `Intervention`, le value object `Creneau` et une notification du contexte Notifications.
- **La saisie pour le compte est un cas à part entière** (récit 1, phrases 1 et 2) : la locataire signale par téléphone, c'est le gestionnaire qui enregistre. D'où la fabrique `Demande.saisirPourLeCompte` et le value object `Canal`.
- **Une intervention n'existe qu'au sein de sa demande** (phrases 4, 5 et 8) : le gestionnaire ajoute les interventions à la demande, puis les planifie l'une après l'autre. Dans le code, il passe donc par la demande (`demande.planifier(...)`) : c'est le rôle de la racine d'agrégat.
- **L'absence ne crée pas une nouvelle intervention** (récit 2) : c'est la même intervention du plombier qui est replanifiée. Dans le modèle, l'absence remet l'intervention « à planifier » (`signalerAbsence`).
- **L'envoi de l'avis de passage revient à chaque planification** (récit 1, phrases 6 et 9 ; récit 2, phrases 2 et 6) : c'est la policy « prévenir le locataire du rendez-vous » de l'Event Storming, qu'Illico automatise.
- **Découper en bounded contexts**, la dernière étape du cours, est traité avec la revue du DDD stratégique (parties 2 et 3).

### Example Mapping

Objectif : préciser une user story par des exemples concrets avant de la terminer. Le cours en donne le déroulement : écrire la story, ses règles déjà connues (ses critères d'acceptation), un ou plusieurs exemples par règle écrits en Given / When / Then, et noter les questions en suspens au fil de l'eau.

L'atelier porte sur **deux petites user stories**, comme le cours le permet : US-24 Délais selon l'urgence et US-30 Gestion de l'absence du locataire (3 points chacune). Elles suivent les deux récits du Domain Storytelling (une demande qualifiée urgente, une locataire absente) et ne sont pas encore terminées : l'atelier joue donc son vrai rôle, préciser avant de finir le développement.

![Example Mapping de US-24 : trois règles, huit exemples en Given / When / Then et quatre questions en suspens.](atelier-example-mapping-us24.svg)

![Example Mapping de US-30 : trois règles, six exemples en Given / When / Then et quatre questions en suspens.](atelier-example-mapping-us30.svg)

Ce que l'atelier a apporté :

- **Une règle implicite devenue explicite** (US-24) : le délai court à partir de la qualification, et une requalification sans changement d'urgence ne déplace pas l'échéance. Le modèle l'appliquait déjà ; c'est maintenant une règle écrite de la story.
- **Deux écarts de vocabulaire entre le backlog et le modèle**, que l'atelier a fait apparaître : « 30 jours » contre « 15 jours ouvrés » pour une demande courante (US-24), et « à reprogrammer » contre « à planifier » pour une intervention manquée (US-30). Le langage omniprésent impose un seul terme, partagé par le métier et le code. Le premier est tranché (voir ci-dessous) ; le second reste en suspens.
- **Des stories de bonne taille** : trois règles chacune, deux à trois exemples par règle. Le cours conseille de redécouper au-delà.
- **Des exemples prêts à devenir des tests** : chaque exemple vert deviendra un test automatisé, nommé d'après lui, quand la story sera terminée (sprint 3 pour US-24, sprint 4 pour US-30), puis un scénario du cahier de recettes.

Les questions en suspens sont à trancher avec le Product Owner avant de terminer chaque story :

| Story | Question | Origine | Décision |
| --- | --- | --- | --- |
| US-24 | Demande courante : 30 jours ou 15 jours ouvrés ? | Écart entre le critère de la story et le modèle | **Tranchée le 9 décembre 2026 : 30 jours.** Tous les délais se comptent en jours calendaires. Valeurs par défaut : 24 h (immédiate), 72 h (urgente), 30 jours (normale) |
| US-24 | Les jours fériés comptent-ils dans les délais ? | Point chaud de l'Event Storming | **Tranchée par la décision précédente** : en jours calendaires, week-ends et jours fériés comptent |
| US-24 | Si un délai change, les demandes en cours gardent-elles leur échéance ? | Exemple du changement de délai | En suspens |
| US-24 | Une demande en retard, encore non qualifiée, est-elle en alerte ? | Exemple de l'alerte | En suspens |
| US-30 | « À reprogrammer » ou « à planifier » : quel terme unique ? | Écart entre le critère de la story et le modèle | En suspens |
| US-30 | Le déplacement inutile est-il facturé au locataire ? | Point chaud de l'Event Storming | En suspens |
| US-30 | Comment le gestionnaire est-il alerté : dans Illico, par e-mail, les deux ? | Exemple de l'alerte | En suspens |
| US-30 | Le locataire est-il prévenu que son absence a été constatée ? | Récit 2 du Domain Storytelling | En suspens |
| US-22, US-24 | Toutes les interventions d'une demande ont-elles la même urgence ? | Revue de l'application, 29 décembre 2026 : la fuite est urgente, le placo et la peinture peuvent attendre | **Tranchée le 29 décembre 2026 : non.** Chaque intervention a sa propre urgence et sa propre échéance ; la demande affiche l'échéance la plus proche de ses interventions non terminées. Les délais restent comptés en jours calendaires (les urgences relèvent de l'astreinte, qui intervient aussi les jours fériés) |

Les décisions sur les délais ne changent pas le code tout de suite : le code applique encore 15 jours ouvrés pour l'urgence normale, et une seule urgence par demande. Il sera mis en conformité quand US-24 sera terminée, au sprint 3, avec les exemples de l'Example Mapping comme tests ; on ne rouvre pas une story hors de son sprint.

## 1. Langage omniprésent

Le langage omniprésent (*ubiquitous language*) est le langage partagé par les experts métier et l'équipe technique : les mêmes mots, avec le même sens, dans les échanges avec le bailleur, dans les user stories et dans le code (noms de classes, de méthodes, de tables). Un terme n'a de sens que dans son bounded context : le glossaire est donc organisé **par bounded context**. Il évolue avec la compréhension du domaine.

**Hypothèse d'organisation du bailleur.** Logis de l'Estuaire a des gestionnaires de secteur pour toutes ses résidences, et des responsables de résidence seulement dans les plus grandes. Il n'a pas de centre de relation client. Un locataire peut signaler un problème de trois façons : en saisissant lui-même sa demande en ligne (canal application, US-10), en appelant son gestionnaire ou en passant le voir en agence (saisie pour le compte, US-11), ou en prévenant son responsable de résidence quand il y en a un. Un centre d'appels, présent chez certains bailleurs, serait une évolution (un rôle supplémentaire, qui saisit sans qualifier).

### Un même mot, un sens par contexte

Ces termes apparaissent dans plusieurs contextes, avec un sens et un modèle différents. Chaque contexte ne garde que ce dont il a besoin, et ne connaît les objets des autres que par leur identifiant.

| Terme | Patrimoine | Prestataires | Traitement des demandes | Preuve d'intervention | Notifications | Identité et accès |
| --- | --- | --- | --- | --- | --- | --- |
| Locataire | Le titulaire d'un bail, avec ses coordonnées, importé du logiciel de gestion locative | — | La personne concernée par une demande, retrouvée par le logement | Celui qui signe le compte rendu | Le destinataire d'un message, avec sa préférence de contact | Un compte au rôle `LOCATAIRE`, s'il en a un (Mme Lemoine n'en a pas) |
| Logement | L'objet complet : adresse, étage, résidence, bail en cours | — | Un identifiant (`LogementId`) dans la localisation de la demande | L'adresse imprimée sur le rapport | — | — |
| Intervenant | — | La fiche complète : entreprise, contrat, corps de métier, techniciens | Un identifiant (`IntervenantId`) sur l'intervention planifiée | L'entreprise et le technicien qui ont réalisé les travaux | Le nom annoncé dans l'avis de passage | Des comptes au rôle `TECHNICIEN`, rattachés à leur entreprise |
| Intervention | — | — | Une étape de travaux d'une demande, avec son ordre, son statut et son créneau | Les travaux dont on prouve la réalisation | Un rendez-vous à annoncer | — |

### Traitement des demandes (core domain)

| Terme | Définition | Dans le code |
| --- | --- | --- |
| Demande | Signalement d'un problème dans un logement ou une partie commune, suivi jusqu'à sa résolution complète | `Demande` |
| Numéro de demande | Identifiant lisible d'une demande, par année : 2027-000142 | `NumeroDemande` |
| Signalement | Ce que le locataire décrit : où, quoi, et la catégorie et l'urgence qu'il estime | `Signalement` |
| Localisation | Le logement, ou la partie commune d'une résidence, où se trouve le problème | `Localisation` |
| Canal | Moyen par lequel la demande est arrivée : en ligne, téléphone, passage en agence, responsable de résidence | `Canal` |
| Saisie en ligne | Création d'une demande par le locataire lui-même | `Demande.saisirEnLigne` |
| Saisie pour le compte | Création d'une demande par un gestionnaire, ou par un responsable de résidence pour un locataire de sa résidence, à la place d'un locataire qui appelle ou se déplace | `Demande.saisirPourLeCompte` |
| Catégorie | Nature du problème : plomberie, chauffage, électricité, menuiserie… | `Categorie` |
| Qualification | Vérification d'une demande par un gestionnaire : il confirme ou corrige la catégorie et l'urgence | `Demande.qualifier` |
| Urgence | Niveau de gravité : immédiate, urgente, normale. Elle fixe le délai. Décidé le 29 décembre 2026 : chaque intervention a sa propre urgence (la mise en sécurité est urgente, la remise en état peut attendre) | `Urgence`, portée par la demande jusqu'à US-24 |
| Délai | Durée accordée selon l'urgence : 24 h, 72 h, 30 jours, comptés en jours calendaires | `RegleEcheance` |
| Échéance | Date limite : la qualification plus le délai. À ne pas confondre avec le délai, qui est une durée. Chaque intervention a la sienne ; celle de la demande est la plus proche des interventions non terminées | `Echeance` |
| En retard | Se dit d'une demande non close dont l'échéance est dépassée | `DemandeResume.enRetard` |
| Doublon | Demande qui signale le même problème qu'une autre, regroupée avec elle | À venir (US-21) |
| Intervention | Étape de travaux confiée à un corps de métier, au sein d'une demande | `Intervention` |
| Corps de métier | Spécialité d'une intervention : plombier, plaquiste, peintre, électricien… | `CorpsDeMetier` |
| Interventions en chaîne | Suite ordonnée d'interventions d'une même demande ; une intervention ne se planifie que lorsque la précédente est terminée | `Demande.ajouterIntervention` |
| Intervention courante | La première intervention non terminée : la seule que l'on peut planifier ou réaliser | `Demande.planifier`, `demarrerIntervention` |
| Créneau | Plage horaire du rendez-vous : un début et une fin | `Creneau` |
| Absence | Locataire absent au rendez-vous : l'intervention est à replanifier | `Demande.signalerAbsence` |
| Clôture | Fin d'une demande, possible seulement quand toutes ses interventions sont terminées | `Demande.cloturer` |
| Rappel promis | Engagement d'un gestionnaire à rappeler un locataire à une heure donnée | À venir (US-25) |

### Preuve d'intervention

| Terme | Définition | Dans le code |
| --- | --- | --- |
| Compte rendu | Ce que le technicien a constaté et fait, saisi à la fin de l'intervention | À venir (US-28) |
| Signature | Accord du locataire sur le compte rendu, recueilli sur le téléphone du technicien | À venir (US-29) |
| Rapport d'intervention | Document PDF qui réunit le compte rendu et la signature. Une fois signé, il ne se modifie plus : c'est la preuve du passage | À venir (US-31) |

### Patrimoine

| Terme | Définition | Dans le code |
| --- | --- | --- |
| Bailleur | Organisme propriétaire des logements, ici Logis de l'Estuaire | (contexte de l'application) |
| Résidence | Ensemble d'immeubles géré par le bailleur, parfois avec un responsable de résidence | `Residence` |
| Logement | Appartement ou maison occupé par un locataire au titre d'un bail | `Logement`, `TypeLogement`, `Emplacement` |
| Partie commune | Espace partagé d'une résidence : hall, ascenseur, escalier, parking, extérieurs | Nommée à la saisie de la demande ; absente de l'export de gestion locative |
| Locataire | Personne titulaire d'un bail ; il est « en place » ou « parti », et un locataire parti reste lié à ses anciennes demandes | `Locataire`, `StatutLocataire`, `Coordonnees` |
| Code | Identifiant attribué par le logiciel de gestion locative : il relie Illico à sa source | `CodeExterne` |
| Import | Reprise chaque nuit des logements et des locataires depuis le logiciel de gestion locative, qui en reste la source. Tout ou rien : refusé au-delà de 5 % de lignes en anomalie | `ImportPatrimoineService`, `DecisionImport` |
| Rapport d'import | Ce qu'un import a fait : lignes créées, mises à jour, rejetées, et pourquoi | `RapportImport` |

### Prestataires

| Terme | Définition | Dans le code |
| --- | --- | --- |
| Intervenant | Celui qui réalise une intervention : la régie ou une entreprise prestataire | `Intervenant`, `TypeIntervenant` |
| Régie | Techniciens salariés du bailleur ; une seule, créée d'office, jamais désactivée ; elle suit les délais du bailleur | `TypeIntervenant.REGIE` |
| Prestataire | Entreprise extérieure sous contrat avec le bailleur | `TypeIntervenant.PRESTATAIRE` |
| Contrat | Engagement d'un prestataire : corps de métier couverts, délais contractuels par niveau d'urgence. Sa fin désactive l'entreprise et les comptes de ses techniciens | `DelaisContractuels`, `desactiver()`, `IntervenantDesactive` |
| Technicien | Personne de la régie ou d'un prestataire qui se rend sur place ; rattachée à un seul intervenant, identifiée par son adresse professionnelle | `Technicien` |
| Corps de métier | Spécialité exercée par un intervenant ; même liste de codes que dans Traitement des demandes, mais propre au contexte | `CorpsDeMetier` (prestataires) |

### Notifications

| Terme | Définition | Dans le code |
| --- | --- | --- |
| Destinataire | Personne à prévenir, avec sa préférence de contact | À venir (US-15) |
| Préférence de contact | Canal choisi par le locataire pour être prévenu : e-mail, SMS, courrier | À venir (US-15) |
| Avis de passage | Message qui annonce au locataire le rendez-vous d'une intervention | À venir (US-15) |
| Rappel la veille | Message envoyé la veille d'une intervention | À venir (US-16) |

### Identité et accès

| Terme | Définition | Dans le code |
| --- | --- | --- |
| Compte | Accès personnel à Illico : un identifiant, un mot de passe, un rôle | `Utilisateur` |
| Identifiant | Nom de connexion, comparé sans tenir compte des majuscules ni des espaces | `IdentifiantNormalise` |
| Rôle | Ce que le compte a le droit de faire : locataire, gestionnaire, responsable de résidence, technicien, administrateur | `Role` |
| Gestionnaire | Salarié du bailleur, en agence, responsable d'un secteur de plusieurs résidences. Il reçoit les appels, qualifie les demandes, organise et planifie les interventions, clôture. C'est lui qui décide | Rôle `GESTIONNAIRE` |
| Responsable de résidence | Personne présente sur place dans une résidence (le « gardien »). Il constate les problèmes ou les reçoit des locataires et les signale ; il ne qualifie pas et ne planifie pas : il signale, le gestionnaire décide | Rôle `RESPONSABLE_RESIDENCE` |
| Connexion forte | Connexion en deux étapes : le mot de passe, puis un code à usage unique | `ConnexionService` |
| Code à usage unique | Code à six chiffres, renouvelé toutes les 30 secondes, produit par une application d'authentification | `Totp` |
| Verrouillage | Blocage temporaire d'un compte après plusieurs échecs | `Utilisateur.estVerrouille` |
| Journal de sécurité | Trace des connexions réussies et refusées | `JournalSecurite` |
| Journal d'audit | Trace de chaque consultation de données personnelles, de chaque modification d'une demande et de chaque opération sur un compte : auteur, date, action, objet. Conservé un an, jamais modifié | `JournalAudit`, `EntreeAudit`, `ActionAuditee` |
| Lien d'activation | Lien à usage unique, valable 7 jours, par lequel le titulaire d'un nouveau compte choisit son mot de passe et configure son second facteur | `JetonActivation`, `ActivationService` |
| Compte à signaler | Compte actif sans connexion depuis 90 jours, à vérifier par l'administrateur | `Utilisateur.estASignaler` |
| Effacement | Suppression des données d'un locataire dont le bail est terminé, à sa demande (RGPD) ; ses demandes restent, anonymisées | `DroitsDesLocataires.effacer`, `Demande.anonymiser` |
| Cloisonnement | Restriction de ce qu'un compte voit : tout, sa résidence, son entreprise ou son logement. Hors de son périmètre, une demande n'existe pas pour lui | `Perimetre`, `CalculPerimetre`, `DemandesDuPerimetre` |

### Écarts entre le langage et le code

Le langage omniprésent impose que le code porte les mots du métier. Deux écarts restent à corriger, chacun dans la user story qui touche le code concerné :

- **« À replanifier »** : le critère de US-30 dit « à reprogrammer », le modèle « à planifier ». Le terme est à trancher avec le Product Owner avant de terminer US-30 (voir l'Example Mapping).
- **Le demandeur** : une demande ne garde pas qui l'a signalée, seulement sa localisation. US-14 (suivi de ses demandes par le locataire) en aura besoin : à modéliser dans cette story.

Un écart a déjà été corrigé : le canal `ACCUEIL` (« passage à l'accueil, saisi par un agent »), reste d'un « agent d'accueil » qui n'existe pas chez Logis de l'Estuaire, est devenu `AGENCE` dans US-02, avec la migration V4 de la base.

## 2. Sous-domaines

Première étape du DDD stratégique : **découper** le domaine en sous-domaines et décider où mettre l'effort (context distillation). Le découpage part des fonctions du cadrage : chaque fonction principale (FP) ou secondaire (FS) du backlog est rattachée à un sous-domaine, et chaque sous-domaine aura son bounded context (partie 3).

| Sous-domaine | Type | Fonctions du cadrage | Pourquoi ce type | Budget et ressources |
| --- | --- | --- | --- | --- |
| Traitement des demandes | **Core domain** | FP1 Recueillir les demandes, FP2 Coordonner les interventions, la vie des interventions sur le terrain (US-26, US-27, US-30 de FP3) et le suivi par le locataire (US-14, US-17, US-18 de FP4) | La raison d'être d'Illico : saisie multicanal, interventions en chaîne, délais selon l'urgence, rappels tenus. Aucune solution du marché ne le couvre (étude comparative du cadrage). Les interventions en font partie : les ateliers ont montré qu'une intervention n'existe qu'au sein de sa demande | Élevé : développeuse principale du projet, avec un gestionnaire du bailleur comme expert métier |
| Preuve d'intervention | **Supporting subdomain** | FP3 Prouver l'intervention : compte rendu (US-28), signature du locataire (US-29), rapport PDF (US-31) | Son propre langage (compte rendu, signature, preuve) et une règle forte : un rapport signé ne se modifie plus. Important pour le bailleur en cas de litige, mais un document signé et horodaté est un besoin assez standard | Modéré : Thomas (développeur junior), avec relecture |
| Notifications | **Supporting subdomain** | FP4 Informer le locataire : changements de statut (US-15), rappel la veille (US-16), avis de passage | Indispensable pour informer, mais simple : choisir le canal selon la préférence du locataire et envoyer le message | Modéré : Thomas, avec Léa (UX) pour les messages |
| Patrimoine | **Supporting subdomain** | FS2 Administrer le référentiel : import nocturne des logements et des locataires (US-06) | Nécessaire aux demandes, sans valeur différenciante. Les données viennent du logiciel de gestion locative, qui en reste la source : Illico les importe et ne les modifie pas | Modéré : Thomas, avec relecture |
| Prestataires | **Supporting subdomain** | FS2 Administrer le référentiel : entreprises prestataires (US-08) | Une liste administrée dans Illico, qui en est la source : entreprises, contrats, corps de métier, techniciens. Elle sert aussi au cloisonnement par prestataire (US-03) | Modéré : Thomas |
| Identité et accès | **Generic subdomain** | FS1 Sécuriser l'accès et les données (US-01 à US-05), gestion des utilisateurs (US-07) | Un besoin standard, résolu par des pratiques reconnues : authentification forte, rôles, cloisonnement, journal d'audit | Faible : briques existantes (Spring Security, Argon2 de Bouncy Castle), revue de sécurité |

![Context distillation d'Illico : Traitement des demandes dans le core domain, Identité et accès dans le generic subdomain, Patrimoine, Prestataires, Notifications et Preuve d'intervention dans les supporting subdomains.](ddd-context-distillation.svg)

Le schéma reprend la grille du cours : la différenciation métier en abscisse, la complexité du modèle en ordonnée. Le generic subdomain occupe une bande à gauche : ce qui ne différencie pas Illico, quelle que soit sa complexité, est couvert par des briques existantes. Le core domain, complexe et différenciant, est en haut à droite : il reçoit le budget et les meilleures ressources. Les supporting subdomains, entre les deux, reçoivent un budget modéré.

**Hors des sous-domaines : FS3 Exploiter le service.** Le contrôle de santé et les métriques (US-32), l'activation progressive des fonctionnalités (US-33) et le signalement d'un problème (US-34, avec Sentry, ADR-0006) sont des capacités techniques communes à toute l'application. Ils ne relèvent d'aucun métier : ils n'ont ni sous-domaine ni bounded context, et vivent dans le module technique `exploitation`.

**Un écart assumé.** Le calcul des codes TOTP a été écrit dans le projet plutôt que repris d'une bibliothèque, pour en maîtriser et en tester chaque étape (RFC 6238). Dans un projet sans visée pédagogique, une bibliothèque éprouvée serait préférable pour un sous-domaine générique.

## 3. Bounded contexts et context map

Illico est découpé en six bounded contexts, chacun avec son propre modèle et son propre module dans le code ; le contexte Traitement des demandes, cœur du domaine, ne dépend d'aucun format extérieur.

![Context map d'Illico : le progiciel de gestion locative alimente le Patrimoine au travers d'une couche anticorruption ; le Patrimoine, les Prestataires et Identité et accès fournissent le contexte Traitement des demandes, qui publie des événements écoutés par Preuve d'intervention et par Notifications.](ddd-context-map.svg)

| Bounded context | Type | Module du code | Responsabilité |
| --- | --- | --- | --- |
| Traitement des demandes | Core | `demandes` | Cycle de vie d'une demande et de ses interventions, de la saisie à la clôture |
| Preuve d'intervention | Supporting | `preuves` | Compte rendu, signature du locataire, rapport PDF ; un rapport signé ne se modifie plus |
| Patrimoine | Supporting | `patrimoine` | Résidences, logements, parties communes, locataires, importés du logiciel de gestion locative |
| Prestataires | Supporting | `prestataires` | Entreprises, contrats, corps de métier, techniciens |
| Notifications | Supporting | `notifications` | Informer le locataire selon sa préférence de contact |
| Identité et accès | Generic | `securite` | Comptes, connexion forte, rôles, cloisonnement, journaux de sécurité et d'audit |

### Les relations (patterns de context map)

- **Patrimoine → Traitement des demandes : Customer / Supplier.** Le Patrimoine fournit les logements et les locataires ; le contexte Traitement des demandes ne conserve que leurs identifiants et les informations utiles à l'intervention (adresse, accès), sans dépendre du modèle complet. Pour le cloisonnement (US-03), Identité et accès lit le Patrimoine au travers d'un seul service publié, `ConsultationPatrimoine` (Open Host Service) : la liste des logements d'une résidence et le logement d'un locataire.
- **Gestion locative → Patrimoine : Anticorruption Layer.** Le progiciel de l'éditeur est un système externe, de type legacy, dont le format peut changer. La couche anticorruption lit son export CSV, le valide et le traduit dans le langage d'Illico. Un changement de format n'affecte que cette couche (risque R2 du registre des risques).
- **Prestataires → Traitement des demandes : Customer / Supplier.** Les Prestataires fournissent les intervenants ; une intervention ne connaît son intervenant que par son identifiant (`IntervenantId`).
- **Prestataires → Identité et accès : Customer / Supplier.** Chaque compte de technicien est rattaché à son entreprise, ce qui permet le cloisonnement par prestataire (US-03).
- **Traitement des demandes → Preuve d'intervention : événements.** Quand une intervention est terminée, le contexte Traitement des demandes le publie ; Preuve d'intervention prépare alors le compte rendu à signer. Il ne connaît l'intervention que par son identifiant, et ne modifie jamais la demande.
- **Traitement des demandes → Notifications : événements.** Le contexte Traitement des demandes publie des événements (« statut changé ») sans connaître ceux qui les reçoivent ; le contexte Notifications les écoute (pattern Observer).
- **Identité et accès → Traitement des demandes (et les autres contextes) : Customer / Supplier.** Identité et accès fournit l'utilisateur connecté, réduit à son identifiant et à son rôle ; les autres contextes s'appuient sur ce que ce contexte expose, sans partager son modèle ni accéder aux données d'authentification. Ce n'est pas un Shared Kernel : aucune partie du modèle n'est co-détenue.
- **Notifications → Service de mail : adaptateur.** L'envoi passe par une interface du domaine, implémentée par un adaptateur SMTP (ADR-0002).

Ce découpage est vérifié par les tests d'architecture : aucun cycle entre modules, et un domaine indépendant de la technique (ADR-0001).

## 4. Modèle tactique du contexte Traitement des demandes

Le modèle s'organise autour d'un agrégat principal, `Demande`, dont la racine garantit les règles métier : on ne clôture pas une demande tant qu'une intervention reste ouverte, et on ne planifie une intervention que lorsque la précédente est terminée.

### Entités

Objets ayant une identité propre, qui évoluent dans le temps.

| Entité | Identité | Ce qui évolue |
| --- | --- | --- |
| Demande | Numéro de demande | Statut, catégorie, urgence après qualification, interventions |
| Intervention | Identifiant, interne à la demande | Statut, créneau, intervenant ; urgence et échéance à partir de US-24 |
| Rappel (à venir, US-25) | Identifiant | Fait ou à faire, en retard ou non |

L'intervenant (régie ou prestataire) est une entité du contexte Prestataires, le logement une entité du contexte Patrimoine, et le rapport d'intervention appartient au contexte Preuve d'intervention : le contexte Traitement des demandes ne les connaît que par leurs identifiants (`IntervenantId`, `LogementId`), et le rapport ne connaît l'intervention que par le sien.

### Value objects

Objets immuables, définis uniquement par leurs attributs : deux value objects aux mêmes valeurs sont égaux. En Java, ils s'écrivent naturellement sous forme de records, qui garantissent l'immuabilité et l'égalité par valeur.

| Value object | Contenu | Règle portée |
| --- | --- | --- |
| NumeroDemande | Année et numéro séquentiel (ex. 2027-000142) | Format lisible, à donner au téléphone |
| Signalement | Localisation, description, catégorie et urgence estimées | Une description de 2 000 caractères au plus |
| LogementId, ResidenceId, IntervenantId | Identifiant d'un objet d'un autre contexte | Référence par identifiant, jamais par objet |
| Localisation | Un logement, ou une partie commune d'une résidence | Exactement l'un des deux |
| Canal | En ligne, téléphone, passage en agence (`AGENCE`), responsable de résidence | Valeur parmi une liste fermée |
| Categorie | Plomberie, chauffage, électricité… | Valeur parmi une liste fermée |
| Urgence | Immédiate, urgente, normale | Détermine le calcul de l'échéance |
| Echeance | Date limite de résolution | Calculée, jamais saisie |
| StatutDemande, StatutIntervention | État courant du cycle de vie | Transitions autorisées seulement |
| CorpsDeMetier | Plombier, plaquiste, peintre… | Doit correspondre à l'intervenant |
| Ordre | Position de l'intervention dans la chaîne | Strictement croissant |
| Creneau | Date et plage horaire du rendez-vous | Début avant la fin |
| IdentifiantNormalise | Identifiant de connexion (contexte Identité et accès) | Sans espaces ni majuscules ; extrait de l'entité `Utilisateur` (#39) |

### Agrégats

![Agrégat Demande : la racine Demande contient ses interventions ordonnées ; le logement, les rappels, les intervenants et le rapport d'intervention sont hors de l'agrégat, référencés par identifiant.](ddd-agregat-demande.svg)

Un agrégat est un ensemble d'objets traité comme un tout, dont toutes les modifications passent par sa racine.

| Agrégat | Racine | Contenu | Règles garanties par la racine |
| --- | --- | --- | --- |
| Demande | `Demande` | Interventions ordonnées ; value objects | Une intervention n'est planifiée qu'après la fin de la précédente ; clôture seulement si toutes les interventions sont terminées ; transitions de statut autorisées uniquement ; l'échéance est recalculée si l'urgence change |
| Rappel (à venir, US-25) | `Rappel` | Échéance, responsable, identifiant de la demande visée | Un rappel en retard est signalé ; il ne se réalise qu'une fois |

Les autres contextes ont leurs propres agrégats, modélisés avec leurs user stories : `Intervenant` dans Prestataires (un technicien appartient à un seul intervenant), `RapportIntervention` dans Preuve d'intervention (immuable une fois signé).

### Invariants

Un invariant est une règle que l'objet respecte en permanence. Ils sont garantis au plus près des données : à la création pour les value objects (aucun objet invalide ne peut exister), dans les méthodes de la racine pour l'agrégat.

| Invariant | Où il est garanti |
| --- | --- |
| Une demande concerne soit un logement, soit une partie commune désignée par sa résidence et son nom | `Localisation` (création), contrainte `ck_demande_localisation` en base |
| Une demande a toujours une description, de 2 000 caractères au plus | `Signalement` (création) |
| Une demande est dans un seul statut à la fois, et n'en change que par une transition autorisée | `StatutDemande` (pattern State) |
| Une intervention n'est planifiée qu'après la fin de la précédente | `Demande.planifier` : seule l'intervention courante peut l'être |
| Une demande n'est close que lorsque toutes ses interventions sont terminées | `StatutDemande` : la clôture n'est possible qu'au statut Terminée |
| Une demande a toujours une échéance, calculée et jamais saisie ; à partir de US-24, c'est la plus proche de ses interventions non terminées | Fabriques de `Demande`, `CalculEcheance` |
| Un créneau commence avant de finir | `Creneau` (création), contrainte `ck_intervention_creneau` en base |
| Un numéro de demande est unique et au format AAAA-NNNNNN | `NumeroDemande` (création), séquence et contrainte d'unicité en base |

Pourquoi le rappel est un agrégat distinct : il a son propre responsable et son propre cycle de vie, et un gestionnaire peut le marquer comme fait sans modifier la demande. Les références entre agrégats se font par identifiant, jamais par objet : la demande connaît l'identifiant de son logement et de ses intervenants, pas leurs objets.

Le détail des classes de l'agrégat figure dans le [diagramme C4 de niveau 4](c4-niveau-4-agregat-demande.md).

### Domain services (service objects)

Classes sans état de la couche domaine, pour une logique métier qui touche plusieurs agrégats, a besoin de données externes, ou représente un concept qui n'est ni une entité ni un value object. N'ayant pas d'état, chacun n'existe qu'en une seule instance : c'est le comportement par défaut des composants Spring (portée singleton).

| Service | Rôle |
| --- | --- |
| CalculEcheance | Calcule l'échéance d'une demande selon son urgence (pattern Strategy). Concept du domaine à part entière : la politique de délais du contrat d'entretien |
| AffectationIntervention (à venir, US-23) | Vérifie, auprès du contexte Prestataires, que l'intervenant choisi exerce le corps de métier de l'intervention, puis l'affecte : la règle a besoin de données extérieures à l'agrégat |
| DetectionDoublons (à venir, US-21) | Propose les demandes de même résidence et de même catégorie sur 48 heures |

### Repositories et factories

- **Repositories** : un par agrégat, et seulement par agrégat (`DemandeRepository`, puis `RappelRepository` avec US-25). On ne charge jamais une intervention seule : on charge sa demande. Ce sont des interfaces Spring Data, rangées dans la couche `infrastructure` (ADR-0001).
- **Factories** : `Demande.saisirEnLigne(…)` pour un locataire connecté et `Demande.saisirPourLeCompte(…)` pour un gestionnaire ou un responsable de résidence, qui garantissent une demande valide dès sa création, avec le bon canal et une échéance calculée.

## 5. Design patterns retenus

Chaque pattern répond à un problème concret du domaine ; aucun n'est ajouté pour lui-même. Chacun est décrit par le problème qu'il résout, sa solution et l'endroit du code où il se trouve, et il est couvert par des tests. Six sont dans le code : State, Strategy, Factory, Command, Observer côté publication, et Adapter avec l'import du patrimoine.

| Pattern | Famille | Problème dans Illico | Solution | Où dans le code |
| --- | --- | --- | --- | --- |
| State | Comportement | Une demande n'accepte pas les mêmes actions selon son statut : on ne clôture pas une demande nouvelle, on ne qualifie pas une demande close. Des `if` sur le statut se répéteraient dans chaque méthode. | Chaque statut est un objet qui sait quelles transitions il autorise ; la demande délègue à son état courant. | `StatutDemande` et ses états : nouvelle, qualifiée, planifiée, en cours, terminée, close |
| Strategy | Comportement | Le délai d'intervention dépend de l'urgence (24 h, 72 h, 30 jours, en jours calendaires ; le code applique encore 15 jours ouvrés jusqu'à US-24) et pourra changer selon le contrat d'entretien. | Une interface `RegleEcheance`, une implémentation par urgence, choisie par `CalculEcheance`. Ajouter une règle ne modifie pas le code existant (principe ouvert/fermé). | `domain/echeance` |
| Observer | Comportement | Quand le statut d'une demande change, le locataire doit être prévenu, mais le domaine ne doit pas dépendre du mail. | La demande publie un événement du domaine (`StatutDemandeChange`) ; les contextes Notifications et Preuve d'intervention l'écoutent. Spring fournit le mécanisme de publication. | Publication : `StatutDemandeChange`, `EnregistrementDemande` ; écoute à venir (US-15). Déjà complet entre Prestataires et Identité et accès : l'événement `IntervenantDesactive` est écouté par `DesactivationDesTechniciens`, qui désactive les comptes (US-08) |
| Command | Comportement | Chaque action sur une demande (qualifier, planifier, clôturer…) répète les mêmes étapes : retrouver la demande, appliquer l'action à l'instant présent, enregistrer et publier les événements. | Chaque action est un objet `ActionSurDemande`, exécuté par une seule méthode qui porte les étapes communes. | `SuiviDemandeService.ActionSurDemande` |
| Adapter | Structure | Le service de mail (SMTP, Mailpit en développement) et l'export CSV du logiciel de gestion locative ont leur propre interface technique. | L'application définit une interface dans son langage (`Notificateur`) ; un adaptateur l'implémente (ADR-0002). La couche anticorruption de l'import suit le même principe. | `DossierEchange` (export de gestion locative) et `AlerteImportParMail`, branchés sur les ports `ExportGestionLocative` et `AlerteImport` (US-06) ; à venir : `NotificateurMail` (US-15) |
| Factory | Création | Une demande doit être valide dès sa création : canal cohérent, échéance calculée, statut initial. | Méthodes de fabrique nommées selon le langage métier, constructeur privé. Aussi appliqué à `Utilisateur.creer`. | `Demande.saisirEnLigne`, `Demande.saisirPourLeCompte` |

### Patterns fournis par le framework

Ces patterns ne sont pas écrits à la main, mais leur présence est assumée et expliquée :

- **Injection de dépendances** : Spring construit les objets et injecte leurs dépendances par le constructeur ; c'est ce qui rend l'inversion de dépendances (ADR-0002) et les tests possibles.
- **Singleton** : les services Spring ont une seule instance par application, conformément à la définition des service objects.
- **Chain of Responsibility** : la chaîne de filtres de Spring Security (CSRF, session, authentification) déjà configurée pour la connexion.
- **Proxy** : `@Transactional` encapsule les services d'application dans un proxy qui ouvre et valide la transaction.

### Principes SOLID mobilisés

- **Responsabilité unique** : un service d'application par famille de cas d'usage (`SaisieDemandeService`, `ConsultationDemandesService`, `SuiviDemandeService`) ; `EnregistrementDemande` ne fait qu'enregistrer et publier ; une classe par règle de délai.
- **Ouvert/fermé** : la Strategy des délais et les états du State s'étendent sans modifier l'existant ; l'interface des statuts est scellée, et le compilateur signale tout cas oublié.
- **Substitution de Liskov** : toutes les règles de délai respectent le même contrat ; un statut qui refuse une transition lève l'exception prévue par le contrat de l'interface.
- **Ségrégation des interfaces** : les interfaces écrites pour le domaine sont petites (`RegleEcheance`, `ActionSurDemande`).
- **Inversion des dépendances** : les services reçoivent leurs dépendances par le constructeur, horloge comprise, ce qui rend le temps testable ; les services externes passent par une interface définie dans le langage du métier (ADR-0002). Les dépôts restent des interfaces Spring Data et les entités portent les annotations JPA : compromis assumé par l'ADR-0001.

## 6. Conséquences sur le code et avancement

### Ce que ce modèle change dans le dépôt

- **Un module par bounded context** : `demandes`, `patrimoine`, `prestataires`, `preuves`, `notifications` et `securite`, chacun découpé en `api`, `application`, `domain`, `infrastructure` (ADR-0001). Chaque module est créé avec la première user story qui en a besoin.
- **Des règles ArchUnit**, vérifiées à chaque build : aucun cycle entre modules, un domaine indépendant de Spring, aucun accès direct des contrôleurs aux dépôts. À ajouter avec chaque nouveau module : les autres modules n'accèdent qu'aux identifiants exposés par `patrimoine` et `prestataires`.
- **Un repository par agrégat**, et aucun repository pour `Intervention`.
- **ADR-0007** : consigne le choix de la modélisation DDD et du découpage en bounded contexts.

### Avancement

Le domaine est développé en TDD : les règles de l'agrégat se testent sans base de données ni Spring, ce qui donne des tests rapides en bas de la pyramide. Le reste suit le plan de releases du dossier de pilotage, user story par user story.

| Bounded context | Déjà dans le code | Prévu |
| --- | --- | --- |
| Traitement des demandes | Agrégat `Demande` complet (saisie, qualification, interventions en chaîne, délais, clôture), API, écrans de saisie et de fiche | Saisie en ligne (US-10), doublons (US-21), affectation (US-23), rappels (US-25), suivi par le locataire (US-14) |
| Identité et accès | Connexion forte, verrouillage, journal de sécurité (US-01) ; rôles (US-02) ; désactivation des comptes à la fin d'un contrat (US-08) ; cloisonnement par périmètre (US-03) ; journal d'audit (US-04) ; gestion des comptes et activation par lien (US-07) ; droits des locataires sur leurs données, orchestrés par le module `rgpd` (US-05) | Activation des locataires par code (US-09) |
| Patrimoine | Résidences, logements, locataires ; import nocturne tout ou rien, couche anticorruption `TraducteurExportCsv`, rapports et écran Imports (US-06) | Recherche d'un locataire par nom ou adresse pour la saisie (US-11) |
| Prestataires | Agrégat `Intervenant` : régie et entreprises, corps de métier, délais contractuels, techniciens ; fin de contrat publiée à Identité et accès (US-08) | Intervenants proposés selon le corps de métier pour l'affectation (US-23) ; cloisonnement par entreprise (US-03) |
| Notifications | — | Changements de statut (US-15), rappel la veille (US-16) |
| Preuve d'intervention | — | Compte rendu, signature, rapport PDF (US-28, US-29, US-31) |
