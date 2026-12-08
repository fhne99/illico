package fr.kernelis.illico.demandes.api;

import fr.kernelis.illico.demandes.application.DemandeIntrouvableException;
import fr.kernelis.illico.demandes.application.DemandeVue;
import fr.kernelis.illico.demandes.application.SaisieDemandeService;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Saisie et consultation des demandes par les gestionnaires.
 * La saisie en ligne par le locataire (US-10) viendra avec le référentiel du patrimoine :
 * il faudra alors vérifier que le logement est bien le sien.
 */
@RestController
@RequestMapping("/api/demandes")
@PreAuthorize("hasRole('GESTIONNAIRE')")
// Classe et méthodes publiques : la sécurité par méthode s'applique de façon certaine aux méthodes publiques
public class DemandeController {

    private final SaisieDemandeService service;

    public DemandeController(SaisieDemandeService service) {
        this.service = service;
    }

    /** US-11 : saisie pour le compte d'un locataire. Répond 201 avec l'adresse de la demande créée. */
    @PostMapping
    public ResponseEntity<DemandeVue> saisirPourLeCompte(@Valid @RequestBody SaisieDemandeRequete requete) {
        DemandeVue demande = service.saisirPourLeCompte(requete.signalement(), requete.canal());
        return ResponseEntity.created(URI.create("/api/demandes/" + demande.numero())).body(demande);
    }

    @GetMapping("/{numero}")
    public DemandeVue consulter(@PathVariable String numero) {
        return service.consulter(NumeroDemande.depuisLibelle(numero));
    }

    /** Une règle métier refusée : le message du domaine est clair et ne révèle rien de sensible. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail requeteRefusee(IllegalArgumentException refus) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, refus.getMessage());
    }

    @ExceptionHandler(DemandeIntrouvableException.class)
    public ProblemDetail demandeIntrouvable(DemandeIntrouvableException introuvable) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, introuvable.getMessage());
    }
}
