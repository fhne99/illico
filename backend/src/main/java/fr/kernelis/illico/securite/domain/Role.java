package fr.kernelis.illico.securite.domain;

/** Rôles d'Illico : chacun n'accède qu'aux fonctions de son métier (US-02). */
public enum Role {
    LOCATAIRE("Locataire"),
    GESTIONNAIRE("Gestionnaire"),
    RESPONSABLE_RESIDENCE("Responsable de résidence"),
    TECHNICIEN("Technicien"),
    ADMINISTRATEUR("Administrateur");

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
