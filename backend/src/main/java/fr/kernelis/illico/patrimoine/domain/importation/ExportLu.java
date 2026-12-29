package fr.kernelis.illico.patrimoine.domain.importation;

import java.util.List;

/** Le résultat de la lecture d'un export : les lignes valides, les lignes écartées, et le nombre de lignes lues. */
public record ExportLu(List<LignePatrimoine> lignes, List<Anomalie> anomalies) {

    public ExportLu {
        lignes = List.copyOf(lignes);
        anomalies = List.copyOf(anomalies);
    }

    public int lignesLues() {
        return lignes.size() + anomalies.size();
    }
}
