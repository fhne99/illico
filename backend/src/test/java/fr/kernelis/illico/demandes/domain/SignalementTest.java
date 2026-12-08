package fr.kernelis.illico.demandes.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class SignalementTest {

    private static final Localisation LOGEMENT = Localisation.logement(new LogementId(UUID.randomUUID()));

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void un_signalement_sans_description_est_refuse(String description) {
        assertThatThrownBy(() -> new Signalement(LOGEMENT, description, Categorie.PLOMBERIE, Urgence.NORMALE))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void une_description_trop_longue_est_refusee() {
        String description = "a".repeat(Signalement.LONGUEUR_MAX_DESCRIPTION + 1);

        assertThatThrownBy(() -> new Signalement(LOGEMENT, description, Categorie.PLOMBERIE, Urgence.NORMALE))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
