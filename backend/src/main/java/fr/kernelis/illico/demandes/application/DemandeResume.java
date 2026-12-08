package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.Localisation;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import java.time.Instant;

/**
 * Une ligne du tableau des demandes (US-19). Ne lit pas les interventions :
 * afficher la liste ne déclenche aucune requête supplémentaire par demande.
 */
public record DemandeResume(
    String numero,
    String statut,
    String statutLibelle,
    String categorie,
    String urgence,
    Instant echeance,
    boolean enRetard,
    Instant saisieLe,
    String lieu) {

    static DemandeResume de(Demande demande, Instant maintenant) {
        boolean resolue = demande.statut() == StatutDemande.TERMINEE || demande.statut() == StatutDemande.CLOSE;
        Localisation localisation = demande.localisation();
        return new DemandeResume(
            demande.numero().libelle(),
            demande.statut().code(),
            demande.statut().libelle(),
            demande.categorie().name(),
            demande.urgence().name(),
            demande.echeance().date(),
            !resolue && maintenant.isAfter(demande.echeance().date()),
            demande.saisieLe(),
            localisation.estUnePartieCommune() ? localisation.partieCommune() : "Logement");
    }
}
