package fr.kernelis.illico.securite;

import static fr.kernelis.illico.securite.FabriqueDeComptes.MOT_DE_PASSE;
import static fr.kernelis.illico.securite.FabriqueDeComptes.compteActif;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.kernelis.illico.NavigateurSimule;
import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.prestataires.application.GestionIntervenantsService;
import fr.kernelis.illico.prestataires.application.IntervenantVue;
import fr.kernelis.illico.prestataires.domain.CorpsDeMetier;
import fr.kernelis.illico.prestataires.domain.DelaisContractuels;
import fr.kernelis.illico.securite.application.EnvoiLienActivation;
import fr.kernelis.illico.securite.application.GestionComptesService;
import fr.kernelis.illico.securite.application.OperationSurCompteRefuseeException;
import fr.kernelis.illico.securite.domain.Base32;
import fr.kernelis.illico.securite.domain.IdentifiantNormalise;
import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.Totp;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * US-07 : la gestion des comptes, à travers toute la chaîne (session, API, base).
 * Le mail est simulé : on récupère le jeton qu'il aurait porté, comme le ferait son destinataire.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class GestionComptesIntegrationTest {

    private static final String ADMIN = "admin.si@logis-estuaire.fr";
    private static final String NOUVEL_AGENT = "julie.morel@logis-estuaire.fr";
    private static final String MOT_DE_PASSE_CHOISI = "trois mots longs suffisent";

    @Value("${local.server.port}")
    private int port;

    @MockitoBean
    private EnvoiLienActivation envoi;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Autowired
    private GestionComptesService gestion;

    @Autowired
    private GestionIntervenantsService intervenants;

    @Autowired
    private PasswordEncoder encodeur;

    @Autowired
    private JdbcTemplate base;

    private NavigateurSimule administrateur;
    private Utilisateur compteAdministrateur;

    @BeforeEach
    void preparer() throws Exception {
        when(envoi.envoyer(anyString(), any(), anyString())).thenReturn(true);
        compteAdministrateur = utilisateurs.save(compteActif(ADMIN, Role.ADMINISTRATEUR, encodeur));
        administrateur = connecter(compteAdministrateur);
    }

    @AfterEach
    void nettoyer() {
        utilisateurs.deleteAll();
        base.update("DELETE FROM technicien");
        base.update("DELETE FROM intervenant WHERE type = 'PRESTATAIRE'");
    }

    /** Critère 1 : un nouvel agent reçoit un lien d'activation, qui ne sert qu'une fois. */
    @Test
    void un_nouvel_agent_active_son_compte_par_un_lien_a_usage_unique() throws Exception {
        HttpResponse<String> creation = creer(NOUVEL_AGENT, "GESTIONNAIRE");
        assertThat(creation.statusCode()).isEqualTo(201);
        assertThat(creation.body()).contains("\"lienEnvoye\":true").contains("\"statut\":\"EN_ATTENTE_ACTIVATION\"");
        String jeton = jetonEnvoyeA(NOUVEL_AGENT);
        NavigateurSimule agent = new NavigateurSimule(port);

        HttpResponse<String> invitation = agent.postJson("/api/activation/invitation", "{\"jeton\":\"" + jeton + "\"}");
        assertThat(invitation.statusCode()).isEqualTo(200);
        assertThat(invitation.body()).contains(NOUVEL_AGENT).contains("Gestionnaire");
        String cle = extraire(invitation.body(), "cleSecondFacteur");

        // Un mot de passe trop court, puis un code faux : refusés, et le lien reste valable
        assertThat(activer(agent, jeton, "court", code(cle)).statusCode()).isEqualTo(400);
        assertThat(activer(agent, jeton, MOT_DE_PASSE_CHOISI, "000000").statusCode()).isEqualTo(400);

        assertThat(activer(agent, jeton, MOT_DE_PASSE_CHOISI, code(cle)).statusCode()).isEqualTo(204);
        // Le lien ne sert qu'une fois
        assertThat(activer(agent, jeton, MOT_DE_PASSE_CHOISI, code(cle)).statusCode()).isEqualTo(410);
        assertThat(agent.postJson("/api/activation/invitation", "{\"jeton\":\"" + jeton + "\"}").statusCode())
            .isEqualTo(410);

        // Le compte est actif : son titulaire se connecte avec ce qu'il vient de choisir
        NavigateurSimule connexion = new NavigateurSimule(port);
        connexion.seConnecter(NOUVEL_AGENT, MOT_DE_PASSE_CHOISI, cle);
        assertThat(connexion.get("/api/auth/moi").body()).contains(NOUVEL_AGENT);
    }

    @Test
    void un_nouveau_lien_annule_le_precedent() throws Exception {
        String id = extraire(creer(NOUVEL_AGENT, "GESTIONNAIRE").body(), "id");
        String premier = jetonEnvoyeA(NOUVEL_AGENT);

        assertThat(administrateur.postJson("/api/comptes/" + id + "/lien-activation", "{}").statusCode())
            .isEqualTo(200);

        NavigateurSimule agent = new NavigateurSimule(port);
        assertThat(agent.postJson("/api/activation/invitation", "{\"jeton\":\"" + premier + "\"}").statusCode())
            .isEqualTo(410);
    }

    /** Critère 2 : un compte désactivé ne se connecte plus, et sa session ouverte est coupée. */
    @Test
    void un_compte_desactive_perd_sa_session_et_ne_peut_plus_se_connecter() throws Exception {
        Utilisateur agent = utilisateurs.save(compteActif(NOUVEL_AGENT, Role.GESTIONNAIRE, encodeur));
        NavigateurSimule sessionOuverte = connecter(agent);
        assertThat(sessionOuverte.get("/api/demandes").statusCode()).isEqualTo(200);

        HttpResponse<String> desactivation = administrateur.postJson(
            "/api/comptes/" + agent.getId() + "/desactivation", "{}");

        assertThat(desactivation.statusCode()).isEqualTo(200);
        assertThat(desactivation.body()).contains("\"statut\":\"DESACTIVE\"");
        assertThat(sessionOuverte.get("/api/demandes").statusCode()).isEqualTo(401);
        HttpResponse<String> nouvelleTentative = new NavigateurSimule(port).postJson("/api/auth/connexion",
            "{\"identifiant\":\"" + NOUVEL_AGENT + "\",\"motDePasse\":\"" + MOT_DE_PASSE + "\"}");
        assertThat(nouvelleTentative.statusCode()).isEqualTo(401);
    }

    @Test
    void un_changement_de_role_ferme_la_session_ouverte() throws Exception {
        Utilisateur agent = utilisateurs.save(compteActif(NOUVEL_AGENT, Role.GESTIONNAIRE, encodeur));
        NavigateurSimule sessionOuverte = connecter(agent);

        HttpResponse<String> modification = administrateur.putJson("/api/comptes/" + agent.getId(),
            "{\"role\":\"RESPONSABLE_RESIDENCE\",\"codeResidence\":\"CLF\"}");

        assertThat(modification.statusCode()).isEqualTo(200);
        assertThat(modification.body()).contains("\"codeResidence\":\"CLF\"");
        assertThat(sessionOuverte.get("/api/demandes").statusCode()).isEqualTo(401);
    }

    @Test
    void l_administrateur_ne_peut_ni_se_desactiver_ni_changer_son_propre_role() throws Exception {
        String moi = "/api/comptes/" + compteAdministrateur.getId();

        assertThat(administrateur.postJson(moi + "/desactivation", "{}").statusCode()).isEqualTo(409);
        assertThat(administrateur.putJson(moi, "{\"role\":\"GESTIONNAIRE\"}").statusCode()).isEqualTo(409);
        assertThat(administrateur.get("/api/comptes").statusCode()).isEqualTo(200);
    }

    @Test
    void le_dernier_administrateur_actif_ne_peut_pas_etre_desactive() {
        assertThatThrownBy(() -> gestion.desactiver(compteAdministrateur.getId(), null))
            .isInstanceOf(OperationSurCompteRefuseeException.class)
            .hasMessageContaining("dernier administrateur");
    }

    @Test
    void les_comptes_hors_du_role_de_l_administrateur_sont_refuses() throws Exception {
        assertThat(creer("odette.lemoine@exemple.fr", "LOCATAIRE").statusCode()).isEqualTo(400);
        assertThat(creer("inconnu@plomberie.fr", "TECHNICIEN").body()).contains("Prestataires");
        assertThat(creer("pas-une-adresse", "GESTIONNAIRE").statusCode()).isEqualTo(400);
        assertThat(creer(ADMIN, "GESTIONNAIRE").statusCode()).isEqualTo(409);
        assertThat(creer("resp@logis-estuaire.fr", "RESPONSABLE_RESIDENCE").statusCode()).isEqualTo(400);
    }

    @Test
    void un_technicien_d_une_entreprise_sous_contrat_peut_recevoir_un_compte() throws Exception {
        IntervenantVue dupont = intervenants.enregistrerPrestataire("Plomberie Dupont",
            Set.of(CorpsDeMetier.PLOMBIER), new DelaisContractuels(4, 48, 20));
        intervenants.ajouterTechnicien(dupont.id(), "Marc", "Leroy", "marc.leroy@plomberie-dupont.fr");

        assertThat(creer("Marc.Leroy@plomberie-dupont.fr", "TECHNICIEN").statusCode()).isEqualTo(201);
    }

    /** Critère 3 : un compte sans connexion depuis 90 jours est signalé, en tête de liste. */
    @Test
    void les_comptes_inactifs_depuis_90_jours_sont_signales() throws Exception {
        Utilisateur ancien = utilisateurs.save(compteActif("ancien.agent@logis-estuaire.fr", encodeur));
        Utilisateur recent = utilisateurs.save(compteActif("agent.recent@logis-estuaire.fr", encodeur));
        base.update("UPDATE utilisateur SET derniere_connexion = ? WHERE id = ?",
            Timestamp.from(Instant.now().minus(100, ChronoUnit.DAYS)), ancien.getId());
        base.update("UPDATE utilisateur SET derniere_connexion = ? WHERE id = ?",
            Timestamp.from(Instant.now().minus(89, ChronoUnit.DAYS)), recent.getId());

        String liste = administrateur.get("/api/comptes").body();

        assertThat(liste).startsWith("[{\"id\":\"" + ancien.getId());
        assertThat(liste).contains("\"joursSansConnexion\":100,\"aSignaler\":true");
        assertThat(liste).contains("\"joursSansConnexion\":89,\"aSignaler\":false");
    }

    @Test
    void chaque_operation_sur_un_compte_est_tracee_dans_le_journal_d_audit() throws Exception {
        String id = extraire(creer(NOUVEL_AGENT, "GESTIONNAIRE").body(), "id");
        administrateur.postJson("/api/comptes/" + id + "/desactivation", "{}");

        String journal = administrateur.get("/api/audit?objet=" + NOUVEL_AGENT).body();

        assertThat(journal).contains("DESACTIVATION_COMPTE").contains("ENVOI_LIEN_ACTIVATION")
            .contains("CREATION_COMPTE").contains("\"auteur\":\"" + ADMIN + "\"");
        assertThat(utilisateurs.findByIdentifiant(new IdentifiantNormalise(NOUVEL_AGENT))).isPresent();
    }

    @Test
    void seul_l_administrateur_gere_les_comptes() throws Exception {
        Utilisateur agent = utilisateurs.save(compteActif(NOUVEL_AGENT, Role.GESTIONNAIRE, encodeur));

        assertThat(connecter(agent).get("/api/comptes").statusCode()).isEqualTo(403);
    }

    private HttpResponse<String> creer(String identifiant, String role) throws Exception {
        return administrateur.postJson("/api/comptes",
            "{\"identifiant\":\"" + identifiant + "\",\"role\":\"" + role + "\"}");
    }

    private String jetonEnvoyeA(String identifiant) {
        ArgumentCaptor<String> jeton = ArgumentCaptor.forClass(String.class);
        verify(envoi, org.mockito.Mockito.atLeastOnce()).envoyer(eq(identifiant), any(), jeton.capture());
        return jeton.getValue();
    }

    private static HttpResponse<String> activer(NavigateurSimule navigateur, String jeton, String motDePasse,
                                                String code) throws Exception {
        return navigateur.postJson("/api/activation", "{\"jeton\":\"" + jeton + "\",\"motDePasse\":\"" + motDePasse
            + "\",\"code\":\"" + code + "\"}");
    }

    private static String code(String cle) {
        return Totp.code(Base32.decoder(cle), Totp.pas(Instant.now()), 6);
    }

    private static String extraire(String json, String champ) {
        Matcher valeur = Pattern.compile("\"" + champ + "\":\"([^\"]+)\"").matcher(json);
        assertThat(valeur.find()).as("champ %s dans %s", champ, json).isTrue();
        return valeur.group(1);
    }

    private NavigateurSimule connecter(Utilisateur compte) throws Exception {
        NavigateurSimule navigateur = new NavigateurSimule(port);
        navigateur.seConnecter(compte.getIdentifiant().valeur(), MOT_DE_PASSE, compte.getSecretTotp());
        return navigateur;
    }
}
