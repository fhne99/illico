# Séquence de la connexion en deux étapes

La connexion est le parcours le plus sensible d'Illico : il traverse l'application monopage, la chaîne de sécurité de Spring, le service de connexion et la base. Ce diagramme de séquence montre l'ordre des échanges et l'endroit où chaque protection s'applique.

![Diagramme de séquence de la connexion : récupération du jeton CSRF au démarrage, vérification du mot de passe, puis du code TOTP, puis chargement du profil.](sequence-connexion.svg)

## Les protections, étape par étape

| Étape | Protection | Contre quoi | Où dans le code |
| --- | --- | --- | --- |
| Démarrage | Cookie `XSRF-TOKEN`, recopié par Angular dans l'en-tête `X-XSRF-TOKEN` | Falsification de requête intersite (CSRF) : un autre site ne peut pas lire le cookie, donc pas remplir l'en-tête | `AuthService.initialiser`, `SecurityConfig` |
| Toutes les requêtes | Cookie de session `HttpOnly`, `Secure`, `SameSite=Strict`, aucun jeton dans le navigateur | Vol de session par un script injecté (XSS), envoi du cookie depuis un autre site | ADR-0003 |
| Mot de passe | Argon2id, calculé même si le compte n'existe pas | Vol de la base (empreintes coûteuses à casser), découverte des comptes existants par le temps de réponse | `ConnexionService.verifierMotDePasse` |
| Mot de passe | Message de refus générique, identique dans tous les cas | Découverte des comptes existants par le message | `ReponseConnexion.refusee` |
| Mot de passe | Verrouillage après 5 échecs pendant 15 minutes, journal de sécurité | Essais en masse de mots de passe | `Utilisateur.enregistrerEchec`, ADR-0005 |
| Entre les deux étapes | Nouvel identifiant de session ; étape valable 5 minutes, qui ne vaut pas connexion | Fixation de session, reprise d'une étape abandonnée | `AuthentificationController.connexion` |
| Code | TOTP (RFC 6238), un code déjà utilisé est refusé | Mot de passe volé seul ; rejeu d'un code intercepté | `Totp.verifier`, `Utilisateur.enregistrerConnexionReussie` |
| Session ouverte | Nouvel identifiant de session une seconde fois | Fixation de session | `AuthentificationController.secondFacteur` |
| Profil | Le serveur est la seule source de vérité : Angular demande `/api/auth/moi` | Falsification de l'état « connecté » côté navigateur | `AuthService.chargerProfil` |

La garde de route `authGuard` n'est pas une protection : elle évite seulement d'afficher une page vide. C'est l'API qui refuse toute requête non authentifiée.

## Ce que le diagramme simplifie

- Le serveur web (Nginx, ou le proxy de `ng serve` en développement) n'est pas dessiné : il relaie `/api` sans rien modifier.
- La chaîne de filtres n'apparaît qu'aux deux étapes ; elle s'applique en réalité à toutes les requêtes.
- Les chemins d'échec ne sont pas tous dessinés : chaque refus renvoie 401 avec un message générique et laisse une trace dans le journal de sécurité.
