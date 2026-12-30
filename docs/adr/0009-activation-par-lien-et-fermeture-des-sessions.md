# ADR-0009 : activation des comptes par lien à usage unique, fermeture immédiate des sessions

- **Statut :** Acceptée
- **Date :** 2026-12-30

## Contexte

US-07 demande qu'un nouvel agent reçoive un lien d'activation à usage unique, qu'un compte désactivé ne puisse plus se connecter, et que les comptes inactifs depuis 90 jours soient signalés. Trois questions se posent : comment protéger le lien, comment le titulaire configure son second facteur sans que l'administrateur le voie, et ce qu'il advient d'une session déjà ouverte quand le compte est désactivé. Les sessions sont gardées côté serveur (ADR-0003) et durent 30 minutes.

## Options étudiées

**Le lien.**

1. Un mot de passe provisoire envoyé par mail : l'administrateur et la messagerie le connaissent, et il est souvent conservé tel quel.
2. Un jeton signé (JWT) dans l'adresse : impossible à révoquer avant son expiration, et visible dans les journaux du serveur web.
3. Un jeton aléatoire de 256 bits, dont seule l'empreinte SHA-256 est en base, placé après le « # » de l'adresse.

**Une session ouverte d'un compte désactivé.**

1. La laisser expirer d'elle-même : jusqu'à 30 minutes d'accès après la désactivation.
2. Tenir un registre des sessions et les invalider à la désactivation : exact, mais un état de plus à maintenir, perdu au redémarrage.
3. Vérifier à chaque requête que le compte de la session est toujours actif, avec le même rôle.

## Décision

- Option 3 pour le lien : valable 7 jours, une seule fois ; un nouveau lien, ou la désactivation du compte, annule le précédent. Après le « # », le jeton n'est jamais envoyé au serveur par le navigateur : il n'apparaît ni dans les journaux, ni dans l'en-tête Referer. La page d'activation le transmet dans le corps d'une requête POST, puis l'efface de la barre d'adresse.
- Le secret du second facteur est créé avec le lien, et montré au seul titulaire du lien. Il n'est recopié sur le compte qu'après la vérification d'un premier code : un compte ne peut pas être activé avec une clé mal enregistrée.
- Option 3 pour les sessions : le filtre `SessionDUnCompteFermeFilter` interroge `ControleDesSessions` à chaque requête authentifiée (une lecture par clé primaire) ; si le compte n'est plus actif, ou a changé de rôle, la session est invalidée et la requête reçoit 401. L'application Angular ramène alors à la connexion et explique pourquoi.

## Conséquences

- Une lecture en base de plus par requête : négligeable à l'échelle d'Illico (une centaine d'agents), à revoir si la charge augmentait fortement (cache de quelques secondes, ou registre des sessions).
- Le changement de rôle prend effet immédiatement, sans attendre une nouvelle connexion.
- Un lien perdu se remplace en un clic (« Renvoyer le lien ») ; un mail qui ne part pas ne bloque pas la création du compte.
- Le mot de passe choisi doit compter 12 caractères au moins et ne pas être l'identifiant (`PolitiqueMotDePasse`) ; le second facteur et le verrouillage après cinq échecs (US-01) complètent la protection.
- L'enrôlement par QR code reste au backlog : la clé s'affiche en texte, avec un lien `otpauth://` pour les téléphones.
