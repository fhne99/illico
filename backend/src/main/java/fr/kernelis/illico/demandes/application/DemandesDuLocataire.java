package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US-05 : les demandes d'un locataire, pour l'export de ses données et pour leur anonymisation. */
@Service
public class DemandesDuLocataire {

    private final DemandeRepository depot;

    public DemandesDuLocataire(DemandeRepository depot) {
        this.depot = depot;
    }

    /** Ses demandes, des plus anciennes aux plus récentes, avec leur chaîne d'interventions. */
    @Transactional(readOnly = true)
    public List<DemandeVue> historique(UUID locataire) {
        return depot.findByLocataireId(locataire).stream()
            .sorted(Comparator.comparing(Demande::saisieLe))
            .map(DemandeVue::de)
            .toList();
    }

    /** Détache ses demandes et efface leur description ; renvoie leur nombre. L'historique technique reste. */
    @Transactional
    public int anonymiser(UUID locataire) {
        List<Demande> demandes = depot.findByLocataireId(locataire);
        demandes.forEach(Demande::anonymiser);
        depot.saveAll(demandes);
        return demandes.size();
    }
}
