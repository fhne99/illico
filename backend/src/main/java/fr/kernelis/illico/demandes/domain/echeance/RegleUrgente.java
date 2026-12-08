package fr.kernelis.illico.demandes.domain.echeance;

import java.time.Duration;
import java.time.Instant;

/** Urgence : résolution sous 72 heures, week-ends compris. */
public final class RegleUrgente implements RegleEcheance {

    private static final Duration DELAI = Duration.ofHours(72);

    @Override
    public Urgence urgence() {
        return Urgence.URGENTE;
    }

    @Override
    public Echeance echeance(Instant depuis) {
        return new Echeance(depuis.plus(DELAI));
    }
}
