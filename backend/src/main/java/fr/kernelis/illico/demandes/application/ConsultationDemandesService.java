package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lectures : une demande et sa chaîne d'interventions, ou le tableau des demandes. */
@Service
@Transactional(readOnly = true)
public class ConsultationDemandesService {

    static final int TAILLE_PAGE = 50;
    /** Les plus pressées d'abord ; le numéro départage deux échéances identiques, pour un ordre stable. */
    private static final Sort PAR_ECHEANCE = Sort.by("dateEcheance").and(Sort.by("numero"));

    private final DemandeRepository depot;
    private final Clock horloge;

    public ConsultationDemandesService(DemandeRepository depot, Clock horloge) {
        this.depot = depot;
        this.horloge = horloge;
    }

    public DemandeVue consulter(NumeroDemande numero) {
        return depot.findByNumero(numero)
            .map(DemandeVue::de)
            .orElseThrow(() -> new DemandeIntrouvableException(numero));
    }

    /** US-19 : tableau de toutes les demandes, trié par échéance. */
    public PageDemandes lister(int page) {
        return lister(page, depot::findAll);
    }

    /** US-19 : tableau des demandes d'un statut, par exemple celles à qualifier. */
    public PageDemandes lister(StatutDemande statut, int page) {
        return lister(page, demandee -> depot.findByStatut(statut, demandee));
    }

    private PageDemandes lister(int page, Function<Pageable, Page<Demande>> recherche) {
        Page<Demande> resultat = recherche.apply(PageRequest.of(Math.max(page, 0), TAILLE_PAGE, PAR_ECHEANCE));
        Instant maintenant = horloge.instant();
        return new PageDemandes(
            resultat.getContent().stream().map(demande -> DemandeResume.de(demande, maintenant)).toList(),
            resultat.getNumber(),
            resultat.getTotalPages(),
            resultat.getTotalElements());
    }
}
