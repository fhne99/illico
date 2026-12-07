# ADR-0006 : Sentry, hébergé dans l'Union européenne, pour le suivi des erreurs

- **Statut :** Acceptée
- **Date :** 2026-11-20

## Contexte

US-32 exige que les erreurs non gérées soient envoyées automatiquement à un outil de suivi des erreurs. En production, ni les journaux du serveur ni la console du navigateur ne sont consultés en continu, et les utilisateurs signalent rarement les erreurs : sans outil dédié, une anomalie peut se répéter sans être détectée. La compétence de maintenance C4.2.1 s'appuie sur ce processus de collecte.

Contraintes du cadrage : données hébergées dans l'Union européenne, conformité au RGPD, équipe réduite pour l'exploitation, budget d'exploitation limité.

## Options étudiées

1. **Journaux techniques uniquement** : aucun outil supplémentaire, mais ni regroupement des erreurs, ni alerte, ni erreurs du navigateur.
2. **Sentry, service en ligne, région européenne** : référence du marché, SDK officiels pour Spring Boot 4 et Angular, offre gratuite suffisante pour le pilote, aucune exploitation à assurer. Éditeur américain, avec stockage des données dans l'UE si cette région est choisie à la création de l'organisation.
3. **GlitchTip, hébergé par Kernelis** : open source, compatible avec les SDK Sentry, données entièrement maîtrisées, mais un serveur de plus à installer, sauvegarder, mettre à jour et surveiller.

## Décision

Option 2 : Sentry, organisation créée dans la région européenne, un projet pour le back-end et un pour le front-end.

## Conséquences

- Collecte minimale de données personnelles, configurée explicitement : ni utilisateur, ni adresse IP, ni cookies, ni en-têtes, ni corps des requêtes, ni paramètres d'URL. Côté back-end, un filtre appliqué juste avant l'envoi retire en plus le corps des requêtes, les cookies et les en-têtes de session et CSRF ; un test le vérifie.
- Sentry est désactivé tant qu'aucun DSN n'est fourni : les tests et les postes de développement n'envoient rien.
- Le DSN du back-end est fourni par la variable d'environnement `SENTRY_DSN` ; celui du front-end est écrit dans le code, car un DSN de navigateur est forcément visible et ne permet que d'envoyer des erreurs.
- Sentry devient un sous-traitant au sens du RGPD : à mentionner dans l'analyse d'impact et le registre des traitements, avec validation du DPO.
- Repli possible vers GlitchTip sans modifier le code applicatif, grâce à la compatibilité des SDK : seul le DSN change.
- Le suivi des performances (traces) n'est pas activé : il collecte davantage de données et n'est pas nécessaire au pilote.
