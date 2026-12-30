# ADR-0008 : journal d'audit en base, protégé par la base, conservé un an

- **Statut :** Acceptée, durée de conservation à valider avec le DPO
- **Date :** 2026-12-30

## Contexte

US-04 demande que chaque consultation de données personnelles et chaque modification d'une demande soit tracée (auteur, date, action, objet), que le journal ne soit consultable que par l'administrateur, qu'il ne puisse pas être modifié depuis l'application, et qu'il soit conservé « selon la durée définie avec le DPO ». Cette durée n'a pas encore été fixée. La CNIL recommande de conserver les données de journalisation entre six mois et un an, et admet jusqu'à trois ans si un besoin le justifie (délibération n° 2021-122 du 14 octobre 2021).

Il n'existe pas encore de fiche locataire : aujourd'hui, les données personnelles visibles dans Illico le sont sur la fiche d'une demande (le logement du locataire, une description en texte libre).

## Options étudiées

**Où tracer.**

1. **Intercepteur transversal** (aspect sur les contrôleurs) : rien à écrire dans chaque service, mais l'aspect ne sait pas si l'action a réussi, ni quel objet elle concernait vraiment, et il ajoute une dépendance.
2. **Écouteur des événements du domaine** : élégant pour les modifications, mais une consultation ne produit pas d'événement, et l'auteur n'y figure pas.
3. **Appel explicite dans chaque cas d'usage** : une ligne par service, visible à la relecture, écrite dans la transaction de l'action.

**Comment empêcher la modification.**

1. **Dans l'application seulement** : un dépôt sans méthode de modification ni de suppression. Ne protège pas d'un bogue, d'une injection SQL ou d'un accès direct avec le compte de l'application.
2. **Dans la base aussi** : un trigger PostgreSQL refuse toute modification, tout vidage, et toute suppression d'une entrée de moins de six mois.

**Combien de temps conserver.** Six mois, un an ou trois ans.

## Décision

- Appel explicite (option 3) : le service `JournalAudit` trace au nom du compte connecté, lu dans la session. Il exige une transaction en cours (`Propagation.MANDATORY`) : une action annulée ne laisse pas de trace, et une action ne réussit pas sans la sienne.
- Protection dans l'application **et** dans la base (option 2).
- Conservation d'**un an**, le haut de la fourchette recommandée par la CNIL, réglable par `illico.audit.conservation` (`ILLICO_AUDIT_CONSERVATION`). Une purge nocturne supprime les entrées expirées. La valeur est refusée au démarrage si elle est inférieure à six mois.
- Faute de fiche locataire, la consultation tracée est celle de la fiche d'une demande.

## Conséquences

- Tout nouvel écran qui affiche des données d'un locataire doit tracer sa consultation par `JournalAudit` (règle rappelée dans le manuel technique) ; la fiche locataire de l'espace locataire (US-14) en sera le premier cas.
- Le plancher de six mois est écrit à deux endroits (la migration V8 et `PurgeJournalAudit`) : le modifier demande une nouvelle migration.
- Une liste ou un tableau des demandes n'est pas tracé : il ne montre pas de données personnelles, et le tracer noierait le journal.
- La durée d'un an reste à faire valider par le DPO ; si elle change, seule la configuration change, dans la limite du plancher.
- Le journal de sécurité de US-01 (ADR-0005) n'a pas encore de durée de conservation : un ticket du backlog prévoit de lui appliquer la même purge.
