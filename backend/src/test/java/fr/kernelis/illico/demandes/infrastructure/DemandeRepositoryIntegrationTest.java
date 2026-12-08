package fr.kernelis.illico.demandes.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import fr.kernelis.illico.TestcontainersConfiguration;
import fr.kernelis.illico.demandes.domain.Canal;
import fr.kernelis.illico.demandes.domain.Categorie;
import fr.kernelis.illico.demandes.domain.CorpsDeMetier;
import fr.kernelis.illico.demandes.domain.Creneau;
import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.IntervenantId;
import fr.kernelis.illico.demandes.domain.Intervention;
import fr.kernelis.illico.demandes.domain.Localisation;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.ResidenceId;
import fr.kernelis.illico.demandes.domain.Signalement;
import fr.kernelis.illico.demandes.domain.StatutIntervention;
import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/**
 * Vérifie la migration V3 et le mapping de l'agrégat sur une vraie base PostgreSQL.
 * Le contexte de persistance est vidé avant chaque relecture : on lit bien ce qui est en base.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class DemandeRepositoryIntegrationTest {

    private static final Instant T0 = Instant.parse("2027-02-01T08:00:00Z");
    private static final CalculEcheance CALCUL = CalculEcheance.parDefaut();

    @Autowired
    private DemandeRepository depot;

    @Autowired
    private EntityManager entityManager;

    /** L'agrégat complet (statut, échéance, interventions ordonnées, créneau) survit à l'aller-retour en base. */
    @Test
    void une_demande_et_ses_interventions_sont_relues_a_l_identique() {
        ResidenceId residence = new ResidenceId(UUID.randomUUID());
        IntervenantId intervenant = new IntervenantId(UUID.randomUUID());
        Creneau creneau = new Creneau(T0.plus(Duration.ofDays(1)), T0.plus(Duration.ofDays(1)).plus(Duration.ofHours(2)));
        Signalement signalement = new Signalement(Localisation.partieCommune(residence, "Hall du bâtiment B"),
            "Plafond du hall qui fuit", Categorie.PLOMBERIE, Urgence.URGENTE);
        Demande demande = Demande.saisirPourLeCompte(nouveauNumero(), signalement, Canal.TELEPHONE, CALCUL, T0);
        demande.qualifier(Categorie.PLOMBERIE, Urgence.URGENTE, CALCUL, T0);
        demande.ajouterIntervention(CorpsDeMetier.PLOMBIER, T0);
        demande.ajouterIntervention(CorpsDeMetier.PLAQUISTE, T0);
        demande.planifier(creneau, intervenant, T0);

        depot.saveAndFlush(demande);
        entityManager.clear();
        Demande relue = depot.findByNumero(demande.numero()).orElseThrow();

        assertThat(relue.statut()).isEqualTo(StatutDemande.PLANIFIEE);
        assertThat(relue.canal()).isEqualTo(Canal.TELEPHONE);
        assertThat(relue.localisation()).isEqualTo(Localisation.partieCommune(residence, "Hall du bâtiment B"));
        assertThat(relue.echeance()).isEqualTo(CALCUL.calculer(Urgence.URGENTE, T0));
        assertThat(relue.interventions()).extracting(Intervention::corpsDeMetier)
            .containsExactly(CorpsDeMetier.PLOMBIER, CorpsDeMetier.PLAQUISTE);
        assertThat(relue.interventions().get(0).statut()).isEqualTo(StatutIntervention.PLANIFIEE);
        assertThat(relue.interventions().get(0).creneau()).contains(creneau);
        assertThat(relue.interventions().get(0).intervenant()).contains(intervenant);
    }

    @Test
    void la_sequence_fournit_des_numeros_toujours_differents() {
        long premier = depot.prochaineSequence();
        long second = depot.prochaineSequence();

        assertThat(second).isGreaterThan(premier);
    }

    private NumeroDemande nouveauNumero() {
        return new NumeroDemande(2027, Math.toIntExact(depot.prochaineSequence()));
    }
}
