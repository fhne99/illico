package fr.kernelis.illico.demandes.domain.statut;

/** Action refusée parce que le statut de la demande ne la permet pas. */
public class TransitionInterditeException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public TransitionInterditeException(StatutDemande statut, String action) {
        super("Une demande au statut « " + statut.libelle() + " » ne peut pas : " + action);
    }
}
