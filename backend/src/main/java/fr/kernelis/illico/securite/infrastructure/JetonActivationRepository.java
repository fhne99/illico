package fr.kernelis.illico.securite.infrastructure;

import fr.kernelis.illico.securite.domain.JetonActivation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JetonActivationRepository extends JpaRepository<JetonActivation, UUID> {

    Optional<JetonActivation> findByEmpreinte(String empreinte);

    /** Les liens encore en vigueur d'un compte : un nouveau lien, ou la désactivation, les annule. */
    List<JetonActivation> findByUtilisateurIdAndUtiliseLeIsNullAndAnnuleLeIsNull(UUID utilisateurId);
}
