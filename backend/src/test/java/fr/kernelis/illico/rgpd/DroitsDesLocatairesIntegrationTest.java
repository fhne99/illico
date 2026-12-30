package fr.kernelis.illico.rgpd;

import static fr.kernelis.illico.securite.FabriqueDeComptes.MOT_DE_PASSE;
import static fr.kernelis.illico.securite.FabriqueDeComptes.compteActif;
import static org.assertj.core.api.Assertions.assertThat;

import fr.kernelis.illico.NavigateurSimule;
import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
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
import fr.kernelis.illico.securite.domain.IdentifiantNormalise;
import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * US-05 : les droits d'un locataire sur ses données, à travers toute la chaîne (session, API, base).
 * Mme Lemoine a quitté l'appartement 23 du Clos Fleuri, où M. Bernard l'a remplacée : chacun a ses demandes.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class DroitsDesLocatairesIntegrationTest {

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
    private PasswordEncoder encodeur;

    @Autowired
    private TransactionTemplate transaction;

    private NavigateurSimule gestionnaire;
    private NavigateurSimule administrateur;
    private Logement appartement23;
    private Locataire lemoine;
    private Locataire bernard;
    private String fuite;
    private String plafond;
    private String radiateur;

    @BeforeEach
    void preparer() throws Exception {
        Residence closFleuri = residences.save(Residence.creer(new CodeExterne("CLF"), "Le Clos Fleuri",
            new Adresse("12 rue des Lilas", "33700", "Mérignac")));
        appartement23 = logements.save(Logement.creer(new CodeExterne("CLF-023"), closFleuri,
            new Emplacement(null, "2", "23"), TypeLogement.T3));
        lemoine = locataires.save(Locataire.titulaire(new CodeExterne("LOC-0142"),
            new Coordonnees("Mme", "Lemoine", "Odette", "0639980001", MME_LEMOINE), appartement23));
        gestionnaire = connecter("claire.dubois@logis-estuaire.fr", Role.GESTIONNAIRE);
        administrateur = connecter("admin.si@logis-estuaire.fr", Role.ADMINISTRATEUR);

        // Deux demandes de Mme Lemoine, dont une traitée : elles lui sont rattachées à la saisie
        fuite = saisir("Fuite sous l'évier, appeler Mme Lemoine au 06 39 98 00 01");
        plafond = saisir("Tache au plafond de la salle de bain");
        gestionnaire.postJson("/api/demandes/" + fuite + "/qualification", "{\"categorie\":\"PLOMBERIE\",\"urgence\":\"URGENTE\"}");
        gestionnaire.postJson("/api/demandes/" + fuite + "/interventions", "{\"corpsDeMetier\":\"PLOMBIER\"}");

        // Elle part ; M. Bernard emménage et signale à son tour un problème
        lemoine.partir();
        lemoine = locataires.saveAndFlush(lemoine);
        bernard = locataires.save(Locataire.titulaire(new CodeExterne("LOC-0201"),
            new Coordonnees("M.", "Bernard", "Louis", null, "louis.bernard@exemple.fr"), appartement23));
        radiateur = saisir("Radiateur froid dans la chambre");
    }

    @AfterEach
    void nettoyer() {
        demandes.deleteAll();
        utilisateurs.deleteAll();
        locataires.deleteAll();
        logements.deleteAll();
        residences.deleteAll();
    }

    @Test
    void l_administrateur_retrouve_un_locataire_et_voit_ce_qu_un_effacement_toucherait() throws Exception {
        String resultats = administrateur.get("/api/locataires?recherche=LEMO").body();
        assertThat(resultats).contains("LOC-0142").doesNotContain("LOC-0201");

        HttpResponse<String> fiche = administrateur.get("/api/locataires/" + lemoine.getId());

        assertThat(fiche.statusCode()).isEqualTo(200);
        assertThat(fiche.body()).contains("\"nombreDeDemandes\":2").contains("\"enPlace\":false");
        assertThat(administrateur.get("/api/locataires?recherche=L").statusCode()).isEqualTo(400);
    }

    /** Critère 1 : un fichier lisible, avec ses données et l'historique de ses seules demandes. */
    @Test
    void l_export_contient_ses_donnees_et_ses_demandes_et_rien_d_autre() throws Exception {
        HttpResponse<String> export = administrateur.get("/api/locataires/" + lemoine.getId() + "/export");

        assertThat(export.statusCode()).isEqualTo(200);
        assertThat(export.headers().firstValue("Content-Disposition")).get().asString()
            .contains("attachment").contains("donnees-LOC-0142.json");
        assertThat(export.headers().firstValue("Cache-Control")).contains("no-store");
        // Indenté, avec des libellés plutôt que des codes : il se lit sans outil
        String fichier = export.body().replaceAll("\\s*:\\s*", ":");
        assertThat(export.body()).contains("\n  \"locataire\"");
        assertThat(fichier)
            .contains("\"nom\":\"Lemoine\"").contains(MME_LEMOINE).contains("\"situation\":\"Bail terminé\"")
            .contains("\"residence\":\"Le Clos Fleuri\"").contains("\"canal\":\"Téléphone\"")
            .contains(fuite).contains(plafond).doesNotContain(radiateur)
            .contains("\"corpsDeMetier\":\"Plombier\"");
    }

    /** Critère 2 : ses données personnelles disparaissent, l'historique technique reste, anonyme. */
    @Test
    void l_effacement_supprime_ses_donnees_et_garde_l_historique_technique_anonyme() throws Exception {
        utilisateurs.save(compteActif(MME_LEMOINE, Role.LOCATAIRE, encodeur));

        HttpResponse<String> mauvaiseConfirmation = administrateur.postJson(
            "/api/locataires/" + lemoine.getId() + "/effacement", "{\"confirmation\":\"LOC-0201\"}");
        assertThat(mauvaiseConfirmation.statusCode()).isEqualTo(400);

        HttpResponse<String> effacement = administrateur.postJson(
            "/api/locataires/" + lemoine.getId() + "/effacement", "{\"confirmation\":\"loc-0142\"}");

        assertThat(effacement.statusCode()).isEqualTo(200);
        assertThat(effacement.body()).contains("\"demandesAnonymisees\":2").contains("\"compteSupprime\":true");
        assertThat(locataires.findById(lemoine.getId())).isEmpty();
        assertThat(utilisateurs.findByIdentifiant(new IdentifiantNormalise(MME_LEMOINE))).isEmpty();
        transaction.executeWithoutResult(statut -> {
            Demande anonyme = demandes.findByNumero(NumeroDemande.depuisLibelle(fuite)).orElseThrow();
            assertThat(anonyme.description()).isEqualTo(Demande.DESCRIPTION_EFFACEE);
            assertThat(anonyme.locataire()).isEmpty();
            assertThat(anonyme.interventions()).hasSize(1);
            assertThat(anonyme.localisation().logement().valeur()).isEqualTo(appartement23.getId());
            // La demande de M. Bernard n'a pas changé
            Demande autre = demandes.findByNumero(NumeroDemande.depuisLibelle(radiateur)).orElseThrow();
            assertThat(autre.description()).isEqualTo("Radiateur froid dans la chambre");
            assertThat(autre.locataire()).contains(bernard.getId());
        });
        // Une fois effacé, le locataire n'existe plus pour Illico
        assertThat(administrateur.get("/api/locataires/" + lemoine.getId()).statusCode()).isEqualTo(404);
    }

    @Test
    void un_locataire_en_place_ne_peut_pas_etre_efface() throws Exception {
        HttpResponse<String> refus = administrateur.postJson(
            "/api/locataires/" + bernard.getId() + "/effacement", "{\"confirmation\":\"LOC-0201\"}");

        assertThat(refus.statusCode()).isEqualTo(409);
        assertThat(refus.body()).contains("titulaire de son bail");
        assertThat(locataires.findById(bernard.getId())).isPresent();
    }

    /** Critère 3 : chaque export et chaque effacement est inscrit au journal d'audit. */
    @Test
    void l_export_et_l_effacement_sont_inscrits_au_journal_d_audit() throws Exception {
        administrateur.get("/api/locataires/" + lemoine.getId());
        administrateur.get("/api/locataires/" + lemoine.getId() + "/export");
        administrateur.postJson("/api/locataires/" + lemoine.getId() + "/effacement", "{\"confirmation\":\"LOC-0142\"}");

        String journal = administrateur.get("/api/audit?objet=LOC-0142").body();

        // Le journal ne s'efface pas entre deux tests : on vérifie la présence des entrées, pas leur nombre
        assertThat(journal).contains("EFFACEMENT_DONNEES_LOCATAIRE").contains("EXPORT_DONNEES_LOCATAIRE")
            .contains("CONSULTATION_LOCATAIRE").contains("\"objetType\":\"LOCATAIRE\"");
    }

    @Test
    void seul_l_administrateur_exerce_les_droits_des_locataires() throws Exception {
        assertThat(gestionnaire.get("/api/locataires?recherche=lemoine").statusCode()).isEqualTo(403);
        assertThat(gestionnaire.get("/api/locataires/" + lemoine.getId() + "/export").statusCode()).isEqualTo(403);
    }

    private String saisir(String description) throws Exception {
        HttpResponse<String> reponse = gestionnaire.postJson("/api/demandes",
            "{\"canal\":\"TELEPHONE\",\"logementId\":\"" + appartement23.getId() + "\",\"description\":\""
                + description + "\",\"categorie\":\"PLOMBERIE\",\"urgence\":\"URGENTE\"}");
        assertThat(reponse.statusCode()).as("saisie de la demande").isEqualTo(201);
        String adresse = reponse.headers().firstValue("Location").orElseThrow();
        return adresse.substring(adresse.lastIndexOf('/') + 1);
    }

    private NavigateurSimule connecter(String identifiant, Role role) throws Exception {
        Utilisateur compte = utilisateurs.save(compteActif(identifiant, role, encodeur));
        NavigateurSimule navigateur = new NavigateurSimule(port);
        navigateur.seConnecter(identifiant, MOT_DE_PASSE, compte.getSecretTotp());
        return navigateur;
    }
}
