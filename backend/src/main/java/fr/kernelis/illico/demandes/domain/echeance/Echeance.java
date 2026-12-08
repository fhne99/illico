package fr.kernelis.illico.demandes.domain.echeance;

import java.time.Instant;
import java.util.Objects;

/** Date limite de résolution d'une demande. Toujours calculée, jamais saisie. */
public record Echeance(Instant date) {

    public Echeance {
        Objects.requireNonNull(date, "La date d'échéance est obligatoire");
    }
}
