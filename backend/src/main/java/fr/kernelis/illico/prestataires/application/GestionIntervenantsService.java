package fr.kernelis.illico.prestataires.application;

import fr.kernelis.illico.prestataires.domain.ActionInterditeException;
import fr.kernelis.illico.prestataires.domain.CorpsDeMetier;
import fr.kernelis.illico.prestataires.domain.DelaisContractuels;
import fr.kernelis.illico.prestataires.domain.Intervenant;
import fr.kernelis.illico.prestataires.domain.Technicien;
import fr.kernelis.illico.prestataires.infrastructure.IntervenantRepository;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-08 : l'administrateur enregistre les entreprises prestataires, leurs corps de métier, leurs délais
 * contractuels et leurs techniciens, et met fin à un contrat. Les événements de l'agrégat sont publiés
 * dans la même transaction : la désactivation des comptes réussit ou échoue avec celle de l'entreprise.
 */
@Service
@Transactional
public class GestionIntervenantsService {

    private final IntervenantRepository depot;
    private final ApplicationEventPublisher publication;

    public GestionIntervenantsService(IntervenantRepository depot, ApplicationEventPublisher publication) {
        this.depot = depot;
        this.publication = publication;
    }

    @Transactional(readOnly = true)
    public List<IntervenantVue> lister() {
        return depot.findAllPourLAdministration().stream().map(IntervenantVue::de).toList();
    }

    @Transactional(readOnly = true)
    public IntervenantVue consulter(UUID id) {
        return IntervenantVue.de(charger(id));
    }

    /** US-03 : l'entreprise (ou la régie) d'un technicien, pour son périmètre ; vide si son contrat a pris fin. */
    @Transactional(readOnly = true)
    public Optional<UUID> intervenantDuTechnicien(String identifiant) {
        return identifiant == null ? Optional.empty()
            : depot.intervenantActifDuTechnicien(identifiant.strip().toLowerCase(Locale.ROOT));
    }

    public IntervenantVue enregistrerPrestataire(String nom, Set<CorpsDeMetier> corps, DelaisContractuels delais) {
        if (nom != null && depot.existsByNomIgnoreCase(nom.strip())) {
            throw new ActionInterditeException("Un intervenant porte déjà ce nom");
        }
        return IntervenantVue.de(depot.save(Intervenant.prestataire(nom, corps, delais)));
    }

    public IntervenantVue modifier(UUID id, String nom, Set<CorpsDeMetier> corps, DelaisContractuels delais) {
        Intervenant intervenant = charger(id);
        if (nom != null && depot.existsByNomIgnoreCaseAndIdNot(nom.strip(), id)) {
            throw new ActionInterditeException("Un intervenant porte déjà ce nom");
        }
        intervenant.modifier(nom, corps, delais);
        return enregistrer(intervenant);
    }

    public IntervenantVue ajouterTechnicien(UUID id, String nom, String prenom, String identifiant) {
        Intervenant intervenant = charger(id);
        if (depot.technicienDejaRattache(Technicien.identifiantNormalise(identifiant))) {
            throw new ActionInterditeException(
                "Ce technicien est déjà rattaché à un intervenant : un technicien n'appartient qu'à un seul");
        }
        intervenant.ajouterTechnicien(nom, prenom, identifiant);
        return enregistrer(intervenant);
    }

    public IntervenantVue desactiver(UUID id) {
        Intervenant intervenant = charger(id);
        intervenant.desactiver();
        return enregistrer(intervenant);
    }

    private Intervenant charger(UUID id) {
        return depot.findById(id).orElseThrow(() -> new IntervenantIntrouvableException(id));
    }

    /** Enregistre puis publie les événements de l'agrégat (pattern Observer), comme pour les demandes. */
    private IntervenantVue enregistrer(Intervenant intervenant) {
        Intervenant enregistre = depot.save(intervenant);
        enregistre.retirerEvenements().forEach(publication::publishEvent);
        return IntervenantVue.de(enregistre);
    }
}
