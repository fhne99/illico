package fr.kernelis.illico.demandes.domain;

/** Moyen par lequel la demande est arrivée. */
public enum Canal {
    /** Saisie par le locataire lui-même, dans l'application. */
    APPLICATION,
    /** Appel au service, saisi par un gestionnaire. */
    TELEPHONE,
    /** Passage en agence, saisi par un gestionnaire. */
    AGENCE,
    /** Signalement du responsable de résidence, pour lui ou pour un locataire. */
    RESPONSABLE_RESIDENCE
}
