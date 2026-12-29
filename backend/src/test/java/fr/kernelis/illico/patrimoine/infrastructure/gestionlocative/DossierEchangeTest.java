package fr.kernelis.illico.patrimoine.infrastructure.gestionlocative;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DossierEchangeTest {

    @TempDir
    Path dossier;

    @Test
    void retient_l_export_le_plus_recent_et_ignore_les_autres_fichiers() throws IOException {
        Files.writeString(dossier.resolve("export_patrimoine_20270201.csv"), "ancien");
        Files.writeString(dossier.resolve("export_patrimoine_20270202.csv"), "récent");
        Files.writeString(dossier.resolve("notes.txt"), "à ignorer");
        Files.writeString(dossier.resolve("export_patrimoine_brouillon.csv"), "à ignorer");

        assertThat(new DossierEchange(dossier).dernierExport()).hasValueSatisfying(fichier -> {
            assertThat(fichier.nom()).isEqualTo("export_patrimoine_20270202.csv");
            assertThat(fichier.contenu()).isEqualTo("récent");
        });
    }

    @Test
    void ne_trouve_rien_dans_un_dossier_vide_ou_absent() {
        assertThat(new DossierEchange(dossier).dernierExport()).isEmpty();
        assertThat(new DossierEchange(dossier.resolve("absent")).dernierExport()).isEmpty();
    }
}
