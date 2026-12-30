# Décisions d'architecture (ADR)

Chaque décision d'architecture importante est consignée dans un fichier numéroté, selon le modèle `modele.md`.

Règles :
- un ADR n'est jamais modifié une fois accepté ; si une décision change, un nouvel ADR la remplace et l'ancien passe au statut « Remplacé par ADR-XXXX » ;
- un ADR est court : contexte, options étudiées, décision, conséquences ;
- un ADR est ajouté dans la même demande de fusion que le code qui applique la décision.

| N° | Décision | Statut |
| --- | --- | --- |
| [0001](0001-architecture-en-couches-par-module.md) | Architecture en couches, organisée par module métier | Acceptée |
| [0002](0002-inversion-des-dependances-pour-les-services-externes.md) | Inversion des dépendances pour les services externes | Acceptée |
| [0003](0003-authentification-par-session-serveur.md) | Authentification par session côté serveur (modèle BFF) | Acceptée |
| [0004](0004-seaweedfs-a-la-place-de-minio.md) | SeaweedFS à la place de MinIO pour le stockage objet local | Acceptée |
| [0005](0005-journal-des-evenements-de-securite.md) | Journal des événements de sécurité en base, en ajout seul | Acceptée |
| [0006](0006-sentry-pour-le-suivi-des-erreurs.md) | Suivi des erreurs avec Sentry, région UE | Acceptée |
| [0007](0007-modelisation-ddd-et-bounded-contexts.md) | Modélisation DDD et découpage en bounded contexts | Acceptée |
| [0008](0008-journal-d-audit-et-duree-de-conservation.md) | Journal d'audit en base, protégé par la base, conservé un an | Acceptée, durée à valider avec le DPO |
| [0009](0009-activation-par-lien-et-fermeture-des-sessions.md) | Activation des comptes par lien à usage unique, fermeture immédiate des sessions | Acceptée |
| [0010](0010-droits-des-locataires-sur-leurs-donnees.md) | Droits des locataires sur leurs données : export, effacement, anonymisation | Acceptée, à valider avec le DPO |
