package fr.kernelis.illico.demandes.domain.echeance;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Demande normale : résolution sous 15 jours ouvrés, comptés en heure de Paris.
 * Les jours fériés ne sont pas encore retirés : simplification à lever avec le bailleur.
 */
public final class RegleNormale implements RegleEcheance {

    static final int JOURS_OUVRES = 15;
    private static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");

    @Override
    public Urgence urgence() {
        return Urgence.NORMALE;
    }

    @Override
    public Echeance echeance(Instant depuis) {
        ZonedDateTime date = depuis.atZone(FUSEAU);
        int joursAjoutes = 0;
        while (joursAjoutes < JOURS_OUVRES) {
            date = date.plusDays(1);
            if (estOuvre(date.getDayOfWeek())) {
                joursAjoutes++;
            }
        }
        return new Echeance(date.toInstant());
    }

    private static boolean estOuvre(DayOfWeek jour) {
        return jour != DayOfWeek.SATURDAY && jour != DayOfWeek.SUNDAY;
    }
}
