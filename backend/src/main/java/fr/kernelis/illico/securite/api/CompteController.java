package fr.kernelis.illico.securite.api;

import fr.kernelis.illico.securite.application.CompteVue;
import fr.kernelis.illico.securite.application.GestionComptesService;
import fr.kernelis.illico.securite.application.ResultatEnvoi;
import fr.kernelis.illico.securite.application.UtilisateurConnecte;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** US-07 : l'administrateur gère les comptes des agents et des techniciens. */
@RestController
@RequestMapping("/api/comptes")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class CompteController {

    private final GestionComptesService gestion;

    public CompteController(GestionComptesService gestion) {
        this.gestion = gestion;
    }

    @GetMapping
    public List<CompteVue> lister() {
        return gestion.lister();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResultatEnvoi creer(@Valid @RequestBody CompteRequete requete) {
        return gestion.creer(requete.identifiant(), requete.role(), requete.codeResidence());
    }

    @PutMapping("/{id}")
    public CompteVue modifier(@PathVariable UUID id, @Valid @RequestBody ModificationCompteRequete requete,
                              @AuthenticationPrincipal UtilisateurConnecte auteur) {
        return gestion.modifier(id, requete.role(), requete.codeResidence(), auteur == null ? null : auteur.id());
    }

    @PostMapping("/{id}/desactivation")
    public CompteVue desactiver(@PathVariable UUID id, @AuthenticationPrincipal UtilisateurConnecte auteur) {
        return gestion.desactiver(id, auteur == null ? null : auteur.id());
    }

    @PostMapping("/{id}/lien-activation")
    public ResultatEnvoi renvoyerLien(@PathVariable UUID id) {
        return gestion.renvoyerLien(id);
    }
}
