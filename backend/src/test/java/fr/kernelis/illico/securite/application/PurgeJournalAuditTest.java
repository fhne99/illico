package fr.kernelis.illico.securite.application;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import fr.kernelis.illico.securite.infrastructure.EntreeAuditRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class PurgeJournalAuditTest {

    private final EntreeAuditRepository depot = mock(EntreeAuditRepository.class);
    private final Clock horloge = Clock.fixed(Instant.parse("2027-03-15T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void une_conservation_de_moins_de_six_mois_est_refusee_au_demarrage() {
        assertThatThrownBy(() -> new PurgeJournalAudit(depot, horloge, Period.ofMonths(3)))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("au moins six mois");
        assertThatCode(() -> new PurgeJournalAudit(depot, horloge, Period.ofMonths(6))).doesNotThrowAnyException();
    }

    @Test
    void la_purge_supprime_ce_qui_precede_la_duree_de_conservation() {
        new PurgeJournalAudit(depot, horloge, Period.ofYears(1)).purger();

        // Un an avant le 15 mars 2027 à 11 h, heure de Paris
        verify(depot).supprimerAnterieuresA(Instant.parse("2026-03-15T10:00:00Z"));
    }

    @Test
    void la_limite_suit_le_calendrier_de_paris() {
        new PurgeJournalAudit(depot, horloge, Period.ofMonths(6)).purger();

        // Six mois avant le 15 mars à 11 h (heure d'hiver) : le 15 septembre à 11 h, heure d'été
        verify(depot).supprimerAnterieuresA(Instant.parse("2026-09-15T09:00:00Z"));
        verify(depot, org.mockito.Mockito.never()).save(any());
    }
}
