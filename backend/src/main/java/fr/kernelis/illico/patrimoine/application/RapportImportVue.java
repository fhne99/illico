package fr.kernelis.illico.patrimoine.application;

import fr.kernelis.illico.patrimoine.domain.importation.RapportImport;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Un rapport d'import tel que l'API le présente à l'administrateur. */
public record RapportImportVue(
    UUID id,
    Instant demarreLe,
    String fichier,
    String statut,
    String statutLibelle,
    int lignesLues,
    int lignesCreees,
    int lignesMisesAJour,
    int lignesRejetees,
    String motif,
    List<AnomalieVue> anomalies) {

    public record AnomalieVue(int numeroLigne, String motif) {
    }

    static RapportImportVue de(RapportImport rapport) {
        return new RapportImportVue(rapport.getId(), rapport.getDemarreLe(), rapport.getFichier(),
            rapport.getStatut().name(), rapport.getStatut().libelle(), rapport.getLignesLues(),
            rapport.getLignesCreees(), rapport.getLignesMisesAJour(), rapport.getLignesRejetees(), rapport.getMotif(),
            rapport.getAnomalies().stream().map(a -> new AnomalieVue(a.numeroLigne(), a.motif())).toList());
    }
}
