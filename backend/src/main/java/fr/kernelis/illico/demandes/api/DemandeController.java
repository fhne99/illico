package fr.kernelis.illico.demandes.api;

import fr.kernelis.illico.demandes.application.ConsultationDemandesService;
import fr.kernelis.illico.demandes.application.DemandeVue;
import fr.kernelis.illico.demandes.application.PageDemandes;
import fr.kernelis.illico.demandes.application.SaisieDemandeService;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Saisie, consultation et tableau des demandes, pour les gestionnaires.
 * La saisie en ligne par le locataire (US-10) viendra avec le référentiel du patrimoine :
 * il faudra alors vérifier que le logement est bien le sien.
 */
@RestController
@RequestMapping("/api/demandes")
@PreAuthorize("hasRole('GESTIONNAIRE')")
// Classe et méthodes publiques : la sécurité par méthode s'applique de façon certaine aux méthodes publiques
public class DemandeController {

    private final SaisieDemandeService saisie;
    private final ConsultationDemandesService consultation;

    public DemandeController(SaisieDemandeService saisie, ConsultationDemandesService consultation) {
        this.saisie = saisie;
        this.consultation = consultation;
    }

    /** US-11 : saisie pour le compte d'un locataire. Répond 201 avec l'adresse de la demande créée. */
    @PostMapping
    public ResponseEntity<DemandeVue> saisirPourLeCompte(@Valid @RequestBody SaisieDemandeRequete requete) {
        DemandeVue demande = saisie.saisirPourLeCompte(requete.signalement(), requete.canal());
        return ResponseEntity.created(URI.create("/api/demandes/" + demande.numero())).body(demande);
    }

    /** US-19 : tableau des demandes, trié par échéance, éventuellement filtré par statut (code, ex. QUALIFIEE). */
    @GetMapping
    public PageDemandes lister(@RequestParam(required = false) String statut,
                               @RequestParam(defaultValue = "0") int page) {
        return statut == null
            ? consultation.lister(page)
            : consultation.lister(StatutDemande.depuisCode(statut), page);
    }

    @GetMapping("/{numero}")
    public DemandeVue consulter(@PathVariable String numero) {
        return consultation.consulter(NumeroDemande.depuisLibelle(numero));
    }
}
