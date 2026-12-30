# Description fonctionnelle d'Illico

## Le besoin

Illico est une GMAO légère (gestion de maintenance assistée par ordinateur) pour un bailleur social. Elle centralise les demandes d'intervention des locataires, quel que soit leur canal, et les suit jusqu'à leur résolution complète.

Le commanditaire, **Logis de l'Estuaire**, est fictif ; le besoin vient de témoignages de locataires et d'un dégât des eaux vécu. Trois difficultés reviennent :

- **Des canaux dispersés.** Un problème est signalé par téléphone, en agence, au responsable de résidence ou en ligne. Rien ne centralise les demandes, et une partie se perd.
- **Des interventions qui s'enchaînent mal.** Une fuite au plafond demande le plombier, puis le plaquiste. Sans ordre ni suivi, le second passe trop tôt, ou jamais.
- **Des engagements oubliés.** Des rappels sont promis et non tenus, des délais dépassés sans alerte, et rien ne prouve le passage d'un technicien en cas de litige.

Illico doit aussi fonctionner pour les locataires qui n'utilisent pas d'application : une locataire âgée appelle son gestionnaire, qui saisit la demande pour elle.

## Les utilisateurs

| Profil | Ce qu'il fait dans Illico |
| --- | --- |
| Locataire | Signale un problème en ligne, suit sa demande, est prévenu des rendez-vous. Sans compte, il appelle son gestionnaire. |
| Gestionnaire | Salarié du bailleur, en agence, responsable d'un secteur. Saisit les demandes pour le compte des locataires, les qualifie, organise et planifie les interventions, clôture. C'est lui qui décide. |
| Responsable de résidence | Présent sur place dans les grandes résidences : constate les problèmes et les signale, sans qualifier ni planifier. |
| Technicien | De la régie du bailleur ou d'une entreprise prestataire : consulte ses interventions sur mobile, signale une absence, fait signer le compte rendu. |
| Administrateur | Gère les comptes, les entreprises prestataires et l'import des logements. |

## Le découpage fonctionnel

Le besoin se découpe en quatre fonctions principales (FP) et trois fonctions de support (FS), détaillées en 34 user stories dans le backlog (`illico_backlog.csv` et GitHub Projects).

| Fonction | Ce qu'elle couvre | User stories |
| --- | --- | --- |
| **FP1 Recueillir les demandes** | Signalement en ligne, saisie pour le compte d'un locataire, parties communes, photos | US-09 à US-13 |
| **FP2 Coordonner les interventions** | Tableau des demandes, qualification, doublons, interventions en chaîne, planification, délais selon l'urgence, rappels promis | US-19 à US-25 |
| **FP3 Prouver l'intervention** | Interventions du jour sur mobile, statut, compte rendu, signature du locataire, absence, rapport PDF | US-26 à US-31 |
| **FP4 Informer le locataire** | Suivi de ses demandes, notifications, rappel la veille, commentaires, satisfaction | US-14 à US-18 |
| FS1 Sécuriser l'accès et les données | Connexion forte, rôles, cloisonnement, journal d'audit, données personnelles | US-01 à US-05 |
| FS2 Administrer le référentiel | Import des logements et des locataires, utilisateurs, entreprises prestataires | US-06 à US-08 |
| FS3 Exploiter le service | Contrôle de santé, activation progressive, signalement d'un problème | US-32 à US-34 |

Les user stories sont priorisées en MoSCoW et livrées en quatre sprints, jusqu'au pilote du 19 avril 2027.

## Les règles métier principales

- Une demande concerne soit un logement, soit une partie commune d'une résidence.
- Le gestionnaire qualifie la demande : il fixe sa catégorie et son urgence. L'urgence fixe le délai de résolution : 24 heures (immédiate), 72 heures (urgente), 30 jours (normale), comptés en jours calendaires.
- Une demande peut nécessiter plusieurs interventions, dans un ordre fixé : une intervention ne se planifie que lorsque la précédente est terminée.
- Une demande n'est close que lorsque toutes ses interventions sont terminées.
- Si le locataire est absent au rendez-vous, l'intervention est à replanifier.

Le vocabulaire est fixé par le [langage omniprésent](architecture/modelisation-ddd.md#1-langage-omniprésent) de la modélisation DDD.

## Ce qui est réalisé

| Fonctionnalité | User story | État |
| --- | --- | --- |
| Connexion en deux étapes (mot de passe, puis code à usage unique), verrouillage après plusieurs échecs, journal de sécurité | US-01 | Terminée |
| Contrôle de santé et suivi des erreurs | US-32 | Terminée |
| Rôles et permissions : chaque rôle n'accède qu'aux fonctions de son métier | US-02 | Terminée |
| Import nocturne des logements et des locataires, avec rapport et alerte | US-06 | Terminée |
| Régie et entreprises prestataires : corps de métier, délais contractuels, techniciens, fin de contrat | US-08 | Terminée |
| Cloisonnement : chaque compte ne voit que sa résidence, son entreprise ou son logement | US-03 | Terminée |
| Journal d'audit : qui a consulté ou modifié une demande, et quand ; conservé un an, non modifiable | US-04 | Terminée |
| Gestion des utilisateurs : création avec lien d'activation, modification, désactivation, comptes inactifs signalés | US-07 | Terminée |
| Droits des locataires (RGPD) : export de leurs données, effacement après la fin du bail, historique conservé anonyme | US-05 | Développée |
| Saisie d'une demande pour le compte d'un locataire | US-11 | Développée |
| Fiche d'une demande : qualification, interventions en chaîne, planification, démarrage, fin, clôture | US-20, US-22, US-23 (en partie) | Développée |

Le reste suit le plan de releases du dossier de pilotage. Le [manuel utilisateur](manuel-utilisateur.md) décrit les écrans disponibles.

## Les exigences transverses

- **Accessibilité** : critères WCAG 2.1 A et AA (base du RGAA), contrôlés automatiquement sur chaque écran ; navigation au clavier et au lecteur d'écran.
- **Mobile** : l'application est installable et s'adapte à l'écran d'un téléphone, pour les techniciens.
- **Données personnelles** : minimisation (aucune donnée personnelle envoyée au suivi des erreurs), export et suppression des données d'un locataire (US-05).
- **Sécurité** : connexion forte, rôles, cloisonnement par résidence et par prestataire, journal des événements de sécurité.
