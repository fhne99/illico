package fr.kernelis.illico.demandes.domain;

/** Avancement d'une intervention. Ses transitions sont contrôlées par l'intervention elle-même. */
public enum StatutIntervention {
    A_PLANIFIER,
    PLANIFIEE,
    EN_COURS,
    TERMINEE
}
