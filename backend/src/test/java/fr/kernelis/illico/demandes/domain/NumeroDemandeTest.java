package fr.kernelis.illico.demandes.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NumeroDemandeTest {

    /** Le numéro est donné au téléphone : un format fixe évite les erreurs de lecture. */
    @Test
    void le_numero_s_affiche_avec_l_annee_et_six_chiffres() {
        NumeroDemande numero = new NumeroDemande(2027, 142);

        assertThat(numero.libelle()).isEqualTo("2027-000142");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 1_000_000})
    void une_sequence_hors_de_un_a_999999_est_refusee(int sequence) {
        assertThatThrownBy(() -> new NumeroDemande(2027, sequence))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {999, 10_000})
    void une_annee_qui_n_a_pas_quatre_chiffres_est_refusee(int annee) {
        assertThatThrownBy(() -> new NumeroDemande(annee, 142))
            .isInstanceOf(IllegalArgumentException.class);
    }

    /** Le numéro donné au téléphone permet de retrouver la demande. */
    @Test
    void un_numero_se_relit_depuis_son_libelle() {
        assertThat(NumeroDemande.depuisLibelle("2027-000142")).isEqualTo(new NumeroDemande(2027, 142));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2027-142", "2027000142", "27-000142", "2027-00014a", " 2027-000142"})
    void un_libelle_mal_forme_est_refuse(String libelle) {
        assertThatThrownBy(() -> NumeroDemande.depuisLibelle(libelle))
            .isInstanceOf(IllegalArgumentException.class);
    }

    /** Value object : deux numéros de même année et même séquence désignent la même demande. */
    @Test
    void deux_numeros_identiques_sont_egaux() {
        assertThat(new NumeroDemande(2027, 142)).isEqualTo(new NumeroDemande(2027, 142));
    }
}
