package fr.kernelis.illico.demandes.domain.statut;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class StatutDemandeTest {

    /** Le code est enregistré en base : chaque statut doit se relire à l'identique, sans exception. */
    @Test
    void chaque_statut_se_relit_depuis_son_code() {
        List<StatutDemande> tous = List.of(StatutDemande.NOUVELLE, StatutDemande.QUALIFIEE, StatutDemande.PLANIFIEE,
            StatutDemande.EN_COURS, StatutDemande.TERMINEE, StatutDemande.CLOSE);

        for (StatutDemande statut : tous) {
            assertThat(StatutDemande.depuisCode(statut.code())).isEqualTo(statut);
        }
    }

    @Test
    void un_code_inconnu_est_refuse() {
        assertThatThrownBy(() -> StatutDemande.depuisCode("ANNULEE"))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
