package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Canal;
import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.Signalement;
import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cas d'usage de la saisie et de la consultation d'une demande.
 * C'est ici, et non dans le domaine, que l'on lit l'horloge, attribue le numéro et publie les événements.
 */
@Service
public class SaisieDemandeService {

    /** Le numéro porte l'année de saisie à Paris : une demande du 31 décembre à 23 h 30 reste de l'année en cours. */
    private static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");

    private final DemandeRepository depot;
    private final CalculEcheance calcul;
    private final Clock horloge;
    private final ApplicationEventPublisher publication;

    public SaisieDemandeService(DemandeRepository depot, CalculEcheance calcul, Clock horloge,
                                ApplicationEventPublisher publication) {
        this.depot = depot;
        this.calcul = calcul;
        this.horloge = horloge;
        this.publication = publication;
    }

    /** US-11 : un agent saisit une demande pour le compte d'un locataire qui a appelé ou s'est déplacé. */
    @Transactional
    public DemandeVue saisirPourLeCompte(Signalement signalement, Canal canal) {
        Instant maintenant = horloge.instant();
        Demande demande = Demande.saisirPourLeCompte(prochainNumero(maintenant), signalement, canal, calcul, maintenant);
        return DemandeVue.de(enregistrer(demande));
    }

    @Transactional(readOnly = true)
    public DemandeVue consulter(NumeroDemande numero) {
        return depot.findByNumero(numero)
            .map(DemandeVue::de)
            .orElseThrow(() -> new DemandeIntrouvableException(numero));
    }

    private NumeroDemande prochainNumero(Instant maintenant) {
        int annee = maintenant.atZone(FUSEAU).getYear();
        return new NumeroDemande(annee, Math.toIntExact(depot.prochaineSequence()));
    }

    /**
     * Enregistre la demande puis publie ses événements (pattern Observer). Les écouteurs qui envoient
     * un message réagiront après la validation de la transaction, pour ne jamais prévenir à tort.
     */
    private Demande enregistrer(Demande demande) {
        Demande enregistree = depot.save(demande);
        enregistree.retirerEvenements().forEach(publication::publishEvent);
        return enregistree;
    }
}
