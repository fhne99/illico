package fr.kernelis.illico.patrimoine.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class LocataireTest {

    private final Residence residence = Residence.creer(new CodeExterne("CLF"), "Le Clos Fleuri",
        new Adresse("12 rue des Lilas", "33700", "Mérignac"));
    private final Logement appartement23 = logement("CLF-023");
    private final Coordonnees odette = new Coordonnees("Mme", "Lemoine", "Odette", "0639980001", null);

    private Logement logement(String code) {
        return Logement.creer(new CodeExterne(code), residence, new Emplacement(null, "2", code), TypeLogement.T3);
    }

    @Test
    void un_nouveau_locataire_est_en_place_dans_son_logement() {
        Locataire locataire = Locataire.titulaire(new CodeExterne("LOC-0142"), odette, appartement23);

        assertThat(locataire.estEnPlace()).isTrue();
        assertThat(locataire.getLogement()).isSameAs(appartement23);
    }

    @Test
    void un_locataire_parti_garde_son_dernier_logement_pour_l_historique() {
        Locataire locataire = Locataire.titulaire(new CodeExterne("LOC-0142"), odette, appartement23);

        locataire.partir();

        assertThat(locataire.estEnPlace()).isFalse();
        assertThat(locataire.getLogement()).isSameAs(appartement23);
    }

    @Test
    void un_locataire_qui_change_de_logement_ou_revient_est_de_nouveau_en_place() {
        Locataire locataire = Locataire.titulaire(new CodeExterne("LOC-0142"), odette, appartement23);
        locataire.partir();
        Logement appartement25 = logement("CLF-025");

        assertThat(locataire.occuper(appartement25)).isTrue();
        assertThat(locataire.estEnPlace()).isTrue();
        assertThat(locataire.occuper(appartement25)).isFalse();
    }

    @Test
    void des_coordonnees_identiques_ne_comptent_pas_comme_un_changement() {
        Locataire locataire = Locataire.titulaire(new CodeExterne("LOC-0142"), odette, appartement23);

        assertThat(locataire.mettreAJour(new Coordonnees("Mme", "Lemoine", "Odette", "06 39 98 00 01", null))).isFalse();
        assertThat(locataire.mettreAJour(new Coordonnees("Mme", "Lemoine", "Odette", "0639980002", null))).isTrue();
    }

    @Test
    void les_coordonnees_refusent_un_telephone_ou_un_e_mail_mal_forme() {
        assertThatThrownBy(() -> new Coordonnees(null, "Lemoine", null, "0639", null))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Coordonnees(null, "Lemoine", null, null, "odette.exemple.fr"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void un_code_externe_est_court_et_sans_caractere_special() {
        assertThat(CodeExterne.estValide("CLF-023")).isTrue();
        assertThat(CodeExterne.estValide("CLF 023")).isFalse();
        assertThat(CodeExterne.estValide("")).isFalse();
        assertThat(CodeExterne.estValide("A".repeat(21))).isFalse();
    }

    /** US-05 : tant que le bail court, ses coordonnées servent à l'exécuter. */
    @Test
    void seul_un_locataire_parti_peut_etre_efface() {
        Locataire locataire = Locataire.titulaire(new CodeExterne("LOC-0142"), odette, appartement23);

        assertThatThrownBy(locataire::verifierQuIlPeutEtreEfface).isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("titulaire de son bail");
        locataire.partir();
        locataire.verifierQuIlPeutEtreEfface();
    }
}
