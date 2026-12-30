package fr.kernelis.illico.securite.domain;

/**
 * US-04 : les actions tracées dans le journal d'audit. Chaque consultation de données personnelles
 * et chaque modification d'une demande y figure ; la liste s'allonge avec les écrans qui en affichent.
 */
public enum ActionAuditee {

    CONSULTATION_DEMANDE("Consultation de la demande"),
    SAISIE_DEMANDE("Saisie de la demande"),
    QUALIFICATION_DEMANDE("Qualification"),
    AJOUT_INTERVENTION("Ajout d'une intervention"),
    PLANIFICATION_INTERVENTION("Planification"),
    DEMARRAGE_INTERVENTION("Démarrage de l'intervention"),
    FIN_INTERVENTION("Fin de l'intervention"),
    ABSENCE_LOCATAIRE("Absence du locataire signalée"),
    CLOTURE_DEMANDE("Clôture");

    private final String libelle;

    ActionAuditee(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
