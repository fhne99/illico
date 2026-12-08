package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Creneau;
import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.IntervenantId;
import fr.kernelis.illico.demandes.domain.Intervention;
import fr.kernelis.illico.demandes.domain.Localisation;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Ce que l'on montre d'une demande, construit dans la transaction :
 * les interventions, chargées à la demande, ne sont jamais lues après sa fermeture.
 * Les actions possibles sont calculées par le domaine : l'écran n'affiche que les boutons utilisables.
 */
public record DemandeVue(
    String numero,
    String statut,
    String statutLibelle,
    String canal,
    String categorie,
    String urgence,
    Instant echeance,
    Instant saisieLe,
    String description,
    UUID logementId,
    UUID residenceId,
    String partieCommune,
    List<InterventionVue> interventions,
    List<String> actionsPossibles) {

    public record InterventionVue(int ordre, String corpsDeMetier, String statut, Instant creneauDebut,
                                  Instant creneauFin, UUID intervenantId) {

        static InterventionVue de(Intervention intervention) {
            return new InterventionVue(
                intervention.ordre(),
                intervention.corpsDeMetier().name(),
                intervention.statut().name(),
                intervention.creneau().map(Creneau::debut).orElse(null),
                intervention.creneau().map(Creneau::fin).orElse(null),
                intervention.intervenant().map(IntervenantId::valeur).orElse(null));
        }
    }

    static DemandeVue de(Demande demande) {
        Localisation lieu = demande.localisation();
        return new DemandeVue(
            demande.numero().libelle(),
            demande.statut().code(),
            demande.statut().libelle(),
            demande.canal().name(),
            demande.categorie().name(),
            demande.urgence().name(),
            demande.echeance().date(),
            demande.saisieLe(),
            demande.description(),
            lieu.logement() == null ? null : lieu.logement().valeur(),
            lieu.residence() == null ? null : lieu.residence().valeur(),
            lieu.partieCommune(),
            demande.interventions().stream().map(InterventionVue::de).toList(),
            demande.actionsPossibles().stream().map(Enum::name).toList());
    }
}
