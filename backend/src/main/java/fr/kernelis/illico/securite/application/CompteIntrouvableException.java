package fr.kernelis.illico.securite.application;

public class CompteIntrouvableException extends RuntimeException {

    public CompteIntrouvableException() {
        super("Ce compte n'existe pas");
    }
}
