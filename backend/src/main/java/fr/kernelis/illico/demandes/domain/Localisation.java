package fr.kernelis.illico.demandes.domain;

/**
 * Lieu du problème : un logement, ou une partie commune d'une résidence (hall, ascenseur, parking…).
 * Exactement l'un des deux. Les fabriques {@link #logement} et {@link #partieCommune} sont la façon normale
 * de créer une localisation ; le constructeur vérifie la règle quelle que soit la façon de l'appeler.
 */
public record Localisation(LogementId logement, ResidenceId residence, String partieCommune) {

    public Localisation {
        boolean dansUnLogement = logement != null;
        boolean dansUnePartieCommune = residence != null || partieCommune != null;
        if (dansUnLogement == dansUnePartieCommune) {
            throw new IllegalArgumentException("Une demande concerne soit un logement, soit une partie commune");
        }
        if (dansUnePartieCommune && (residence == null || partieCommune == null || partieCommune.isBlank())) {
            throw new IllegalArgumentException("Une partie commune est désignée par sa résidence et son nom");
        }
        partieCommune = partieCommune == null ? null : partieCommune.strip();
    }

    public static Localisation logement(LogementId logement) {
        return new Localisation(logement, null, null);
    }

    public static Localisation partieCommune(ResidenceId residence, String designation) {
        return new Localisation(null, residence, designation);
    }

    public boolean estUnePartieCommune() {
        return logement == null;
    }
}
