# C4 niveau 4 : code de l'agrégat Demande

Le niveau 4 du modèle C4 descend jusqu'au code. Il est réservé aux parties qui le justifient : ici, l'agrégat `Demande`, cœur du domaine, en diagramme de classes UML.

![Diagramme de classes UML de l'agrégat Demande : la racine Demande contient ses interventions, délègue son cycle de vie aux états de StatutDemande, calcule son échéance avec une règle par urgence et publie l'événement StatutDemandeChange.](c4-niveau-4-agregat-demande.svg)

## Ce que montre le diagramme

| Élément | Rôle | Pattern |
| --- | --- | --- |
| `Demande` | Racine de l'agrégat : seule porte d'entrée pour modifier les interventions. Créée par deux méthodes de fabrique nommées selon le métier. | Factory |
| `Intervention` | Entité interne. Ses méthodes sont de portée package (`~`) : seule la `Demande` peut les appeler. | — |
| `RapportIntervention` | Value object immuable (record Java), avec une empreinte SHA-256 qui garantit qu'il n'a pas été modifié après signature. | — |
| `StatutDemande` et ses six états | Chaque état autorise ou refuse les transitions. Une transition interdite lève `TransitionInterditeException`. | State |
| `CalculEcheance`, `RegleEcheance` | Une règle par urgence ; ajouter une règle ne modifie pas le code existant. L'horloge est injectée pour les tests. | Strategy |
| `StatutDemandeChange` | Événement du domaine, enregistré par la demande puis publié après la transaction. | Observer |

## Règles garanties par la racine

- Une intervention n'est planifiée qu'après la fin de la précédente.
- La demande n'est close que si toutes ses interventions sont terminées.
- L'échéance est recalculée quand l'urgence change à la qualification.

> Ce diagramme décrit la conception cible. Il sera régénéré à la fin de la tranche verticale pour correspondre au code réel.
