package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.infrastructure.EntreeAuditRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-04 : le journal d'audit n'est conservé que le temps défini avec le DPO (ADR-0008).
 * La durée se règle par illico.audit.conservation (un an par défaut). Elle ne peut pas descendre
 * sous six mois, le minimum recommandé par la CNIL, que la base impose aussi (migration V8).
 */
@Service
public class PurgeJournalAudit {

    static final Period MINIMUM = Period.ofMonths(6);
    private static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");

    private final EntreeAuditRepository depot;
    private final Clock horloge;
    private final Period conservation;

    public PurgeJournalAudit(EntreeAuditRepository depot, Clock horloge,
                             @Value("${illico.audit.conservation}") Period conservation) {
        LocalDate reference = LocalDate.of(2000, 1, 1);
        if (reference.plus(conservation).isBefore(reference.plus(MINIMUM))) {
            throw new IllegalStateException(
                "illico.audit.conservation doit être d'au moins six mois (recommandation CNIL), et non " + conservation);
        }
        this.depot = depot;
        this.horloge = horloge;
        this.conservation = conservation;
    }

    /** Supprime les entrées plus anciennes que la durée de conservation ; renvoie leur nombre. */
    @Transactional
    public int purger() {
        Instant limite = horloge.instant().atZone(FUSEAU).minus(conservation).toInstant();
        return depot.supprimerAnterieuresA(limite);
    }
}
