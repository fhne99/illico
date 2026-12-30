package fr.kernelis.illico.rgpd.application;

import fr.kernelis.illico.demandes.application.DemandesDuLocataire;
import fr.kernelis.illico.patrimoine.application.FicheLocataire;
import fr.kernelis.illico.patrimoine.application.RegistreLocataires;
import fr.kernelis.illico.securite.application.ComptesDesLocataires;
import fr.kernelis.illico.securite.application.JournalAudit;
import fr.kernelis.illico.securite.domain.ActionAuditee;
import fr.kernelis.illico.securite.domain.EntreeAudit;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-05 : l'administrateur répond aux demandes d'exercice de droits d'un locataire.
 * Chaque consultation, export et effacement est inscrit au journal d'audit (US-04).
 */
@Service
public class DroitsDesLocataires {

    private final RegistreLocataires registre;
    private final DemandesDuLocataire demandes;
    private final ComptesDesLocataires comptes;
    private final JournalAudit journal;
    private final Clock horloge;

    public DroitsDesLocataires(RegistreLocataires registre, DemandesDuLocataire demandes,
                               ComptesDesLocataires comptes, JournalAudit journal, Clock horloge) {
        this.registre = registre;
        this.demandes = demandes;
        this.comptes = comptes;
        this.journal = journal;
        this.horloge = horloge;
    }

    /** Une fiche, et ce qui serait touché par un effacement. */
    public record Situation(FicheLocataire locataire, int nombreDeDemandes, boolean aUnCompte) {
    }

    /** Ce qu'un effacement a fait, pour le confirmer à l'administrateur. */
    public record Effacement(String code, int demandesAnonymisees, boolean compteSupprime) {
    }

    public List<FicheLocataire> rechercher(String texte) {
        return registre.rechercher(texte);
    }

    @Transactional
    public Situation consulter(UUID id) {
        FicheLocataire fiche = registre.fiche(id);
        journal.tracer(ActionAuditee.CONSULTATION_LOCATAIRE, EntreeAudit.LOCATAIRE, fiche.code());
        return new Situation(fiche, demandes.historique(id).size(), comptes.compte(fiche.email()).isPresent());
    }

    /** Critère 1 : ses données et l'historique de ses demandes, dans un fichier lisible. */
    @Transactional
    public ExportDonneesLocataire exporter(UUID id) {
        FicheLocataire fiche = registre.fiche(id);
        journal.tracer(ActionAuditee.EXPORT_DONNEES_LOCATAIRE, EntreeAudit.LOCATAIRE, fiche.code());
        return ExportDonneesLocataire.de(fiche, comptes.compte(fiche.email()).orElse(null),
            demandes.historique(id), horloge.instant());
    }

    /**
     * Critère 2 : ses données personnelles sont effacées, ses demandes anonymisées ; l'historique technique
     * des interventions reste. Tout ou rien, dans une seule transaction. Le code du locataire est ressaisi
     * par l'administrateur : l'effacement est définitif.
     */
    @Transactional
    public Effacement effacer(UUID id, String confirmation) {
        FicheLocataire fiche = registre.verifierEffacement(id);
        if (confirmation == null || !confirmation.strip().equalsIgnoreCase(fiche.code())) {
            throw new IllegalArgumentException("Pour confirmer, saisissez le code du locataire : " + fiche.code());
        }
        int anonymisees = demandes.anonymiser(id);
        boolean compteSupprime = comptes.supprimer(fiche.email());
        registre.effacer(id);
        journal.tracer(ActionAuditee.EFFACEMENT_DONNEES_LOCATAIRE, EntreeAudit.LOCATAIRE, fiche.code());
        return new Effacement(fiche.code(), anonymisees, compteSupprime);
    }
}
