package fr.kernelis.illico.demandes.domain;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un intervenant (régie ou prestataire) : un autre agrégat, référencé par identifiant. */
public record IntervenantId(UUID valeur) {

    public IntervenantId {
        Objects.requireNonNull(valeur, "L'identifiant de l'intervenant est obligatoire");
    }
}
