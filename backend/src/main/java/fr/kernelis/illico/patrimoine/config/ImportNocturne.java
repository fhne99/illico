package fr.kernelis.illico.patrimoine.config;

import fr.kernelis.illico.patrimoine.application.LancementImport;
import fr.kernelis.illico.patrimoine.application.RapportImportVue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** US-06 : l'import tourne chaque nuit, à l'heure réglée par illico.import.horaire (2 h par défaut, heure de Paris). */
@Component
class ImportNocturne {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ImportNocturne.class);

    private final LancementImport lancement;

    ImportNocturne(LancementImport lancement) {
        this.lancement = lancement;
    }

    @Scheduled(cron = "${illico.import.horaire}", zone = "Europe/Paris")
    void importer() {
        RapportImportVue rapport = lancement.lancer();
        JOURNAL.info("Import nocturne du patrimoine : {} ({} lignes lues, {} créées, {} mises à jour, {} rejetées)",
            rapport.statutLibelle(), rapport.lignesLues(), rapport.lignesCreees(), rapport.lignesMisesAJour(),
            rapport.lignesRejetees());
    }
}
