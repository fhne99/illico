package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Categorie;
import fr.kernelis.illico.demandes.domain.CorpsDeMetier;
import fr.kernelis.illico.demandes.domain.Creneau;
import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.IntervenantId;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import fr.kernelis.illico.securite.application.JournalAudit;
import fr.kernelis.illico.securite.domain.ActionAuditee;
import fr.kernelis.illico.securite.domain.EntreeAudit;
import fr.kernelis.illico.securite.domain.Perimetre;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cas d'usage du suivi d'une demande, de la qualification à la clôture (US-20, 22, 23, 27, 30).
 * <p>
 * Pattern Command : chaque cas d'usage décrit son action comme un objet ({@link ActionSurDemande}),
 * exécuté toujours de la même façon : charger la demande, lire l'horloge, appliquer l'action,
 * enregistrer, publier les événements et tracer l'action dans le journal d'audit (US-04).
 * Les règles restent dans le domaine ; ce service ne décide de rien.
 */
@Service
public class SuiviDemandeService {

    /** Une action sur une demande, à un instant donné. */
    @FunctionalInterface
    interface ActionSurDemande {
        void appliquer(Demande demande, Instant maintenant);
    }

    private final DemandeRepository depot;
    private final EnregistrementDemande enregistrement;
    private final CalculEcheance calcul;
    private final Clock horloge;
    private final JournalAudit journal;

    SuiviDemandeService(DemandeRepository depot, EnregistrementDemande enregistrement, CalculEcheance calcul,
                               Clock horloge, JournalAudit journal) {
        this.depot = depot;
        this.enregistrement = enregistrement;
        this.calcul = calcul;
        this.horloge = horloge;
        this.journal = journal;
    }

    @Transactional
    public DemandeVue qualifier(Perimetre perimetre, NumeroDemande numero, Categorie categorie, Urgence urgence) {
        return executer(perimetre, numero, ActionAuditee.QUALIFICATION_DEMANDE,
            (demande, maintenant) -> demande.qualifier(categorie, urgence, calcul, maintenant));
    }

    @Transactional
    public DemandeVue ajouterIntervention(Perimetre perimetre, NumeroDemande numero, CorpsDeMetier corpsDeMetier) {
        return executer(perimetre, numero, ActionAuditee.AJOUT_INTERVENTION,
            (demande, maintenant) -> demande.ajouterIntervention(corpsDeMetier, maintenant));
    }

    /** L'existence de l'intervenant et son corps de métier seront vérifiés avec le référentiel des intervenants. */
    @Transactional
    public DemandeVue planifier(Perimetre perimetre, NumeroDemande numero, Creneau creneau, IntervenantId intervenant) {
        return executer(perimetre, numero, ActionAuditee.PLANIFICATION_INTERVENTION,
            (demande, maintenant) -> demande.planifier(creneau, intervenant, maintenant));
    }

    @Transactional
    public DemandeVue demarrerIntervention(Perimetre perimetre, NumeroDemande numero) {
        return executer(perimetre, numero, ActionAuditee.DEMARRAGE_INTERVENTION, Demande::demarrerIntervention);
    }

    @Transactional
    public DemandeVue terminerIntervention(Perimetre perimetre, NumeroDemande numero) {
        return executer(perimetre, numero, ActionAuditee.FIN_INTERVENTION, Demande::terminerIntervention);
    }

    @Transactional
    public DemandeVue signalerAbsence(Perimetre perimetre, NumeroDemande numero) {
        return executer(perimetre, numero, ActionAuditee.ABSENCE_LOCATAIRE, Demande::signalerAbsence);
    }

    @Transactional
    public DemandeVue cloturer(Perimetre perimetre, NumeroDemande numero) {
        return executer(perimetre, numero, ActionAuditee.CLOTURE_DEMANDE, Demande::cloturer);
    }

    /**
     * US-03 : hors du périmètre du compte, la demande n'existe pas pour lui (404).
     * US-04 : l'action n'est tracée qu'une fois appliquée ; une action refusée par le domaine ne laisse pas de trace.
     */
    private DemandeVue executer(Perimetre perimetre, NumeroDemande numero, ActionAuditee tracee,
                                ActionSurDemande action) {
        Demande demande = depot.findByNumero(numero)
            .filter(trouvee -> ControlePerimetre.couvre(perimetre, trouvee))
            .orElseThrow(() -> new DemandeIntrouvableException(numero));
        action.appliquer(demande, horloge.instant());
        DemandeVue vue = DemandeVue.de(enregistrement.enregistrer(demande));
        journal.tracer(tracee, EntreeAudit.DEMANDE, numero.libelle());
        return vue;
    }
}
