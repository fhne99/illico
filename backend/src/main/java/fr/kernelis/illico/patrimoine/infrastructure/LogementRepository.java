package fr.kernelis.illico.patrimoine.infrastructure;

import fr.kernelis.illico.patrimoine.domain.Logement;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LogementRepository extends JpaRepository<Logement, UUID> {

    Optional<Logement> findByCode(String code);
}
