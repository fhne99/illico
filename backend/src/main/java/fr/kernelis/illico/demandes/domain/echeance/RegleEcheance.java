package fr.kernelis.illico.demandes.domain.echeance;

import java.time.Instant;

/**
 * Pattern Strategy : une règle de calcul du délai d'intervention par niveau d'urgence.
 * Ajouter ou modifier une règle (par exemple selon un nouveau contrat d'entretien)
 * ne demande aucun changement dans le code qui l'utilise.
 */
public interface RegleEcheance {

    /** Le niveau d'urgence auquel s'applique cette règle. */
    Urgence urgence();

    /** L'échéance d'une demande qualifiée à l'instant donné. */
    Echeance echeance(Instant depuis);
}
