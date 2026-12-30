package fr.kernelis.illico.securite;

import static fr.kernelis.illico.securite.FabriqueDeComptes.MOT_DE_PASSE;
import static fr.kernelis.illico.securite.FabriqueDeComptes.compteActif;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.kernelis.illico.NavigateurSimule;
import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import fr.kernelis.illico.patrimoine.domain.Adresse;
import fr.kernelis.illico.patrimoine.domain.CodeExterne;
import fr.kernelis.illico.patrimoine.domain.Emplacement;
import fr.kernelis.illico.patrimoine.domain.Logement;
import fr.kernelis.illico.patrimoine.domain.Residence;
import fr.kernelis.illico.patrimoine.domain.TypeLogement;
import fr.kernelis.illico.patrimoine.infrastructure.LogementRepository;
import fr.kernelis.illico.patrimoine.infrastructure.ResidenceRepository;
import fr.kernelis.illico.securite.application.PurgeJournalAudit;
import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * US-04 : le journal d'audit, à travers toute la chaîne (session, API, base).
 * Critère 1 : chaque consultation d'une fiche et chaque modification d'une demande crée une entrée.
 * Critère 2 : seul l'administrateur le consulte, et personne ne peut le modifier, pas même par SQL.
 * Critère 3 : il n'est conservé que la durée définie (ADR-0008).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class JournalAuditIntegrationTest {

    private static final String GESTIONNAIRE = "claire.dubois@logis-estuaire.fr";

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
    private PurgeJournalAudit purge;

    @Autowired
    private PasswordEncoder encodeur;

    @Autowired
    private JdbcTemplate base;

    private NavigateurSimule gestionnaire;
    private NavigateurSimule administrateur;
    private Logement logement;

    @BeforeEach
    void preparer() throws Exception {
        Residence residence = residences.save(Residence.creer(new CodeExterne("CLF"), "Le Clos Fleuri",
            new Adresse("12 rue des Lilas", "33700", "Mérignac")));
        logement = logements.save(Logement.creer(new CodeExterne("CLF-023"), residence,
            new Emplacement(null, "2", "23"), TypeLogement.T3));
        gestionnaire = connecter(GESTIONNAIRE, Role.GESTIONNAIRE);
        administrateur = connecter("admin.si@logis-estuaire.fr", Role.ADMINISTRATEUR);
    }

    @AfterEach
    void nettoyer() {
        demandes.deleteAll();
        utilisateurs.deleteAll();
        logements.deleteAll();
        residences.deleteAll();
    }

    @Test
    void chaque_consultation_et_chaque_modification_d_une_demande_est_tracee() throws Exception {
        String numero = saisir();
        assertThat(gestionnaire.get("/api/demandes/" + numero).statusCode()).isEqualTo(200);
        assertThat(gestionnaire.postJson("/api/demandes/" + numero + "/qualification",
            "{\"categorie\":\"PLOMBERIE\",\"urgence\":\"URGENTE\"}").statusCode()).isEqualTo(200);

        HttpResponse<String> journal = administrateur.get("/api/audit?demande=" + numero);

        assertThat(journal.statusCode()).isEqualTo(200);
        assertThat(journal.body()).contains("\"nombreDEntrees\":3");
        // Les plus récentes d'abord ; auteur, rôle, action et objet sur chaque ligne
        assertThat(actions(journal.body()))
            .containsExactly("QUALIFICATION_DEMANDE", "CONSULTATION_DEMANDE", "SAISIE_DEMANDE");
        assertThat(journal.body())
            .contains("\"auteur\":\"" + GESTIONNAIRE + "\"")
            .contains("\"auteurRole\":\"GESTIONNAIRE\"")
            .contains("\"objetType\":\"DEMANDE\"")
            .contains("\"objetReference\":\"" + numero + "\"")
            .contains("\"survenueLe\"");
    }

    @Test
    void une_demande_refusee_ou_hors_perimetre_ne_laisse_pas_de_trace() throws Exception {
        String numero = saisir();
        NavigateurSimule locataire = connecter("inconnu@exemple.fr", Role.LOCATAIRE);

        // Hors du périmètre du locataire : 404, la fiche n'a pas été montrée
        assertThat(locataire.get("/api/demandes/" + numero).statusCode()).isEqualTo(404);
        // Une demande nouvelle ne peut pas être clôturée : le domaine refuse, rien n'a changé
        assertThat(gestionnaire.postJson("/api/demandes/" + numero + "/cloture", "{}").statusCode()).isEqualTo(409);

        assertThat(actions(administrateur.get("/api/audit?demande=" + numero).body()))
            .containsExactly("SAISIE_DEMANDE");
    }

    @Test
    void le_journal_se_filtre_par_auteur_et_par_periode() throws Exception {
        String numero = saisir();
        NavigateurSimule autre = connecter("paul.martin@logis-estuaire.fr", Role.GESTIONNAIRE);
        autre.get("/api/demandes/" + numero);

        assertThat(actions(administrateur.get("/api/audit?demande=" + numero + "&auteur=PAUL").body()))
            .containsExactly("CONSULTATION_DEMANDE");
        assertThat(administrateur.get("/api/audit?demande=" + numero + "&au=2020-12-31").body())
            .contains("\"nombreDEntrees\":0");
        assertThat(administrateur.get("/api/audit?demande=" + numero + "&du=2020-01-01").body())
            .contains("\"nombreDEntrees\":2");
    }

    @Test
    void seul_l_administrateur_consulte_le_journal() throws Exception {
        assertThat(gestionnaire.get("/api/audit").statusCode()).isEqualTo(403);
        assertThat(administrateur.get("/api/audit").statusCode()).isEqualTo(200);
    }

    @Test
    void la_base_refuse_de_modifier_ou_de_vider_le_journal() throws Exception {
        String numero = saisir();

        assertThatThrownBy(() -> base.update(
            "UPDATE entree_audit SET auteur_identifiant = 'quelqu.un@ailleurs.fr' WHERE objet_reference = ?", numero))
            .isInstanceOf(DataAccessException.class)
            .hasMessageContaining("ne peut pas être modifié");
        assertThatThrownBy(() -> base.update("DELETE FROM entree_audit WHERE objet_reference = ?", numero))
            .isInstanceOf(DataAccessException.class)
            .hasMessageContaining("moins de six mois");
        assertThatThrownBy(() -> base.execute("TRUNCATE entree_audit"))
            .isInstanceOf(DataAccessException.class)
            .hasMessageContaining("ne peut pas être vidé");
        assertThat(actions(administrateur.get("/api/audit?demande=" + numero).body()))
            .containsExactly("SAISIE_DEMANDE");
    }

    @Test
    void la_purge_ne_supprime_que_les_entrees_de_plus_d_un_an() {
        String reference = "PURGE-" + UUID.randomUUID();
        Instant maintenant = Instant.now();
        ajouterEntree(reference, maintenant.minus(400, ChronoUnit.DAYS));
        ajouterEntree(reference, maintenant.minus(300, ChronoUnit.DAYS));
        ajouterEntree(reference, maintenant.minus(1, ChronoUnit.DAYS));

        purge.purger();

        List<Timestamp> restantes = base.queryForList(
            "SELECT survenue_le FROM entree_audit WHERE objet_reference = ? ORDER BY survenue_le", Timestamp.class,
            reference);
        assertThat(restantes).hasSize(2);
        assertThat(restantes.getFirst().toInstant()).isAfter(maintenant.minus(365, ChronoUnit.DAYS));
    }

    private void ajouterEntree(String reference, Instant date) {
        base.update("""
            INSERT INTO entree_audit (id, survenue_le, auteur_identifiant, action, objet_type, objet_reference)
            VALUES (?, ?, 'claire.dubois@logis-estuaire.fr', 'CONSULTATION_DEMANDE', 'DEMANDE', ?)""",
            UUID.randomUUID(), Timestamp.from(date), reference);
    }

    /** Les actions d'une page du journal, dans l'ordre. */
    private static List<String> actions(String page) {
        return java.util.regex.Pattern.compile("\"action\":\"([A-Z_]+)\"").matcher(page).results()
            .map(resultat -> resultat.group(1)).toList();
    }

    private NavigateurSimule connecter(String identifiant, Role role) throws Exception {
        Utilisateur compte = utilisateurs.save(compteActif(identifiant, role, encodeur));
        NavigateurSimule navigateur = new NavigateurSimule(port);
        navigateur.seConnecter(identifiant, MOT_DE_PASSE, compte.getSecretTotp());
        return navigateur;
    }

    private String saisir() throws Exception {
        HttpResponse<String> reponse = gestionnaire.postJson("/api/demandes",
            "{\"canal\":\"TELEPHONE\",\"logementId\":\"" + logement.getId() + "\",\"description\":\"Fuite\","
                + "\"categorie\":\"PLOMBERIE\",\"urgence\":\"URGENTE\"}");
        assertThat(reponse.statusCode()).as("saisie de la demande").isEqualTo(201);
        String adresse = reponse.headers().firstValue("Location").orElseThrow();
        return adresse.substring(adresse.lastIndexOf('/') + 1);
    }
}
