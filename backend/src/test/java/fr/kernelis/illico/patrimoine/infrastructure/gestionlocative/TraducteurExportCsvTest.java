package fr.kernelis.illico.patrimoine.infrastructure.gestionlocative;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.kernelis.illico.patrimoine.domain.TypeLogement;
import fr.kernelis.illico.patrimoine.domain.importation.ExportIllisibleException;
import fr.kernelis.illico.patrimoine.domain.importation.ExportLu;
import fr.kernelis.illico.patrimoine.domain.importation.LignePatrimoine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** La couche anticorruption : ce que l'export de l'éditeur devient dans le langage d'Illico. */
class TraducteurExportCsvTest {

    private static final String EN_TETE = String.join(";", TraducteurExportCsv.COLONNES);
    private static final String MME_LEMOINE =
        "CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-023;;2;23;T3;LOC-0142;Mme;Lemoine;Odette;06 39 98 00 01;odette.lemoine@exemple.fr";
    private static final String VACANT =
        "CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-024;;2;24;T2;;;;;;";

    private final TraducteurExportCsv traducteur = new TraducteurExportCsv();

    private ExportLu traduire(String... lignes) {
        return traducteur.traduire(EN_TETE + "\n" + String.join("\n", lignes));
    }

    @Test
    void traduit_une_ligne_dans_le_langage_d_illico() {
        ExportLu export = traduire(MME_LEMOINE);

        assertThat(export.anomalies()).isEmpty();
        LignePatrimoine ligne = export.lignes().getFirst();
        assertThat(ligne.numeroLigne()).isEqualTo(2);
        assertThat(ligne.codeResidence().valeur()).isEqualTo("CLF");
        assertThat(ligne.adresse().codePostal()).isEqualTo("33700");
        assertThat(ligne.codeLogement().valeur()).isEqualTo("CLF-023");
        assertThat(ligne.emplacement().batiment()).isNull();
        assertThat(ligne.emplacement().porte()).isEqualTo("23");
        assertThat(ligne.type()).isEqualTo(TypeLogement.T3);
        assertThat(ligne.titulaire()).hasValueSatisfying(titulaire -> {
            assertThat(titulaire.code().valeur()).isEqualTo("LOC-0142");
            assertThat(titulaire.coordonnees().nom()).isEqualTo("Lemoine");
            assertThat(titulaire.coordonnees().telephone()).isEqualTo("0639980001");
        });
    }

    @Test
    void un_logement_sans_locataire_est_vacant() {
        ExportLu export = traduire(VACANT);

        assertThat(export.anomalies()).isEmpty();
        assertThat(export.lignes().getFirst().titulaire()).isEmpty();
    }

    @Test
    void accepte_les_colonnes_dans_un_autre_ordre_un_bom_et_des_fins_de_ligne_windows() {
        String enTete = "\uFEFF" + "email;" + EN_TETE.replace(";email", "");
        String ligne = "odette.lemoine@exemple.fr;" + MME_LEMOINE.replace(";odette.lemoine@exemple.fr", "");

        ExportLu export = traducteur.traduire(enTete + "\r\n" + ligne + "\r\n");

        assertThat(export.anomalies()).isEmpty();
        assertThat(export.lignes().getFirst().titulaire().orElseThrow().coordonnees().email())
            .isEqualTo("odette.lemoine@exemple.fr");
    }

    @Test
    void lit_les_champs_entre_guillemets_avec_un_point_virgule_ou_un_guillemet() {
        ExportLu export = traduire(
            "CLF;\"Le Clos \"\"Fleuri\"\"\";\"12 rue des Lilas; bât. A\";33700;Mérignac;CLF-023;;2;23;T3;;;;;;");

        LignePatrimoine ligne = export.lignes().getFirst();
        assertThat(ligne.nomResidence()).isEqualTo("Le Clos \"Fleuri\"");
        assertThat(ligne.adresse().voie()).isEqualTo("12 rue des Lilas; bât. A");
    }

    @Test
    void ignore_les_lignes_blanches() {
        ExportLu export = traduire(MME_LEMOINE, "", "   ", VACANT);

        assertThat(export.lignesLues()).isEqualTo(2);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
        code de résidence absent | ;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-023;;2;23;T3;;;;;;                 | colonne code_residence
        code postal mal formé    | CLF;Le Clos Fleuri;12 rue des Lilas;3370;Mérignac;CLF-023;;2;23;T3;;;;;;              | code_postal
        type de logement inconnu | CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-023;;2;23;Studio;;;;;;          | colonne type_logement
        nom du locataire absent  | CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-023;;2;23;T3;LOC-1;Mme;;Odette;; | colonne nom
        téléphone mal formé      | CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-023;;2;23;T3;LOC-1;;Lemoine;;0639;  | colonne telephone
        e-mail mal formé         | CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-023;;2;23;T3;LOC-1;;Lemoine;;;odette.exemple.fr | colonne email
        colonnes manquantes      | CLF;Le Clos Fleuri;12 rue des Lilas                                                     | Nombre de colonnes
        """)
    void ecarte_une_ligne_invalide_en_nommant_la_colonne(String cas, String ligne, String motifAttendu) {
        ExportLu export = traduire(ligne.strip());

        assertThat(export.lignes()).isEmpty();
        assertThat(export.anomalies()).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.numeroLigne()).isEqualTo(2);
            assertThat(anomalie.motif()).contains(motifAttendu);
        });
    }

    /** RGPD : le rapport d'import ne recopie jamais une donnée personnelle de la ligne écartée. */
    @Test
    void le_motif_ne_recopie_pas_la_valeur_rejetee() {
        ExportLu export = traduire(MME_LEMOINE.replace("odette.lemoine@exemple.fr", "odette.lemoine-exemple.fr"));

        assertThat(export.anomalies().getFirst().motif()).doesNotContain("odette").doesNotContain("Lemoine");
    }

    @Test
    void un_logement_decrit_deux_fois_n_est_retenu_qu_une_fois() {
        ExportLu export = traduire(MME_LEMOINE, MME_LEMOINE.replace("LOC-0142", "LOC-0999"));

        assertThat(export.lignes()).hasSize(1);
        assertThat(export.anomalies()).singleElement()
            .satisfies(anomalie -> assertThat(anomalie.motif()).contains("ligne 2"));
    }

    @Test
    void un_locataire_ne_peut_etre_titulaire_de_deux_logements() {
        ExportLu export = traduire(MME_LEMOINE, MME_LEMOINE.replace("CLF-023", "CLF-025"));

        assertThat(export.lignes()).hasSize(1);
        assertThat(export.anomalies().getFirst().motif()).contains("colonne code_locataire");
    }

    @Test
    void un_fichier_vide_est_illisible() {
        assertThatThrownBy(() -> traducteur.traduire(""))
            .isInstanceOf(ExportIllisibleException.class)
            .hasMessageContaining("vide");
    }

    @Test
    void un_en_tete_different_du_format_convenu_rend_l_export_illisible() {
        assertThatThrownBy(() -> traducteur.traduire("residence;logement;locataire\nCLF;CLF-023;LOC-0142"))
            .isInstanceOf(ExportIllisibleException.class)
            .hasMessageContaining("code_residence");
    }

    @Test
    void un_export_reduit_a_son_en_tete_ne_contient_aucune_ligne() {
        assertThat(traducteur.traduire(EN_TETE).lignesLues()).isZero();
    }
}
