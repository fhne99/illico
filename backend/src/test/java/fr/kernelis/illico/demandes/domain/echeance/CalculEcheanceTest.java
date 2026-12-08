package fr.kernelis.illico.demandes.domain.echeance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculEcheanceTest {

    /** Lundi 1er février 2027, 9 h à Paris. */
    private static final Instant LUNDI_9H = Instant.parse("2027-02-01T08:00:00Z");

    private final CalculEcheance calcul = CalculEcheance.parDefaut();

    @Test
    void une_urgence_immediate_doit_etre_resolue_sous_24_heures() {
        assertThat(calcul.calculer(Urgence.IMMEDIATE, LUNDI_9H).date())
            .isEqualTo(Instant.parse("2027-02-02T08:00:00Z"));
    }

    @Test
    void une_urgence_doit_etre_resolue_sous_72_heures() {
        assertThat(calcul.calculer(Urgence.URGENTE, LUNDI_9H).date())
            .isEqualTo(Instant.parse("2027-02-04T08:00:00Z"));
    }

    /** Quinze jours ouvrés font trois semaines : les samedis et dimanches ne comptent pas. */
    @Test
    void une_demande_normale_doit_etre_resolue_sous_quinze_jours_ouvres() {
        Instant vendredi9h = Instant.parse("2027-02-05T08:00:00Z");

        assertThat(calcul.calculer(Urgence.NORMALE, LUNDI_9H).date())
            .isEqualTo(Instant.parse("2027-02-22T08:00:00Z"));
        assertThat(calcul.calculer(Urgence.NORMALE, vendredi9h).date())
            .isEqualTo(Instant.parse("2027-02-26T08:00:00Z"));
    }

    /** Les jours sont comptés à l'heure de Paris : le passage à l'heure d'été ne décale pas l'échéance. */
    @Test
    void le_passage_a_l_heure_d_ete_ne_decale_pas_l_heure_de_l_echeance() {
        Instant lundi22Mars9h = Instant.parse("2027-03-22T08:00:00Z");

        assertThat(calcul.calculer(Urgence.NORMALE, lundi22Mars9h).date())
            .isEqualTo(Instant.parse("2027-04-12T07:00:00Z"));
    }

    /** Une urgence sans règle serait découverte trop tard, sur une vraie demande : on la refuse au démarrage. */
    @Test
    void chaque_urgence_doit_avoir_exactement_une_regle() {
        assertThatThrownBy(() -> new CalculEcheance(List.of(new RegleImmediate(), new RegleUrgente())))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CalculEcheance(
            List.of(new RegleImmediate(), new RegleUrgente(), new RegleNormale(), new RegleUrgente())))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
