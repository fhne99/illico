package fr.kernelis.illico.securite;

import static fr.kernelis.illico.securite.FabriqueDeComptes.MOT_DE_PASSE;
import static fr.kernelis.illico.securite.FabriqueDeComptes.compteActif;
import static org.assertj.core.api.Assertions.assertThat;

import fr.kernelis.illico.NavigateurSimule;
import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import fr.kernelis.illico.patrimoine.domain.Adresse;
import fr.kernelis.illico.patrimoine.domain.CodeExterne;
import fr.kernelis.illico.patrimoine.domain.Coordonnees;
import fr.kernelis.illico.patrimoine.domain.Emplacement;
import fr.kernelis.illico.patrimoine.domain.Locataire;
import fr.kernelis.illico.patrimoine.domain.Logement;
import fr.kernelis.illico.patrimoine.domain.Residence;
import fr.kernelis.illico.patrimoine.domain.TypeLogement;
import fr.kernelis.illico.patrimoine.infrastructure.LocataireRepository;
import fr.kernelis.illico.patrimoine.infrastructure.LogementRepository;
import fr.kernelis.illico.patrimoine.infrastructure.ResidenceRepository;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * US-03 : chaque compte ne voit que son périmètre, à travers toute la chaîne (session, API, base).
 * Deux résidences : Le Clos Fleuri (CLF), avec un logement occupé par Mme Lemoine, et Les Tilleuls (TIL).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class CloisonnementIntegrationTest {

    private static final String GESTIONNAIRE = "claire.dubois@logis-estuaire.fr";
    private static final String MME_LEMOINE = "odette.lemoine@exemple.fr";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Autowired
    private DemandeRepository demandes;

    @Autowired
    private ResidenceRepository residences;

    @Autowired
    private LogementRepository logements;

    @Autowired
    private LocataireRepository locataires;

    @Autowired
    private GestionIntervenantsService intervenants;

    @Autowired
    private PasswordEncoder encodeur;

    @Autowired
    private JdbcTemplate base;

    private NavigateurSimule gestionnaire;
    private Residence closFleuri;
    private Logement appartement23;
    private Logement tilleulsA07;

    @BeforeEach
    void preparer() throws Exception {
        closFleuri = residences.save(Residence.creer(new CodeExterne("CLF"), "Le Clos Fleuri",
            new Adresse("12 rue des Lilas", "33700", "Mérignac")));
        Residence tilleuls = residences.save(Residence.creer(new CodeExterne("TIL"), "Les Tilleuls",
            new Adresse("4 allée des Tilleuls", "33600", "Pessac")));
        appartement23 = logements.save(Logement.creer(new CodeExterne("CLF-023"), closFleuri,
            new Emplacement(null, "2", "23"), TypeLogement.T3));
        tilleulsA07 = logements.save(Logement.creer(new CodeExterne("TIL-A07"), tilleuls,
            new Emplacement("A", "1", "7"), TypeLogement.T4));
        locataires.save(Locataire.titulaire(new CodeExterne("LOC-0142"),
            new Coordonnees("Mme", "Lemoine", "Odette", null, MME_LEMOINE), appartement23));
        gestionnaire = connecter(GESTIONNAIRE, Role.GESTIONNAIRE, null);
    }

    @AfterEach
    void nettoyer() {
        demandes.deleteAll();
        utilisateurs.deleteAll();
        locataires.deleteAll();
        logements.deleteAll();
        residences.deleteAll();
        base.update("DELETE FROM technicien");
        base.update("DELETE FROM intervenant WHERE type = 'PRESTATAIRE'");
    }

    /** Critère 1 : un responsable de résidence ne voit que les demandes de sa résidence. */
    @Test
    void le_responsable_de_residence_ne_voit_que_sa_residence() throws Exception {
        String plafond = saisirDansLeLogement(appartement23);
        String hall = saisirDansLesPartiesCommunes(closFleuri);
        String ailleurs = saisirDansLeLogement(tilleulsA07);
        NavigateurSimule responsable = connecter("responsable.clf@logis-estuaire.fr", Role.RESPONSABLE_RESIDENCE, "CLF");

        String tableau = responsable.get("/api/demandes").body();

        assertThat(tableau).contains(plafond).contains(hall).doesNotContain(ailleurs);
        assertThat(tableau).contains("\"nombreDeDemandes\":2");
        assertThat(responsable.get("/api/demandes/" + plafond).statusCode()).isEqualTo(200);
        assertThat(responsable.get("/api/demandes/" + ailleurs).statusCode()).isEqualTo(404);
    }

    /** Critère 2 : un technicien ne voit que les interventions affectées à son entreprise. */
    @Test
    void le_technicien_ne_voit_que_les_interventions_de_son_entreprise() throws Exception {
        IntervenantVue dupont = prestataire("Plomberie Dupont", "marc.leroy@plomberie-dupont.fr");
        IntervenantVue martin = prestataire("Plomberie Martin", "luc.martin@plomberie-martin.fr");
        String chezDupont = planifier(saisirDansLeLogement(appartement23), dupont.id());
        String chezMartin = planifier(saisirDansLeLogement(tilleulsA07), martin.id());
        NavigateurSimule technicien = connecter("marc.leroy@plomberie-dupont.fr", Role.TECHNICIEN, null);

        assertThat(technicien.get("/api/demandes").body()).contains(chezDupont).doesNotContain(chezMartin);
        assertThat(technicien.get("/api/demandes/" + chezMartin).statusCode()).isEqualTo(404);
        assertThat(technicien.postJson("/api/demandes/" + chezMartin + "/intervention-courante/demarrage", "{}")
            .statusCode()).isEqualTo(404);
        assertThat(technicien.postJson("/api/demandes/" + chezDupont + "/intervention-courante/demarrage", "{}")
            .statusCode()).isEqualTo(200);
    }

    /** Critère 3 : changer le numéro dans l'adresse donne 404, sans révéler que la demande existe. */
    @Test
    void un_locataire_qui_change_le_numero_recoit_404_sans_rien_apprendre() throws Exception {
        String sienne = saisirDansLeLogement(appartement23);
        String voisine = saisirDansLeLogement(tilleulsA07);
        NavigateurSimule locataire = connecter(MME_LEMOINE, Role.LOCATAIRE, null);

        HttpResponse<String> autre = locataire.get("/api/demandes/" + voisine);
        HttpResponse<String> inexistante = locataire.get("/api/demandes/2099-999999");

        assertThat(locataire.get("/api/demandes/" + sienne).statusCode()).isEqualTo(200);
        assertThat(autre.statusCode()).isEqualTo(404);
        assertThat(autre.body()).doesNotContain("Fuite").doesNotContain("TIL");
        // Une demande d'autrui et une demande inexistante sont indiscernables
        assertThat(autre.body().replace(voisine, "?")).isEqualTo(inexistante.body().replace("2099-999999", "?"));
    }

    @Test
    void un_compte_sans_rattachement_ne_voit_rien() throws Exception {
        saisirDansLeLogement(appartement23);
        NavigateurSimule responsable = connecter("responsable.sans.residence@logis-estuaire.fr",
            Role.RESPONSABLE_RESIDENCE, null);
        NavigateurSimule locataireInconnu = connecter("inconnu@exemple.fr", Role.LOCATAIRE, null);

        assertThat(responsable.get("/api/demandes").body()).contains("\"nombreDeDemandes\":0");
        assertThat(locataireInconnu.get("/api/demandes").body()).contains("\"nombreDeDemandes\":0");
    }

    @Test
    void l_administrateur_ne_consulte_pas_les_demandes() throws Exception {
        NavigateurSimule administrateur = connecter("admin.si@logis-estuaire.fr", Role.ADMINISTRATEUR, null);

        assertThat(administrateur.get("/api/demandes").statusCode()).isEqualTo(403);
    }

    private NavigateurSimule connecter(String identifiant, Role role, String codeResidence) throws Exception {
        Utilisateur compte = compteActif(identifiant, role, encodeur);
        if (codeResidence != null) {
            compte.rattacherAResidence(codeResidence);
        }
        compte = utilisateurs.save(compte);
        NavigateurSimule navigateur = new NavigateurSimule(port);
        navigateur.seConnecter(identifiant, MOT_DE_PASSE, compte.getSecretTotp());
        return navigateur;
    }

    private IntervenantVue prestataire(String nom, String technicien) {
        IntervenantVue intervenant = intervenants.enregistrerPrestataire(nom, Set.of(CorpsDeMetier.PLOMBIER),
            new DelaisContractuels(4, 48, 20));
        return intervenants.ajouterTechnicien(intervenant.id(), "Technicien", null, technicien);
    }

    private String saisirDansLeLogement(Logement logement) throws Exception {
        return saisir("\"logementId\":\"" + logement.getId() + "\"");
    }

    private String saisirDansLesPartiesCommunes(Residence residence) throws Exception {
        return saisir("\"residenceId\":\"" + residence.getId() + "\",\"partieCommune\":\"Hall d'entrée\"");
    }

    /** Saisit une demande par le gestionnaire et rend son numéro. */
    private String saisir(String lieu) throws Exception {
        HttpResponse<String> reponse = gestionnaire.postJson("/api/demandes",
            "{\"canal\":\"TELEPHONE\"," + lieu + ",\"description\":\"Fuite\",\"categorie\":\"PLOMBERIE\","
                + "\"urgence\":\"URGENTE\"}");
        assertThat(reponse.statusCode()).as("saisie de la demande").isEqualTo(201);
        String adresse = reponse.headers().firstValue("Location").orElseThrow();
        return adresse.substring(adresse.lastIndexOf('/') + 1);
    }

    /** Qualifie la demande, ajoute une intervention de plomberie et l'affecte à l'entreprise. */
    private String planifier(String numero, UUID intervenant) throws Exception {
        String demande = "/api/demandes/" + numero;
        gestionnaire.postJson(demande + "/qualification", "{\"categorie\":\"PLOMBERIE\",\"urgence\":\"URGENTE\"}");
        gestionnaire.postJson(demande + "/interventions", "{\"corpsDeMetier\":\"PLOMBIER\"}");
        HttpResponse<String> planification = gestionnaire.postJson(demande + "/planification",
            "{\"debut\":\"2030-02-02T08:00:00Z\",\"fin\":\"2030-02-02T10:00:00Z\",\"intervenantId\":\""
                + intervenant + "\"}");
        assertThat(planification.statusCode()).as("planification").isEqualTo(200);
        return numero;
    }
}
