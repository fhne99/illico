package fr.kernelis.illico.patrimoine.application;

import fr.kernelis.illico.patrimoine.domain.Emplacement;
import fr.kernelis.illico.patrimoine.domain.Locataire;
import fr.kernelis.illico.patrimoine.domain.Logement;
import fr.kernelis.illico.patrimoine.domain.Residence;
import java.util.UUID;

/** US-05 : ce qu'Illico sait d'un locataire. C'est tout ce qu'il garde (minimisation, voir {@code Coordonnees}). */
public record FicheLocataire(
    UUID id,
    String code,
    String civilite,
    String nom,
    String prenom,
    String telephone,
    String email,
    boolean enPlace,
    LogementDuLocataire logement) {

    /** Son logement, ou le dernier qu'il a occupé s'il est parti. */
    public record LogementDuLocataire(String code, String residence, String adresse, String batiment,
                                      String etage, String porte) {
    }

    static FicheLocataire de(Locataire locataire) {
        Logement logement = locataire.getLogement();
        LogementDuLocataire lieu = null;
        if (logement != null) {
            Residence residence = logement.getResidence();
            Emplacement emplacement = logement.emplacement();
            lieu = new LogementDuLocataire(logement.getCode(), residence.getNom(),
                residence.getAdresse().voie() + ", " + residence.getAdresse().codePostal() + " "
                    + residence.getAdresse().ville(),
                emplacement.batiment(), emplacement.etage(), emplacement.porte());
        }
        return new FicheLocataire(locataire.getId(), locataire.getCode(), locataire.getCivilite(),
            locataire.getNom(), locataire.getPrenom(), locataire.getTelephone(), locataire.getEmail(),
            locataire.estEnPlace(), lieu);
    }
}
