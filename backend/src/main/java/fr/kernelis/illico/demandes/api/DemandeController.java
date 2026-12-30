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
import fr.kernelis.illico.securite.application.CalculPerimetre;
import fr.kernelis.illico.securite.application.UtilisateurConnecte;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Saisie, consultation et tableau des demandes. La saisie est réservée aux gestionnaires ; la consultation
 * est ouverte aux autres rôles, limitée à leur périmètre (US-03).
 * La saisie en ligne par le locataire (US-10) viendra avec le référentiel du patrimoine :
 * il faudra alors vérifier que le logement est bien le sien.
 */
@RestController
@RequestMapping("/api/demandes")
// Classe et méthodes publiques : la sécurité par méthode s'applique de façon certaine aux méthodes publiques
public class DemandeController {

    /** US-03 : chacun consulte les demandes de son périmètre ; l'administrateur n'en voit aucune. */
    static final String CONSULTATION =
        "hasAnyRole('GESTIONNAIRE', 'RESPONSABLE_RESIDENCE', 'TECHNICIEN', 'LOCATAIRE')";

    private final SaisieDemandeService saisie;
    private final ConsultationDemandesService consultation;
    private final CalculPerimetre perimetres;

    public DemandeController(SaisieDemandeService saisie, ConsultationDemandesService consultation,
                             CalculPerimetre perimetres) {
        this.saisie = saisie;
        this.consultation = consultation;
        this.perimetres = perimetres;
    }

    /** US-11 : saisie pour le compte d'un locataire. Répond 201 avec l'adresse de la demande créée. */
    @PostMapping
    @PreAuthorize("hasRole('GESTIONNAIRE')")
    public ResponseEntity<DemandeVue> saisirPourLeCompte(@Valid @RequestBody SaisieDemandeRequete requete) {
        DemandeVue demande = saisie.saisirPourLeCompte(requete.signalement(), requete.canal());
        return ResponseEntity.created(URI.create("/api/demandes/" + demande.numero())).body(demande);
    }

    /** US-19 : tableau des demandes, trié par échéance, éventuellement filtré par statut (code, ex. QUALIFIEE). */
    @GetMapping
    @PreAuthorize(CONSULTATION)
    public PageDemandes lister(@AuthenticationPrincipal UtilisateurConnecte compte,
                               @RequestParam(required = false) String statut,
                               @RequestParam(defaultValue = "0") int page) {
        return consultation.lister(perimetres.de(compte),
            statut == null ? null : StatutDemande.depuisCode(statut), page);
    }

    @GetMapping("/{numero}")
    @PreAuthorize(CONSULTATION)
    public DemandeVue consulter(@AuthenticationPrincipal UtilisateurConnecte compte, @PathVariable String numero) {
        return consultation.consulter(perimetres.de(compte), NumeroDemande.depuisLibelle(numero));
    }
}
