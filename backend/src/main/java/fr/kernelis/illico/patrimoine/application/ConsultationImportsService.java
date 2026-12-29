package fr.kernelis.illico.patrimoine.application;

import fr.kernelis.illico.patrimoine.infrastructure.RapportImportRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Historique des imports, pour l'administrateur. */
@Service
@Transactional(readOnly = true)
public class ConsultationImportsService {

    private final RapportImportRepository rapports;

    public ConsultationImportsService(RapportImportRepository rapports) {
        this.rapports = rapports;
    }

    /** Les 30 derniers rapports, du plus récent au plus ancien : un mois d'imports nocturnes. */
    public List<RapportImportVue> derniersRapports() {
        return rapports.findTop30ByOrderByDemarreLeDesc().stream().map(RapportImportVue::de).toList();
    }

    public RapportImportVue rapport(UUID id) {
        return rapports.findById(id).map(RapportImportVue::de).orElseThrow(() -> new RapportIntrouvableException(id));
    }
}
