package fr.kernelis.illico.prestataires.application;

import java.util.UUID;

public class IntervenantIntrouvableException extends RuntimeException {

    public IntervenantIntrouvableException(UUID id) {
        super("Aucun intervenant ne porte l'identifiant " + id);
    }
}
