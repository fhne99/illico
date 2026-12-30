package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Canal;
import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.Signalement;
import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import fr.kernelis.illico.patrimoine.application.ConsultationPatrimoine;
import fr.kernelis.illico.securite.application.JournalAudit;
import fr.kernelis.illico.securite.domain.ActionAuditee;
import fr.kernelis.illico.securite.domain.EntreeAudit;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cas d'usage de la saisie d'une demande.
 * C'est ici, et non dans le domaine, que l'on lit l'horloge et attribue le numéro.
 */
@Service
public class SaisieDemandeService {

    /** Le numéro porte l'année de saisie à Paris : une demande du 31 décembre à 23 h 30 reste de l'année en cours. */
    private static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");

    private final DemandeRepository depot;
    private final EnregistrementDemande enregistrement;
    private final CalculEcheance calcul;
    private final Clock horloge;
    private final JournalAudit journal;
    private final ConsultationPatrimoine patrimoine;

    SaisieDemandeService(DemandeRepository depot, EnregistrementDemande enregistrement, CalculEcheance calcul,
                                Clock horloge, JournalAudit journal, ConsultationPatrimoine patrimoine) {
        this.depot = depot;
        this.enregistrement = enregistrement;
        this.calcul = calcul;
        this.horloge = horloge;
        this.journal = journal;
        this.patrimoine = patrimoine;
    }

    /** US-11 : un gestionnaire saisit une demande pour le compte d'un locataire qui a appelé ou s'est déplacé. */
    @Transactional
    public DemandeVue saisirPourLeCompte(Signalement signalement, Canal canal) {
        Instant maintenant = horloge.instant();
        Demande demande = Demande.saisirPourLeCompte(prochainNumero(maintenant), signalement, canal, calcul, maintenant);
        // US-05 : la demande est celle du titulaire du bail en place, s'il y en a un
        if (signalement.localisation().logement() != null) {
            patrimoine.locataireEnPlace(signalement.localisation().logement().valeur())
                .ifPresent(demande::rattacherAuLocataire);
        }
        DemandeVue vue = DemandeVue.de(enregistrement.enregistrer(demande));
        journal.tracer(ActionAuditee.SAISIE_DEMANDE, EntreeAudit.DEMANDE, vue.numero());
        return vue;
    }

    private NumeroDemande prochainNumero(Instant maintenant) {
        int annee = maintenant.atZone(FUSEAU).getYear();
        return new NumeroDemande(annee, Math.toIntExact(depot.prochaineSequence()));
    }
}
