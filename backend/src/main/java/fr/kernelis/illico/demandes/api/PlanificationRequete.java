package fr.kernelis.illico.demandes.api;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** Créneau du rendez-vous (instants ISO 8601, par exemple 2027-02-02T08:00:00Z) et intervenant choisi. */
public record PlanificationRequete(@NotNull Instant debut, @NotNull Instant fin, @NotNull UUID intervenantId) {
}
