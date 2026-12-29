package fr.kernelis.illico.patrimoine.infrastructure;

import fr.kernelis.illico.patrimoine.domain.importation.RapportImport;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RapportImportRepository extends JpaRepository<RapportImport, UUID> {

    List<RapportImport> findTop30ByOrderByDemarreLeDesc();
}
