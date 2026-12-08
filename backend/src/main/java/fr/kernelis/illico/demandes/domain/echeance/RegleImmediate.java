package fr.kernelis.illico.demandes.domain.echeance;

import java.time.Duration;
import java.time.Instant;

/** Urgence immédiate : résolution sous 24 heures, week-ends compris. */
public final class RegleImmediate implements RegleEcheance {

    private static final Duration DELAI = Duration.ofHours(24);

    @Override
    public Urgence urgence() {
        return Urgence.IMMEDIATE;
    }

    @Override
    public Echeance echeance(Instant depuis) {
        return new Echeance(depuis.plus(DELAI));
    }
}
