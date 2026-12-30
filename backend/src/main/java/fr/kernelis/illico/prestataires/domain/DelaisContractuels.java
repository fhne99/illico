package fr.kernelis.illico.prestataires.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Délais d'intervention auxquels un prestataire s'engage par contrat, un par niveau d'urgence (US-08) :
 * en heures pour l'urgence immédiate et l'urgence urgente, en jours pour une demande normale.
 * Une urgence plus grave ne peut pas avoir un délai plus long qu'une urgence moins grave.
 */
@Embeddable
public record DelaisContractuels(
    @Column(name = "delai_immediate_heures") Integer heuresImmediate,
    @Column(name = "delai_urgente_heures") Integer heuresUrgente,
    @Column(name = "delai_normale_jours") Integer joursNormale) {

    public DelaisContractuels {
        if (heuresImmediate == null || heuresUrgente == null || joursNormale == null) {
            throw new IllegalArgumentException("Les trois délais contractuels sont obligatoires");
        }
        if (heuresImmediate < 1 || heuresUrgente < 1 || joursNormale < 1) {
            throw new IllegalArgumentException("Un délai contractuel est d'au moins une heure, ou d'un jour");
        }
        if (heuresImmediate > heuresUrgente || heuresUrgente > joursNormale * 24) {
            throw new IllegalArgumentException(
                "Une urgence plus grave ne peut pas avoir un délai plus long qu'une urgence moins grave");
        }
    }
}
