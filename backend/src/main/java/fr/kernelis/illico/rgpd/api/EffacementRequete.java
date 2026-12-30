package fr.kernelis.illico.rgpd.api;

import jakarta.validation.constraints.Size;

/** US-05 : l'administrateur ressaisit le code du locataire pour confirmer un effacement définitif. */
public record EffacementRequete(@Size(max = 20) String confirmation) {
}
