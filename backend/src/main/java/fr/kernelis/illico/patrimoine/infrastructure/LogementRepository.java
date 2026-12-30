package fr.kernelis.illico.patrimoine.infrastructure;

import fr.kernelis.illico.patrimoine.domain.Logement;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LogementRepository extends JpaRepository<Logement, UUID> {

    Optional<Logement> findByCode(String code);

    @Query("select l.id from Logement l where l.residence.id = :residenceId")
    List<UUID> idsDeLaResidence(UUID residenceId);
}
