package fr.kernelis.illico.demandes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.securite.domain.Perimetre;
import fr.kernelis.illico.demandes.domain.Canal;
import fr.kernelis.illico.demandes.domain.Categorie;
import fr.kernelis.illico.demandes.domain.CorpsDeMetier;
import fr.kernelis.illico.demandes.domain.Creneau;
import fr.kernelis.illico.demandes.domain.IntervenantId;
import fr.kernelis.illico.demandes.domain.Localisation;
import fr.kernelis.illico.demandes.domain.LogementId;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.Signalement;
import fr.kernelis.illico.demandes.domain.StatutDemandeChange;
import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import fr.kernelis.illico.demandes.domain.statut.TransitionInterditeException;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/**
 * Le suivi d'une demande à travers les cas d'usage, avec une vraie base : chaque appel est une transaction,
 * comme pour une requête de l'application. Les événements publiés sont enregistrés pour être vérifiés.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@RecordApplicationEvents
class SuiviDemandeServiceIntegrationTest {

    @Autowired
    private SaisieDemandeService saisie;

    @Autowired
    private SuiviDemandeService suivi;

    @Autowired
    private ConsultationDemandesService consultation;

    @Autowired
    private DemandeRepository depot;

    @Autowired
    private ApplicationEvents evenements;

    @AfterEach
    void nettoyer() {
        depot.deleteAll();
    }

    /** Le plafond : la fuite est réparée, la demande redevient à planifier pour le plaquiste. */
    @Test
    void chaque_changement_de_statut_est_enregistre_et_publie() {
        NumeroDemande numero = saisirUneDemande();

        suivi.qualifier(Perimetre.TOUT, numero, Categorie.PLOMBERIE, Urgence.URGENTE);
        suivi.ajouterIntervention(Perimetre.TOUT, numero, CorpsDeMetier.PLOMBIER);
        suivi.ajouterIntervention(Perimetre.TOUT, numero, CorpsDeMetier.PLAQUISTE);
        suivi.planifier(Perimetre.TOUT, numero, demain(), new IntervenantId(UUID.randomUUID()));
        suivi.demarrerIntervention(Perimetre.TOUT, numero);
        DemandeVue apresLePlombier = suivi.terminerIntervention(Perimetre.TOUT, numero);

        assertThat(apresLePlombier.statut()).isEqualTo("QUALIFIEE");
        assertThat(apresLePlombier.interventions()).extracting(DemandeVue.InterventionVue::statut)
            .containsExactly("TERMINEE", "A_PLANIFIER");
        assertThat(evenements.stream(StatutDemandeChange.class).map(StatutDemandeChange::nouveau))
            .containsExactly(StatutDemande.QUALIFIEE, StatutDemande.PLANIFIEE, StatutDemande.EN_COURS,
                StatutDemande.QUALIFIEE);
    }

    /** Une action refusée par le domaine annule la transaction : rien n'est enregistré, rien n'est publié. */
    @Test
    void une_action_interdite_ne_modifie_rien() {
        NumeroDemande numero = saisirUneDemande();
        suivi.qualifier(Perimetre.TOUT, numero, Categorie.PLOMBERIE, Urgence.URGENTE);
        long publiesAvant = evenements.stream(StatutDemandeChange.class).count();

        assertThatThrownBy(() -> suivi.cloturer(Perimetre.TOUT, numero)).isInstanceOf(TransitionInterditeException.class);

        assertThat(consultation.consulter(Perimetre.TOUT, numero).statut()).isEqualTo("QUALIFIEE");
        assertThat(evenements.stream(StatutDemandeChange.class).count()).isEqualTo(publiesAvant);
    }

    private NumeroDemande saisirUneDemande() {
        Signalement signalement = new Signalement(Localisation.logement(new LogementId(UUID.randomUUID())),
            "Tache au plafond de la salle de bain", Categorie.PLOMBERIE, Urgence.NORMALE);
        return NumeroDemande.depuisLibelle(saisie.saisirPourLeCompte(signalement, Canal.TELEPHONE).numero());
    }

    private static Creneau demain() {
        Instant debut = Instant.now().plus(Duration.ofDays(1));
        return new Creneau(debut, debut.plus(Duration.ofHours(2)));
    }
}
