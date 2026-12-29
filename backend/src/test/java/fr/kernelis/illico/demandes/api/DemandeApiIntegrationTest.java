package fr.kernelis.illico.demandes.api;

import static fr.kernelis.illico.securite.FabriqueDeComptes.MOT_DE_PASSE;
import static fr.kernelis.illico.securite.FabriqueDeComptes.compteActif;
import static org.assertj.core.api.Assertions.assertThat;

import fr.kernelis.illico.NavigateurSimule;
import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Saisie d'une demande pour le compte d'un locataire (US-11), à travers toute la chaîne : sécurité, API, base. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class DemandeApiIntegrationTest {

    private static final String GESTIONNAIRE = "claire.dubois@logis-estuaire.fr";
    private static final String LOCATAIRE = "jean.moreau@exemple.fr";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Autowired
    private DemandeRepository demandes;

    @Autowired
    private PasswordEncoder encodeur;

    private NavigateurSimule navigateur;

    @BeforeEach
    void preparer() {
        navigateur = new NavigateurSimule(port);
    }

    @AfterEach
    void nettoyer() {
        demandes.deleteAll();
        utilisateurs.deleteAll();
    }

    @Test
    void un_gestionnaire_saisit_une_demande_telephonique_puis_la_retrouve_par_son_numero() throws Exception {
        connecter(GESTIONNAIRE, Role.GESTIONNAIRE);

        HttpResponse<String> saisie = navigateur.postJson("/api/demandes", demandeTelephonique());

        assertThat(saisie.statusCode()).isEqualTo(201);
        assertThat(saisie.body()).contains("\"statut\":\"NOUVELLE\"").contains("\"canal\":\"TELEPHONE\"");
        String adresse = saisie.headers().firstValue("Location").orElseThrow();
        assertThat(adresse).matches("/api/demandes/\\d{4}-\\d{6}");

        HttpResponse<String> consultation = navigateur.get(adresse);

        assertThat(consultation.statusCode()).isEqualTo(200);
        assertThat(consultation.body()).contains("Fuite sous l'évier");
    }

    /** La règle du domaine est appliquée, et son message aide le gestionnaire à corriger sa saisie. */
    @Test
    void une_demande_sans_logement_ni_partie_commune_est_refusee_avec_une_explication() throws Exception {
        connecter(GESTIONNAIRE, Role.GESTIONNAIRE);

        HttpResponse<String> saisie = navigateur.postJson("/api/demandes", """
            {"canal":"TELEPHONE","description":"Fuite","categorie":"PLOMBERIE","urgence":"NORMALE"}""");

        assertThat(saisie.statusCode()).isEqualTo(400);
        assertThat(saisie.body()).contains("soit un logement, soit une partie commune");
    }

    @Test
    void une_description_absente_est_refusee() throws Exception {
        connecter(GESTIONNAIRE, Role.GESTIONNAIRE);

        HttpResponse<String> saisie = navigateur.postJson("/api/demandes",
            "{\"canal\":\"TELEPHONE\",\"logementId\":\"" + UUID.randomUUID()
                + "\",\"categorie\":\"PLOMBERIE\",\"urgence\":\"NORMALE\"}");

        assertThat(saisie.statusCode()).isEqualTo(400);
    }

    @Test
    void un_numero_inconnu_repond_introuvable() throws Exception {
        connecter(GESTIONNAIRE, Role.GESTIONNAIRE);

        assertThat(navigateur.get("/api/demandes/2027-999999").statusCode()).isEqualTo(404);
    }

    /** Un locataire saisira ses demandes en ligne (US-10), pas pour le compte d'un autre. */
    @Test
    void un_locataire_ne_peut_pas_saisir_pour_le_compte_d_un_autre() throws Exception {
        connecter(LOCATAIRE, Role.LOCATAIRE);

        assertThat(navigateur.postJson("/api/demandes", demandeTelephonique()).statusCode()).isEqualTo(403);
    }

    @Test
    void sans_connexion_aucune_demande_n_est_accessible() throws Exception {
        assertThat(navigateur.postJson("/api/demandes", demandeTelephonique()).statusCode()).isEqualTo(401);
        assertThat(navigateur.get("/api/demandes/2027-000001").statusCode()).isEqualTo(401);
    }

    private void connecter(String identifiant, Role role) throws Exception {
        Utilisateur compte = utilisateurs.save(compteActif(identifiant, role, encodeur));
        navigateur.seConnecter(identifiant, MOT_DE_PASSE, compte.getSecretTotp());
    }

    private static String demandeTelephonique() {
        return "{\"canal\":\"TELEPHONE\",\"logementId\":\"" + UUID.randomUUID() + "\","
            + "\"description\":\"Fuite sous l'évier de la cuisine\",\"categorie\":\"PLOMBERIE\",\"urgence\":\"URGENTE\"}";
    }
}
