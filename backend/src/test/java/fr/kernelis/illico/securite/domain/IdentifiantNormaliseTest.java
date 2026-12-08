package fr.kernelis.illico.securite.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class IdentifiantNormaliseTest {

    /** Sans normalisation, « Sophie.Martin » et « sophie.martin » donneraient deux comptes distincts. */
    @Test
    void l_identifiant_est_conserve_sans_espaces_ni_majuscules() {
        IdentifiantNormalise identifiant = new IdentifiantNormalise("  Sophie.Martin@Logis-Estuaire.fr ");

        assertThat(identifiant.valeur()).isEqualTo("sophie.martin@logis-estuaire.fr");
    }

    /** Value object : deux saisies du même identifiant sont égales, quelle que soit leur casse. */
    @Test
    void deux_saisies_du_meme_identifiant_sont_egales() {
        assertThat(new IdentifiantNormalise("SOPHIE.MARTIN@logis-estuaire.fr"))
            .isEqualTo(new IdentifiantNormalise("sophie.martin@logis-estuaire.fr"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void un_identifiant_absent_ou_vide_est_refuse(String saisie) {
        assertThatThrownBy(() -> new IdentifiantNormalise(saisie))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
