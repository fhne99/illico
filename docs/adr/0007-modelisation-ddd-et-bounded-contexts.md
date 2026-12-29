# ADR-0007 : Modélisation DDD et découpage en bounded contexts

- **Statut :** Acceptée
- **Date :** 2026-12-07

## Contexte

Illico couvre des besoins de nature différente : authentification, référentiel du patrimoine, suivi des demandes et des interventions, notifications. Seul le suivi des demandes fait la valeur du produit pour le bailleur.

Sans frontières explicites, les règles métier se disperseraient dans les contrôleurs et les services, et un changement de format du logiciel de gestion locative pourrait atteindre le cœur de l'application (risque R2 du registre des risques).

## Options étudiées

- **Modèle anémique, règles dans les services** : simple à écrire, mais les règles de la demande (ordre des interventions, clôture, transitions de statut) seraient dispersées et difficiles à tester sans base de données.
- **Microservices, un par contexte** : frontières fortes, mais un coût d'exploitation et de cohérence injustifié pour une équipe d'une personne, un faible volume et une seule base.
- **DDD dans le monolithe modulaire existant** : frontières explicites et vérifiables, règles testées dans le domaine, sans coût d'exploitation supplémentaire. Demande plus de classes qu'un modèle anémique.

## Décision

Le domaine est modélisé selon le DDD, documenté dans [la modélisation DDD](../architecture/modelisation-ddd.md). Illico est découpé en six bounded contexts, un module chacun : `demandes` (core domain, « Traitement des demandes »), `patrimoine`, `prestataires`, `preuves` et `notifications` (supporting), `securite` (generic, existant). Révisé le 29 décembre 2026 avec la reprise de la modélisation (ticket #45) : le découpage initial en quatre contextes a été affiné, la preuve d'intervention et les prestataires ayant leur propre langage et leurs propres règles.

## Conséquences

- Les relations entre contextes suivent la context map : couche anticorruption pour l'import du logiciel de gestion locative, références par identifiant vers le patrimoine et les prestataires, événements du domaine écoutés par les notifications.
- Le modèle tactique s'applique dans chaque contexte : value objects en records Java, agrégats modifiés uniquement par leur racine, un repository par agrégat.
- Les règles métier se testent en TDD dans le domaine, sans Spring ni base de données.
- Le français métier est utilisé dans le code (`Demande`, `qualifier`, `cloturer`), au prix d'un mélange avec les noms anglais des API Java et Spring.
- Contrôles automatiques : de nouvelles règles ArchUnit vérifient que `demandes` ne dépend ni de `notifications` ni de l'infrastructure d'un autre module.
