package fr.kernelis.illico.patrimoine.api;

import fr.kernelis.illico.patrimoine.application.ConsultationImportsService;
import fr.kernelis.illico.patrimoine.application.LancementImport;
import fr.kernelis.illico.patrimoine.application.RapportImportVue;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-06 : l'administrateur consulte les rapports d'import et peut lancer un import sans attendre la nuit. */
@RestController
@RequestMapping("/api/imports")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class ImportController {

    private final ConsultationImportsService consultation;
    private final LancementImport lancement;

    public ImportController(ConsultationImportsService consultation, LancementImport lancement) {
        this.consultation = consultation;
        this.lancement = lancement;
    }

    @GetMapping
    public List<RapportImportVue> lister() {
        return consultation.derniersRapports();
    }

    @GetMapping("/{id}")
    public RapportImportVue consulter(@PathVariable UUID id) {
        return consultation.rapport(id);
    }

    /** Lance l'import immédiatement, par exemple après un dépôt manuel du fichier (plan de repli du PERT). */
    @PostMapping
    public RapportImportVue lancer() {
        return lancement.lancer();
    }
}
