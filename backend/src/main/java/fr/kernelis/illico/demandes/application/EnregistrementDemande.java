package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Enregistre une demande puis publie ses événements du domaine (pattern Observer).
 * Partagé par tous les cas d'usage qui modifient une demande : aucun ne peut oublier de publier.
 * Les écouteurs qui envoient un message réagiront après la validation de la transaction.
 */
@Component
class EnregistrementDemande {

    private final DemandeRepository depot;
    private final ApplicationEventPublisher publication;

    EnregistrementDemande(DemandeRepository depot, ApplicationEventPublisher publication) {
        this.depot = depot;
        this.publication = publication;
    }

    Demande enregistrer(Demande demande) {
        Demande enregistree = depot.save(demande);
        enregistree.retirerEvenements().forEach(publication::publishEvent);
        return enregistree;
    }
}
