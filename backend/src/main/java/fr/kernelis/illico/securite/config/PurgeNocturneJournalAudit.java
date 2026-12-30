package fr.kernelis.illico.securite.config;

import fr.kernelis.illico.securite.application.PurgeJournalAudit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** US-04 : chaque nuit (3 h par défaut, heure de Paris), les entrées expirées du journal d'audit sont purgées. */
@Component
class PurgeNocturneJournalAudit {

    private static final Logger JOURNAL = LoggerFactory.getLogger("illico.securite");

    private final PurgeJournalAudit purge;

    PurgeNocturneJournalAudit(PurgeJournalAudit purge) {
        this.purge = purge;
    }

    @Scheduled(cron = "${illico.audit.horaire-purge}", zone = "Europe/Paris")
    void purger() {
        JOURNAL.info("Purge du journal d'audit : {} entrées expirées supprimées", purge.purger());
    }
}
