package fr.kernelis.illico.securite.infrastructure;

import fr.kernelis.illico.securite.domain.IdentifiantNormalise;
import fr.kernelis.illico.securite.domain.Utilisateur;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, UUID> {

    /** Le type du paramètre garantit que l'identifiant cherché est normalisé. */
    Optional<Utilisateur> findByIdentifiant(IdentifiantNormalise identifiant);
}
