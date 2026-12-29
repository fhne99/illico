package fr.kernelis.illico.patrimoine.domain.importation;

import static org.assertj.core.api.Assertions.assertThat;

import fr.kernelis.illico.patrimoine.domain.Adresse;
import fr.kernelis.illico.patrimoine.domain.CodeExterne;
import fr.kernelis.illico.patrimoine.domain.Emplacement;
import fr.kernelis.illico.patrimoine.domain.TypeLogement;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Critère de US-06 : vide ou plus de 5 % de lignes en anomalie, rien n'est importé. */
class DecisionImportTest {

    private static final LignePatrimoine LIGNE = new LignePatrimoine(2, new CodeExterne("CLF"), "Le Clos Fleuri",
        new Adresse("12 rue des Lilas", "33700", "Mérignac"), new CodeExterne("CLF-023"),
        new Emplacement(null, "2", "23"), TypeLogement.T3, Optional.empty());

    private static ExportLu export(int valides, int rejetees) {
        return new ExportLu(Collections.nCopies(valides, LIGNE),
            Collections.nCopies(rejetees, new Anomalie(3, "Type de logement inconnu (colonne type_logement)")));
    }

    @Test
    void un_export_vide_est_refuse() {
        assertThat(DecisionImport.pour(new ExportLu(List.of(), List.of())))
            .isInstanceOfSatisfying(DecisionImport.Refuse.class,
                refus -> assertThat(refus.motif()).contains("aucune ligne"));
    }

    @Test
    void un_export_sans_anomalie_est_accepte() {
        assertThat(DecisionImport.pour(export(3, 0))).isInstanceOf(DecisionImport.Accepte.class);
    }

    @Test
    void cinq_pour_cent_d_anomalies_sont_tolerees() {
        assertThat(DecisionImport.pour(export(95, 5))).isInstanceOf(DecisionImport.Accepte.class);
    }

    @Test
    void au_dela_de_cinq_pour_cent_l_export_est_refuse() {
        assertThat(DecisionImport.pour(export(94, 6)))
            .isInstanceOfSatisfying(DecisionImport.Refuse.class,
                refus -> assertThat(refus.motif()).contains("6 lignes sur 100"));
    }

    @Test
    void sur_un_petit_export_une_seule_anomalie_peut_suffire_a_le_refuser() {
        assertThat(DecisionImport.pour(export(19, 1))).isInstanceOf(DecisionImport.Accepte.class);
        assertThat(DecisionImport.pour(export(18, 1))).isInstanceOf(DecisionImport.Refuse.class);
    }

    @Test
    void un_export_dont_toutes_les_lignes_sont_en_anomalie_est_refuse() {
        assertThat(DecisionImport.pour(export(0, 4))).isInstanceOf(DecisionImport.Refuse.class);
    }
}
