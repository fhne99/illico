package fr.kernelis.illico.patrimoine.application;

public class LocataireIntrouvableException extends RuntimeException {

    public LocataireIntrouvableException() {
        super("Ce locataire n'existe pas, ou ses données ont déjà été effacées");
    }
}
