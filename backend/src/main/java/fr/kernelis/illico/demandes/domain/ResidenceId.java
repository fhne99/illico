package fr.kernelis.illico.demandes.domain;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une résidence du contexte Patrimoine. */
public record ResidenceId(UUID valeur) {

    public ResidenceId {
        Objects.requireNonNull(valeur, "L'identifiant de la résidence est obligatoire");
    }
}
