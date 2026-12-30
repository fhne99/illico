# ADR-0010 : droits des locataires sur leurs données (export, effacement)

- **Statut :** Acceptée, à valider avec le DPO
- **Date :** 2026-12-30

## Contexte

US-05 demande que l'administrateur puisse exporter les données d'un locataire et l'historique de ses demandes dans un fichier lisible (droit d'accès et de portabilité, articles 15 et 20 du RGPD), et les supprimer ou les anonymiser en conservant l'historique technique des interventions (droit à l'effacement, article 17), chaque opération étant inscrite au journal d'audit. Trois difficultés :

- une demande n'était rattachée qu'au logement : les demandes d'un ancien locataire et de son successeur se confondaient ;
- les coordonnées d'un locataire en place servent à exécuter le bail et viennent du logiciel de gestion locative, que l'import reprend chaque nuit ;
- les données sont réparties entre trois contextes : Patrimoine (le locataire), Traitement des demandes (ses demandes), Identité et accès (son compte, le journal).

## Options étudiées

**Retrouver ses demandes.** Par les dates d'occupation du logement : l'export du logiciel de gestion locative ne les fournit pas. Par un rattachement explicite de la demande au locataire en place lors de la saisie.

**Qui peut être effacé.** Tout locataire : l'import de la nuit recréerait un locataire en place, et ses coordonnées sont nécessaires à l'exécution du bail. Seulement un locataire dont le bail est terminé.

**Que garder des demandes.** Les supprimer : l'historique technique du logement serait perdu. Les garder en retirant le lien vers le locataire et le texte libre, seul champ qui peut contenir un nom ou un numéro.

**Où placer l'orchestration.** Dans l'un des trois contextes : il dépendrait des deux autres, et créerait un cycle entre modules (Traitement des demandes dépend déjà d'Identité et accès). Dans un module à part, `rgpd`, dont aucun autre ne dépend.

## Décision

- Une demande saisie dans un logement est rattachée au titulaire du bail en place (`Demande.rattacherAuLocataire`) ; la migration V10 rattache les demandes existantes au locataire actuellement en place.
- L'export est possible pour tout locataire ; l'effacement seulement pour un locataire dont le bail est terminé (`Locataire.verifierQuIlPeutEtreEfface`). Pour un locataire en place, l'écran explique que ses coordonnées se corrigent dans le logiciel de gestion locative.
- L'effacement supprime le locataire et son compte Illico, et anonymise ses demandes : le lien vers lui disparaît, la description est remplacée ; le lieu, la catégorie, l'urgence, les dates, les statuts et les interventions restent. Tout se fait dans une seule transaction, après la ressaisie du code du locataire par l'administrateur.
- L'export est un fichier JSON indenté, aux champs en français, avec des libellés et des dates à l'heure de Paris : lisible sans outil, et réutilisable.
- Le module `rgpd` orchestre les services publiés des trois contextes (`RegistreLocataires`, `DemandesDuLocataire`, `ComptesDesLocataires`) et inscrit chaque consultation, export et effacement au journal d'audit.

## Conséquences

- Les entrées du journal d'audit qui désignent le locataire par son code restent : la base interdit de les modifier, elles prouvent que la demande a été traitée, et elles s'effacent d'elles-mêmes au bout d'un an (ADR-0008).
- Le journal de sécurité (ADR-0005) peut contenir l'adresse d'un locataire qui s'est connecté ; il relève de sa propre durée de conservation (ticket au backlog).
- Si un ancien locataire effacé signe un nouveau bail, l'import le recréera : c'est voulu, ses coordonnées redeviennent nécessaires.
- Une demande des parties communes n'est rattachée à aucun locataire ; une description qui citerait un locataire n'y est pas effacée.
- Le fichier exporté contient des données personnelles : il n'est pas conservé par Illico (`Cache-Control: no-store`), et l'administrateur le remet au locataire par un moyen sûr.
