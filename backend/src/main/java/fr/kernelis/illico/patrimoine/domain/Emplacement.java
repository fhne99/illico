package fr.kernelis.illico.patrimoine.domain;

/** Où se trouve un logement dans sa résidence : bâtiment, étage, porte. Chaque partie peut manquer. */
public record Emplacement(String batiment, String etage, String porte) {

    public Emplacement {
        batiment = videEnNull(batiment);
        etage = videEnNull(etage);
        porte = videEnNull(porte);
    }

    private static String videEnNull(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.strip();
    }
}
