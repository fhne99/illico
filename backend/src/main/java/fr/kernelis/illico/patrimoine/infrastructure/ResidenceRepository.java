package fr.kernelis.illico.patrimoine.infrastructure;

import fr.kernelis.illico.patrimoine.domain.Residence;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResidenceRepository extends JpaRepository<Residence, UUID> {

    Optional<Residence> findByCode(String code);
}
