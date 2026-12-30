package fr.kernelis.illico.prestataires.api;

import fr.kernelis.illico.prestataires.application.GestionIntervenantsService;
import fr.kernelis.illico.prestataires.application.IntervenantVue;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-08 : l'administrateur gère la régie et les entreprises prestataires. */
@RestController
@RequestMapping("/api/intervenants")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class IntervenantController {

    private final GestionIntervenantsService gestion;

    public IntervenantController(GestionIntervenantsService gestion) {
        this.gestion = gestion;
    }

    @GetMapping
    public List<IntervenantVue> lister() {
        return gestion.lister();
    }

    @GetMapping("/{id}")
    public IntervenantVue consulter(@PathVariable UUID id) {
        return gestion.consulter(id);
    }

    /** Enregistre une entreprise prestataire ; la régie existe d'office. */
    @PostMapping
    public ResponseEntity<IntervenantVue> enregistrer(@Valid @RequestBody IntervenantRequete requete) {
        IntervenantVue cree = gestion.enregistrerPrestataire(requete.nom(), requete.corpsDeMetier(),
            requete.delaisContractuels());
        return ResponseEntity.created(URI.create("/api/intervenants/" + cree.id())).body(cree);
    }

    @PutMapping("/{id}")
    public IntervenantVue modifier(@PathVariable UUID id, @Valid @RequestBody IntervenantRequete requete) {
        return gestion.modifier(id, requete.nom(), requete.corpsDeMetier(), requete.delaisContractuels());
    }

    @PostMapping("/{id}/techniciens")
    public IntervenantVue ajouterTechnicien(@PathVariable UUID id, @Valid @RequestBody TechnicienRequete requete) {
        return gestion.ajouterTechnicien(id, requete.nom(), requete.prenom(), requete.identifiant());
    }

    /** Fin du contrat : l'entreprise et les comptes de ses techniciens sont désactivés. */
    @PostMapping("/{id}/desactivation")
    public IntervenantVue desactiver(@PathVariable UUID id) {
        return gestion.desactiver(id);
    }
}
