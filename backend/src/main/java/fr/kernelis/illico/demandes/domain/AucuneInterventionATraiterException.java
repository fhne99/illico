package fr.kernelis.illico.demandes.domain;

/** L'action vise l'intervention courante, mais toutes les interventions de la demande sont terminées ou absentes. */
public class AucuneInterventionATraiterException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public AucuneInterventionATraiterException(NumeroDemande numero) {
        super("La demande " + numero.libelle() + " n'a aucune intervention à traiter : ajoutez-en une d'abord");
    }
}
