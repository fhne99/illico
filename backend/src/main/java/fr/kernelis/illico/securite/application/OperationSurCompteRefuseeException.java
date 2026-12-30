package fr.kernelis.illico.securite.application;

/** US-07 : une opération valide en soi, mais refusée dans l'état actuel des comptes (conflit). */
public class OperationSurCompteRefuseeException extends RuntimeException {

    public OperationSurCompteRefuseeException(String message) {
        super(message);
    }
}
