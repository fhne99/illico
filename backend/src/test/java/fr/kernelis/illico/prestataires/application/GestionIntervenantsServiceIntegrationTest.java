package fr.kernelis.illico.prestataires.application;

import static fr.kernelis.illico.securite.FabriqueDeComptes.compteActif;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.prestataires.domain.ActionInterditeException;
import fr.kernelis.illico.prestataires.domain.CorpsDeMetier;
import fr.kernelis.illico.prestataires.domain.DelaisContractuels;
import fr.kernelis.illico.securite.domain.IdentifiantNormalise;
import fr.kernelis.illico.securite.domain.StatutCompte;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** US-08 à travers la base : régie d'office, unicité, et désactivation des comptes des techniciens. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class GestionIntervenantsServiceIntegrationTest {

    private static final DelaisContractuels DELAIS = new DelaisContractuels(4, 48, 20);
    private static final String JULIEN = "julien.morel@platrerie-morel.fr";
    private static final String KARIM = "karim.benali@logis-estuaire.fr";

    @Autowired
    private GestionIntervenantsService gestion;

    @Autowired
    private UtilisateurRepository comptes;

    @Autowired
    private PasswordEncoder encodeur;

    @Autowired
    private JdbcTemplate base;

    /** Retire les techniciens et les prestataires créés par le test ; la régie, créée par la migration, reste. */
    @AfterEach
    void nettoyer() {
        base.update("DELETE FROM technicien");
        base.update("DELETE FROM intervenant WHERE type = 'PRESTATAIRE'");
        comptes.deleteAll();
    }

    private IntervenantVue platrerie() {
        return gestion.enregistrerPrestataire("Plâtrerie Morel", Set.of(CorpsDeMetier.PLAQUISTE), DELAIS);
    }

    @Test
    void la_regie_existe_d_office_avant_les_prestataires() {
        platrerie();

        assertThat(gestion.lister()).extracting(IntervenantVue::type).containsExactly("REGIE", "PRESTATAIRE");
        assertThat(gestion.lister().getFirst().delais()).isNull();
    }

    @Test
    void deux_intervenants_ne_portent_pas_le_meme_nom() {
        platrerie();

        assertThatThrownBy(() -> gestion.enregistrerPrestataire("plâtrerie MOREL", Set.of(CorpsDeMetier.PEINTRE), DELAIS))
            .isInstanceOf(ActionInterditeException.class);
    }

    /** Critère de US-08 : un technicien est rattaché soit à la régie, soit à une seule entreprise. */
    @Test
    void un_technicien_n_appartient_qu_a_un_seul_intervenant() {
        IntervenantVue platrerie = platrerie();
        IntervenantVue regie = gestion.lister().getFirst();
        gestion.ajouterTechnicien(platrerie.id(), "Morel", "Julien", JULIEN);

        assertThatThrownBy(() -> gestion.ajouterTechnicien(regie.id(), "Morel", "Julien", JULIEN.toUpperCase()))
            .isInstanceOf(ActionInterditeException.class);
        assertThat(gestion.consulter(regie.id()).techniciens()).isEmpty();
    }

    /** Critère de US-08 : la fin du contrat désactive les comptes de ses techniciens, et d'eux seuls. */
    @Test
    void desactiver_une_entreprise_desactive_les_comptes_de_ses_techniciens() {
        IntervenantVue platrerie = platrerie();
        IntervenantVue regie = gestion.lister().getFirst();
        gestion.ajouterTechnicien(platrerie.id(), "Morel", "Julien", JULIEN);
        gestion.ajouterTechnicien(platrerie.id(), "Dupuis", "Léa", "lea.dupuis@platrerie-morel.fr"); // sans compte
        gestion.ajouterTechnicien(regie.id(), "Benali", "Karim", KARIM);
        comptes.save(compteActif(JULIEN, encodeur));
        comptes.save(compteActif(KARIM, encodeur));

        IntervenantVue desactivee = gestion.desactiver(platrerie.id());

        assertThat(desactivee.actif()).isFalse();
        assertThat(comptes.findByIdentifiant(new IdentifiantNormalise(JULIEN)).orElseThrow().getStatut())
            .isEqualTo(StatutCompte.DESACTIVE);
        assertThat(comptes.findByIdentifiant(new IdentifiantNormalise(KARIM)).orElseThrow().getStatut())
            .isEqualTo(StatutCompte.ACTIF);
    }

    @Test
    void la_regie_ne_peut_pas_etre_desactivee() {
        IntervenantVue regie = gestion.lister().getFirst();

        assertThatThrownBy(() -> gestion.desactiver(regie.id())).isInstanceOf(ActionInterditeException.class);
    }
}
