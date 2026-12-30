package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.Localisation;
import fr.kernelis.illico.securite.domain.Perimetre;

/**
 * US-03 : une demande précise est-elle dans le périmètre du compte ? Même règle que la recherche
 * (DemandesDuPerimetre), appliquée à une demande déjà chargée : sa fiche et chaque action sur elle.
 */
final class ControlePerimetre {

    private ControlePerimetre() {
    }

    static boolean couvre(Perimetre perimetre, Demande demande) {
        Localisation lieu = demande.localisation();
        return switch (perimetre) {
            case Perimetre.Tout tout -> true;
            case Perimetre.Aucun aucun -> false;
            case Perimetre.Logement logement ->
                lieu.logement() != null && lieu.logement().valeur().equals(logement.logementId());
            case Perimetre.Residence residence -> lieu.logement() != null
                ? residence.logements().contains(lieu.logement().valeur())
                : residence.residenceId().equals(lieu.residence().valeur());
            case Perimetre.Entreprise entreprise -> demande.interventions().stream()
                .anyMatch(intervention -> intervention.intervenant()
                    .map(intervenant -> intervenant.valeur().equals(entreprise.intervenantId()))
                    .orElse(false));
        };
    }
}
