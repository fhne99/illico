# Manuel utilisateur d'Illico

Ce manuel s'adresse aux gestionnaires de Logis de l'Estuaire. Il décrit les écrans disponibles à ce jour : la connexion, la saisie d'une demande pour le compte d'un locataire, et le suivi d'une demande jusqu'à sa clôture. Il sera complété au fil des sprints, avec les écrans des locataires et des techniciens.

## Sommaire

1. [Se connecter](#1-se-connecter)
2. [Mon espace](#2-mon-espace)
3. [Saisir une demande pour un locataire](#3-saisir-une-demande-pour-un-locataire)
4. [Suivre une demande jusqu'à sa clôture](#4-suivre-une-demande-jusquà-sa-clôture)
5. [Utiliser Illico sur un téléphone](#5-utiliser-illico-sur-un-téléphone)
6. [Questions fréquentes](#6-questions-fréquentes)

## Avant de commencer

- **Ce qu'il vous faut** : un navigateur récent (Chrome, Edge, Firefox ou Safari), votre identifiant, votre mot de passe, et une application d'authentification sur votre téléphone (par exemple Google Authenticator, Microsoft Authenticator ou FreeOTP).
- **Accessibilité** : tous les écrans se parcourent au clavier (touche Tabulation) et avec un lecteur d'écran. Les messages d'erreur sont annoncés et placés à côté du champ concerné.

## 1. Se connecter

Depuis la page d'accueil, choisissez **Se connecter**.

![Page d'accueil d'Illico, avec le lien Se connecter.](manuel-utilisateur/01-accueil.png)

La connexion se fait en **deux étapes**, pour protéger les données des locataires.

**Étape 1 : identifiant et mot de passe.** Saisissez votre identifiant (votre adresse e-mail professionnelle) et votre mot de passe, puis validez.

![Écran de connexion : champs Identifiant et Mot de passe.](manuel-utilisateur/02-connexion-mot-de-passe.png)

**Étape 2 : code de vérification.** Ouvrez votre application d'authentification et saisissez le code à 6 chiffres affiché pour Illico, puis choisissez **Se connecter**. Le code change toutes les 30 secondes : si le vôtre vient de changer, saisissez le nouveau.

![Étape de vérification en deux étapes : champ Code de vérification et bouton Se connecter.](manuel-utilisateur/03-connexion-code.png)

À savoir :

- **Après 5 échecs consécutifs** (mot de passe ou code), le compte est verrouillé pendant 15 minutes. Attendez la fin du délai, ou contactez votre administrateur.
- **Le lien « Recommencer avec un autre compte »** ramène à la première étape.
- **Votre session se ferme** après 30 minutes sans activité. Pensez à vous déconnecter sur un poste partagé.

## 2. Mon espace

Une fois connecté, vous arrivez sur **Mon espace**. Il rappelle l'identifiant avec lequel vous êtes connecté et donne accès aux actions de votre rôle.

![Mon espace : identifiant connecté, lien Saisir une demande pour un locataire, bouton Se déconnecter.](manuel-utilisateur/04-mon-espace.png)

- **Saisir une demande pour un locataire** ouvre le formulaire de saisie (partie 3).
- **Se déconnecter** ferme votre session.

## 3. Saisir une demande pour un locataire

Utilisez ce formulaire quand un locataire vous signale un problème par téléphone ou en agence, ou quand un responsable de résidence vous le transmet.

![Formulaire de saisie rempli : canal, lieu, identifiant du logement, description, catégorie et urgence estimée.](manuel-utilisateur/05-saisie.png)

Tous les champs sont obligatoires :

| Champ | Ce qu'il faut saisir |
| --- | --- |
| Comment le locataire a-t-il prévenu ? | Par téléphone, en agence (« À l'accueil » à l'écran), ou par le responsable de résidence |
| Où se situe le problème ? | Dans le logement du locataire, ou dans une partie commune (hall, ascenseur, parking…) |
| Identifiant du logement | En attendant la recherche par adresse, copiez l'identifiant depuis la fiche du logement. Pour une partie commune : la résidence et le nom de la partie commune |
| Description du problème | Avec les mots du locataire : ce qu'il constate, depuis quand. 2 000 caractères au plus |
| Catégorie | La nature du problème : plomberie, chauffage, électricité… |
| Urgence estimée | Immédiate (danger ou perte d'usage), urgente (gêne importante sans danger) ou normale. Elle fixe la date limite de résolution |

Choisissez **Enregistrer la demande**. Si un champ manque ou n'est pas valide, un message en haut du formulaire l'annonce, et chaque champ concerné est signalé en rouge avec ce qu'il faut corriger.

![Formulaire avec erreurs : message général en haut, champs en rouge avec un message sous chacun.](manuel-utilisateur/06-saisie-erreurs.png)

Une fois la demande enregistrée, Illico affiche **son numéro** et **sa date limite de résolution**, à communiquer au locataire.

![Confirmation : demande 2027-000142 enregistrée, numéro et date limite à communiquer au locataire, lien vers la fiche.](manuel-utilisateur/07-saisie-confirmation.png)

- **Ouvrir la fiche de la demande** permet de la qualifier tout de suite (partie 4).
- **Saisir une autre demande** remet le formulaire à zéro.

## 4. Suivre une demande jusqu'à sa clôture

La **fiche d'une demande** réunit tout ce qu'il faut savoir et toutes les actions possibles. Illico ne propose que les actions autorisées à l'étape où en est la demande : un bouton absent signifie que l'action n'est pas encore possible.

Une demande passe par ces statuts : **Nouvelle**, **Qualifiée**, **Planifiée**, **En cours**, **Terminée**, puis **Close**.

### Qualifier la demande

Vérifiez la catégorie et l'urgence estimées à la saisie, et corrigez-les si besoin. La date limite de résolution est recalculée à partir de l'urgence retenue : 24 heures pour une urgence immédiate, 72 heures pour une urgence urgente.

### Ajouter les interventions, dans l'ordre

Une demande peut nécessiter plusieurs corps de métier : par exemple, pour une fuite au plafond, le plombier, puis le plaquiste. Dans **Ajouter une intervention à la fin de la chaîne**, choisissez le corps de métier, puis **Ajouter**. Les interventions s'affichent dans l'ordre où elles seront réalisées.

![Fiche d'une demande qualifiée : informations de la demande, chaîne de deux interventions (plombier puis plaquiste), formulaires d'ajout et de planification.](manuel-utilisateur/08-fiche-qualifiee.png)

### Planifier l'intervention courante

Seule l'**intervention courante**, la première qui n'est pas terminée, peut être planifiée : les suivantes attendent qu'elle soit terminée. Saisissez la date du rendez-vous, l'heure de début, l'heure de fin et l'identifiant de l'intervenant, puis **Planifier**.

![Fiche d'une demande planifiée : intervention du plombier planifiée et signalée comme intervention en cours de traitement, boutons Démarrer l'intervention et Signaler l'absence du locataire.](manuel-utilisateur/09-fiche-planifiee.png)

### Pendant le rendez-vous

- **Démarrer l'intervention** quand le technicien commence les travaux, puis **Terminer l'intervention** quand il a fini.
- **Signaler l'absence du locataire** si personne n'était là au rendez-vous : l'intervention redevient à planifier, et vous convenez d'un nouveau créneau avec le locataire.

Quand une intervention est terminée, la suivante de la chaîne devient l'intervention courante : planifiez-la à son tour.

### Clôturer la demande

Quand toutes les interventions sont terminées, la demande passe au statut **Terminée** et le bouton **Clôturer la demande** apparaît. La clôture est définitive.

![Fiche d'une demande terminée : deux interventions terminées, bouton Clôturer la demande.](manuel-utilisateur/10-fiche-terminee.png)

Si un problème est découvert en cours de route, vous pouvez encore **ajouter une intervention à la fin de la chaîne** tant que la demande n'est pas close.

## 5. Utiliser Illico sur un téléphone

Illico s'adapte à l'écran d'un téléphone : les informations et les actions s'affichent les unes sous les autres. Depuis le navigateur du téléphone, vous pouvez aussi **installer Illico** comme une application (menu du navigateur, « Ajouter à l'écran d'accueil » ou « Installer l'application »).

![Fiche d'une demande sur un téléphone.](manuel-utilisateur/11-fiche-mobile.png)

## 6. Questions fréquentes

**Mon code de vérification est refusé.** Vérifiez que l'heure de votre téléphone est réglée automatiquement : le code dépend de l'heure. Saisissez le code affiché au moment de valider, pas un code précédent : un code ne sert qu'une fois.

**Je ne vois pas le bouton que j'attends sur la fiche.** L'action n'est pas possible à cette étape. Par exemple, on ne clôture pas une demande dont une intervention n'est pas terminée, et on ne planifie pas l'intervention suivante avant la fin de la précédente.

**Un message dit que la demande a été modifiée entre-temps.** Un collègue a modifié la même demande au même moment. Rechargez la fiche pour voir la version à jour, puis refaites votre action.

**Un message dit que rien n'a été enregistré.** Illico n'a pas pu joindre le serveur : réessayez dans quelques instants. Si le problème continue, prévenez votre administrateur.
