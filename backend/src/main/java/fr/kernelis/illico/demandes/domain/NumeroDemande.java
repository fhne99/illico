package fr.kernelis.illico.demandes.domain;

/**
 * Numéro d'une demande, donné au locataire et lu au téléphone : « 2027-000142 ».
 * Value object : immuable, et égal à tout numéro de même année et même séquence.
 */
public record NumeroDemande(int annee, int sequence) {

    private static final int SEQUENCE_MAX = 999_999;

    public NumeroDemande {
        if (annee < 1000 || annee > 9999) {
            throw new IllegalArgumentException("L'année doit avoir quatre chiffres : " + annee);
        }
        if (sequence < 1 || sequence > SEQUENCE_MAX) {
            throw new IllegalArgumentException("La séquence doit être comprise entre 1 et " + SEQUENCE_MAX);
        }
    }

    /** Format lisible au téléphone : l'année, un tiret, puis la séquence sur six chiffres. */
    public String libelle() {
        return "%d-%06d".formatted(annee, sequence);
    }
}
