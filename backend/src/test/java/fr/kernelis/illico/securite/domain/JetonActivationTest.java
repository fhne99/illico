package fr.kernelis.illico.securite.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JetonActivationTest {

    private static final Instant EMIS_LE = Instant.parse("2027-02-01T09:00:00Z");

    private final JetonActivation jeton = JetonActivation.emettre(UUID.randomUUID(), "a".repeat(64), "SECRET", EMIS_LE);

    @Test
    void un_lien_est_valable_sept_jours() {
        assertThat(jeton.estUtilisable(EMIS_LE.plus(Duration.ofDays(7)).minusSeconds(1))).isTrue();
        assertThat(jeton.estUtilisable(EMIS_LE.plus(Duration.ofDays(7)))).isFalse();
    }

    @Test
    void un_lien_ne_sert_qu_une_fois() {
        jeton.utiliser(EMIS_LE.plusSeconds(60));

        assertThat(jeton.estUtilisable(EMIS_LE.plusSeconds(120))).isFalse();
        assertThatThrownBy(() -> jeton.utiliser(EMIS_LE.plusSeconds(120))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void un_lien_annule_ne_sert_plus() {
        jeton.annuler(EMIS_LE.plusSeconds(60));

        assertThat(jeton.estUtilisable(EMIS_LE.plusSeconds(120))).isFalse();
    }
}
