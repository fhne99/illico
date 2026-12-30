package fr.kernelis.illico.securite.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** US-07 : la page d'activation présente le jeton de son lien pour savoir à quel compte il correspond. */
public record InvitationRequete(@NotBlank @Size(max = 100) String jeton) {
}
