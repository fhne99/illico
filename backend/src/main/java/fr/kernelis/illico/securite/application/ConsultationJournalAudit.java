package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.infrastructure.EntreeAuditRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-04 : l'administrateur consulte le journal d'audit, filtré par période, auteur ou objet (demande, compte). */
@Service
@Transactional(readOnly = true)
public class ConsultationJournalAudit {

    static final int TAILLE_PAGE = 50;
    /** Les dates saisies sont des jours à Paris : « du 1er au 31 » couvre le 31 jusqu'à minuit, heure de Paris. */
    private static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");

    private final EntreeAuditRepository depot;

    public ConsultationJournalAudit(EntreeAuditRepository depot) {
        this.depot = depot;
    }

    /**
     * @param du        premier jour inclus, ou null
     * @param au        dernier jour inclus, ou null
     * @param auteur    partie de l'identifiant de l'auteur, ou null
     * @param reference numéro exact de la demande, ou adresse exacte du compte (US-07), ou null
     */
    public PageJournalAudit rechercher(LocalDate du, LocalDate au, String auteur, String reference, int page) {
        Instant depuis = du == null ? null : du.atStartOfDay(FUSEAU).toInstant();
        Instant jusqua = au == null ? null : au.plusDays(1).atStartOfDay(FUSEAU).toInstant();
        var resultat = depot.rechercher(depuis, jusqua, auteur, reference,
            PageRequest.of(Math.max(page, 0), TAILLE_PAGE));
        return new PageJournalAudit(
            resultat.getContent().stream().map(EntreeAuditVue::de).toList(),
            resultat.getNumber(),
            resultat.getTotalPages(),
            resultat.getTotalElements());
    }
}
