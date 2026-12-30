package fr.kernelis.illico.securite.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PolitiqueMotDePasseTest {

    private static final IdentifiantNormalise JULIE = new IdentifiantNormalise("julie.morel@logis-estuaire.fr");

    @Test
    void douze_caracteres_suffisent_sans_obligation_de_melanger_les_types() {
        assertThatCode(() -> PolitiqueMotDePasse.verifier("troismotsdoux", JULIE)).doesNotThrowAnyException();
    }

    @Test
    void un_mot_de_passe_de_moins_de_douze_caracteres_est_refuse() {
        assertThatThrownBy(() -> PolitiqueMotDePasse.verifier("Court!2027", JULIE))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("au moins 12 caractères");
    }

    @Test
    void l_identifiant_ne_peut_pas_servir_de_mot_de_passe() {
        assertThatThrownBy(() -> PolitiqueMotDePasse.verifier("Julie.Morel@logis-estuaire.fr", JULIE))
            .hasMessageContaining("identifiant");
        // La partie avant le @ non plus, même en majuscules et suivie d'une espace
        assertThatThrownBy(() -> PolitiqueMotDePasse.verifier("JULIE.MOREL ", JULIE))
            .hasMessageContaining("identifiant");
    }

    @Test
    void un_mot_de_passe_demesure_est_refuse() {
        assertThatThrownBy(() -> PolitiqueMotDePasse.verifier("a".repeat(129), JULIE))
            .hasMessageContaining("dépasser 128");
    }
}
