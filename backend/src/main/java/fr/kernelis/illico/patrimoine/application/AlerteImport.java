package fr.kernelis.illico.patrimoine.application;

import fr.kernelis.illico.patrimoine.domain.importation.RapportImport;

/** Port d'alerte : prévenir l'exploitation qu'un import n'a rien modifié. L'adaptateur choisit le canal (mail). */
public interface AlerteImport {

    void signaler(RapportImport rapport);
}
