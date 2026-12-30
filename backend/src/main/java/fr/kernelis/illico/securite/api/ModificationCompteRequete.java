package fr.kernelis.illico.securite.api;

import fr.kernelis.illico.securite.domain.Role;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** US-07 : modification du rôle d'un compte, et de sa résidence pour un responsable de résidence. */
public record ModificationCompteRequete(@NotNull Role role, @Size(max = 20) String codeResidence) {
}
