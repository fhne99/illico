package fr.kernelis.illico.securite.api;

import fr.kernelis.illico.securite.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** US-07 : création d'un compte par l'administrateur. L'identifiant est l'adresse où part le lien. */
public record CompteRequete(
    @NotBlank @Email @Size(max = 254) String identifiant,
    @NotNull Role role,
    @Size(max = 20) String codeResidence) {
}
