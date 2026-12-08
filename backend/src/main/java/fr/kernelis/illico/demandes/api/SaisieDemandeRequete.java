package fr.kernelis.illico.demandes.api;

import fr.kernelis.illico.demandes.domain.Canal;
import fr.kernelis.illico.demandes.domain.Categorie;
import fr.kernelis.illico.demandes.domain.Localisation;
import fr.kernelis.illico.demandes.domain.LogementId;
import fr.kernelis.illico.demandes.domain.ResidenceId;
import fr.kernelis.illico.demandes.domain.Signalement;
import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Corps de la requête de saisie. La validation de forme est faite ici (champs obligatoires, longueurs) ;
 * les règles métier, comme « un logement ou une partie commune », restent dans le domaine.
 */
public record SaisieDemandeRequete(
    @NotNull Canal canal,
    UUID logementId,
    UUID residenceId,
    @Size(max = 120) String partieCommune,
    @NotBlank @Size(max = 2000) String description,
    @NotNull Categorie categorie,
    @NotNull Urgence urgence) {

    public Signalement signalement() {
        Localisation localisation = new Localisation(
            logementId == null ? null : new LogementId(logementId),
            residenceId == null ? null : new ResidenceId(residenceId),
            partieCommune);
        return new Signalement(localisation, description, categorie, urgence);
    }
}
