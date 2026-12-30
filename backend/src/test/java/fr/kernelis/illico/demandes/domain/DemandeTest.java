package fr.kernelis.illico.demandes.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import fr.kernelis.illico.demandes.domain.statut.ActionDemande;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import fr.kernelis.illico.demandes.domain.statut.TransitionInterditeException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DemandeTest {

    /** Lundi 1er février 2027, 9 h à Paris. */
    private static final Instant T0 = Instant.parse("2027-02-01T08:00:00Z");
    private static final Instant PLUS_TARD = T0.plus(Duration.ofHours(2));
    private static final NumeroDemande NUMERO = new NumeroDemande(2027, 142);
    private static final CalculEcheance CALCUL = CalculEcheance.parDefaut();
    private static final IntervenantId PLOMBERIE_DUPONT = new IntervenantId(UUID.randomUUID());
    private static final IntervenantId PLATRERIE_MARTIN = new IntervenantId(UUID.randomUUID());
    private static final Creneau MARDI_MATIN = creneau("2027-02-02T08:00:00Z");
    private static final Creneau JEUDI_MATIN = creneau("2027-02-04T08:00:00Z");

    // --- Saisie (pattern Factory) -----------------------------------------------------------

    @Test
    void une_demande_saisie_en_ligne_est_nouvelle_et_a_deja_une_echeance() {
        Demande demande = Demande.saisirEnLigne(NUMERO, fuiteSousEvier(Urgence.URGENTE), CALCUL, T0);

        assertThat(demande.statut()).isEqualTo(StatutDemande.NOUVELLE);
        assertThat(demande.canal()).isEqualTo(Canal.APPLICATION);
        assertThat(demande.echeance()).isEqualTo(CALCUL.calculer(Urgence.URGENTE, T0));
    }

    /** Les grands-parents qui appellent : le gestionnaire saisit à leur place et note par où ils ont prévenu. */
    @Test
    void un_gestionnaire_saisit_une_demande_pour_le_compte_d_un_locataire_qui_a_telephone() {
        Demande demande = Demande.saisirPourLeCompte(NUMERO, fuiteSousEvier(Urgence.NORMALE), Canal.TELEPHONE,
            CALCUL, T0);

        assertThat(demande.canal()).isEqualTo(Canal.TELEPHONE);
    }

    @Test
    void une_saisie_pour_le_compte_ne_peut_pas_pretendre_venir_de_l_application() {
        assertThatThrownBy(() -> Demande.saisirPourLeCompte(NUMERO, fuiteSousEvier(Urgence.NORMALE),
            Canal.APPLICATION, CALCUL, T0))
            .isInstanceOf(IllegalArgumentException.class);
    }

    // --- Qualification ------------------------------------------------------------------------

    @Test
    void la_qualification_corrige_la_demande_et_fait_courir_le_delai_a_partir_de_ce_moment() {
        Demande demande = Demande.saisirEnLigne(NUMERO, fuiteSousEvier(Urgence.NORMALE), CALCUL, T0);

        demande.qualifier(Categorie.PLOMBERIE, Urgence.IMMEDIATE, CALCUL, PLUS_TARD);

        assertThat(demande.statut()).isEqualTo(StatutDemande.QUALIFIEE);
        assertThat(demande.urgence()).isEqualTo(Urgence.IMMEDIATE);
        assertThat(demande.echeance()).isEqualTo(CALCUL.calculer(Urgence.IMMEDIATE, PLUS_TARD));
    }

    /** Requalifier pour corriger la catégorie ne doit pas offrir un nouveau délai au bailleur. */
    @Test
    void une_requalification_ne_recalcule_l_echeance_que_si_l_urgence_change() {
        Demande demande = demandeQualifiee(Urgence.URGENTE);
        Instant demain = T0.plus(Duration.ofDays(1));

        demande.qualifier(Categorie.CHAUFFAGE, Urgence.URGENTE, CALCUL, demain);
        assertThat(demande.echeance()).isEqualTo(CALCUL.calculer(Urgence.URGENTE, T0));

        demande.qualifier(Categorie.CHAUFFAGE, Urgence.IMMEDIATE, CALCUL, demain);
        assertThat(demande.echeance()).isEqualTo(CALCUL.calculer(Urgence.IMMEDIATE, demain));
    }

    @Test
    void aucune_intervention_ne_peut_etre_ajoutee_avant_la_qualification() {
        Demande demande = Demande.saisirEnLigne(NUMERO, fuiteSousEvier(Urgence.NORMALE), CALCUL, T0);

        assertThatThrownBy(() -> demande.ajouterIntervention(CorpsDeMetier.PLOMBIER, T0))
            .isInstanceOf(TransitionInterditeException.class);
    }

    // --- Interventions en chaîne --------------------------------------------------------------

    /** Le trou au plafond : le plaquiste ne passe qu'une fois la fuite réparée par le plombier. */
    @Test
    void une_intervention_n_est_planifiee_qu_apres_la_fin_de_la_precedente() {
        Demande demande = demandeQualifiee(Urgence.URGENTE);
        demande.ajouterIntervention(CorpsDeMetier.PLOMBIER, T0);
        demande.ajouterIntervention(CorpsDeMetier.PLAQUISTE, T0);

        demande.planifier(MARDI_MATIN, PLOMBERIE_DUPONT, T0);
        assertThat(demande.interventions().get(0).statut()).isEqualTo(StatutIntervention.PLANIFIEE);
        assertThat(demande.interventions().get(1).statut()).isEqualTo(StatutIntervention.A_PLANIFIER);

        demande.demarrerIntervention(T0);
        demande.terminerIntervention(T0);
        demande.planifier(JEUDI_MATIN, PLATRERIE_MARTIN, T0);

        assertThat(demande.interventions().get(1).creneau()).contains(JEUDI_MATIN);
        assertThat(demande.interventions().get(1).intervenant()).contains(PLATRERIE_MARTIN);
    }

    @Test
    void une_demande_sans_intervention_n_a_rien_a_planifier() {
        Demande demande = demandeQualifiee(Urgence.NORMALE);

        assertThatThrownBy(() -> demande.planifier(MARDI_MATIN, PLOMBERIE_DUPONT, T0))
            .isInstanceOf(AucuneInterventionATraiterException.class);
        assertThat(demande.statut()).isEqualTo(StatutDemande.QUALIFIEE);
    }

    @Test
    void la_demande_redevient_a_planifier_tant_qu_il_reste_des_interventions() {
        Demande demande = demandeQualifiee(Urgence.URGENTE);
        demande.ajouterIntervention(CorpsDeMetier.PLOMBIER, T0);
        demande.ajouterIntervention(CorpsDeMetier.PLAQUISTE, T0);
        realiserInterventionCourante(demande);

        assertThat(demande.statut()).isEqualTo(StatutDemande.QUALIFIEE);
    }

    /** Locataire absent : le rendez-vous est perdu, mais l'intervention n'est pas oubliée. */
    @Test
    void une_absence_au_rendez_vous_remet_l_intervention_a_planifier() {
        Demande demande = demandeAvecUneIntervention();
        demande.planifier(MARDI_MATIN, PLOMBERIE_DUPONT, T0);

        demande.signalerAbsence(T0);

        assertThat(demande.statut()).isEqualTo(StatutDemande.QUALIFIEE);
        assertThat(demande.interventions().get(0).statut()).isEqualTo(StatutIntervention.A_PLANIFIER);
        assertThat(demande.interventions().get(0).creneau()).isEmpty();
    }

    /** Example Mapping de US-22 : le plombier découvre qu'il faudra repeindre, les travaux continuent. */
    @Test
    void ajouter_une_intervention_pendant_les_travaux_ne_change_pas_le_statut() {
        Demande demande = demandeAvecUneIntervention();
        demande.planifier(MARDI_MATIN, PLOMBERIE_DUPONT, T0);
        demande.demarrerIntervention(T0);
        demande.retirerEvenements();

        demande.ajouterIntervention(CorpsDeMetier.PEINTRE, T0);

        assertThat(demande.statut()).isEqualTo(StatutDemande.EN_COURS);
        assertThat(demande.interventions()).hasSize(2);
        assertThat(demande.retirerEvenements()).isEmpty();
    }

    // --- Actions possibles --------------------------------------------------------------------

    @Test
    void une_demande_nouvelle_ne_peut_qu_etre_qualifiee() {
        Demande demande = Demande.saisirEnLigne(NUMERO, fuiteSousEvier(Urgence.NORMALE), CALCUL, T0);

        assertThat(demande.actionsPossibles()).containsExactly(ActionDemande.QUALIFIER);
    }

    /** Le statut autorise la planification, mais il n'y a encore rien à planifier : le bouton ne doit pas apparaître. */
    @Test
    void une_demande_qualifiee_sans_intervention_ne_propose_pas_de_planifier() {
        Demande demande = demandeQualifiee(Urgence.NORMALE);

        assertThat(demande.actionsPossibles())
            .containsExactly(ActionDemande.QUALIFIER, ActionDemande.AJOUTER_INTERVENTION);
    }

    @Test
    void une_intervention_planifiee_peut_demarrer_etre_reprogrammee_ou_manquee() {
        Demande demande = demandeAvecUneIntervention();
        demande.planifier(MARDI_MATIN, PLOMBERIE_DUPONT, T0);

        assertThat(demande.actionsPossibles()).containsExactly(ActionDemande.AJOUTER_INTERVENTION,
            ActionDemande.PLANIFIER, ActionDemande.DEMARRER, ActionDemande.SIGNALER_ABSENCE);
    }

    @Test
    void une_demande_close_ne_propose_plus_aucune_action() {
        Demande demande = demandeAvecUneIntervention();
        realiserInterventionCourante(demande);
        demande.cloturer(T0);

        assertThat(demande.actionsPossibles()).isEmpty();
    }

    // --- Clôture ------------------------------------------------------------------------------

    @Test
    void une_demande_ne_se_cloture_pas_tant_qu_une_intervention_reste_ouverte() {
        Demande demande = demandeQualifiee(Urgence.URGENTE);
        demande.ajouterIntervention(CorpsDeMetier.PLOMBIER, T0);
        demande.ajouterIntervention(CorpsDeMetier.PLAQUISTE, T0);
        realiserInterventionCourante(demande);

        assertThatThrownBy(() -> demande.cloturer(T0))
            .isInstanceOf(TransitionInterditeException.class);
    }

    @Test
    void une_demande_dont_toutes_les_interventions_sont_terminees_peut_etre_close() {
        Demande demande = demandeAvecUneIntervention();
        realiserInterventionCourante(demande);
        assertThat(demande.statut()).isEqualTo(StatutDemande.TERMINEE);

        demande.cloturer(T0);

        assertThat(demande.statut()).isEqualTo(StatutDemande.CLOSE);
    }

    /** Un problème découvert après coup rouvre la demande plutôt que d'en créer une autre. */
    @Test
    void ajouter_une_intervention_a_une_demande_terminee_la_rouvre() {
        Demande demande = demandeAvecUneIntervention();
        realiserInterventionCourante(demande);

        demande.ajouterIntervention(CorpsDeMetier.PEINTRE, T0);

        assertThat(demande.statut()).isEqualTo(StatutDemande.QUALIFIEE);
        assertThat(demande.interventions()).hasSize(2);
    }

    @Test
    void une_demande_close_n_accepte_plus_aucune_modification() {
        Demande demande = demandeAvecUneIntervention();
        realiserInterventionCourante(demande);
        demande.cloturer(T0);

        assertThatThrownBy(() -> demande.qualifier(Categorie.PLOMBERIE, Urgence.NORMALE, CALCUL, T0))
            .isInstanceOf(TransitionInterditeException.class);
        assertThatThrownBy(() -> demande.ajouterIntervention(CorpsDeMetier.PEINTRE, T0))
            .isInstanceOf(TransitionInterditeException.class);
    }

    // --- Événements du domaine (pattern Observer) ---------------------------------------------

    @Test
    void chaque_changement_de_statut_produit_un_evenement_a_publier_une_seule_fois() {
        Demande demande = Demande.saisirEnLigne(NUMERO, fuiteSousEvier(Urgence.NORMALE), CALCUL, T0);

        demande.qualifier(Categorie.PLOMBERIE, Urgence.NORMALE, CALCUL, PLUS_TARD);

        assertThat(demande.retirerEvenements()).containsExactly(
            new StatutDemandeChange(NUMERO, StatutDemande.NOUVELLE, StatutDemande.QUALIFIEE, PLUS_TARD));
        assertThat(demande.retirerEvenements()).isEmpty();
    }

    /** Ajouter une intervention ne change pas le statut : le locataire n'a pas à être prévenu. */
    @Test
    void une_action_qui_ne_change_pas_le_statut_ne_produit_pas_d_evenement() {
        Demande demande = demandeQualifiee(Urgence.NORMALE);
        demande.retirerEvenements();

        demande.ajouterIntervention(CorpsDeMetier.PLOMBIER, T0);

        assertThat(demande.retirerEvenements()).isEmpty();
    }

    // --- US-05 : rattachement au locataire et anonymisation ---------------------------------------

    @Test
    void une_demande_dans_un_logement_se_rattache_une_seule_fois_a_son_locataire() {
        Demande demande = Demande.saisirEnLigne(NUMERO, fuiteSousEvier(Urgence.NORMALE), CALCUL, T0);
        UUID lemoine = UUID.randomUUID();

        demande.rattacherAuLocataire(lemoine);

        assertThat(demande.locataire()).contains(lemoine);
        assertThatThrownBy(() -> demande.rattacherAuLocataire(UUID.randomUUID()))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void une_demande_des_parties_communes_ne_concerne_aucun_locataire() {
        Signalement hall = new Signalement(Localisation.partieCommune(new ResidenceId(UUID.randomUUID()), "Hall"),
            "Éclairage en panne", Categorie.ELECTRICITE, Urgence.NORMALE);
        Demande demande = Demande.saisirEnLigne(NUMERO, hall, CALCUL, T0);

        assertThatThrownBy(() -> demande.rattacherAuLocataire(UUID.randomUUID()))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void l_anonymisation_garde_l_historique_technique_et_efface_le_texte_libre() {
        Demande demande = demandeAvecUneIntervention();
        demande.rattacherAuLocataire(UUID.randomUUID());
        realiserInterventionCourante(demande);

        demande.anonymiser();

        assertThat(demande.locataire()).isEmpty();
        assertThat(demande.description()).isEqualTo(Demande.DESCRIPTION_EFFACEE);
        assertThat(demande.numero()).isEqualTo(NUMERO);
        assertThat(demande.interventions()).hasSize(1);
        assertThat(demande.statut()).isEqualTo(StatutDemande.TERMINEE);
    }

    // --- Préparation ----------------------------------------------------------------------------

    private static Signalement fuiteSousEvier(Urgence urgence) {
        Localisation logement = Localisation.logement(new LogementId(UUID.randomUUID()));
        return new Signalement(logement, "Fuite sous l'évier de la cuisine", Categorie.PLOMBERIE, urgence);
    }

    private static Demande demandeQualifiee(Urgence urgence) {
        Demande demande = Demande.saisirEnLigne(NUMERO, fuiteSousEvier(urgence), CALCUL, T0);
        demande.qualifier(Categorie.PLOMBERIE, urgence, CALCUL, T0);
        return demande;
    }

    private static Demande demandeAvecUneIntervention() {
        Demande demande = demandeQualifiee(Urgence.URGENTE);
        demande.ajouterIntervention(CorpsDeMetier.PLOMBIER, T0);
        return demande;
    }

    private static void realiserInterventionCourante(Demande demande) {
        demande.planifier(MARDI_MATIN, PLOMBERIE_DUPONT, T0);
        demande.demarrerIntervention(T0);
        demande.terminerIntervention(T0);
    }

    private static Creneau creneau(String debut) {
        Instant instant = Instant.parse(debut);
        return new Creneau(instant, instant.plus(Duration.ofHours(2)));
    }
}
