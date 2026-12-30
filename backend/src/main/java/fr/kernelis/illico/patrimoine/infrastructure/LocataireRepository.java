package fr.kernelis.illico.patrimoine.infrastructure;

import fr.kernelis.illico.patrimoine.domain.Locataire;
import fr.kernelis.illico.patrimoine.domain.Logement;
import fr.kernelis.illico.patrimoine.domain.StatutLocataire;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocataireRepository extends JpaRepository<Locataire, UUID> {

    Optional<Locataire> findByCode(String code);

    /** Le titulaire en place d'un logement : il n'y en a qu'un, garanti par un index unique (migration V5). */
    Optional<Locataire> findByLogementAndStatut(Logement logement, StatutLocataire statut);

    Optional<Locataire> findFirstByEmailIgnoreCaseAndStatut(String email, StatutLocataire statut);
}
