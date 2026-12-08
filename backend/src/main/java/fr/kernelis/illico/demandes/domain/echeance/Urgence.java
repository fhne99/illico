package fr.kernelis.illico.demandes.domain.echeance;

/** Gravité d'une demande : elle détermine le délai d'intervention. */
public enum Urgence {
    /** Danger ou perte d'usage : fuite importante, panne de chauffage en hiver, porte qui ne ferme plus. */
    IMMEDIATE,
    /** Gêne importante sans danger. */
    URGENTE,
    /** Tout le reste. */
    NORMALE
}
