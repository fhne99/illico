package fr.kernelis.illico.patrimoine.application;

import java.util.UUID;

public class RapportIntrouvableException extends RuntimeException {

    public RapportIntrouvableException(UUID id) {
        super("Aucun rapport d'import ne porte l'identifiant " + id);
    }
}
