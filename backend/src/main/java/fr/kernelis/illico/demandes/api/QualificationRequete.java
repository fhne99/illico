package fr.kernelis.illico.demandes.api;

import fr.kernelis.illico.demandes.domain.Categorie;
import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import jakarta.validation.constraints.NotNull;

public record QualificationRequete(@NotNull Categorie categorie, @NotNull Urgence urgence) {
}
