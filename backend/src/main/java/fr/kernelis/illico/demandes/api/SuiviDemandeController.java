package fr.kernelis.illico.demandes.api;

import fr.kernelis.illico.demandes.application.DemandeVue;
import fr.kernelis.illico.demandes.application.SuiviDemandeService;
import fr.kernelis.illico.demandes.domain.Creneau;
import fr.kernelis.illico.demandes.domain.IntervenantId;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Actions du cycle de vie d'une demande. Chaque action est une sous-ressource nommée dans le langage
 * du métier (qualification, planification, clôture) : l'API se lit comme le processus du bailleur.
 * Toutes répondent avec la demande à jour, y compris ses nouvelles actions possibles.
 * Une action que le statut interdit répond 409, avec l'explication du domaine.
 */
@RestController
@RequestMapping("/api/demandes/{numero}")
@PreAuthorize("hasRole('GESTIONNAIRE')")
public class SuiviDemandeController {

    /** Les techniciens rendent compte de leurs interventions sur place (US-27, US-30). */
    private static final String GESTIONNAIRE_OU_TECHNICIEN = "hasAnyRole('GESTIONNAIRE', 'TECHNICIEN')";

    private final SuiviDemandeService suivi;

    public SuiviDemandeController(SuiviDemandeService suivi) {
        this.suivi = suivi;
    }

    /** US-20 */
    @PostMapping("/qualification")
    public DemandeVue qualifier(@PathVariable String numero, @Valid @RequestBody QualificationRequete requete) {
        return suivi.qualifier(NumeroDemande.depuisLibelle(numero), requete.categorie(), requete.urgence());
    }

    /** US-22 : ajoute une intervention à la fin de la chaîne. */
    @PostMapping("/interventions")
    public DemandeVue ajouterIntervention(@PathVariable String numero,
                                          @Valid @RequestBody NouvelleInterventionRequete requete) {
        return suivi.ajouterIntervention(NumeroDemande.depuisLibelle(numero), requete.corpsDeMetier());
    }

    /** US-23 : fixe ou reprogramme le rendez-vous de l'intervention courante. */
    @PostMapping("/planification")
    public DemandeVue planifier(@PathVariable String numero, @Valid @RequestBody PlanificationRequete requete) {
        return suivi.planifier(NumeroDemande.depuisLibelle(numero), new Creneau(requete.debut(), requete.fin()),
            new IntervenantId(requete.intervenantId()));
    }

    /** US-27. Le cloisonnement (un technicien ne voit que ses interventions) viendra avec US-03. */
    @PostMapping("/intervention-courante/demarrage")
    @PreAuthorize(GESTIONNAIRE_OU_TECHNICIEN)
    public DemandeVue demarrer(@PathVariable String numero) {
        return suivi.demarrerIntervention(NumeroDemande.depuisLibelle(numero));
    }

    /** US-27 */
    @PostMapping("/intervention-courante/fin")
    @PreAuthorize(GESTIONNAIRE_OU_TECHNICIEN)
    public DemandeVue terminer(@PathVariable String numero) {
        return suivi.terminerIntervention(NumeroDemande.depuisLibelle(numero));
    }

    /** US-30 : locataire absent au rendez-vous. */
    @PostMapping("/intervention-courante/absence")
    @PreAuthorize(GESTIONNAIRE_OU_TECHNICIEN)
    public DemandeVue signalerAbsence(@PathVariable String numero) {
        return suivi.signalerAbsence(NumeroDemande.depuisLibelle(numero));
    }

    @PostMapping("/cloture")
    public DemandeVue cloturer(@PathVariable String numero) {
        return suivi.cloturer(NumeroDemande.depuisLibelle(numero));
    }
}
