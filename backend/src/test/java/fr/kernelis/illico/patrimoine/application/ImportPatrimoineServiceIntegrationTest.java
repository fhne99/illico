package fr.kernelis.illico.patrimoine.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.patrimoine.application.ExportGestionLocative.FichierExport;
import fr.kernelis.illico.patrimoine.domain.Locataire;
import fr.kernelis.illico.patrimoine.domain.StatutLocataire;
import fr.kernelis.illico.patrimoine.domain.importation.RapportImport;
import fr.kernelis.illico.patrimoine.domain.importation.StatutImport;
import fr.kernelis.illico.patrimoine.infrastructure.LocataireRepository;
import fr.kernelis.illico.patrimoine.infrastructure.LogementRepository;
import fr.kernelis.illico.patrimoine.infrastructure.RapportImportRepository;
import fr.kernelis.illico.patrimoine.infrastructure.ResidenceRepository;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** US-06 de bout en bout côté serveur : export, couche anticorruption, règles d'import, base de données. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ImportPatrimoineServiceIntegrationTest {

    private static final String EN_TETE = "code_residence;nom_residence;adresse;code_postal;ville;code_logement;batiment;"
        + "etage;porte;type_logement;code_locataire;civilite;nom;prenom;telephone;email";
    private static final String LEMOINE =
        "CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-023;;2;23;T3;LOC-0142;Mme;Lemoine;Odette;0639980001;";
    private static final String BERNARD =
        "CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-024;;2;24;T2;LOC-0143;M.;Bernard;Paul;;";
    private static final String TILLEULS_VACANT =
        "TIL;Les Tilleuls;4 allée des Tilleuls;33600;Pessac;TIL-A07;A;1;7;T4;;;;;;";

    @MockitoBean
    private ExportGestionLocative source;

    @MockitoBean
    private AlerteImport alerte;

    @Autowired
    private ImportPatrimoineService importation;

    @Autowired
    private ResidenceRepository residences;

    @Autowired
    private LogementRepository logements;

    @Autowired
    private LocataireRepository locataires;

    @Autowired
    private RapportImportRepository rapports;

    @AfterEach
    void nettoyer() {
        locataires.deleteAll();
        logements.deleteAll();
        residences.deleteAll();
        rapports.deleteAll();
    }

    private RapportImport importer(String... lignes) {
        when(source.dernierExport()).thenReturn(Optional.of(
            new FichierExport("export_patrimoine_20270201.csv", EN_TETE + "\n" + String.join("\n", lignes))));
        return importation.importer();
    }

    private Locataire locataire(String code) {
        return locataires.findByCode(code).orElseThrow();
    }

    @Test
    void un_export_conforme_cree_residences_logements_et_locataires() {
        RapportImport rapport = importer(LEMOINE, BERNARD, TILLEULS_VACANT);

        assertThat(rapport.getStatut()).isEqualTo(StatutImport.REUSSI);
        assertThat(rapport.getLignesLues()).isEqualTo(3);
        assertThat(rapport.getLignesCreees()).isEqualTo(3);
        assertThat(rapport.getLignesRejetees()).isZero();
        assertThat(residences.count()).isEqualTo(2);
        assertThat(logements.count()).isEqualTo(3);
        assertThat(locataire("LOC-0142").getStatut()).isEqualTo(StatutLocataire.EN_PLACE);
        verify(alerte, never()).signaler(any());
    }

    @Test
    void un_deuxieme_import_met_a_jour_sans_rien_creer_en_double() {
        importer(LEMOINE, BERNARD);

        RapportImport rapport = importer(LEMOINE.replace("0639980001", "0639980009"), BERNARD);

        assertThat(rapport.getLignesCreees()).isZero();
        assertThat(rapport.getLignesMisesAJour()).isEqualTo(2);
        assertThat(logements.count()).isEqualTo(2);
        assertThat(locataires.count()).isEqualTo(2);
        assertThat(locataire("LOC-0142").getTelephone()).isEqualTo("0639980009");
    }

    @Test
    void quand_le_titulaire_change_l_ancien_part_et_le_nouveau_s_installe() {
        importer(LEMOINE);

        importer(LEMOINE.replace("LOC-0142;Mme;Lemoine;Odette;0639980001", "LOC-0200;M.;Garcia;Luis;0639980020"));

        assertThat(locataire("LOC-0142").getStatut()).isEqualTo(StatutLocataire.PARTI);
        assertThat(locataire("LOC-0200").getStatut()).isEqualTo(StatutLocataire.EN_PLACE);
        assertThat(locataire("LOC-0200").getLogement().getId()).isEqualTo(locataire("LOC-0142").getLogement().getId());
    }

    @Test
    void un_logement_devenu_vacant_libere_son_ancien_titulaire() {
        importer(LEMOINE);

        importer("CLF;Le Clos Fleuri;12 rue des Lilas;33700;Mérignac;CLF-023;;2;23;T3;;;;;;");

        assertThat(locataire("LOC-0142").getStatut()).isEqualTo(StatutLocataire.PARTI);
    }

    @Test
    void sous_le_seuil_les_lignes_valides_sont_importees_et_les_autres_signalees() {
        String[] lignes = new String[21];
        for (int i = 0; i < 20; i++) {
            lignes[i] = TILLEULS_VACANT.replace("TIL-A07", "TIL-A%02d".formatted(i));
        }
        lignes[20] = TILLEULS_VACANT.replace("T4", "Studio");

        RapportImport rapport = importer(lignes);

        assertThat(rapport.getStatut()).isEqualTo(StatutImport.REUSSI);
        assertThat(rapport.getLignesCreees()).isEqualTo(20);
        assertThat(rapport.getLignesRejetees()).isEqualTo(1);
        assertThat(rapport.getAnomalies()).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.numeroLigne()).isEqualTo(22);
            assertThat(anomalie.motif()).contains("type_logement");
        });
    }

    @Test
    void au_dela_de_cinq_pour_cent_d_anomalies_rien_n_est_modifie_et_une_alerte_part() {
        importer(LEMOINE);

        RapportImport rapport = importer(LEMOINE.replace("0639980001", "0639980009"), BERNARD.replace("T2", "Studio"));

        assertThat(rapport.getStatut()).isEqualTo(StatutImport.REFUSE);
        assertThat(rapport.getLignesRejetees()).isEqualTo(1);
        assertThat(locataire("LOC-0142").getTelephone()).isEqualTo("0639980001");
        assertThat(logements.count()).isEqualTo(1);
        verify(alerte).signaler(rapport);
    }

    @Test
    void un_export_illisible_ne_modifie_rien_et_declenche_une_alerte() {
        when(source.dernierExport()).thenReturn(Optional.of(
            new FichierExport("export_patrimoine_20270201.csv", "residence;logement\nCLF;CLF-023")));

        RapportImport rapport = importation.importer();

        assertThat(rapport.getStatut()).isEqualTo(StatutImport.ECHEC);
        assertThat(rapport.getMotif()).contains("en-tête");
        assertThat(residences.count()).isZero();
        verify(alerte).signaler(rapport);
    }

    @Test
    void sans_export_depose_l_import_echoue_et_previent_l_exploitation() {
        when(source.dernierExport()).thenReturn(Optional.empty());

        RapportImport rapport = importation.importer();

        assertThat(rapport.getStatut()).isEqualTo(StatutImport.ECHEC);
        assertThat(rapport.getFichier()).isNull();
        verify(alerte).signaler(rapport);
    }
}
