package fr.kernelis.illico.demandes.domain;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un logement du contexte Patrimoine : la demande ne connaît que lui, pas le logement. */
public record LogementId(UUID valeur) {

    public LogementId {
        Objects.requireNonNull(valeur, "L'identifiant du logement est obligatoire");
    }
}
