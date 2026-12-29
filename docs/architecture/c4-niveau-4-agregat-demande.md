# C4 niveau 4 : code de l'agrégat Demande

Le niveau 4 du modèle C4 descend jusqu'au code. Il est réservé aux parties qui le justifient : ici, l'agrégat `Demande`, cœur du domaine, en diagramme de classes UML.

![Diagramme de classes UML de l'agrégat Demande : la racine Demande est créée à partir d'un signalement, contient ses interventions, délègue son cycle de vie aux états de StatutDemande, calcule son échéance avec une règle par urgence et publie l'événement StatutDemandeChange.](c4-niveau-4-agregat-demande.svg)

## Ce que montre le diagramme

| Élément | Rôle | Pattern |
| --- | --- | --- |
| `Demande` | Racine de l'agrégat : seule porte d'entrée pour modifier les interventions. Créée par deux méthodes de fabrique nommées selon le métier. | Factory |
| `Intervention` | Entité interne. Ses méthodes sont de portée package (`~`) : seule la `Demande` peut les appeler. | — |
| `Signalement` | Value object (record Java) : ce que signale la personne, vérifié dès la saisie (description obligatoire, 2 000 caractères au plus). Il évite des fabriques à huit paramètres. | — |
| `StatutDemande` et ses six états | Chaque état autorise ou refuse les transitions. Une transition interdite lève `TransitionInterditeException`. | State |
| `CalculEcheance`, `RegleEcheance` | Une règle par urgence ; ajouter une règle ne modifie pas le code existant. Le calcul refuse au démarrage une urgence sans règle. | Strategy |
| `StatutDemandeChange` | Événement du domaine, enregistré par la demande et rendu par `retirerEvenements()`, pour être publié après l'enregistrement. | Observer |

## Règles garanties par la racine

- Une intervention n'est planifiée qu'après la fin de la précédente.
- La demande n'est close que si toutes ses interventions sont terminées.
- L'échéance est recalculée quand l'urgence change à la qualification.

## Choix de conception

- **Les instants sont fournis par l'appelant** (paramètre `t`) : le domaine ne lit jamais l'horloge, ce qui rend chaque règle testable de façon déterministe. Les services d'application lisent l'horloge (bean `Clock`), injectée et remplaçable dans les tests.
- **On planifie toujours l'intervention courante**, la première non terminée : la règle « pas avant la fin de la précédente » est garantie par la structure, pas par une vérification à ne pas oublier.
- **Le rapport d'intervention signé** n'appartient pas à l'agrégat : il relève du contexte Preuve d'intervention, qui ne connaît l'intervention que par son identifiant (voir la modélisation DDD).
- **Les entités portent les annotations JPA** (`@Entity`, `@Version` pour le verrou optimiste) : compromis assumé par l'ADR-0001, qui évite de doubler chaque entité d'un modèle de persistance. Le domaine reste indépendant de Spring, ce que vérifient les tests d'architecture.

> Ce diagramme correspond au code du package `fr.kernelis.illico.demandes.domain`.
