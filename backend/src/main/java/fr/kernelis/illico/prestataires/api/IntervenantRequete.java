package fr.kernelis.illico.prestataires.api;

import fr.kernelis.illico.prestataires.domain.CorpsDeMetier;
import fr.kernelis.illico.prestataires.domain.DelaisContractuels;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** Corps de la requête d'enregistrement ou de modification d'une entreprise prestataire. */
public record IntervenantRequete(
    @NotBlank @Size(max = 120) String nom,
    @NotEmpty Set<CorpsDeMetier> corpsDeMetier,
    Delais delais) {

    public record Delais(@NotNull Integer heuresImmediate, @NotNull Integer heuresUrgente,
                         @NotNull Integer joursNormale) {
    }

    DelaisContractuels delaisContractuels() {
        return delais == null ? null
            : new DelaisContractuels(delais.heuresImmediate(), delais.heuresUrgente(), delais.joursNormale());
    }
}
