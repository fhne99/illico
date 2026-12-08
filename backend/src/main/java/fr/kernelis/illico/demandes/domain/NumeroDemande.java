package fr.kernelis.illico.demandes.domain;

import java.util.regex.Pattern;

/**
 * Numéro d'une demande, donné au locataire et lu au téléphone : « 2027-000142 ».
 * Value object : immuable, et égal à tout numéro de même année et même séquence.
 */
public record NumeroDemande(int annee, int sequence) {

    private static final int SEQUENCE_MAX = 999_999;
    private static final Pattern FORMAT = Pattern.compile("\\d{4}-\\d{6}");

    public NumeroDemande {
        if (annee < 1000 || annee > 9999) {
            throw new IllegalArgumentException("L'année doit avoir quatre chiffres : " + annee);
        }
        if (sequence < 1 || sequence > SEQUENCE_MAX) {
            throw new IllegalArgumentException("La séquence doit être comprise entre 1 et " + SEQUENCE_MAX);
        }
    }

    /** Relit un numéro saisi ou reçu sous sa forme lisible, par exemple « 2027-000142 ». */
    public static NumeroDemande depuisLibelle(String libelle) {
        if (libelle == null || !FORMAT.matcher(libelle).matches()) {
            throw new IllegalArgumentException("Numéro de demande attendu au format AAAA-NNNNNN");
        }
        return new NumeroDemande(Integer.parseInt(libelle.substring(0, 4)), Integer.parseInt(libelle.substring(5)));
    }

    /** Format lisible au téléphone : l'année, un tiret, puis la séquence sur six chiffres. */
    public String libelle() {
        return "%d-%06d".formatted(annee, sequence);
    }
}
