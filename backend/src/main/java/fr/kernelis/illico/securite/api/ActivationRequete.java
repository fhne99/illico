package fr.kernelis.illico.securite.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * US-07 : activation d'un compte. Le jeton voyage dans le corps de la requête, jamais dans l'adresse.
 * Le mot de passe est borné ici aussi (voir {@link DemandeConnexion}) ; ses règles sont dans le domaine.
 */
public record ActivationRequete(
    @NotBlank @Size(max = 100) String jeton,
    @Size(max = 256) String motDePasse,
    @Size(max = 10) String code) {
}
