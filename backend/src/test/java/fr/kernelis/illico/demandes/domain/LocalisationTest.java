package fr.kernelis.illico.demandes.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class LocalisationTest {

    private static final LogementId LOGEMENT = new LogementId(UUID.randomUUID());
    private static final ResidenceId RESIDENCE = new ResidenceId(UUID.randomUUID());

    @Test
    void une_demande_peut_concerner_une_partie_commune_designee_par_sa_residence_et_son_nom() {
        Localisation hall = Localisation.partieCommune(RESIDENCE, "  Hall du bâtiment B ");

        assertThat(hall.estUnePartieCommune()).isTrue();
        assertThat(hall.partieCommune()).isEqualTo("Hall du bâtiment B");
    }

    /** Une partie commune sans nom ne permettrait pas au technicien de trouver le problème. */
    @Test
    void une_partie_commune_sans_nom_est_refusee() {
        assertThatThrownBy(() -> Localisation.partieCommune(RESIDENCE, "   "))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void une_localisation_est_soit_un_logement_soit_une_partie_commune_jamais_les_deux() {
        assertThatThrownBy(() -> new Localisation(LOGEMENT, RESIDENCE, "Hall"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Localisation(null, null, null))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
