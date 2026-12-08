package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.NumeroDemande;

/** Aucune demande ne porte ce numéro. */
public class DemandeIntrouvableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DemandeIntrouvableException(NumeroDemande numero) {
        super("Aucune demande ne porte le numéro " + numero.libelle());
    }
}
