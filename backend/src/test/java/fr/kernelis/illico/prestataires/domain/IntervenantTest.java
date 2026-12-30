package fr.kernelis.illico.prestataires.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Les règles de US-08, sans base de données. */
class IntervenantTest {

    private static final DelaisContractuels DELAIS = new DelaisContractuels(4, 48, 20);

    private static Intervenant platrerie() {
        return Intervenant.prestataire("Plâtrerie Morel", Set.of(CorpsDeMetier.PLAQUISTE, CorpsDeMetier.PEINTRE), DELAIS);
    }

    @Test
    void une_entreprise_a_un_nom_des_corps_de_metier_et_des_delais_contractuels() {
        Intervenant intervenant = platrerie();

        assertThat(intervenant.getType()).isEqualTo(TypeIntervenant.PRESTATAIRE);
        assertThat(intervenant.isActif()).isTrue();
        assertThat(intervenant.exerce(CorpsDeMetier.PLAQUISTE)).isTrue();
        assertThat(intervenant.exerce(CorpsDeMetier.PLOMBIER)).isFalse();
        assertThat(intervenant.getDelais().heuresImmediate()).isEqualTo(4);
    }

    @Test
    void un_prestataire_sans_delais_contractuels_est_refuse() {
        assertThatThrownBy(() -> Intervenant.prestataire("Plâtrerie Morel", Set.of(CorpsDeMetier.PLAQUISTE), null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("délais contractuels");
    }

    @Test
    void un_intervenant_exerce_au_moins_un_corps_de_metier() {
        assertThatThrownBy(() -> Intervenant.prestataire("Plâtrerie Morel", Set.of(), DELAIS))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void la_regie_suit_les_delais_du_bailleur() {
        Intervenant regie = Intervenant.regie("Régie", Set.of(CorpsDeMetier.PLOMBIER));

        regie.modifier("Régie", Set.of(CorpsDeMetier.PLOMBIER), DELAIS);

        assertThat(regie.getDelais()).isNull();
    }

    @Test
    void une_urgence_plus_grave_n_a_pas_un_delai_plus_long() {
        assertThatThrownBy(() -> new DelaisContractuels(72, 24, 20)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DelaisContractuels(4, 600, 20)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DelaisContractuels(0, 24, 20)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new DelaisContractuels(24, 72, 30).joursNormale()).isEqualTo(30);
    }

    @Test
    void un_technicien_est_rattache_avec_son_adresse_professionnelle_normalisee() {
        Intervenant intervenant = platrerie();

        Technicien technicien = intervenant.ajouterTechnicien("Morel", "Julien", "  Julien.Morel@Platrerie-Morel.fr ");

        assertThat(technicien.getIdentifiant()).isEqualTo("julien.morel@platrerie-morel.fr");
        assertThat(intervenant.getTechniciens()).containsExactly(technicien);
    }

    @Test
    void le_meme_technicien_n_est_pas_rattache_deux_fois() {
        Intervenant intervenant = platrerie();
        intervenant.ajouterTechnicien("Morel", "Julien", "julien.morel@platrerie-morel.fr");

        assertThatThrownBy(() -> intervenant.ajouterTechnicien("Morel", "J.", "JULIEN.MOREL@platrerie-morel.fr"))
            .isInstanceOf(ActionInterditeException.class);
    }

    @Test
    void une_adresse_mal_formee_est_refusee() {
        assertThatThrownBy(() -> platrerie().ajouterTechnicien("Morel", null, "julien.morel"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    /** Critère de US-08 : la fin du contrat désactive les comptes de tous ses techniciens. */
    @Test
    void desactiver_une_entreprise_annonce_les_comptes_de_ses_techniciens() {
        Intervenant intervenant = platrerie();
        intervenant.ajouterTechnicien("Morel", "Julien", "julien.morel@platrerie-morel.fr");
        intervenant.ajouterTechnicien("Dupuis", "Léa", "lea.dupuis@platrerie-morel.fr");

        intervenant.desactiver();

        assertThat(intervenant.isActif()).isFalse();
        assertThat(intervenant.retirerEvenements()).singleElement()
            .satisfies(evenement -> assertThat(evenement.identifiantsDesTechniciens())
                .containsExactlyInAnyOrder("julien.morel@platrerie-morel.fr", "lea.dupuis@platrerie-morel.fr"));
        assertThat(intervenant.retirerEvenements()).isEmpty();
    }

    @Test
    void une_entreprise_desactivee_ne_se_modifie_plus() {
        Intervenant intervenant = platrerie();
        intervenant.desactiver();

        assertThatThrownBy(intervenant::desactiver).isInstanceOf(ActionInterditeException.class);
        assertThatThrownBy(() -> intervenant.ajouterTechnicien("Morel", null, "julien.morel@platrerie-morel.fr"))
            .isInstanceOf(ActionInterditeException.class);
    }

    @Test
    void la_regie_ne_peut_pas_etre_desactivee() {
        Intervenant regie = Intervenant.regie("Régie", Set.of(CorpsDeMetier.PLOMBIER));

        assertThatThrownBy(regie::desactiver)
            .isInstanceOf(ActionInterditeException.class)
            .hasMessageContaining("régie");
    }
}
