package fr.kernelis.illico.patrimoine.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.regex.Pattern;

/** Adresse postale d'une résidence. Value object : deux adresses identiques sont interchangeables. */
@Embeddable
public record Adresse(
    @Column(name = "adresse", nullable = false, length = 200) String voie,
    @Column(name = "code_postal", nullable = false, length = 5) String codePostal,
    @Column(name = "ville", nullable = false, length = 80) String ville) {

    private static final Pattern CODE_POSTAL = Pattern.compile("\\d{5}");

    public Adresse {
        if (voie == null || voie.isBlank() || ville == null || ville.isBlank()) {
            throw new IllegalArgumentException("La voie et la ville sont obligatoires");
        }
        if (codePostal == null || !CODE_POSTAL.matcher(codePostal).matches()) {
            throw new IllegalArgumentException("Le code postal est fait de cinq chiffres");
        }
        voie = voie.strip();
        ville = ville.strip();
    }
}
