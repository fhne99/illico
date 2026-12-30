package fr.kernelis.illico.prestataires.domain;

/** Une action valide, mais impossible dans l'état actuel de l'intervenant : l'API répond 409. */
public class ActionInterditeException extends RuntimeException {

    public ActionInterditeException(String motif) {
        super(motif);
    }
}
