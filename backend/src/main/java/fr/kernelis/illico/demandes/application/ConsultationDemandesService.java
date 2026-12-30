package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import fr.kernelis.illico.demandes.infrastructure.DemandesDuPerimetre;
import fr.kernelis.illico.securite.domain.Perimetre;
import java.time.Clock;
import java.time.Instant;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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

    /**
     * US-22 et US-03 : une demande hors du périmètre du compte est traitée comme inexistante (404),
     * pour ne pas révéler qu'elle existe.
     */
    public DemandeVue consulter(Perimetre perimetre, NumeroDemande numero) {
        return depot.findByNumero(numero)
            .filter(demande -> ControlePerimetre.couvre(perimetre, demande))
            .map(DemandeVue::de)
            .orElseThrow(() -> new DemandeIntrouvableException(numero));
    }

    /** US-19 et US-03 : tableau des demandes du périmètre, trié par échéance, éventuellement d'un seul statut. */
    public PageDemandes lister(Perimetre perimetre, StatutDemande statut, int page) {
        Specification<Demande> criteres = DemandesDuPerimetre.dans(perimetre);
        if (statut != null) {
            criteres = criteres.and(DemandesDuPerimetre.deStatut(statut));
        }
        Specification<Demande> recherche = criteres;
        return lister(page, demandee -> depot.findAll(recherche, demandee));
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
