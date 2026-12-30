package fr.kernelis.illico.patrimoine.application;

import fr.kernelis.illico.patrimoine.domain.Locataire;
import fr.kernelis.illico.patrimoine.domain.StatutLocataire;
import fr.kernelis.illico.patrimoine.infrastructure.LocataireRepository;
import fr.kernelis.illico.patrimoine.infrastructure.LogementRepository;
import fr.kernelis.illico.patrimoine.infrastructure.ResidenceRepository;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lectures du patrimoine pour les autres contextes, sans leur ouvrir les dépôts (Open Host Service). */
@Service
@Transactional(readOnly = true)
public class ConsultationPatrimoine {

    private final ResidenceRepository residences;
    private final LogementRepository logements;
    private final LocataireRepository locataires;

    public ConsultationPatrimoine(ResidenceRepository residences, LogementRepository logements,
                                  LocataireRepository locataires) {
        this.residences = residences;
        this.logements = logements;
        this.locataires = locataires;
    }

    /** Une résidence et ses logements, désignée par le code du logiciel de gestion locative. */
    public record ResidenceEtLogements(UUID id, Set<UUID> logements) {
    }

    public Optional<ResidenceEtLogements> residence(String code) {
        return residences.findByCode(code)
            .map(residence -> new ResidenceEtLogements(residence.getId(),
                Set.copyOf(logements.idsDeLaResidence(residence.getId()))));
    }

    /**
     * Le logement dont la personne est titulaire du bail, d'après l'adresse électronique de l'import.
     * L'activation du compte par code (US-09) rendra ce rattachement formel.
     */
    /** US-05 : le titulaire du bail en place dans ce logement, à rattacher à une demande saisie. */
    public Optional<UUID> locataireEnPlace(UUID logementId) {
        return logements.findById(logementId)
            .flatMap(logement -> locataires.findByLogementAndStatut(logement, StatutLocataire.EN_PLACE))
            .map(Locataire::getId);
    }

    public Optional<UUID> logementDuLocataire(String email) {
        return locataires.findFirstByEmailIgnoreCaseAndStatut(email, StatutLocataire.EN_PLACE)
            .map(locataire -> locataire.getLogement().getId());
    }
}
