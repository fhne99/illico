package fr.kernelis.illico.rgpd.api;

import fr.kernelis.illico.patrimoine.application.FicheLocataire;
import fr.kernelis.illico.rgpd.application.DroitsDesLocataires;
import fr.kernelis.illico.rgpd.application.ExportDonneesLocataire;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

/** US-05 : l'administrateur répond aux demandes d'exercice de droits des locataires (RGPD). */
@RestController
@RequestMapping("/api/locataires")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class LocataireController {

    private final DroitsDesLocataires droits;
    private final JsonMapper json;

    public LocataireController(DroitsDesLocataires droits, JsonMapper json) {
        this.droits = droits;
        this.json = json;
    }

    @GetMapping
    public List<FicheLocataire> rechercher(@RequestParam(defaultValue = "") String recherche) {
        return droits.rechercher(recherche);
    }

    @GetMapping("/{id}")
    public DroitsDesLocataires.Situation consulter(@PathVariable UUID id) {
        return droits.consulter(id);
    }

    /**
     * Un fichier à télécharger, nommé d'après le code du locataire (jamais d'après son nom),
     * et indenté pour se lire sans outil.
     */
    @GetMapping("/{id}/export")
    public ResponseEntity<String> exporter(@PathVariable UUID id) {
        ExportDonneesLocataire export = droits.exporter(id);
        String nom = "donnees-" + export.locataire().code().replaceAll("[^A-Za-z0-9_-]", "_") + ".json";
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nom).build().toString())
            // Des données personnelles : ni le navigateur ni un proxy ne doivent en garder copie
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .contentType(new MediaType(MediaType.APPLICATION_JSON, java.nio.charset.StandardCharsets.UTF_8))
            .body(json.writerWithDefaultPrettyPrinter().writeValueAsString(export));
    }

    @PostMapping("/{id}/effacement")
    public DroitsDesLocataires.Effacement effacer(@PathVariable UUID id, @Valid @RequestBody EffacementRequete requete) {
        return droits.effacer(id, requete.confirmation());
    }
}
