# C4 niveau 1 : diagramme de contexte

Ce diagramme montre Illico comme une seule boîte, avec les personnes qui l'utilisent et les systèmes avec lesquels il échange. Il ne montre rien de l'intérieur de l'application : c'est le rôle du niveau 2 (conteneurs).

![Diagramme C4 de niveau 1 d'Illico : quatre types d'utilisateurs utilisent Illico, qui importe l'export du logiciel de gestion locative, envoie ses notifications par un service de mail et signale ses erreurs à Sentry.](c4-niveau-1-contexte.svg)

## Lecture

| Élément | Type | Rôle |
| --- | --- | --- |
| Locataire | Personne | Crée une demande en ligne, la suit, est notifié des changements de statut. Peut aussi appeler le gestionnaire, qui saisit pour son compte. |
| Gestionnaire | Personne | Saisit les demandes reçues par téléphone ou à l'accueil, les qualifie, planifie les interventions et tient les rappels promis. |
| Responsable de résidence | Personne | Signale les problèmes des parties communes, ou ceux d'un locataire qui ne peut pas le faire. |
| Technicien | Personne | Technicien de la régie ou d'un prestataire. Consulte ses interventions sur mobile et rédige le rapport. |
| Logiciel de gestion locative | Système externe | Source du patrimoine et des locataires. Illico lit son export CSV au travers d'une couche anticorruption (voir la modélisation DDD). |
| Service de mail | Système externe | Envoie les notifications. Mailpit le remplace en développement. |
| Sentry | Système externe | Reçoit les erreurs techniques, sans donnée personnelle (ADR-0006). |

## Choix de représentation

- Le stockage des photos (SeaweedFS) et la base PostgreSQL n'apparaissent pas : ils font partie d'Illico et figurent au niveau 2.
- Les flèches portent l'intention et la technologie, et partent de celui qui agit : c'est Illico qui va lire l'export du logiciel de gestion locative.

## Les quatre niveaux

| Niveau | Diagramme |
| --- | --- |
| 1. Contexte | Cette page |
| 2. Conteneurs | [c4-niveau-2-conteneurs.md](c4-niveau-2-conteneurs.md) |
| 3. Composants de l'API | [c4-niveau-3-composants-api.md](c4-niveau-3-composants-api.md) |
| 4. Code de l'agrégat Demande | [c4-niveau-4-agregat-demande.md](c4-niveau-4-agregat-demande.md) |
