package fr.kernelis.illico.demandes.domain;

import java.time.Instant;

/** Plage horaire d'un rendez-vous d'intervention. */
public record Creneau(Instant debut, Instant fin) {

    public Creneau {
        if (debut == null || fin == null) {
            throw new IllegalArgumentException("Un créneau a un début et une fin");
        }
        if (!debut.isBefore(fin)) {
            throw new IllegalArgumentException("Le début du créneau doit précéder sa fin");
        }
    }
}
