package fr.kernelis.illico.demandes.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * Étape de travaux confiée à un corps de métier, au sein d'une demande.
 * Entité interne à l'agrégat : ses méthodes de modification ne sont accessibles qu'à la demande
 * (portée package), seule garante de l'ordre des interventions.
 */
public final class Intervention {

    private final int ordre;
    private final CorpsDeMetier corpsDeMetier;
    private StatutIntervention statut = StatutIntervention.A_PLANIFIER;
    private Creneau creneau;
    private IntervenantId intervenant;

    Intervention(int ordre, CorpsDeMetier corpsDeMetier) {
        this.ordre = ordre;
        this.corpsDeMetier = Objects.requireNonNull(corpsDeMetier, "Le corps de métier est obligatoire");
    }

    /** Position dans la chaîne : 1 pour la première intervention. */
    public int ordre() {
        return ordre;
    }

    public CorpsDeMetier corpsDeMetier() {
        return corpsDeMetier;
    }

    public StatutIntervention statut() {
        return statut;
    }

    public Optional<Creneau> creneau() {
        return Optional.ofNullable(creneau);
    }

    public Optional<IntervenantId> intervenant() {
        return Optional.ofNullable(intervenant);
    }

    public boolean estTerminee() {
        return statut == StatutIntervention.TERMINEE;
    }

    /** Fixe ou reprogramme le rendez-vous. */
    void planifier(Creneau creneau, IntervenantId intervenant) {
        exiger(statut == StatutIntervention.A_PLANIFIER || statut == StatutIntervention.PLANIFIEE, "planifiée");
        this.creneau = Objects.requireNonNull(creneau, "Le créneau est obligatoire");
        this.intervenant = Objects.requireNonNull(intervenant, "L'intervenant est obligatoire");
        this.statut = StatutIntervention.PLANIFIEE;
    }

    void demarrer() {
        exiger(statut == StatutIntervention.PLANIFIEE, "démarrée");
        this.statut = StatutIntervention.EN_COURS;
    }

    void terminer() {
        exiger(statut == StatutIntervention.EN_COURS, "terminée");
        this.statut = StatutIntervention.TERMINEE;
    }

    /** Locataire absent : le rendez-vous est perdu, l'intervention est à replanifier. */
    void signalerAbsence() {
        exiger(statut == StatutIntervention.PLANIFIEE, "marquée en absence");
        this.creneau = null;
        this.statut = StatutIntervention.A_PLANIFIER;
    }

    private void exiger(boolean condition, String action) {
        if (!condition) {
            throw new IllegalStateException(
                "L'intervention " + ordre + " (" + statut + ") ne peut pas être " + action);
        }
    }
}
