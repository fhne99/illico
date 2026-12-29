package fr.kernelis.illico.patrimoine.domain.importation;

/**
 * Règle de US-06 : un export vide, ou dont plus de 5 % des lignes sont en anomalie, n'est pas importé.
 * Mieux vaut garder le patrimoine de la veille que d'en écraser une partie avec un export défectueux.
 */
public sealed interface DecisionImport {

    /** Part maximale de lignes en anomalie, en pourcentage, pour que l'import ait lieu. */
    int SEUIL_ANOMALIES_POURCENT = 5;

    record Accepte() implements DecisionImport {
    }

    record Refuse(String motif) implements DecisionImport {
    }

    static DecisionImport pour(ExportLu export) {
        int lues = export.lignesLues();
        if (lues == 0) {
            return new Refuse("L'export ne contient aucune ligne");
        }
        int rejetees = export.anomalies().size();
        // Comparaison en entiers : rejetées / lues > 5 % s'écrit rejetées × 100 > 5 × lues
        if (rejetees * 100L > (long) SEUIL_ANOMALIES_POURCENT * lues) {
            return new Refuse("%d lignes sur %d sont en anomalie, au-delà du seuil de %d %%"
                .formatted(rejetees, lues, SEUIL_ANOMALIES_POURCENT));
        }
        return new Accepte();
    }
}
