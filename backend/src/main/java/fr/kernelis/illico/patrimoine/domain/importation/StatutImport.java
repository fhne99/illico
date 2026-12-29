package fr.kernelis.illico.patrimoine.domain.importation;

/** Issue d'un import. */
public enum StatutImport {
    /** Le patrimoine a été mis à jour ; quelques lignes ont pu être écartées, sous le seuil de 5 %. */
    REUSSI("Réussi"),
    /** L'export a été lu mais refusé (vide ou trop d'anomalies) : rien n'a changé. */
    REFUSE("Refusé"),
    /** Aucun export exploitable : fichier absent ou illisible. Rien n'a changé. */
    ECHEC("Échec");

    private final String libelle;

    StatutImport(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
