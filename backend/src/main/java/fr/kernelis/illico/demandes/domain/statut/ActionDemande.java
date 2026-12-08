package fr.kernelis.illico.demandes.domain.statut;

import java.util.function.UnaryOperator;

/**
 * Les actions du cycle de vie d'une demande, telles que les voit l'utilisateur.
 * Chacune est reliée à la transition du pattern State qu'elle déclenche : c'est le statut,
 * et lui seul, qui dit si elle est permise. L'application n'a donc pas à recopier les règles
 * pour savoir quels boutons afficher.
 */
public enum ActionDemande {
    QUALIFIER(StatutDemande::qualifier),
    AJOUTER_INTERVENTION(StatutDemande::ajouterIntervention),
    PLANIFIER(StatutDemande::planifier),
    DEMARRER(StatutDemande::demarrer),
    TERMINER(statut -> statut.terminerIntervention(false)),
    SIGNALER_ABSENCE(StatutDemande::signalerAbsence),
    CLOTURER(StatutDemande::cloturer);

    private final UnaryOperator<StatutDemande> transition;

    ActionDemande(UnaryOperator<StatutDemande> transition) {
        this.transition = transition;
    }

    /** Vrai si le statut autorise cette action. La transition est seulement simulée : rien n'est modifié. */
    public boolean estPermisePar(StatutDemande statut) {
        try {
            transition.apply(statut);
            return true;
        } catch (TransitionInterditeException interdite) {
            return false;
        }
    }
}
