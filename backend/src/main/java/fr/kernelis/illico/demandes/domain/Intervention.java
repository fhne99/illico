package fr.kernelis.illico.demandes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Étape de travaux confiée à un corps de métier, au sein d'une demande.
 * Entité interne à l'agrégat : ses méthodes de modification ne sont accessibles qu'à la demande
 * (portée package), seule garante de l'ordre des interventions. Elle n'a pas de dépôt propre :
 * elle est enregistrée et chargée avec sa demande.
 */
@Entity
@Table(name = "intervention")
public class Intervention {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private int ordre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CorpsDeMetier corpsDeMetier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutIntervention statut = StatutIntervention.A_PLANIFIER;

    // Le créneau et l'intervenant sont des value objects : leurs valeurs sont rangées dans des colonnes simples
    private Instant creneauDebut;
    private Instant creneauFin;
    private UUID intervenantId;

    /** Exigé par JPA, inaccessible au reste du code. */
    protected Intervention() {
    }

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
        return creneauDebut == null ? Optional.empty() : Optional.of(new Creneau(creneauDebut, creneauFin));
    }

    public Optional<IntervenantId> intervenant() {
        return Optional.ofNullable(intervenantId).map(IntervenantId::new);
    }

    public boolean estTerminee() {
        return statut == StatutIntervention.TERMINEE;
    }

    /** Fixe ou reprogramme le rendez-vous. */
    void planifier(Creneau creneau, IntervenantId intervenant) {
        exiger(statut == StatutIntervention.A_PLANIFIER || statut == StatutIntervention.PLANIFIEE, "planifiée");
        Objects.requireNonNull(creneau, "Le créneau est obligatoire");
        Objects.requireNonNull(intervenant, "L'intervenant est obligatoire");
        this.creneauDebut = creneau.debut();
        this.creneauFin = creneau.fin();
        this.intervenantId = intervenant.valeur();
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
        this.creneauDebut = null;
        this.creneauFin = null;
        this.statut = StatutIntervention.A_PLANIFIER;
    }

    private void exiger(boolean condition, String action) {
        if (!condition) {
            throw new IllegalStateException(
                "L'intervention " + ordre + " (" + statut + ") ne peut pas être " + action);
        }
    }
}
