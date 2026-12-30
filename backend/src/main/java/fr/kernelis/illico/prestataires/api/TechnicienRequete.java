package fr.kernelis.illico.prestataires.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TechnicienRequete(
    @NotBlank @Size(max = 80) String nom,
    @Size(max = 80) String prenom,
    @NotBlank @Size(max = 254) String identifiant) {
}
