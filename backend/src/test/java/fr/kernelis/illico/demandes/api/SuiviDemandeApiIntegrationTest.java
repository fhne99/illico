package fr.kernelis.illico.demandes.api;

import static fr.kernelis.illico.securite.FabriqueDeComptes.MOT_DE_PASSE;
import static fr.kernelis.illico.securite.FabriqueDeComptes.compteActif;
import static org.assertj.core.api.Assertions.assertThat;

import fr.kernelis.illico.NavigateurSimule;
import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import fr.kernelis.illico.prestataires.application.GestionIntervenantsService;
import fr.kernelis.illico.prestataires.application.IntervenantVue;
import fr.kernelis.illico.prestataires.domain.CorpsDeMetier;
import fr.kernelis.illico.prestataires.domain.DelaisContractuels;
import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Suivi d'une demande à travers l'API : actions du cycle de vie, tableau des demandes, droits par rôle. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class SuiviDemandeApiIntegrationTest {

    private static final String PLANIFICATION =
        "{\"debut\":\"2030-02-02T08:00:00Z\",\"fin\":\"2030-02-02T10:00:00Z\",\"intervenantId\":\"" + UUID.randomUUID() + "\"}";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Autowired
    private DemandeRepository demandes;

    @Autowired
    private PasswordEncoder encodeur;

    @Autowired
    private GestionIntervenantsService intervenants;

    @Autowired
    private JdbcTemplate base;

    @AfterEach
    void nettoyer() {
        demandes.deleteAll();
        utilisateurs.deleteAll();
        base.update("DELETE FROM technicien");
        base.update("DELETE FROM intervenant WHERE type = 'PRESTATAIRE'");
    }

    @Test
    void un_gestionnaire_qualifie_puis_enchaine_les_interventions() throws Exception {
        NavigateurSimule gestionnaire = connecter("claire.dubois@logis-estuaire.fr", Role.GESTIONNAIRE);
        String demande = saisir(gestionnaire, "URGENTE");

        assertThat(gestionnaire.postJson(demande + "/qualification",
            "{\"categorie\":\"PLOMBERIE\",\"urgence\":\"URGENTE\"}").statusCode()).isEqualTo(200);
        gestionnaire.postJson(demande + "/interventions", "{\"corpsDeMetier\":\"PLOMBIER\"}");
        HttpResponse<String> chaine = gestionnaire.postJson(demande + "/interventions", "{\"corpsDeMetier\":\"PLAQUISTE\"}");
        HttpResponse<String> planifiee = gestionnaire.postJson(demande + "/planification", PLANIFICATION);

        assertThat(chaine.body()).contains("\"actionsPossibles\":[\"QUALIFIER\",\"AJOUTER_INTERVENTION\",\"PLANIFIER\"]");
        assertThat(planifiee.statusCode()).isEqualTo(200);
        assertThat(planifiee.body()).contains("\"statut\":\"PLANIFIEE\"").contains("\"corpsDeMetier\":\"PLAQUISTE\"");
    }

    /** La règle du domaine arrive jusqu'à l'utilisateur : 409 et une explication, pas une erreur technique. */
    @Test
    void cloturer_une_demande_qui_n_est_pas_terminee_repond_un_conflit_explique() throws Exception {
        NavigateurSimule gestionnaire = connecter("claire.dubois@logis-estuaire.fr", Role.GESTIONNAIRE);
        String demande = saisir(gestionnaire, "NORMALE");

        HttpResponse<String> cloture = gestionnaire.postJson(demande + "/cloture", "{}");

        assertThat(cloture.statusCode()).isEqualTo(409);
        assertThat(cloture.body()).contains("ne peut pas : être clôturée");
    }

    /** Le technicien agit sur l'intervention affectée à son entreprise (US-03 : son périmètre). */
    @Test
    void le_technicien_rend_compte_de_son_intervention_mais_ne_qualifie_pas() throws Exception {
        NavigateurSimule gestionnaire = connecter("claire.dubois@logis-estuaire.fr", Role.GESTIONNAIRE);
        NavigateurSimule technicien = connecter("marc.leroy@plomberie-dupont.fr", Role.TECHNICIEN);
        IntervenantVue plomberie = intervenants.enregistrerPrestataire("Plomberie Dupont",
            Set.of(CorpsDeMetier.PLOMBIER), new DelaisContractuels(4, 48, 20));
        intervenants.ajouterTechnicien(plomberie.id(), "Leroy", "Marc", "marc.leroy@plomberie-dupont.fr");
        String demande = saisir(gestionnaire, "URGENTE");
        gestionnaire.postJson(demande + "/qualification", "{\"categorie\":\"PLOMBERIE\",\"urgence\":\"URGENTE\"}");
        gestionnaire.postJson(demande + "/interventions", "{\"corpsDeMetier\":\"PLOMBIER\"}");
        gestionnaire.postJson(demande + "/planification",
            "{\"debut\":\"2030-02-02T08:00:00Z\",\"fin\":\"2030-02-02T10:00:00Z\",\"intervenantId\":\""
                + plomberie.id() + "\"}");

        assertThat(technicien.postJson(demande + "/intervention-courante/demarrage", "{}").statusCode()).isEqualTo(200);
        assertThat(technicien.postJson(demande + "/intervention-courante/fin", "{}").body())
            .contains("\"statut\":\"TERMINEE\"");
        assertThat(technicien.postJson(demande + "/qualification",
            "{\"categorie\":\"PLOMBERIE\",\"urgence\":\"NORMALE\"}").statusCode()).isEqualTo(403);
    }

    /** US-19 : les demandes les plus pressées d'abord, filtrables par statut. */
    @Test
    void le_tableau_presente_les_demandes_par_echeance_et_se_filtre_par_statut() throws Exception {
        NavigateurSimule gestionnaire = connecter("claire.dubois@logis-estuaire.fr", Role.GESTIONNAIRE);
        String normale = numero(saisir(gestionnaire, "NORMALE"));
        String immediate = numero(saisir(gestionnaire, "IMMEDIATE"));
        gestionnaire.postJson("/api/demandes/" + normale + "/qualification",
            "{\"categorie\":\"PLOMBERIE\",\"urgence\":\"NORMALE\"}");

        String tableau = gestionnaire.get("/api/demandes").body();
        String aQualifier = gestionnaire.get("/api/demandes?statut=NOUVELLE").body();

        assertThat(tableau.indexOf(immediate)).isNotNegative().isLessThan(tableau.indexOf(normale));
        assertThat(aQualifier).contains(immediate).doesNotContain(normale);
        assertThat(gestionnaire.get("/api/demandes?statut=INCONNU").statusCode()).isEqualTo(400);
    }

    private NavigateurSimule connecter(String identifiant, Role role) throws Exception {
        Utilisateur compte = utilisateurs.save(compteActif(identifiant, role, encodeur));
        NavigateurSimule navigateur = new NavigateurSimule(port);
        navigateur.seConnecter(identifiant, MOT_DE_PASSE, compte.getSecretTotp());
        return navigateur;
    }

    /** Saisit une demande téléphonique et rend son adresse, par exemple /api/demandes/2027-000142. */
    private static String saisir(NavigateurSimule gestionnaire, String urgence) throws Exception {
        HttpResponse<String> reponse = gestionnaire.postJson("/api/demandes",
            "{\"canal\":\"TELEPHONE\",\"logementId\":\"" + UUID.randomUUID() + "\",\"description\":\"Fuite\","
                + "\"categorie\":\"PLOMBERIE\",\"urgence\":\"" + urgence + "\"}");
        assertThat(reponse.statusCode()).as("saisie de la demande").isEqualTo(201);
        return reponse.headers().firstValue("Location").orElseThrow();
    }

    private static String numero(String adresse) {
        return adresse.substring(adresse.lastIndexOf('/') + 1);
    }
}
