package fr.kernelis.illico.patrimoine.application;

import fr.kernelis.illico.patrimoine.application.ExportGestionLocative.FichierExport;
import fr.kernelis.illico.patrimoine.domain.Locataire;
import fr.kernelis.illico.patrimoine.domain.Logement;
import fr.kernelis.illico.patrimoine.domain.Residence;
import fr.kernelis.illico.patrimoine.domain.StatutLocataire;
import fr.kernelis.illico.patrimoine.domain.importation.DecisionImport;
import fr.kernelis.illico.patrimoine.domain.importation.ExportIllisibleException;
import fr.kernelis.illico.patrimoine.domain.importation.ExportLu;
import fr.kernelis.illico.patrimoine.domain.importation.LignePatrimoine;
import fr.kernelis.illico.patrimoine.domain.importation.RapportImport;
import fr.kernelis.illico.patrimoine.infrastructure.LocataireRepository;
import fr.kernelis.illico.patrimoine.infrastructure.LogementRepository;
import fr.kernelis.illico.patrimoine.infrastructure.RapportImportRepository;
import fr.kernelis.illico.patrimoine.infrastructure.ResidenceRepository;
import fr.kernelis.illico.patrimoine.infrastructure.gestionlocative.TraducteurExportCsv;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-06 : import du patrimoine depuis l'export du logiciel de gestion locative, qui en reste la source.
 * Tout ou rien : l'import a lieu dans une seule transaction, et un export vide, illisible ou dont plus de 5 %
 * des lignes sont en anomalie ne modifie rien. Chaque import laisse un rapport ; un import qui ne modifie
 * rien déclenche une alerte.
 */
@Service
public class ImportPatrimoineService {

    private final ExportGestionLocative source;
    private final TraducteurExportCsv traducteur;
    private final AlerteImport alerte;
    private final ResidenceRepository residences;
    private final LogementRepository logements;
    private final LocataireRepository locataires;
    private final RapportImportRepository rapports;
    private final Clock horloge;

    public ImportPatrimoineService(ExportGestionLocative source, TraducteurExportCsv traducteur, AlerteImport alerte,
                                   ResidenceRepository residences, LogementRepository logements,
                                   LocataireRepository locataires, RapportImportRepository rapports, Clock horloge) {
        this.source = source;
        this.traducteur = traducteur;
        this.alerte = alerte;
        this.residences = residences;
        this.logements = logements;
        this.locataires = locataires;
        this.rapports = rapports;
        this.horloge = horloge;
    }

    @Transactional
    public RapportImport importer() {
        Instant debut = horloge.instant();
        Optional<FichierExport> fichier = source.dernierExport();
        if (fichier.isEmpty()) {
            return conclure(RapportImport.echec(debut, horloge.instant(), null,
                "Aucun export du logiciel de gestion locative n'a été trouvé"));
        }
        String nom = fichier.get().nom();
        ExportLu export;
        try {
            export = traducteur.traduire(fichier.get().contenu());
        } catch (ExportIllisibleException e) {
            return conclure(RapportImport.echec(debut, horloge.instant(), nom, e.getMessage()));
        }
        return switch (DecisionImport.pour(export)) {
            case DecisionImport.Refuse refus ->
                conclure(RapportImport.refuse(debut, horloge.instant(), nom, export, refus.motif()));
            case DecisionImport.Accepte accepte -> appliquer(debut, nom, export);
        };
    }

    private RapportImport appliquer(Instant debut, String nom, ExportLu export) {
        Map<String, Residence> residencesDuFichier = new HashMap<>();
        int creees = 0;
        int misesAJour = 0;
        for (LignePatrimoine ligne : export.lignes()) {
            Residence residence = residencesDuFichier.computeIfAbsent(ligne.codeResidence().valeur(),
                code -> residence(ligne));
            Optional<Logement> existant = logements.findByCode(ligne.codeLogement().valeur());
            Logement logement;
            if (existant.isPresent()) {
                logement = existant.get();
                logement.mettreAJour(residence, ligne.emplacement(), ligne.type());
                misesAJour++;
            } else {
                logement = logements.save(Logement.creer(ligne.codeLogement(), residence, ligne.emplacement(), ligne.type()));
                creees++;
            }
            titulaire(ligne, logement);
        }
        return conclure(RapportImport.reussi(debut, horloge.instant(), nom, export, creees, misesAJour));
    }

    /** Une résidence décrite sur plusieurs lignes n'est créée ou mise à jour qu'une fois, d'après sa première ligne. */
    private Residence residence(LignePatrimoine ligne) {
        return residences.findByCode(ligne.codeResidence().valeur())
            .map(existante -> {
                existante.mettreAJour(ligne.nomResidence(), ligne.adresse());
                return existante;
            })
            .orElseGet(() -> residences.save(Residence.creer(ligne.codeResidence(), ligne.nomResidence(), ligne.adresse())));
    }

    /**
     * Le titulaire du bail : l'ancien part si un autre le remplace ou si le logement est devenu vacant.
     * Le départ est écrit en base avant l'arrivée : un logement n'a jamais deux titulaires en place.
     */
    private void titulaire(LignePatrimoine ligne, Logement logement) {
        String nouveau = ligne.titulaire().map(t -> t.code().valeur()).orElse(null);
        locataires.findByLogementAndStatut(logement, StatutLocataire.EN_PLACE)
            .filter(actuel -> !actuel.getCode().equals(nouveau))
            .ifPresent(ancien -> {
                ancien.partir();
                locataires.saveAndFlush(ancien);
            });
        ligne.titulaire().ifPresent(titulaire -> {
            Optional<Locataire> connu = locataires.findByCode(titulaire.code().valeur());
            if (connu.isPresent()) {
                connu.get().mettreAJour(titulaire.coordonnees());
                connu.get().occuper(logement);
            } else {
                locataires.save(Locataire.titulaire(titulaire.code(), titulaire.coordonnees(), logement));
            }
        });
    }

    private RapportImport conclure(RapportImport rapport) {
        RapportImport enregistre = rapports.save(rapport);
        if (enregistre.demandeUneAlerte()) {
            alerte.signaler(enregistre);
        }
        return enregistre;
    }
}
