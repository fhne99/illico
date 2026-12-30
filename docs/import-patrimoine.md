# Import du patrimoine (US-06)

Chaque nuit, Illico reprend les résidences, les logements et les locataires du logiciel de gestion locative du bailleur. Ce logiciel reste la source : Illico importe ces données et ne les modifie jamais lui-même.

> **Hypothèse à faire valider.** Le format ci-dessous a été proposé par Kernelis en l'absence d'export livré par l'éditeur. Il doit être validé par la DSI de Logis de l'Estuaire (activité « Format de l'export CSV » du RACI) et confirmé par l'éditeur. Tant que l'export de l'éditeur n'est pas disponible, le fichier de test `donnees-de-test/import/export_patrimoine_20270201.csv` sert de plan de repli, comme le prévoit le PERT. Si le format retenu diffère, seule la couche anticorruption change (`TraducteurExportCsv`).

## Le fichier

| Élément | Valeur |
| --- | --- |
| Nom | `export_patrimoine_AAAAMMJJ.csv` (date de l'export) |
| Dépôt | Dossier d'échange, en lecture seule pour Illico (`ILLICO_IMPORT_DOSSIER`) |
| Encodage | UTF-8, avec ou sans BOM |
| Séparateur | `;` ; un champ qui contient un `;` est entre guillemets, un guillemet s'y écrit `""` |
| En-tête | Obligatoire, colonnes dans un ordre quelconque |
| Contenu | Une ligne par logement, avec le titulaire du bail s'il y en a un |
| Horaire | Import à 2 h, heure de Paris (`ILLICO_IMPORT_HORAIRE`) ; le fichier le plus récent est retenu |

## Les colonnes

| Colonne | Obligatoire | Format |
| --- | --- | --- |
| `code_residence` | Oui | 1 à 20 caractères : lettres, chiffres, `-`, `_` |
| `nom_residence` | Oui | Texte |
| `adresse` | Oui | Numéro et voie |
| `code_postal` | Oui | 5 chiffres |
| `ville` | Oui | Texte |
| `code_logement` | Oui | Comme `code_residence` ; unique dans le fichier |
| `batiment`, `etage`, `porte` | Non | Texte |
| `type_logement` | Oui | `T1` à `T6` |
| `code_locataire` | Si le logement est occupé | Comme `code_residence` ; un locataire n'est titulaire que d'un logement |
| `civilite` | Non | Texte (`Mme`, `M.`) |
| `nom` | Si le logement est occupé | Texte |
| `prenom` | Non | Texte |
| `telephone` | Non | Numéro français à 10 chiffres, espaces et points tolérés |
| `email` | Non | Adresse électronique |

Un logement vacant a toutes ses colonnes de locataire vides.

**Minimisation (RGPD).** Illico ne reçoit que ce dont il a besoin pour joindre le locataire au sujet d'une intervention. L'export ne doit contenir ni date de naissance, ni composition du foyer, ni information financière.

## Les règles d'import

- **Tout ou rien.** L'import a lieu dans une seule transaction. Si l'export est absent, illisible (en-tête différent du format), vide, ou si plus de 5 % de ses lignes sont en anomalie, **aucune donnée n'est modifiée** : le patrimoine de la veille reste en service, et une alerte part par mail à l'exploitation (`ILLICO_IMPORT_ALERTE`).
- **Sous le seuil**, les lignes valides sont importées et les lignes en anomalie sont écartées ; elles seront reprises au prochain import, une fois corrigées dans le logiciel de gestion locative.
- **Création ou mise à jour.** Un code déjà connu met à jour la résidence, le logement ou le locataire ; un code nouveau le crée. Importer deux fois le même fichier ne crée rien en double.
- **Départ d'un locataire.** Si le titulaire d'un logement change, ou si le logement devient vacant, l'ancien titulaire est marqué « parti ». Il n'est pas supprimé : il reste rattaché à ses anciennes demandes. À sa demande, l'administrateur peut ensuite effacer ses données (US-05, ADR-0010) ; s'il signe un jour un nouveau bail, l'import le recréera.
- **Rapport.** Chaque import laisse un rapport : issue (réussi, refusé, échec), lignes lues, créées, mises à jour et rejetées, et le motif de chaque ligne écartée. Le motif nomme la colonne en cause, jamais sa valeur : le rapport ne recopie aucune donnée personnelle. L'administrateur consulte les rapports dans l'écran **Imports**, et peut y lancer un import sans attendre la nuit.

## Où est le code

| Rôle | Classe |
| --- | --- |
| Couche anticorruption : lecture, validation et traduction du CSV | `patrimoine/infrastructure/gestionlocative/TraducteurExportCsv` |
| Adaptateur du dossier d'échange (pattern Adapter) | `patrimoine/infrastructure/gestionlocative/DossierEchange` |
| Règle du seuil de 5 % | `patrimoine/domain/importation/DecisionImport` |
| Import tout ou rien, départ des locataires | `patrimoine/application/ImportPatrimoineService` |
| Planification nocturne | `patrimoine/config/ImportNocturne` |
| Alerte par mail | `patrimoine/infrastructure/AlerteImportParMail` |
| API de l'administrateur | `patrimoine/api/ImportController` (`/api/imports`) |
