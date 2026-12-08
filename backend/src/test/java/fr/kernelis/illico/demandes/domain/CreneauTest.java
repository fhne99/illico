package fr.kernelis.illico.demandes.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class CreneauTest {

    private static final Instant NEUF_HEURES = Instant.parse("2027-02-01T08:00:00Z");

    @Test
    void un_creneau_qui_finit_avant_de_commencer_ou_sans_duree_est_refuse() {
        assertThatThrownBy(() -> new Creneau(NEUF_HEURES, NEUF_HEURES.minusSeconds(1800)))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Creneau(NEUF_HEURES, NEUF_HEURES))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
