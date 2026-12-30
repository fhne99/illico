package fr.kernelis.illico.securite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import fr.kernelis.illico.demandes.api.DemandeController;
import fr.kernelis.illico.demandes.api.SuiviDemandeController;
import fr.kernelis.illico.demandes.application.ConsultationDemandesService;
import fr.kernelis.illico.demandes.application.DemandeVue;
import fr.kernelis.illico.demandes.application.SaisieDemandeService;
import fr.kernelis.illico.demandes.application.SuiviDemandeService;
import fr.kernelis.illico.patrimoine.api.ImportController;
import fr.kernelis.illico.patrimoine.application.ConsultationImportsService;
import fr.kernelis.illico.patrimoine.application.LancementImport;
import fr.kernelis.illico.prestataires.api.IntervenantController;
import fr.kernelis.illico.prestataires.application.GestionIntervenantsService;
import fr.kernelis.illico.prestataires.application.IntervenantVue;
import fr.kernelis.illico.rgpd.api.LocataireController;
import fr.kernelis.illico.rgpd.application.DroitsDesLocataires;
import fr.kernelis.illico.rgpd.application.ExportDonneesLocataire;
import fr.kernelis.illico.securite.api.CompteController;
import fr.kernelis.illico.securite.api.JournalAuditController;
import fr.kernelis.illico.securite.application.CalculPerimetre;
import fr.kernelis.illico.securite.application.ConsultationJournalAudit;
import fr.kernelis.illico.securite.application.ControleDesSessions;
import fr.kernelis.illico.securite.application.GestionComptesService;
import fr.kernelis.illico.securite.application.ResultatEnvoi;
import fr.kernelis.illico.securite.config.SecurityConfig;
import fr.kernelis.illico.securite.domain.Role;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * US-02 : la matrice des autorisations, vérifiée règle par règle.
 * Pour chaque route protégée et chaque rôle, l'API autorise ou répond 403 ; sans session, elle répond 401.
 * Les services sont simulés : seul le contrôle d'accès est testé ici, le comportement métier l'est ailleurs.
 * La même matrice est publiée dans le manuel technique (section « Rôles et autorisations »).
 */
@WebMvcTest(controllers = {DemandeController.class, SuiviDemandeController.class, ImportController.class,
    IntervenantController.class, JournalAuditController.class, CompteController.class, LocataireController.class})
@Import(SecurityConfig.class)
class MatriceAutorisationsTest {

    private static final String DEMANDE = "/api/demandes/2027-000142";
    private static final String LOCATAIRE = "/api/locataires/6c2e9a10-3b4d-4f5e-8a7b-9c0d1e2f3a4b";
    private static final String COMPTE = "/api/comptes/5b1f0c2e-7a3d-4e8b-9c10-2d4e6f8a0b1c";
    private static final String NOUVEAU_COMPTE = """
        {"identifiant":"julie.morel@logis-estuaire.fr","role":"GESTIONNAIRE"}""";

    private static final String SAISIE = """
        {"canal":"TELEPHONE","logementId":"3f1c2a6e-8b0d-4c4e-9f6a-2d7b1e5c9a10",
         "description":"Fuite au plafond","categorie":"PLOMBERIE","urgence":"URGENTE"}""";
    private static final String QUALIFICATION = """
        {"categorie":"PLOMBERIE","urgence":"URGENTE"}""";
    private static final String NOUVELLE_INTERVENTION = """
        {"corpsDeMetier":"PLAQUISTE"}""";
    private static final String PLANIFICATION = """
        {"debut":"2027-02-02T08:00:00Z","fin":"2027-02-02T10:00:00Z",
         "intervenantId":"8d2e7c1a-4b5f-4e3a-9c6d-1f2a3b4c5d6e"}""";

    /** Une règle : une route, et les seuls rôles qui y ont droit. */
    record Regle(HttpMethod methode, String chemin, String modele, String corps, Set<Role> autorises) {
        @Override
        public String toString() {
            return methode + " " + chemin;
        }
    }

    private static final Set<Role> GESTIONNAIRE = Set.of(Role.GESTIONNAIRE);
    private static final Set<Role> GESTIONNAIRE_OU_TECHNICIEN = Set.of(Role.GESTIONNAIRE, Role.TECHNICIEN);
    private static final Set<Role> ADMINISTRATEUR = Set.of(Role.ADMINISTRATEUR);
    /** US-03 : chacun consulte les demandes de son périmètre, sauf l'administrateur. */
    private static final Set<Role> CONSULTATION =
        Set.of(Role.GESTIONNAIRE, Role.RESPONSABLE_RESIDENCE, Role.TECHNICIEN, Role.LOCATAIRE);
    private static final String INTERVENANT = "/api/intervenants/7a0c3c52-0d1e-4b8a-9c41-3f5d2e6b8a10";
    private static final String INTERVENANT_CORPS = """
        {"nom":"Plâtrerie Morel","corpsDeMetier":["PLAQUISTE"],
         "delais":{"heuresImmediate":4,"heuresUrgente":48,"joursNormale":20}}""";
    private static final String TECHNICIEN = """
        {"nom":"Morel","prenom":"Julien","identifiant":"julien.morel@platrerie-morel.fr"}""";
    private static final String RAPPORT = "/api/imports/8d2e7c1a-4b5f-4e3a-9c6d-1f2a3b4c5d6e";

    /** La matrice des autorisations de l'API. Toute nouvelle route doit y être ajoutée (voir le dernier test). */
    static final List<Regle> MATRICE = List.of(
        new Regle(HttpMethod.POST, "/api/demandes", "/api/demandes", SAISIE, GESTIONNAIRE),
        new Regle(HttpMethod.GET, "/api/demandes", "/api/demandes", null, CONSULTATION),
        new Regle(HttpMethod.GET, DEMANDE, "/api/demandes/{numero}", null, CONSULTATION),
        new Regle(HttpMethod.POST, DEMANDE + "/qualification", "/api/demandes/{numero}/qualification",
            QUALIFICATION, GESTIONNAIRE),
        new Regle(HttpMethod.POST, DEMANDE + "/interventions", "/api/demandes/{numero}/interventions",
            NOUVELLE_INTERVENTION, GESTIONNAIRE),
        new Regle(HttpMethod.POST, DEMANDE + "/planification", "/api/demandes/{numero}/planification",
            PLANIFICATION, GESTIONNAIRE),
        new Regle(HttpMethod.POST, DEMANDE + "/intervention-courante/demarrage",
            "/api/demandes/{numero}/intervention-courante/demarrage", null, GESTIONNAIRE_OU_TECHNICIEN),
        new Regle(HttpMethod.POST, DEMANDE + "/intervention-courante/fin",
            "/api/demandes/{numero}/intervention-courante/fin", null, GESTIONNAIRE_OU_TECHNICIEN),
        new Regle(HttpMethod.POST, DEMANDE + "/intervention-courante/absence",
            "/api/demandes/{numero}/intervention-courante/absence", null, GESTIONNAIRE_OU_TECHNICIEN),
        new Regle(HttpMethod.POST, DEMANDE + "/cloture", "/api/demandes/{numero}/cloture", null, GESTIONNAIRE),
        // US-06 : imports du patrimoine
        new Regle(HttpMethod.GET, "/api/imports", "/api/imports", null, ADMINISTRATEUR),
        new Regle(HttpMethod.GET, RAPPORT, "/api/imports/{id}", null, ADMINISTRATEUR),
        new Regle(HttpMethod.POST, "/api/imports", "/api/imports", null, ADMINISTRATEUR),
        // US-08 : régie et entreprises prestataires
        new Regle(HttpMethod.GET, "/api/intervenants", "/api/intervenants", null, ADMINISTRATEUR),
        new Regle(HttpMethod.GET, INTERVENANT, "/api/intervenants/{id}", null, ADMINISTRATEUR),
        new Regle(HttpMethod.POST, "/api/intervenants", "/api/intervenants", INTERVENANT_CORPS, ADMINISTRATEUR),
        new Regle(HttpMethod.PUT, INTERVENANT, "/api/intervenants/{id}", INTERVENANT_CORPS, ADMINISTRATEUR),
        new Regle(HttpMethod.POST, INTERVENANT + "/techniciens", "/api/intervenants/{id}/techniciens",
            TECHNICIEN, ADMINISTRATEUR),
        new Regle(HttpMethod.POST, INTERVENANT + "/desactivation", "/api/intervenants/{id}/desactivation", null,
            ADMINISTRATEUR),
        // US-04 : journal d'audit, en lecture seule
        new Regle(HttpMethod.GET, "/api/audit", "/api/audit", null, ADMINISTRATEUR),
        // US-07 : gestion des comptes
        new Regle(HttpMethod.GET, "/api/comptes", "/api/comptes", null, ADMINISTRATEUR),
        new Regle(HttpMethod.POST, "/api/comptes", "/api/comptes", NOUVEAU_COMPTE, ADMINISTRATEUR),
        new Regle(HttpMethod.PUT, COMPTE, "/api/comptes/{id}", "{\"role\":\"GESTIONNAIRE\"}", ADMINISTRATEUR),
        new Regle(HttpMethod.POST, COMPTE + "/desactivation", "/api/comptes/{id}/desactivation", null,
            ADMINISTRATEUR),
        new Regle(HttpMethod.POST, COMPTE + "/lien-activation", "/api/comptes/{id}/lien-activation", null,
            ADMINISTRATEUR),
        // US-05 : droits des locataires sur leurs données
        new Regle(HttpMethod.GET, "/api/locataires?recherche=lemoine", "/api/locataires", null, ADMINISTRATEUR),
        new Regle(HttpMethod.GET, LOCATAIRE, "/api/locataires/{id}", null, ADMINISTRATEUR),
        new Regle(HttpMethod.GET, LOCATAIRE + "/export", "/api/locataires/{id}/export", null, ADMINISTRATEUR),
        new Regle(HttpMethod.POST, LOCATAIRE + "/effacement", "/api/locataires/{id}/effacement",
            "{\"confirmation\":\"LOC-0142\"}", ADMINISTRATEUR));

    @Autowired
    private MockMvc mvc;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping routes;

    @MockitoBean
    private SaisieDemandeService saisie;

    @MockitoBean
    private ConsultationDemandesService consultation;

    @MockitoBean
    private SuiviDemandeService suivi;

    @MockitoBean
    private ConsultationImportsService consultationImports;

    @MockitoBean
    private LancementImport lancementImport;

    @MockitoBean
    private GestionIntervenantsService gestionIntervenants;

    @MockitoBean
    private CalculPerimetre perimetres;

    @MockitoBean
    private ConsultationJournalAudit journalAudit;

    @MockitoBean
    private GestionComptesService gestionComptes;

    @MockitoBean
    private DroitsDesLocataires droitsDesLocataires;

    /** Requis par le filtre des sessions (US-07) ; ici, les utilisateurs simulés ne sont pas des comptes Illico. */
    @MockitoBean
    private ControleDesSessions controleDesSessions;

    @BeforeEach
    void simulerLesServices() {
        // La saisie construit l'adresse de la demande créée : elle a besoin d'une réponse
        when(saisie.saisirPourLeCompte(any(), any())).thenReturn(mock(DemandeVue.class));
        when(gestionIntervenants.enregistrerPrestataire(any(), any(), any())).thenReturn(mock(IntervenantVue.class));
        when(gestionComptes.creer(any(), any(), any())).thenReturn(mock(ResultatEnvoi.class));
        // L'export nomme son fichier d'après le code du locataire
        when(droitsDesLocataires.exporter(any())).thenReturn(new ExportDonneesLocataire(null, null, null, null,
            new ExportDonneesLocataire.Locataire("LOC-0142", null, "Lemoine", null, null, null, null, null),
            null, List.of(), null));
    }

    /** Chaque couple (règle, rôle) est un cas de test : 29 règles × 5 rôles. */
    static Stream<Arguments> chaqueRegleEtChaqueRole() {
        return MATRICE.stream().flatMap(regle -> Arrays.stream(Role.values())
            .map(role -> Arguments.of(regle, role)));
    }

    @ParameterizedTest(name = "{0} par {1}")
    @MethodSource("chaqueRegleEtChaqueRole")
    void chaque_role_n_accede_qu_aux_routes_de_son_metier(Regle regle, Role role) throws Exception {
        int statut = mvc.perform(requete(regle).with(user("utilisateur@logis-estuaire.fr").roles(role.name())))
            .andReturn().getResponse().getStatus();

        if (regle.autorises().contains(role)) {
            assertThat(statut).as("%s doit être autorisé à %s", role, regle).isNotIn(401, 403);
        } else {
            assertThat(statut).as("%s doit être refusé sur %s", role, regle).isEqualTo(403);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("regles")
    void sans_session_l_api_repond_401(Regle regle) throws Exception {
        int statut = mvc.perform(requete(regle)).andReturn().getResponse().getStatus();

        assertThat(statut).isEqualTo(401);
    }

    /** Garde-fou : une route ajoutée à l'API sans règle dans la matrice fait échouer la construction. */
    @Test
    void toutes_les_routes_de_l_api_figurent_dans_la_matrice() {
        Set<String> routesDeclarees = routes.getHandlerMethods().keySet().stream()
            .flatMap(MatriceAutorisationsTest::methodesEtChemins)
            .filter(route -> route.contains("/api/"))
            .collect(Collectors.toSet());
        Set<String> routesDeLaMatrice = MATRICE.stream()
            .map(regle -> regle.methode() + " " + regle.modele())
            .collect(Collectors.toSet());

        assertThat(routesDeLaMatrice).isEqualTo(routesDeclarees);
    }

    static Stream<Regle> regles() {
        return MATRICE.stream();
    }

    private static Stream<String> methodesEtChemins(RequestMappingInfo info) {
        return info.getMethodsCondition().getMethods().stream()
            .flatMap(methode -> info.getPatternValues().stream().map(chemin -> methode.name() + " " + chemin));
    }

    private static MockHttpServletRequestBuilder requete(Regle regle) {
        MockHttpServletRequestBuilder requete = request(regle.methode(), regle.chemin()).with(csrf());
        if (regle.corps() != null) {
            requete.contentType(MediaType.APPLICATION_JSON).content(regle.corps());
        }
        return requete;
    }
}
