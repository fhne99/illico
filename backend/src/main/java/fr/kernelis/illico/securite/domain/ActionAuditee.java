package fr.kernelis.illico.securite.domain;

/**
 * US-04 : les actions tracées dans le journal d'audit. Chaque consultation de données personnelles,
 * chaque modification d'une demande et chaque opération sur un compte (US-07) y figure ; la liste s'allonge avec les écrans qui en affichent.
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
    CLOTURE_DEMANDE("Clôture"),
    // US-07 : les comptes des agents et des techniciens, gérés par l'administrateur
    CREATION_COMPTE("Création du compte"),
    MODIFICATION_COMPTE("Modification du compte"),
    DESACTIVATION_COMPTE("Désactivation du compte"),
    ENVOI_LIEN_ACTIVATION("Envoi d'un lien d'activation"),
    // US-05 : droits des locataires sur leurs données (RGPD)
    CONSULTATION_LOCATAIRE("Consultation de la fiche du locataire"),
    EXPORT_DONNEES_LOCATAIRE("Export des données du locataire"),
    EFFACEMENT_DONNEES_LOCATAIRE("Effacement des données du locataire");

    private final String libelle;

    ActionAuditee(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
