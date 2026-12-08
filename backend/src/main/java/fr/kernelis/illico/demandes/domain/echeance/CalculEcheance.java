package fr.kernelis.illico.demandes.domain.echeance;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Service du domaine : choisit la règle qui correspond à l'urgence (pattern Strategy) et calcule l'échéance.
 * L'instant de départ est fourni par l'appelant : le calcul reste déterministe et facile à tester.
 */
public final class CalculEcheance {

    private final Map<Urgence, RegleEcheance> regles = new EnumMap<>(Urgence.class);

    public CalculEcheance(List<RegleEcheance> regles) {
        for (RegleEcheance regle : regles) {
            if (this.regles.put(regle.urgence(), regle) != null) {
                throw new IllegalArgumentException("Deux règles pour l'urgence " + regle.urgence());
            }
        }
        for (Urgence urgence : Urgence.values()) {
            if (!this.regles.containsKey(urgence)) {
                throw new IllegalArgumentException("Aucune règle pour l'urgence " + urgence);
            }
        }
    }

    /** Les règles du contrat d'entretien actuel du bailleur. */
    public static CalculEcheance parDefaut() {
        return new CalculEcheance(List.of(new RegleImmediate(), new RegleUrgente(), new RegleNormale()));
    }

    public Echeance calculer(Urgence urgence, Instant depuis) {
        return regles.get(urgence).echeance(depuis);
    }
}
