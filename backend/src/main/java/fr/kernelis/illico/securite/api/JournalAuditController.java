package fr.kernelis.illico.securite.api;

import fr.kernelis.illico.securite.application.ConsultationJournalAudit;
import fr.kernelis.illico.securite.application.PageJournalAudit;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * US-04 : le journal d'audit, consultable par l'administrateur seul.
 * Lecture seule : aucune route ne permet d'ajouter, de modifier ou de supprimer une entrée.
 */
@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class JournalAuditController {

    private final ConsultationJournalAudit consultation;

    public JournalAuditController(ConsultationJournalAudit consultation) {
        this.consultation = consultation;
    }

    @GetMapping
    public PageJournalAudit rechercher(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
        @RequestParam(required = false) String auteur,
        @RequestParam(required = false) String demande,
        @RequestParam(defaultValue = "0") int page) {
        return consultation.rechercher(du, au, auteur, demande, page);
    }
}
