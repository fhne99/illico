package fr.kernelis.illico.demandes.domain;

/** Moyen par lequel la demande est arrivée. */
public enum Canal {
    /** Saisie par le locataire lui-même, dans l'application. */
    APPLICATION,
    /** Appel au service, saisi par un agent. */
    TELEPHONE,
    /** Passage à l'accueil, saisi par un agent. */
    ACCUEIL,
    /** Signalement du responsable de résidence, pour lui ou pour un locataire. */
    RESPONSABLE_RESIDENCE
}
