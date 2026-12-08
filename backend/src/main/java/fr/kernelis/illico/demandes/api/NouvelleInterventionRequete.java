package fr.kernelis.illico.demandes.api;

import fr.kernelis.illico.demandes.domain.CorpsDeMetier;
import jakarta.validation.constraints.NotNull;

public record NouvelleInterventionRequete(@NotNull CorpsDeMetier corpsDeMetier) {
}
